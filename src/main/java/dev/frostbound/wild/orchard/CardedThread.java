package dev.frostbound.wild.orchard;

import dev.frostbound.wild.Blows;
import dev.frostbound.wild.patchwork.Falls;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What the {@link Carder} has pulled out of somebody: one thread, from them to its combs. It is wound off them as off a spool, and they turn. Where one is going has nothing to do any more with where one wanted to go, the less
 * the more of it has been wound up. But a spool only turns if it is moved: whoever stands still, or walks straight away from the combs and pulls the thread taut, unwinds. Shears cut it with one snip, and so do two blows;
 * it can be struck like any other thing.
 *
 * <p>If all of it has been wound up they are let go like a top, and go on spinning for a while. Everything this does to anybody hangs on this one thing: if it is gone, they are free. It is never saved.
 */
public class CardedThread extends Entity {
    /** At this distance it tears, in blocks; and it does not go through walls for longer than half a second. */
    static final double LONGEST = 12;
    private static final int BLOWS = 2, HIDDEN = 10;
    /** So many ticks it is on its way from the comb to whoever it is meant for. */
    static final int FLIES = 3;
    /** How much is wound up at the beginning; how much more or less it is after every tick in which they walk, stand still, or pull. */
    static final float BEGIN = 0.3F, WALKS = 0.015F, STANDS = -0.009F, PULLS = -0.016F;
    /** For how many ticks one spins when one has been let go. */
    static final int SPINS = 50;
    private static final EntityDataAccessor<Integer> VICTIM = SynchedEntityData.defineId(CardedThread.class, EntityDataSerializers.INT), CARDER = SynchedEntityData.defineId(CardedThread.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> WOUND = SynchedEntityData.defineId(CardedThread.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> LEFT = SynchedEntityData.defineId(CardedThread.class, EntityDataSerializers.BOOLEAN), TOP = SynchedEntityData.defineId(CardedThread.class, EntityDataSerializers.BOOLEAN),
        ABYSS = SynchedEntityData.defineId(CardedThread.class, EntityDataSerializers.BOOLEAN);

    /** The one that whoever plays here hangs on, or null. Only ever set on a client. */
    static @Nullable CardedThread mine;

    private @Nullable Carder carder;
    private @Nullable LivingEntity victim;
    private Vec3 was = Vec3.ZERO;
    private int age, spinning, blows, hidden;
    /** Only for whoever watches: how much is wound up and how far they have been turned, in degrees, now and a tick ago. */
    private float wound, woundBefore, turned, turnedBefore;

    public CardedThread(EntityType<? extends CardedThread> type, Level level) { super(type, level); }

    CardedThread(ServerLevel level, Carder carder, LivingEntity victim) {
        this(OrchardLife.CARDED_THREAD.get(), level);
        this.carder = carder;
        this.victim = victim;
        entityData.set(CARDER, carder.getId());
        entityData.set(VICTIM, victim.getId());
        entityData.set(LEFT, random.nextBoolean());
        was = victim.position();
        setPos(middle());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(VICTIM, -1);
        data.define(CARDER, -1);
        data.define(WOUND, BEGIN);
        data.define(LEFT, false);
        data.define(TOP, false);
        data.define(ABYSS, false);
    }

    public @Nullable LivingEntity victim() { return victim != null ? victim : level().getEntity(entityData.get(VICTIM)) instanceof LivingEntity one ? one : null; }
    public @Nullable Carder carder() { return carder != null ? carder : level().getEntity(entityData.get(CARDER)) instanceof Carder one ? one : null; }
    /** From 0, and they are free, to 1. */
    public float wound() { return entityData.get(WOUND); }
    /** Has it been wound up altogether? Then there is no thread any more, only somebody who spins. */
    public boolean spins() { return entityData.get(TOP); }

    /** Where one gets at it best: in front of them, on the way to the combs. */
    private Vec3 middle() {
        Vec3 from = victim.position().add(0, victim.getBbHeight() * 0.55, 0), to = carder.position().add(0, 1.4, 0), way = to.subtract(from);
        return from.add(way.scale(Math.min(0.5, 1.5 / Math.max(0.1, way.length())))).add(0, -0.35, 0);
    }

    // ------------------------------------------------------------------------- every tick
    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            watch();
            return;
        }
        if (victim == null || !victim.isAlive() || victim.isRemoved() || victim.level() != level || victim.isPassenger() || victim.isSpectator() || ++age > 260) {
            discard();
            return;
        }
        Falls.spare(level, victim);
        if (random.nextInt(2) == 0 || age % 5 == 0) entityData.set(ABYSS, abyss(level));
        if (spins()) {
            setPos(victim.position().add(0, 0.5, 0));
            astray(1);
            if (++spinning % 3 == 0) level.sendParticles(new DustParticleOptions(random.nextBoolean() ? 0xE6A6C1 : 0xE2D1C1, 0.9F), victim.getX(), victim.getY() + 0.7, victim.getZ(), 3, 0.35, 0.35, 0.35, 0);
            if (spinning >= SPINS) discard();
            was = victim.position();
            return;
        }
        if (carder == null || !carder.isAlive() || carder.isRemoved() || !carder.winds(this)) {
            discard();
            return;
        }
        if (victim.distanceToSqr(carder) > LONGEST * LONGEST) {
            snap();
            return;
        }
        hidden = carder.hasLineOfSight(victim) ? 0 : hidden + 1;
        if (hidden > HIDDEN) {
            snap();
            return;
        }
        setPos(middle());
        if (age <= FLIES) {
            was = victim.position();
            return;
        }
        float now = wound() + turns();
        was = victim.position();
        astray(now);
        if (now <= 0) {
            snap();
            return;
        }
        entityData.set(WOUND, Math.min(1, now));
        if (now >= 1) {
            entityData.set(TOP, true);
            playSound(OrchardLife.TOP.get(), 1.2F, 1);
            Carder one = carder;
            Falls.hurt(level, one, victim, 0.5);
            one.woundUp();
        }
    }

    /** Does the spool turn? For somebody at a keyboard it counts what they want, not how far they get. */
    private float turns() {
        Vec3 goes, away = victim.position().subtract(carder.position()).multiply(1, 0, 1).normalize();
        if (victim instanceof ServerPlayer player) {
            Input keys = player.getLastClientInput();
            double ahead = (keys.forward() ? 1 : 0) - (keys.backward() ? 1 : 0), left = (keys.left() ? 1 : 0) - (keys.right() ? 1 : 0);
            goes = Vec3.directionFromRotation(0, player.getYRot()).scale(ahead).add(Vec3.directionFromRotation(0, player.getYRot() - 90).scale(left));
        } else goes = victim.position().subtract(was).multiply(1, 0, 1);
        if (goes.horizontalDistanceSqr() < 0.0009) return STANDS;
        return goes.normalize().dot(away) > 0.6 ? PULLS : WALKS;
    }

    /** Whoever has no keyboard is turned here; a player is turned where they play. */
    private void astray(float how) {
        if (victim instanceof Player || entityData.get(ABYSS)) return;
        Vec3 goes = victim.getDeltaMovement();
        if (goes.horizontalDistanceSqr() < 1.0E-4) return;
        Vec3 to = goes.yRot(angle(how, tickCount) * Mth.DEG_TO_RAD * 0.35F);
        victim.setDeltaMovement(to.x, goes.y, to.z);
    }

    /** By how many degrees they go wrong. */
    private float angle(float how, float time) {
        float side = entityData.get(LEFT) ? 1 : -1;
        return side * (spins() ? 70 + 70 * Mth.sin(time * 0.21F) : 105 * how);
    }

    /** Is there anything near them that nobody must stumble into? Then they go where they want to. */
    private boolean abyss(ServerLevel level) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int k = 0; k < 8; k++) for (int far = 1; far <= 2; far++) {
            Vec3 at = victim.position().add(Vec3.directionFromRotation(0, k * 45).scale(far));
            p.set(at.x, at.y + 0.3, at.z);
            boolean firm = false;
            for (int down = 0; down < 5 && !firm; down++, p.move(0, -1, 0)) {
                if (level.getFluidState(p).is(FluidTags.LAVA)) return true;
                firm = !level.getBlockState(p).getCollisionShape(level, p).isEmpty() || !level.getFluidState(p).isEmpty();
            }
            if (!firm) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------------- free again
    /** It tears, and there it stands with its combs. */
    void snap() {
        if (isRemoved()) return;
        playSound(OrchardLife.SNAP.get(), 1.2F, 1.2F);
        if (level() instanceof ServerLevel level) level.sendParticles(new DustParticleOptions(0xF0E4D6, 1), getX(), getY() + 0.3, getZ(), 12, 0.3, 0.2, 0.3, 0);
        Carder one = carder;
        boolean held = !spins();
        discard();
        if (held && one != null) one.snapped();
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 at) {
        ItemStack held = player.getItemInHand(hand);
        if (spins() || !held.is(Items.SHEARS)) return InteractionResult.PASS;
        if (level() instanceof ServerLevel level) {
            held.hurtAndBreak(1, player, hand.asEquipmentSlot());
            spawnAtLocation(level, new ItemStack(Items.STRING));
            snap();
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (spins() || !(source.getEntity() instanceof LivingEntity one) || Blows.ownSide(one)) return false;
        playSound(OrchardLife.TWANG.get(), 1, 1 + 0.2F * blows);
        if (++blows >= BLOWS || one.getMainHandItem().is(Items.SHEARS)) snap();
        return true;
    }

    @Override public boolean isPickable() { return !spins(); }
    @Override public boolean isAttackable() { return !spins(); }

    // ------------------------------------------------------------------------- for whoever watches
    private void watch() {
        woundBefore = wound;
        wound += ((spins() ? 1 : wound()) - wound) * 0.25F;
        turnedBefore = turned;
        if (tickCount <= FLIES) return;
        turned += (entityData.get(LEFT) ? -1 : 1) * (spins() ? 34 : 4 + 26 * wound);
        if (victim() instanceof Player one && one.isLocalPlayer()) mine = this;
    }

    /** Whoever has been turned does not stand straight again at one go: they turn on, slower and slower, until they look where they want to. */
    private record Loose(float from, float to, float ticks, int since) {
        static Loose of(float from, boolean spun, int now) {
            if (!spun) return new Loose(from, Math.round(from / 360) * 360, 12, now);
            float to = from > 0 ? Mth.ceil((from + 250) / 360) * 360 : Mth.floor((from - 250) / 360) * 360;
            return new Loose(from, to, Math.abs(to - from) * 2 / 34, now);                                          // it begins as fast as they were spinning
        }
    }

    private static final Map<LivingEntity, Loose> LOOSE = new WeakHashMap<>();

    static float loose(LivingEntity one, float partialTick) {
        Loose last = LOOSE.get(one);
        if (last == null) return 0;
        float left = 1 - (one.tickCount + partialTick - last.since) / last.ticks;
        if (left <= 0 || left > 1.2F) {
            LOOSE.remove(one);
            return 0;
        }
        return last.to + (last.from - last.to) * left * left;
    }

    float wound(float partialTick) { return Mth.lerp(partialTick, woundBefore, wound); }
    float turned(float partialTick) { return Mth.lerp(partialTick, turnedBefore, turned); }
    /** The same, for the one whose way it is. */
    float astray() { return entityData.get(ABYSS) ? 0 : angle(wound, tickCount); }

    @Override
    public void onClientRemoval() {
        super.onClientRemoval();
        LivingEntity one = victim();
        if (one != null && one.isAlive() && turned != 0) LOOSE.put(one, Loose.of(turned % 360, spins(), one.tickCount));
        if (mine == this) mine = null;
    }

    // it is never saved, and nothing about it is kept with anybody
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}
    @Override protected InterpolationHandler createInterpolationHandler() { return LinearInterpolationHandler.create(this); }
}
