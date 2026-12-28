package dev.frostbound.wild.bellflower;

import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.WildMonster;
import dev.frostbound.wild.tinsel.Footing;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * It stood outside the arch of honor in its best coat, and there was no card with its name. When the music stopped and everybody had gone it went in. The floor is free now. It dances, one hand behind its back and the
 * other one held out to nobody, and whoever comes by is asked.
 *
 * <p>It bows, for as long as three beats take, and then it glides in a straight line to where one has been standing. Whoever has stepped aside sees a hand close on nothing. Whoever is caught is led round at arm's
 * length, one turn to three beats, twice one way and then the other, and it gets colder with every turn. Pull against the turn, on four beats altogether, and the hand slips. A friend need only tap it on the shoulder: it knows
 * what is proper. Without a level floor on all sides there is no dancing: a wall at one's back or an old pasture wall beside one is as good as a refusal.
 */
public class LastDance extends WildMonster {
    /** One beat, in ticks. Three of them are a turn, three turns are the dance. */
    static final int BEAT = 10, TURN = 3 * BEAT, DANCE = 3 * TURN;
    static final Act BOW = Act.still("attack.bow", 30), REACH = Act.still("attack.reach", 16), WALTZ = Act.looping("attack.waltz", DANCE, true), MISS = Act.still("attack.miss", 40), FREED = Act.still("attack.freed", 50),
        THANK = Act.still("attack.thank", 36), SLAP = Act.still("attack.slap", 16), ALONE = Act.looping("misc.alone", 2 * 2 * TURN, true);
    private static final EntityDataAccessor<Float> LED = SynchedEntityData.defineId(LastDance.class, EntityDataSerializers.FLOAT);
    /** At arm's length. */
    static final double ARM = 1.05;
    /** By how many degrees it turns in a tick, how far it asks somebody, how fast it comes. */
    private static final float ROUND = 7.7F;
    private static final double FAR = 8, GLIDE = 0.55;
    /** So many beats against the turn, or so many blows of whoever it holds. */
    static final int AGAINST = 4, BLOWS = 3;
    /** Its waltz, three notes to the turn, in half tones above the lowest one of a note block. */
    private static final int[] TUNE = {22, 20, 18, 17, 15, 14, 15, 10, 3}, BASS = {3, 10, 3};

    private Vec3 aim = Vec3.ZERO;
    private int round = 1, against, pulled, blows;
    /** Has it asked anybody yet, or is there no floor here to ask for? */
    private boolean asked;
    private boolean opening;
    /** How far whoever it leads has walked, as the game counts steps. */
    private float steps, stride;
    /** Where it looks while it leads, now and a tick ago. Only for the one who watches. */
    private float led, ledBefore;
    private int carried = -1;
    /** How much of the turn those who are led round are turned themselves. 0 for whoever does not want the game to move their view. */
    static float whirl = 1;

    public LastDance(EntityType<? extends LastDance> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.ATTACK_DAMAGE, 3.5).add(Attributes.MOVEMENT_SPEED, 0.26).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.STEP_HEIGHT, 1)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
    }

    @Override protected Act[] repertoire() { return new Act[] {BOW, REACH, WALTZ, MISS, FREED, THANK, SLAP, ALONE}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(LED, 0F);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, false) {
            /** First it asks. Until then it keeps its distance. */
            @Override
            public void tick() {
                LivingEntity target = getTarget();
                if (asked || target == null || distanceToSqr(target) > 4.5 * 4.5 || !hasLineOfSight(target)) super.tick();
                else {
                    getNavigation().stop();
                    getLookControl().setLookAt(target, 30, 30);
                }
            }

            @Override
            protected void checkAndPerformAttack(LivingEntity target) {
                if (!asked || acts().busy() || !canPerformAttack(target)) return;
                resetAttackCooldown();
                acts().start(SLAP);
            }
        });
    }

    // ------------------------------------------------------------------------- may I
    private static boolean leads(LivingEntity one) { return !one.isPassenger() && !one.isVehicle() && !one.isSleeping() && one.getBbWidth() < 1 && one.getBbHeight() < 2.4; }

    @Override
    protected boolean ready(LivingEntity target) {
        double far = distanceToSqr(target);
        return far > 4 && far < FAR * FAR && Math.abs(target.getY() - getY()) < 1.6 && leads(target) && hasLineOfSight(target);
    }

    /** It asks only where there is a floor. */
    @Override
    public boolean perform(ServerLevel level) {
        LivingEntity target = getTarget();
        if (target == null || !onGround() || isVehicle() || !ready(target)) return false;
        Vec3 there = target.position(), back = position().subtract(there).multiply(1, 0, 1).normalize().scale(ARM);
        asked = true;
        if (!floor(level, new Vec3(there.x + back.x, ground(level, there), there.z + back.z), target)) return false;
        aim = there;
        face(there);
        acts().start(BOW);
        return true;
    }

    private static double ground(ServerLevel level, Vec3 at) {
        BlockPos foot = Footing.near(level, BlockPos.containing(at.x, at.y + 0.1, at.z), 0, 3, 1);                   // whoever jumps comes down again
        return foot == null ? at.y : Math.min(at.y, foot.getY());
    }

    /** Is there room for somebody to be led round this place, with firm ground under every step? */
    private boolean floor(ServerLevel level, Vec3 middle, LivingEntity one) {
        for (int k = 0; k < 12; k++) if (!step(level, middle, k * 30, one)) return false;
        return true;
    }

    private boolean step(ServerLevel level, Vec3 middle, float yaw, LivingEntity one) {
        Vec3 at = middle.add(Vec3.directionFromRotation(0, yaw).scale(ARM));
        AABB room = one.getDimensions(one.getPose()).makeBoundingBox(at.add(0, 0.02, 0)).deflate(0.04, 0, 0.04);
        if (!level.noCollision(one, room) || level.containsAnyLiquid(room.expandTowards(0, -0.6, 0))) return false;
        return !level.noCollision(one, room.move(0, -0.6, 0));                                                      // and nothing one could fall into
    }

    private void face(Vec3 to) {
        float yaw = (float) (Mth.atan2(to.z - getZ(), to.x - getX()) * Mth.RAD_TO_DEG) - 90;
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    private void note(net.neoforged.neoforge.registries.DeferredHolder<SoundEvent, SoundEvent> what, int tone, float loud) { playSound(what.get(), loud, (float) Math.pow(2, (tone - 12) / 12.0)); }

    // ------------------------------------------------------------------------- the dance
    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == BOW) {
            LivingEntity target = getTarget();
            if (gone < 16 && target != null && target.isAlive() && distanceToSqr(target) < (FAR + 2) * (FAR + 2)) {
                aim = new Vec3(target.getX(), ground(level, target.position()), target.getZ());
                face(aim);
            }
            if (gone % BEAT == 1) note(BellflowerLife.STEP, gone < BEAT ? 5 : gone < 2 * BEAT ? 8 : 12, 0.5F + gone * 0.025F);     // one, two, three
            if (gone >= 8 && gone % 4 == 0) {
                Blows.line(level, position().add(0, 0.1, 0), aim.add(0, 0.1, 0), ParticleTypes.SNOWFLAKE, 0.5);
                Blows.ring(level, aim, 0.8, ParticleTypes.SNOWFLAKE, 12);
            }
        } else if (act == REACH) reach(level, gone);
        else if (act == WALTZ) lead(level, gone);
        else if (act == MISS && gone == 2) playSound(BellflowerLife.CLUTCH.get(), 0.7F, 1.3F);
        else if (act == SLAP && gone == 7) {
            for (LivingEntity one : Blows.before(this, 2.6, 80)) if (hasLineOfSight(one)) Blows.strike(level, this, one, 1, position(), 0.4);
        } else if (act == ALONE && gone % BEAT == 0) {
            if (gone % TURN == 0) note(BellflowerLife.BASS, 3, 0.35F);
            else playSound(BellflowerLife.STEP.get(), 0.25F, 1.1F);
            if (gone >= 2 * TURN) note(BellflowerLife.WALTZ, TUNE[gone / BEAT - 6], 0.25F);
        }
    }

    /** In a straight line, over level ground, with one hand out. A wall is the end of it, and so is an edge. */
    private void reach(ServerLevel level, int gone) {
        if (gone == 0) playSound(BellflowerLife.GLIDE.get(), 0.9F, 1);
        double fast = GLIDE * Math.min(1, (gone + 1) / 3.0);
        Vec3 way = Vec3.directionFromRotation(0, yBodyRot), next = position().add(way.scale(fast));
        LivingEntity one = Blows.around(this, position().add(way.scale(0.9)), 0.55, 1.8).stream().filter(LastDance::leads).filter(this::hasLineOfSight).min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if (one != null) {                                                                                         // it comes as near as its arm is long, and only then does it take hold: nobody is torn toward it
            Vec3 off = one.position().subtract(position()).multiply(1, 0, 1), before = position();
            double over = off.length() - ARM;
            if (over > 0.02) move(MoverType.SELF, off.normalize().scale(Math.min(over, fast)).add(0, -0.1, 0));
            if (over <= fast || position().subtract(before).horizontalDistanceSqr() < 1.0E-3) seize(level, one);
            return;
        }
        boolean past = aim.subtract(position()).dot(way) < -0.3;
        BlockPos under = Footing.near(level, BlockPos.containing(next.x, getY() + 0.1, next.z), 1, 2, 2);
        if (past || under == null) {
            acts().start(MISS);
            return;
        }
        Vec3 was = position();
        move(MoverType.SELF, way.scale(fast).add(0, -0.1, 0));
        if (position().subtract(was).horizontalDistanceSqr() < fast * fast * 0.1) acts().start(MISS);
        level.sendParticles(ParticleTypes.SNOWFLAKE, was.x, was.y + 0.1, was.z, 3, 0.25, 0.05, 0.25, 0.01);
    }

    public @Nullable LivingEntity partner() { return getFirstPassenger() instanceof LivingEntity one ? one : null; }

    /** False, and it has only touched them, if there is no floor here. */
    boolean seize(ServerLevel level, LivingEntity one) {
        face(one.position());
        if (!floor(level, position(), one)) {
            acts().start(MISS);
            return false;
        }
        led = ledBefore = yBodyRot;
        entityData.set(LED, led);
        round = random.nextBoolean() ? 1 : -1;
        against = pulled = blows = 0;
        acts().start(WALTZ);                                                                                      // before it holds them: who is led has to know whether one can get off
        if (!one.startRiding(this, true, true)) {
            acts().start(MISS);
            return false;
        }
        playSound(BellflowerLife.CLUTCH.get(), 1, 1);
        Blows.chill(one, 3, this);
        return true;
    }

    /**
     * How fast it leads in this tick of the dance, 1 being {@link #ROUND}. The first step of three is the long one. It sets out softly, comes to rest before it goes the other way round, and again at the end: no two people
     * turn about in the twentieth part of a second.
     */
    static float pace(int gone) {
        int in = gone % TURN, bar = gone / TURN;
        float pace = 1 + 0.45F * Mth.cos(Mth.TWO_PI * in / TURN);
        if (bar != 1) pace *= Math.min(1, (in + 1) / 6F);
        if (bar != 0) pace *= Math.min(1, (TURN - 1 - in) / 8F);
        return pace;
    }

    private void lead(ServerLevel level, int gone) {
        LivingEntity one = partner();
        if (one == null || !one.isAlive()) {
            letGo(false);
            return;
        }
        int beat = gone / BEAT, bar = gone / TURN;
        int way = bar == 2 ? -round : round;
        float next = led + way * ROUND * pace(gone) * (1 - 0.18F * against);                      // whoever pulls makes it heavy going
        if (!step(level, position(), next, one)) {
            letGo(true);
            return;
        }
        led = next;
        entityData.set(LED, led);
        setYRot(led);
        yBodyRot = yHeadRot = led;
        setDeltaMovement(Vec3.ZERO);
        if (gone % BEAT == 0) {
            if (gone % TURN == 0) note(BellflowerLife.BASS, BASS[bar], 0.9F);
            else playSound(BellflowerLife.STEP.get(), 0.6F, 1);
            note(BellflowerLife.WALTZ, TUNE[beat], 0.7F);
        }
        if (pullsAgainst(one, way)) pulled++;
        if (gone % BEAT == BEAT - 1) {
            if (pulled >= BEAT / 2) {
                against++;
                playSound(BellflowerLife.SLIP.get(), 0.9F, 0.7F + 0.2F * against);
                Vec3 hand = position().add(Vec3.directionFromRotation(0, led).scale(0.7)).add(0, 1.3, 0);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()), hand.x, hand.y, hand.z, 4 * against, 0.1, 0.1, 0.1, 0.05);
                if (against >= AGAINST) {
                    letGo(true);
                    return;
                }
            }
            pulled = 0;
        }
        if (gone % TURN == TURN - 1) {                                                                             // colder with every turn
            Blows.strike(level, this, one, 0.45, position(), 0);
            Blows.chill(one, 3 + bar, this);
            if (!one.isAlive()) return;
        }
        if (gone % 2 == 0) level.sendParticles(ParticleTypes.SNOWFLAKE, one.getX(), one.getY() + 0.1, one.getZ(), 1, 0.15, 0.05, 0.15, 0.01);
    }

    /** Heels in the snow, or a step to the other side: whatever way one looks, it counts where one wants to go. */
    private boolean pullsAgainst(LivingEntity one, int way) {
        if (!(one instanceof ServerPlayer player)) return false;
        Input keys = player.getLastClientInput();
        if (keys.shift()) return true;
        double ahead = (keys.forward() ? 1 : 0) - (keys.backward() ? 1 : 0), left = (keys.left() ? 1 : 0) - (keys.right() ? 1 : 0);
        if (ahead == 0 && left == 0) return false;
        Vec3 front = Vec3.directionFromRotation(0, player.getYRot()), side = Vec3.directionFromRotation(0, player.getYRot() - 90);
        Vec3 wish = front.scale(ahead).add(side.scale(left)).normalize(), goes = Vec3.directionFromRotation(0, led + 90 * way);
        return wish.dot(goes) < -0.35;
    }

    /** @param torn against its will: then it stands there for a while and does not know what to do with its hands */
    void letGo(boolean torn) {
        LivingEntity one = partner();
        if (one != null) {
            opening = true;
            one.stopRiding();
            opening = false;
            one.resetFallDistance();
            if (isAlive()) setDeltaMovement(getDeltaMovement().add(position().subtract(one.position()).multiply(1, 0, 1).normalize().scale(0.4)));      // a step back, or its hat would hit them when it bows
        }
        if (!isAlive()) return;
        if (torn) playSound(BellflowerLife.SLIP.get(), 1.2F, 0.6F);
        acts().start(torn ? FREED : THANK);
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == BOW) {
            face(aim);
            acts().start(REACH);
        } else if (act == REACH) acts().start(MISS);
        else if (act == WALTZ) letGo(false);
    }

    /** Nobody gets out of it by simply getting off. */
    boolean holds(Entity one) { return isAlive() && !isRemoved() && !opening && acts().is(WALTZ) && one instanceof Player p && p.isShiftKeyDown(); }

    // ------------------------------------------------------------------------- friends, and blows
    /** One may cut in. Then it lets go at once. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!acts().is(WALTZ) || partner() == null || partner() == player) return super.mobInteract(player, hand);
        if (level() instanceof ServerLevel) {
            playSound(BellflowerLife.STEP.get(), 1, 1.4F);
            letGo(true);
            face(player.position());                                                                                // and bows to whoever has tapped it on the shoulder
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        LivingEntity one = partner();
        boolean hurt = super.hurtServer(level, source, acts().is(FREED) || acts().is(MISS) ? amount * 1.5F : amount);
        if (hurt && acts().is(ALONE)) acts().stop();
        if (hurt && one != null && isAlive() && source.getEntity() != null && (source.getEntity() != one || ++blows >= BLOWS)) letGo(true);
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide() && partner() != null) letGo(true);
        super.die(source);
    }

    // ------------------------------------------------------------------------- the rest of the evening
    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (acts().is(ALONE) && getTarget() != null) acts().stop();
        if (getTarget() instanceof LivingEntity target && distanceToSqr(target) < 4) asked = true;                  // so close that there is nothing to ask
        super.customServerAiStep(level);
        if (isVehicle() && !acts().is(WALTZ)) letGo(true);
        if (!acts().busy() && getTarget() == null && onGround() && tickCount % 20 == 0 && random.nextInt(8) == 0 && level.hasNearbyAlivePlayer(getX(), getY(), getZ(), 40)) acts().start(ALONE);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) return;
        if (!acts().is(WALTZ) || !isVehicle()) {
            led = ledBefore = getYRot();
            carried = -1;
            steps = stride = 0;
            return;
        }
        float to = entityData.get(LED);
        if (carried < 0) {
            led = to;
            carried = 0;
        }
        ledBefore = led;
        led += (to - led) * 0.5F;
        yRotO = yBodyRotO = yHeadRotO = ledBefore;
        setYRot(led);
        yBodyRot = yHeadRot = led;
    }

    // ------------------------------------------------------------------------- whoever it leads
    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return Vec3.directionFromRotation(0, led).scale(ARM).add(0, passenger.getVehicleAttachmentPoint(this).y, 0);
    }

    /** The world goes round, and not the one who looks at it: so their view goes along. */
    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction how) {
        super.positionRider(passenger, how);
        if (level().isClientSide()) {
            if (carried == tickCount || carried < 0) return;
            carried = tickCount;
            float by = (led - ledBefore) * (passenger instanceof Player ? whirl : 1);
            passenger.setYRot(passenger.getYRot() + by);
            passenger.setYHeadRot(passenger.getYHeadRot() + by);
            if (passenger instanceof LivingEntity one) walks(one, Math.abs(led - ledBefore) * Mth.DEG_TO_RAD * (float) ARM);
        } else if (!(passenger instanceof Player)) {
            passenger.setYRot(led + 180);
            passenger.setYHeadRot(led + 180);
        }
    }

    /** For the game whoever is carried does not walk, and it stops their legs every tick. Whoever is led does: so here they are told how far they have come, with what they had before that to go on from. */
    private void walks(LivingEntity one, float far) {
        stride += (Math.min(1, far * 4) - stride) * 0.4F;
        steps += stride;
        one.walkAnimation.stop();
        one.walkAnimation.update(steps - 2 * stride, 1, 1);
        one.walkAnimation.update(stride, 1, 1);
        one.walkAnimation.update(stride, 1, 1);
    }

    @Override public boolean shouldRiderSit() { return false; }
    @Override public boolean canRiderInteract() { return true; }

    /** Exactly where they have been led. There is room there, or they would not have got there. */
    @Override public Vec3 getDismountLocationForPassenger(LivingEntity passenger) { return passenger.position(); }

    @Override public boolean isPushable() { return !isVehicle() && super.isPushable(); }
}
