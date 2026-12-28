package dev.frostbound.wild.sleighbell;

import com.geckolib.animation.RawAnimation;
import dev.frostbound.Frostbound;
import dev.frostbound.citadel.Advances;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import dev.frostbound.wild.tinsel.Footing;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * It carries the post, and it is honest, except for this: it cannot leave a letter alone. It sits down where it thinks that nobody sees it, looks to the left, to the right and all the way round, opens the letter and
 * reads it, line by line, faster and faster. Then it cannot believe what it has read. It seals the letter again, stamps on it until nobody can tell, and is gone.
 *
 * <p>Unless it looks at the address while it puts the letter away, and it is that of the one who has been watching all this time. Then there is nothing for it but to deliver it, and to look at the sky. In the letter is a map.
 */
public class PostalOwl extends WildAnimal {
    static final Act RISE = Act.moving("misc.rise", 10), ALIGHT = Act.still("misc.alight", 16), WATCH = Act.still("misc.watch", 64), OPEN = Act.still("misc.open", 46), READ = Act.still("misc.read", 68), SHOCK = Act.still("misc.shock", 36), SEAL = Act.still("misc.seal", 64),
        ADDRESS = Act.still("misc.address", 74), DELIVER = Act.still("misc.deliver", 74);
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("misc.fly");
    /** Somebody this near can read along. Whoever sneaks gets nearer. */
    private static final double NOSY = 2.4, QUIET = 1.4;

    /** One letter in so many is for whoever is looking; and one owl has no more than one of those a day. */
    private static final int YOURS = 4, DAY = 24000;
    /** When it lets go of it, how far from somebody it sits down for that, and how often it flies after them. */
    private static final int HANDED = 43, AFTER = 4;
    private static final double BEFORE = 2.2;
    /** Whoever is farther away than this while it salutes has walked on. */
    private static final double FAR = 7;
    private static final ResourceKey<LootTable> POST = ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("owl_post"));

    private Vec3 seat = Vec3.ZERO;
    /** What is in the letter that is to be delivered, to whom, and when there may be the next one. */
    private ItemStack post = ItemStack.EMPTY;
    private @Nullable Player to;
    private int tries;
    /** What it does when it has sat down, or null. */
    private @Nullable Act then;
    /** Who has read along. */
    private @Nullable Player caught;
    private boolean stood;
    private int rose = -100;
    long nextPost;

    public PostalOwl(EntityType<? extends PostalOwl> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl<>(this, 10, false);
    }

    /** It looks far ahead: a way through the air has many more turnings than one on the ground. */
    static AttributeSupplier.Builder traits() {
        return createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.FLYING_SPEED, 0.5).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FOLLOW_RANGE, 48);
    }

    @Override protected Act[] repertoire() { return new Act[] {RISE, ALIGHT, WATCH, OPEN, READ, SHOCK, SEAL, ADDRESS, DELIVER}; }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.removeAllGoals(goal -> goal instanceof WaterAvoidingRandomStrollGoal);
        goalSelector.addGoal(8, new WaterAvoidingRandomFlyingGoal(this, 1));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation wings = new FlyingPathNavigation(this, level);
        wings.setCanOpenDoors(false);
        wings.setCanFloat(true);
        return wings;
    }

    @Override protected boolean omnidirectionalAirMover() { return true; }

    @Override protected RawAnimation loop() { return onGround() ? IDLE : FLY; }

    @Override public boolean isFood(ItemStack stack) { return stack.is(Items.RABBIT) || stack.is(Items.BREAD); }

    @Override public boolean causeFallDamage(double distance, float by, DamageSource source) { return false; }

    // ------------------------------------------------------------------------- a place where nobody sees it
    /** That is what it thinks. It has to be in full view of whoever is nearest, a little above the ground if there is such a thing, and never on the way to them. */
    @Override
    public boolean perform(ServerLevel level) {
        Player near = level.getNearestPlayer(this, AUDIENCE);
        if (near == null) return false;
        record Seat(BlockPos at, double worth) {}
        List<Seat> seats = new ArrayList<>();
        Vec3 view = near.getViewVector(1).multiply(1, 0, 1).normalize();
        for (int k = 0; k < 48; k++) {
            double a = random.nextDouble() * Math.PI * 2, far = 4.5 + random.nextDouble() * 5;
            BlockPos p = Footing.near(level, BlockPos.containing(near.getX() + Math.cos(a) * far, near.getY() + 1, near.getZ() + Math.sin(a) * far), 3, 4, 2);
            if (p == null || !Footing.clear(level, near.getEyePosition(), Vec3.atBottomCenterOf(p).add(0, 0.5, 0), near)) continue;
            double ahead = view.dot(new Vec3(p.getX() + 0.5 - near.getX(), 0, p.getZ() + 0.5 - near.getZ()).normalize());
            seats.add(new Seat(p, 3 * ahead + Math.min(2, p.getY() - near.getY()) + (Footing.clear(level, getEyePosition(), Vec3.atBottomCenterOf(p).add(0, 0.5, 0), this) ? 1.5 : 0) + random.nextDouble()));
        }
        seats.sort(Comparator.comparingDouble(s -> -s.worth));
        for (int k = 0; k < Math.min(6, seats.size()); k++) {
            Vec3 at = Vec3.atBottomCenterOf(seats.get(k).at), aside = near.position().subtract(at).yRot((random.nextBoolean() ? 1 : -1) * 0.7F);            // so that one sees the letter from the side, and the face
            if (goThen(at, at.add(aside), () -> {
                caught = null;
                alight(at, WATCH);
            })) return true;
        }
        return false;
    }

    private @Nullable Player watched(ServerLevel level) {
        for (Player one : level.players()) if (!one.isSpectator() && one.distanceToSqr(this) < (one.isShiftKeyDown() ? QUIET * QUIET : NOSY * NOSY)) return one;
        return null;
    }

    /** Whatever it does with a letter it does sitting: it needs its seat, and whoever the letter is for. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        if (act == RISE) return true;
        if (act == ALIGHT) {
            BlockPos under = BlockPos.containing(seat.x, seat.y - 0.1, seat.z);
            return !level.getBlockState(under).getCollisionShape(level, under).isEmpty() && (gone < 12 || onGround());
        }
        return onGround() && (act != ADDRESS && act != DELIVER || post.isEmpty() || here(to) && (act == ADDRESS || distanceTo(to) < FAR));
    }

    /** The letter stays in the bag. If it is still wanted, it is brought to where they are now. */
    @Override
    public void brokenOff(ServerLevel level, Act act) {
        if (act == DELIVER && !post.isEmpty() && here(to)) bring(level);
        else if (act != ALIGHT) away(level);
    }

    private boolean here(@Nullable Player one) { return one != null && one.isAlive() && !one.isRemoved() && one.level() == level() && !one.isSpectator(); }

    // ------------------------------------------------------------------------- the play
    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == ALIGHT) {
            if (gone < 10) setDeltaMovement(seat.subtract(position()).scale(0.3));
        } else if (act == OPEN) {
            if (gone == 13) playSound(SleighBellLife.LINE.get(), 0.6F, 0.8F);
            if (gone == 25 || gone == 31) playSound(SleighBellLife.OPEN.get(), 0.8F, gone == 25 ? 1 : 1.2F);
        } else if (act == READ) {
            if (gone == 18 || gone == 34 || gone == 46 || gone == 55) playSound(SleighBellLife.LINE.get(), 0.6F, 0.9F + gone * 0.006F);
            if (gone > 8 && (caught = watched(level)) != null) acts().start(SHOCK);
        } else if (act == SHOCK) {
            turn(caught, 12, gone);                                                                                // it looks up, and there is somebody
            if (gone != 1) return;
            playSound(SleighBellLife.SHOCK.get(), 0.9F, 1);
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Items.FEATHER), getX(), getY() + 0.6, getZ(), 8, 0.25, 0.25, 0.25, 0.04);
            for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < 20 * 20 && !one.isSpectator()) Advances.grant(List.of(one), "secrecy_of_the_post");
        } else if (act == SEAL && (gone == 16 || gone == 21 || gone == 27)) {
            playSound(SleighBellLife.STAMP.get(), 0.6F, 0.9F + (gone - 16) * 0.02F);
            level.sendParticles(ParticleTypes.SNOWFLAKE, getX() + getForward().x * 0.4, getY() + 0.1, getZ() + getForward().z * 0.4, 4, 0.15, 0.05, 0.15, 0.02);
        } else if (act == ADDRESS) {
            turn(to, 12, gone);
            if (gone == 13 || gone == 63) playSound(SleighBellLife.LINE.get(), 0.6F, 0.8F);
            if (gone == 49) playSound(SleighBellLife.YOURS.get(), 0.8F, 1);
        } else if (act == DELIVER) {
            turn(to, HANDED, gone);
            if (gone == 13) playSound(SleighBellLife.LINE.get(), 0.6F, 0.8F);
            if (gone == HANDED) handOver(level);
        }
    }

    /** It looks at whoever this is about, for as long as it can bear to. */
    private void turn(@Nullable Player who, int until, int gone) {
        if (who == null || gone > until) return;
        float yaw = Mth.approachDegrees(getYRot(), (float) (Mth.atan2(who.getZ() - getZ(), who.getX() - getX()) * Mth.RAD_TO_DEG) - 90, 14);
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == ALIGHT) {
            if (then != null) acts().start(then);
        } else if (act == WATCH) {
            if (onGround()) acts().start(OPEN);                                                                   // somebody has taken its seat away
        } else if (act == OPEN) acts().start(READ);
        else if (act == READ) acts().start(SHOCK);
        else if (act == SHOCK) acts().start(SEAL);
        else if (act == SEAL) {
            if (isForYou(level)) acts().start(ADDRESS);
            else away(level);
        } else if (act == ADDRESS) {
            tries = AFTER;
            bring(level);
        } else if (act == DELIVER) away(level);
    }

    // ------------------------------------------------------------------------- and now and then it is for you
    /** Is there something in it that is worth the way? The table knows what there is around here; if there is nothing the letter was for somebody else. */
    private boolean isForYou(ServerLevel level) {
        to = level.getNearestPlayer(this, AUDIENCE);
        if (to == null) return false;
        if (post.isEmpty() && level.getGameTime() >= nextPost && random.nextInt(YOURS) == 0) {
            LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, position()).withParameter(LootContextParams.THIS_ENTITY, this).create(LootContextParamSets.CHEST);
            level.getServer().reloadableRegistries().getLootTable(POST).getRandomItems(params).stream().filter(stack -> !stack.isEmpty()).findFirst().ifPresent(this::letter);
        }
        return !post.isEmpty();
    }

    void letter(ItemStack what) { post = what; }

    boolean hasLetter() { return !post.isEmpty(); }

    /** To a place right before them, if there is one, or else beside or behind them. Whoever walks on is flown after, but not for ever: then they get it another time. */
    private void bring(ServerLevel level) {
        if (!here(to) || tries-- <= 0) {
            away(level);
            return;
        }
        Vec3 view = Vec3.directionFromRotation(0, to.getYRot());
        for (float aside : new float[] {0, 35, -35, 70, -70, 110, -110, 180}) {
            Vec3 at = to.position().add(view.yRot(aside * Mth.DEG_TO_RAD).scale(BEFORE));
            BlockPos p = Footing.near(level, BlockPos.containing(at.x, at.y + 0.5, at.z), 2, 3, 2);
            if (p == null || !Footing.clear(level, to.getEyePosition(), Vec3.atBottomCenterOf(p).add(0, 0.5, 0), to)) continue;
            if (goThen(Vec3.atBottomCenterOf(p), to.position(), () -> {
                if (to != null && distanceTo(to) < BEFORE + 1.6) alight(Vec3.atBottomCenterOf(p), DELIVER);
                else bring(level);
            })) return;
        }
        away(level);
    }

    private void handOver(ServerLevel level) {
        if (post.isEmpty()) return;
        Vec3 beak = position().add(getForward().multiply(1, 0, 1).normalize().scale(0.55)).add(0, 0.4, 0), way = to == null ? getForward() : to.position().subtract(position());
        ItemEntity letter = new ItemEntity(level, beak.x, beak.y, beak.z, post, way.x * 0.06, 0.16, way.z * 0.06);
        letter.setDefaultPickUpDelay();
        level.addFreshEntity(letter);
        post = ItemStack.EMPTY;
        nextPost = level.getGameTime() + DAY;
        playSound(SleighBellLife.HANDED.get(), 0.9F, 1);
        if (to instanceof ServerPlayer one) {
            one.sendOverlayMessage(Component.translatable("message.frostbound.owl_post"));
            Advances.grant(List.of(one), "return_to_sender");
        }
    }

    /** It brakes with its wings, sits down and folds them. Only then comes whatever it has come for. */
    private void alight(Vec3 at, @Nullable Act next) {
        seat = at;
        then = next;
        acts().start(ALIGHT);
    }

    /** Off the ground: that takes a crouch and a first stroke. */
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (stood && !onGround() && !acts().busy() && !getNavigation().isDone() && tickCount - rose > 30) {
            rose = tickCount;
            acts().start(RISE);
        }
        stood = onGround();
    }

    /** Nothing has happened here. */
    private void away(ServerLevel level) {
        Player near = level.getNearestPlayer(this, AUDIENCE);
        Vec3 from = near == null ? getForward() : position().subtract(near.position()).multiply(1, 0, 1).normalize();
        for (int k = 0; k < 10; k++) {
            Vec3 way = from.yRot((random.nextFloat() - 0.5F) * 2.4F).scale(8 + random.nextInt(6));
            BlockPos p = Footing.near(level, BlockPos.containing(position().add(way.x, 3, way.z)), 4, 7, 2);
            if (p != null && errand().begin(Vec3.atBottomCenterOf(p), null, 0.8, 1.4, 160, () -> alight(Vec3.atBottomCenterOf(p), null), () -> {})) return;
        }
    }

    /** A letter that has not been delivered is not lost with it. */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean byPlayer) {
        super.dropCustomDeathLoot(level, source, byPlayer);
        if (!post.isEmpty()) spawnAtLocation(level, post);
        post = ItemStack.EMPTY;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.storeNullable("post", ItemStack.CODEC, post.isEmpty() ? null : post);
        output.putLong("next_post", nextPost);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        post = input.read("post", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        nextPost = input.getLongOr("next_post", 0);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        Vec3 way = getDeltaMovement();
        if (!onGround() && way.y < 0) setDeltaMovement(way.multiply(1, 0.6, 1));
        if (!level().isClientSide() && !onGround() && tickCount % 10 == 0) playSound(SleighBellLife.FLAP.get(), 0.25F, 1);
    }
}
