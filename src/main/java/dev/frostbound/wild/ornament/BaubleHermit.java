package dev.frostbound.wild.ornament;

import com.geckolib.animation.RawAnimation;
import dev.frostbound.citadel.Advances;
import dev.frostbound.registry.ModItems;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Other hermit crabs live in snail shells. There are no snails up here, but there are baubles. Two of them meet, show each other what they have got, and knock on it, and what the other one has is always nicer. So they
 * look round whether anybody is watching, get out, stand there for a moment with nothing on, run past each other, and get in again. Then they part. And then both of them stop and look back.
 */
public class BaubleHermit extends WildAnimal {
    static final Act SHOW = Act.still("misc.show", 44), TAP = Act.still("misc.tap", 44), COVET = Act.still("misc.covet", 26), GLANCE = Act.still("misc.glance", 30), OUT = Act.still("misc.out", 30),
        BASHFUL = Act.still("misc.bashful", 28), IN = Act.still("misc.in", 28), FIT = Act.still("misc.fit", 40), LOOK_BACK = Act.still("misc.look_back", 66);
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(BaubleHermit.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> BARE = SynchedEntityData.defineId(BaubleHermit.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation NOTHING_ON = RawAnimation.begin().thenLoop("misc.bare");
    /** How far away the other one may be, how far apart they stand, and how far to the side they jump. */
    private static final double MEET = 14, APART = 0.72, ASIDE = 0.8;
    /** Tick of {@link #OUT} in which it comes off, ticks of {@link #IN} in which it jumps and in which it is inside. */
    private static final int POP = 23, HOP = 7, INSIDE = 16;
    /** Ticks of {@link #TAP} in which its claw is on the glass: by then the other one has turned round. */
    private static final int KNOCK = 19, KNOCKS = 27;

    private @Nullable Swap swap;
    /** What it is about to get into. */
    private @Nullable HermitBauble wanted;
    /** Where it has jumped off. */
    private Vec3 from = Vec3.ZERO;

    public BaubleHermit(EntityType<? extends BaubleHermit> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.ARMOR, 4).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.STEP_HEIGHT, 1).add(Attributes.SAFE_FALL_DISTANCE, 8);
    }

    @Override protected Act[] repertoire() { return new Act[] {SHOW, TAP, COVET, GLANCE, OUT, BASHFUL, IN, FIT, LOOK_BACK}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(COLOR, 0);
        data.define(BARE, false);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new FindBauble());
    }

    public Bauble color() { return Bauble.of(entityData.get(COLOR)); }

    public void color(Bauble color) { entityData.set(COLOR, color.ordinal()); }

    /** It has nothing on. */
    public boolean isBare() { return entityData.get(BARE); }

    boolean swapping() { return swap != null; }

    @Override protected RawAnimation loop() { return isBare() ? NOTHING_ON : IDLE; }

    @Override public boolean isFood(ItemStack stack) { return stack.is(ModItems.CRYSTAL_BERRIES); }

    @Override public boolean isPushable() { return swap == null && super.isPushable(); }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        color(Bauble.of(random.nextInt(Bauble.values().length)));
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        AgeableMob young = super.getBreedOffspring(level, other);
        if (young instanceof BaubleHermit one) one.color(other instanceof BaubleHermit second && random.nextBoolean() ? second.color() : color());
        return young;
    }

    // ------------------------------------------------------------------------- the scene
    @Override protected boolean inTheMood() { return super.inTheMood() && free(); }

    private boolean free() { return swap == null && !isBare(); }

    /** It takes two, and a level place of three by three blocks that both of them can walk to. */
    @Override
    public boolean perform(ServerLevel level) {
        if (!free()) return false;
        BaubleHermit other = level.getEntitiesOfClass(BaubleHermit.class, getBoundingBox().inflate(MEET, 5, MEET),
            o -> o != this && o.isAlive() && o.free() && !o.isBaby() && !o.acts().busy() && !o.errand().busy() && !o.isLeashed() && !o.isInLove() && o.getLastHurtByMob() == null).stream()
            .min(Comparator.comparingDouble(o -> distanceToSqr(o) + (o.color() == color() ? 60 : 0))).orElse(null);                        // rather one that has got something else
        if (other == null) return false;
        BlockPos middle = BlockPos.containing(position().add(other.position()).scale(0.5));
        int tried = 0;
        for (BlockPos p : BlockPos.withinBoxByManhattanDistance(middle, 4, 2, 4)) {
            if (!level(level, p)) continue;
            Direction way = Math.abs(other.getX() - getX()) > Math.abs(other.getZ() - getZ()) ? (other.getX() > getX() ? Direction.EAST : Direction.WEST) : other.getZ() > getZ() ? Direction.SOUTH : Direction.NORTH;
            if (new Swap(this, other, Vec3.atBottomCenterOf(p), way).begin()) return true;
            if (++tried == 3) return false;
        }
        return false;
    }

    /** Is this the middle of a level place? */
    private static boolean level(ServerLevel level, BlockPos middle) {
        for (BlockPos p : BlockPos.betweenClosed(middle.offset(-1, 0, -1), middle.offset(1, 0, 1))) {
            BlockState under = level.getBlockState(p.below());
            if (!under.isFaceSturdy(level, p.below(), Direction.UP) || !level.getBlockState(p).getCollisionShape(level, p).isEmpty() || !level.getFluidState(p).isEmpty()
                || !level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()) return false;
        }
        return true;
    }

    @Override
    protected void letItBe() {
        if (swap != null) swap.end();
    }

    /** A level place for two, and the bauble it is after: somebody may have broken it. Then it is over for both, and whoever has nothing on looks for another one. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        return super.goesOn(level, act, gone) && (act != IN || wanted == null || !wanted.isRemoved()) && (swap == null || swap.stands(level));
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && swap != null) swap.end();
        return hurt;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (swap != null) swap.tick(level, this);
    }

    /** What the two of them have agreed on. The first one keeps the time. As soon as one of them is gone, hurt or on its way elsewhere it is over for both. */
    private static final class Swap {
        private static final Act[][] PARTS = {{SHOW, TAP}, {TAP, SHOW}, {COVET, COVET}, {GLANCE, GLANCE}, {OUT, OUT}, {BASHFUL, BASHFUL}, null, {IN, IN}, {FIT, FIT}, null, {LOOK_BACK, LOOK_BACK}};
        private static final int CROSS = 6, DRESS = 7, PART = 9;

        private final BaubleHermit[] both;
        private final BlockPos place;
        private final Vec3[] spots = new Vec3[2], beside = new Vec3[2], before = new Vec3[2];
        private final float[] yaws = new float[2];
        private final HermitBauble[] left = new HermitBauble[2];
        private final boolean[] here = new boolean[2];
        private int part = -1, clock;

        Swap(BaubleHermit one, BaubleHermit other, Vec3 middle, Direction way) {
            both = new BaubleHermit[] {one, other};
            place = BlockPos.containing(middle);
            for (int k = 0; k < 2; k++) {
                Direction to = k == 0 ? way : way.getOpposite();
                spots[k] = middle.relative(to, -APART);
                beside[k] = spots[k].relative(to.getClockWise(), ASIDE);
                before[k] = middle.relative(to, APART - 0.3).relative(to.getClockWise(), ASIDE);                       // a little in front of the other one's bauble: one gets in backward
                yaws[k] = to.toYRot();
            }
        }

        boolean begin() {
            for (int k = 0; k < 2; k++) {
                BaubleHermit one = both[k];
                one.swap = this;
                int me = k;
                if (one.errand().begin(spots[k], spots[1 - k], 0.35, 1.1, 320, () -> here[me] = true, one::letItBe)) continue;
                for (BaubleHermit h : both) {
                    h.swap = null;
                    h.errand().forget();
                    h.getNavigation().stop();
                }
                return false;
            }
            return true;
        }

        /** Is their place still as it was, and is there still a bauble for whoever has nothing on? */
        boolean stands(ServerLevel level) {
            for (int k = 0; k < 2; k++) if (left[k] != null && left[k].isRemoved() && both[1 - k].isBare()) return false;
            return part >= PART || level(level, place);
        }

        void tick(ServerLevel level, BaubleHermit asks) {
            for (BaubleHermit h : both) {
                if (h.isAlive() && !h.isRemoved() && h.swap == this) continue;
                end();
                return;
            }
            if (asks != both[0]) return;
            clock++;
            Act[] now = part < 0 ? null : PARTS[part];
            if (part == CROSS && !stands(level)) {
                end();
                return;
            }
            if (now == null) {
                for (int k = 0; k < 2; k++) if (here[k]) wait(k);
                if (here[0] && here[1]) next(level);
                return;
            }
            for (int k = 0; k < 2; k++) {
                BaubleHermit h = both[k];
                if (part < PART) h.setYRot(h.yBodyRot = h.yHeadRot = part < DRESS ? yaws[k] : yaws[1 - k]);
                Vec3 to = part < 4 ? spots[k] : part == 5 ? beside[k] : null;
                if (to != null) nudge(h, to);
            }
            if (clock >= now[0].ticks() && !both[0].acts().busy() && !both[1].acts().busy()) next(level);
        }

        /** Whoever is there first does not stroll off again. */
        private void wait(int k) {
            both[k].getNavigation().stop();
            if (part < 0) nudge(both[k], spots[k]);
        }

        /** The last hand's breadth, so that they stand just right. */
        private static void nudge(BaubleHermit h, Vec3 to) {
            Vec3 off = to.subtract(h.position()).multiply(1, 0, 1);
            if (off.lengthSqr() > 0.0004) h.move(MoverType.SELF, off.scale(Math.min(1, 0.07 / off.length())));
        }

        private void next(ServerLevel level) {
            part++;
            clock = 0;
            here[0] = here[1] = false;
            if (part == PARTS.length) {
                end();
                return;
            }
            Act[] acts = PARTS[part];
            if (acts != null) {
                for (int k = 0; k < 2; k++) both[k].acts().start(acts[k]);
                return;
            }
            for (int k = 0; k < 2; k++) {
                BaubleHermit h = both[k];
                int me = k;
                if (part == CROSS) {                                                                                // past each other, each to where the other one lived
                    HermitBauble mine = h.wanted = left[1 - k];
                    Vec3 back = before[k].add(Vec3.directionFromRotation(0, yaws[1 - k]).scale(4));                 // and there it turns its back to it
                    if (mine == null || mine.isRemoved() || !h.errand().begin(before[k], back, 0.3, 1.25, 100, () -> here[me] = true, h::letItBe)) {
                        end();
                        return;
                    }
                } else {                                                                                            // and then they go their ways, if there is one
                    Vec3 off = Vec3.directionFromRotation(0, yaws[k]).scale(2.2).add(h.position());
                    BlockPos at = BlockPos.containing(off);
                    boolean firm = level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP) && level.getBlockState(at).getCollisionShape(level, at).isEmpty();
                    if (!firm || !h.errand().begin(Vec3.atBottomCenterOf(at), null, 0.7, 1, 80, () -> here[me] = true, () -> here[me] = true)) here[me] = true;
                }
            }
        }

        void end() {
            for (BaubleHermit h : both) {
                if (h.swap != this) continue;
                h.swap = null;
                if (h.errand().busy()) {
                    h.errand().forget();
                    h.getNavigation().stop();
                }
                if (h.acts().busy() && !(h.acts().is(IN) && h.wanted != null)) h.acts().stop();
            }
        }
    }

    // ------------------------------------------------------------------------- what happens in each part
    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == TAP && (gone == KNOCK || gone == KNOCKS) && swap != null) {
            BaubleHermit other = swap.both[swap.both[0] == this ? 1 : 0];
            other.playSound(OrnamentLife.RING.get(), 0.9F, other.color().note);
            level.sendParticles(ParticleTypes.NOTE, other.getX(), other.getY() + 1, other.getZ(), 0, other.color().ordinal() / 6.0, 0, 0, 1);
        } else if (act == OUT) {
            if (gone == 3 || gone == 10 || gone == 17) playSound(OrnamentLife.TUG.get(), 0.6F, 0.9F + gone * 0.02F);
            if (gone == POP) getOut(level);
        } else if (act == IN) {
            if (gone == INSIDE) getIn(level);
            else if (gone >= HOP && gone < INSIDE && wanted != null) leap(gone);
            else if (gone == HOP) setDeltaMovement(0, 0.25, 0);
        } else if (act == FIT && gone == 6) {
            playSound(OrnamentLife.RING.get(), 0.7F, color().note);
            for (ServerPlayer one : level.players()) if (swap != null && one.distanceToSqr(this) < 16 * 16 && !one.isSpectator()) Advances.grant(List.of(one), "fair_exchange");
        }
    }

    private void getOut(ServerLevel level) {
        HermitBauble shell = OrnamentLife.HERMIT_BAUBLE.get().create(level, EntitySpawnReason.TRIGGERED);
        if (shell == null || isBare()) return;
        shell.color(color());
        shell.snapTo(getX(), getY(), getZ(), yBodyRot, 0);
        level.addFreshEntity(shell);
        entityData.set(BARE, true);
        playSound(OrnamentLife.POP.get(), 0.9F, 1);
        Vec3 aside = Vec3.directionFromRotation(0, yBodyRot + 90).scale(0.15);
        setDeltaMovement(aside.x, 0.3, aside.z);
        if (swap != null) swap.left[swap.both[0] == this ? 0 : 1] = shell;
    }

    /** In a curve round to the front of the bauble and backward into it, so that it sits when it lands. */
    private void leap(int gone) {
        if (wanted == null) return;
        if (gone == HOP) from = position();
        double u = (gone - HOP + 1) / (double) (INSIDE - HOP), v = 1 - u;
        Vec3 to = wanted.position(), front = to.add(Vec3.directionFromRotation(0, wanted.getYRot()).scale(0.3));
        Vec3 at = from.scale(v * v).add(front.scale(2 * u * v)).add(to.scale(u * u)).add(0, 1.7 * u * v, 0);
        setDeltaMovement(Vec3.ZERO);
        move(MoverType.SELF, at.subtract(position()));
        fallDistance = 0;
        setYRot(yBodyRot + Mth.wrapDegrees(wanted.getYRot() - yBodyRot) / (INSIDE - gone));
        yBodyRot = yHeadRot = getYRot();
    }

    /** Into the one it wanted; and if there is none, it has found another one under the snow. There are enough of them up here. */
    private void getIn(ServerLevel level) {
        if (wanted != null && !wanted.isRemoved()) {
            color(wanted.color());
            if (level.noCollision(this, getBoundingBox().move(wanted.position().subtract(position())).deflate(0.05))) setPos(wanted.position());
            wanted.discard();
        } else {
            color(Bauble.of(random.nextInt(Bauble.values().length)));
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.SNOW_BLOCK.defaultBlockState()), getX(), getY() + 0.2, getZ(), 24, 0.3, 0.1, 0.3, 0.08);
        }
        wanted = null;
        entityData.set(BARE, false);
        setDeltaMovement(Vec3.ZERO);
        playSound(OrnamentLife.POP.get(), 0.7F, 0.7F);
    }

    /** One that has been frightened out of its bauble has nothing else on its mind. */
    private final class FindBauble extends Goal {
        private static final int GIVES_UP = 240;
        private int time;

        FindBauble() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override public boolean canUse() { return isBare() && swap == null && !acts().busy() && onGround(); }
        @Override public void start() { time = 0; }
        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void tick() {
            if (time++ % 20 == 0 || wanted != null && wanted.isRemoved()) {
                wanted = level().getEntitiesOfClass(HermitBauble.class, getBoundingBox().inflate(16, 6, 16), b -> !b.isRemoved()).stream().min(Comparator.comparingDouble(BaubleHermit.this::distanceToSqr)).orElse(null);
                if (wanted != null) getNavigation().moveTo(wanted, 1.5);
            }
            if (time > GIVES_UP) wanted = null;
            else if (wanted == null || distanceToSqr(wanted) > 1.2) return;
            getNavigation().stop();
            acts().start(IN);
        }
    }

    // ------------------------------------------------------------------------- the rest of it
    /** The glass is its own. Half the time it does not survive either. */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean byPlayer) {
        super.dropCustomDeathLoot(level, source, byPlayer);
        if (!isBare() && random.nextBoolean()) spawnAtLocation(level, color().glass());
    }

    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(OrnamentLife.SCUTTLE.get(), 0.12F, isBare() ? 1.5F : 1.1F); }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("bauble", entityData.get(COLOR));
        output.putBoolean("bare", isBare());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        color(Bauble.of(input.getIntOr("bauble", 0)));
        entityData.set(BARE, input.getBooleanOr("bare", false));
    }
}
