package dev.frostbound.wild.reefs;

import dev.frostbound.citadel.Advances;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.WildMonster;
import dev.frostbound.wild.patchwork.Falls;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.jspecify.annotations.Nullable;

/**
 * Before there were bridges it went from island to island, with a bench for one on its back. When somebody fell it was always underneath. It is still underneath; only now it sees to it that they fall.
 *
 * <p>It swims in the cloud as others do in the sea, and all one sees of it is a shadow on the ground. When the shadow stops under somebody it thunders, and then the cloud rains away under their feet, from outside to inside: a bowl
 * with steps, three deep, with cloud below it. Whoever is still in the middle sits on its back, and is carried once round over the reef and set down. {@link Cloud} brings back every block.
 *
 * <p>Ways out: step out of the shadow; go up the steps; a friend strikes its back, which lies open as long as it rains; a friend jumps in as well, and two are too heavy. Or one pays the fare.
 */
public class Thunderray extends WildMonster {
    static final Act SHADOW = Act.looping("attack.shadow", 60, false), RAIN = Act.looping("attack.rain", 56, false), CARRY = Act.looping("attack.carry", 190, false), SET_DOWN = Act.still("attack.set_down", 20),
        STRANDED = Act.looping("misc.stranded", 56, true), LASH = Act.still("attack.lash", 30), BREACH = Act.still("misc.breach", 48), FLINCH = Act.still("attack.flinch", 18);
    /** Until when the shadow follows; then one knows where it will be. */
    static final int LOCKS = 34;
    /** How deep the bowl is, how deep it swims, and how far from where it lives it goes. */
    static final int DEEP = 3;
    private static final double BELOW = 4.6, ROAMS = 26;
    /** In which tick of the lash the tail comes down, and how far behind it that is. */
    static final int STRIKE = 22;
    private static final double TAIL = 3.3, STING = 1.7;
    /** In which tick of the setting down it tips over to one side. */
    static final int OFF = 12;
    /** For how long it weighs up whoever sits on it, how long it takes to rise, and the round. */
    static final int WEIGHS = 22, RISES = 24, ROUND = 84;
    /** How long a hole stays, at most. */
    private static final int OPEN = 260;

    private BlockPos home = BlockPos.ZERO;
    private boolean settled;
    /** The top block in the middle of the bowl, what is to go and when, and where whoever has sat on it is set down. */
    private @Nullable BlockPos bowl;
    private final List<BlockPos> going = new ArrayList<>();
    private @Nullable Vec3 shore;
    private double radius, turned;
    private @Nullable LivingEntity rider;
    private int carried, hits, content;
    private boolean paid;
    private double breachFrom;
    /** How high it lay when it set out to go down again, as long as it is on its way; otherwise not a number. */
    private double dives = Double.NaN;

    /** For the client: its shadow, see ReefsLooks. */
    float[] ground = new float[0];
    int groundX, groundZ;

    public Thunderray(EntityType<? extends Thunderray> type, Level level) {
        super(type, level);
        noPhysics = true;
        xpReward = 12;
    }

    static AttributeSupplier.Builder traits() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.ATTACK_DAMAGE, 3.5).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override protected Act[] repertoire() { return new Act[] {SHADOW, RAIN, CARRY, SET_DOWN, STRANDED, LASH, BREACH, FLINCH}; }

    /** It neither walks nor looks about: all of that is in {@link #swim}. And it does not have to see anybody, it feels their steps. */
    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.removeAllGoals(goal -> true);
        targetSelector.removeAllGoals(goal -> true);
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, false, false, (one, level) -> near(one)));
    }

    static void install(IEventBus bus) {
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> { if (event.getEntity().getVehicle() instanceof Thunderray ray) ray.setAshore(event.getEntity()); });
        bus.addListener((PlayerInteractEvent.RightClickItem event) -> {
            if (!(event.getEntity().getVehicle() instanceof Thunderray ray) || !ray.isFare(event.getItemStack())) return;
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            if (event.getLevel() instanceof ServerLevel level) ray.pay(level, event.getEntity(), event.getItemStack());
        });
    }

    @Override protected int rest() { return 160 + random.nextInt(80); }

    @Nullable LivingEntity rider() { return rider; }

    @Nullable BlockPos bowl() { return bowl; }

    private boolean near(LivingEntity one) { return content <= 0 && (!settled || Mth.square(one.getX() - home.getX()) + Mth.square(one.getZ() - home.getZ()) < ROAMS * ROAMS && Math.abs(one.getY() - home.getY()) < 12); }

    @Override public boolean canAttack(LivingEntity target) { return content <= 0 && super.canAttack(target); }

    // ------------------------------------------------------------------------- a shadow under somebody
    @Override
    protected boolean ready(LivingEntity target) { return near(target) && Mth.square(target.getX() - getX()) + Mth.square(target.getZ() - getZ()) < 196 && standing(target) != null; }

    /** The cloud under somebody's feet, or null if that is something else: a floor, a bridge, nothing. */
    private @Nullable BlockPos standing(LivingEntity one) {
        for (int k = 1; k <= 2; k++) {
            BlockPos p = BlockPos.containing(one.getX(), one.getY() + 0.3 - k, one.getZ());
            BlockState state = level().getBlockState(p);
            if (Cloud.isCloud(state)) return p;
            if (!state.isAir()) return null;
        }
        return null;
    }

    @Override
    public boolean perform(ServerLevel level) {
        LivingEntity target = getTarget();
        BlockPos under = target == null ? null : standing(target);
        if (under == null || rider != null || !new Cloud.Eye(level).natural(under)) return false;
        settle(level);
        dives = Double.NaN;
        acts().start(SHADOW);
        bowl = under;
        return true;
    }

    /**
     * Which blocks would go if it began here, in the order in which they go; empty if it does not rain here. In the middle three deep, round it two, round that one: so there are steps on every side. Below every block that goes there is
     * another cloud that stays. If anything leans on them, stands on them or has been built of them it does not rain here, or only beside it.
     */
    static List<BlockPos> plan(ServerLevel level, BlockPos center, @Nullable Entity whom) {
        Cloud.Eye eye = new Cloud.Eye(level);
        if (Cloud.stoodOn(level, new AABB(center).inflate(3, 0, 3).move(0, 1, 0).expandTowards(0, 1.5, 0), whom)) return List.of();
        List<BlockPos> all = new ArrayList<>();
        Set<BlockPos> gone = new HashSet<>();
        int[] count = new int[DEEP + 1];
        for (int ring = 0; ring <= DEEP; ring++) for (int x = -ring; x <= ring; x++) for (int z = -ring; z <= ring; z++) {
            if (Math.max(Math.abs(x), Math.abs(z)) != ring || Math.abs(x) + Math.abs(z) > 5) continue;
            int deep = Math.min(DEEP, DEEP + 1 - ring), top = Integer.MIN_VALUE;
            for (int y = 1; y >= -1 && top == Integer.MIN_VALUE; y--) if (!level.getBlockState(center.offset(x, y, z)).isAir()) top = y;
            if (top == Integer.MIN_VALUE) continue;
            List<BlockPos> column = new ArrayList<>();
            boolean sound = true;
            for (int y = top; y > -deep && sound; y--) {
                BlockPos p = center.offset(x, y, z);
                sound = eye.loose(p, gone);
                gone.add(p);
                column.add(p);
            }
            sound &= eye.natural(center.offset(x, -deep, z)) || column.isEmpty();
            if (sound && !column.isEmpty()) {
                count[ring]++;
                all.addAll(0, column);                                                                                // the outermost first, each from the top
            } else column.forEach(gone::remove);
        }
        return count[0] + count[1] == 9 && count[2] >= 11 && count[3] >= 13 ? all : List.of();
    }

    /** Where one stands well: round the bowl, on firm ground, with room, and not at an edge. */
    private static @Nullable Vec3 shore(ServerLevel level, BlockPos center, LivingEntity who) {
        for (int far = 5; far <= 8; far++) for (int k = 0; k < 16; k++) {
            double a = Math.PI * 2 * k / 16;
            Vec3 at = footing(level, center.getX() + 0.5 + Math.cos(a) * far, center.getY() + 1, center.getZ() + 0.5 + Math.sin(a) * far, who);
            if (at != null) return at;
        }
        return null;
    }

    private static @Nullable Vec3 footing(ServerLevel level, double x, double y, double z, LivingEntity who) {
        for (int k = 2; k >= -2; k--) {
            BlockPos p = BlockPos.containing(x, y + k, z);
            if (!firm(level, p.below())) continue;
            Vec3 at = Vec3.atBottomCenterOf(p);
            if (!level.noCollision(who.getDimensions(Pose.STANDING).makeBoundingBox(at).inflate(0.2, 0, 0.2).move(0, 0.02, 0))) return null;
            for (Direction d : Direction.Plane.HORIZONTAL) if (!firm(level, p.below().relative(d)) && !firm(level, p.below(2).relative(d))) return null;
            return at;
        }
        return null;
    }

    private static boolean firm(Level level, BlockPos p) { return level.getBlockState(p).isFaceSturdy(level, p, Direction.UP); }

    /** The widest round over firm ground with nothing in the way; 0 is straight up and down again; negative if there is not even room for that. */
    private double round(ServerLevel level, BlockPos center) {
        double high = center.getY() + 1 + HOVER;
        if (!level.noCollision(new AABB(center).inflate(0.9, 0, 0.9).move(0, 1.02, 0).expandTowards(0, HOVER + 1.6, 0))) return -1;
        for (double r : new double[] {7, 5.5, 4}) {
            boolean free = true;
            for (int k = 0; k < 24 && free; k++) for (double part = 0.5; part <= 1 && free; part += 0.5) {
                double a = Math.PI * 2 * k / 24, x = center.getX() + 0.5 + Math.cos(a) * r * part, z = center.getZ() + 0.5 + Math.sin(a) * r * part;
                boolean ground = false;
                for (int y = 0; y <= 4 && !ground; y++) ground = firm(level, BlockPos.containing(x, center.getY() - y + 1, z));
                free = ground && level.noCollision(new AABB(x - 1, high - 0.3, z - 1, x + 1, high + 2.7, z + 1));
            }
            if (free) return r;
        }
        return 0;
    }

    private static final double HOVER = 2.2;

    /** Somebody to do it to, and the cloud under them: who is gone needs no hole. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        if (!super.goesOn(level, act, gone)) return false;
        boolean somebody = getTarget() != null && getTarget().isAlive();
        if (act == SHADOW || act == LASH && gone < STRIKE) return somebody && bowl != null && Cloud.isCloud(level.getBlockState(bowl));
        return act != RAIN || somebody || !inside().isEmpty();
    }

    @Override
    public void brokenOff(ServerLevel level, Act act) {
        going.clear();
        letOff();
        if (bowl != null) Cloud.release(level, bowl);
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == SHADOW) shadow(level, gone);
        else if (act == RAIN) rain(level, gone);
        else if (act == CARRY) carry(level);
        else if (act == SET_DOWN) {
            glide(shore == null ? position() : shore.add(0, 0.1, 0), 0.12);
            if (gone == OFF) setDown(level);
        } else if (act == STRANDED) {
            setDeltaMovement(Vec3.ZERO);
            if (gone % 16 == 5) {
                playSound(ReefsLife.STRANDED.get(), 0.9F, 0.8F + random.nextFloat() * 0.2F);
                level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.1, getZ(), 6, 1.2, 0, 1.2, 0.02);
            }
        } else if (act == LASH) lash(level, gone);
        else if (act == BREACH) {
            Vec3 way = Vec3.directionFromRotation(0, getYRot());
            double t = gone / (double) BREACH.ticks();
            setDeltaMovement(way.x * 0.26, breachFrom + 8.6 * 4 * t * (1 - t) - getY(), way.z * 0.26);
            if (gone == 8 || gone == 40) {
                playSound(ReefsLife.BREACH.get(), 1.2F, gone == 8 ? 0.8F : 0.6F);
                level.sendParticles(ParticleTypes.CLOUD, getX(), breachFrom + BELOW, getZ(), 40, 1.4, 0.3, 1.4, 0.06);
            }
        } else if (act == FLINCH) setDeltaMovement(0, -0.12, 0);
    }

    private void shadow(ServerLevel level, int gone) {
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || bowl == null) {
            acts().stop();
            return;
        }
        BlockPos under = standing(target);
        if (gone < LOCKS && under != null) bowl = under;
        glide(Vec3.atBottomCenterOf(bowl).subtract(0, BELOW, 0), 0.55);
        if (gone % 15 == 0) playSound(ReefsLife.THUNDER.get(), gone < LOCKS ? 0.8F : 1.3F, gone < LOCKS ? 0.7F : 0.55F);
        if (gone < LOCKS || gone % 4 != 0) return;
        Blows.ring(level, Vec3.atBottomCenterOf(bowl).add(0, 1, 0), 3.4, ParticleTypes.CLOUD, 22);                       // everything inside will go
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, bowl.getX() + 0.5, bowl.getY() + 1.1, bowl.getZ() + 0.5, 5, 1.4, 0.05, 1.4, 0.02);
    }

    // ------------------------------------------------------------------------- the cloud rains away
    private void rain(ServerLevel level, int gone) {
        if (bowl == null) return;
        glide(Vec3.atBottomCenterOf(bowl).add(0, 1 - DEEP + 0.02, 0), gone < 30 ? 0.12 : 0.3);
        if (gone % 12 == 0) playSound(ReefsLife.POUR.get(), 0.9F, 1.1F);
        for (int k = 0; k < 3 && !going.isEmpty(); k++) {
            BlockPos p = going.removeFirst();
            if (!Cloud.take(level, p, level.getGameTime() + OPEN + going.size(), getTarget())) continue;
            level.sendParticles(ParticleTypes.FALLING_WATER, p.getX() + 0.5, p.getY() + 0.3, p.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0);
            if (k == 0) level.sendParticles(ParticleTypes.CLOUD, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 2, 0.3, 0.2, 0.3, 0.02);
        }
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, new AABB(bowl).inflate(4, 4, 4), e -> e != this)) Falls.spare(level, one);
        if (gone < 24) return;
        for (LivingEntity one : inside()) if (one == getTarget() || one instanceof Player) {
            mount(level, one);
            return;
        }
    }

    /** Whoever is so far down that they can only be on its back. */
    private List<LivingEntity> inside() {
        if (bowl == null) return List.of();
        AABB middle = new AABB(bowl).inflate(1, 0, 1).move(0, -1.3, 0).expandTowards(0, -DEEP, 0);
        return level().getEntitiesOfClass(LivingEntity.class, middle, e -> e != this && e.isAlive() && !(e instanceof Player p && (p.isSpectator() || p.isCreative())) && e.getY() < bowl.getY() - 0.4 && !e.isPassenger() && Blows.victim(this, e));
    }

    private void mount(ServerLevel level, LivingEntity one) {
        carried = hits = 0;
        paid = false;
        turned = random.nextDouble() * Math.PI * 2;
        rider = one;
        if (!one.startRiding(this, true, true)) {
            rider = null;
            return;
        }
        going.clear();
        acts().start(CARRY);
        playSound(ReefsLife.CATCH.get(), 1.2F, 0.8F);
        if (one instanceof ServerPlayer player) player.sendOverlayMessage(Component.translatable("message.frostbound.on_the_ray"));
    }

    // ------------------------------------------------------------------------- once round
    private void carry(ServerLevel level) {
        if (rider == null || bowl == null) {                                                                          // they have left the game
            acts().stop();
            if (bowl != null) Cloud.release(level, bowl);
            return;
        }
        carried++;
        if (carried <= WEIGHS) {
            setDeltaMovement(0, (carried % 8 < 4 ? 0.02 : -0.02), 0);
            for (LivingEntity one : inside()) if (one != rider && one instanceof Player) {                                // that is one too many
                strand(level);
                return;
            }
            return;
        }
        Vec3 middle = Vec3.atBottomCenterOf(bowl).add(0, 1 + HOVER, 0);
        int t = carried - WEIGHS - RISES;
        if (t < 0) {
            glide(middle, Math.min(0.42, 0.06 + 0.03 * (carried - WEIGHS)));                                             // slowly at first: there is somebody on it
            return;
        }
        if (t < ROUND && hits < 3) {
            double part = t / (double) ROUND, a = turned + part * Math.PI * 2, r = radius * Math.min(1, part * 5);
            glide(middle.add(Math.cos(a) * r, Mth.sin(t * 0.2F) * 0.2, Math.sin(a) * r), 0.75);
            if (!paid && (t == 26 || t == 60)) {
                Falls.hurt(level, this, rider, 0.75);
                playSound(ReefsLife.SHOCK.get(), 0.9F, 1.3F);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1.2, getZ(), 18, 0.4, 0.5, 0.4, 0.1);
            }
            return;
        }
        Vec3 to = shore == null ? middle : shore.add(0, 0.4, 0);
        glide(to, Math.clamp(position().distanceTo(to) * 0.16, 0.1, 0.5));
        if (position().distanceToSqr(to) < 0.4) acts().start(SET_DOWN);
    }

    private boolean isFare(ItemStack what) { return what.is(Items.GOLD_NUGGET) && !paid; }

    /** One way, one coin. It stands on the board of its harness. */
    private void pay(ServerLevel level, Player from, ItemStack coin) {
        if (from != rider || paid) return;
        coin.consume(1, from);
        paid = true;
        playSound(ReefsLife.FARE.get(), 1, 1.2F);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1.4, getZ(), 8, 0.6, 0.4, 0.6, 0);
        if (from instanceof ServerPlayer player) Advances.grant(List.of(player), "room_for_one");
    }

    @Override public boolean canRiderInteract() { return true; }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack with = player.getItemInHand(hand);
        if (player.getVehicle() != this || !isFare(with)) return super.mobInteract(player, hand);
        if (level() instanceof ServerLevel level) pay(level, player, with);
        return InteractionResult.SUCCESS;
    }

    /** Two, a net, dry land: it lies there and beats its wings. */
    private void strand(ServerLevel level) {
        LivingEntity one = rider;
        letOff();
        if (one != null) Falls.spare(level, one);
        setTarget(null);
        acts().start(STRANDED);
        if (bowl != null) Cloud.release(level, bowl);
    }

    private void setDown(ServerLevel level) {
        LivingEntity one = rider;
        if (one != null) tipOff(level, one);
        if (paid) {
            content = 2400;
            setTarget(null);
        }
    }

    /** Over the edge of it, in a small arc, onto the ground beside it. Only if there is nowhere to stand there it puts them where it lies itself. */
    private void tipOff(ServerLevel level, LivingEntity one) {
        Vec3 to = beside(level, one);
        if (to == null) {
            setAshore(one);
            return;
        }
        rider = null;
        if (one.getVehicle() == this) one.stopRiding();
        Falls.spare(level, one);
        Vec3 way = to.subtract(one.position());
        double up = 0.36, high = up, goes = 1, far = 1;
        for (int k = 1; k < 20 && high > way.y; k++) {                                                                // how far one gets in the time it takes to come down there
            up = (up - 0.08) * 0.98;
            high += up;
            goes *= 0.91;
            far += goes;
        }
        one.setDeltaMovement(way.x / far, 0.36, way.z / far);
        one.needsSync = true;
    }

    /** The nearest place where one stands on firm ground and not in it, and not in the hole either. */
    private @Nullable Vec3 beside(ServerLevel level, LivingEntity one) {
        Vec3 best = null;
        double least = 99;
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
            Vec3 at = Vec3.atBottomCenterOf(blockPosition()).add(x, 0, z);
            if (covers(at, one.getBbWidth() / 2 + 0.1) || bowl != null && Vec3.atBottomCenterOf(bowl).subtract(at).horizontalDistance() < DEEP + 1.4) continue;
            double far = at.subtract(position()).horizontalDistance() + (side(at) < 0 ? 0.6 : 0);                       // to its left is where it tips
            if (far >= least) continue;
            Vec3 there = footing(level, at.x, shore == null ? getY() : shore.y, at.z, one);
            if (there == null || Math.abs(there.y - getY()) > 1.3 || !level.noCollision(one.getDimensions(Pose.STANDING).makeBoundingBox(position().lerp(there, 0.5).add(0, 0.9, 0)))) continue;
            best = there;
            least = far;
        }
        return best;
    }

    private double side(Vec3 at) { return at.subtract(position()).dot(Vec3.directionFromRotation(0, getYRot() - 90)); }

    /** Does it lie there, as seen from above? Its body with the head, the thick part of its wings, their ends, and its tail. */
    boolean covers(Vec3 at, double more) {
        double ahead = at.subtract(position()).dot(Vec3.directionFromRotation(0, getYRot())), side = Math.abs(side(at));
        return side < 0.6 + more && ahead > -1 - more && ahead < 1.95 + more || side < 1.35 + more && Math.abs(ahead) < 0.9 + more || side < 2.5 + more && Math.abs(ahead) < 0.65 + more
            || side < 0.2 + more && ahead < 0 && ahead > -3.8 - more;
    }

    /** Off its back, and with both feet on the ground. */
    void setAshore(LivingEntity one) {
        Vec3 at = shore;
        letOff();
        if (at == null || !(level() instanceof ServerLevel level)) return;
        Vec3 now = footing(level, at.x, at.y, at.z, one);
        if (now == null && bowl != null) now = shore(level, bowl, one);
        if (now == null) return;                                                                                      // somebody has built there meanwhile: then they stay where they are, over the island, and float down
        if (one instanceof ServerPlayer player && player.connection != null) player.teleportTo(now.x, now.y, now.z);
        else one.setPos(now);
        one.resetFallDistance();
        one.setDeltaMovement(Vec3.ZERO);
    }

    /** Whoever sits on it does not any more, whatever the reason. They are over the island, never beside it; and they come down like a feather. */
    private void letOff() {
        LivingEntity one = rider;
        rider = null;
        if (one != null && one.getVehicle() == this) one.stopRiding();
        if (one != null) feather(one);
    }

    private void feather(LivingEntity one) {
        one.setDeltaMovement(Vec3.ZERO);
        if (!(level() instanceof ServerLevel level)) return;
        Falls.spare(level, one);
        one.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false));
    }

    // ------------------------------------------------------------------------- where it may not rain
    /** Its tail through the floor. Nothing is changed by that, not even the floor. */
    private void lash(ServerLevel level, int gone) {
        if (bowl == null) return;
        Vec3 at = Vec3.atBottomCenterOf(bowl).add(0, 1, 0);
        setDeltaMovement(Vec3.ZERO);
        if (gone < STRIKE && gone % 3 == 0) Blows.ring(level, at, STING, ParticleTypes.ELECTRIC_SPARK, 14);
        if (gone != STRIKE) return;
        playSound(ReefsLife.LASH.get(), 1.2F, 0.8F);
        level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.1, at.z, 20, 0.7, 0.1, 0.7, 0.05);
        for (LivingEntity one : Blows.around(this, at, STING - 0.2, 2)) Falls.hurt(level, this, one, 1.3);
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == SHADOW && bowl != null) {
            LivingEntity target = getTarget();
            going.clear();
            shore = target == null ? null : shore(level, bowl, target);
            radius = round(level, bowl);
            if (shore != null && radius >= 0 && level.getGameRules().get(GameRules.MOB_GRIEFING)) going.addAll(plan(level, bowl, target));
            if (going.isEmpty()) {
                float yaw = getYRot();
                Vec3 at = Vec3.atBottomCenterOf(bowl).add(Vec3.directionFromRotation(0, yaw).scale(TAIL));
                setPos(at.x, bowl.getY() - 0.3, at.z);
                setXRot(0);
                acts().start(LASH);
            } else acts().start(RAIN);
        } else if (act == RAIN) {
            acts().start(STRANDED);                                                                                   // nobody on it, and there it lies
            if (bowl != null) Cloud.release(level, bowl);
        } else if (act == CARRY) acts().start(SET_DOWN);
        else if (act == SET_DOWN) {
            if (bowl != null) Cloud.release(level, bowl);
            if (paid) dives = getY();
            else acts().start(STRANDED);
        } else if (act == STRANDED) dives = getY();
    }

    // ------------------------------------------------------------------------- it swims
    /** Straight to there, no faster than so much a tick, and with its nose ahead. */
    private void glide(Vec3 to, double fastest) {
        Vec3 way = to.subtract(position());
        double far = way.length();
        setDeltaMovement(far < 1.0E-3 ? Vec3.ZERO : way.scale(Math.min(1, fastest / far)));
        point(12);
    }

    private void point(float turn) {
        Vec3 goes = getDeltaMovement();
        if (goes.horizontalDistanceSqr() > 0.0009) setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(goes.z, goes.x) * Mth.RAD_TO_DEG) - 90, turn));
        yBodyRot = yHeadRot = getYRot();
        setXRot(Mth.approachDegrees(getXRot(), (float) Math.clamp(-goes.y * 90, -40, 40), 4));
    }

    private void settle(ServerLevel level) {
        if (settled) return;
        settled = true;
        home = blockPosition();
        for (int k = 0; k < 12 && !Cloud.isCloud(level.getBlockState(home)); k++) home = home.below();
        if (!Cloud.isCloud(level.getBlockState(home))) home = blockPosition();
    }

    /** Round and round, below the ground. One sees the shadow. */
    private void swim(ServerLevel level) {
        if (!Double.isNaN(dives)) {
            dive(level);
            return;
        }
        LivingEntity target = getTarget();
        Vec3 middle = target != null && near(target) ? target.position().subtract(0, 1, 0) : Vec3.atBottomCenterOf(home);
        double a = Math.atan2(getZ() - middle.z, getX() - middle.x) + 0.35, r = target != null ? 6 : 9;
        Vec3 to = new Vec3(middle.x + Math.cos(a) * r, middle.y - BELOW, middle.z + Math.sin(a) * r), way = to.subtract(position());
        Vec3 want = way.normalize().scale(target != null ? 0.3 : 0.2);
        setDeltaMovement(getDeltaMovement().scale(0.9).add(want.scale(0.1)));
        point(7);
        if (target == null && content <= 0 && tickCount % 20 == 0 && random.nextInt(24) == 0 && level.hasNearbyAlivePlayer(getX(), home.getY(), getZ(), 40)) breach(level);
    }

    /** Head first into the cloud it lies on, as a whale goes down: what sticks out longest is its tail. */
    private void dive(ServerLevel level) {
        Vec3 ahead = Vec3.directionFromRotation(0, getYRot());
        double down = Math.max(-0.26, getDeltaMovement().y - 0.016);
        setDeltaMovement(ahead.x * 0.17, down, ahead.z * 0.17);
        yBodyRot = yHeadRot = getYRot();
        setXRot(Mth.approachDegrees(getXRot(), 56, 5));
        if (tickCount % 2 == 0 && getY() < dives) level.sendParticles(ParticleTypes.CLOUD, getX(), dives + 0.1, getZ(), 5, 0.9, 0, 0.9, 0.03);
        double deep = dives - getY();
        if (deep > 0.8 && deep + down <= 0.8) playSound(ReefsLife.REGROW.get(), 1.2F, 0.6F);
        if (deep > 3.8) dives = Double.NaN;
    }

    /** It used to do that when there were people waiting. Only where there is nothing but cloud and sky before it. */
    boolean breach(ServerLevel level) {
        Vec3 way = Vec3.directionFromRotation(0, getYRot());
        Cloud.Eye eye = new Cloud.Eye(level);
        for (int k = 0; k <= 13; k++) for (int side = -1; side <= 1; side++) {
            Vec3 at = position().add(way.scale(k)).add(-way.z * side * 2, 0, way.x * side * 2);
            BlockPos p = BlockPos.containing(at.x, home.getY(), at.z);
            for (int y = -2; y <= 6; y++) {
                BlockState state = level.getBlockState(p.above(y));
                if (!state.isAir() && (y > 1 || !eye.natural(p.above(y)))) return false;
            }
        }
        breachFrom = home.getY() - BELOW;
        acts().start(BREACH);
        return true;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        settle(level);
        if (content > 0) content--;
        for (Entity one : List.copyOf(getPassengers())) if (one != rider) {                                           // saved together with it, and nobody knows any more why
            one.stopRiding();
            if (one instanceof LivingEntity alive) feather(alive);
        }
        if (rider != null && (!rider.isAlive() || rider.isRemoved() || rider.getVehicle() != this)) {                    // got down, teleported, or dead
            LivingEntity one = rider;
            rider = null;
            if (one.isAlive() && !one.isRemoved() && one.level() == level && one.distanceToSqr(this) < 64) feather(one);
            if (acts().is(CARRY) || acts().is(SET_DOWN)) {
                acts().stop();
                if (bowl != null) Cloud.release(level, bowl);
            }
        }
        super.customServerAiStep(level);
        if (!acts().busy()) swim(level);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && tickCount % 2 == 0) ReefsShade.look(this);
    }

    /** Neither weight nor anything in its way. */
    @Override public void travel(Vec3 input) { if (level() instanceof ServerLevel) move(MoverType.SELF, getDeltaMovement()); }
    @Override public boolean causeFallDamage(double distance, float times, DamageSource source) { return false; }
    @Override public boolean isInWall() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override protected void pushEntities() {}
    @Override public boolean canBeLeashed() { return false; }
    /** Otherwise the game would save it with the player and take it along when they leave. */
    @Override public boolean hasExactlyOnePlayerPassenger() { return false; }
    /** Where they are: {@link #setAshore} knows better, and whoever gets down on their own floats. */
    @Override public Vec3 getDismountLocationForPassenger(LivingEntity passenger) { return passenger.position(); }

    // ------------------------------------------------------------------------- what it is to be hit
    /** Its back is open as long as it rains, and as long as it lies on dry land. A blow from anybody but its rider makes it stop. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean dry = acts().is(STRANDED);
        boolean hurt = super.hurtServer(level, source, dry ? amount * 1.5F : amount);
        if (!hurt || !isAlive()) return hurt;
        content = 0;
        if (acts().is(CARRY)) hits += source.getEntity() == rider ? 1 : 2;
        else if (acts().is(RAIN) && source.getEntity() != null) {
            going.clear();
            playSound(ReefsLife.FLINCH.get(), 1.1F, 0.9F);
            acts().start(FLINCH);
            if (bowl != null) Cloud.release(level, bowl);
        }
        return true;
    }

    @Override
    public void die(DamageSource source) {
        end();
        super.die(source);
    }

    @Override
    public void remove(RemovalReason reason) {
        end();
        super.remove(reason);
    }

    private void end() {
        letOff();
        if (bowl != null && level() instanceof ServerLevel level) Cloud.release(level, bowl);
        bowl = null;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.storeNullable("home", BlockPos.CODEC, settled ? home : null);
        output.putInt("content", content);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        BlockPos was = input.read("home", BlockPos.CODEC).orElse(null);
        settled = was != null;
        if (was != null) home = was;
        content = input.getIntOr("content", 0);
    }
}
