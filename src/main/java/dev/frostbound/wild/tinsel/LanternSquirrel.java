package dev.frostbound.wild.tinsel;

import com.geckolib.animation.RawAnimation;
import dev.frostbound.citadel.Advances;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.registry.ModItems;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import org.jspecify.annotations.Nullable;

/**
 * It knows what starlight fruit does to whoever eats it, and it cannot leave it alone. It climbs a trunk, leaps for the fruit, hangs from it, comes down together with it, makes sure that nobody is looking, and eats.
 * Then its belly begins to shine. It hides behind a tree, but it shines right through the tree; it hides behind its own tail, and shines through that. One hiccup, and it is over. If no fruit hangs within its reach it
 * digs one up that it has buried for days like this.
 */
public class LanternSquirrel extends WildAnimal {
    static final Act MOUNT = Act.still("misc.mount", 10), CLIMB = Act.looping("misc.climb", 110, true), PERCH = Act.still("misc.perch", 20), LEAP = Act.still("misc.leap", 12), DANGLE = Act.still("misc.dangle", 36),
        FALL = Act.still("misc.fall", 80), LAND = Act.still("misc.land", 12), DAZED = Act.still("misc.dazed", 32), TAKE = Act.still("misc.take", 12), DIG = Act.still("misc.dig", 36), EAT = Act.still("misc.eat", 52),
        LIGHT = Act.still("misc.light", 56), HIDE = Act.still("misc.hide", 58), COVER = Act.still("misc.cover", 48), HICCUP = Act.still("misc.hiccup", 36);
    private static final RawAnimation GLOW = RawAnimation.begin().thenLoop("misc.glow");
    private static final EntityDataAccessor<Boolean> LIT = SynchedEntityData.defineId(LanternSquirrel.class, EntityDataSerializers.BOOLEAN);
    /** How far it looks for a trunk, how high it climbs, how far it leaps. */
    private static final int REACH = 10, HIGH = 12, LEAPS = 4;
    /** When it hangs from its paws, they are so far above where it is. */
    private static final double PAWS = 0.55;

    /** The fruit it is after, or has taken. It grows back as soon as the squirrel is done with it, whatever happens to the squirrel. */
    private @Nullable BlockPos fruit;
    private boolean taken;
    private int litLeft;
    private double top;
    /** The trunk it climbs. */
    private BlockPos trunk = BlockPos.ZERO;
    private Vec3 leapFrom = Vec3.ZERO, leapTo = Vec3.ZERO;
    /** Which way it looks when a leap begins, and how far round it turns in the air. */
    private float turnFrom, turnBy;

    public LanternSquirrel(EntityType<? extends LanternSquirrel> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createAnimalAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.MOVEMENT_SPEED, 0.29).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override protected Act[] repertoire() { return new Act[] {MOUNT, CLIMB, PERCH, LEAP, DANGLE, FALL, LAND, DAZED, TAKE, DIG, EAT, LIGHT, HIDE, COVER, HICCUP}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(LIT, false);
    }

    public boolean isLit() { return entityData.get(LIT); }

    @Override protected RawAnimation loop() { return isLit() ? GLOW : IDLE; }

    @Override public boolean isFood(ItemStack stack) { return stack.is(ModItems.STARLIGHT_FRUIT) || stack.is(Items.SWEET_BERRIES) || stack.is(Items.GLOW_BERRIES); }

    /** Whoever gives it a starlight fruit gets to see what comes of it. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        boolean bright = player.getItemInHand(hand).is(ModItems.STARLIGHT_FRUIT) && !isBaby() && !acts().busy() && !isLit();
        InteractionResult result = super.mobInteract(player, hand);
        if (bright && result.consumesAction() && !level().isClientSide() && onGround()) {
            errand().forget();
            acts().start(TAKE);
        }
        return result;
    }

    @Override public boolean causeFallDamage(double distance, float by, DamageSource source) { return false; }

    // ------------------------------------------------------------------------- where to
    @Override
    public boolean perform(ServerLevel level) {
        if (fruit != null || isLit() || !onGround()) return false;
        List<BlockPos> trunks = trunks(level, REACH);
        for (int k = 0; k < Math.min(3, trunks.size()); k++) if (climbs(level, trunks.get(k))) return true;
        for (int k = 0; k < Math.min(3, trunks.size()); k++) for (Direction d : Direction.Plane.HORIZONTAL.shuffledCopy(random)) {
            BlockPos foot = Footing.near(level, trunks.get(k).relative(d), 1, 1, 1);
            if (foot == null || !soft(level.getBlockState(foot.below()))) continue;
            if (goThen(Vec3.atBottomCenterOf(foot), Vec3.atBottomCenterOf(trunks.get(k)), () -> acts().start(DIG))) return true;
            break;                                                                                                // looking for ways is work
        }
        return false;
    }

    private static boolean soft(BlockState ground) { return ground.is(BlockTags.DIRT) || ground.is(BlockTags.ANIMALS_SPAWNABLE_ON) || ground.is(BlockTags.SNOW); }

    /** The trees around it, nearest first: a log at the height of its nose, and another one on top. */
    private List<BlockPos> trunks(ServerLevel level, int reach) {
        List<BlockPos> all = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(blockPosition().offset(-reach, 1, -reach), blockPosition().offset(reach, 1, reach))) {
            if (level.getBlockState(p).is(BlockTags.LOGS) && level.getBlockState(p.above()).is(BlockTags.LOGS)) all.add(p.immutable());
        }
        all.sort(Comparator.comparingDouble(p -> p.distSqr(blockPosition())));
        return all;
    }

    /** Is there a side of this trunk one can climb, up to where one can leap at a fruit, and fall down from there without hitting anything? */
    private boolean climbs(ServerLevel level, BlockPos trunk) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos foot = Footing.near(level, trunk.relative(d), 1, 2, 2);
            if (foot == null) continue;
            int bare = 0;                                                                                         // bark on one side, air on the other: it does not go through leaves
            while (bare < HIGH && level.getBlockState(foot.above(bare)).getCollisionShape(level, foot.above(bare)).isEmpty() && level.getBlockState(foot.above(bare).relative(d.getOpposite())).is(BlockTags.LOGS)) bare++;
            if (bare < 3) continue;
            for (BlockPos p : BlockPos.betweenClosed(foot.offset(-LEAPS, Math.max(2, bare - 4), -LEAPS), foot.offset(LEAPS, bare, LEAPS))) {
                if (!level.getBlockState(p).is(ModBlocks.STARLIGHT_LANTERN_FRUIT)) continue;
                double far = Math.hypot(p.getX() - foot.getX(), p.getZ() - foot.getZ());
                int up = Math.min(p.getY() - foot.getY(), bare - 2);
                if (far < 1.2 || far > LEAPS + 0.5 || up < 1 || p.getY() - foot.getY() - up > 1) continue;
                Vec3 from = Vec3.atBottomCenterOf(foot).add(0, up + 0.4, 0);
                BlockPos under = p.below();
                while (under.getY() > foot.getY() - 4 && Footing.open(level, under)) under = under.below();
                if (!Footing.stands(level, under.above(), 1) || !Footing.clear(level, from, Vec3.atBottomCenterOf(p), this) || !Footing.clear(level, from.add(0, 0.6, 0), Vec3.atCenterOf(p), this)) continue;
                BlockPos it = p.immutable();
                return goThen(Vec3.atBottomCenterOf(foot), Vec3.atBottomCenterOf(foot.relative(d.getOpposite())), () -> up(d.getOpposite(), foot, up, it));
            }
        }
        return false;
    }

    private void up(Direction bark, BlockPos foot, int up, BlockPos it) {
        Vec3 close = Vec3.atBottomCenterOf(foot).add(bark.getStepX() * (0.49 - getBbWidth() / 2), 0, bark.getStepZ() * (0.49 - getBbWidth() / 2));
        close = new Vec3(close.x, Math.max(getY(), close.y), close.z);
        if (!level().noCollision(this, getBoundingBox().move(close.subtract(position())))) return;
        leapFrom = position();                                                                                     // the last bit is a leap: up on the trunk from where it stands
        leapTo = close.add(0, 0.35, 0);
        aim(position().add(bark.getStepX(), 0, bark.getStepZ()));
        fruit = it;
        trunk = foot.relative(bark);
        taken = false;
        top = foot.getY() + up;
        acts().start(MOUNT);
    }

    private boolean hangs() { return fruit != null && level().getBlockState(fruit).is(ModBlocks.STARLIGHT_LANTERN_FRUIT); }

    /** Off the ground it needs the fruit, and a trunk for as long as it holds on to one. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        if (act == FALL) return true;                                                                              // it falls on purpose
        if (!aloft(act)) return super.goesOn(level, act, gone);
        boolean bark = act == LEAP || act == DANGLE || level.getBlockState(new BlockPos(trunk.getX(), Mth.floor(getY() + 0.3), trunk.getZ())).is(BlockTags.LOGS);
        return bark && hangs();
    }

    /** Somebody was quicker, or has felled the tree. */
    @Override
    public void brokenOff(ServerLevel level, Act act) {
        if (aloft(act) && act != MOUNT) drop();
        else super.brokenOff(level, act);
    }

    private static boolean aloft(@Nullable Act act) { return act == MOUNT || act == CLIMB || act == PERCH || act == LEAP || act == DANGLE; }

    /** Such a fright drives the light out of it at once. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && isLit()) {
            if (isAlive()) playSound(TinselLife.HICCUP.get(), 0.9F, 1.2F);
            out();
        }
        return hurt;
    }

    // ------------------------------------------------------------------------- the play
    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == MOUNT) {
            turn(Math.min(1, gone / 6F));
            if (gone < 3) setDeltaMovement(Vec3.ZERO);
            else {
                double t = (gone - 2) / (double) (act.ticks() - 3);
                setDeltaMovement(leapFrom.lerp(leapTo, Math.min(1, t)).add(0, t < 1 ? 0.8 * t * (1 - t) : 0, 0).subtract(position()));
            }
            if (gone == 8) playSound(TinselLife.CLIMB.get(), 0.8F, 0.8F);
        } else if (act == CLIMB) {
            setDeltaMovement(0, Math.min(0.17, 0.06 + 0.03 * gone), 0);
            if (gone % 5 == 0) playSound(TinselLife.CLIMB.get(), 0.6F, 0.9F + random.nextFloat() * 0.3F);
            if (getY() >= top) acts().start(PERCH);
            else if (gone > 4 && verticalCollision) drop();
        } else if (act == PERCH) {                                                                                 // it holds on and looks back over its shoulder: there it is
            setDeltaMovement(Vec3.ZERO);
            if (gone == 12) playSound(TinselLife.CLIMB.get(), 0.5F, 1.2F);
        } else if (act == LEAP) {
            if (gone == 0) {
                leapFrom = position();
                leapTo = Vec3.atBottomCenterOf(fruit).add(0, 0.1 - PAWS, 0);
                aim(leapTo);
            }
            turn(Math.min(1, (gone + 1) / 7F));                                                                    // off the trunk and round in the air
            double t = (gone + 1) / (double) act.ticks();
            setDeltaMovement(leapFrom.lerp(leapTo, t).add(0, 0.8 * t * (1 - t), 0).subtract(position()));
        } else if (act == DANGLE) {
            setDeltaMovement(leapTo.subtract(position()).scale(0.5));
            if (gone == 1) playSound(TinselLife.CLIMB.get(), 1, 0.6F);
        } else if (act == FALL) {
            if (gone % 3 == 0) level.sendParticles(ParticleTypes.WAX_ON, getX(), getY() + 0.7, getZ(), 1, 0.1, 0.1, 0.1, 0);
            if (gone < 2 || !onGround()) return;
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(getOnPos())), getX(), getY() + 0.1, getZ(), 12, 0.25, 0.05, 0.25, 0.05);
            level.getBlockState(getOnPos()).getSounds(level).fallSound().ifPresent(sound -> playSound(sound.value(), 0.8F, 1.3F));
            acts().start(taken ? LAND : DAZED);
        } else if (act == DIG) {
            if (gone > 3 && gone < 27 && gone % 3 == 0) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(getOnPos())), getX() + getLookAngle().x * 0.3, getY() + 0.1, getZ() + getLookAngle().z * 0.3, 4, 0.1, 0.05, 0.1, 0.05);
                level.getBlockState(getOnPos()).getSounds(level).hitSound().ifPresent(sound -> playSound(sound.value(), 0.5F, 1.4F));
            }
        } else if (act == EAT) {
            if (gone >= 21 && gone < 44 && gone % 3 == 0) {
                playSound(TinselLife.EAT.get(), 0.7F, 1 + random.nextFloat() * 0.3F);
                Vec3 mouth = position().add(getForward().scale(0.25)).add(0, 0.5, 0);
                level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, ModItems.STARLIGHT_FRUIT.get()), mouth.x, mouth.y, mouth.z, 2, 0.05, 0.05, 0.05, 0.02);
            }
        } else if (act == LIGHT) {
            if (gone == 2 || gone == 10 || gone == 19) playSound(TinselLife.HICCUP.get(), 0.4F, 1 + gone * 0.02F);
            if (gone != 19) return;
            playSound(TinselLife.LIGHT.get(), 1, 1);
            entityData.set(LIT, true);
            litLeft = 500;
            addEffect(new MobEffectInstance(MobEffects.GLOWING, litLeft, 0, false, false));                       // as with everybody who eats this. It is why hiding is no use
        } else if (act == COVER) {
            if (gone == 22) for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < 20 * 20 && !one.isSpectator()) Advances.grant(List.of(one), "light_meal");
        } else if (act == HICCUP && gone == 10 && isLit()) {
            playSound(TinselLife.HICCUP.get(), 0.9F, 1);
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.75, getZ(), 5, 0.05, 0.05, 0.05, 0.05);
            out();
        }
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == LEAP) {
            if (hangs() && position().distanceToSqr(leapTo) < 0.5) acts().start(DANGLE);
            else drop();
        } else if (act == MOUNT) acts().start(CLIMB);
        else if (act == PERCH) acts().start(LEAP);
        else if (act == LAND || act == TAKE) acts().start(EAT);
        else if (act == DANGLE) {
            if (hangs() && EventHooks.canEntityGrief(level, this)) level.setBlock(fruit, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            taken = true;
            setDeltaMovement(Vec3.ZERO);
            acts().start(FALL);
        } else if (act == CLIMB) drop();
        else if (act == DIG) acts().start(EAT);
        else if (act == EAT) acts().start(LIGHT);
        else if (act == LIGHT) hide(level);
        else if (act == HIDE) acts().start(COVER);
        else if (act == COVER) acts().start(HICCUP);
        else if (act == HICCUP) giveBack();
    }

    private void drop() {
        taken = false;
        acts().start(FALL);
    }

    /** That is where it wants to look. {@link #turn} takes it there. */
    private void aim(Vec3 to) {
        turnFrom = yBodyRot;
        turnBy = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(to.z - getZ(), to.x - getX())) - 90 - turnFrom);
    }

    private void turn(float t) {
        float yaw = turnFrom + turnBy * t * t * (3 - 2 * t);
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    /** Behind a tree, as seen by whoever is watching, with its back to the bark. If there is none it does as if there were. */
    private void hide(ServerLevel level) {
        Player seen = level.getNearestPlayer(this, AUDIENCE);
        if (seen != null) {
            int tried = 0;
            for (BlockPos trunk : trunks(level, 7)) {
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockPos p = Footing.near(level, trunk.relative(d), 1, 2, 1);
                    if (p == null || Footing.clear(level, seen.getEyePosition(), Vec3.atBottomCenterOf(p).add(0, 0.4, 0), seen)) continue;
                    if (errand().begin(Vec3.atBottomCenterOf(p), Vec3.atBottomCenterOf(p.relative(d)), 0.6, 1.5, 120, () -> acts().start(HIDE), this::letItBe)) return;
                    if (++tried == 3) break;
                }
                if (tried >= 3) break;
            }
        }
        acts().start(HIDE);
    }

    /** Somebody stands where it wanted to hide. Then it hides where it is, and the tail has to do. */
    @Override
    protected void letItBe() {
        if (isLit() && !acts().busy() && getLastHurtByMob() == null && onGround()) acts().start(HIDE);
    }

    // ------------------------------------------------------------------------- everything is as it was before
    private void out() {
        entityData.set(LIT, false);
        litLeft = 0;
        removeEffect(MobEffects.GLOWING);
    }

    private void giveBack() {
        BlockPos p = fruit;
        fruit = null;
        if (p == null || !taken || !level().isLoaded(p) || !level().getBlockState(p).isAir()) return;
        taken = false;
        BlockState again = ModBlocks.STARLIGHT_LANTERN_FRUIT.get().defaultBlockState();
        if (again.canSurvive(level(), p)) level().setBlock(p, again, Block.UPDATE_ALL);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        Act now = acts().now();
        boolean aloft = aloft(now);
        if (isNoGravity() != aloft) setNoGravity(aloft);
        if (isLit() && --litLeft <= 0 && now == null) out();
        if (now == null && !errand().busy() && !isLit() && fruit != null) giveBack();
        if (isLit() && tickCount % 8 == 0) level.sendParticles(ParticleTypes.WAX_ON, getX(), getY() + 0.3, getZ(), 1, 0.2, 0.15, 0.2, 0);
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (!level().isClientSide() && reason.shouldDestroy()) giveBack();
        super.remove(reason);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (fruit != null && taken) output.store("fruit", BlockPos.CODEC, fruit);
    }

    /** In the middle of the scene nothing is saved but this: it wakes up on the ground, in the dark, and the fruit is where it was. */
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        fruit = input.read("fruit", BlockPos.CODEC).orElse(null);
        taken = fruit != null;
        setNoGravity(false);
    }
}
