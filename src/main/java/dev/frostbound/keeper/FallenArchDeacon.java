package dev.frostbound.keeper;

import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.frostbound.citadel.Advances;
import dev.frostbound.citadel.CitadelSounds;
import dev.frostbound.citadel.FrostNova;
import dev.frostbound.citadel.IceFissure;
import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.entity.ai.HeavyAttackGoal;
import dev.frostbound.entity.ai.HeavyAttackGoal.Move;
import dev.frostbound.entity.ai.HeavyAttacks;
import dev.frostbound.entity.mob.LegionMob;
import dev.frostbound.entity.projectile.FrostBolt;
import dev.frostbound.tale.world.Sites;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/**
 * Corvin, Arch-Deacon of the abbey, who gave the Spark away so that nobody else could have it. He has knelt before it ever since. When both chains are gone and somebody
 * comes up the nave he gets to his feet and fights with his bell staff and the censer; at half his life the seal takes back what it lent him and what is left is the
 * Glacial Seraph: six wings, a ring of eyes, and nobody inside. He never leaves the church.
 */
public class FallenArchDeacon extends LegionMob {
    public enum Mood { DORMANT, AWAKENING, FIGHTING, RENDING, UNFOLDING }

    static final int AWAKENING_TICKS = 80, RENDING_TICKS = 80, UNFOLDING_TICKS = 60, DEATH_TICKS = 90;
    static final float TORN_AT = 0.5F;
    /** So long the church may stand empty before he is whole again and back on his knees. */
    private static final int PATIENCE = 900;
    private static final int VEIL_EVERY = 900, GAZE_TICKS = 62, DIVE_TICKS = 11;
    private static final double SCAN = 72.0;
    /** How far up the nave somebody has to come before he hears them. */
    private static final int NAVE = 44;
    static final String GUARD = "frostbound_keeper_guard";

    private static final EntityDataAccessor<Byte> MOOD = SynchedEntityData.defineId(FallenArchDeacon.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> SERAPH = SynchedEntityData.defineId(FallenArchDeacon.class, EntityDataSerializers.BOOLEAN);
    /** Where the beams of the gaze end, seen from his feet. Zero while there is none. */
    private static final List<EntityDataAccessor<Vector3fc>> BEAMS = List.of(
        SynchedEntityData.defineId(FallenArchDeacon.class, EntityDataSerializers.VECTOR3), SynchedEntityData.defineId(FallenArchDeacon.class, EntityDataSerializers.VECTOR3));
    private static final RawAnimation DORMANT = looping("misc.dormant"), AWAKEN = held("misc.awaken"), REND = held("misc.rend"), UNFOLD = held("misc.unfold"), DEATH = held("misc.death");
    private static final EntityDimensions SHAPE = EntityDimensions.scalable(2.6F, 4.0F).withEyeHeight(2.5F);

    private final ServerBossEvent bossBar = new ServerBossEvent(getUUID(), Component.translatable("frostbound.keeper.title"), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);
    private final Vec3[] beamNow = {Vec3.ZERO, Vec3.ZERO}, beamOld = {Vec3.ZERO, Vec3.ZERO};
    private @Nullable Church church;
    private int moodAge, headCount = 1, empty, nextVeil, dying;
    private int gazing, diving;
    private float gazeYaw, gazeSide, gazeDrop;
    private Vec3 diveWay = Vec3.ZERO;
    private final Set<UUID> fighters = new HashSet<>(), struck = new HashSet<>();
    private @Nullable DamageSource finalBlow;

    public FallenArchDeacon(EntityType<? extends FallenArchDeacon> type, Level level) {
        super(type, level);
        xpReward = 400;
        bossBar.setPlayBossMusic(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 420.0)
            .add(Attributes.MOVEMENT_SPEED, 0.26)
            .add(Attributes.FLYING_SPEED, 0.5)
            .add(Attributes.ARMOR, 8.0)
            .add(Attributes.ARMOR_TOUGHNESS, 4.0)
            .add(Attributes.ATTACK_DAMAGE, 12.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.STEP_HEIGHT, 1.2)
            .add(Attributes.FOLLOW_RANGE, 72.0);
    }

    private static RawAnimation held(String name) {
        return RawAnimation.begin().thenPlayAndHold(name);
    }

    // ---------------------------------------------------------------------------------------------------------- state
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(MOOD, (byte) 0);
        entityData.define(SERAPH, false);
        for (EntityDataAccessor<Vector3fc> beam : BEAMS) entityData.define(beam, new Vector3f());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (accessor.equals(SERAPH)) refreshDimensions();
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return isSeraph() ? SHAPE : super.getDefaultDimensions(pose);
    }

    public Mood mood() {
        return Mood.values()[Math.clamp(entityData.get(MOOD), 0, Mood.values().length - 1)];
    }

    private void mood(Mood mood) {
        entityData.set(MOOD, (byte) mood.ordinal());
        moodAge = 0;
    }

    public boolean isSeraph() { return entityData.get(SERAPH); }
    public int headCount() { return headCount; }

    /** The other shape moves through the air. */
    private void seraph(boolean torn) {
        entityData.set(SERAPH, torn);
        setNoGravity(torn);
        moveControl = torn ? new FlyingMoveControl<>(this, 12, true) : new MoveControl<>(this);
        navigation = torn ? new FlyingPathNavigation(this, level()) : createNavigation(level());
        bossBar.setName(Component.translatable(torn ? "frostbound.keeper.seraph" : "frostbound.keeper.title"));
        for (EntityDataAccessor<Vector3fc> beam : BEAMS) entityData.set(beam, new Vector3f());
        gazing = diving = 0;
    }

    /** Which church he keeps. Somebody summoned elsewhere keeps one of the same measure round that spot. */
    void serve(Church church) {
        this.church = church;
        kneel();
    }

    public Church church() {
        if (church == null) church = Church.round(blockPosition());
        return church;
    }

    private void kneel() {
        Vec3 spot = church().point(0, 3, Seal.KEEPER_Z);
        float yaw = church().place().front().getOpposite().toYRot();
        snapTo(spot.x, spot.y, spot.z, yaw, 0.0F);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
        setDeltaMovement(Vec3.ZERO);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.store("Church", BlockPos.CODEC, church().place().heart());
        output.store("Front", Direction.CODEC, church().place().front());
        output.putInt("Mood", mood().ordinal());
        output.putInt("MoodAge", moodAge);
        output.putBoolean("Seraph", isSeraph());
        output.putInt("HeadCount", headCount);
        output.store("Fighters", UUIDUtil.CODEC.listOf(), List.copyOf(fighters));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        input.read("Church", BlockPos.CODEC).ifPresent(heart -> church = new Church(new Sites.Place(heart, input.read("Front", Direction.CODEC).orElse(Direction.WEST))));
        mood(Mood.values()[Math.clamp(input.getIntOr("Mood", 0), 0, Mood.values().length - 1)]);
        moodAge = input.getIntOr("MoodAge", 0);
        seraph(input.getBooleanOr("Seraph", false));
        headCount = Math.max(1, input.getIntOr("HeadCount", 1));
        fighters.addAll(input.read("Fighters", UUIDUtil.CODEC.listOf()).orElse(List.of()));
    }

    // ------------------------------------------------------------------------------------------------------------- AI
    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new Fight(true, List.of(
            new Move("gaze", 20, 84, 0.0, 40.0, 320, 6, this::gaze),
            new Move("plumes", 18, 40, 0.0, 40.0, 150, 5, this::plumes),
            new Move("toll", 17, 60, 0.0, 12.0, 190, 5, this::tollTwice),
            new Move("fissures", 19, 36, 0.0, 30.0, 140, 5, this::star),
            new Move("dive", 16, 32, 2.0, 24.0, 70, 6, this::dive))));
        goalSelector.addGoal(3, new Fight(false, List.of(
            new Move("sweep", 21, 34, 0.0, 3.4, 0, 6, this::sweep),
            new Move("toll", 20, 40, 0.0, 9.0, 150, 5, this::toll),
            new Move("fissures", 22, 38, 3.0, 40.0, 120, 5, this::fissures),
            new Move("censer", 23, 38, 5.0, 40.0, 70, 5, this::censer))));
    }

    private final class Fight extends HeavyAttackGoal<FallenArchDeacon> {
        private final boolean torn;

        Fight(boolean torn, List<Move> moves) {
            super(FallenArchDeacon.this, torn ? 1.0 : 1.12, moves);
            this.torn = torn;
        }

        @Override
        public boolean canUse() {
            return torn == isSeraph() && mood() == Mood.FIGHTING && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return torn == isSeraph() && mood() == Mood.FIGHTING && super.canContinueToUse();
        }

        /** The Seraph has no hands. It keeps the distance from which it can see everybody. */
        @Override
        protected double standoff() {
            return torn ? 6.5 : 1.0;
        }

        @Override
        protected void begun(Move move, LivingEntity target) {
            switch (move.anim()) {
                case "sweep", "fissures" -> playSound(CitadelSounds.KING_WARNS.get(), 1.4F, 0.9F);
                case "toll" -> playSound(SoundEvents.BELL_RESONATE, 2.0F, 0.6F);
                case "censer" -> playSound(CitadelSounds.vanilla("block.chain.step"), 1.6F, 0.7F);
                case "gaze" -> playSound(SoundEvents.BEACON_ACTIVATE, 2.4F, 1.5F);
                case "dive" -> playSound(CitadelSounds.vanilla("entity.phantom.swoop"), 2.4F, 0.6F);
                default -> playSound(CitadelSounds.vanilla("entity.ender_dragon.flap"), 2.2F, 1.2F);
            }
        }
    }

    @Override protected void addIdleGoals() {}
    @Override protected double rallyRadius() { return 0.0; }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || mood() != Mood.FIGHTING;
    }

    @Override
    public void tick() {
        super.tick();
        if (!isAlive()) return;
        if (level() instanceof ServerLevel level) live(level);
        else for (int i = 0; i < 2; i++) {
            Vector3fc end = entityData.get(BEAMS.get(i));
            Vec3 now = new Vec3(end.x(), end.y(), end.z());
            beamOld[i] = beamNow[i] == Vec3.ZERO || now.lengthSqr() < 0.01 ? now : beamNow[i];
            beamNow[i] = now.lengthSqr() < 0.01 ? Vec3.ZERO : now;
        }
    }

    /** Where one of the two beams ends, seen from his feet, or null while it is dark. For the renderer. */
    public @Nullable Vec3 beam(int which, float partialTick) {
        return beamNow[which] == Vec3.ZERO || !isAlive() ? null : beamOld[which].lerp(beamNow[which], partialTick);
    }

    private void live(ServerLevel level) {
        Church church = church();
        moodAge++;
        if (tickCount % 10 == 0) showBar(level);
        if (mood() == Mood.DORMANT) {
            if (tickCount % 10 == 0 && !sealed(level) && church.guests(level).stream().anyMatch(p -> church.z(p.position()) > NAVE)) awaken(level);
            return;
        }
        if (tickCount % 20 == 0) {
            List<ServerPlayer> present = church.guests(level);
            for (ServerPlayer p : present) fighters.add(p.getUUID());
            if (present.size() > headCount) gather(present.size());
            empty = present.isEmpty() ? empty + 20 : 0;
            if (empty >= PATIENCE) { sleep(level); return; }
            if (!church.holds(position())) step(level, church.point(0, 1, Church.CROSSING - 4));
            // He turns to somebody else now and then, so nobody can hold him alone.
            if (mood() == Mood.FIGHTING && !present.isEmpty() && (getTarget() == null || !getTarget().isAlive() || tickCount % 180 == 0)) {
                setTarget(present.get(getRandom().nextInt(present.size())));
            }
        }
        switch (mood()) {
            case AWAKENING -> rise(level);
            case RENDING -> tear(level);
            case UNFOLDING -> { if (moodAge >= UNFOLDING_TICKS) { mood(Mood.FIGHTING); nextVeil = tickCount + VEIL_EVERY; } }
            default -> {
                if (gazing > 0) sweepGaze(level);
                if (diving > 0) plunge(level);
                if (isSeraph() && tickCount >= nextVeil) veil(level);
            }
        }
        turnTheTide(level);
    }

    /** Whether the dome still stands over him. */
    private boolean sealed(ServerLevel level) {
        return level.getBlockState(church().at(0, 7, Church.ALTAR - 1)).is(KeeperBlocks.SEAL_ICE.get());
    }

    void awaken(ServerLevel level) {
        if (mood() != Mood.DORMANT) return;
        headCount = Math.max(1, church().guests(level).size());
        empty = 0;
        fighters.clear();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(might(headCount));
        setHealth(getMaxHealth());
        mood(Mood.AWAKENING);
        playSound(SoundEvents.BELL_BLOCK, 4.0F, 0.5F);
        for (ServerPlayer p : church().guests(level)) p.sendOverlayMessage(Component.translatable("frostbound.keeper.wakes"));
    }

    private void rise(ServerLevel level) {
        if (moodAge == 24) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), getX(), getY() + 0.8, getZ(), 90, 0.7, 0.6, 0.7, 0.12);
            playSound(MobSounds.ICE_SHATTER.get(), 2.0F, 0.6F);
        }
        if (moodAge == 58) {
            float yaw = church().place().front().toYRot();                              // he turns round to his congregation
            setYRot(yaw);
            setYBodyRot(yaw);
            setYHeadRot(yaw);
            playSound(CitadelSounds.KING_ROARS.get(), 3.5F, 1.25F);
            HeavyAttacks.crackGround(level, position(), 4.0);
        }
        if (moodAge >= AWAKENING_TICKS) mood(Mood.FIGHTING);
    }

    static double might(int heads) { return 420.0 + (heads - 1) * 220.0; }

    /** Friends who come late make him stronger, by as much as he has left. */
    private void gather(int heads) {
        float left = getHealth() / getMaxHealth();
        headCount = heads;
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(might(heads));
        setHealth(left * getMaxHealth());
    }

    /** Nobody is left to fight. He takes his shape again and goes back to his prayer. */
    void sleep(ServerLevel level) {
        setTarget(null);
        seraph(false);
        dismiss(level);
        setHealth(getMaxHealth());
        kneel();
        mood(Mood.DORMANT);
    }

    // ------------------------------------------------------------------------------------------------ the Arch-Deacon
    private void sweep(ServerLevel level, LivingEntity target) {
        playSound(MobSounds.HEAVY_SWING.get(), 1.6F, 0.7F);
        playSound(SoundEvents.BELL_BLOCK, 1.6F, 0.85F);
        HeavyAttacks.sweep(level, this, 3.8, 170.0F, 13.0F, 1.6, v -> ChilledEffect.apply(v, 6, 1, this));
        for (int i = -8; i <= 8; i++) {
            Vec3 way = Vec3.directionFromRotation(0.0F, yBodyRot + i * 10.0F);
            for (double r = 2.6; r <= 4.4; r += 0.9) level.sendParticles(ParticleTypes.SNOWFLAKE, getX() + way.x * r, getY() + 1.2, getZ() + way.z * r, 1, 0.1, 0.1, 0.1, 0.04);
        }
    }

    /** The Tolling Bell: the staff comes down, and the ring runs out over the floor. */
    private void toll(ServerLevel level, LivingEntity target) {
        playSound(SoundEvents.BELL_BLOCK, 5.0F, 0.5F);
        playSound(MobSounds.GROUND_SLAM.get(), 1.8F, 0.9F);
        HeavyAttacks.slam(level, this, HeavyAttacks.inFrontOf(this, 1.4), 2.4, 11.0F, 0.4, 2.5F, v -> ChilledEffect.apply(v, 6, 1, this));
        FrostNova.spread(level, this, 10.0F);
    }

    /** Three lanes side by side, as wide as the way between two rows of pews: there is always room between them. */
    private void fissures(ServerLevel level, LivingEntity target) {
        playSound(MobSounds.GROUND_SLAM.get(), 1.8F, 0.9F);
        Vec3 foot = HeavyAttacks.inFrontOf(this, 1.2), way = target.position().subtract(foot).multiply(1, 0, 1);
        way = way.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0.0F, yBodyRot) : way.normalize();
        Vec3 side = new Vec3(-way.z, 0, way.x), end = foot.add(way.scale(24)).add(0, church().place().heart().getY() + 1 - foot.y, 0);
        for (int lane = -1; lane <= 1; lane++) IceFissure.run(level, this, foot.add(side.scale(lane * 1.2)), end.add(side.scale(lane * 4.2)), 9.0F);
    }

    /** Against everybody who thinks the far end of the nave is safe. */
    private void censer(ServerLevel level, LivingEntity target) {
        List<LivingEntity> marks = new ArrayList<>();
        marks.add(target);
        List<ServerPlayer> guests = new ArrayList<>(church().guests(level));
        Collections.shuffle(guests);
        for (ServerPlayer p : guests) if (p != target && distanceTo(p) > 5 && marks.size() < 1 + headCount / 2) marks.add(p);
        Vec3 from = HeavyAttacks.inFrontOf(this, 1.2).add(0, 2.6, 0);
        for (LivingEntity mark : marks) {
            Vec3 to = mark.getEyePosition().subtract(from);
            for (int i = -1; i <= 1; i++) bolt(level, from, to.add(0, to.horizontalDistance() * 0.05, 0).yRot(i * 0.13F), 1.5F, 3.6);
        }
        playSound(MobSounds.FROST_BOLT.get(), 2.0F, 0.6F);
    }

    private void bolt(ServerLevel level, Vec3 from, Vec3 way, float speed, double damage) {
        FrostBolt bolt = new FrostBolt(level, this, ItemStack.EMPTY);
        bolt.setPos(from);
        bolt.setBaseDamage(damage);
        bolt.shoot(way.x, way.y, way.z, speed, 1.0F);
        level.addFreshEntity(bolt);
    }

    // ------------------------------------------------------------------------------------------------- what comes next
    private void turnTheTide(ServerLevel level) {
        if (isSeraph() || mood() != Mood.FIGHTING || getHealth() > TORN_AT * getMaxHealth()) return;
        setTarget(null);
        getNavigation().stop();
        Vec3 middle = church().point(0, 1, Church.CROSSING - 4);
        if (position().distanceTo(middle) > 6) step(level, middle);
        setDeltaMovement(Vec3.ZERO);
        mood(Mood.RENDING);
        stopTriggeredAnim("action", null);
        playSound(CitadelSounds.KING_ROARS.get(), 4.0F, 1.1F);
        for (ServerPlayer p : church().guests(level)) p.sendOverlayMessage(Component.translatable("frostbound.keeper.rends"));
    }

    /** The seal takes back what it lent him. */
    private void tear(ServerLevel level) {
        double up = Math.min(1.7, moodAge / 40.0);
        if (moodAge % 2 == 0) {
            for (int i = 0; i < 5; i++) {                                               // the cold of the whole church is drawn into him
                double a = getRandom().nextDouble() * Math.PI * 2, r = 4 + getRandom().nextDouble() * 5;
                Vec3 off = new Vec3(Math.cos(a) * r, getRandom().nextDouble() * 5 - 1, Math.sin(a) * r);
                level.sendParticles(ParticleTypes.SNOWFLAKE, getX() + off.x, getY() + 1.8 + up + off.y, getZ() + off.z, 0, -off.x, -off.y, -off.z, 0.07);
            }
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.9 + up, getZ(), 2, 0.3, 0.4, 0.3, 0.02 + moodAge * 0.001);
        }
        if (moodAge == 20 || moodAge == 40 || moodAge == 60) playSound(SoundEvents.BELL_BLOCK, 4.0F, 0.75F - moodAge * 0.004F);
        if (moodAge == 30) veil(level);
        if (moodAge < RENDING_TICKS) return;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLUE_ICE.defaultBlockState()), getX(), getY() + 3.2, getZ(), 160, 1.2, 1.2, 1.2, 0.3);
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 3.2, getZ(), 90, 0.3, 0.3, 0.3, 0.3);
        playSound(CitadelSounds.PYLON_SHATTERS.get(), 4.0F, 0.6F);
        seraph(true);
        mood(Mood.UNFOLDING);
        HeavyAttacks.slam(level, this, position(), 7.0, 6.0F, 0.5, 2.0F, v -> ChilledEffect.apply(v, 6, 1, this));
    }

    /** The Veil of Judgment: the light goes, and along the walls stands somebody who did not stand there before. */
    private void veil(ServerLevel level) {
        nextVeil = tickCount + VEIL_EVERY;
        List<ServerPlayer> guests = church().guests(level);
        for (ServerPlayer p : guests) p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200, 0, false, false), this);
        playSound(CitadelSounds.vanilla("ambient.soul_sand_valley.mood"), 4.0F, 0.7F);
        int standing = level.getEntitiesOfClass(WeepingFrostStatue.class, church().hall(), s -> s.isAlive() && s.entityTags().contains(GUARD)).size();
        for (int i = standing; i < Math.min(5, 2 + headCount / 2) && !guests.isEmpty(); i++) call(level, guests.get(i % guests.size()));
    }

    /** One of the statues, somewhere in the side aisles near this guest. */
    private void call(ServerLevel level, ServerPlayer guest) {
        for (int t = 0; t < 14; t++) {
            int side = (t % 2 == 0) == church().x(guest.position()) > 0 ? -1 : 1;
            Vec3 spot = church().point(side * (8.5 + getRandom().nextDouble() * 3), 1, Math.clamp(church().z(guest.position()) + getRandom().nextInt(17) - 8, 27.0, 80.0));
            WeepingFrostStatue statue = KeeperModule.STATUE.get().create(level, EntitySpawnReason.MOB_SUMMONED);
            if (statue == null) return;
            statue.snapTo(spot.x, spot.y, spot.z, getRandom().nextFloat() * 360, 0);
            if (!level.noCollision(statue) || level.noCollision(statue, statue.getBoundingBox().move(0, -0.6, 0))) continue;
            statue.addTag(GUARD);
            statue.setTarget(guest);
            level.addFreshEntity(statue);
            level.sendParticles(ParticleTypes.POOF, spot.x, spot.y + 1, spot.z, 14, 0.4, 0.8, 0.4, 0.02);
            return;
        }
    }

    private void dismiss(ServerLevel level) {
        for (WeepingFrostStatue s : level.getEntitiesOfClass(WeepingFrostStatue.class, church().hall().inflate(12), s -> s.entityTags().contains(GUARD))) s.crumble(level);
    }

    // ----------------------------------------------------------------------------------------------------- the Seraph
    private Vec3 heart() {
        return position().add(0, 2.5, 0);
    }

    /** Every eye on one of them. Who does not find a pier to stand behind has to run ahead of it. */
    private void gaze(ServerLevel level, LivingEntity target) {
        Vec3 to = target.position().add(0, 0.8, 0).subtract(heart());
        gazeYaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
        gazeSide = getRandom().nextBoolean() ? 1 : -1;
        gazeDrop = (float) Math.clamp(-to.y / Math.max(3.0, to.horizontalDistance()), -0.2, 0.7);
        gazing = GAZE_TICKS;
        playSound(CitadelSounds.vanilla("entity.guardian.attack"), 3.0F, 0.6F);
    }

    private void sweepGaze(ServerLevel level) {
        gazing--;
        float done = 1 - gazing / (float) GAZE_TICKS, turn = gazeYaw + gazeSide * (-52 + 104 * done);
        setYRot(turn);
        yBodyRot = yHeadRot = turn;
        for (int i = 0; i < BEAMS.size(); i++) {
            if (gazing == 0 || i == 1 && headCount < 3) {
                entityData.set(BEAMS.get(i), new Vector3f());
                continue;
            }
            Vec3 way = Vec3.directionFromRotation(0, i == 0 ? turn : 2 * gazeYaw - turn + 180).add(0, -gazeDrop, 0).normalize(), from = heart(), to = from.add(way.scale(36));
            HitResult wall = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (wall.getType() != HitResult.Type.MISS) to = wall.getLocation();
            Vec3 end = to.subtract(position());
            entityData.set(BEAMS.get(i), new Vector3f((float) end.x, (float) end.y, (float) end.z));
            if (gazing % 2 == 0) level.sendParticles(ParticleTypes.SNOWFLAKE, to.x, to.y + 0.1, to.z, 5, 0.25, 0.15, 0.25, 0.04);
            burn(level, from, to);
        }
        if (gazing % 12 == 0) playSound(SoundEvents.BEACON_AMBIENT, 2.0F, 1.8F);
    }

    private void burn(ServerLevel level, Vec3 from, Vec3 to) {
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1.0), this::strikes)) {
            if (victim.getBoundingBox().inflate(0.35).clip(from, to).isEmpty()) continue;
            if (victim.hurtServer(level, damageSources().mobAttack(this), 7.0F)) ChilledEffect.apply(victim, 5, 1, this);
        }
    }

    private boolean strikes(LivingEntity victim) {
        return victim != this && victim.isAlive() && !isAlliedTo(victim) && canAttack(victim) && (victim == getTarget() || victim instanceof net.minecraft.world.entity.player.Player);
    }

    /** Feathers of ice rain down where they stand. The light on the floor comes first. */
    private void plumes(ServerLevel level, LivingEntity target) {
        List<LivingEntity> marks = new ArrayList<>(church().guests(level));
        if (!marks.contains(target)) marks.add(target);
        for (int wave = 0; wave < 3; wave++) for (LivingEntity mark : marks) {
            int w = wave;
            dev.frostbound.core.ServerTasks.schedule(1 + wave * 9, () -> {
                if (!isAlive() || !isSeraph()) return;
                for (int i = 0; i < 5; i++) {
                    double a = getRandom().nextDouble() * Math.PI * 2, r = i == 0 ? 0 : 0.8 + getRandom().nextDouble() * 2.4;
                    Vec3 spot = mark.position().add(Math.cos(a) * r, 0, Math.sin(a) * r);
                    level.sendParticles(ParticleTypes.END_ROD, spot.x, spot.y + 0.15, spot.z, 3, 0.12, 0.02, 0.12, 0.0);
                    dev.frostbound.core.ServerTasks.schedule(15 + i, () -> {
                        HitResult roof = level.clip(new ClipContext(spot.add(0, 1.9, 0), spot.add(0, 11, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
                        bolt(level, roof.getLocation().add(0, -0.4, 0), new Vec3(0, -1, 0), 1.3F, 5.0);
                    });
                }
                if (w == 0) playSound(MobSounds.FROST_BOLT.get(), 2.4F, 0.8F);
            });
        }
    }

    private void tollTwice(ServerLevel level, LivingEntity target) {
        ring(level, 0.5F);
        dev.frostbound.core.ServerTasks.schedule(16, () -> { if (isAlive() && isSeraph()) ring(level, 0.63F); });
    }

    private void ring(ServerLevel level, float pitch) {
        playSound(SoundEvents.BELL_BLOCK, 5.0F, pitch);
        playSound(CitadelSounds.NOVA.get(), 1.6F, 0.9F);
        FrostNova.spread(level, this, 10.0F);
    }

    /** Six cracks at once, like the arms of a snowflake. */
    private void star(ServerLevel level, LivingEntity target) {
        playSound(MobSounds.GROUND_SLAM.get(), 2.0F, 0.8F);
        Vec3 foot = new Vec3(getX(), church().place().heart().getY() + 1, getZ()), to = target.position().subtract(foot);
        double first = Math.atan2(to.z, to.x);
        for (int i = 0; i < 6; i++) IceFissure.run(level, this, foot, foot.add(Math.cos(first + i * Math.PI / 3) * 13, 0, Math.sin(first + i * Math.PI / 3) * 13), 9.0F);
    }

    private void dive(ServerLevel level, LivingEntity target) {
        Vec3 to = target.position().subtract(position());
        double far = Math.max(0.5, to.length());
        diveWay = to.scale(Math.min(far + 3, 20) / far / DIVE_TICKS);
        diving = DIVE_TICKS;
        struck.clear();
    }

    private void plunge(ServerLevel level) {
        diving--;
        setDeltaMovement(diving == 0 ? diveWay.scale(0.2) : diveWay);
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 2, getZ(), 14, 1.4, 1.2, 1.4, 0.05);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.7, 0.2, 0.7), this::strikes)) {
            if (!struck.add(victim.getUUID())) continue;
            DamageSource source = damageSources().mobAttack(this);
            if (victim.hurtServer(level, source, 14.0F)) {
                victim.knockback(1.5, -diveWay.x, -diveWay.z, source, 14.0F);
                ChilledEffect.apply(victim, 6, 1, this);
            }
        }
    }

    /** From here to there in a gust of snow. */
    private void step(ServerLevel level, Vec3 to) {
        for (Vec3 p : new Vec3[] {position(), to}) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, p.x, p.y + 1.6, p.z, 60, 0.5, 1.0, 0.5, 0.05);
            level.playSound(null, p.x, p.y, p.z, CitadelSounds.BLINK.get(), getSoundSource(), 1.8F, 0.8F);
        }
        teleportTo(to.x, to.y, to.z);
    }

    // --------------------------------------------------------------------------------------------------------- damage
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(level, source, damage);
        if (mood() != Mood.FIGHTING) {
            if (mood() == Mood.DORMANT && !sealed(level) && source.getEntity() instanceof ServerPlayer player && !player.isCreative()) awaken(level);
            return false;
        }
        if (source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_FREEZING)) return false;
        // Nobody picks him off from the doorstep.
        if (source.getEntity() instanceof ServerPlayer player && !church().holds(player.position())) damage *= 0.15F;
        if (!isSeraph()) damage = Math.min(damage, getHealth() - (TORN_AT - 0.04F) * getMaxHealth());
        boolean hurt = damage > 0.0F && super.hurtServer(level, source, damage);
        if (isAlive()) turnTheTide(level);
        return hurt;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return effect.getEffect().value().isBeneficial();
    }

    // ---------------------------------------------------------------------------------------------------------- death
    /** What he leaves falls when the light goes out in him, not before. */
    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
        finalBlow = source;
    }

    @Override
    protected void tickDeath() {
        dying++;
        if (!(level() instanceof ServerLevel level)) return;
        setDeltaMovement(Vec3.ZERO);
        if (dying == 1) {
            bossBar.setProgress(0.0F);
            for (EntityDataAccessor<Vector3fc> beam : BEAMS) entityData.set(beam, new Vector3f());
            playSound(CitadelSounds.KING_ROARS.get(), 3.0F, 1.5F);
            dismiss(level);
        }
        if (dying % 15 == 0) playSound(SoundEvents.BELL_BLOCK, 4.0F, 0.5F + dying * 0.006F);
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2.5, getZ(), 1 + dying / 20, 0.4, 0.6, 0.4, 0.03);
        if (dying < DEATH_TICKS || isRemoved()) return;
        super.dropAllDeathLoot(level, finalBlow == null ? level.damageSources().generic() : finalBlow);
        Relief.begin(level, church(), position().add(0, 2.5, 0), fighters);
        remove(RemovalReason.KILLED);
    }

    // ------------------------------------------------------------------------------------------------------- boss bar
    private void showBar(ServerLevel level) {
        bossBar.setProgress(Math.clamp(getHealth() / getMaxHealth(), 0.0F, 1.0F));
        for (ServerPlayer player : List.copyOf(bossBar.getPlayers())) {
            if (mood() == Mood.DORMANT || player.level() != level || !hears(player)) bossBar.removePlayer(player);
        }
        if (mood() == Mood.DORMANT) return;
        for (ServerPlayer player : level.players()) if (hears(player) && !bossBar.getPlayers().contains(player)) bossBar.addPlayer(player);
    }

    private boolean hears(ServerPlayer player) {
        return distanceToSqr(player) <= SCAN * SCAN && church().onGrounds(player.position(), 0);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.removePlayer(player);
    }

    @Override
    public void onRemoval(RemovalReason reason) {
        super.onRemoval(reason);
        bossBar.removeAllPlayers();
    }

    @Override public boolean removeWhenFarAway(double distSqr) { return false; }
    @Override public boolean canUsePortal(boolean ignorePassenger) { return false; }
    @Override public boolean isPushable() { return false; }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (!isSeraph()) playSound(CitadelSounds.vanilla("block.chain.step"), 0.6F, 0.6F);
    }

    // ----------------------------------------------------------------------------------------------------- animation
    @Override
    protected RawAnimation loop() {
        if (isDeadOrDying()) return isSeraph() ? DEATH : REND;
        return switch (mood()) {
            case DORMANT -> DORMANT;
            case AWAKENING -> AWAKEN;
            case RENDING -> REND;
            case UNFOLDING -> UNFOLD;
            default -> IDLE;
        };
    }

    @Override
    protected void addActions(AnimationController<LegionMob> action) {
        for (String blow : new String[] {"sweep", "toll", "fissures", "censer", "gaze", "plumes", "dive"}) action.triggerableAnim(blow, once("attack." + blow));
    }
}
