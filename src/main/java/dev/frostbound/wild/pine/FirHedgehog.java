package dev.frostbound.wild.pine;

import dev.frostbound.citadel.Advances;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.Errand;
import dev.frostbound.wild.WildAnimal;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A hedgehog that goes about as a small fir, and somebody has once hung lights on it. It has kept them.
 *
 * <p>It stands at the top of a slope and looks down. It only wants to look. Then its feet go away under it, and it comes down as a snowball that grows with every turn. The snowball lies there for a while.
 * A nose comes out, makes sure that nobody has seen it, and the rest comes after it. It goes up again.
 */
public class FirHedgehog extends WildAnimal {
    static final Act EDGE = Act.still("misc.edge", 48), TOPPLE = Act.still("misc.topple", 22), ROLL = Act.still("misc.roll", 70), REST = Act.still("misc.rest", 36), NOSE = Act.still("misc.nose", 52),
        BURST = Act.still("misc.burst", 48), AGAIN = Act.still("misc.again", 54);
    private static final int REACH = 11, SETTLE = 8;
    /** A run is so many blocks long, and goes down at least so far. */
    private static final int LONG = 8, SHORT = 5, DROP = 2;
    /** Blocks a tick: how fast it sets out, how much faster it gets with every tick (twice that in the air), how fast it gets at most, and how much slower toward the end. */
    private static final double PUSH = 0.05, GATHERS = 0.009, FASTEST = 0.25, BRAKES = 0.013;
    /** The ball goes round once in so many blocks. Every run is a whole number of blocks long, so it always ends the right way up or on its head, never on an edge. */
    private static final float ROUND = 2;

    /** Where it goes down: from the middle of the topmost block, so many blocks in one direction. */
    record Run(Vec3 top, Direction down, int blocks) {}

    private @Nullable Run run;
    /** How far it has rolled, and for how many ticks it has not got any farther. */
    private double rolled, pace;
    private int stopped;
    private boolean aloft;
    private Vec3 last = Vec3.ZERO;
    /** Only where it is drawn: how far round the ball is, in degrees, now and a tick ago. */
    private float turned, before;

    public FirHedgehog(EntityType<? extends FirHedgehog> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.22).add(Attributes.STEP_HEIGHT, 1).add(Attributes.SAFE_FALL_DISTANCE, 12);
    }

    @Override protected Act[] repertoire() { return new Act[] {EDGE, TOPPLE, ROLL, REST, NOSE, BURST, AGAIN}; }

    @Override public boolean isFood(ItemStack stack) { return stack.is(Items.SWEET_BERRIES) || stack.is(Items.GLOW_BERRIES); }

    @Nullable Run run() { return run; }

    float turned(float partialTick) { return before + (turned - before) * partialTick; }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) turn();
    }

    /** The ball turns as far as it gets and no farther: whoever stops it stops its turning too. If that was on an edge it drops onto the next flat side. */
    private void turn() {
        before = turned;
        if (acts().is(ROLL)) turned += (float) Math.hypot(getX() - xo, getZ() - zo) * 360 / ROUND;
        else if (acts().is(REST) || acts().is(NOSE)) turned -= (turned - Math.round(turned / 90) * 90) * 0.35F;
        else if (!acts().is(BURST)) turned = before = 0;
    }

    // ------------------------------------------------------------------------- a slope
    /** There has to be a slope with a top it can walk to, and nothing in the way down. */
    @Override
    public boolean perform(ServerLevel level) {
        int tried = 0;
        for (int k = 0; k < 40 && tried < 4; k++) {
            BlockPos top = ground(level, blockPosition().offset(random.nextInt(REACH * 2 + 1) - REACH, 0, random.nextInt(REACH * 2 + 1) - REACH), 4, 4);
            if (top == null) continue;
            Direction down = Direction.from2DDataValue(random.nextInt(4));
            for (int side = 0; side < 4; side++, down = down.getClockWise()) {
                Run one = slope(level, top, down);
                if (one == null) continue;
                Direction way = down;
                if (goThen(one.top, one.top.add(way.getStepX(), 0, way.getStepZ()), () -> begin(one))) return true;
                tried++;
                break;
            }
        }
        return false;
    }

    private void begin(Run one) {
        run = one;
        setYRot(one.down.toYRot());
        yBodyRot = yHeadRot = getYRot();
        acts().start(EDGE);
    }

    /** Down by at most one block at a time, never up, and level at the end. The top is the top: behind it nothing is higher. */
    private static @Nullable Run slope(ServerLevel level, BlockPos top, Direction down) {
        if (!open(level, top.relative(down.getOpposite()))) return null;
        BlockPos at = top, before = top;
        for (int k = 1; k <= LONG; k++) {
            BlockPos next = ground(level, at.relative(down), 0, 1);
            if (next == null || !open(level, at.relative(down).above())) break;                                       // it needs room where it comes over the edge, too
            before = at;
            at = next;
            if (k == 2 && at.getY() == top.getY()) return null;                                                      // that is no edge
            if (k >= SHORT && at.getY() == before.getY() && top.getY() - at.getY() >= DROP) return new Run(Vec3.atBottomCenterOf(top), down, k);
        }
        return null;
    }

    /** The place above the ground in this column, so many blocks higher or lower. */
    private static @Nullable BlockPos ground(ServerLevel level, BlockPos p, int up, int down) {
        for (int y = up; y >= -down; y--) {
            BlockPos at = p.above(y);
            if (!open(level, at)) {
                if (y == up && up == 0) return null;
                continue;
            }
            BlockState below = level.getBlockState(at.below());
            if (!below.getCollisionShape(level, at.below()).isEmpty() && !(below.getBlock() instanceof SnowLayerBlock)) return open(level, at.above()) ? at : null;
        }
        return null;
    }

    /** Settled snow is what it is all about. */
    private static boolean open(ServerLevel level, BlockPos p) {
        BlockState state = level.getBlockState(p);
        return state.getFluidState().isEmpty() && (state.getCollisionShape(level, p).isEmpty() || state.getBlock() instanceof SnowLayerBlock && state.getValue(SnowLayerBlock.LAYERS) < 6);
    }

    // ------------------------------------------------------------------------- the scene
    /** Dry feet, the block it stands on, and as long as it only looks the slope as well. Once it is on its way it takes what comes. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        if (!super.goesOn(level, act, gone) || isInWater() || isInLava()) return false;
        if (run == null || act != EDGE && act != TOPPLE) return true;
        BlockPos top = BlockPos.containing(run.top);
        return ground(level, top, 0, 0) != null && (act == TOPPLE || slope(level, top, run.down) != null);
    }

    @Override
    public void brokenOff(ServerLevel level, Act act) {
        if (act == ROLL || act == REST || act == NOSE) fallsApart(level);
        super.brokenOff(level, act);
    }

    @Override protected void letItBe() { run = null; }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean ball = acts().is(ROLL) || acts().is(REST) || acts().is(NOSE), hurt = super.hurtServer(level, source, amount);
        if (!hurt) return false;
        if (ball) fallsApart(level);
        run = null;
        return true;
    }

    /** The snowball is gone from one moment to the next, and one ought to see where to. */
    private void fallsApart(ServerLevel level) {
        playSound(PineLife.OUT.get(), 0.8F, 1.1F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState()), getX(), getY() + 0.5, getZ(), 30, 0.3, 0.3, 0.3, 0.08);
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == EDGE) {
            Vec3 off = run == null ? Vec3.ZERO : run.top.subtract(position()).multiply(1, 0, 1);
            if (gone < SETTLE && off.lengthSqr() > 1.0E-4) move(MoverType.SELF, off.scale(1.0 / (SETTLE - gone)));        // walking is not exact enough for this
            if (gone == 10 || gone == 30) playSound(PineLife.SNIFF.get(), 0.7F, gone == 10 ? 1.3F : 1.1F);
        } else if (act == TOPPLE) {
            if (gone == 1) playSound(PineLife.WHOOPS.get(), 0.9F, 1.3F);
            if (gone % 3 == 1) snow(level, 4, 0.2);
            rolled = 0;
            pace = PUSH;
            stopped = 0;
            aloft = false;
            last = position();
        } else if (act == ROLL) roll(level, gone);
        else if (act == REST) {
            if (gone == 0) {
                playSound(PineLife.THUMP.get(), 0.9F, 0.8F);
                snow(level, 10, 0.4);
            }
        } else if (act == NOSE) {
            if (gone == 8) snow(level, 4, 0.2);
            if (gone == 22 || gone == 32) playSound(PineLife.SNIFF.get(), 0.6F, 1.5F);
        } else if (act == BURST) {
            if (gone != 1) return;
            playSound(PineLife.OUT.get(), 1.0F, 1.0F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState()), getX(), getY() + 0.5, getZ(), 40, 0.35, 0.35, 0.35, 0.1);
            for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < 16 * 16 && !one.isSpectator()) Advances.grant(List.of(one), "nobody_saw_that");
        } else if (act == AGAIN) {
            if (gone == 5) playSound(PineLife.AGAIN.get(), 0.8F, 1.2F);
            if (gone >= 12 && gone < 34 && run != null) Errand.turn(this, run.top);                                  // it lies with its back to where it was
        }
    }

    /** Along the ground as it is: this only says how fast, and the ground says how high. It gathers way, most of all over an edge, and loses it on the last two blocks; when it stands still it rests, whatever the act thinks. */
    private void roll(ServerLevel level, int gone) {
        if (run == null || isInWater() || isInLava()) {
            acts().stop();
            return;
        }
        Vec3 way = Vec3.atLowerCornerOf(run.down.getUnitVec3i());
        rolled += Math.max(0, position().subtract(last).dot(way));
        stopped = gone > 6 && position().subtract(last).multiply(1, 0, 1).lengthSqr() < 1.0E-4 ? stopped + 1 : 0;
        last = position();
        double left = run.blocks - rolled;
        if (stopped > 4 || left < 0.03) {                                                                            // it is there, or something is in the way
            setDeltaMovement(0, getDeltaMovement().y, 0);
            if (onGround()) acts().start(REST);
            return;
        }
        pace = Math.min(Math.min(pace + (onGround() ? GATHERS : 2 * GATHERS), FASTEST), Math.sqrt(2 * BRAKES * left));
        setDeltaMovement(way.x * pace, getDeltaMovement().y, way.z * pace);
        if (aloft && onGround()) {
            snow(level, 8, 0.3);
            playSound(PineLife.THUMP.get(), 0.5F, 1.2F);
        }
        aloft = !onGround();
        if (gone % 4 == 0) {
            snow(level, 5, 0.3);
            playSound(PineLife.ROLL.get(), 0.7F, 1.3F - gone * 0.012F);
        }
    }

    private void snow(ServerLevel level, int count, double wide) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState()), getX(), getY() + 0.1, getZ(), count, wide, 0.05, wide, 0.03);
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        Act next = act == EDGE ? TOPPLE : act == TOPPLE ? ROLL : act == ROLL ? REST : act == REST ? NOSE : act == NOSE ? BURST : act == BURST ? AGAIN : null;
        if (next != null) acts().start(next);
        else if (run != null) {
            Vec3 top = run.top, over = top.add(run.down.getStepX(), 0, run.down.getStepZ());
            run = null;
            goThen(top, over, () -> {});                                                                          // and up it goes, and looks down once more
        }
    }
}
