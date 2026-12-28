package dev.frostbound.wild.musicbox;

import com.geckolib.animation.RawAnimation;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import dev.frostbound.wild.tinsel.Footing;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Three or four of them live together, and now and then they give a concert ({@link Concert}). One of them has the triangle. The triangle has one note to play in the whole piece, at the very end, and that one is always
 * late with it.
 */
public class FiddleCricket extends WildAnimal {
    /** With so many ticks it goes on until somebody says otherwise: the concert has the clock. */
    private static final int LONG = 2000;
    static final Act WAIT = Act.looping("misc.wait", LONG, true), TUNE = Act.still("misc.tune", 40), PLAY = Act.looping("misc.play", LONG, true), LOOK = Act.still("misc.look", 76), LAST = Act.still("misc.last", 24),
        BOW = Act.still("misc.bow", 48), HUSH = Act.looping("misc.hush", LONG, true), SECOND = Act.looping("misc.play_second", LONG, true), BASS = Act.looping("misc.play_bass", LONG, true);
    static final Act WAIT_LATE = Act.looping("misc.wait_late", LONG, true), TUNE_LATE = Act.still("misc.tune_late", 40), COUNT = Act.looping("misc.count", LONG, true), DREAM = Act.looping("misc.dream", LONG, true),
        START = Act.still("misc.start", 16), TING = Act.still("misc.ting", 32), PROUD = Act.still("misc.proud", 24), BOW_LATE = Act.still("misc.bow_late", 72), HUSH_LATE = Act.looping("misc.hush_late", LONG, true);
    private static final EntityDataAccessor<Boolean> LATE = SynchedEntityData.defineId(FiddleCricket.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation IDLE_LATE = RawAnimation.begin().thenLoop("misc.idle_late");
    /** How far away the others may be, and how far the four of them stand from the middle. */
    private static final double MEET = 14, ROUND = 1.5;
    private static final int BAND = 4;

    @Nullable Concert concert;
    /** When it has had enough of music, in the time of the world. */
    private long rested;

    public FiddleCricket(EntityType<? extends FiddleCricket> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createAnimalAttributes().add(Attributes.MAX_HEALTH, 4).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.STEP_HEIGHT, 1).add(Attributes.SAFE_FALL_DISTANCE, 12);
    }

    @Override protected Act[] repertoire() { return new Act[] {WAIT, TUNE, PLAY, LOOK, LAST, BOW, HUSH, WAIT_LATE, TUNE_LATE, COUNT, DREAM, START, TING, PROUD, BOW_LATE, HUSH_LATE, SECOND, BASS}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(LATE, false);
    }

    /** The one with the triangle. */
    public boolean isLate() { return entityData.get(LATE); }

    void late(boolean late) { entityData.set(LATE, late); }

    /** Of those who come into the world together the first has the triangle, so that nobody's fiddle has to turn into one later. */
    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        late(group == null && level.getEntitiesOfClass(FiddleCricket.class, getBoundingBox().inflate(MEET), FiddleCricket::isLate).isEmpty());
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    /** It has got there and looks out for the others. The last hand's breadth it still hops. */
    boolean waits() { return acts().is(WAIT) || acts().is(WAIT_LATE); }

    @Override protected RawAnimation loop() { return isLate() ? IDLE_LATE : IDLE; }

    @Override public boolean isFood(ItemStack stack) { return stack.is(Items.WHEAT_SEEDS); }

    /** Rarely: there is other music in this glade. */
    @Override protected int urge() { return 300; }

    @Override protected int rest() { return Concert.REST; }

    @Override protected boolean inTheMood() { return super.inTheMood() && concert == null && level().getGameTime() >= rested; }

    @Override public boolean isPushable() { return concert == null && super.isPushable(); }

    // ------------------------------------------------------------------------- where, and with whom
    private boolean free() { return isAlive() && concert == null && !isBaby() && !acts().busy() && !errand().busy() && !isLeashed() && !isInLove() && getLastHurtByMob() == null; }

    /** It takes two at least, and a place where each of them can stand and to which each of them can walk. */
    @Override
    public boolean perform(ServerLevel level) {
        if (!free() || !onGround()) return false;
        List<FiddleCricket> band = new ArrayList<>(level.getEntitiesOfClass(FiddleCricket.class, getBoundingBox().inflate(MEET, 5, MEET), o -> o != this && o.free()));
        if (band.isEmpty()) return false;
        band.sort(Comparator.comparingDouble(this::distanceToSqr));
        band = new ArrayList<>(band.subList(0, Math.min(BAND - 1, band.size())));
        band.add(this);
        Vec3 middle = Vec3.ZERO;
        for (FiddleCricket one : band) middle = middle.add(one.position().scale(1.0 / band.size()));
        Player audience = level.getNearestPlayer(getX(), getY(), getZ(), AUDIENCE, false);
        int tried = 0, looked = 0;
        for (BlockPos p : BlockPos.withinBoxByManhattanDistance(BlockPos.containing(middle), 5, 2, 5)) {
            if (++looked > 240) return false;
            if (!Footing.stands(level, p, 2)) continue;
            Vec3 at = Vec3.atBottomCenterOf(p), to = audience == null ? position().subtract(at) : audience.position().subtract(at);
            float yaw = to.horizontalDistanceSqr() < 0.01 ? getYRot() : (float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90;
            Vec3[] seats = seats(level, at, yaw, band.size());
            if (seats == null) continue;
            if (new Concert(band, at, yaw, seats).gather()) return true;
            if (++tried == 3) return false;                                                                         // looking for ways is work
        }
        return false;
    }

    /** In half a circle, with its open side to those who listen. All of them on one level, or none. */
    private static Vec3 @Nullable [] seats(ServerLevel level, Vec3 middle, float yaw, int many) {
        Vec3[] seats = new Vec3[many];
        for (int k = 0; k < many; k++) {
            float turn = many == 1 ? 0 : -80 + 160F * k / (many - 1);
            seats[k] = middle.add(Vec3.directionFromRotation(0, yaw + 180 + turn).scale(ROUND));
            for (int c = 0; c < 4; c++) if (!Footing.stands(level, BlockPos.containing(seats[k].x + (c % 2 - 0.5) * 0.5, middle.y, seats[k].z + (c / 2 - 0.5) * 0.5), 2)) return null;
        }
        return seats;
    }

    /** It is not coming. The others will see. */
    @Override
    protected void letItBe() {
        if (concert != null) concert.without(this);
    }

    /** The concert is over for it, whatever the reason. */
    void leave(boolean played) {
        concert = null;
        if (played) rested = level().getGameTime() + Concert.REST;
        if (errand().busy()) {
            errand().forget();
            getNavigation().stop();
        }
        if (acts().busy()) acts().stop();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && concert != null) concert.end();
        return hurt;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (concert != null) concert.tick(level, this);
    }

    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(MusicBoxLife.HOP.get(), 0.4F, 0.9F + random.nextFloat() * 0.3F); }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("late", isLate());
        output.putLong("rested", rested);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        late(input.getBooleanOr("late", false));
        rested = input.getLongOr("rested", 0);
    }
}
