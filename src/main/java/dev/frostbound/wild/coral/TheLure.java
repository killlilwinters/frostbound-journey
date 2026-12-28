package dev.frostbound.wild.coral;

import com.geckolib.animation.RawAnimation;
import dev.frostbound.Frostbound;
import dev.frostbound.citadel.Advances;
import dev.frostbound.entity.LegionSpawns;
import dev.frostbound.tale.ReefBlocks;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.WildAnimal;
import dev.frostbound.wild.WildMonster;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jspecify.annotations.Nullable;

/**
 * It used to live under the harbor, where the ships' cooks rang a bell and emptied a bucket over the side. The water has gone, and so have the cooks. It lies in the ice with its mouth shut, and something lies over it that somebody
 * could have lost: a spyglass, a compass, a clock.
 *
 * <p>What gives it away: lost things turn and bob, this one does not. It hangs on a thread, and the thread on a rod. A row of thorns stands out of the ice behind it, and every few seconds the ice breathes.
 *
 * <p>Whoever comes near sees it open, and then it breathes in, for three seconds. Out: run at once; get behind something solid, or behind its back; crouch, that holds a little. Throw something into its mouth: it chokes on it, and lies
 * there. Or throw in something to eat. That is all it ever wanted.
 *
 * <p>It does not do this to people only. When somebody is there to see it, an animal comes along now and then that is curious ({@link Curious}). Nothing happens to it that would hurt, and whoever has watched knows what a light in
 * the ice means. Afterward it goes to lie where the next one is, under the ice: a fin, a thing on a thread, and cracks.
 *
 * <p>What it swallows it gives back, all of it. It only ever pushes, tick by tick, so that nobody hangs on anything if it dies. And it pulls nobody over an edge.
 */
public class TheLure extends WildMonster {
    static final Act OPEN = Act.still("attack.open", 24), INHALE = Act.looping("attack.inhale", 60, true), CHOMP = Act.still("attack.chomp", 16), SPIT = Act.still("attack.spit", 18), GASP = Act.still("misc.gasp", 60),
        CHOKE = Act.still("misc.choke", 64), FED = Act.still("misc.fed", 60), SINK = Act.still("misc.sink", 20), SNAP = Act.still("attack.snap", 16), SWIM = Act.looping("misc.swim", 130, false);
    /** How far its breath reaches, and the half of the angle before its mouth. */
    static final double REACH = 7;
    private static final double WIDE = Math.cos(Math.toRadians(62));
    /** For how long nothing interests it when it has eaten, and how far from the next one there is room for another. */
    static final int CONTENT = 2400, ALONE = 40;
    private static final RawAnimation LURK = RawAnimation.begin().thenLoop("misc.lurk");
    private static final EntityDataAccessor<Boolean> HIDDEN = SynchedEntityData.defineId(TheLure.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<ItemStack> BAIT = SynchedEntityData.defineId(TheLure.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDimensions LOW = EntityDimensions.scalable(1.6F, 0.45F).withEyeHeight(0.4F);

    /** Whoever is swallowed fits into it, with everything they have on. */
    private static final AttributeModifier SMALL = new AttributeModifier(Frostbound.id("swallowed"), -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    /** When its mouth is shut, and at which tick of {@link #SPIT} it opens again. */
    private static final int SHUT = 8, OUT = 8;
    private static final int LONELY = 2400;

    /** Who is in whose mouth. It cannot be left to the one with the mouth to give them back: it stands still, or is gone, as soon as nobody is near it any more, and somebody may be taken away from there in the middle of it. */
    private static final Map<LivingEntity, TheLure> SWALLOWED = new IdentityHashMap<>();

    private final List<LivingEntity> caught = new ArrayList<>();
    /** When it last had hold of them, in game time. */
    private long heldAt;
    private int content, snapIn, eaten, lonely = 600;
    private @Nullable Curious guest;
    private boolean strayed;
    /** Where the ice is cracked, for how long already, and how badly. */
    private final BlockPos[] cracked = new BlockPos[7];
    private final int[] since = new int[7], bad = new int[7];
    private int nextCrack;

    public TheLure(EntityType<? extends TheLure> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 32).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.MOVEMENT_SPEED, 0.26).add(Attributes.FOLLOW_RANGE, 16).add(Attributes.KNOCKBACK_RESISTANCE, 1)
            .add(Attributes.STEP_HEIGHT, 1).add(Attributes.ARMOR, 2);
    }

    @Override protected Act[] repertoire() { return new Act[] {OPEN, INHALE, CHOMP, SPIT, GASP, CHOKE, FED, SINK, SNAP, SWIM}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(HIDDEN, true);
        data.define(BAIT, ItemStack.EMPTY);
    }

    /** Is it in the ice? */
    public boolean isHidden() { return entityData.get(HIDDEN); }
    public ItemStack bait() { return entityData.get(BAIT); }
    boolean low() { return isHidden() || acts() != null && acts().is(SWIM); }

    @Override protected RawAnimation loop() { return isHidden() ? LURK : IDLE; }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.removeAllGoals(g -> g instanceof WaterAvoidingRandomStrollGoal || g instanceof LookAtPlayerGoal || g instanceof RandomLookAroundGoal);
    }

    // ------------------------------------------------------------------------- where it lies
    /**
     * The reef has a light of its own, so the rule of the game that monsters need darkness would never let one in. It asks for something else: a floor of ice, coral or bare rock, level all round, under the ground, and no other one anywhere near. Whoever knows
     * one knows them all, so there must not be many.
     */
    static boolean canLurk(EntityType<? extends TheLure> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        if (!Mob.checkMobSpawnRules(type, level, reason, pos, random)) return false;
        if (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION) return true;
        return LegionSpawns.marching(level.getLevel().getServer()) && bed(level, pos) && level.getLevel().getEntitiesOfClass(TheLure.class, new AABB(pos).inflate(ALONE)).isEmpty();
    }

    /** Can it lie here without anybody seeing more of it than it wants? */
    static boolean bed(ServerLevelAccessor level, BlockPos pos) {
        if (level.canSeeSky(pos)) return false;
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            BlockPos p = pos.offset(x, 0, z);
            BlockState under = level.getBlockState(p.below());
            if (!under.isFaceSturdy(level, p.below(), Direction.UP) || !level.getBlockState(p).getCollisionShape(level, p).isEmpty() || !level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()) return false;
            if (x == 0 && z == 0 && !hides(under)) return false;
        }
        return true;
    }

    /** What it can get into: nothing that somebody has built. */
    private static boolean hides(BlockState ground) { return ground.is(BlockTags.ICE) || ground.is(BlockTags.BASE_STONE_OVERWORLD) || ground.is(Blocks.SNOW_BLOCK) || ReefBlocks.CORAL.values().stream().anyMatch(ground::is); }

    private static final Item[] LOST = {Items.SPYGLASS, Items.COMPASS, Items.CLOCK, Items.GOLD_INGOT, Items.NAUTILUS_SHELL};

    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (bait().isEmpty()) entityData.set(BAIT, new ItemStack(LOST[random.nextInt(LOST.length)]));
        if (content > 0) content--;
        if (snapIn > 0) snapIn--;
        super.customServerAiStep(level);
        heal(level);
        if (guest != null && !guest.canUse()) forget();
        if (acts().is(SWIM) && !errand().busy()) {                                                                 // there, or as far as it gets
            acts().stop();
            playSound(CoralLife.SINK.get(), 0.6F, 1);
        }
        if (acts().busy() || errand().busy()) return;
        if (!isHidden()) {
            sink();
            return;
        }
        if (tickCount % 70 == 0) {
            Vec3 mouth = position().add(ahead().scale(0.8));
            level.sendParticles(ParticleTypes.CLOUD, mouth.x, getY() + 0.1, mouth.z, 5, 0.3, 0.02, 0.3, 0.015);
            playSound(CoralLife.GASP.get(), 0.25F, 0.6F);
        }
        if (guest != null && guest.trusts()) turnSlowly(guest.who.position());
        else if (guest == null && content == 0 && level.hasNearbyAlivePlayer(getX(), getY(), getZ(), 24)) {
            if (lonely > 0) lonely--;
            else if (tickCount % 40 == 3 && !invite(level)) stray(level);
        }
        LivingEntity target = getTarget();
        if (snapIn == 0 && content == 0 && target != null && target.isAlive() && distanceToSqr(target) < 1.9 * 1.9 && sees(target)) {
            face(target.position());
            surface(level, SNAP);
            snapIn = 60;
        }
    }

    // ------------------------------------------------------------------------- somebody is curious
    /** An animal nearby that has not seen it yet, and from which there is a way here. False if there is none. */
    private boolean invite(ServerLevel level) {
        if (guest != null || !onGround()) return false;
        for (Animal one : level.getEntitiesOfClass(Animal.class, getBoundingBox().inflate(11, 2.5, 11), Curious::innocent)) {
            if (one.distanceToSqr(this) < 2.6 * 2.6 || level.clip(new ClipContext(one.getEyePosition(), hangs().add(0, 0.3, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, one)).getType() != HitResult.Type.MISS) continue;
            Path way = one.getNavigation().createPath(blockPosition(), 1);
            if (way == null || !way.canReach()) continue;
            guest = new Curious(one, this);
            one.goalSelector.addGoal(1, guest);
            lonely = LONELY + random.nextInt(LONELY);
            return true;
        }
        return false;
    }

    /** Down here there are no animals but those that have come after a light. One does, once, from where nobody is looking. */
    private void stray(ServerLevel level) {
        if (strayed || !level.getEntitiesOfClass(Animal.class, getBoundingBox().inflate(24, 8, 24), a -> !(a instanceof WildAnimal)).isEmpty()) return;
        for (int go = 0; go < 12; go++) {
            double a = random.nextDouble() * Math.PI * 2, x = getX() + Math.cos(a) * 9.5, z = getZ() + Math.sin(a) * 9.5, y = Drift.floor(level, x, getY(), z, 2, 2);
            if (Double.isNaN(y)) continue;
            Vec3 at = new Vec3(x, y, z);
            BlockPos p = BlockPos.containing(x, y + 0.01, z);
            if (!bed(level, p) || level.getNearestPlayer(x, y, z, 7, false) != null || level.players().stream().anyMatch(one -> one.distanceToSqr(at) < 1600 && at.subtract(one.position()).normalize().dot(one.getLookAngle()) > 0.3)) continue;
            strayed = EntityTypes.PIG.spawn(level, p, EntitySpawnReason.NATURAL) != null;
            return;
        }
    }

    /** It has its nose on it. */
    void spring(Curious one) {
        if (one != guest || !isHidden() || acts().busy() || errand().busy()) {
            one.turnTo(Curious.Part.OVER);
            return;
        }
        face(one.who.position());
        caught.clear();
        if (level() instanceof ServerLevel level) surface(level, OPEN);
        one.turnTo(Curious.Part.RUN);
    }

    boolean breathes() { return acts().is(INHALE); }

    @Nullable Curious guest() { return guest; }

    /** The animal goes on with its own life. */
    private void forget() {
        if (guest == null) return;
        guest.turnTo(Curious.Part.OVER);
        guest.who.goalSelector.removeGoal(guest);
        guest = null;
    }

    /** Where the thing on the thread is, when it lies in the ice. */
    Vec3 hangs() { return position().add(ahead().scale(0.88)).add(0, 0.2, 0); }

    /** The rod comes round, and the thing on it, to where somebody is coming from. */
    private void turnSlowly(Vec3 to) {
        float yaw = (float) (Mth.atan2(to.z - getZ(), to.x - getX()) * Mth.RAD_TO_DEG) - 90, now = Mth.approachDegrees(yBodyRot, yaw, 4);
        setYRot(now);
        yBodyRot = yHeadRot = now;
    }

    // ------------------------------------------------------------------------- the ice over it
    private void crack(BlockPos at, int how) {
        if (!hides(level().getBlockState(at)) || !level().getBlockState(at.above()).getCollisionShape(level(), at.above()).isEmpty()) return;
        for (int k = 0; k < cracked.length; k++) if (at.equals(cracked[k])) {
            since[k] = Math.min(since[k], 3);
            return;
        }
        int k = nextCrack++ % cracked.length;
        if (cracked[k] != null && level() instanceof ServerLevel level) level.destroyBlockProgress(number(k), cracked[k], -1);
        cracked[k] = at.immutable();
        since[k] = 0;
        bad[k] = how;
    }

    /** Nobody who digs has a number like this. */
    private int number(int k) { return Integer.MIN_VALUE + getId() * 8 + k; }

    /** Nothing is broken by it. It cracks where it passes, and a second later it has frozen shut again. */
    private void heal(ServerLevel level) {
        for (int k = 0; k < cracked.length; k++) {
            if (cracked[k] == null) continue;
            int t = since[k]++, now = t < 3 ? bad[k] - 3 + t : t < 14 ? bad[k] : bad[k] - (t - 14) / 3;
            if (now >= 0 && (t < 4 || t % 3 == 2)) level.destroyBlockProgress(number(k), cracked[k], now);
            if (now >= 0) continue;
            level.destroyBlockProgress(number(k), cracked[k], -1);
            cracked[k] = null;
        }
    }

    private Vec3 ahead() { return Vec3.directionFromRotation(0, yBodyRot); }

    /** Far back in it, where nobody can be seen any more. */
    private Vec3 gullet() { return position().add(ahead().scale(0.1)).add(0, 0.3, 0); }

    /** The middle of its mouth. */
    Vec3 mouth() { return position().add(ahead().scale(0.75)).add(0, 0.55, 0); }

    private void face(Vec3 to) {
        float yaw = (float) (Mth.atan2(to.z - getZ(), to.x - getX()) * Mth.RAD_TO_DEG) - 90;
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    private void surface(ServerLevel level, Act act) {
        if (isHidden()) {
            playSound(CoralLife.OPEN.get(), 1.2F, 1);
            BlockState ice = level.getBlockState(getOnPos());
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ice), getX(), getY() + 0.1, getZ(), 40, 0.8, 0.1, 0.8, 0.1);
            BlockPos under = getOnPos();
            for (int k = 0; k < 4; k++) crack(under.offset(k == 0 ? 1 : k == 1 ? -1 : 0, 0, k == 2 ? 1 : k == 3 ? -1 : 0), 7);
        }
        entityData.set(HIDDEN, false);
        getNavigation().stop();
        if (errand().busy()) errand().forget();
        acts().start(act);
    }

    private void sink() {
        acts().start(SINK);
        playSound(CoralLife.SINK.get(), 1, 0.8F);
    }

    // ------------------------------------------------------------------------- the attack
    @Override protected int rest() { return 60 + getRandom().nextInt(60); }

    @Override
    protected boolean ready(LivingEntity target) {
        double far = distanceToSqr(target);
        return isHidden() && content == 0 && onGround() && far > 1.9 * 1.9 && far < 5.2 * 5.2 && Math.abs(target.getY() - getY()) < 2.2 && !target.isPassenger() && sees(target);
    }

    @Override
    public boolean perform(ServerLevel level) {
        LivingEntity target = getTarget();
        if (!isHidden() || acts().busy() || errand().busy()) return false;
        if (target == null) return invite(level);
        if (guest != null && guest.trusts()) guest.turnTo(Curious.Part.RUN);
        face(target.position());
        caught.clear();
        surface(level, OPEN);
        return true;
    }

    /** Whatever solid stands between the two holds. */
    private boolean sees(Entity who) {
        return level().clip(new ClipContext(position().add(0, 0.6, 0).add(ahead().scale(0.4)), who.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    private boolean loose(Entity e) {
        if (e.isPassenger() || e.isRemoved()) return false;
        if (e instanceof ItemEntity) return true;
        if (e instanceof Projectile) return e.getDeltaMovement().lengthSqr() > 0.01;
        return e instanceof LivingEntity who && !who.isSleeping() && (mine(who) || Blows.victim(this, who));
    }

    /** The animal that has come of its own accord. */
    private boolean mine(LivingEntity who) { return guest != null && guest.who == who; }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == OPEN) {
            if (gone % 6 == 0) wedge(level);
        } else if (act == INHALE) inhale(level, gone);
        else if (act == CHOMP) {
            heldAt = level.getGameTime();
            caught.removeIf(who -> !holds(who));                                                                    // it bites nobody who is somewhere else by now
            for (LivingEntity one : caught) hold(level, one);
            if (gone == SHUT) {
                playSound(CoralLife.CHOMP.get(), 1.2F, 1);
                for (LivingEntity one : caught) {
                    inside(one, true);
                    if (!mine(one) && Blows.strike(level, this, one, 1, position(), 0)) Blows.chill(one, 4, this);         // an animal has only been frightened
                }
            }
        } else if (act == SPIT) {
            heldAt = level.getGameTime();
            if (gone < OUT) for (LivingEntity one : caught) hold(level, one);
            if (gone == OUT) spit(level);
        } else if (act == GASP || act == CHOKE) {
            if (gone % 14 == 5) {
                playSound((act == GASP ? CoralLife.GASP : CoralLife.CHOKE).get(), 0.9F, 0.9F + random.nextFloat() * 0.2F);
                level.sendParticles(ParticleTypes.CLOUD, mouth().x, mouth().y, mouth().z, 6, 0.2, 0.2, 0.2, 0.03);
            }
        } else if (act == FED) {
            if (gone % 5 == 1 && gone < 36) {
                playSound(CoralLife.FED.get(), 0.8F, 0.9F + random.nextFloat() * 0.1F);
                if (eaten > 0) level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Item.byId(eaten)), mouth().x, mouth().y, mouth().z, 5, 0.2, 0.1, 0.2, 0.05);
            }
            if (gone == 40) playSound(CoralLife.CONTENT.get(), 0.9F, 1);
            if (gone == 54) playSound(CoralLife.SINK.get(), 1, 0.8F);
        } else if (act == SNAP && gone == 8) {
            playSound(CoralLife.SNAP.get(), 1, 1);
            for (LivingEntity one : Blows.before(this, 2.4, 130)) if (sees(one)) Blows.strike(level, this, one, 0.75, position(), 0.7);
        } else if (act == SWIM) {
            crack(getOnPos(), 5);
            if (gone % 6 != 0) return;
            playSound(CoralLife.SWIM.get(), 0.6F, 0.8F + random.nextFloat() * 0.3F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(getOnPos())), getX(), getY() + 0.05, getZ(), 5, 0.4, 0.02, 0.4, 0.02);
        }
    }

    /** As far as it will reach, drawn on the ground. */
    private void wedge(ServerLevel level) {
        for (int k = -10; k <= 10; k++) {
            Vec3 way = Vec3.directionFromRotation(0, yBodyRot + k * 6.2F);
            for (double far : k == -10 || k == 10 ? new double[] {2, 3.5, 5, REACH} : new double[] {REACH}) {
                double x = getX() + way.x * far, z = getZ() + way.z * far, y = Drift.floor(level, x, getY(), z, 2, 3);
                if (!Double.isNaN(y)) level.sendParticles(ParticleTypes.SNOWFLAKE, x, y + 0.1, z, 1, 0.02, 0.02, 0.02, 0);
            }
        }
    }

    private void inhale(ServerLevel level, int gone) {
        if (gone % 20 == 0) playSound(CoralLife.INHALE.get(), 1.5F, 0.9F + gone * 0.004F);
        Vec3 mouth = mouth(), ahead = ahead();
        for (int k = 0; k < 3; k++) {
            Vec3 way = Vec3.directionFromRotation(random.nextFloat() * -14, yBodyRot + (random.nextFloat() - 0.5F) * 110);
            double far = 2 + random.nextDouble() * 4.5;
            level.sendParticles(ParticleTypes.CLOUD, mouth.x + way.x * far, mouth.y + way.y * far, mouth.z + way.z * far, 0, -way.x, -way.y, -way.z, 0.22);
        }
        double strong = Math.min(1, 0.25 + gone / 24.0);
        for (Entity e : level.getEntities(this, getBoundingBox().inflate(REACH + 1, 2.5, REACH + 1), this::loose)) {
            Vec3 center = e.getBoundingBox().getCenter(), to = mouth.subtract(center);
            double far = to.multiply(1, 0, 1).length();
            if (far > REACH || !sees(e)) continue;
            boolean inside = far < 0.55 + e.getBbWidth() / 2;
            if (!inside && center.subtract(position()).multiply(1, 0, 1).normalize().dot(ahead) < WIDE) continue;
            if (inside && Math.abs(to.y) < 1.4) {
                if (e instanceof LivingEntity who) {
                    if (!caught.contains(who)) caught.add(who);
                    if (mine(who) && guest != null) guest.turnTo(Curious.Part.INSIDE);
                    hold(level, who);
                } else {
                    swallow(level, e);
                    if (!acts().is(INHALE)) return;
                }
                continue;
            }
            if (e instanceof LivingEntity who && mine(who)) tug(level, who, to, far, gone);
            else pull(level, e, to, far, strong);
        }
        if (!caught.isEmpty()) shut();
    }

    private void shut() {
        caught.removeIf(who -> !who.isAlive() || who.isRemoved());
        acts().start(CHOMP);
    }

    /** An animal runs against it with all it has. For a moment it even gets on. Then it stands still, running; and then it goes backward. */
    private void tug(ServerLevel level, LivingEntity who, Vec3 to, double far, int gone) {
        Vec3 way = to.multiply(1, 0, 1).normalize();
        if (!Drift.safe(level, who.position(), way, 1.2)) return;
        double fast = gone < 12 ? -0.07 : gone < 22 ? 0.02 * Math.sin(gone) : Math.clamp(Math.max((gone - 22) * 0.008, (far - 0.9) / Math.max(4, 56 - gone)), 0, 0.45);
        who.setDeltaMovement(way.x * fast, who.getDeltaMovement().y, way.z * fast);
        who.needsSync = true;
        Drift.spare(level, who);
    }

    /** One tick of it. Nobody is ever drawn to where there is no ground, or into lava; and it only pushes, so that walls hold. */
    private void pull(ServerLevel level, Entity e, Vec3 to, double far, double strong) {
        Vec3 way = to.multiply(1, 0, 1).normalize();
        if (e instanceof LivingEntity who) {
            Vec3 now = who instanceof ServerPlayer p ? p.getKnownMovement() : who.getDeltaMovement();
            boolean holds = who.isCrouching() && who.onGround();
            double grip = strong * (holds ? 0.12 : 0.36), fast = 0.2 + 0.26 * (1 - far / REACH);
            if (!Drift.safe(level, who.position(), way, 1.2)) {
                who.setDeltaMovement(now.x * 0.4, now.y, now.z * 0.4);                                             // it stops before the edge
                who.needsSync = true;
                return;
            }
            Vec3 next = now.multiply(1, 0, 1).scale(1 - grip).add(way.scale(fast * grip));
            who.setDeltaMovement(next.x, who.onGround() ? Math.max(now.y, 0) : now.y, next.z);
            Drift.spare(level, who);
        } else {
            double fast = e instanceof Projectile ? 0.55 : 0.22 + 0.25 * (1 - far / REACH);
            if (e instanceof ItemEntity && !Drift.safe(level, e.position(), way, 0.8)) return;
            Vec3 want = way.scale(fast).add(0, Math.clamp(to.y * 0.2, -0.2, 0.2) + (e instanceof ItemEntity ? 0.04 : 0), 0);
            e.setDeltaMovement(e.getDeltaMovement().scale(1 - 0.5 * strong).add(want.scale(0.5 * strong)));
        }
        e.needsSync = true;
    }

    /** Something has flown in that is nobody. If one can eat it, one of it is gone, and that is the end of the matter. */
    private void swallow(ServerLevel level, Entity e) {
        if (e instanceof ItemEntity thing && thing.getItem().has(DataComponents.FOOD)) {
            eaten = Item.getId(thing.getItem().getItem());
            ItemStack rest = thing.getItem().copy();
            rest.shrink(1);
            if (rest.isEmpty()) thing.discard();
            else thing.setItem(rest);
            content = CONTENT;
            setTarget(null);
            letGo(level);
            acts().start(FED);
            for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < 16 * 16 && !one.isSpectator()) Advances.grant(List.of(one), "leftovers");
            return;
        }
        letGo(level);
        acts().start(CHOKE);
        playSound(CoralLife.CHOKE.get(), 1.2F, 0.8F);
        toss(level, e, 0.3);
    }

    /** Can they still be in its mouth? */
    private boolean holds(LivingEntity who) { return who.isAlive() && !who.isRemoved() && who.level() == level() && who.distanceToSqr(this) <= 9; }

    /** Once a tick, whether it lives or not: whoever is in no mouth any more is as large as before, and can be seen. */
    static void watch(ServerTickEvent.Post event) {
        if (SWALLOWED.isEmpty()) return;
        for (Map.Entry<LivingEntity, TheLure> one : List.copyOf(SWALLOWED.entrySet())) {
            TheLure it = one.getValue();
            if (it.isAlive() && !it.isRemoved() && it.holds(one.getKey()) && it.level().getGameTime() - it.heldAt < 3) continue;
            it.caught.remove(one.getKey());
            it.inside(one.getKey(), false);
        }
    }

    /** They have left the game, in its mouth. */
    static void left(LivingEntity who) {
        TheLure it = SWALLOWED.get(who);
        if (it == null) return;
        it.caught.remove(who);
        it.inside(who, false);
    }

    static void forgetAll() { SWALLOWED.clear(); }

    private void hold(ServerLevel level, LivingEntity who) {
        if (!holds(who)) return;
        Vec3 off = gullet().subtract(who.position());
        who.setDeltaMovement(Math.clamp(off.x * 0.5, -0.36, 0.36), Math.clamp(off.y * 0.4, -0.1, 0.2), Math.clamp(off.z * 0.5, -0.36, 0.36));
        who.needsSync = true;
        Drift.spare(level, who);
    }

    /** In its mouth one is not to be seen, and small enough for it. Neither is saved with anybody. */
    private void inside(LivingEntity who, boolean in) {
        if (in) SWALLOWED.put(who, this);
        else SWALLOWED.remove(who);
        AttributeInstance size = who.getAttribute(Attributes.SCALE);
        if (size != null) {
            size.removeModifier(SMALL.id());
            if (in) size.addTransientModifier(SMALL);
        }
        who.setInvisible(in || who.hasEffect(MobEffects.INVISIBILITY));
    }

    /** Out with all of it, as far away as there is ground. */
    private void spit(ServerLevel level) {
        playSound(CoralLife.SPIT.get(), 1.3F, 1);
        level.sendParticles(ParticleTypes.CLOUD, mouth().x, mouth().y, mouth().z, 24, 0.3, 0.2, 0.3, 0.12);
        for (LivingEntity one : caught) {
            inside(one, false);
            if (one.isAlive() && !one.isRemoved() && one.distanceToSqr(this) < 16) toss(level, one, 0.75);
            if (mine(one) && guest != null) guest.turnTo(Curious.Part.HUFF);
        }
        caught.clear();
    }

    private void toss(ServerLevel level, Entity e, double hard) {
        Drift.spare(level, e);
        Vec3 best = null;
        for (int k = 0; k < 9 && best == null; k++) {
            Vec3 way = Vec3.directionFromRotation(0, yBodyRot + (k % 2 == 0 ? 1 : -1) * ((k + 1) / 2) * 38);
            if (Drift.safe(level, e.position(), way, 7)) best = way;
        }
        e.setDeltaMovement(best == null ? new Vec3(0, 0.25, 0) : best.scale(hard).add(0, 0.36, 0));
        e.needsSync = true;
    }

    /** Nobody is held any longer than it holds them. */
    private void letGo(ServerLevel level) {
        for (LivingEntity one : caught) {
            inside(one, false);
            if (mine(one) && guest != null) guest.turnTo(Curious.Part.HUFF);
            if (one.isRemoved()) continue;
            Drift.spare(level, one);
            one.setDeltaMovement(one.getDeltaMovement().scale(0.2));
            one.needsSync = true;
        }
        caught.clear();
    }

    /** For as long as it breathes in there is somebody it wants, and for as long as its mouth is shut there is somebody in it. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        if (!super.goesOn(level, act, gone)) return false;
        if (act == CHOMP || act == SPIT && gone < OUT) return !caught.isEmpty();
        LivingEntity target = getTarget();
        return act != OPEN && act != INHALE || guest != null || target != null && target.isAlive() && target.level() == level && target.distanceToSqr(this) < 12 * 12;
    }

    @Override
    protected void letItBe() {
        if (level() instanceof ServerLevel level) letGo(level);
        if (guest != null && guest.part() == Curious.Part.RUN) guest.turnTo(Curious.Part.HUFF);
    }

    /** All that breath for nothing. */
    @Override
    public void brokenOff(ServerLevel level, Act act) {
        super.brokenOff(level, act);
        if (act == OPEN || act == INHALE || act == CHOMP || act == SPIT) acts().start(GASP);
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (guest != null && guest.part() == Curious.Part.RUN && act != OPEN && act != INHALE || guest != null && act == INHALE && caught.isEmpty()) guest.turnTo(Curious.Part.HUFF);       // it has got away
        if (act == OPEN) acts().start(INHALE);
        else if (act == INHALE) acts().start(GASP);
        else if (act == CHOMP) acts().start(SPIT);
        else if (act == SPIT) acts().start(GASP);
        else if (act == GASP || act == CHOKE || act == SNAP) sink();
        else if (act == FED) entityData.set(HIDDEN, true);
        else if (act == SINK) {
            entityData.set(HIDDEN, true);
            swim(level);
        } else if (act == SWIM && errand().busy()) {
            errand().forget();
            getNavigation().stop();
        }
    }

    /** To another place: here everybody knows it now. It goes where the next one is and lies down before their feet, as near as it needs; if there is nobody, anywhere. If there is no place it stays. */
    private void swim(ServerLevel level) {
        LivingEntity next = level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(18, 3, 18), e -> !mine(e) && e != getLastHurtMob() && (Curious.innocent(e) || e instanceof Player p && !p.isCreative() && !p.isSpectator())).stream()
            .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        List<BlockPos> beds = new ArrayList<>();
        for (int go = 0; go < 40 && beds.size() < (next == null ? 3 : 12); go++) {
            double a = random.nextDouble() * Math.PI * 2, far = 5 + random.nextDouble() * 8, x = getX() + Math.cos(a) * far, z = getZ() + Math.sin(a) * far, y = Drift.floor(level, x, getY(), z, 2, 3);
            if (Double.isNaN(y)) continue;
            BlockPos p = BlockPos.containing(x, y + 0.01, z);
            if (bed(level, p)) beds.add(p);
        }
        if (next != null) beds.sort(Comparator.comparingDouble(p -> Math.abs(Math.sqrt(p.distToCenterSqr(next.position())) - 4.5)));
        for (int k = 0; k < Math.min(3, beds.size()); k++) if (goThen(Vec3.atBottomCenterOf(beds.get(k)), next == null ? null : next.position(), 1, () -> {})) {
            acts().start(SWIM);
            return;
        }
    }

    // ------------------------------------------------------------------------- what it feels
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean weak = acts().is(GASP) || acts().is(CHOKE);
        // what flies into the open mouth is swallowed; what hits it there gets stuck
        boolean shot = acts().is(INHALE) && source.getDirectEntity() instanceof Projectile, hurt = super.hurtServer(level, source, weak ? amount * 1.5F : amount);
        if (!isAlive()) return hurt;
        if (shot) {
            letGo(level);
            acts().start(CHOKE);
            playSound(CoralLife.CHOKE.get(), 1.2F, 0.8F);
        } else if (hurt && low() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) surface(level, GASP);
        if (hurt) content = 0;
        return hurt;
    }

    /** Somebody wants to pick it up. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isHidden() || acts().busy() || player.isSpectator()) return super.mobInteract(player, hand);
        if (level() instanceof ServerLevel level && content == 0 && !player.isCreative()) {
            setTarget(player);
            face(player.position());
            surface(level, SNAP);
            snapIn = 60;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean byPlayer) {
        super.dropCustomDeathLoot(level, source, byPlayer);
        if (!bait().isEmpty()) spawnAtLocation(level, bait().copy());
    }

    @Override
    public void die(DamageSource source) {
        if (level() instanceof ServerLevel level) letGo(level);
        forget();
        super.die(source);
    }

    /** Also when it is only unloaded: remove is not called for that. */
    @Override
    public void onRemoval(RemovalReason reason) {
        if (level() instanceof ServerLevel level) {
            letGo(level);
            for (int k = 0; k < cracked.length; k++) if (cracked[k] != null) level.destroyBlockProgress(number(k), cracked[k], -1);
        }
        forget();
        super.onRemoval(reason);
    }

    // ------------------------------------------------------------------------- the rest
    @Override protected EntityDimensions getDefaultDimensions(Pose pose) { return low() ? LOW : super.getDefaultDimensions(pose); }

    @Override
    public void tick() {
        boolean was = getBbHeight() < 0.8;
        super.tick();
        if (low() != was) refreshDimensions();
        if (level().isClientSide() && (acts().is(INHALE) || acts().is(OPEN) && acts().gone() > 8)) {                                    // whoever runs and does not get on moves their legs all the same
            for (Animal one : level().getEntitiesOfClass(Animal.class, getBoundingBox().inflate(REACH, 1.5, REACH), a -> a.position().subtract(position()).normalize().dot(ahead()) > WIDE)) one.walkAnimation.setSpeed(1);
        }
    }

    @Override public boolean isPushable() { return false; }
    @Override protected void doPush(Entity other) {}
    @Override protected void playStepSound(BlockPos pos, BlockState state) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (!bait().isEmpty()) output.store("bait", ItemStack.CODEC, bait());
        output.putInt("content", content);
        output.putBoolean("strayed", strayed);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        input.read("bait", ItemStack.CODEC).ifPresent(bait -> entityData.set(BAIT, bait));
        content = input.getIntOr("content", 0);
        strayed = input.getBooleanOr("strayed", false);
        entityData.set(HIDDEN, true);
    }
}
