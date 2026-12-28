package dev.frostbound.wild.fjord;

import dev.frostbound.tale.HarborBlocks;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.WildMonster;
import dev.frostbound.wild.glacier.Footing;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * She was carved to look ahead and to bring them home. In fog she sang, so that one heard on shore where the ship was. The ship went down on the way home, and she still stands at the bow and sings; and wherever she sings
 * there is a sea, and a deck that rolls.
 *
 * <p>Her attack is heavy weather. Three notes, each higher than the last, and with every note a ring of spray that spreads: so far reaches the deck. Then the ice heels over, first to one side and then farther to the
 * other, and whoever has no hold slides across it. And then comes the sea itself ({@link Breaker}), over the bow and straight ahead.
 *
 * <p>One does what a sailor does. Crouch; or take hold of a net, a fence or a ladder; or stand close to somebody who has a hold. And whoever makes her stop singing before the third note is over has quiet water, and she lies
 * aground. After every storm she does.
 */
public class Figurehead extends WildMonster {
    static final Act RAM = Act.moving("attack.ram", 14), SONG = Act.still("attack.song", 44), ROLL = Act.still("attack.roll", 60), BREAKER = Act.still("attack.breaker", 30), AGROUND = Act.still("misc.aground", 68);
    /** So far reaches the deck. */
    static final double DECK = 9;
    /** So much it takes while she sings, and she falls silent. */
    static final float SILENCED = 8;
    /** Ticks of the song at which a note begins. */
    private static final int[] NOTES = {4, 16, 28};
    /** When the deck heels, over which ticks one slides, how fast, and to which side: 1 is her left. */
    private static final int[][] HEELS = {{8, 17, 1}, {33, 44, -1}};
    private static final double[] FAST = {0.27, 0.34};
    /** The tick at which she comes down from the sea she has climbed, and the sea goes on without her. */
    private static final int DOWN = 18;

    private final Set<LivingEntity> sliding = new HashSet<>();
    private float borne;
    private @Nullable Breaker sea;

    public Figurehead(EntityType<? extends Figurehead> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 32).add(Attributes.ATTACK_DAMAGE, 3.5).add(Attributes.MOVEMENT_SPEED, 0.21).add(Attributes.FOLLOW_RANGE, 20).add(Attributes.STEP_HEIGHT, 1)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.7);
    }

    @Override protected Act[] repertoire() { return new Act[] {RAM, SONG, ROLL, BREAKER, AGROUND}; }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, true));
    }

    // ------------------------------------------------------------------------- heavy weather
    @Override protected int rest() { return 150 + random.nextInt(60); }

    @Override
    protected boolean ready(LivingEntity target) { return distanceToSqr(target) < 64 && Math.abs(target.getY() - getY()) < 2.5 && onGround() && hasLineOfSight(target); }

    @Override
    public boolean perform(ServerLevel level) {
        LivingEntity target = getTarget();
        if (target == null || !onGround() || acts().busy() || isInWater()) return false;
        borne = 0;
        turnTo(target, 360);
        acts().start(SONG);
        return true;
    }

    /** The deck is ice. Once she is in the water there is no storm. */
    @Override public boolean goesOn(ServerLevel level, Act act, int gone) { return super.goesOn(level, act, gone) && (!act.still() || act == AGROUND || !isInWater()); }

    @Override protected void letItBe() { halt(); }

    private void turnTo(@Nullable LivingEntity target, float most) {
        if (target == null || !target.isAlive()) return;
        float to = Mth.approachDegrees(yBodyRot, (float) (Mth.atan2(target.getZ() - getZ(), target.getX() - getX()) * Mth.RAD_TO_DEG) - 90, most);
        setYRot(to);
        yBodyRot = yHeadRot = to;
    }

    Vec3 ahead() { return Vec3.directionFromRotation(0, yBodyRot); }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == SONG) {
            turnTo(getTarget(), 4);
            for (int k = 0; k < NOTES.length; k++) {
                if (gone == NOTES[k]) playSound(FjordLife.SONG.get(), 2, new float[] {1, 1.189F, 1.498F}[k]);
                int since = gone - NOTES[k];
                if (since >= 0 && since < 8 && since % 2 == 0) {
                    double wide = DECK * (k + (since + 2) / 8.0) / NOTES.length;
                    Blows.ring(level, position(), wide, ParticleTypes.SPLASH, (int) (wide * 7));
                    if (since == 6) Blows.ring(level, position(), wide, ParticleTypes.CLOUD, (int) (wide * 4));
                }
            }
        } else if (act == ROLL) {
            if (gone == 0 || gone == 25) {
                playSound(FjordLife.HEEL.get(), 1.6F, gone == 0 ? 1 : 0.85F);
                Vec3 up = side(gone == 0 ? -1 : 1);                                                               // from that side the water comes over the rail
                for (double d = -6; d <= 6; d++) {
                    Vec3 at = position().add(ahead().scale(d)).add(up.scale(Math.sqrt(DECK * DECK - d * d)));
                    level.sendParticles(ParticleTypes.SPLASH, at.x, at.y + 0.3, at.z, 6, 0.4, 0.2, 0.4, 0.1);
                }
            }
            if (gone % 6 == 0) Blows.ring(level, position(), DECK, ParticleTypes.SPLASH, 48);
            for (int k = 0; k < HEELS.length; k++) {
                if (gone >= HEELS[k][0] - 3 && gone < HEELS[k][1]) sweep(level, side(HEELS[k][2]), FAST[k]);
                if (gone >= HEELS[k][0] && gone < HEELS[k][1]) slide(level, side(HEELS[k][2]).scale(FAST[k]));
                if (gone == HEELS[k][1]) halt();
            }
        } else if (act == BREAKER) {
            if (gone < 10) turnTo(getTarget(), 9);
            if (gone >= 4 && gone < DOWN && gone % 3 == 0) {                                                       // this is where it will come: two rows of spray, as wide as it is
                Vec3 from = position().add(ahead().scale(1.2)), to = position().add(ahead().scale(1.2 + Breaker.FAR));
                for (int s = -1; s <= 1; s += 2) Blows.line(level, from.add(side(s).scale(Breaker.HALF)).add(0, 0.15, 0), to.add(side(s).scale(Breaker.HALF)).add(0, 0.15, 0), ParticleTypes.SPLASH, 0.6);
            }
            if (gone == 2) playSound(FjordLife.HEEL.get(), 1.4F, 0.7F);
            if (gone == DOWN) {
                playSound(FjordLife.WAVE.get(), 2, 1);
                sea = Breaker.launch(level, this, position().add(ahead().scale(0.9)), ahead());
            }
        } else if (act == AGROUND && (gone == 5 || gone == 29 || gone == 44)) {
            playSound(FjordLife.AGROUND.get(), 1, gone == 5 ? 1 : 1.2F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), getX() + side(1).x * 0.5, getY() + 0.1, getZ() + side(1).z * 0.5, 20, 0.4, 0.1, 0.4, 0.05);
        }
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == SONG) acts().start(ROLL);
        else if (act == ROLL) {
            halt();
            acts().start(BREAKER);
        } else if (act == BREAKER) acts().start(AGROUND);
    }

    /** To her left (1) or to her right (-1). */
    private Vec3 side(int which) {
        Vec3 ahead = ahead();
        return new Vec3(ahead.z, 0, -ahead.x).scale(which);
    }

    /** The water that has come over the rail runs down across the deck, as fast as whoever has no hold: one sees which way it heels, and what it is that takes them along. */
    private void sweep(ServerLevel level, Vec3 way, double fast) {
        for (int k = 0; k < 26; k++) {
            double far = DECK * Math.sqrt(random.nextDouble()), a = random.nextDouble() * Math.PI * 2;
            Vec3 at = position().add(Math.cos(a) * far, 0, Math.sin(a) * far);
            double y = Footing.ground(level, at.x, getY(), at.z, 1, 1);
            if (Double.isNaN(y)) continue;
            level.sendParticles(k % 3 == 0 ? ParticleTypes.CLOUD : ParticleTypes.SNOWFLAKE, at.x, y + 0.08, at.z, 0, way.x, 0.03, way.z, fast);
            if (k % 3 == 0) level.sendParticles(ParticleTypes.SPLASH, at.x, y + 0.1, at.z, 2, 0.2, 0, 0.2, 0.1);
        }
    }

    /** Whoever stands on the deck and has no hold goes where it goes; but not over an edge and not into the water. Whoever is in the air at that moment feels nothing of it. */
    private void slide(ServerLevel level, Vec3 how) {
        for (LivingEntity one : Blows.around(this, position().add(0, -1.5, 0), DECK, 4)) {
            if (!one.onGround()) continue;
            if (braced(one) || !Footing.push(level, one, how, 2)) {
                if (sliding.remove(one)) stop(one, 0);
            } else sliding.add(one);
        }
    }

    /** It is ice, and one would go on sliding until the next day. */
    private void halt() {
        for (LivingEntity one : sliding) stop(one, 0.15);
        sliding.clear();
    }

    static void stop(LivingEntity one, double rest) {
        if (!one.isAlive()) return;
        one.setDeltaMovement(one.getDeltaMovement().multiply(rest, 1, rest));
        one.needsSync = true;
    }

    // ------------------------------------------------------------------------- to have a hold
    /** Has somebody a hold, or somebody beside them who has? */
    static boolean braced(LivingEntity one) {
        if (holds(one)) return true;
        List<LivingEntity> near = one.level().getEntitiesOfClass(LivingEntity.class, one.getBoundingBox().inflate(1.1, 0.5, 1.1), e -> e != one && !(e instanceof Monster) && e.isAlive() && !e.isSpectator());
        return near.stream().anyMatch(Figurehead::holds);
    }

    private static boolean holds(LivingEntity one) {
        if (one.isShiftKeyDown()) return true;
        AABB arm = one.getBoundingBox().inflate(0.4, 0, 0.4);
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(arm.minX, arm.minY + 0.05, arm.minZ), BlockPos.containing(arm.maxX, arm.maxY - 0.05, arm.maxZ))) if (hold(one.level().getBlockState(p))) return true;
        return false;
    }

    /** Whatever one can put one's hand round. */
    private static boolean hold(BlockState state) {
        return state.is(BlockTags.CLIMBABLE) || state.is(BlockTags.FENCES) || state.is(BlockTags.FENCE_GATES) || state.is(BlockTags.BARS) || state.is(BlockTags.CHAINS) || state.is(HarborBlocks.HANGING_FISHING_NET.get())
            || state.is(HarborBlocks.ROPE_NET_BRIDGE.get());
    }

    // ------------------------------------------------------------------------- the rest of her
    @Nullable Breaker sea() { return sea; }

    /** While she sings one can make her stop, and while she lies aground everything counts for half as much again. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, acts().is(AGROUND) ? amount * 1.5F : amount);
        if (hurt && isAlive() && acts().is(SONG) && (borne += amount) >= SILENCED) {
            playSound(FjordLife.SILENCE.get(), 1.4F, 1);
            acts().start(AGROUND);
        }
        return hurt;
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        if (!acts().busy()) acts().start(RAM);
        playSound(FjordLife.RAM.get(), 0.8F, 1);
        boolean hurt = super.doHurtTarget(level, target);
        if (hurt && target instanceof LivingEntity one) Footing.steady(level, one);
        return hurt;
    }

    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(FjordLife.GLIDE.get(), 0.5F, 0.9F + random.nextFloat() * 0.2F); }

    /** When she is alone she sings one note now and then, and nothing comes of it. */
    @Override protected @Nullable SoundEvent getAmbientSound() { return !acts().busy() && getTarget() == null && random.nextInt(3) == 0 ? FjordLife.SONG.get() : super.getAmbientSound(); }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        halt();
        if (sea != null) sea.runOut();
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (!level().isClientSide()) halt();
        super.remove(reason);
    }

    /** How far the deck heels in this moment, in degrees; more than 0 is to her left. As in the animation. */
    float heel(float partial) {
        if (!acts().is(ROLL)) return 0;
        float t = acts().gone() + partial;
        float[][] all = {{0, 0}, {7, 19}, {19, 21}, {25, 0}, {33, -25}, {47, -28}, {56, 0}, {60, 0}};
        for (int k = 1; k < all.length; k++) if (t <= all[k][0]) return Mth.lerp(Mth.smoothstep(Math.clamp((t - all[k - 1][0]) / (all[k][0] - all[k - 1][0]), 0, 1)), all[k - 1][1], all[k][1]);
        return 0;
    }
}
