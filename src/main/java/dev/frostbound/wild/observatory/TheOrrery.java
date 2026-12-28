package dev.frostbound.wild.observatory;

import dev.frostbound.registry.ModBlocks;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.WildMonster;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

/**
 * It stood under the dome and showed how everything goes round the sun. At eight minutes to twelve the sun in it went out, and it has rolled off its stand to look for another. It has not found one. But everything is to go
 * round something, and so it takes whatever is there: people, arrows, what lies about. Faster and faster, until it cannot hold them any longer.
 *
 * <p>Out: walk away while it is still slow. Get something solid between it and oneself. Crouch and hold on. Or shoot into the rings against the way they turn, or very early: what does not fit in comes closer and closer to
 * the middle, and then it is stuck.
 *
 * <p>It moves things and never takes them away: what lies on the ground stays the very same thing all the time.
 */
public class TheOrrery extends WildMonster {
    static final Act WIND = Act.still("misc.wind", 30), ORBIT = Act.still("misc.orbit", 70), FLING = Act.still("misc.fling", 24), JAMMED = Act.still("misc.jammed", 60), RAM = Act.moving("attack.ram", 18);
    /** How far it reaches. */
    static final double REACH = 5.5;
    /** Shot into the rings before this tick, an arrow is too fast for them. */
    private static final int EARLY = 22;
    private static final double FASTEST = 0.7;
    /** Until this tick whoever is caught is dragged over the snow, and after it they have no ground under their feet any more. */
    private static final int SWEPT = 44;
    /** Who has been let go of lately, and until when no fall hurts them. */
    private static final Map<UUID, Long> CAUGHT = new HashMap<>();

    private final Map<UUID, Held> held = new HashMap<>();
    /** How far the wheel has rolled, for whoever draws it. */
    float roll, rollBefore;

    private static final class Held {
        private Vec3 last = Vec3.ZERO;
        private int stuck;
        private boolean free, wrong;
        private double far;
    }

    public TheOrrery(EntityType<? extends TheOrrery> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 34).add(Attributes.ARMOR, 4).add(Attributes.ATTACK_DAMAGE, 3.5).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FOLLOW_RANGE, 24)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.6).add(Attributes.STEP_HEIGHT, 1).add(Attributes.SAFE_FALL_DISTANCE, 12);
    }

    @Override protected Act[] repertoire() { return new Act[] {WIND, ORBIT, FLING, JAMMED, RAM}; }

    @Override protected int rest() { return 160 + getRandom().nextInt(60); }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, false) {
            @Override
            protected void checkAndPerformAttack(LivingEntity target) {
                if (!canPerformAttack(target) || acts().busy()) return;
                resetAttackCooldown();
                acts().start(RAM);
            }
        });
    }

    // ------------------------------------------------------------------------- the attack
    /** There has to be ground nearly all the way round, or it would only push people off the mountain. */
    @Override
    protected boolean ready(LivingEntity target) {
        double far = distanceToSqr(target);
        return tickCount % 10 == 0 && far > 3 && far < 30 && onGround() && Math.abs(target.getY() - getY()) < 2 && !target.isPassenger() && sees(target) && level() instanceof ServerLevel level && round(level);
    }

    private boolean round(ServerLevel level) {
        int firm = 0;
        for (int k = 0; k < 8; k++) if (!Double.isNaN(floor(level, getX() + Math.cos(k * Math.PI / 4) * 3.4, getZ() + Math.sin(k * Math.PI / 4) * 3.4, getY(), 2, 3))) firm++;
        return firm >= 6;
    }

    @Override
    public boolean perform(ServerLevel level) {
        held.clear();
        acts().start(WIND);
        playSound(ObservatoryLife.WIND.get(), 1.4F, 1);
        return true;
    }

    /** Whatever solid stands between the two holds. */
    private boolean sees(Entity who) {
        return level().clip(new ClipContext(position().add(0, 0.95, 0), who.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    /** The top of the ground there; NaN if there is none, or nothing one would like to fall into. */
    private static double floor(ServerLevel level, double x, double z, double y, int up, int down) {
        for (int dy = up; dy >= -down; dy--) {
            BlockPos p = BlockPos.containing(x, y + dy - 0.5, z);
            if (level.getFluidState(p).is(FluidTags.LAVA)) return Double.NaN;
            var shape = level.getBlockState(p).getCollisionShape(level, p);
            if (!shape.isEmpty()) return p.getY() + shape.max(Direction.Axis.Y);
        }
        return Double.NaN;
    }

    private boolean loose(Entity e) {
        if (e.isPassenger() || e.isRemoved()) return false;
        if (e instanceof ItemEntity) return true;
        if (e instanceof Projectile) return held.containsKey(e.getUUID()) || e.getDeltaMovement().lengthSqr() > 0.01;           // what sticks in the ground stays there
        return e instanceof LivingEntity who && !who.isSleeping() && Blows.victim(this, who) && (e == getTarget() || e instanceof ServerPlayer);
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == WIND) {
            if (gone % 6 == 0) {
                Blows.ring(level, position(), REACH, ParticleTypes.SNOWFLAKE, 40);
                if (gone < 24) playSound(ObservatoryLife.TICK.get(), 1, 0.7F + gone * 0.02F);
            }
        } else if (act == ORBIT) turn(level, gone);
        else if (act == FLING && gone == 1) fling(level);
        else if (act == JAMMED && gone % 8 == 3 && gone < 46) {
            playSound(ObservatoryLife.TICK.get(), 1, 0.5F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ModBlocks.BRASS_BLOCK.get().defaultBlockState()), getX(), getY() + 1, getZ(), 4, 0.3, 0.3, 0.3, 0.05);
        } else if (act == RAM) {
            if (gone == 8) {
                Vec3 ahead = Vec3.directionFromRotation(0, yBodyRot).scale(0.35);
                if (!Double.isNaN(floor(level, getX() + ahead.x * 5, getZ() + ahead.z * 5, getY(), 1, 3))) setDeltaMovement(ahead.x, getDeltaMovement().y, ahead.z);
                playSound(ObservatoryLife.RAM.get(), 0.9F, 1);
            } else if (gone == 10) for (LivingEntity victim : Blows.before(this, 2.6, 100)) if (sees(victim)) Blows.strike(level, this, victim, 1, position(), 0.5);
        }
    }

    /** One tick of going round. As one sees it from above it is the way a clock goes, always. */
    private void turn(ServerLevel level, int gone) {
        if (gone % 10 == 1) playSound(ObservatoryLife.TURN.get(), 1.0F, 0.6F + gone * 0.012F);
        double pull = Math.clamp((gone - 3) / 32.0, 0, 1), speed = 0.14 + (FASTEST - 0.14) * Math.pow(gone / 70.0, 1.15);
        for (int k = 0; k < 3; k++) {
            double a = gone * (0.09 + gone * 0.0016) + k * Math.PI * 2 / 3, r = 2.2 + k * 1.3;
            level.sendParticles(ParticleTypes.SNOWFLAKE, getX() + Math.cos(a) * r, getY() + 0.15, getZ() + Math.sin(a) * r, 1, 0.02, 0.02, 0.02, 0);
        }
        for (Entity e : level.getEntities(this, getBoundingBox().inflate(REACH + 1, 2.5, REACH + 1), this::loose)) {
            Vec3 rel = e.position().subtract(position()).multiply(1, 0, 1);
            double r = Math.max(rel.length(), 0.01);
            boolean known = held.containsKey(e.getUUID()), shot = e instanceof Projectile;
            if (r > (shot ? REACH + 1 : REACH) || !sees(e)) continue;
            Held h = held.computeIfAbsent(e.getUUID(), id -> new Held());
            if (h.free) continue;
            Vec3 out = rel.scale(1 / r), round = new Vec3(-out.z, 0, out.x);
            if (shot) {
                if (!known) {
                    Vec3 flies = e.getDeltaMovement().multiply(1, 0, 1);
                    h.wrong = gone < EARLY || flies.dot(round) < -0.3 * flies.length();
                    h.far = Math.clamp(r, 2.4, 3.4);
                }
                if (h.wrong) h.far -= 0.16;
                e.setDeltaMovement(round.scale(h.wrong ? 0.42 : 0.55).add(out.scale(Math.clamp((h.far - r) * 0.5, -0.5, 0.4))).add(0, Math.clamp((getY() + 1.0 - e.getY()) * 0.3, -0.3, 0.3), 0));
                e.needsSync = true;
                continue;
            }
            boolean item = e instanceof ItemEntity, holds = e.isCrouching() && e.onGround();
            double want = Math.clamp(r, item ? 1.7 : 2.4, item ? 3.6 : 4.2), fast = Math.min(speed, 0.2 * r), grip = holds ? 0.12 : pull * pull;
            Vec3 way = round.scale(fast).add(out.scale(Math.clamp((want - r) * 0.12, -0.12, 0.12)));
            double ground = floor(level, e.getX() + way.x * 2, e.getZ() + way.z * 2, e.getY(), 2, 2), swept = Math.clamp((gone - SWEPT) / 18.0, 0, 1);
            double high = (Double.isNaN(ground) ? getY() : ground) + (item ? 0.5 + 0.2 * Math.sin(gone * 0.3 + e.getId()) : 0.55 * swept + 0.06 * swept * Math.sin(gone * 0.5 + e.getId()));
            if (!item && !holds && swept == 0 && gone > 8 && gone % 2 == 0) kick(level, e);
            way = way.add(0, holds ? -0.05 : Math.clamp((high - e.getY()) * 0.25, -0.2, 0.3), 0);
            if (!item) {
                h.stuck = pull >= 1 && !holds && e.position().subtract(h.last).horizontalDistance() < fast * 0.25 ? h.stuck + 1 : 0;      // against a wall, or holding on to something: then it lets go
                h.last = e.position();
                spare(level, e);
                if (h.stuck > 6) {
                    h.free = true;
                    continue;
                }
            }
            Vec3 now = e instanceof ServerPlayer p ? p.getKnownMovement() : e.getDeltaMovement();
            e.setDeltaMovement(now.scale(1 - grip).add(way.scale(grip)));
            e.needsSync = true;
        }
    }

    /** Their heels plow the snow. */
    private static void kick(ServerLevel level, Entity who) {
        BlockState under = level.getBlockState(who.getOnPos());
        if (!under.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under), who.getX(), who.getY() + 0.1, who.getZ(), 3, 0.15, 0.02, 0.15, 0.05);
    }

    /** It cannot hold them any longer. But nobody goes over the edge: where there is no ground to come down on they are only dropped, toward the middle. */
    private void fling(ServerLevel level) {
        playSound(ObservatoryLife.FLING.get(), 1.4F, 1);
        for (int k = 0; k < 24; k++) level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.5, getZ(), 0, Math.cos(k * Math.PI / 12), 0.1, Math.sin(k * Math.PI / 12), 0.45);
        for (Map.Entry<UUID, Held> one : held.entrySet()) {
            Entity e = level.getEntity(one.getKey());
            if (e == null || e.isRemoved() || one.getValue().free || !loose(e) || distanceToSqr(e) > 64 || !sees(e)) continue;
            Vec3 out = e.position().subtract(position()).multiply(1, 0, 1).normalize(), way = out.scale(0.6).add(new Vec3(-out.z, 0, out.x).scale(0.8));
            boolean safe = safe(level, e.position(), way);
            if (e instanceof Projectile) e.setDeltaMovement(way.scale(1.3).add(0, 0.12, 0));
            else if (e instanceof ItemEntity) e.setDeltaMovement(safe ? way.scale(0.35).add(0, 0.2, 0) : out.scale(-0.2).add(0, 0.1, 0));
            else if (e instanceof LivingEntity who) {
                if (who.isCrouching() && who.onGround()) continue;
                spare(level, who);
                Blows.strike(level, this, who, 1, position(), 0);
                who.setDeltaMovement(safe ? way.scale(0.9).add(0, 0.42, 0) : out.scale(-0.28).add(0, 0.15, 0));
            }
            e.needsSync = true;
        }
        held.clear();
    }

    private boolean safe(ServerLevel level, Vec3 from, Vec3 way) {
        for (int k = 1; k <= 9; k++) if (Double.isNaN(floor(level, from.x + way.x * k, from.z + way.z * k, getY(), 3, 4))) return false;
        return true;
    }

    /** Whatever goes round comes to rest where it is. */
    private void drop(ServerLevel level) {
        for (Map.Entry<UUID, Held> one : held.entrySet()) {
            Entity e = level.getEntity(one.getKey());
            if (e == null || one.getValue().free || e instanceof Projectile) continue;
            e.setDeltaMovement(e.getDeltaMovement().scale(0.15));
            e.needsSync = true;
        }
        held.clear();
    }

    /** Something is in the rings that does not go round. */
    private void jam(ServerLevel level) {
        drop(level);
        acts().start(JAMMED);
        playSound(ObservatoryLife.JAM.get(), 1.4F, 1);
    }

    /** Ground nearly all the way round, as at the beginning, and somebody to go round it. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        if (!super.goesOn(level, act, gone)) return false;
        LivingEntity target = getTarget();
        return act != WIND && act != ORBIT || round(level) && (target != null && target.isAlive() && target.level() == level && distanceToSqr(target) < 144 || !Blows.around(this, position(), REACH, 3).isEmpty());
    }

    @Override protected void letItBe() { if (level() instanceof ServerLevel level) drop(level); }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == WIND) acts().start(ORBIT);
        else if (act == ORBIT) acts().start(FLING);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean stuck = isAlive() && acts().is(ORBIT) && source.getDirectEntity() instanceof Projectile, hurt = super.hurtServer(level, source, acts().is(JAMMED) ? amount * 1.5F : amount);
        if (stuck && isAlive()) jam(level);
        return hurt;
    }

    // ------------------------------------------------------------------------- nobody falls to their death because of it
    private static void spare(ServerLevel level, Entity who) {
        long now = level.getGameTime();
        if (CAUGHT.size() > 32) CAUGHT.values().removeIf(until -> until < now || until > now + 200);
        CAUGHT.put(who.getUUID(), now + 100);
        who.fallDistance = 0;
    }

    static void catchFall(LivingFallEvent event) {
        LivingEntity who = event.getEntity();
        if (CAUGHT.isEmpty() || who.level().isClientSide()) return;
        Long until = CAUGHT.get(who.getUUID());
        long now = who.level().getGameTime();
        if (until != null && now <= until && until <= now + 100) event.setCanceled(true);
    }

    // ------------------------------------------------------------------------- it rolls
    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) return;
        rollBefore = roll;
        Vec3 ahead = Vec3.directionFromRotation(0, yBodyRot);
        roll += (float) (((getX() - xo) * ahead.x + (getZ() - zo) * ahead.z) / 0.9375);
    }

    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(ObservatoryLife.STEP.get(), 0.3F, 0.9F + random.nextFloat() * 0.2F); }
}
