package dev.frostbound.wild.bellflower;

import dev.frostbound.citadel.Advances;
import dev.frostbound.registry.ModParticles;
import dev.frostbound.tale.TaleBlocks;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import dev.frostbound.wild.tinsel.Footing;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Bees that work all winter have to dress for it. This one is a muff with wings, and flies two hands above the ground, because more is not to be had. It wants the topmost flower of a frostbell. The third try gets it up
 * there; it sits down, lets out its breath, and the stalk begins to give way, first a little, then altogether. It rolls off on its back. When it has come round there is another flower before its nose, right above the
 * ground, where it has been hanging all the time.
 */
public class MuffBee extends WildAnimal {
    static final Act HEAVE = Act.still("misc.heave", 36), RISE = Act.still("misc.rise", 28), PERCH = Act.still("misc.perch", 34), SINK = Act.still("misc.sink", 44), ROLL = Act.still("misc.roll", 14),
        LIE = Act.still("misc.lie", 52),
        STARE = Act.still("misc.stare", 46), SIP = Act.still("misc.sip", 60);
    /** How far down the stalk is after so many ticks. BEND in tools/mobs/wild/bellflower_ice_meadow.py is the same table: the body of the bee goes along with it. */
    private static final float[][] BEND = {{0, 0}, {5, 0.1F}, {12, 0.07F}, {18, 0.24F}, {25, 0.2F}, {31, 0.42F}, {36, 0.4F}, {44, 1}};
    private static final int REACH = 8;
    /** How far from the flower it comes to lie. */
    private static final double OFF = 1.15;

    private @Nullable BlockPos flower;
    private Direction way = Direction.NORTH;
    private Vec3 from = Vec3.ZERO, root = Vec3.ZERO;
    private @Nullable FrostbellStalk stalk;
    /** It has had its fill, and somebody with an empty bottle may ask for a little of it. */
    private boolean full;
    private int busyLegs;

    public MuffBee(EntityType<? extends MuffBee> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.22).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override protected Act[] repertoire() { return new Act[] {HEAVE, RISE, PERCH, SINK, ROLL, LIE, STARE, SIP}; }

    @Override public boolean isFood(ItemStack stack) { return stack.is(TaleBlocks.FROSTBELL.asItem()) || stack.is(TaleBlocks.SNOWDROP_CLUSTER.asItem()) || stack.is(TaleBlocks.FROST_CROCUS.asItem()); }

    @Override public boolean causeFallDamage(double distance, float by, DamageSource source) { return false; }

    // ------------------------------------------------------------------------- where to
    /** A flower with room on two opposite sides of it, and above: one to start from and one to lie down on. */
    @Override
    public boolean perform(ServerLevel level) {
        if (!onGround()) return false;
        int tried = 0;
        for (BlockPos p : BlockPos.withinBoxByManhattanDistance(blockPosition(), REACH, 2, REACH)) {
            if (!FrostbellStalk.carries(level.getBlockState(p)) || !air(level, p.above(), 2)) continue;
            BlockPos it = p.immutable();
            if (!level.getEntitiesOfClass(FrostbellStalk.class, new net.minecraft.world.phys.AABB(it)).isEmpty()) continue;
            for (Direction d : Direction.Plane.HORIZONTAL.shuffledCopy(random)) {
                if (!Footing.stands(level, it.relative(d), 3) || !Footing.stands(level, it.relative(d.getOpposite()), 3)) continue;
                if (goThen(Vec3.atBottomCenterOf(it.relative(d.getOpposite())), Vec3.atBottomCenterOf(it), () -> begin(it, d))) return true;
                if (++tried == 4) return false;                                                                     // looking for ways is work
            }
        }
        return false;
    }

    private static boolean air(ServerLevel level, BlockPos p, int high) {
        for (int k = 0; k < high; k++) if (!Footing.open(level, p.above(k))) return false;
        return true;
    }

    private void begin(BlockPos it, Direction d) {
        BlockState state = level().getBlockState(it);
        if (!FrostbellStalk.carries(state)) return;
        flower = it;
        way = d;
        Vec3 off = state.getOffset(it);
        root = new Vec3(it.getX() + 0.5 + off.x, it.getY(), it.getZ() + 0.5 + off.z);
        face();
        acts().start(HEAVE);
    }

    private void face() {
        setYRot(way.toYRot());
        yBodyRot = yHeadRot = way.toYRot();
        setXRot(0);
    }

    private boolean stands() { return flower != null && FrostbellStalk.carries(level().getBlockState(flower)); }

    boolean sitsOn(FrostbellStalk one) { return stalk == one && (acts().is(PERCH) || acts().is(SINK) || acts().is(ROLL)); }

    // ------------------------------------------------------------------------- the play
    static float bend(int gone) {
        for (int k = 1; k < BEND.length; k++) {
            if (gone > BEND[k][0]) continue;
            float t = (gone - BEND[k - 1][0]) / (BEND[k][0] - BEND[k - 1][0]);
            return Mth.lerp(0.5F - 0.5F * Mth.cos(Mth.PI * t), BEND[k - 1][1], BEND[k][1]);
        }
        return 1;
    }

    private Vec3 top(float bend) {
        Vec3 tip = FrostbellStalk.tip(bend);
        return root.add(way.getStepX() * tip.x, tip.y, way.getStepZ() * tip.x);
    }

    /** It goes there if nothing is in the way, and otherwise it falls. */
    private boolean put(ServerLevel level, Vec3 to) {
        setDeltaMovement(Vec3.ZERO);
        if (!level.noCollision(this, getBoundingBox().move(to.subtract(position())).deflate(0.06))) {
            acts().stop();
            return false;
        }
        setPos(to);
        return true;
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (gone == 0) face();
        if (act == HEAVE) {
            if (gone == 1 || gone == 14 || gone == 30) playSound(BellflowerLife.BUZZ.get(), 0.5F, 0.9F + gone * 0.01F);
            if (gone == 11 || gone == 24) plop(level, gone == 24 ? 10 : 5);
            if (!stands()) acts().stop();
        } else if (act == RISE) {
            if (gone == 0) {
                from = position();
                playSound(BellflowerLife.BUZZ.get(), 0.7F, 1.2F);
            }
            double t = (gone + 1) / (double) act.ticks(), s = Math.clamp((t - 0.25) / 0.6, 0, 1), over = s * s * (3 - 2 * s);
            Vec3 to = from.lerp(top(0), over);
            put(level, new Vec3(to.x, Mth.lerp(Math.min(1, t / 0.5), from.y, root.y + FrostbellStalk.LONG) + 0.55 * Math.sin(Math.PI * t), to.z));
            if (gone % 3 == 0 && gone < 12) level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), from.y + 0.1, getZ(), 3, 0.3, 0.05, 0.3, 0.03);     // so much wind for so little
        } else if (act == PERCH) {
            if (gone == 0 && !settle(level)) return;
            if (gone == 25) breathe(level);
            weigh(level, gone < 6 ? 0.05F - gone * 0.006F : 0.02F + 0.012F * Mth.sin(gone * 0.9F));
        } else if (act == SINK) {
            if (gone == 2 || gone == 14 || gone == 27) playSound(BellflowerLife.CREAK.get(), 0.7F, 1.2F - gone * 0.012F);
            if (gone == 35) playSound(BellflowerLife.BUZZ.get(), 0.7F, 1.4F);
            weigh(level, bend(gone + 1));
        } else if (act == ROLL) {
            if (gone == 0) from = position();
            Vec3 lie = root.add(way.getStepX() * OFF, 0, way.getStepZ() * OFF);
            double t = Math.min(1, (gone + 1) / 11.0), over = t * t * (3 - 2 * t);                                       // it tips over the edge first, and only then it goes
            if (!put(level, new Vec3(Mth.lerp(over, from.x, lie.x), Mth.lerp(t * t, from.y, lie.y) + 0.2 * Math.sin(Math.PI * t), Mth.lerp(over, from.z, lie.z)))) return;
            if (gone == 5 && stalk != null) {
                stalk.letGo();
                stalk = null;
            }
            if (gone == 10) plop(level, 18);
        } else if (act == LIE) {
            if (gone == 14 || gone == 24 || gone == 33) level.getBlockState(getOnPos()).getSounds(level).stepSound().ifPresent(sound -> playSound(sound.value(), 0.4F, 1.2F));
            if (gone == 43) plop(level, 7);
        } else if (act == STARE) {
            if (gone < 12 && gone % 3 == 1) level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.6, getZ(), 5, 0.3, 0.2, 0.3, 0.06);
        } else if (act == SIP) {
            if (gone < 4) {
                Vec3 step = position().subtract(way.getStepX() * 0.05, 0, way.getStepZ() * 0.05);
                if (level.noCollision(this, getBoundingBox().move(step.subtract(position())).deflate(0.02))) setPos(step);
            }
            if (gone > 6 && gone < 40 && gone % 6 == 0 && stands()) {
                playSound(BellflowerLife.SIP.get(), 0.4F, 1.3F + gone * 0.008F);
                level.sendParticles(ModParticles.POLLEN.get(), root.x, root.y + 0.4, root.z, 1, 0.15, 0.1, 0.15, 0.01);
            }
            if (gone == 51 || gone == 54) level.sendParticles(ModParticles.POLLEN.get(), getX(), getY() + 0.5, getZ(), 5, 0.25, 0.1, 0.25, 0.02);         // it shakes off what is left of it
            if (gone != 42 || !stands()) return;
            full = true;
            playSound(BellflowerLife.CONTENT.get(), 0.6F, 1.1F);
            for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < 16 * 16 && !one.isSpectator()) Advances.grant(List.of(one), "the_lowest_flower");
        }
    }

    /** The stalk takes the place of the flower. Nobody else may be there already. */
    private boolean settle(ServerLevel level) {
        stalk = stands() ? BellflowerLife.FROSTBELL_STALK.get().create(level, EntitySpawnReason.TRIGGERED) : null;
        if (stalk == null || flower == null || !level.getEntitiesOfClass(FrostbellStalk.class, new net.minecraft.world.phys.AABB(flower)).isEmpty()) {              // another one may have been quicker
            stalk = null;
            acts().stop();
            return false;
        }
        stalk.grow(flower, level.getBlockState(flower), way.toYRot(), this);
        level.addFreshEntity(stalk);
        return true;
    }

    private void weigh(ServerLevel level, float bend) {
        if (stalk == null || stalk.isRemoved()) {                                                                  // somebody has picked it
            acts().stop();
            return;
        }
        stalk.weigh(bend);
        put(level, top(bend));
    }

    private void plop(ServerLevel level, int snow) {
        BlockState ground = level.getBlockState(getOnPos());
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), getX(), getY() + 0.1, getZ(), snow, 0.3, 0.05, 0.3, 0.05);
        ground.getSounds(level).fallSound().ifPresent(sound -> playSound(sound.value(), 0.3F + snow * 0.03F, 1.1F));
    }

    private void breathe(ServerLevel level) {
        Vec3 mouth = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(0.65)).add(0, 0.35, 0);
        level.sendParticles(ParticleTypes.CLOUD, mouth.x, mouth.y, mouth.z, 2, 0.03, 0.03, 0.03, 0.01);
        playSound(BellflowerLife.PUFF.get(), 0.35F, 1.5F);
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == HEAVE) acts().start(RISE);
        else if (act == RISE) acts().start(PERCH);
        else if (act == PERCH) acts().start(SINK);
        else if (act == SINK) acts().start(ROLL);
        else if (act == ROLL) acts().start(LIE);
        else if (act == LIE) acts().start(STARE);
        else if (act == STARE) acts().start(SIP);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        Act now = acts().now();
        boolean aloft = now == RISE || now == PERCH || now == SINK || now == ROLL;
        if (isNoGravity() != aloft) setNoGravity(aloft);
        if (now == null) {
            stalk = null;                                                                                           // it notices by itself that nobody sits on it anymore
            flower = null;
        }
        boolean goes = now == null && !getNavigation().isDone() && getDeltaMovement().horizontalDistanceSqr() > 1.0E-4;
        if (goes) {
            if (busyLegs++ % 34 == 0) playSound(BellflowerLife.BUZZ.get(), 0.25F, 0.8F + random.nextFloat() * 0.1F);
        } else if (busyLegs > 0) {
            if (busyLegs > 30 && now == null) breathe(level);                                                        // that was quite a distance
            busyLegs = 0;
        }
    }

    // ------------------------------------------------------------------------- what it has drunk
    public boolean isFull() { return full; }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!full || !held.is(Items.GLASS_BOTTLE) || isBaby()) return super.mobInteract(player, hand);
        if (!level().isClientSide()) {
            full = false;
            playSound(BellflowerLife.SIP.get(), 0.8F, 0.8F);
            player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, new ItemStack(Items.HONEY_BOTTLE)));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("full", full);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        full = input.getBooleanOr("full", false);
        setNoGravity(false);
    }
}
