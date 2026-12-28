package dev.frostbound.wild.solstice;

import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.WildMonster;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Letters that nobody has answered, and the string they once hung by, turning in a wind of their own. It wants to be read. How should anybody hold a letter with their hands full? So it takes out of the hand what is in it, and puts a letter there.
 *
 * <p><b>The attack.</b> It draws together, and a line of paper lies on the ground in front of it: along that line it comes, as a gust. A step aside is enough. Then it stands wide open for a moment and can be struck. If it does reach somebody who has a
 * tool or a weapon in their hand, it takes it and flutters about with it. {@link Keepsake} says why it cannot be lost.
 *
 * <p><b>How one gets it back</b>, from the rough way to the kind one:
 * <ul>
 * <li>strike it down, or have it struck down;</li>
 * <li>reach in when it opens, every few seconds. Anybody can do that, and the thing goes to whom it belongs. At any other moment paper cuts;</li>
 * <li>read a letter aloud, the one it has put into their hand for instance. It has waited for nothing else. It listens, and gives back what it has. After the third one it has nothing left to ask;</li>
 * <li>go to where the light comes down. It follows, for it wants to stay with them, and there its letters go up at last;</li>
 * <li>wait. After three quarters of a minute it lets go by itself.</li>
 * </ul>
 */
public class TheUnanswered extends WildMonster {
    static final Act GATHER = Act.still("attack.gather", 28), RUSH = Act.looping("attack.rush", 20, true), SNATCH = Act.still("attack.snatch", 16), CUT = Act.still("attack.cut", 14), OPEN = Act.still("misc.open", 32), LISTEN = Act.still("misc.listen", 80),
        ANSWERED = Act.still("misc.answered", 100);
    static final int TIRED = 900, OPENS = 70, READINGS = 3;
    /** So near to the light it is at rest. */
    static final double AT_REST = 5;
    private static final int AIMED = 20, PEACE = 1200;
    private static final double GUST = 0.55;
    private static final EntityDataAccessor<ItemStack> SHOWN = SynchedEntityData.defineId(TheUnanswered.class, EntityDataSerializers.ITEM_STACK);

    private final Map<UUID, Long> peace = new HashMap<>();
    private @Nullable ServerPlayer owner;
    private Vec3 way = Vec3.ZERO;
    private int held, read, cool;
    private float spin, spinBefore, speed = 14;

    public TheUnanswered(EntityType<? extends TheUnanswered> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.ATTACK_DAMAGE, 2.5).add(Attributes.MOVEMENT_SPEED, 0.26).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override protected Act[] repertoire() { return new Act[] {GATHER, RUSH, SNATCH, CUT, OPEN, LISTEN, ANSWERED}; }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new Flutter());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(SHOWN, ItemStack.EMPTY);
    }

    /** Whose thing it has, if it has one. */
    @Nullable ServerPlayer owner() { return owner; }

    /** Only the picture of it. */
    ItemStack shown() { return entityData.get(SHOWN); }

    int readings() { return read; }

    /** How far it has turned, for the one who draws it. */
    float spin(float partial) { return Mth.lerp(partial, spinBefore, spin); }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) return;
        Act now = acts().now();
        speed = Mth.lerp(0.15F, speed, now == GATHER ? 34 : now == RUSH ? 44 : now == OPEN ? 5 : now == LISTEN ? 1.5F : now == ANSWERED ? 3 : 13);
        spinBefore = spin;
        spin += speed;
        if (spin > 3600) {
            spin -= 3600;
            spinBefore -= 3600;
        }
    }

    /** It has no feet that would have to point where it goes: its two blots look at whomever it means, wherever the wind takes it. */
    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override public void clientTick() { yBodyRot = yHeadRot; }
        };
    }

    // ------------------------------------------------------------------------- the attack
    @Override public boolean canAttack(LivingEntity target) { return super.canAttack(target) && peace.getOrDefault(target.getUUID(), 0L) <= level().getGameTime(); }

    @Override
    protected boolean ready(LivingEntity target) {
        double far = distanceTo(target);
        return owner == null && target instanceof ServerPlayer && target.onGround() && far > 3.5 && far < 10 && Math.abs(target.getY() - getY()) < 2 && hasLineOfSight(target);
    }

    @Override
    public boolean perform(ServerLevel level) {
        if (acts().busy() || !onGround() || getTarget() == null || !ready(getTarget())) return false;
        getNavigation().stop();
        acts().start(GATHER);
        return true;
    }

    private void face(Vec3 to) {
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90;
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == GATHER) {
            if (gone < AIMED && getTarget() != null) {
                Vec3 to = getTarget().position().subtract(position()).multiply(1, 0, 1);
                if (to.lengthSqr() > 0.01) way = to.normalize();
            }
            face(way);
            if (gone == 1) playSound(SolsticeLife.GATHER.get(), 1.3F, 1);
            if (gone % 4 == 0) Blows.line(level, position().add(0, 0.12, 0).add(way.scale(0.8)), position().add(0, 0.12, 0).add(way.scale(0.8 + 9 * Math.min(1, gone / 16.0))), paper(), 0.6);
        } else if (act == RUSH) rush(level, gone);
        else if (act == CUT && gone == 5) {
            playSound(SolsticeLife.CUT.get(), 1, 1);
            for (LivingEntity one : Blows.before(this, 2.2, 150)) Blows.strike(level, this, one, 1, position(), 0.3);
        } else if (act == OPEN && gone == 2) playSound(SolsticeLife.OPEN.get(), 1.2F, 1);
        else if (act == LISTEN) {
            if (gone == 2) playSound(SolsticeLife.LISTEN.get(), 1, 1);
            if (gone == 45) letGo();
        } else if (act == ANSWERED) {
            if (gone == 2) letGo();
            if (gone >= 8 && gone % 5 == 0 && gone < 80) {
                playSound(SolsticeLife.GO.get(), 0.9F, 0.7F + gone * 0.01F);
                level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.6 + gone * 0.02, getZ(), 2, 0.4, 0.3, 0.4, 0.01);
            }
        }
    }

    private static ItemParticleOption paper() { return new ItemParticleOption(ParticleTypes.ITEM, Items.PAPER); }

    private void rush(ServerLevel level, int gone) {
        face(way);
        if (gone == 0) playSound(SolsticeLife.RUSH.get(), 1, 1);
        if (gone > 1 && horizontalCollision || gone > 2 && !groundAhead(level)) {
            setDeltaMovement(0, getDeltaMovement().y, 0);
            acts().start(OPEN);
            return;
        }
        setDeltaMovement(way.x * GUST, getDeltaMovement().y, way.z * GUST);
        if (gone % 2 == 0) level.sendParticles(paper(), getX(), getY() + 0.8, getZ(), 3, 0.3, 0.5, 0.3, 0.05);
        for (LivingEntity one : Blows.around(this, position().add(way.scale(0.4)), 0.75, 2)) {
            if (!canAttack(one)) continue;                                                                        // it has made its peace with this one, and blows past
            setDeltaMovement(way.x * 0.1, getDeltaMovement().y, way.z * 0.1);
            snatch(level, one);
            return;
        }
    }

    /** It blows nobody off a cliff, itself least of all. */
    private boolean groundAhead(ServerLevel level) {
        BlockPos.MutableBlockPos p = BlockPos.containing(position().add(way.scale(0.9)).add(0, 0.2, 0)).mutable();
        for (int k = 0; k < 4; k++, p.move(0, -1, 0)) if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) return true;
        return false;
    }

    /** A shield keeps the hand shut. */
    private void snatch(ServerLevel level, LivingEntity one) {
        acts().start(SNATCH);
        boolean hit = Blows.strike(level, this, one, 1, position(), 0.35);
        if (!hit || !(one instanceof ServerPlayer player) || owner != null) return;
        ItemStack thing = Keepsake.take(player, this);
        if (thing.isEmpty()) return;
        owner = player;
        held = 0;
        entityData.set(SHOWN, thing);
        playSound(SolsticeLife.SNATCH.get(), 1.3F, 1);
        player.sendOverlayMessage(Component.translatable("message.frostbound.unanswered.taken"));
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == GATHER) acts().start(RUSH);
        else if (act == RUSH) acts().start(OPEN);                                                                  // it has caught nothing, and is out of breath
        else if (act == ANSWERED) {
            playSound(SolsticeLife.ANSWERED.get(), 1.4F, 1);
            ServerPlayer by = getLastHurtByPlayer() instanceof ServerPlayer one ? one : level.getNearestPlayer(this, 16) instanceof ServerPlayer near ? near : null;
            if (by != null) setLastHurtByPlayer(by, 100);
            dropAllDeathLoot(level, by == null ? damageSources().generic() : damageSources().playerAttack(by));
            discard();
        }
    }

    // ------------------------------------------------------------------------- what it has
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (cool > 0) cool--;
        if (acts().is(ANSWERED)) return;
        if (owner != null && !Keepsake.carries(this, owner)) drop();                                              // they have died, left, or gone somewhere else; it is theirs again already
        if (tickCount % 10 == 0 && SolsticeLife.light(level, blockPosition(), AT_REST) != null) {
            getNavigation().stop();
            acts().start(ANSWERED);
            return;
        }
        if (owner == null) return;
        held++;
        if (held >= TIRED && !acts().busy()) letGo();
        else if (held % OPENS == 0 && !acts().busy()) {
            getNavigation().stop();
            acts().start(OPEN);
        }
    }

    /** It holds nothing any more. The rest is done by {@link Keepsake#look}, in the same tick or the next. */
    private void drop() {
        if (owner != null) peace.put(owner.getUUID(), level().getGameTime() + PEACE);
        owner = null;
        held = 0;
        entityData.set(SHOWN, ItemStack.EMPTY);
        setTarget(null);
    }

    void letGo() {
        ServerPlayer whose = owner;
        if (whose != null && !isRemoved() && !shown().isEmpty() && whose.level() == level() && distanceToSqr(whose) < 24 * 24) back((ServerLevel) level(), whose, shown());
        drop();
        if (whose != null) Keepsake.look(whose);
    }

    /** So that one sees where it goes: from the middle of all that paper to the hand it was taken from. */
    private void back(ServerLevel level, ServerPlayer whose, ItemStack thing) {
        Vec3 from = position().add(0, 1, 0), way = whose.position().add(0, 1, 0).subtract(from);
        ItemParticleOption what = new ItemParticleOption(ParticleTypes.ITEM, thing.getItem());
        for (int k = 0; k <= 12; k++) {
            Vec3 at = from.add(way.scale(k / 12.0)).add(0, Math.sin(Math.PI * k / 12) * 0.5, 0);
            level.sendParticles(what, at.x, at.y, at.z, 1, 0.03, 0.03, 0.03, 0.01);
        }
    }

    /** A hand reaches in. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (shown().isEmpty() || player.isSpectator()) return super.mobInteract(player, hand);
        if (!(level() instanceof ServerLevel level) || owner == null) return InteractionResult.SUCCESS;
        if (acts().is(OPEN)) {
            letGo();
            peace.put(player.getUUID(), level.getGameTime() + PEACE);
            acts().start(SNATCH);
        } else if (!acts().busy() && cool == 0) {
            cool = 20;
            face(player.position().subtract(position()));
            acts().start(CUT);
        }
        return InteractionResult.SUCCESS_SERVER;
    }

    /** Somebody reads to it. False if it has no ear for that just now. */
    boolean listen(ServerLevel level, ServerPlayer reader) {
        if (!isAlive() || acts().is(LISTEN) || acts().is(ANSWERED)) return false;
        getNavigation().stop();
        setDeltaMovement(0, getDeltaMovement().y, 0);
        face(reader.position().subtract(position()));
        peace.put(reader.getUUID(), level.getGameTime() + PEACE);
        setTarget(null);
        acts().start(++read >= READINGS ? ANSWERED : LISTEN);
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (acts().is(ANSWERED) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && source.getEntity() instanceof LivingEntity by) {
            peace.remove(by.getUUID());
            if (acts().is(LISTEN)) acts().stop();
        }
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        letGo();
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (!level().isClientSide()) letGo();
    }

    @Override public boolean causeFallDamage(double distance, float damage, DamageSource source) { return false; }

    /** With somebody's thing it stays near them, but not within reach. Without one it keeps the distance for its gust from those who have something in their hand, and goes for the others with what paper has: an edge. */
    private final class Flutter extends Goal {
        private int side = 1;

        Flutter() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        private @Nullable LivingEntity whom() { return owner != null ? owner : getTarget(); }

        @Override public boolean canUse() { return whom() != null && whom().isAlive() && !acts().busy(); }
        @Override public void stop() { getNavigation().stop(); }
        /** The game asks a goal only every other tick, which one depends on the number of the mob: half of them would never see a tick that can be divided by eight. */
        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void tick() {
            LivingEntity them = whom();
            if (them == null) return;
            getLookControl().setLookAt(them, 30, 30);
            double far = distanceTo(them);
            boolean keeps = owner != null || them instanceof ServerPlayer player && Keepsake.wanted(player);
            if (owner == null && far < 2 && cool == 0 && hasLineOfSight(them)) {
                cool = 35;
                face(them.position().subtract(position()));
                acts().start(CUT);
                return;
            }
            if (tickCount % 8 != 0) return;
            if (!keeps || far > 8) getNavigation().moveTo(them, 1);
            else if (far < 4.5) {
                Vec3 away = getNavigation().isDone() ? DefaultRandomPos.getPosAway(TheUnanswered.this, 6, 3, them.position()) : null;
                if (away != null) getNavigation().moveTo(away.x, away.y, away.z, 1);
                else if (owner == null && getNavigation().isDone()) getNavigation().moveTo(them, 1);               // driven into a corner: then with the edge
            } else if (getNavigation().isDone()) {                                                                // round them, now this way and now that
                if (random.nextInt(4) == 0) side = -side;
                Vec3 to = position().subtract(them.position()).multiply(1, 0, 1).normalize().yRot(side * 0.6F).scale(6).add(them.position());
                getNavigation().moveTo(to.x, them.getY(), to.z, 0.9);
            }
        }
    }
}
