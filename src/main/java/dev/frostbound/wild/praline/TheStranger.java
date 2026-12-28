package dev.frostbound.wild.praline;

import dev.frostbound.citadel.Advances;
import dev.frostbound.survival.BlizzardManager;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.Wild;
import dev.frostbound.wild.WildMonster;
import dev.frostbound.wild.tinsel.Footing;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Somebody bought claim No. 7, and then somebody else bought claim No. 7. The two of them had agreed on noon. One has been waiting ever since, for it has been eight minutes to twelve for so long that there is hardly anything left of him but
 * ice, caramel and dust. He takes everybody for the other one.
 *
 * <p><b>The duel.</b> He opens his watch, draws a ring in the dust around one player's feet, and a clock comes out of the ground beside him. Whoever stays in the ring has accepted. The clock strikes eight minutes; once, nobody knows after which, it
 * sticks for a moment. Then it is noon, and there are {@link #THROW} ticks to be quicker than he is.
 *
 * <p><b>To draw</b> is to swing the arm, whatever is in the hand or nothing at all, to start bending a bow, loading a crossbow or lifting a trident, or to let anything fly. To hold something ready is not, nor is lifting a shield, eating or sneaking.
 * <ul>
 * <li>after the bell and before his splinter has left his hand: won. He goes down on one knee, open to everybody; the second time he has had what he was waiting for, and leaves in peace;</li>
 * <li>before the bell: he shakes his head and throws at once, harder, and it is cold. The last {@link #NEARLY} ticks count as after it: nobody can have meant those;</li>
 * <li>not at all: he throws. A step aside is enough, and so is a shield, or a wall.</li>
 * </ul>
 * <b>To decline</b> one walks out of the ring at any time before the bell. He tips his hat and leaves that one alone. A stopped watch held up says the same.
 *
 * <p><b>Friends</b> may ring a bell: he takes it for noon, looks at his watch, and everybody has time. If one of them strikes him while it is not their duel, the duel is off, and the splinters are for them.
 */
public class TheStranger extends WildMonster {
    static final Act CUFF = Act.still("attack.cuff", 16), CHALLENGE = Act.still("attack.challenge", 60), COUNT = Act.looping("attack.count", 160, true), DRAW = Act.still("attack.draw", 44), FOUL = Act.still("attack.foul", 38),
        TIP_HAT = Act.still("misc.tip_hat", 40), GREET = Act.still("misc.greet", 36), BEATEN = Act.still("misc.beaten", 80), FOOLED = Act.still("misc.fooled", 60), SHUT = Act.still("misc.shut", 24), SETTLED = Act.still("misc.settled", 80);

    /** The splinter leaves his hand so many ticks after the bell: 1.4 seconds, of which a bad line may take a fifth. */
    static final int THROW = 28;
    static final int NEARLY = 3, BEATS = 8, BEAT = 10, FOUL_THROW = 22;
    /** The ring goes where they go for so long; and what they do with their hands does not count before this. */
    static final int MARKED = 20, SERIOUS = 30;
    static final double RING = 3, FAR = 12;
    /** How long he leaves somebody alone who has declined. */
    static final int PEACE = 1800;
    private static final int ANGER = 200;
    private static final double WON = 8, OPEN = 1.5;
    private static final DustParticleOptions DUST = new DustParticleOptions(0xC99A62, 1.1F);

    private final Map<UUID, Long> peace = new HashMap<>(), met = new HashMap<>();
    private @Nullable ServerPlayer challenged;
    private @Nullable LivingEntity rude;
    private @Nullable StrangerNoon noon;
    private Vec3 mark = Vec3.ZERO, aim = Vec3.ZERO;
    private LivingEntity.@Nullable SwingDescription swung;
    private boolean using, drawn;
    private int angry, stuckAfter, stuckFor, beats, wins, cool;

    public TheStranger(EntityType<? extends TheStranger> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 32).add(Attributes.ATTACK_DAMAGE, 3.5).add(Attributes.MOVEMENT_SPEED, 0.23).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.KNOCKBACK_RESISTANCE, 0.4)
            .add(Attributes.STEP_HEIGHT, 1);
    }

    /** By night, and around the hour he had agreed on. */
    static boolean hours(EntityType<TheStranger> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        if (Wild.<TheStranger>atNight().test(type, level, reason, pos, random)) return true;
        long now = BlizzardManager.timeOfDay(level.getLevel().getServer());
        return now > 5000 && now < 7000 && Wild.<TheStranger>anytime().test(type, level, reason, pos, random);
    }

    @Override protected Act[] repertoire() { return new Act[] {CUFF, CHALLENGE, COUNT, DRAW, FOUL, TIP_HAT, GREET, BEATEN, FOOLED, SHUT, SETTLED}; }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new Keep());
    }

    @Nullable ServerPlayer challenged() { return challenged; }
    @Nullable StrangerNoon noon() { return noon; }
    boolean isAngry() { return angry > 0; }
    int wins() { return wins; }
    Vec3 mark() { return mark; }

    /** So many ticks after the count has begun it is noon. */
    int bellAt() { return BEATS * BEAT + stuckFor; }

    /** Is there a duel that is not decided yet? */
    private boolean dueling() { return challenged != null && (acts().is(CHALLENGE) || acts().is(COUNT) || acts().is(DRAW)); }

    // ------------------------------------------------------------------------- whom, and where
    private boolean atPeaceWith(LivingEntity one) { return peace.getOrDefault(one.getUUID(), 0L) > level().getGameTime(); }

    @Override public boolean canAttack(LivingEntity target) { return super.canAttack(target) && !atPeaceWith(target); }

    @Override protected boolean ready(LivingEntity target) { return target instanceof ServerPlayer; }

    private boolean fits(ServerPlayer one) {
        double far = distanceTo(one);
        return one.isAlive() && !one.isCreative() && !one.isSpectator() && one.onGround() && !one.isPassenger() && !one.isSleeping() && far > 3 && far < FAR && Math.abs(one.getY() - getY()) < 3 && canAttack(one) && !holdsWatch(one)
            && hasLineOfSight(one) && level().getEntitiesOfClass(TheStranger.class, getBoundingBox().inflate(24), s -> s != this && s.challenged == one).isEmpty();
    }

    private static boolean holdsWatch(Player one) { return one.getMainHandItem().is(PralineLife.STOPPED_WATCH) || one.getOffhandItem().is(PralineLife.STOPPED_WATCH); }

    /** Of several he takes the one with whom it is the longest ago. */
    @Override
    public boolean perform(ServerLevel level) {
        if (acts().busy() || !onGround()) return false;
        ServerPlayer one = level.players().stream().filter(this::fits).min(Comparator.<ServerPlayer>comparingLong(p -> met.getOrDefault(p.getUUID(), 0L)).thenComparingDouble(this::distanceToSqr)).orElse(null);
        Vec3 clock = one == null ? null : roomForNoon(level, one);
        if (clock == null) return false;
        challenged = one;
        mark = one.position();
        met.put(one.getUUID(), level.getGameTime());
        setTarget(one);
        getNavigation().stop();
        stuckAfter = 4 + random.nextInt(4);
        stuckFor = 10 + random.nextInt(21);
        beats = -1;
        drawn = false;
        noon = new StrangerNoon(level, this, clock, one.position());
        acts().start(CHALLENGE);
        one.sendOverlayMessage(Component.translatable("message.frostbound.stranger.challenge"));
        return true;
    }

    /** Beside him if there is room for it, else behind him: a dial as wide as a door is high, on firm ground, that the one it is for can see. */
    private @Nullable Vec3 roomForNoon(ServerLevel level, ServerPlayer one) {
        Vec3 way = position().subtract(one.position()).multiply(1, 0, 1).normalize(), side = new Vec3(-way.z, 0, way.x);
        double hand = random.nextBoolean() ? 1 : -1;
        for (double[] off : new double[][] {{1.4, 2.2 * hand}, {1.4, -2.2 * hand}, {2.6, 0}, {0.4, 2.8 * hand}, {0.4, -2.8 * hand}, {4, 0}}) {
            Vec3 at = position().add(way.scale(off[0])).add(side.scale(off[1]));
            BlockPos p = Footing.near(level, BlockPos.containing(at.x, getY() + 0.5, at.z), 1, 1, 3);
            if (p == null) continue;
            Vec3 foot = new Vec3(at.x, p.getY(), at.z);
            boolean room = Footing.clear(level, one.getEyePosition(), foot.add(0, 1.7, 0), this);
            for (int k = -1; k <= 1 && room; k++) for (int y = 0; y < 3 && room; y++) room = Footing.open(level, BlockPos.containing(foot.add(side.scale(k * 1.35)).add(0, y + 0.5, 0)));
            if (room) return foot;
        }
        return null;
    }

    // ------------------------------------------------------------------------- what they do with their hands
    /** Somebody has let something fly. */
    static void shot(Player who) {
        for (TheStranger one : who.level().getEntitiesOfClass(TheStranger.class, who.getBoundingBox().inflate(24), s -> s.challenged == who)) one.drawn = true;
    }

    private void watchHands(ServerPlayer one, boolean counts) {
        LivingEntity.SwingDescription now = one.getCurrentSwing();
        if (counts && now != null && now != swung) drawn = true;
        swung = now;
        ItemUseAnimation how = one.isUsingItem() ? one.getUseItem().getUseAnimation() : ItemUseAnimation.NONE;
        boolean aims = how == ItemUseAnimation.BOW || how == ItemUseAnimation.CROSSBOW || how == ItemUseAnimation.TRIDENT || how == ItemUseAnimation.SPEAR;
        if (counts && aims && !using) drawn = true;
        using = aims;
        if (!counts) drawn = false;
    }

    /** Any bell will do. He has been listening for one for so long. */
    static void bell(Level where, SoundEvent sound, float volume, Vec3 at) {
        if (!(where instanceof ServerLevel level) || volume < 0.6F || sound != SoundEvents.BELL_BLOCK) return;
        for (TheStranger one : level.getEntitiesOfClass(TheStranger.class, AABB.ofSize(at, 48, 24, 48), s -> s.acts().is(COUNT) && s.challenged != null)) one.fooled(level);
    }

    // ------------------------------------------------------------------------- every tick
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (angry > 0) angry--;
        if (cool > 0) cool--;
        if (challenged != null && !acts().busy()) over(level, false);
        if (tickCount % 10 != 0 || acts().busy() || angry > 0) return;
        for (ServerPlayer one : level.players()) if (holdsWatch(one) && distanceToSqr(one) < 100 && canAttack(one) && !one.isSpectator() && hasLineOfSight(one)) {
            leaveAlone(level, one);
            return;
        }
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == CUFF) {
            if (getTarget() != null) face(getTarget().position());
            if (gone == 7) {
                playSound(PralineLife.CUFF.get(), 1, 1);
                for (LivingEntity one : Blows.before(this, 2.4, 110)) Blows.strike(level, this, one, 1, position(), 0.5);
            }
            return;
        }
        if (act == SETTLED) {
            if (gone == 6) playSound(PralineLife.SETTLED.get(), 1.4F, 1);
            if (gone > 30 && gone % 4 == 0) level.sendParticles(DUST, getX(), getY() + 1.4 - gone * 0.014, getZ(), 5, 0.3, 0.3, 0.3, 0);
            return;
        }
        if (act == TIP_HAT && gone == 17 || act == GREET && gone == 9) playSound(PralineLife.TIP.get(), 1, 1);
        if (act == SHUT && gone == 10) playSound(PralineLife.SHUT.get(), 1, 1);
        if (act == FOUL) {
            foul(level, gone);
            return;
        }
        ServerPlayer one = challenged;
        if (one == null) return;
        if (!one.isAlive() || one.isRemoved() || one.level() != level || one.isCreative() || one.isSpectator() || distanceToSqr(one) > 24 * 24) {
            if (act != BEATEN) over(level, true);
            return;
        }
        if (act == CHALLENGE) challenge(level, one, gone);
        else if (act == COUNT) count(level, one, gone);
        else if (act == DRAW) draw(level, one, gone);
        else if (act == FOOLED) {
            watchHands(one, gone > 0);
            if (drawn) won(level, one);
        }
    }

    private void challenge(ServerLevel level, ServerPlayer one, int gone) {
        face(one.position());
        watchHands(one, gone >= SERIOUS);
        if (gone < MARKED) mark = one.position();
        if (gone == 14) playSound(PralineLife.CHALLENGE.get(), 1.4F, 1);
        if (gone == 16 && noon != null) level.addFreshEntity(noon);
        ring(level, gone);
        if (declined(level, one)) return;
        if (drawn) early(level, one);
    }

    private void count(ServerLevel level, ServerPlayer one, int gone) {
        face(one.position());
        watchHands(one, true);
        ring(level, gone);
        if (declined(level, one)) return;
        if (drawn && gone < bellAt() - NEARLY) {
            early(level, one);
            return;
        }
        if (gone >= bellAt()) {
            strikes(level);
            acts().start(DRAW);
            one.sendOverlayMessage(Component.translatable("message.frostbound.stranger.noon"));
            return;
        }
        int into = gone - stuckAfter * BEAT, beat = into < BEAT ? gone / BEAT : into < BEAT + stuckFor ? stuckAfter : (gone - stuckFor) / BEAT;
        boolean stuck = into >= BEAT && into < BEAT + stuckFor;
        if (beat != beats) {
            beats = beat;
            if (beat > 0 && noon != null) {
                noon.show(StrangerNoon.BEAT + beat);
                noon.playSound(PralineLife.TICK.get(), 1.6F, 0.8F + beat * 0.05F);
            }
        } else if (stuck && into == BEAT && noon != null) {
            noon.show(StrangerNoon.STUCK + beat);
            noon.playSound(PralineLife.STUCK.get(), 1.4F, 1);
        }
    }

    private void draw(ServerLevel level, ServerPlayer one, int gone) {
        watchHands(one, true);
        if (gone < THROW && drawn) {
            won(level, one);
            return;
        }
        if (gone < THROW - 4) aim = one.position().add(0, one.getBbHeight() * 0.55, 0);                             // where they were a moment ago: a step aside is enough
        if (gone < THROW) face(aim);
        if (gone == 14) playSound(PralineLife.CRACK.get(), 1, 1);
        if (gone == THROW) {
            fling(level, aim, 1.15, false);
            one.sendOverlayMessage(Component.translatable("message.frostbound.stranger.late"));
        }
    }

    /** He shakes his head. Somebody could not wait, or it was none of their business. */
    private void foul(ServerLevel level, int gone) {
        LivingEntity at = rude;
        if (at == null || at.isRemoved() || at.level() != level) return;
        if (gone < FOUL_THROW - 4) aim = at.position().add(0, at.getBbHeight() * 0.55, 0);
        if (gone < FOUL_THROW) face(aim);
        if (gone == 2) playSound(PralineLife.FOUL.get(), 1.2F, 1);
        if (gone == 12) playSound(PralineLife.CRACK.get(), 1, 0.9F);
        if (gone != FOUL_THROW) return;
        if (at == challenged) fling(level, aim, 1.7, true);
        else for (int k = -2; k <= 2; k++) fling(level, hand().add(aim.subtract(hand()).yRot(k * 0.16F)), 1.4, true);
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == CHALLENGE) acts().start(COUNT);
        else if (act == SETTLED) settled(level);
        else if (act == COUNT) over(level, true);                                                                   // after FOOLED he has put it away already
        else if (act != CUFF) over(level, false);
    }

    // ------------------------------------------------------------------------- how it ends
    private boolean declined(ServerLevel level, ServerPlayer one) {
        if (one.position().subtract(mark).horizontalDistance() <= RING && !holdsWatch(one)) return false;
        leaveAlone(level, one);
        one.sendOverlayMessage(Component.translatable("message.frostbound.stranger.declined"));
        return true;
    }

    private void leaveAlone(ServerLevel level, ServerPlayer one) {
        boolean watch = acts().is(COUNT) || acts().is(CHALLENGE) && acts().gone() > 32;                                // it is in his hand by then
        peace.put(one.getUUID(), level.getGameTime() + PEACE);
        noonGoes();
        challenged = null;
        setTarget(null);
        setLastHurtByMob(null);
        face(one.position());
        acts().start(watch ? TIP_HAT : GREET);
    }

    private void early(ServerLevel level, ServerPlayer one) {
        rude = one;
        noonGoes();
        acts().start(FOUL);
        one.sendOverlayMessage(Component.translatable("message.frostbound.stranger.early"));
    }

    private void won(ServerLevel level, ServerPlayer one) {
        wins++;
        noonGoes();
        Vec3 at = hip(), from = one.getEyePosition().add(0, -0.35, 0);
        Blows.line(level, from.add(at.subtract(from).normalize().scale(0.8)), at, DUST, 0.3);                       // whose arm it was that did this, and where it struck
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 16, 0.2, 0.2, 0.2, 0.3);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.HONEY_BLOCK.defaultBlockState()), at.x, at.y, at.z, 22, 0.12, 0.2, 0.12, 0.12);
        playSound(PralineLife.BEATEN.get(), 1.4F, 1);
        one.sendOverlayMessage(Component.translatable("message.frostbound.stranger.won"));
        Advances.grant(List.of(one), "high_noon");
        if (wins >= 2) {
            acts().start(SETTLED);
            return;
        }
        acts().stop();
        damageCooldownTime = 0;
        hurtServer(level, damageSources().playerAttack(one), (float) WON);
        damageCooldownTime = 0;                                                                                   // the blow that has won it may land as well
        angry = 0;
        if (isAlive()) acts().start(BEATEN);
    }

    private void fooled(ServerLevel level) {
        strikes(level);
        drawn = false;
        acts().start(FOOLED);
        challenged.sendOverlayMessage(Component.translatable("message.frostbound.stranger.fooled"));
    }

    /** He has kept his appointment. */
    private void settled(ServerLevel level) {
        ServerPlayer one = challenged;
        over(level, false);
        DamageSource how = one == null ? damageSources().generic() : damageSources().playerAttack(one);
        if (one != null) setLastHurtByPlayer(one, 100);
        dropAllDeathLoot(level, how);
        if (random.nextInt(2) == 0) spawnAtLocation(level, PralineLife.SECOND_DEED.toStack());
        level.sendParticles(DUST, getX(), getY() + 0.2, getZ(), 24, 0.35, 0.15, 0.35, 0);
        discard();
    }

    /** No duel any more. He forgets nothing else: whom he leaves alone, and how often he has lost. */
    private void over(ServerLevel level, boolean shut) {
        noonGoes();
        challenged = null;
        rude = null;
        drawn = false;
        if (shut) acts().start(SHUT);
    }

    private void noonGoes() {
        if (noon == null) return;
        if (!noon.isAddedToLevel()) noon.discard();
        else noon.goes();
        noon = null;
    }

    private void strikes(ServerLevel level) {
        if (noon == null) return;
        noon.show(StrangerNoon.NOON);
        noon.playSound(PralineLife.TWELVE.get(), 2.5F, 1);
        Vec3 at = noon.position();
        level.sendParticles(ParticleTypes.POOF, at.x, at.y + 1.6, at.z, 30, 0.9, 0.9, 0.9, 0.05);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (acts().is(SETTLED) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        boolean open = acts().is(BEATEN) || acts().is(FOOLED);
        boolean hurt = super.hurtServer(level, source, open ? (float) (amount * OPEN) : amount);
        if (!hurt || !isAlive() || !(source.getEntity() instanceof LivingEntity by) || by == this || Blows.ownSide(by)) return hurt;
        if (dueling()) {
            if (by == challenged || !(by instanceof ServerPlayer friend) || friend.isCreative()) return true;
            noonGoes();                                                                                         // it was not theirs
            challenged = null;
            rude = friend;
            anger(friend);
            acts().start(FOUL);
            friend.sendOverlayMessage(Component.translatable("message.frostbound.stranger.rude"));
        } else if (!open && by != challenged) anger(by);
        return true;
    }

    private void anger(LivingEntity by) {
        peace.remove(by.getUUID());
        angry = ANGER;
        if (canAttack(by)) setTarget(by);
    }

    /** Dead, unloaded, in another world: the clock and the ring belong to him. */
    @Override
    public void remove(RemovalReason reason) {
        if (noon != null) noon.discard();
        noon = null;
        challenged = null;
        super.remove(reason);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        noonGoes();
        challenged = null;
    }

    // ------------------------------------------------------------------------- small things
    private void face(Vec3 to) {
        float yaw = (float) (Mth.atan2(to.z - getZ(), to.x - getX()) * Mth.RAD_TO_DEG) - 90;
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    Vec3 hand() {
        Vec3 way = Vec3.directionFromRotation(0, yBodyRot);
        return position().add(way.scale(0.6)).add(-way.z * 0.35, 1.65, way.x * 0.35);
    }

    /** Where the holster is, and his hand beside it. */
    private Vec3 hip() {
        Vec3 way = Vec3.directionFromRotation(0, yBodyRot);
        return position().add(way.scale(0.1)).add(-way.z * 0.4, 0.95, way.x * 0.4);
    }

    private void fling(ServerLevel level, Vec3 to, double times, boolean cold) {
        playSound(PralineLife.THROW.get(), 1, 1);
        level.addFreshEntity(new CaramelShard(level, this, hand(), to.subtract(hand()).normalize(), times, cold));
    }

    /** A line of dust from him to them, and a ring around their feet. While it still follows them it is thin. */
    private void ring(ServerLevel level, int gone) {
        if (gone % 4 != 0) return;
        Vec3 at = mark.add(0, 0.05, 0);
        Blows.ring(level, at, RING, DUST, gone < MARKED && acts().is(CHALLENGE) ? 12 : 30);
        if (!acts().is(CHALLENGE)) return;
        Vec3 way = at.subtract(position()).multiply(1, 0, 1);
        double far = way.length() - RING;
        if (far > 1) Blows.line(level, position().add(0, 0.1, 0).add(way.normalize().scale(0.6)), position().add(0, 0.1, 0).add(way.normalize().scale(far * Math.min(1, gone / 20.0))), DUST, 0.5);
    }

    /** He keeps the distance at which such things are settled. Only when somebody has struck him out of turn, or when it is no player, does he come nearer. */
    private final class Keep extends Goal {
        Keep() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override public boolean canUse() { return getTarget() != null && getTarget().isAlive() && !acts().busy(); }
        @Override public void stop() { getNavigation().stop(); }
        /** The game asks a goal only every other tick, which one depends on the number of the mob: half of them would never see a tick that can be divided by eight. */
        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) return;
            getLookControl().setLookAt(target, 30, 30);
            double far = distanceTo(target);
            if (far < 2.3 && cool == 0 && hasLineOfSight(target)) {
                cool = 30;
                acts().start(CUFF);
                return;
            }
            if (tickCount % 8 != 0) return;
            if (angry > 0 || target instanceof Mob || far > 9) getNavigation().moveTo(target, angry > 0 ? 1.2 : 1);
            else if (far < 5.5) {
                Vec3 away = getNavigation().isDone() ? DefaultRandomPos.getPosAway(TheStranger.this, 6, 3, target.position()) : null;
                if (away != null) getNavigation().moveTo(away.x, away.y, away.z, 1.1);
            } else getNavigation().stop();
        }
    }
}
