package dev.frostbound.wild.cathedral;

import com.geckolib.animation.RawAnimation;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.WildMonster;
import dev.frostbound.wild.glacier.Footing;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * It sits on a ledge and is made of stone, as all of them are. Only: everything else up there has been frozen for a long time, and from this one it drips.
 *
 * <p>It was made to spit what the roof could not hold, and it does that still, the way a mason does it: first the gutter, then the water. With a thin jet it draws a wall of ice round whoever stands there, from behind them down the one
 * side and then down the other, open toward itself. Then it swallows, and pours. Before the wall there is a ring on the ground, and whoever leaves it is out of it. Whoever does not can run toward the spout, break the ice, or melt it. And if a friend throws
 * something into its mouth while it fills, it chokes, and comes down from its ledge.
 */
public class Downspout extends WildMonster {
    static final Act WAKE = Act.still("misc.wake", 24), SWELL = Act.still("attack.swell", 32), GUTTER = Act.still("attack.gutter", 28), GULP = Act.still("attack.gulp", 20), FLUSH = Act.still("attack.flush", 24),
        CHOKE = Act.still("misc.choke", 64), LEAP = Act.still("misc.leap", 20), BITE = Act.moving("attack.bite", 12);
    /** So far it is lifted over its edge when it chokes; the least that is enough. */
    private static final double[] TOPPLES = {0.12, 0.25, 0.45, 0.7};
    /** Dark enough to be seen on snow. */
    private static final net.minecraft.core.particles.DustParticleOptions WET = new net.minecraft.core.particles.DustParticleOptions(0x55737D, 1);
    private static final RawAnimation SIT = RawAnimation.begin().thenLoop("misc.sit");
    private static final EntityDataAccessor<Boolean> SITS = SynchedEntityData.defineId(Downspout.class, EntityDataSerializers.BOOLEAN), FALLEN = SynchedEntityData.defineId(Downspout.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Optional<BlockPos>> AIM = SynchedEntityData.defineId(Downspout.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);

    /** Until this tick of the first act it still turns after its victim, and so many degrees a tick at most: it is of stone. */
    static final int FIXED = 16;
    static final float GRINDS = 12;
    /** The wall stands between these two circles; the water is inside of the smaller one. */
    static final double INNER = 1.6, OUTER = 2.6, POOL = 1.9;
    /** In degrees, to both sides: so wide it leaves the wall open toward itself. */
    private static final double OPEN = 50;
    /** For how long a wall stands after it has been built, in ticks: until the water is through, and three seconds more. */
    static final int STANDS = 130;
    private static final int FIRST = 4, SECOND = 16, FORGETS = 120;
    private static final double NEAR = 11, TIMES = 0.9;
    /** So much in one act and it swallows the wrong way, even without a snowball. */
    private static final float ENOUGH = 5;

    private @Nullable BlockPos home;
    private float homeYaw;
    private final List<BlockPos> built = new ArrayList<>();
    private List<BlockPos> cells = List.of();
    private Vec3 from = Vec3.ZERO, to = Vec3.ZERO;
    private double hop;
    /** Whom all of this is for. */
    private @Nullable LivingEntity whom;
    private float felt;
    private int alone;

    public Downspout(EntityType<? extends Downspout> type, Level level) {
        super(type, level);
        xpReward = 10;
    }

    static AttributeSupplier.Builder traits() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.ARMOR, 4).add(Attributes.ATTACK_DAMAGE, 3.5).add(Attributes.MOVEMENT_SPEED, 0.23).add(Attributes.FOLLOW_RANGE, 18)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override protected Act[] repertoire() { return new Act[] {WAKE, SWELL, GUTTER, GULP, FLUSH, CHOKE, LEAP, BITE}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(SITS, false);
        data.define(FALLEN, false);
        data.define(AIM, Optional.empty());
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new Goal() {                                                                      // on its ledge it stays where it is, whether it is awake or not
            { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP)); }
            @Override public boolean canUse() { return sits() || perched(); }
            @Override public void start() { getNavigation().stop(); }
        });
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.1, true));
    }

    @Override protected int rest() { return 130 + random.nextInt(50); }

    /** Like any other of its kind: not a breath. */
    public boolean sits() { return entityData.get(SITS); }

    /** It has come down with the piece of cornice it was carved on, and lies in the snow. */
    public boolean fallen() { return entityData.get(FALLEN); }

    /** Under whom the jet goes down, or null. */
    public @Nullable BlockPos aim() { return entityData.get(AIM).orElse(null); }

    @Nullable BlockPos home() { return home; }
    List<BlockPos> built() { return built; }

    boolean perched() { return home != null && position().distanceToSqr(Vec3.atBottomCenterOf(home)) < 0.5; }

    @Override protected RawAnimation loop() { return sits() ? SIT : IDLE; }

    // ------------------------------------------------------------------------- its place
    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        if (reason != EntitySpawnReason.SPAWN_ITEM_USE && reason != EntitySpawnReason.COMMAND) settle(level.getLevel());
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    /** On the nearest ledge, as if it had been there for four hundred years; or in the snow, as if it had come down in the last storm. */
    void settle(ServerLevel level) {
        Ledge.Seat seat = Ledge.find(level, blockPosition(), 14, this);
        if (seat != null) {
            home = seat.at();
            homeYaw = seat.out().toYRot();
            snapTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, homeYaw, 0);
        }
        sit(seat == null);
    }

    private void sit(boolean onTheGround) {
        entityData.set(SITS, true);
        entityData.set(FALLEN, onTheGround);
        entityData.set(AIM, Optional.empty());
        if (!onTheGround) setYRot(homeYaw);
        setXRot(0);
        yBodyRot = yHeadRot = getYRot();
        setDeltaMovement(Vec3.ZERO);
        getNavigation().stop();
    }

    private void wake() {
        if (!sits()) return;
        entityData.set(SITS, false);
        acts().start(WAKE);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        LivingEntity target = getTarget();
        boolean somebody = target != null && target.isAlive();
        if (sits()) {
            if (home != null && !fallen() && !Ledge.masonry(level.getBlockState(home.below())) && level.getBlockState(home.below()).isAir()) wake();        // somebody has taken its ledge away
            if (somebody && distanceToSqr(target) < NEAR * NEAR * 1.6 && distanceTo(target) < NEAR + 3) wake();
            else if (tickCount % 50 == 7) drip(level);
            return;
        }
        if (acts().busy()) return;
        alone = somebody ? 0 : alone + 1;
        if (somebody) {
            if (perched()) {
                turn(target.position(), 8);
                Vec3 off = target.position().subtract(position());
                if (tickCount % 10 == 0 && off.horizontalDistance() < 3.4 && off.y < -2) down(level, target);
            }
        } else if (alone > FORGETS && perched()) {
            if (turn(homeYaw, 5)) sit(false);
        } else if (alone > FORGETS && !errand().busy() && alone % 40 == 1) back(level);
    }

    /** The only thing that gives it away. */
    private void drip(ServerLevel level) {
        Vec3 mouth = mouth();
        level.sendParticles(ParticleTypes.FALLING_WATER, mouth.x, mouth.y - 0.25, mouth.z, 2, 0.03, 0, 0.03, 0);
        playSound(CathedralLife.DRIP.get(), 0.9F, 0.9F + random.nextFloat() * 0.2F);
    }

    /** Somebody stands right below, where it cannot spit. */
    private void down(ServerLevel level, LivingEntity target) {
        Vec3 spot = Ledge.below(level, this, position(), target.position(), 1.4, 3.5, false);
        if (spot != null) leap(spot);
    }

    /** Nobody is there anymore. Up again, or else it stays where it is and is a stone. */
    private void back(ServerLevel level) {
        if (home != null && level.getBlockState(home.below()).isFaceSturdy(level, home.below(), net.minecraft.core.Direction.UP)) {
            Vec3 ledge = Vec3.atBottomCenterOf(home), foot = Vec3.atBottomCenterOf(new BlockPos(home.getX(), blockPosition().getY(), home.getZ()));
            Vec3 spot = alone > FORGETS + 200 ? null : Ledge.below(level, this, ledge, foot, 1.5, 5, true);
            if (spot != null && goThen(spot, ledge, 1, () -> {
                if (Ledge.clear(level, this, position(), ledge)) leap(ledge);
            })) return;
        }
        if (!onGround()) return;
        home = null;
        sit(true);
    }

    private void leap(Vec3 where) {
        from = position();
        to = where;
        acts().start(LEAP);
        playSound(CathedralLife.LEAP.get(), 1, 1);
    }

    @Override public boolean isNoGravity() { return acts() != null && acts().is(LEAP) || super.isNoGravity(); }
    @Override public boolean causeFallDamage(double distance, float by, DamageSource source) { return false; }
    @Override public boolean isPushable() { return !sits() && !perched() && super.isPushable(); }

    private void turn(Vec3 to, float most) {
        float want = (float) (Mth.atan2(to.z - getZ(), to.x - getX()) * Mth.RAD_TO_DEG) - 90;
        turn(want, most);
        double flat = Math.hypot(to.x - getX(), to.z - getZ());
        setXRot((float) Math.clamp(-Mth.atan2(to.y + 0.4 - getY() - 0.8, flat) * Mth.RAD_TO_DEG, -15, 40));
    }

    /** @return does it look there now? */
    private boolean turn(float want, float most) {
        setYRot(Mth.approachDegrees(getYRot(), want, most));
        yBodyRot = yHeadRot = getYRot();
        return Math.abs(Mth.wrapDegrees(want - getYRot())) < 0.5F;
    }

    public Vec3 mouth() { return position().add(Vec3.directionFromRotation(0, getYRot()).scale(1.3)).add(0, 0.72, 0); }

    // ------------------------------------------------------------------------- the attack
    @Override
    protected boolean ready(LivingEntity target) {
        if (sits()) return false;
        double far = target.position().subtract(position()).horizontalDistance();
        return far > 3.2 && far < 12 && Math.abs(target.getY() - getY()) < 14 && hasLineOfSight(target);
    }

    @Override
    public boolean perform(ServerLevel level) {
        LivingEntity target = getTarget();
        if (target == null || sits() || !(perched() || onGround())) return false;
        BlockPos under = under(level, target);
        if (under == null) return false;
        aimAt(under);
        whom = target;
        felt = 0;
        acts().start(SWELL);
        playSound(CathedralLife.SWELL.get(), 1.4F, 1);
        return true;
    }

    /** For nobody it draws no wall and pours no water. Whoever has only stepped aside is still there. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        return super.goesOn(level, act, gone) && (!full() && act != FLUSH || whom != null && whom.isAlive() && !whom.isRemoved() && whom.level() == level && canAttack(whom) && whom.distanceToSqr(this) < 24 * 24);
    }

    /** Its ledge is gone, or its victim: no water comes, and the ice melts. */
    @Override
    protected void letItBe() {
        entityData.set(AIM, Optional.empty());
        whom = null;
        if (level() instanceof ServerLevel level) Gutter.melt(level, List.copyOf(built));
        built.clear();
    }

    /** The block somebody stands in, or falls to. */
    private static @Nullable BlockPos under(ServerLevel level, LivingEntity one) { return dev.frostbound.wild.tinsel.Footing.near(level, one.blockPosition(), 1, 3, 2); }

    private void aimAt(BlockPos at) {
        entityData.set(AIM, Optional.of(at));
        turn(Vec3.atBottomCenterOf(at), GRINDS);
    }

    /** Where the wall goes: from behind them down the one side, and then down the other. Toward the spout it is open, and three blocks wide. */
    static List<BlockPos> ring(BlockPos middle, Vec3 spout) {
        double front = Math.atan2(spout.z - middle.getZ() - 0.5, spout.x - middle.getX() - 0.5);
        record Cell(BlockPos at, double off) {}
        List<Cell> all = new ArrayList<>();
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            double r = Math.hypot(dx, dz), off = Mth.wrapDegrees(Math.toDegrees(Math.atan2(dz, dx) - front));
            if (r >= INNER && r < OUTER && Math.abs(off) > OPEN) all.add(new Cell(middle.offset(dx, 0, dz), off));
        }
        all.sort(Comparator.<Cell>comparingInt(c -> c.off > 0 || c.off < -179 ? 0 : 1).thenComparingDouble(c -> -Math.abs(c.off)));
        return all.stream().map(Cell::at).toList();
    }

    /** So many ticks for each piece of it. */
    static int each(int cells) { return Math.max(1, 22 / Math.max(1, cells)); }

    /** Where the thin jet comes down: on the piece of the wall that is just growing, from one to the next, so that one sees it draw. Null when it has not begun yet, or is done. */
    static @Nullable Vec3 draws(BlockPos aim, Vec3 spout, float gone) {
        List<BlockPos> cells = ring(aim, spout);
        double at = (gone - 2) / each(cells.size());
        if (gone < 1 || at > cells.size() + 1) return null;
        at = Math.clamp(at, 0, cells.size() - 1);
        int k = (int) at;
        return Vec3.atBottomCenterOf(cells.get(k)).lerp(Vec3.atBottomCenterOf(cells.get(Math.min(k + 1, cells.size() - 1))), at - k).add(0, 1 + 0.5 * Math.sin(gone * 1.7), 0);
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        BlockPos aim = aim();
        if (act == WAKE && gone == 7) {
            playSound(CathedralLife.WAKE.get(), 1.2F, 1);
            crumbs(level, 14);
        } else if (act == WAKE && gone >= 13 && getTarget() != null) turn(getTarget().position(), 8);
        else if (act == LEAP) flies(level, gone);
        else if (act == BITE && gone == 6) crumbs(level, 4);
        else if (act == CHOKE) chokes(level, gone);
        if (aim == null) return;
        Vec3 middle = Vec3.atBottomCenterOf(aim);
        if (act == SWELL) {
            LivingEntity target = getTarget();
            if (gone < FIXED && target != null) {
                BlockPos under = under(level, target);
                aimAt(under != null && under.distSqr(aim) < 40 ? under : aim);
            } else if (gone < FIXED) aimAt(aim);
            if (gone % 3 == 0) mark(level, middle);
            if (gone == FIXED) playSound(CathedralLife.SWELL.get(), 1.2F, 1.3F);
        } else if (act == GUTTER) {
            if (gone == 0) {
                built.clear();
                cells = ring(aim, position());
            }
            if (gone % 6 == 0) playSound(CathedralLife.JET.get(), 1, 1 + gone * 0.01F);
            int each = each(cells.size());
            if (gone >= 2 && (gone - 2) % each == 0 && (gone - 2) / each < cells.size()) wall(level, cells.get((gone - 2) / each));
        } else if (act == GULP) {
            if (gone == 2) playSound(CathedralLife.GULP.get(), 1.4F, 1);
            if (gone % 3 == 0) {
                Blows.ring(level, middle.add(0, 0.05, 0), POOL - 0.5, ParticleTypes.SPLASH, 14);
                Blows.line(level, mouth(), middle.add(0, 0.3, 0), ParticleTypes.FALLING_WATER, 0.8);
            }
        } else if (act == FLUSH) {
            if (gone == 1) playSound(CathedralLife.FLUSH.get(), 1.5F, 1);
            if (gone < 20) {
                level.sendParticles(ParticleTypes.SPLASH, middle.x, middle.y + 0.3, middle.z, 16, 0.7, 0.2, 0.7, 0.2);
                level.sendParticles(ParticleTypes.CLOUD, middle.x, middle.y + 0.3, middle.z, 2, 0.7, 0.2, 0.7, 0.04);
            }
            if (gone == FIRST || gone == SECOND) pour(level, middle);
        }
    }

    /** What it means to do, on the ground, before there is anything one could bump into. */
    private void mark(ServerLevel level, Vec3 middle) {
        for (BlockPos p : ring(BlockPos.containing(middle), position())) {
            double y = Footing.ground(level, p.getX() + 0.5, middle.y, p.getZ() + 0.5, 2, 2);
            if (!Double.isNaN(y)) level.sendParticles(WET, p.getX() + 0.5, y + 0.12, p.getZ() + 0.5, 3, 0.28, 0.02, 0.28, 0);
        }
    }

    /** One piece of it, two blocks high, on the ground that is there. */
    private void wall(ServerLevel level, BlockPos cell) {
        BlockPos on = dev.frostbound.wild.tinsel.Footing.near(level, cell, 1, 2, 2);
        if (on == null) return;
        int before = built.size();
        for (int k = 0; k < 2; k++) if (k == 0 || built.size() > before) if (Gutter.put(level, on.above(k), STANDS)) built.add(on.above(k).immutable());
        if (built.size() == before) return;
        level.playSound(null, on, CathedralLife.WALL.get(), getSoundSource(), 0.8F, 0.8F + 0.03F * built.size());
        level.sendParticles(ParticleTypes.SNOWFLAKE, on.getX() + 0.5, on.getY() + 1, on.getZ() + 0.5, 6, 0.4, 0.6, 0.4, 0.02);
    }

    /** Cold water, twice. It sweeps nobody off anything: the wall is behind them, or else they stay where they are. */
    private void pour(ServerLevel level, Vec3 middle) {
        for (LivingEntity one : Blows.around(this, middle, POOL - 0.3, 2.2)) {
            if (one.position().subtract(middle).horizontalDistance() > POOL) continue;
            one.clearFire();
            if (!Blows.strike(level, this, one, TIMES, position(), 0)) continue;
            Blows.chill(one, 4, this);
            Footing.push(level, one, one.position().subtract(position()).multiply(1, 0, 1).normalize().scale(0.22), 4);
        }
    }

    // ------------------------------------------------------------------------- something in the wrong pipe
    private boolean full() { return acts().is(SWELL) || acts().is(GULP) || acts().is(GUTTER); }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (acts().is(CHOKE)) amount *= 1.5F;
        boolean thrown = source.getDirectEntity() instanceof Projectile && !(source.getEntity() instanceof LivingEntity by && Blows.ownSide(by));
        boolean hurt = super.hurtServer(level, source, amount);
        if (!isAlive() || !hurt && !thrown) return hurt;
        if (sits()) wake();
        else if (full()) {
            felt += amount;
            if (thrown || felt >= ENOUGH) choke(level);
        }
        return hurt;
    }

    void choke(ServerLevel level) {
        acts().start(CHOKE);
        entityData.set(AIM, Optional.empty());
        playSound(CathedralLife.CHOKE.get(), 1.3F, 1);
        if (!perched()) return;
        Vec3 spot = Ledge.below(level, this, position(), position().add(getForward().multiply(1, 0, 1).normalize().scale(2)).with(net.minecraft.core.Direction.Axis.Y, ground(level)), 0, 3, false);
        if (spot == null) return;                                                                                // it has nowhere to fall to
        from = position();
        to = spot;
        hop = -1;                                                                                                // it tips over the edge, and does not leap, if there is room for that
        for (double h : TOPPLES) if (hop < 0 && Ledge.clear(level, this, t -> Ledge.tumble(from, to, t, h))) hop = h;
    }

    private double ground(ServerLevel level) {
        Vec3 front = position().add(getForward().multiply(1, 0, 1).normalize().scale(1.6));
        double y = Footing.ground(level, front.x, getY(), front.z, 0, 14);
        return Double.isNaN(y) ? getY() : y;
    }

    private void chokes(ServerLevel level, int gone) {
        if (gone >= 6 && gone <= 22 && !from.equals(to)) {                                                        // and down it comes
            setDeltaMovement(Vec3.ZERO);
            double t = (gone - 6) / 16.0;
            Vec3 at = hop < 0 ? Ledge.arc(from, to, t) : Ledge.tumble(from, to, t, hop);
            if (level.noBlockCollision(this, getDimensions(getPose()).makeBoundingBox(at.add(0, 0.01, 0)).deflate(0.02, 0, 0.02))) setPos(at);
            else from = to = position();
            if (gone == 22) lands(level);
        }
        if (gone % 8 == 0) level.sendParticles(ParticleTypes.SPLASH, mouth().x, mouth().y, mouth().z, 6, 0.1, 0.1, 0.1, 0.1);
        if (gone == 56) {
            playSound(CathedralLife.FREE.get(), 1.2F, 1);
            level.sendParticles(new net.minecraft.core.particles.ItemParticleOption(ParticleTypes.ITEM, net.minecraft.world.item.Items.SNOWBALL), mouth().x, mouth().y, mouth().z, 14, 0.15, 0.1, 0.15, 0.1);
        }
    }

    private void flies(ServerLevel level, int gone) {
        setDeltaMovement(Vec3.ZERO);
        if (gone < 4) {
            turn(to, 45);
            return;
        }
        Vec3 at = Ledge.arc(from, to, Math.min(1, (gone - 3) / 14.0));
        if (!level.noBlockCollision(this, getDimensions(getPose()).makeBoundingBox(at.add(0, 0.01, 0)).deflate(0.02, 0, 0.02))) {
            acts().stop();                                                                                       // somebody has built something there: then it falls
            from = to = position();
            return;
        }
        setPos(at);
        if (gone == 17) lands(level);
    }

    private void lands(ServerLevel level) {
        from = to = position();
        playSound(CathedralLife.LAND_HARD.get(), 1.2F, 1);
        BlockState on = level.getBlockState(BlockPos.containing(getX(), getY() - 0.1, getZ()));
        if (!on.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, on), getX(), getY() + 0.1, getZ(), 24, 0.5, 0.05, 0.5, 0.1);
    }

    private void crumbs(ServerLevel level, int how) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, dev.frostbound.tale.CathedralBlocks.CATHEDRAL_MOSSY_ASHLAR.get().defaultBlockState()), getX(), getY() + 0.7, getZ(), how, 0.35, 0.3, 0.35, 0.05);
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == SWELL) acts().start(GUTTER);
        else if (act == GUTTER) acts().start(GULP);
        else if (act == GULP) acts().start(FLUSH);
        else if (act == FLUSH) entityData.set(AIM, Optional.empty());
    }

    // ------------------------------------------------------------------------- teeth
    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        if (acts().busy()) return false;
        boolean hurt = super.doHurtTarget(level, target);
        acts().start(BITE);
        if (hurt && target instanceof LivingEntity one) Footing.steady(level, one);
        return hurt;
    }

    @Override protected void playStepSound(BlockPos pos, BlockState on) { playSound(CathedralLife.STEP.get(), 0.6F, 1); }

    @Override protected net.minecraft.sounds.@Nullable SoundEvent getAmbientSound() { return sits() ? null : super.getAmbientSound(); }

    // ------------------------------------------------------------------------- what is left of it
    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel level && !isRemoved()) Gutter.melt(level, List.copyOf(built));
        built.clear();
        super.remove(reason);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) Gutter.melt(level, List.copyOf(built));
        built.clear();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.storeNullable("home", BlockPos.CODEC, home);
        output.putFloat("home_yaw", homeYaw);
        output.putBoolean("sits", sits());
        output.putBoolean("fallen", fallen());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        home = input.read("home", BlockPos.CODEC).orElse(null);
        homeYaw = input.getFloatOr("home_yaw", 0);
        entityData.set(SITS, input.getBooleanOr("sits", false));
        entityData.set(FALLEN, input.getBooleanOr("fallen", false));
    }
}
