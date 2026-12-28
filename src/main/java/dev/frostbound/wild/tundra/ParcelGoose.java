package dev.frostbound.wild.tundra;

import dev.frostbound.citadel.Advances;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A goose of the gift tundra. It has seen a great many presents and holds that it can do that as well.
 *
 * <p>It looks at a place and shakes its head, walks to a better one, treads the snow flat, sits down and lays a small parcel. It is very proud of it. Then it notices the bow, tugs at it, and makes it
 * worse. It wants nothing more to do with the matter and walks off.
 */
public class ParcelGoose extends WildAnimal {
    static final Act INSPECT = Act.still("misc.inspect", 48), TREAD = Act.still("misc.tread", 50), LAY = Act.still("misc.lay", 48), TURN = Act.still("misc.turn", 24), PRIDE = Act.still("misc.pride", 36),
        NOTICE = Act.still("misc.notice", 32), TUG = Act.still("misc.tug", 48), SNUB = Act.still("misc.snub", 46);
    private static final int REACH = 9, SETTLE = 8, OUT = 30, TURN_FROM = 3, TURN_TO = 20;
    /** How far behind it the parcel comes to lie, and how much it moves on while it turns round, so that its bill is at the bow. */
    private static final double BEHIND = 0.7, ON = 0.25;
    /** More than so many of them lie about already: somebody has to take them first. And one a day has something in it. */
    static final int ENOUGH = 3, DAY = 24000;

    /** Those it has not looked at yet. */
    private List<Nest> better = List.of();
    private @Nullable Vec3 nest;
    private @Nullable GooseParcel parcel;
    private float before;
    private long fullAgain;

    public ParcelGoose(EntityType<? extends ParcelGoose> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createAnimalAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.STEP_HEIGHT, 1).add(Attributes.SAFE_FALL_DISTANCE, 12);
    }

    @Override protected Act[] repertoire() { return new Act[] {INSPECT, TREAD, LAY, TURN, PRIDE, NOTICE, TUG, SNUB}; }

    @Override public boolean isFood(ItemStack stack) { return stack.is(ItemTags.CHICKEN_FOOD) || stack.is(Items.SWEET_BERRIES); }

    @Nullable GooseParcel parcel() { return parcel; }

    // ------------------------------------------------------------------------- where
    /** A place with room for a goose and, behind it, for what it is going to leave there. */
    private record Nest(Vec3 spot, Direction facing) {}

    /** Two places are needed: one to be turned down, and a better one. */
    @Override
    public boolean perform(ServerLevel level) {
        if (level.getEntitiesOfClass(GooseParcel.class, getBoundingBox().inflate(16)).size() >= ENOUGH) return false;
        List<Nest> good = new ArrayList<>();
        for (int k = 0; k < 30 && good.size() < 4; k++) {
            Nest one = nest(level, getX() + random.nextInt(REACH * 2 + 1) - REACH, getZ() + random.nextInt(REACH * 2 + 1) - REACH);
            if (one != null && one.spot.distanceToSqr(position()) > 6 && good.stream().allMatch(other -> other.spot.distanceToSqr(one.spot) > 8) && canReach(one.spot)) good.add(one);
        }
        if (good.size() < 2) return false;
        for (int k = 0; k < Math.min(3, good.size()); k++) {
            Nest first = good.get(k);
            if (!goThen(first.spot, null, () -> acts().start(INSPECT))) continue;
            good.remove(first);
            better = good;
            return true;
        }
        return false;
    }

    /** Both places have to be ones it can walk to, not only the first: otherwise it turns one down and then has no other. */
    private boolean canReach(Vec3 spot) {
        getNavigation().setMaxVisitedNodesMultiplier(2);
        Path way = getNavigation().createPath(BlockPos.containing(spot), 0, 32);
        getNavigation().resetMaxVisitedNodesMultiplier();
        return way != null && way.canReach();
    }

    private @Nullable Nest nest(ServerLevel level, double x, double z) {
        Vec3 spot = Ground.at(level, x, getY(), z, 2);
        if (spot == null) return null;
        Direction facing = Direction.from2DDataValue(random.nextInt(4));
        for (int k = 0; k < 4; k++, facing = facing.getClockWise()) {
            Vec3 behind = Ground.at(level, spot.x - facing.getStepX(), spot.y, spot.z - facing.getStepZ(), 1), front = Ground.at(level, spot.x + facing.getStepX(), spot.y, spot.z + facing.getStepZ(), 2);
            if (behind != null && front != null && Math.abs(behind.y - spot.y) < 0.01 && Math.abs(front.y - spot.y) < 0.6) return new Nest(spot, facing);
        }
        return null;
    }

    /** This one. */
    private void goOn() {
        for (int k = 0; k < Math.min(3, better.size()); k++) {
            Nest one = better.get(k);
            if (!goThen(one.spot, one.spot.add(one.facing.getStepX(), 0, one.facing.getStepZ()), () -> settle(one))) continue;
            better = List.of();
            return;
        }
    }

    private void settle(Nest one) {
        nest = one.spot;
        face(one.facing.toYRot());
        acts().start(TREAD);
    }

    private void face(float yaw) {
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    // ------------------------------------------------------------------------- the scene
    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act != INSPECT && act != TREAD && act != LAY && act != SNUB && !there()) {     // somebody has been quicker
            letGo();
            acts().start(SNUB);
            return;
        }
        if (act == INSPECT) {
            if (gone == 14 || gone == 34) playSound(TundraLife.MUTTER.get(), 0.7F, gone == 14 ? 1.0F : 0.85F);
        } else if (act == TREAD) {
            Vec3 off = nest == null ? Vec3.ZERO : nest.subtract(position()).multiply(1, 0, 1);
            if (gone < SETTLE && off.lengthSqr() > 1.0E-4) move(MoverType.SELF, off.scale(1.0 / (SETTLE - gone)));        // walking is not exact enough for this
            if (gone % 5 == 0 && gone > 0 && gone <= 20) {                                                                 // whenever a foot comes down
                playSound(TundraLife.TREAD.get(), 0.6F, 1.1F + random.nextFloat() * 0.2F);
                snow(level, 5);
            }
        } else if (act == LAY) {
            if (gone == 14) playSound(TundraLife.MUTTER.get(), 0.6F, 1.2F);
            if (gone == OUT) lay(level);
        } else if (act == TURN) {
            if (gone == 0) before = getYRot();
            float t = Math.clamp((gone - TURN_FROM) / (float) (TURN_TO - TURN_FROM), 0, 1);
            if (gone >= TURN_FROM && gone <= TURN_TO) {
                move(MoverType.SELF, Vec3.directionFromRotation(0, before).scale(ON / (TURN_TO - TURN_FROM + 1)));
                face(before + 180 * t * t * (3 - 2 * t));
                if (gone % 5 == 0) playSound(TundraLife.TREAD.get(), 0.4F, 1.3F);
            }
        } else if (act == PRIDE) {
            if (gone == 12) playSound(TundraLife.PRIDE.get(), 1.0F, 1.0F);
        } else if (act == NOTICE) {
            if (gone == 16) playSound(TundraLife.MUTTER.get(), 0.6F, 0.75F);
        } else if (act == TUG) {
            if (gone == 0) parcel.state(GooseParcel.TUGGED);
            if (gone == 10 || gone == 22 || gone == 27) playSound(TundraLife.TUG.get(), 0.8F, 0.9F + gone * 0.01F);
            if (gone < 46) return;
            parcel.state(GooseParcel.SPOILED);
            if (gone == 46) for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < 16 * 16 && !one.isSpectator()) Advances.grant(List.of(one), "wrapped_with_care");
        } else if (act == SNUB && gone == 30) playSound(TundraLife.HUFF.get(), 0.9F, 1.0F);
    }

    private void lay(ServerLevel level) {
        GooseParcel one = TundraLife.GOOSE_PARCEL.get().create(level, EntitySpawnReason.TRIGGERED);
        if (one == null) return;
        Vec3 at = position().subtract(Vec3.directionFromRotation(0, getYRot()).scale(BEHIND));
        one.snapTo(at.x, at.y, at.z, getYRot() + 180, 0);
        if (!level.noCollision(one) || !Ground.under(level, at)) return;
        boolean full = level.getGameTime() >= fullAgain;
        if (full) fullAgain = level.getGameTime() + DAY;
        one.fill(random.nextInt(GooseParcel.WRAPS.size()), full);
        one.state(GooseParcel.NEW);
        level.addFreshEntity(one);
        parcel = one;
        playSound(TundraLife.LAY.get(), 0.9F, 1.0F);
        snow(level, 8);
    }

    private void snow(ServerLevel level, int count) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState()), getX(), getY() + 0.1, getZ(), count, 0.25, 0.03, 0.25, 0.02);
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == INSPECT) goOn();
        else if (act == SNUB) {
            leave(level);
            parcel = null;
        } else {
            Act next = act == TREAD ? LAY : act == LAY ? parcel == null ? null : TURN : act == TURN ? PRIDE : act == PRIDE ? NOTICE : act == NOTICE ? TUG : SNUB;
            if (next != null) acts().start(next);
        }
    }

    /** Away from it, no matter where to. */
    private void leave(ServerLevel level) {
        Vec3 from = parcel == null ? position() : parcel.position();
        for (int k = 0; k < 6; k++) {
            double a = random.nextDouble() * Math.PI * 2;
            Vec3 to = Ground.at(level, getX() + Math.cos(a) * 6, getY(), getZ() + Math.sin(a) * 6, 2);
            if (to != null && to.distanceToSqr(from) > 25 && goThen(to, null, () -> {})) return;
        }
    }

    // ------------------------------------------------------------------------- what it takes
    /** The parcel lies where it has laid it, and nobody has opened it. */
    private boolean there() { return parcel != null && parcel.isWhole() && parcel.distanceToSqr(this) < 4 && Math.abs(parcel.getY() - getY()) < 0.6; }

    /** As long as nothing lies there yet: the place it has chosen, and the one behind it. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        if (!super.goesOn(level, act, gone) || isInWater()) return false;
        if (nest == null || act != TREAD && (act != LAY || gone >= OUT)) return true;
        Vec3 at = nest.subtract(Vec3.directionFromRotation(0, getYRot())), behind = Ground.at(level, at.x, nest.y, at.z, 1);
        return Ground.under(level, nest) && behind != null && Math.abs(behind.y - nest.y) < 0.01;
    }

    /** A bow it has not got open yet is as good as new. */
    private void letGo() {
        if (parcel != null && parcel.state() == GooseParcel.TUGGED) parcel.state(GooseParcel.LIES);
        parcel = null;
    }

    @Override
    protected void letItBe() {
        better = List.of();
        nest = null;
        letGo();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt) letItBe();
        return hurt;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putLong("full_again", fullAgain);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        fullAgain = input.getLongOr("full_again", 0);
    }
}
