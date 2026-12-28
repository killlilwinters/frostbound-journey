package dev.frostbound.wild.toybox;

import dev.frostbound.citadel.Advances;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A wooden duck on wheels, with three small ones on a string behind it. Nobody pulls it any more; it has learned to do that itself. When it sees a long level stretch, best of all ice, it counts its
 * children, takes a run, and brakes at the end. It has never told them about the braking.
 */
public class PullAlongDuck extends WildAnimal {
    static final Act COUNT = Act.still("misc.count", 40), DASH = Act.still("misc.dash", 24), BRAKE = Act.still("misc.brake", 16), PILEUP = Act.still("misc.pileup", 36), SORT = Act.still("misc.sort", 68);
    /** How many blocks have to be free and level for it, how far it looks round for them, how fast it runs. */
    private static final int RUN = 8, REACH = 9;
    private static final double FAST = 0.27;
    /** The tick on which the last one lands. */
    private static final int LANDS = 24;

    private Vec3 way = Vec3.ZERO, mark = Vec3.ZERO;
    private int ran;
    /** Where the small ones are is only of interest to whoever draws them. */
    final Ducklings row = new Ducklings();

    public PullAlongDuck(EntityType<? extends PullAlongDuck> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.22).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override protected Act[] repertoire() { return new Act[] {COUNT, DASH, BRAKE, PILEUP, SORT}; }

    @Override public boolean isFood(ItemStack stack) { return stack.is(Items.WHEAT_SEEDS) || stack.is(Items.BREAD); }

    /** Looks for a stretch without a step or an obstacle; the one with the most ice wins. */
    @Override
    public boolean perform(ServerLevel level) {
        if (!onGround()) return false;
        BlockPos best = null;
        Direction where = Direction.NORTH;
        int most = -1;
        for (int k = 0; k < 14 && most < RUN - 2; k++) {
            BlockPos start = ground(level, k == 0 ? blockPosition() : blockPosition().offset(random.nextInt(2 * REACH + 1) - REACH, 0, random.nextInt(2 * REACH + 1) - REACH));
            if (start == null) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int ice = stretch(level, start, d);
                if (ice <= most) continue;
                most = ice;
                best = start;
                where = d;
            }
        }
        if (best == null) return false;
        Vec3 start = Vec3.atBottomCenterOf(best), to = where.getUnitVec3();
        return errand().begin(start, start.add(to), 0.3, 1.1, 200, () -> {
            way = to;
            mark = start;
            ran = 0;
            acts().start(COUNT);
        }, this::letItBe);
    }

    private static @Nullable BlockPos ground(ServerLevel level, BlockPos p) {
        for (int up = 2; up >= -3; up--) if (stands(level, p.above(up))) return p.above(up);
        return null;
    }

    private static boolean stands(ServerLevel level, BlockPos p) {
        BlockState below = level.getBlockState(p.below());
        return free(level, p) && free(level, p.above()) && below.isFaceSturdy(level, p.below(), Direction.UP);
    }

    private static boolean free(ServerLevel level, BlockPos p) { return level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getFluidState(p).isEmpty(); }

    /** How many blocks of ice lie along it, or -1 if it is no good. */
    private static int stretch(ServerLevel level, BlockPos start, Direction d) {
        int ice = 0;
        for (int k = 0; k <= RUN; k++) {
            BlockPos p = start.relative(d, k);
            if (!stands(level, p)) return -1;
            if (level.getBlockState(p.below()).is(BlockTags.ICE)) ice++;
        }
        return ice;
    }

    /** Is there floor and nothing else a little way ahead? */
    private boolean clear(ServerLevel level) {
        AABB there = getBoundingBox().move(way.scale(0.7)).deflate(0.02);
        return level.noCollision(this, there) && !level.noCollision(this, there.move(0, -0.6, 0));
    }

    /** Only this one row of blocks is known to be free, and a path ends anywhere near its beginning: the last bit onto the middle of it is shuffled. */
    private void line(ServerLevel level) {
        Vec3 aside = mark.subtract(position()).multiply(0.35, 0, 0.35);
        if (level.noCollision(this, getBoundingBox().move(aside).deflate(0.02))) setDeltaMovement(aside.x, getDeltaMovement().y, aside.z);
        float yaw = (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90;
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    private void roll(double how) { setDeltaMovement(way.x * how, getDeltaMovement().y, way.z * how); }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == COUNT) {
            if (gone < 9) line(level);
            if (gone == 9 || gone == 16 || gone == 23) playSound(ToyboxLife.QUACK.get(), 0.8F, 1.0F);
            if (gone == 11 || gone == 18 || gone == 25) playSound(ToyboxLife.PEEP.get(), 0.8F, 0.9F + (gone - 11) * 0.012F);
        } else if (act == DASH) {
            if (!clear(level)) {
                acts().start(BRAKE);
                return;
            }
            if (gone < 3) return;
            ran++;
            roll(Math.min(FAST, 0.09 * (gone - 2)));
            if (gone % 3 == 0) playSound(ToyboxLife.ROLL.get(), 0.7F, 0.9F + gone * 0.012F);
            if (gone % 2 == 0) shavings(level, 2);
        } else if (act == BRAKE) {
            if (gone == 0) playSound(ToyboxLife.BRAKE.get(), 1.0F, 1.0F);
            if (gone < 12) {
                if (clear(level)) roll(FAST * Math.pow(0.8, gone));
                shavings(level, 4);
            }
        } else if (act == PILEUP) {
            if (gone == 2 || gone == 7 || gone == 12) playSound(ToyboxLife.BUMP.get(), 0.9F, 0.9F + gone * 0.03F);
            if (gone == LANDS) {
                playSound(ToyboxLife.BUMP.get(), 1.0F, 0.8F);
                playSound(ToyboxLife.QUACK.get(), 1.0F, 1.3F);
                for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < 16 * 16 && !one.isSpectator()) Advances.grant(List.of(one), "no_brakes");
            }
        } else if (act == SORT) {
            if (gone == 34) playSound(ToyboxLife.QUACK.get(), 0.9F, 0.75F);
            if (gone == 39) playSound(ToyboxLife.PEEP.get(), 0.9F, 0.8F);
            if (gone == 48 || gone == 51) playSound(ToyboxLife.BUMP.get(), 0.4F, 1.4F);
        }
    }

    /** What the wheels throw up: snow, or splinters of ice. */
    private void shavings(ServerLevel level, int count) {
        BlockState on = level.getBlockState(getOnPos());
        if (!on.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, on), getX(), getY() + 0.1, getZ(), count, 0.25, 0.05, 0.25, 0.05);
    }

    /** After three steps there is nothing to run into: then it only stops. */
    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == COUNT) acts().start(DASH);
        else if (act == DASH) acts().start(BRAKE);
        else if (act == BRAKE && ran > 12) acts().start(PILEUP);
        else if (act == PILEUP) acts().start(SORT);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) row.tick(this);
    }

    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(ToyboxLife.ROLL.get(), 0.18F, 1.0F); }

}
