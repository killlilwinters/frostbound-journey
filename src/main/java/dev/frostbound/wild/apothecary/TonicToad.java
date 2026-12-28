package dev.frostbound.wild.apothecary;

import dev.frostbound.citadel.Advances;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.tale.BogBlocks;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import dev.frostbound.wild.tinsel.Footing;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A toad that carries a small greenhouse. It licks at an herb, thinks about it for a long time, takes on its color from the feet up, and burps. Whoever stands in what comes out has had their medicine.
 *
 * <p>It is a good brew once a day. After that the toad does it all the same, because it likes to, but there is nothing left in it: {@link #isSpent}. The plant is only nibbled at, and stands there as before.
 */
public class TonicToad extends WildAnimal {
    static final Act EYE = Act.still("tonic.eye", 40), LICK = Act.still("tonic.lick", 22), CHEW = Act.still("tonic.chew", 44), CONSIDER = Act.still("tonic.consider", 50), SWELL = Act.still("tonic.swell", 50), BURP = Act.still("tonic.burp", 36),
        HICCUP = Act.still("tonic.hiccup", 60);
    private static final EntityDataAccessor<Integer> HERB = SynchedEntityData.defineId(TonicToad.class, EntityDataSerializers.INT), STEP = SynchedEntityData.defineId(TonicToad.class, EntityDataSerializers.INT);
    private static final int FAR = 10, FADES = 60, LASTS = 90;
    /** How far the cloud reaches, and how long what it does lasts, in ticks. */
    static final double CLOUD = 2.2;
    static final int GOOD_FOR = 200;
    /** From the middle of the plant to the middle of the toad when it licks. */
    static final double TONGUE = 1.15;
    /** One more than there are colors to climb. */
    static final int FULL = 3;

    /** What grows here, what it does, and what color it is. */
    enum Herb {
        SAGE(BogBlocks.HEARTH_SAGE::get, 0xCFB857), THYME(BogBlocks.EMBER_THYME::get, 0xC4714A), MINT(BogBlocks.GLACIER_MINT::get, 0x69B1A4);

        private final java.util.function.Supplier<? extends Block> plant;
        final int color;

        Herb(java.util.function.Supplier<? extends Block> plant, int color) {
            this.plant = plant;
            this.color = color;
        }

        static @Nullable Herb of(BlockState state) {
            for (Herb one : values()) if (state.is(one.plant.get())) return one;
            return null;
        }

        static @Nullable Herb of(ItemStack stack) {
            for (Herb one : values()) if (stack.is(one.plant.get().asItem())) return one;
            return null;
        }

        void help(ServerPlayer who) {
            who.addEffect(switch (this) {
                case SAGE -> new MobEffectInstance(ModEffects.THAW, 1);
                case THYME -> new MobEffectInstance(ModEffects.HEARTHFIRE, GOOD_FOR);
                case MINT -> new MobEffectInstance(ModEffects.CRISP_AIR, GOOD_FOR);
            });
        }
    }

    /** The herb it is on its way to, or has in its mouth. */
    private @Nullable BlockPos plant;
    private @Nullable Herb eaten;
    /** What somebody has given it, until the tonic is out. If nothing comes of it they get it back. */
    private @Nullable Herb lent;
    private long brewed = -1;
    private int fading, cloudLeft;
    private boolean good;
    private Vec3 cloud = Vec3.ZERO;
    private final Set<UUID> helped = new HashSet<>();
    /** How far the herb in the glass has come up, on the client. */
    float grown, grownBefore;

    public TonicToad(EntityType<? extends TonicToad> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() { return createAnimalAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.STEP_HEIGHT, 1).add(Attributes.SAFE_FALL_DISTANCE, 6); }

    @Override protected Act[] repertoire() { return new Act[] {EYE, LICK, CHEW, CONSIDER, SWELL, BURP, HICCUP}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(HERB, -1);
        data.define(STEP, 0);
    }

    @Override public boolean isFood(ItemStack stack) { return Herb.of(stack) != null; }

    /** What comes up in the glass, or null. */
    public @Nullable Herb herb() {
        int k = entityData.get(HERB);
        return k < 0 || k >= Herb.values().length ? null : Herb.values()[k];
    }

    /** 0 to {@link #FULL}: how far the color has climbed. */
    public int step() { return entityData.get(STEP); }
    /** Has it done its good deed for today? */
    boolean isSpent() { return brewed == today(); }
    private long today() { return level().getGameTime() / 24000; }

    // ------------------------------------------------------------------------- the herb
    /** The herbs near a place, the nearest first; or, if {@code most} is less than there are, just some of them. */
    static List<BlockPos> herbs(LevelReader level, BlockPos around, int far, int most) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(around.offset(-far, -2, -far), around.offset(far, 2, far))) {
            if (found.size() >= most) break;
            if (level.hasChunk(p.getX() >> 4, p.getZ() >> 4) && Herb.of(level.getBlockState(p)) != null) found.add(p.immutable());
        }
        found.sort(Comparator.comparingDouble(around::distSqr));
        return found;
    }

    @Override
    public boolean perform(ServerLevel level) {
        if (acts().busy() || step() > 0) return false;
        int tried = 0;
        for (BlockPos one : herbs(level, blockPosition(), FAR, 400)) {
            List<Direction> sides = new ArrayList<>(Direction.Plane.HORIZONTAL.stream().toList());
            Collections.shuffle(sides);
            sides.sort(Comparator.comparingInt(s -> (int) one.relative(s).distToCenterSqr(position()) / 4));
            for (Direction side : sides) {
                BlockPos at = one.relative(side);
                if (!Footing.stands(level, at, 1) || Herb.of(level.getBlockState(at)) != null) continue;
                if (goThen(Vec3.atBottomCenterOf(at).add(side.getStepX() * 0.15, 0, side.getStepZ() * 0.15), Vec3.atCenterOf(one), () -> acts().start(EYE))) {
                    plant = one;
                    return true;
                }
                if (++tried >= 5) return false;
            }
        }
        return false;
    }

    @Override protected void letItBe() { plant = null; }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == EYE || act == LICK) {
            Herb there = plant == null ? null : Herb.of(level.getBlockState(plant));
            if (there == null && eaten == null) {                                                                    // somebody has picked it before its eyes
                acts().stop();
                plant = null;
                return;
            }
            if (act == EYE && plant != null && gone < 26) closer();
            if (act == LICK && gone == 4) {
                eaten = there;
                playSound(ApothecaryLife.LICK.get(), 1, 1);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(plant)), plant.getX() + 0.5, plant.getY() + 0.4, plant.getZ() + 0.5, 8, 0.15, 0.15, 0.15, 0.02);
            }
        } else if (act == CHEW) {
            if (gone == 3 || gone == 9 || gone == 14 || gone == 20) playSound(ApothecaryLife.CHEW.get(), 0.7F, 0.9F + random.nextFloat() * 0.2F);
            if (gone == 29) playSound(ApothecaryLife.SWALLOW.get(), 0.8F, 1);
            if (gone == 34 && eaten != null) entityData.set(HERB, eaten.ordinal());
        } else if (act == CONSIDER) {
            if (gone == 9 || gone == 29) playSound(ApothecaryLife.CONSIDER.get(), 0.7F, gone == 9 ? 1 : 0.85F);
        } else if (act == SWELL) {
            if (gone == 2) playSound(ApothecaryLife.SWELL.get(), 0.9F, 1);
            if (gone == 12 || gone == 26 || gone == 40) entityData.set(STEP, (gone - 12) / 14 + 1);
            if (gone > 36 && herb() != null) level.sendParticles(new DustParticleOptions(herb().color, 0.8F), getX(), getY() + 1.1, getZ(), 1, 0.2, 0.05, 0.2, 0);
        } else if (act == BURP) {
            if (gone == 3) burp(level);
            if (gone == 15 || gone == 19) playSound(ApothecaryLife.ROOF.get(), 0.7F, gone == 15 ? 1 : 0.85F);
        } else if (act == HICCUP && gone == 35 && herb() != null) {
            playSound(ApothecaryLife.HICCUP.get(), 0.7F, 1);
            Vec3 mouth = mouth(0.9);
            level.sendParticles(new DustParticleOptions(herb().color, 1), mouth.x, mouth.y, mouth.z, 5, 0.08, 0.08, 0.08, 0);
        }
    }

    /** One gets to a place within half a step, and its tongue is only so long. It shuffles the rest of the way with its eyes on the leaves. */
    private void closer() {
        Vec3 way = position().subtract(Vec3.atBottomCenterOf(plant)).multiply(1, 0, 1);
        double off = way.length() - TONGUE;
        if (Math.abs(off) > 0.02 && way.lengthSqr() > 0.01) move(MoverType.SELF, way.normalize().scale(-Math.clamp(off * 0.2, -0.05, 0.05)));
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == EYE) acts().start(LICK);
        else if (act == LICK) acts().start(CHEW);
        else if (act == CHEW) acts().start(CONSIDER);
        else if (act == CONSIDER) acts().start(SWELL);
        else if (act == SWELL) acts().start(BURP);
        else if (act == BURP) acts().start(HICCUP);
        else {
            plant = null;
            eaten = null;
            fading = 0;
        }
    }

    private Vec3 mouth(double ahead) { return position().add(Vec3.directionFromRotation(0, yBodyRot).scale(ahead)).add(0, 0.45, 0); }

    private void burp(ServerLevel level) {
        Herb what = herb();
        if (what == null) return;
        playSound(ApothecaryLife.BURP.get(), 1.4F, 1);
        lent = null;
        good = !isSpent();
        brewed = today();
        cloud = mouth(1.4);
        cloudLeft = LASTS;
        helped.clear();
        Vec3 way = Vec3.directionFromRotation(0, yBodyRot), mouth = mouth(0.7);
        for (int k = 0; k < 14; k++) level.sendParticles(new DustParticleOptions(what.color, 1.8F), mouth.x + way.x * k * 0.12, mouth.y + k * 0.03, mouth.z + way.z * k * 0.12, 3, 0.06 + k * 0.03, 0.06 + k * 0.03, 0.06 + k * 0.03, 0);
        level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1.3, getZ(), 6, 0.2, 0.1, 0.2, 0.03);                        // through the skylights as well
        for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < 16 * 16 && !one.isSpectator()) Advances.grant(List.of(one), "bless_you");
    }

    /** What hangs in the air smells of the herb for a while. There is only something in it the first time in a day, and for everybody only once. */
    private void hang(ServerLevel level) {
        Herb what = herb();
        cloudLeft--;
        if (what == null) {
            cloudLeft = 0;
            return;
        }
        if (cloudLeft % 2 == 0) level.sendParticles(new DustParticleOptions(what.color, good ? 2.2F : 1.2F), cloud.x, cloud.y + 0.35, cloud.z, good ? 5 : 2, CLOUD * 0.4, 0.35, CLOUD * 0.4, 0);
        if (!good || cloudLeft % 5 != 0) return;
        for (ServerPlayer one : level.players()) {
            if (!one.isAlive() || one.isSpectator() || Math.abs(one.getY() - cloud.y) > 1.8 || one.position().subtract(cloud).horizontalDistanceSqr() > CLOUD * CLOUD || !helped.add(one.getUUID())) continue;
            what.help(one);
            level.sendParticles(new DustParticleOptions(what.color, 1), one.getX(), one.getY() + 0.9, one.getZ(), 14, 0.3, 0.5, 0.3, 0);          // one sees on whom it has worked
        }
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (lent != null && !acts().busy()) giveBack(level);
        if (cloudLeft > 0) hang(level);
        else if (!acts().busy() && herb() != null && ++fading >= FADES) {                                               // and the color goes down again, a little at a time
            fading = 0;
            if (step() > 0) entityData.set(STEP, step() - 1);
            if (step() == 0) entityData.set(HERB, -1);
        }
        if (!acts().busy() && !errand().busy()) {
            plant = null;
            eaten = null;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) return;
        grownBefore = grown;
        grown += ((herb() == null ? 0 : step() == 0 && !acts().is(SWELL) ? 0.4F : 1) - grown) * 0.06F;
    }

    // ------------------------------------------------------------------------- from somebody's hand
    /** The first herb of the day goes into the glass; every other one is a meal. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Herb what = Herb.of(stack);
        if (what == null || isBaby()) return super.mobInteract(player, hand);
        if (acts().busy() || step() > 0) return InteractionResult.PASS;
        if (!(level() instanceof ServerLevel)) return InteractionResult.SUCCESS;
        if (isSpent()) {
            if (player instanceof ServerPlayer one) one.sendSystemMessage(Component.translatable("message.frostbound.tonic_toad.full"), true);
            return super.mobInteract(player, hand);
        }
        usePlayerItem(player, hand, stack);
        errand().forget();
        getNavigation().stop();
        getLookControl().setLookAt(player);
        plant = null;
        eaten = what;
        lent = player.hasInfiniteMaterials() ? null : what;
        acts().start(CHEW);
        return InteractionResult.SUCCESS_SERVER;
    }

    /** Frightened before it was done: up it comes again, and nothing of it stays in the glass. */
    private void giveBack(ServerLevel level) {
        if (lent == null) return;
        spawnAtLocation(level, new ItemStack(lent.plant.get()));
        lent = null;
        entityData.set(HERB, -1);
        entityData.set(STEP, 0);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) giveBack(level);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putLong("brewed", brewed);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        brewed = input.getLongOr("brewed", -1);
    }
}
