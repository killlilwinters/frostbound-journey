package dev.frostbound.wild.waxwood;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.frostbound.Frostbound;
import dev.frostbound.survival.WarmthManager;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.Rooted;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The cone of {@link TheSnuffer}, off its hook. It grows on the way, hangs over somebody for the best part of a second, and comes down. Whoever is under it hardly sees or hears anything and cannot walk away. Five knocks from inside
 * and it comes off, or one crouches and gets one's back under it. A friend outside need only strike it once.
 *
 * <p>Nothing about it is kept with those it holds: what makes them stand still is never saved, and is gone as soon as the bell is, or they are somewhere else.
 */
public class SnufferBell extends Entity implements GeoEntity {
    static final int FLY = 0, HOVER = 1, FALL = 2, SHUT = 3, LIFTED = 4, BACK = 5;
    /** How long each part takes, and for how long it holds somebody at most. */
    static final int FLIGHT = 9, RETURN = 12, HANGS = 16, FOLLOWS = 8, FALLS = 5, HOLDS = 80, EMPTY = 60;
    static final int KNOCKS = 5, HEAVES = 20;
    /** How high it hangs, how much room that takes, and how far from its middle one is caught. */
    static final double HIGH = 2.3, ROOM = 3.4, WIDE = 0.75;
    private static final double FASTER = 0.22;
    private static final Identifier UNDER = Frostbound.id("under_the_bell");
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(SnufferBell.class, EntityDataSerializers.INT), KNOCKED = SynchedEntityData.defineId(SnufferBell.class, EntityDataSerializers.INT);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("misc.idle"), FALLING = RawAnimation.begin().thenLoop("misc.fall"), DOWN = RawAnimation.begin().thenPlayAndHold("misc.shut"),
        TILTED = RawAnimation.begin().thenPlayAndHold("misc.lifted"), JUMPS = RawAnimation.begin().thenPlayAndHold("misc.knock");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final List<LivingEntity> held = new ArrayList<>();
    private @Nullable TheSnuffer owner;
    private @Nullable LivingEntity victim;
    private Vec3 from = Vec3.ZERO;
    private double ground;
    private int gone, downFor, heaves, shown;
    private int seen = -1;

    public SnufferBell(EntityType<? extends SnufferBell> type, Level level) { super(type, level); }

    SnufferBell(ServerLevel level, TheSnuffer owner, LivingEntity victim) {
        this(WaxwoodLife.SNUFFER_BELL.get(), level);
        this.owner = owner;
        this.victim = victim;
        from = owner.hook(true);
        setPos(from);
        setYRot(owner.getYRot());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(STATE, FLY);
        data.define(KNOCKED, 0);
    }

    int state() { return entityData.get(STATE); }
    List<LivingEntity> held() { return held; }

    private void go(int state) {
        entityData.set(STATE, state);
        gone = 0;
    }

    /** Ticks since it began to do what it does, on both sides. */
    int gone() { return gone; }

    /** Is there one over this player's head? For whoever wants to know how dark it is. */
    static @Nullable SnufferBell over(Player one) {
        for (SnufferBell bell : one.level().getEntitiesOfClass(SnufferBell.class, one.getBoundingBox())) if (bell.covers(one)) return bell;
        return null;
    }

    private boolean covers(Entity one) {
        int state = state();
        return (state == SHUT || state == LIFTED) && Math.max(Math.abs(one.getX() - getX()), Math.abs(one.getZ() - getZ())) < WIDE + 0.1 && Math.abs(one.getY() - getY()) < 1.2 && !one.isSpectator();
    }

    // ------------------------------------------------------------------------- where it can come down at all
    /** The ground below somebody, or NaN if there is none near, or if something between it and the bell would stop it: under a roof or a low branch one is safe. */
    static double ground(Level level, Vec3 at, Entity who) {
        BlockHitResult down = level.clip(new ClipContext(at.add(0, 0.5, 0), at.add(0, -3, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who));
        if (down.getType() == HitResult.Type.MISS) return Double.NaN;
        double y = down.getLocation().y;
        return level.noBlockCollision(who, new AABB(at.x - 0.35, y + 0.1, at.z - 0.35, at.x + 0.35, y + ROOM, at.z + 0.35)) ? y : Double.NaN;
    }

    // ------------------------------------------------------------------------- every tick
    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            if (state() != seen) {
                seen = state();
                gone = 0;
            } else gone++;
            return;
        }
        if (owner == null || !owner.isAlive() || owner.isRemoved() || owner.level() != level || tickCount > 400) {
            discard();
            return;
        }
        gone++;
        switch (state()) {
            case FLY -> fly(level);
            case HOVER -> hover(level);
            case FALL -> {
                setPos(getX(), Mth.lerp(Math.min(1, Mth.square(gone / (double) FALLS)), ground + HIGH, ground), getZ());
                if (gone >= FALLS) clap(level);
            }
            case SHUT, LIFTED -> press(level);
            default -> {
                double t = eased(Math.min(1, gone / (float) RETURN));                                              // up from the ground, over in a bow, and gently onto the hook
                setPos(from.lerp(owner.hook(false), t).add(0, 0.8 * Math.sin(Math.PI * t), 0));
                if (gone >= RETURN) {
                    TheSnuffer to = owner;
                    discard();
                    to.fetched();
                }
            }
        }
    }

    /** Slow at both ends. */
    static float eased(float t) { return t * t * (3 - 2 * t); }

    private boolean lost(ServerLevel level) { return victim == null || !victim.isAlive() || victim.isRemoved() || victim.level() != level || victim.distanceToSqr(this) > 144; }

    private void fly(ServerLevel level) {
        double y = lost(level) ? Double.NaN : ground(level, victim.position(), this);
        if (Double.isNaN(y)) {
            back(false);
            return;
        }
        double t = Math.min(1, gone / (double) FLIGHT);
        t = t * (1.8 - 0.8 * t);                                                                                   // flung with all his strength, and slower when it is there
        setPos(from.lerp(new Vec3(victim.getX(), y + HIGH, victim.getZ()), t).add(0, 0.9 * Math.sin(Math.PI * t), 0));
        if (gone < FLIGHT) return;
        ground = y;
        go(HOVER);
        playSound(WaxwoodLife.HOVER.get(), 1, 1);
    }

    /** It follows for a moment, slower than one walks, and then it stays where it is. */
    private void hover(ServerLevel level) {
        if (Double.isNaN(ground(level, new Vec3(getX(), ground + 0.6, getZ()), this))) {                          // somebody has put a roof over their head after all
            back(false);
            return;
        }
        if (gone <= FOLLOWS && !lost(level)) {
            Vec3 to = victim.position().subtract(position()).multiply(1, 0, 1);
            Vec3 next = position().add(to.length() > FASTER ? to.normalize().scale(FASTER) : to);
            double y = ground(level, new Vec3(next.x, ground + 0.6, next.z), this);
            if (!Double.isNaN(y)) {
                ground = y;
                setPos(next.x, ground + HIGH, next.z);
            }
        }
        if (gone % 2 == 0) Blows.ring(level, new Vec3(getX(), ground, getZ()), WIDE + 0.15, gone > FOLLOWS ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE, 12);
        if (gone >= HANGS) go(FALL);
    }

    private void clap(ServerLevel level) {
        setPos(getX(), ground, getZ());
        go(SHUT);
        playSound(WaxwoodLife.CLAP.get(), 1.3F, 1);
        level.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.1, getZ(), 14, 0.7, 0.05, 0.7, 0.03);
        for (LivingEntity one : Blows.around(owner, position(), WIDE, 1.8)) {
            if (one.isPassenger() || one.isSleeping() || one.getBbWidth() > 1.1 || Math.hypot(one.getX() - getX(), one.getZ() - getZ()) > WIDE + 0.1) continue;
            Blows.strike(level, owner, one, 0.9, position(), 0);
            if (one.isAlive()) hold(one);
        }
        if (!held.isEmpty()) setPos(held.getFirst().getX(), ground, held.getFirst().getZ());                        // whoever stood at the rim now stands in the middle
        owner.clapped(!held.isEmpty());
    }

    private void hold(LivingEntity one) {
        held.add(one);
        still(one, Attributes.MOVEMENT_SPEED);
        still(one, Attributes.JUMP_STRENGTH);
        Rooted.by(one, UNDER, this);
        one.setDeltaMovement(0, Math.min(0, one.getDeltaMovement().y), 0);
        one.needsSync = true;
        if (!(one instanceof ServerPlayer player)) return;
        WarmthManager.add(player, -6);
        player.sendOverlayMessage(Component.translatable("wild.frostbound.snuffer.under"));
    }

    private static void still(LivingEntity one, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> what) {
        AttributeInstance it = one.getAttribute(what);
        if (it != null) it.addOrUpdateTransientModifier(new AttributeModifier(UNDER, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private static void free(LivingEntity one) {
        for (var what : List.of(Attributes.MOVEMENT_SPEED, Attributes.JUMP_STRENGTH)) {
            AttributeInstance it = one.getAttribute(what);
            if (it != null) it.removeModifier(UNDER);
        }
    }

    static boolean isHeld(LivingEntity one) {
        AttributeInstance it = one.getAttribute(Attributes.MOVEMENT_SPEED);
        return it != null && it.hasModifier(UNDER);
    }

    private void press(ServerLevel level) {
        downFor++;
        held.removeIf(one -> {
            boolean away = !one.isAlive() || one.isRemoved() || one.level() != level || one.isPassenger() || one.distanceToSqr(this) > 2.6;
            if (away) free(one);
            return away;
        });
        if (held.isEmpty()) {
            if (downFor >= (state() == LIFTED ? 0 : EMPTY)) back(false);                                             // it takes him a while to get it up again
            return;
        }
        boolean heaving = held.stream().anyMatch(one -> one.isShiftKeyDown() || one instanceof ServerPlayer p && p.getLastClientInput().shift());
        if (heaving != (state() == LIFTED)) {
            entityData.set(STATE, heaving ? LIFTED : SHUT);
            if (heaving) playSound(WaxwoodLife.SCRAPE.get(), 0.9F, 1);
        }
        if (heaving && ++heaves % 5 == 0) level.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.1, getZ(), 3, 0.6, 0.02, 0.6, 0.01);
        if (heaves >= HEAVES || downFor >= HOLDS) back(true);
    }

    /** Off, and home. Whoever was under it is free. */
    void back(boolean loud) {
        if (state() == BACK || isRemoved()) return;
        letGo();
        from = position();
        go(BACK);
        if (owner != null) owner.comes();
        if (loud) playSound(WaxwoodLife.LIFT.get(), 1, 1);
    }

    private void letGo() {
        held.forEach(SnufferBell::free);
        held.clear();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (held.isEmpty() || source.getEntity() instanceof LivingEntity one && Blows.ownSide(one)) return false;
        int knocks = entityData.get(KNOCKED) + 1;
        entityData.set(KNOCKED, knocks);
        playSound(WaxwoodLife.KNOCK.get(), 1, 0.7F + 0.1F * knocks);
        level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 1.2, getZ(), 6, 0.6, 0.5, 0.6, 0.05);
        if (!(source.getEntity() instanceof LivingEntity one) || !held.contains(one) || knocks >= KNOCKS) back(true);
        return true;
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (!level().isClientSide()) letGo();
        super.remove(reason);
    }

    @Override public boolean isPickable() { return state() == SHUT || state() == LIFTED; }
    @Override public boolean isAttackable() { return isPickable(); }

    // it is never saved, and neither is that it is not on its hook
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}

    @Override protected InterpolationHandler createInterpolationHandler() { return LinearInterpolationHandler.create(this); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<SnufferBell>("bell", 0, test -> {
            int knocks = entityData.get(KNOCKED);
            if (knocks != shown) {                                                                                 // every knock makes it jump again
                shown = knocks;
                if (test.isCurrentAnimation(JUMPS)) test.controller().setTimelineTime(0);
            }
            return test.setAndContinue(switch (state()) {
                case SHUT -> knocks > 0 ? JUMPS : DOWN;
                case LIFTED -> TILTED;
                case FALL, FLY -> FALLING;
                default -> IDLE;
            });
        }));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}
