package dev.frostbound.wild.solstice;

import com.geckolib.animation.RawAnimation;
import dev.frostbound.Frostbound;
import dev.frostbound.citadel.Advances;
import dev.frostbound.core.FrostboundWorldData;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import dev.frostbound.wild.tinsel.Footing;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.PanicGoal;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * White and gold, and one of a kind in every glade. The letters in the great pine have become too heavy for the light since it went out for one breath. The hart finds those that have fallen into the snow, takes them between its antlers and carries
 * them up: once and a half around the light if there is room for that, hoof after hoof, on something that is there only while a hoof is on it. At the top it lets go. It comes down the same way and steps off where it has stepped on.
 *
 * <p>When Santa is free the light carries the letters by itself again. Then the hart goes up with nothing and comes down with the answers.
 *
 * <p>It never flies: on its way each tick says where it is in the next one, and nothing about that is saved. If anything interrupts it, it is an animal in the air again, and those of its kind sink as slowly as a feather and are never hurt by it.
 * What somebody has given it is saved with it and falls to the ground if it dies.
 *
 * <p>It does not run from whoever strikes it, and does not strike back. It looks at them, and its light goes out for a minute.
 */
public class WishHart extends WildAnimal {
    static final Act PICK = Act.still("misc.pick", 56), TAKE = Act.still("misc.take", 44), REFUSE = Act.still("misc.refuse", 28), CLIMB = Act.looping("misc.climb", 400, true), CLIMB_EMPTY = Act.looping("misc.climb_empty", 400, true),
        DOWN = Act.looping("misc.down", 400, true), DOWN_CARRYING = Act.looping("misc.down_carrying", 400, true), OFFER = Act.still("misc.offer", 64), RECEIVE = Act.still("misc.receive", 64), LAY = Act.still("misc.lay", 52), LOOK = Act.still("misc.look", 48);
    /** What it has between its antlers. */
    static final int NOTHING = 0, FOUND = 1, GIVEN = 2, ANSWER = 3;
    /** The way up: how far from the light, how steep (the body leans as much in its animation), and how fast. */
    static final double RADIUS = 2, SLOPE = Math.tan(Math.toRadians(22)), PACE = 0.09;
    static final int STRIDE = 20;
    /** So many ticks lie between two answers for the same player: three days. */
    static final long PATIENCE = 72_000;
    private static final int DARK = 1200;
    private static final double SEES = 24;
    private static final ResourceKey<LootTable> ANSWERS = ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("gameplay/wish_answer"));
    private static final RawAnimation CARRY = RawAnimation.begin().thenLoop("misc.carry");
    private static final EntityDataAccessor<Integer> LETTER = SynchedEntityData.defineId(WishHart.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DIMMED = SynchedEntityData.defineId(WishHart.class, EntityDataSerializers.BOOLEAN);
    /** In which part of a stride each hoof comes down, where that is (along the way and beside it, in blocks), in the order of {@code BEAT} in the generator. */
    private static final double[][] HOOVES = {{0, -0.05, 0.14}, {0.25, 0.78, 0.13}, {0.5, -0.05, -0.14}, {0.75, 0.78, -0.13}};

    /** Around which light, where on the ground it begins, and how many half turns it goes up. Down it is as many, and so it always steps off where it has stepped on. */
    record Way(Vec3 foot, double from, int halves) {
        /** How far it is to the top, along the ground. */
        double up() { return halves * Math.PI * RADIUS; }

        double top() { return SLOPE * up(); }

        double high(double s) { return SLOPE * Math.max(0, s < up() ? s : 2 * up() - s); }

        /** After {@code s} blocks, seen from above: first up, then down. */
        Vec3 at(double s) {
            double a = from + s / RADIUS;
            return foot.add(Math.cos(a) * RADIUS, high(s), Math.sin(a) * RADIUS);
        }

        Vec3 ahead(double s) {
            double a = from + s / RADIUS;
            return new Vec3(-Math.sin(a), 0, Math.cos(a));
        }
    }

    private ItemStack given = ItemStack.EMPTY;
    private @Nullable UUID wisher;
    private @Nullable Way way;
    private double gone;
    private int dark;
    /** Whether Santa is free. The world knows that; only a test says it itself. */
    @Nullable Boolean free;

    public WishHart(EntityType<? extends WishHart> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() { return createAnimalAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.22).add(Attributes.STEP_HEIGHT, 1); }

    @Override protected Act[] repertoire() { return new Act[] {PICK, TAKE, REFUSE, CLIMB, CLIMB_EMPTY, DOWN, DOWN_CARRYING, OFFER, RECEIVE, LAY, LOOK}; }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.removeAllGoals(goal -> goal instanceof PanicGoal);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(LETTER, NOTHING);
        data.define(DIMMED, false);
    }

    @Override public boolean isFood(ItemStack stack) { return stack.is(Items.APPLE) || stack.is(Items.GOLDEN_APPLE); }

    int letter() { return entityData.get(LETTER); }
    boolean isDim() { return entityData.get(DIMMED); }
    @Nullable Way way() { return way; }
    ItemStack given() { return given; }

    private void letter(int what) { entityData.set(LETTER, what); }

    @Override protected RawAnimation loop() { return letter() == NOTHING ? IDLE : CARRY; }

    private boolean freed(ServerLevel level) { return free != null ? free : FrostboundWorldData.get(level.getServer()).isSantaRescued(); }

    // ------------------------------------------------------------------------- the way
    /** Is it up there? */
    boolean climbs() {
        Act now = acts().now();
        return way != null && (now == CLIMB || now == CLIMB_EMPTY || now == DOWN || now == DOWN_CARRYING || now == OFFER || now == RECEIVE);
    }

    /** A light it can walk around, with nothing in the way as far as its antlers reach, and a place to step on and off. */
    private @Nullable Way plan(ServerLevel level) {
        BlockPos light = SolsticeLife.light(level, blockPosition(), SEES);
        if (light == null) return null;
        BlockPos ground = Footing.near(level, light, 2, 3, 3);
        if (ground == null) return null;
        Vec3 foot = Vec3.atBottomCenterOf(ground);
        double wide = RADIUS + 0.8;
        int halves = 3;
        while (halves > 0 && !level.noCollision(this, new AABB(foot.x - wide, foot.y + 0.6, foot.z - wide, foot.x + wide, foot.y + SLOPE * halves * Math.PI * RADIUS + 3, foot.z + wide))) halves--;
        if (halves == 0) return null;
        Way best = null;
        for (int k = 0; k < 8; k++) {
            Way one = new Way(foot, k * Math.PI / 4, halves);
            BlockPos at = BlockPos.containing(one.at(0).add(0, 0.2, 0));
            if (Footing.stands(level, at, 3) && (best == null || distanceToSqr(one.at(0)) < distanceToSqr(best.at(0)))) best = one;
        }
        return best;
    }

    /** It would not even begin if it had no way there. */
    private boolean reaches(Vec3 spot) {
        if (distanceToSqr(spot) < 1) return true;
        getNavigation().setMaxVisitedNodesMultiplier(2);
        var path = getNavigation().createPath(BlockPos.containing(spot), 0, 32);
        getNavigation().resetMaxVisitedNodesMultiplier();
        return path != null && path.canReach();
    }

    private boolean ready() { return isAlive() && !isBaby() && !isDim() && onGround() && !isPassenger() && !isLeashed() && !acts().busy() && !errand().busy(); }

    @Override
    public boolean perform(ServerLevel level) {
        if (!ready() || letter() == ANSWER) return false;
        Way there = plan(level);
        if (there == null || !reaches(there.at(0))) return false;
        if (letter() == NOTHING && !freed(level)) return search(level, there);
        return setOut(there);
    }

    /** One of those that have not got up there lies in the snow, a few steps from the light. */
    private boolean search(ServerLevel level, Way there) {
        for (int k = 0; k < 8; k++) {
            double a = random.nextDouble() * Math.PI * 2, far = RADIUS + 2 + random.nextDouble() * 3;
            BlockPos p = Footing.near(level, BlockPos.containing(there.foot.x + Math.cos(a) * far, there.foot.y + 0.5, there.foot.z + Math.sin(a) * far), 1, 1, 3);
            if (p != null && goThen(Vec3.atBottomCenterOf(p), null, () -> acts().start(PICK))) return true;
        }
        acts().start(PICK);                                                                                       // then there is one right here
        return true;
    }

    private boolean setOut(Way there) {
        Vec3 start = there.at(0);
        return goThen(start, start.add(there.ahead(0)), () -> {
            way = there;
            gone = 0;
            acts().start(letter() == NOTHING ? CLIMB_EMPTY : CLIMB);
        });
    }

    @Override protected boolean inTheMood() { return !isDim() && super.inTheMood(); }

    /** With a letter on its head it does not wait long before it tries again. */
    @Override protected int urge() { return letter() == GIVEN || letter() == FOUND ? 4 : 60; }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (dark > 0 && --dark == 0) {
            entityData.set(DIMMED, false);
            heal(getMaxHealth());
            playSound(SolsticeLife.KINDLE.get(), 0.8F, 1);
        }
        if (!climbs()) {
            way = null;
            if (!onGround() && !isInWater()) sink(level);
        }
        if (letter() == ANSWER && tickCount % 40 == 0 && ready()) deliver(level);
        else if (letter() == GIVEN && tickCount % 100 == 0 && ready()) perform(level);
    }

    /** Down like a feather, wherever it is. */
    private void sink(ServerLevel level) {
        Vec3 now = getDeltaMovement();
        if (now.y < -0.12) setDeltaMovement(now.x * 0.8, -0.12, now.z * 0.8);
        resetFallDistance();
        if (tickCount % 4 == 0 && now.y < -0.05) level.sendParticles(ParticleTypes.END_ROD, getX(), getY(), getZ(), 1, 0.3, 0, 0.3, 0.005);
    }

    @Override public boolean causeFallDamage(double distance, float damage, DamageSource source) { return false; }

    // ------------------------------------------------------------------------- what it does
    @Override
    public void onAct(ServerLevel level, Act act, int t) {
        if (act == CLIMB || act == CLIMB_EMPTY || act == DOWN || act == DOWN_CARRYING) {
            walk(level, act, t);
            return;
        }
        if (act == OFFER || act == RECEIVE) stay(level, t == 0);
        if (act == PICK && t == 26) {
            letter(FOUND);
            playSound(SolsticeLife.PICK.get(), 1, 1);
            Vec3 at = position().add(getForward().multiply(1, 0, 1).normalize().scale(1.5));
            level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y + 0.2, at.z, 10, 0.3, 0.1, 0.3, 0.02);
        } else if (act == TAKE && t == 22) playSound(SolsticeLife.TAKE.get(), 1, 1);
        else if (act == REFUSE && t == 4) playSound(SolsticeLife.REFUSE.get(), 0.9F, 1);
        else if (act == OFFER && t == 24) {
            playSound(SolsticeLife.OFFER.get(), 1.6F, 1);
            level.addFreshEntity(RisenLetter.up(level, crown(), getYRot()));
            if (letter() == FOUND) letter(NOTHING);
            seen(level);
        } else if (act == RECEIVE && t == 1) level.addFreshEntity(RisenLetter.down(level, crown(), getYRot(), 28));
        else if (act == RECEIVE && t == 28) {
            letter(ANSWER);
            given = ItemStack.EMPTY;                                                                              // now it is read
            playSound(SolsticeLife.RECEIVE.get(), 1.4F, 1);
            if (freed(level)) seen(level);
        } else if (act == LAY && t == 21) lay(level);
        else if (act == LOOK && t < 30 && getLastHurtByMob() != null) face(getLastHurtByMob().position().subtract(position()));
    }

    /** Between its antlers. */
    Vec3 crown() { return position().add(getForward().multiply(1, 0, 1).normalize().scale(0.55)).add(0, 2.6, 0); }

    private void seen(ServerLevel level) {
        for (ServerPlayer one : level.players()) if (!one.isSpectator() && one.distanceToSqr(this) < SEES * SEES) Advances.grant(List.of(one), "carried_up");
    }

    private void face(Vec3 to) {
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90;
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    /** The next step. Each hoof gets its light in the moment it comes down. */
    private void walk(ServerLevel level, Act act, int t) {
        if (way == null) {
            acts().stop();
            return;
        }
        boolean up = act == CLIMB || act == CLIMB_EMPTY;
        gone = Math.min(gone + PACE, up ? way.up() : 2 * way.up());
        Vec3 next = way.at(gone).subtract(position());
        if (next.lengthSqr() > 1) {                                                                               // somebody has pushed it off, or built something here
            acts().stop();
            return;
        }
        setDeltaMovement(next);
        face(way.ahead(gone));
        resetFallDistance();
        for (double[] hoof : HOOVES) if (t % STRIDE == (int) (hoof[0] * STRIDE)) tread(level, gone + hoof[1], hoof[2], 18);
        if (up && gone >= way.up()) acts().start(letter() == NOTHING ? RECEIVE : OFFER);
        else if (!up && gone >= 2 * way.up()) {
            way = null;
            acts().stop();
            setDeltaMovement(Vec3.ZERO);
        }
    }

    private void tread(ServerLevel level, double s, double beside, int life) {
        if (way == null || way.high(s) < 0.12) return;                                                            // there is snow there
        Vec3 ahead = way.ahead(s), at = way.at(s).add(ahead.z * beside, 0, -ahead.x * beside);
        level.addFreshEntity(new LightTread(level, at, (float) (Mth.atan2(ahead.z, ahead.x) * Mth.RAD_TO_DEG) - 90, life));
        if (life < 30) level.playSound(null, at.x, at.y, at.z, SolsticeLife.TREAD.get(), getSoundSource(), 0.7F, 0.9F + (float) (way.high(s) * 0.05));
    }

    /** At the top it stands on four of them. */
    private void stay(ServerLevel level, boolean first) {
        if (way == null) return;
        setDeltaMovement(way.at(gone).subtract(position()));
        resetFallDistance();
        if (first) for (double[] hoof : HOOVES) tread(level, way.up() + (hoof[1] > 0 ? 0.32 : -0.55), hoof[2], 66);
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == PICK || act == TAKE) {
            Way there = plan(level);
            if (there != null) setOut(there);
        } else if (act == OFFER) acts().start(letter() == GIVEN ? RECEIVE : DOWN);
        else if (act == RECEIVE) acts().start(DOWN_CARRYING);
    }

    // ------------------------------------------------------------------------- for somebody
    private static boolean isLetter(ItemStack stack) { return stack.is(Items.PAPER) || stack.is(Items.WRITTEN_BOOK) || stack.is(SolsticeLife.UNANSWERED_LETTER); }

    static boolean mayWish(ServerPlayer one) { return one.level().getGameTime() - one.getData(SolsticeLife.WISHED) >= PATIENCE; }

    /** Nothing leaves their hand unless there is a way up for it. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isLetter(stack) || isBaby()) return super.mobInteract(player, hand);
        if (!(level() instanceof ServerLevel level) || !(player instanceof ServerPlayer one)) return InteractionResult.SUCCESS;
        if (!ready() || letter() != NOTHING) {
            if (!acts().busy() && onGround()) acts().start(REFUSE);
            return InteractionResult.SUCCESS_SERVER;
        }
        Way there = plan(level);
        String no = !mayWish(one) ? "enough" : there == null || !reaches(there.at(0)) ? "no_way" : null;
        if (no != null) {
            face(one.position().subtract(position()));
            acts().start(REFUSE);
            one.sendOverlayMessage(Component.translatable("message.frostbound.wish_hart." + no));
            return InteractionResult.SUCCESS_SERVER;
        }
        given = stack.copyWithCount(1);
        stack.consume(1, one);
        wisher = one.getUUID();
        one.setData(SolsticeLife.WISHED, level.getGameTime());
        letter(GIVEN);
        setPersistenceRequired();
        getNavigation().stop();
        face(one.position().subtract(position()));
        acts().start(TAKE);
        return InteractionResult.SUCCESS_SERVER;
    }

    /** To the one who has asked. If they are not here it keeps it until they are. An answer nobody has asked for is for whoever stands nearest and has not had one lately. */
    private void deliver(ServerLevel level) {
        ServerPlayer to = null;
        for (ServerPlayer one : level.players()) {
            if (one.isSpectator() || !one.isAlive() || one.distanceToSqr(this) > SEES * SEES) continue;
            if (wisher != null ? one.getUUID().equals(wisher) : mayWish(one) && (to == null || distanceToSqr(one) < distanceToSqr(to))) to = one;
        }
        if (to == null) {
            if (wisher == null) {                                                                                 // it was a word to all of them
                letter(NOTHING);
                Vec3 at = crown();
                level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 12, 0.2, 0.15, 0.2, 0.02);
            }
            return;
        }
        if (wisher == null) {
            wisher = to.getUUID();
            to.setData(SolsticeLife.WISHED, level.getGameTime());
        }
        ServerPlayer them = to;
        Vec3 from = position().subtract(them.position()).multiply(1, 0, 1);
        if (from.length() < 3 || !goThen(them.position().add(from.normalize().scale(1.8)), them.position(), () -> acts().start(LAY))) {
            face(them.position().subtract(position()));
            acts().start(LAY);
        }
    }

    private void lay(ServerLevel level) {
        if (letter() != ANSWER) return;
        letter(NOTHING);
        wisher = null;
        playSound(SolsticeLife.LAY.get(), 1, 1);
        Vec3 at = position().add(getForward().multiply(1, 0, 1).normalize().scale(1.3)).add(0, 0.3, 0);
        if (!level.noCollision(AABB.ofSize(at, 0.3, 0.3, 0.3))) at = position().add(0, 0.3, 0);
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, at).withParameter(LootContextParams.THIS_ENTITY, this).create(LootContextParamSets.GIFT);
        for (ItemStack stack : level.getServer().reloadableRegistries().getLootTable(ANSWERS).getRandomItems(params)) {
            ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, stack, 0, 0.1, 0);
            item.setDefaultPickUpDelay();
            level.addFreshEntity(item);
        }
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 8, 0.2, 0.1, 0.2, 0.01);
    }

    // ------------------------------------------------------------------------- pain
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (!hurt || !isAlive() || !(source.getEntity() instanceof LivingEntity)) return hurt;
        if (!isDim()) playSound(SolsticeLife.DIM.get(), 0.9F, 1);
        dark = DARK;
        entityData.set(DIMMED, true);
        errand().forget();
        getNavigation().stop();
        if (onGround() && letter() == NOTHING) acts().start(LOOK);
        return true;
    }

    /** What was given to it falls to the ground, and whoever has given it may ask again. */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean byPlayer) {
        super.dropCustomDeathLoot(level, source, byPlayer);
        if (given.isEmpty()) return;
        spawnAtLocation(level, given);
        given = ItemStack.EMPTY;
        if (wisher != null && level.getServer().getPlayerList().getPlayer(wisher) instanceof ServerPlayer one) one.removeData(SolsticeLife.WISHED);
    }

    @Override public boolean removeWhenFarAway(double distance) { return given.isEmpty() && letter() != ANSWER && super.removeWhenFarAway(distance); }

    // ------------------------------------------------------------------------- saved
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("letter", letter());
        output.putInt("dark", dark);
        output.storeNullable("given", ItemStack.CODEC, given.isEmpty() ? null : given);
        output.storeNullable("wisher", UUIDUtil.CODEC, wisher);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        letter(input.getIntOr("letter", NOTHING));
        dark = input.getIntOr("dark", 0);
        entityData.set(DIMMED, dark > 0);
        given = input.read("given", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        wisher = input.read("wisher", UUIDUtil.CODEC).orElse(null);
    }
}
