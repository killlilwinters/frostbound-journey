package dev.frostbound.wild.pine;

import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildMonster;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Three singers were called in to warm themselves, and hung their coats over the fence. The coats went on without them.
 *
 * <p>There is nobody in them. They sing the last song they had on the sheet, in three voices ({@link Choir}). Two of them still sing for two. One alone begins, waits for the others, and a little more of it breaks.
 */
public class HollowCaroler extends WildMonster {
    static final Act SLAP = Act.moving("attack.slap", 10), PAGE = Act.still("misc.page", 24), SING = Act.still("attack.sing", 80), CHORD = Act.still("attack.chord", 28), SILENCED = Act.still("misc.silenced", 60),
        ALONE = Act.still("misc.alone", 90), WAIT = Act.looping("misc.idle", 100, true);
    /** As in the names of the skins; the place in the list is the voice. */
    static final List<String> VOICES = List.of("low", "middle", "high");
    private static final EntityDataAccessor<Integer> VOICE = SynchedEntityData.defineId(HollowCaroler.class, EntityDataSerializers.INT);
    /** What it takes to put one of them out of tune, and for how long they have had enough after a song. */
    private static final float ENOUGH = 4;
    private static final int QUIET = 170;
    /** How far they stand from one another, and how much one of them loses when nobody answers. */
    private static final double APART = 1.5;
    /** How near to their listener they sing at least, and for how long they look for their places. */
    private static final double NEAREST = 4;
    private static final int PATIENCE = 160;
    private static final float LOSS = 4;

    private @Nullable UUID group;
    private @Nullable Choir choir;
    private long quiet;
    private float felt;

    public HollowCaroler(EntityType<? extends HollowCaroler> type, Level level) {
        super(type, level);
        xpReward = 5;
    }

    static AttributeSupplier.Builder traits() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.ATTACK_DAMAGE, 2.5).add(Attributes.MOVEMENT_SPEED, 0.22).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override protected Act[] repertoire() { return new Act[] {SLAP, PAGE, SING, CHORD, SILENCED, ALONE, WAIT}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(VOICE, 0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, true));
    }

    public int voice() { return Math.floorMod(entityData.get(VOICE), VOICES.size()); }

    @Nullable Choir choir() { return choir; }

    SoundEvent sound() { return (voice() == 0 ? PineLife.LOW : voice() == 1 ? PineLife.MIDDLE : PineLife.HIGH).get(); }

    void join(UUID group, int voice) {
        this.group = group;
        entityData.set(VOICE, voice);
    }

    // ------------------------------------------------------------------------- never one alone
    /** Whoever comes first brings the others. */
    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData data) {
        SpawnGroupData all = super.finalizeSpawn(level, difficulty, reason, data);
        if (group != null || reason == EntitySpawnReason.CONVERSION || reason == EntitySpawnReason.LOAD || reason == EntitySpawnReason.DIMENSION_TRAVEL) return all;
        join(UUID.randomUUID(), 0);
        for (int voice = 1; voice < VOICES.size(); voice++) {
            HollowCaroler one = PineLife.HOLLOW_CAROLER.get().create(level.getLevel(), reason);
            if (one == null) continue;
            one.join(group, voice);
            Vec3 at = position();
            for (int k = 0; k < 10; k++) {
                Vec3 beside = place(level.getLevel(), position().add(random.nextDouble() * 5 - 2.5, 0, random.nextDouble() * 5 - 2.5));
                if (beside == null || !level.noCollision(one.getType().getSpawnAABB(beside.x, beside.y, beside.z))) continue;
                at = beside;
                break;
            }
            one.snapTo(at.x, at.y, at.z, getYRot(), 0);
            one.finalizeSpawn(level, difficulty, reason, null);
            level.addFreshEntity(one);
        }
        return all;
    }

    /** Those who belong together and are near, the lowest voice first. */
    private List<HollowCaroler> together(ServerLevel level) {
        List<HollowCaroler> all = new ArrayList<>(level.getEntitiesOfClass(HollowCaroler.class, getBoundingBox().inflate(20), one -> one.isAlive() && (one == this || group != null && group.equals(one.group))));
        all.sort(Comparator.comparingInt(HollowCaroler::voice));
        return all;
    }

    // ------------------------------------------------------------------------- the song
    @Override
    protected boolean ready(LivingEntity target) {
        double far = distanceToSqr(target);
        return level().getGameTime() >= quiet && far < 130 && hasLineOfSight(target);
    }

    /** They stand side by side, turned to whoever they sing to, and none of them begins before all of them are there. */
    @Override
    public boolean perform(ServerLevel level) {
        LivingEntity target = getTarget();
        if (target == null || choir != null || level.getGameTime() < quiet) return false;
        List<HollowCaroler> all = together(level);
        if (all.size() == 1) {
            acts().start(ALONE);
            return true;
        }
        if (all.stream().anyMatch(one -> one.choir != null || one.acts().busy() || !one.onGround())) return false;
        Vec3 middle = Vec3.ZERO;
        for (HollowCaroler one : all) middle = middle.add(one.position().scale(1.0 / all.size()));
        List<Vec3> places = places(level, middle, target, all.size());                                              // in the middle between them, so that nobody has far to go
        if (places == null) places = places(level, position(), target, all.size());
        if (places == null) return false;
        if (steps(all, places.reversed()) < steps(all, places)) places = places.reversed();                          // or they would walk through one another
        Choir song = new Choir(all, target);
        for (int k = 0; k < all.size(); k++) {
            HollowCaroler one = all.get(k);
            one.choir = song;
            if (one.errand().begin(places.get(k), target.position(), 0.7, 1.2, PATIENCE, () -> song.arrived(one), one::letItBe)) continue;
            for (HollowCaroler other : all) {
                other.choir = null;
                other.errand().forget();
            }
            return false;
        }
        for (HollowCaroler one : all) one.setTarget(target);
        return true;
    }

    private static double steps(List<HollowCaroler> all, List<Vec3> places) {
        double sum = 0;
        for (int k = 0; k < all.size(); k++) sum += all.get(k).position().distanceTo(places.get(k));
        return sum;
    }

    /** A row across the way to the target, and not on top of it. Null if there is no room for one of them. */
    private static @Nullable List<Vec3> places(ServerLevel level, Vec3 middle, LivingEntity target, int count) {
        Vec3 off = middle.subtract(target.position()).multiply(1, 0, 1), way = off.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : off.normalize(), side = new Vec3(way.z, 0, -way.x);
        if (off.length() < NEAREST) middle = target.position().add(way.scale(NEAREST));
        List<Vec3> places = new ArrayList<>();
        for (int k = 0; k < count; k++) {
            Vec3 at = place(level, middle.add(side.scale((k - (count - 1) / 2.0) * APART)));
            if (at == null) return null;
            places.add(at);
        }
        return places;
    }

    /** The middle of a block of firm ground no more than a step higher or lower, with room for a coat and a hat. */
    private static @Nullable Vec3 place(ServerLevel level, Vec3 near) {
        for (int y = 1; y >= -1; y--) {
            BlockPos p = BlockPos.containing(near.x, near.y + y + 0.01, near.z);
            BlockState below = level.getBlockState(p.below());
            if (below.getCollisionShape(level, p.below()).isEmpty() || !below.getFluidState().isEmpty()) continue;
            boolean free = true;
            for (int up = 0; up < 3; up++) {
                BlockState state = level.getBlockState(p.above(up));
                free &= state.getFluidState().isEmpty() && (state.getCollisionShape(level, p.above(up)).isEmpty() || up == 0 && state.is(Blocks.SNOW));
            }
            if (free) return Vec3.atBottomCenterOf(p);
        }
        return null;
    }

    /** Somebody stands in the way, and there will be no song. */
    @Override protected void letItBe() { if (choir != null) choir.end(); }

    /** The song is over. */
    void sung() {
        choir = null;
        felt = 0;
        quiet = level().getGameTime() + QUIET;
    }

    /** It has lost its place. */
    void silenced() {
        sung();
        errand().forget();
        acts().start(SILENCED);
        playSound(PineLife.SILENCED.get(), 1.0F, 0.9F + voice() * 0.15F);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (choir != null && !choir.isOver()) choir.tick(level);
        if (choir != null && choir.isOver()) choir = null;
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == PAGE && gone == 9) playSound(PineLife.PAGE.get(), 1.2F, 0.7F + voice() * 0.1F);
        if (act != ALONE) return;
        if (gone == 6 || gone == 44) playSound(gone == 6 ? sound() : PineLife.ALONE.get(), 1.1F, 0.9F);
        if (gone % 5 == 0 && gone < 36) {
            Vec3 mouth = getEyePosition().add(Vec3.directionFromRotation(0, yBodyRot).scale(0.4));
            level.sendParticles(Choir.COLORS[voice()], mouth.x, mouth.y, mouth.z, 3, 0.1, 0.1, 0.1, 0);
        }
        if (gone != 78) return;
        playSound(PineLife.CRACK.get(), 1.0F, 1.0F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()), getX(), getY() + 1.6, getZ(), 12, 0.2, 0.2, 0.2, 0.05);
        setHealth(Math.max(1, getHealth() - LOSS));
    }

    @Override public void onActEnd(ServerLevel level, Act act) { if (act == ALONE) quiet = level.getGameTime() + QUIET; }

    // ------------------------------------------------------------------------- blows
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean dumb = acts().is(SILENCED);
        boolean hurt = super.hurtServer(level, source, dumb ? amount * 1.5F : amount);
        if (hurt && isAlive() && choir != null && choir.singing() && (felt += amount) >= ENOUGH) choir.silence(this);
        return hurt;
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        if (!acts().busy()) acts().start(SLAP);
        return super.doHurtTarget(level, target);
    }

    /** Nobody walks in there. */
    @Override protected void playStepSound(BlockPos pos, BlockState state) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("voice", voice());
        output.storeNullable("group", UUIDUtil.CODEC, group);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(VOICE, input.getIntOr("voice", 0));
        group = input.read("group", UUIDUtil.CODEC).orElse(null);
    }
}
