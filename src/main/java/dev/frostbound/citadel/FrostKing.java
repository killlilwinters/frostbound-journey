package dev.frostbound.citadel;

import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.frostbound.castle.SantaCitadel;
import dev.frostbound.config.FrostboundConfig;
import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.entity.ai.HeavyAttackGoal;
import dev.frostbound.entity.ai.HeavyAttackGoal.Move;
import dev.frostbound.entity.ai.HeavyAttacks;
import dev.frostbound.entity.mob.LegionMob;
import dev.frostbound.registry.ModEffects;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.DustParticleOptions;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Frost King (spec section 15). He sits asleep below the throne until someone who can bleed crosses the threshold of
 * the Great Hall, then fights in three phases: the sovereign with scepter and guard, the blizzard fed by three pylons, and
 * the last stand of a cracking crown. What happens to the hall around him is {@link Arena}'s business.
 */
public class FrostKing extends LegionMob {
    /** What he is doing as a whole; single blows are played on top of it. */
    public enum Mood { DORMANT, AWAKENING, FIGHTING, SHIELDED, STUNNED }

    static final float BLIZZARD_AT = 0.65F, SHATTER_AT = 0.30F, CAVALRY_AT = 0.20F;
    static final int AWAKENING_TICKS = 60, STUN_TICKS = 120, DEATH_TICKS = 80;
    /** How long the hall may stand empty before he heals and goes back to sleep. */
    private static final int PATIENCE = 900;
    private static final double SCAN = 64.0;

    private static final EntityDataAccessor<Byte> MOOD = SynchedEntityData.defineId(FrostKing.class, EntityDataSerializers.BYTE);
    private static final RawAnimation DORMANT = looping("misc.dormant"), AWAKEN = RawAnimation.begin().thenPlayAndHold("misc.awaken"),
        SHIELD = looping("misc.shield"), STUNNED = looping("misc.stunned"), DEATH = RawAnimation.begin().thenPlayAndHold("misc.death");
    static final DustParticleOptions RIME = new DustParticleOptions(0x8FCFE0, 1.3F);

    private final ServerBossEvent bossBar = new ServerBossEvent(getUUID(), Component.translatable("frostbound.king.title"), BossEvent.BossBarColor.BLUE,
        BossEvent.BossBarOverlay.PROGRESS);
    private @Nullable Arena arena;
    private int phase = 1;
    /** Ticks since his mood last changed. */
    private int moodAge;
    private int headCount = 1;
    private int empty;
    private boolean cavalryCame;
    private int sweeping;
    private int dying;
    /** Everyone who fought him. Santa owes each of them his thanks. */
    private final Set<UUID> fighters = new HashSet<>();
    private @Nullable DamageSource finalBlow;

    public FrostKing(EntityType<? extends FrostKing> type, Level level) {
        super(type, level);
        xpReward = 500;
        bossBar.setPlayBossMusic(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 500.0)
            .add(Attributes.MOVEMENT_SPEED, 0.27)
            .add(Attributes.ARMOR, 8.0)
            .add(Attributes.ARMOR_TOUGHNESS, 4.0)
            .add(Attributes.ATTACK_DAMAGE, 14.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.STEP_HEIGHT, 1.2)
            .add(Attributes.FOLLOW_RANGE, 64.0);
    }

    // ---------------------------------------------------------------------------------------------------------- state
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(MOOD, (byte) 0);
    }

    public Mood mood() {
        return Mood.values()[Math.clamp(entityData.get(MOOD), 0, Mood.values().length - 1)];
    }

    private void mood(Mood mood) {
        entityData.set(MOOD, (byte) mood.ordinal());
        moodAge = 0;
    }

    public int phase() { return phase; }
    public int headCount() { return headCount; }
    public Set<UUID> fighters() { return fighters; }

    /** The hall he holds. A king summoned somewhere else holds a hall of the same size around that spot. */
    public Arena arena() {
        if (arena == null) arena = new Arena(blockPosition().offset(-SantaCitadel.KING[0], -SantaCitadel.KING[1], -SantaCitadel.KING[2]));
        return arena;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.store("Arena", BlockPos.CODEC, arena().centre());
        output.putInt("Phase", phase);
        output.putInt("Mood", mood().ordinal());
        output.putInt("MoodAge", moodAge);
        output.putInt("HeadCount", headCount);
        output.putBoolean("CavalryCame", cavalryCame);
        output.store("Fighters", UUIDUtil.CODEC.listOf(), List.copyOf(fighters));
        if (!arena().warmLamps().isEmpty()) output.store("Lamps", BlockPos.CODEC.listOf(), arena().warmLamps());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        input.read("Arena", BlockPos.CODEC).ifPresent(centre -> arena = new Arena(centre));
        phase = Math.clamp(input.getIntOr("Phase", 1), 1, 3);
        mood(Mood.values()[Math.clamp(input.getIntOr("Mood", 0), 0, Mood.values().length - 1)]);
        moodAge = input.getIntOr("MoodAge", 0);
        headCount = Math.max(1, input.getIntOr("HeadCount", 1));
        cavalryCame = input.getBooleanOr("CavalryCame", false);
        fighters.addAll(input.read("Fighters", UUIDUtil.CODEC.listOf()).orElse(List.of()));
        input.read("Lamps", BlockPos.CODEC.listOf()).ifPresent(lamps -> arena().warmLamps(lamps));
    }

    // ------------------------------------------------------------------------------------------------------------- AI
    @Override
    protected void registerGoals() {
        super.registerGoals();
        Move cleave = new Move("cleave", 18, 32, 0.0, 3.4, 0, 6, this::cleave);
        goalSelector.addGoal(2, new Fight(3, List.of(
            new Move("cleave", 18, 30, 0.0, 3.4, 0, 5, this::cleave),
            new Move("slam", 10, 22, 4.0, 48.0, 90, 7, this::slam),
            new Move("nova", 15, 30, 0.0, 14.0, 170, 5, this::nova),
            new Move("rupture", 17, 34, 3.0, 48.0, 170, 4, this::rupture),
            new Move("summon", 20, 36, 0.0, 48.0, 700, 5, this::callBrutes))));
        goalSelector.addGoal(3, new Fight(1, List.of(
            cleave,
            new Move("rupture", 17, 34, 2.0, 48.0, 140, 5, this::rupture),
            new Move("summon", 20, 36, 0.0, 48.0, 560, 6, this::callGuard))));
    }

    /** The blows of one phase and the ones after it, until a later phase brings its own. */
    private final class Fight extends HeavyAttackGoal<FrostKing> {
        private final int from;

        Fight(int from, List<Move> moves) {
            super(FrostKing.this, 1.15, moves);
            this.from = from;
        }

        @Override
        public boolean canUse() {
            return phase >= from && super.canUse();
        }

        @Override
        protected void begun(Move move, LivingEntity target) {
            switch (move.anim()) {
                case "cleave" -> { sweeping = move.windup(); playSound(CitadelSounds.KING_WARNS.get(), 1.4F, 1.0F); }
                case "slam" -> blinkBehind(target);
                case "summon" -> playSound(CitadelSounds.KING_ROARS.get(), 2.5F, 1.1F);
                default -> playSound(CitadelSounds.KING_WARNS.get(), 1.6F, 0.8F);
            }
        }
    }

    @Override
    protected void addIdleGoals() {}

    @Override
    protected double rallyRadius() {
        return 0.0;
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || mood() != Mood.FIGHTING;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (mood() == Mood.SHIELDED && isAlive()) Whiteout.rage(position());
        } else if (isAlive() && level() instanceof ServerLevel level) {
            live(level);
        }
    }

    private void live(ServerLevel level) {
        Arena arena = arena();
        Mood mood = mood();
        moodAge++;
        if (tickCount % 10 == 0) showBar(level);
        if (mood == Mood.DORMANT) {
            if (tickCount % 10 == 0 && !arena.fighters(level).isEmpty()) awaken(level);
            return;
        }
        if (tickCount % 20 == 0) {
            List<ServerPlayer> present = arena.fighters(level);
            for (ServerPlayer p : present) fighters.add(p.getUUID());
            if (present.size() > headCount) gather(present.size());
            empty = present.isEmpty() ? empty + 20 : 0;
            if (empty >= PATIENCE) { sleep(level); return; }
            if (!arena.holds(this)) blink(level, Vec3.atBottomCenterOf(arena.at(SantaCitadel.KING)));
            // He turns on someone else now and then, so nobody can hold him alone.
            if (mood == Mood.FIGHTING && !present.isEmpty() && (getTarget() == null || tickCount % 160 == 0)) {
                setTarget(present.get(getRandom().nextInt(present.size())));
            }
        }
        switch (mood) {
            case AWAKENING -> {
                if (moodAge == 32) {
                    playSound(CitadelSounds.KING_ROARS.get(), 4.0F, 0.8F);
                    HeavyAttacks.crackGround(level, position(), 5.0);
                }
                if (moodAge >= AWAKENING_TICKS) mood(Mood.FIGHTING);
            }
            case FIGHTING -> { if (sweeping > 0) drawArc(level); }
            case SHIELDED -> storm(level, arena);
            case STUNNED -> {
                if (tickCount % 4 == 0) level.sendParticles(ParticleTypes.CRIT, getX(), getEyeY() + 0.6, getZ(), 4, 0.5, 0.2, 0.5, 0.1);
                if (moodAge >= STUN_TICKS) mood(Mood.FIGHTING);
            }
            default -> {}
        }
        turnTheTide(level);
        if (phase >= 3) arena.crumble(level, tickCount);
        if (phase == 2 || cavalryCame) arena.tendBraziers(level, tickCount);
    }

    /** Someone crossed the threshold. */
    void awaken(ServerLevel level) {
        if (mood() != Mood.DORMANT) return;
        headCount = Math.max(1, arena().nearby(level, SCAN).size());
        phase = 1;
        cavalryCame = false;
        empty = 0;
        fighters.clear();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(might(headCount));
        setHealth(getMaxHealth());
        mood(Mood.AWAKENING);
        playSound(CitadelSounds.KING_WARNS.get(), 3.0F, 0.6F);
        Advances.grant(arena().fighters(level), "great_hall");
    }

    private static double might(int heads) { return FrostboundConfig.SERVER.frostKingBaseHealth.get() + (heads - 1.0) * FrostboundConfig.SERVER.frostKingHealthPerExtraPlayer.get(); }

    /** Friends who come late make him stronger, by as much as he has left. Those who fall do not make him weaker. */
    private void gather(int heads) {
        float left = getHealth() / getMaxHealth();
        headCount = heads;
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(might(heads));
        setHealth(left * getMaxHealth());
    }

    /** Nobody is left to fight. He heals, his guard melts away and the hall goes quiet. */
    void sleep(ServerLevel level) {
        phase = 1;
        cavalryCame = false;
        sweeping = 0;
        setTarget(null);
        setHealth(getMaxHealth());
        arena().restore(level, false);
        blink(level, Vec3.atBottomCenterOf(arena().at(SantaCitadel.KING)));
        setYRot(180.0F);
        setYBodyRot(180.0F);
        setYHeadRot(180.0F);
        mood(Mood.DORMANT);
    }

    // ---------------------------------------------------------------------------------------------------------- blows
    private void cleave(ServerLevel level, LivingEntity target) {
        sweeping = 0;
        playSound(MobSounds.HEAVY_SWING.get(), 1.6F, 0.7F);
        HeavyAttacks.sweep(level, this, 4.0, 190.0F, 14.0F, 1.8, v -> ChilledEffect.apply(v, 8, 1, this));
        for (int i = -9; i <= 9; i++) {
            Vec3 way = Vec3.directionFromRotation(0.0F, yBodyRot + i * 10.0F);
            for (double r = 3.0; r <= 5.0; r += 1.0) {
                level.sendParticles(ParticleTypes.SNOWFLAKE, getX() + way.x * r, getY() + 1.1, getZ() + way.z * r, 1, 0.1, 0.1, 0.1, 0.05);
            }
        }
    }

    /** The warning before the cleave: rime gathers along the arc the scepter is about to cut. */
    private void drawArc(ServerLevel level) {
        sweeping--;
        float turn = yBodyRot - 95.0F + (18 - sweeping) * 190.0F / 18.0F;
        for (int i = 0; i < 4; i++) {
            Vec3 way = Vec3.directionFromRotation(0.0F, turn + i * 2.5F);
            level.sendParticles(RIME, getX() + way.x * 4.6, getY() + 1.0, getZ() + way.z * 4.6, 2, 0.08, 0.08, 0.08, 0.0);
        }
    }

    private void rupture(ServerLevel level, LivingEntity target) {
        playSound(MobSounds.GROUND_SLAM.get(), 2.0F, 0.8F);
        Vec3 foot = HeavyAttacks.inFrontOf(this, 1.6);
        HeavyAttacks.slam(level, this, foot, 2.6, 8.0F, 0.3, 0.0F, v -> ChilledEffect.apply(v, 5, 0, this));
        List<LivingEntity> marks = new ArrayList<>(arena().fighters(level));
        if (!marks.contains(target)) marks.add(target);
        int cracks = Math.min(5, 3 + headCount / 3);
        for (int i = 0; i < cracks; i++) {
            LivingEntity mark = marks.get(i < marks.size() ? i : getRandom().nextInt(marks.size()));
            Vec3 to = mark.position();
            if (i >= marks.size()) to = to.add(getRandom().nextGaussian() * 3.0, 0.0, getRandom().nextGaussian() * 3.0);
            IceFissure.run(level, this, foot, to);
        }
    }

    private void slam(ServerLevel level, LivingEntity target) {
        playSound(MobSounds.GROUND_SLAM.get(), 1.8F, 1.0F);
        HeavyAttacks.slam(level, this, HeavyAttacks.inFrontOf(this, 2.0), 3.2, 15.0F, 0.45, 3.0F, v -> ChilledEffect.apply(v, 6, 1, this));
    }

    private void nova(ServerLevel level, LivingEntity target) {
        playSound(CitadelSounds.NOVA.get(), 2.5F, 1.0F);
        FrostNova.spread(level, this);
    }

    private void callGuard(ServerLevel level, LivingEntity target) {
        arena().callGuard(level, target, headCount, false);
    }

    private void callBrutes(ServerLevel level, LivingEntity target) {
        arena().callGuard(level, target, headCount, true);
    }

    /** Frost-Blink: gone in a streak of snow, and there again behind the victim's back. */
    private void blinkBehind(LivingEntity target) {
        if (!(level() instanceof ServerLevel level)) return;
        Vec3 behind = Vec3.directionFromRotation(0.0F, target.getYRot()).scale(-2.6);
        for (Vec3 step : new Vec3[]{behind, behind.scale(-1.0), new Vec3(2.6, 0, 0), new Vec3(-2.6, 0, 0)}) {
            Vec3 spot = target.position().add(step);
            if (!level.noCollision(this, getDimensions(getPose()).makeBoundingBox(spot.x, spot.y + 0.1, spot.z)) || !arena().holds(spot)) continue;
            blink(level, spot);
            break;
        }
        lookAt(target, 360.0F, 90.0F);
        yBodyRot = yHeadRot = getYRot();
    }

    private void blink(ServerLevel level, Vec3 to) {
        Vec3 from = position();
        double length = from.distanceTo(to);
        for (double d = 0.0; d <= length; d += 0.6) {
            Vec3 p = from.lerp(to, length < 0.01 ? 0.0 : d / length);
            level.sendParticles(ParticleTypes.SNOWFLAKE, p.x, p.y + 1.6, p.z, 4, 0.25, 0.7, 0.25, 0.02);
            level.sendParticles(RIME, p.x, p.y + 1.6, p.z, 1, 0.2, 0.6, 0.2, 0.0);
        }
        level.playSound(null, from.x, from.y, from.z, CitadelSounds.BLINK.get(), getSoundSource(), 1.6F, 1.0F);
        teleportTo(to.x, to.y, to.z);
        level.playSound(null, to.x, to.y, to.z, CitadelSounds.BLINK.get(), getSoundSource(), 1.6F, 0.8F);
        level.sendParticles(ParticleTypes.POOF, to.x, to.y + 1.0, to.z, 16, 0.5, 0.9, 0.5, 0.02);
    }

    // ------------------------------------------------------------------------------------------------------- blizzard
    /** Phase two: he retreats to the dais, wraps himself in ice and lets the pylons feed the storm. */
    private void raiseBlizzard(ServerLevel level) {
        phase = 2;
        sweeping = 0;
        setTarget(null);
        getNavigation().stop();
        blink(level, Vec3.atBottomCenterOf(arena().at(SantaCitadel.KING)));
        setYBodyRot(180.0F);
        setYHeadRot(180.0F);
        setDeltaMovement(Vec3.ZERO);
        arena().raisePylons(level, headCount);
        playSound(CitadelSounds.KING_ROARS.get(), 4.0F, 0.9F);
        mood(Mood.SHIELDED);
    }

    private void storm(ServerLevel level, Arena arena) {
        if (tickCount % 20 == 0) {
            arena.freeze(level, this, tickCount);
            if (arena.pylons(level).isEmpty()) { breakShield(level); return; }
        }
        if (moodAge % 130 == 60) {
            List<ServerPlayer> marks = arena.fighters(level);
            for (int i = 0; i < Math.min(marks.size(), 1 + headCount / 2); i++) {
                IceFissure.run(level, this, HeavyAttacks.inFrontOf(this, 1.6), marks.get(getRandom().nextInt(marks.size())).position());
            }
            if (!marks.isEmpty()) playSound(MobSounds.GROUND_SLAM.get(), 1.4F, 0.7F);
        }
        if (moodAge % 240 == 40) {
            List<ServerPlayer> marks = arena.fighters(level);
            if (!marks.isEmpty()) arena.callGuard(level, marks.getFirst(), headCount, false);
        }
        if (tickCount % 3 == 0) {
            double a = tickCount * 0.35;
            level.sendParticles(ParticleTypes.SNOWFLAKE, getX() + Math.cos(a) * 1.9, getY() + 0.4 + tickCount % 40 / 13.0, getZ() + Math.sin(a) * 1.9, 3, 0.1, 0.2, 0.1, 0.01);
        }
    }

    /** The last pylon is gone: the shield bursts and he reels for six seconds. */
    private void breakShield(ServerLevel level) {
        mood(Mood.STUNNED);
        playSound(CitadelSounds.PYLON_SHATTERS.get(), 3.0F, 0.7F);
        level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.BLUE_ICE.defaultBlockState()),
            getX(), getY(0.5), getZ(), 160, 1.0, 1.4, 1.0, 0.25);
        arena().thaw(level);
    }

    // --------------------------------------------------------------------------------------------------------- damage
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(level, source, damage);
        Mood mood = mood();
        if (mood == Mood.DORMANT) {
            if (source.getEntity() instanceof ServerPlayer player && !player.isCreative()) awaken(level);
            return false;
        }
        if (mood == Mood.AWAKENING || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_FREEZING)) return false;
        if (mood == Mood.SHIELDED) {
            boolean hearthfire = source.getEntity() instanceof LivingEntity attacker && attacker.hasEffect(ModEffects.HEARTHFIRE);
            float through = 1.0F - FrostboundConfig.SERVER.frostKingShieldReduction.get().floatValue();
            damage *= hearthfire ? Math.min(1.0F, 2.5F * through) : through;
            playSound(CitadelSounds.vanilla("block.glass.hit"), 1.0F, 0.6F);
        } else if (mood == Mood.STUNNED) {
            damage *= 1.5F;
        }
        // No single blow may skip the storm or the last stand.
        if (phase < 3) damage = Math.min(damage, getHealth() - (phase == 1 ? BLIZZARD_AT - 0.1F : SHATTER_AT - 0.05F) * getMaxHealth());
        boolean hurt = damage > 0.0F && super.hurtServer(level, source, damage);
        turnTheTide(level);
        return hurt;
    }

    /** Moves the fight on once enough of him is gone. */
    private void turnTheTide(ServerLevel level) {
        float left = getHealth() / getMaxHealth();
        if (!isAlive()) return;
        if (phase == 1 && left <= BLIZZARD_AT) {
            raiseBlizzard(level);
        } else if (phase == 2 && mood() != Mood.SHIELDED && left <= SHATTER_AT) {
            phase = 3;
            playSound(CitadelSounds.KING_ROARS.get(), 4.0F, 0.7F);
            HeavyAttacks.crackGround(level, position(), 6.0);
        }
        if (phase == 3 && !cavalryCame && left <= CAVALRY_AT) {
            cavalryCame = true;
            arena().charge(level, this, headCount);
        }
    }

    @Override
    public boolean canBeAffected(net.minecraft.world.effect.MobEffectInstance effect) {
        return effect.getEffect().value().isBeneficial();
    }

    // ---------------------------------------------------------------------------------------------------------- death
    /** What he leaves behind falls when he bursts, not when he starts to rise. */
    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
        finalBlow = source;
    }

    @Override
    protected void tickDeath() {
        dying++;
        if (!(level() instanceof ServerLevel level)) return;
        setNoGravity(true);
        setDeltaMovement(0.0, dying < 50 ? 0.045 : 0.0, 0.0);
        move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
        if (dying == 1) {
            bossBar.setProgress(0.0F);
            playSound(CitadelSounds.KING_ROARS.get(), 4.0F, 0.6F);
        }
        float hue = dying / (float) DEATH_TICKS;
        for (int i = 0; i < 2 + dying / 12; i++) {
            Vec3 ray = new Vec3(getRandom().nextGaussian(), getRandom().nextGaussian() * 0.7, getRandom().nextGaussian()).normalize().scale(1.0 + hue * 2.5);
            level.sendParticles(Liberation.aurora(getRandom()), getX() + ray.x, getY(0.55) + ray.y, getZ() + ray.z, 1, 0.05, 0.05, 0.05, 0.0);
        }
        if (dying % 12 == 0) level.playSound(null, blockPosition(), CitadelSounds.CHIMES.get(), getSoundSource(), 2.0F, 0.7F + hue * 0.7F);
        if (dying >= DEATH_TICKS && !isRemoved()) {
            super.dropAllDeathLoot(level, finalBlow == null ? level.damageSources().generic() : finalBlow);
            Liberation.victory(level, arena(), position().add(0.0, 1.8, 0.0), fighters);
            remove(RemovalReason.KILLED);
        }
    }

    // ------------------------------------------------------------------------------------------------------- boss bar
    private void showBar(ServerLevel level) {
        bossBar.setProgress(Math.clamp(getHealth() / getMaxHealth(), 0.0F, 1.0F));
        for (ServerPlayer player : List.copyOf(bossBar.getPlayers())) {
            if (mood() == Mood.DORMANT || player.level() != level || distanceToSqr(player) > SCAN * SCAN) bossBar.removePlayer(player);
        }
        if (mood() == Mood.DORMANT) return;
        for (ServerPlayer player : level.players()) {
            if (distanceToSqr(player) <= SCAN * SCAN && !bossBar.getPlayers().contains(player)) bossBar.addPlayer(player);
        }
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

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.IRON_GOLEM_STEP, 0.8F, 0.6F);
    }

    // ----------------------------------------------------------------------------------------------------- animation
    @Override
    protected RawAnimation loop() {
        if (isDeadOrDying()) return DEATH;
        return switch (mood()) {
            case DORMANT -> DORMANT;
            case AWAKENING -> AWAKEN;
            case SHIELDED -> SHIELD;
            case STUNNED -> STUNNED;
            default -> IDLE;
        };
    }

    @Override
    protected void addActions(AnimationController<LegionMob> action) {
        for (String blow : new String[]{"cleave", "rupture", "summon", "slam", "nova"}) action.triggerableAnim(blow, once("attack." + blow));
    }

    /** Whether this entity belongs to his guard and goes when he goes. */
    static boolean isGuard(Entity entity) {
        return entity.entityTags().contains(Arena.GUARD);
    }
}
