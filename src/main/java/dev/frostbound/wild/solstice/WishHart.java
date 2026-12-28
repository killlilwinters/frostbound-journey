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
import net.minecraft.core.particles.ItemParticleOption;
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
 * What somebody has given it is saved with it and falls to the ground if it dies or is struck.
 *
 * <p>It does not run from whoever strikes it, and does not strike back. It looks at them, and its light goes out for a minute.
 */
public class WishHart extends WildAnimal {
    static final Act PICK = Act.still("misc.pick", 56), TAKE = Act.still("misc.take", 44), REFUSE = Act.still("misc.refuse", 28), CLIMB_ON = Act.still("misc.climb_on", 20), CLIMB = Act.looping("misc.climb", 400, true), CLIMB_OFF = Act.still("misc.climb_off", 20),
        CLIMB_EMPTY_ON = Act.still("misc.climb_empty_on", 20), CLIMB_EMPTY = Act.looping("misc.climb_empty", 400, true), CLIMB_EMPTY_OFF = Act.still("misc.climb_empty_off", 20),
        DOWN_ON = Act.still("misc.down_on", 20), DOWN = Act.looping("misc.down", 400, true), DOWN_OFF = Act.still("misc.down_off", 20),
        DOWN_CARRYING_ON = Act.still("misc.down_carrying_on", 20), DOWN_CARRYING = Act.looping("misc.down_carrying", 400, true), DOWN_CARRYING_OFF = Act.still("misc.down_carrying_off", 20), OFFER = Act.still("misc.offer", 64), RECEIVE = Act.still("misc.receive", 64), LAY = Act.still("misc.lay", 52), LOOK = Act.still("misc.look", 48);
    /** What it has between its antlers. */
    static final int NOTHING = 0, FOUND = 1, GIVEN = 2, ANSWER = 3;
    /** Each way it goes sets off with one stride, goes on, and comes to rest with one: the same for the slope, the pace, and how far the body leans. */
    private static final List<Act[]> WALKS = List.of(new Act[] {CLIMB_ON, CLIMB, CLIMB_OFF}, new Act[] {CLIMB_EMPTY_ON, CLIMB_EMPTY, CLIMB_EMPTY_OFF}, new Act[] {DOWN_ON, DOWN, DOWN_OFF}, new Act[] {DOWN_CARRYING_ON, DOWN_CARRYING, DOWN_CARRYING_OFF});
    /** The way up: how steep, how far it goes with one stride (blocks), and how long that takes. {@code STEEP} and {@code LONG} in the generator, which bends the legs so that each hoof stays on its light. */
    static final double SLOPE = Math.tan(Math.toRadians(22)), LONG = 1.8;
    static final int STRIDE = 20;
    /** So many ticks lie between two answers for the same player: three days. */
    static final long PATIENCE = 72_000;
    private static final int DARK = 1200;
    /** For so long after a blow it begins nothing of itself: five minutes. Whoever hands it a letter does not have to wait for that. */
    private static final int LETS_BE = 6000;
    /** So far before it are its antlers when it bows to the ground. */
    private static final double BOWS = 1.6;
    private static final double SEES = 24;
    private static final ResourceKey<LootTable> ANSWERS = ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("gameplay/wish_answer"));
    private static final RawAnimation CARRY = RawAnimation.begin().thenLoop("misc.carry");
    private static final EntityDataAccessor<Integer> LETTER = SynchedEntityData.defineId(WishHart.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DIMMED = SynchedEntityData.defineId(WishHart.class, EntityDataSerializers.BOOLEAN);
    /** In which part of a stride each hoof comes down, where it stands when the hart is over it (along the way and beside it, in blocks), in the order of {@code BEAT} in the generator. On a slope it stands farther up by {@code ACROSS}, for its legs do not stand upright there. */
    private static final double[][] HOOVES = {{0, -0.6, 0.14}, {0.25, 0.31, 0.13}, {0.5, -0.6, -0.14}, {0.75, 0.31, -0.13}};
    private static final double ACROSS = 0.22;

    /** Around which light, where on the ground it begins, and how many half turns it goes up. Down it is as many, and so it always steps off where it has stepped on. */
    record Way(Vec3 foot, double from, int halves) {
        /** So many strides go into it, whole ones: for that it keeps a little farther away from the light than two blocks. */
        int strides() { return Mth.ceil(halves * Math.PI * 2 / LONG); }

        double radius() { return up() / (halves * Math.PI); }

        /** How far it is to the top, along the ground. */
        double up() { return strides() * LONG; }

        double top() { return SLOPE * (up() - LONG / 2); }

        /** How long it takes to get there, or down again. */
        int ticks() { return (strides() + 1) * STRIDE; }

        /** How far it has come after so many of them. */
        double after(double ticks) {
            double k = ticks / STRIDE, left = strides() + 1 - k;
            return k < 1 ? LONG * Math.max(0, k) * Math.max(0, k) / 2 : left > 1 ? LONG * (k - 0.5) : up() - LONG * Math.max(0, left) * Math.max(0, left) / 2;
        }

        /** How steep it is there, from 0 to 1. */
        double steep(double s) {
            double x = s < up() ? s : 2 * up() - s, v = Math.clamp(Math.min(x, up() - x) / (LONG / 2), 0.0, 1.0);
            return v * v * (3 - 2 * v);
        }

        double high(double s) {
            double x = Math.clamp(s < up() ? s : 2 * up() - s, 0.0, up()), half = LONG / 2;
            return x < half ? SLOPE * eased(x / half) : x < up() - half ? SLOPE * (x - half / 2) : top() - SLOPE * eased((up() - x) / half);
        }

        private static double eased(double v) { return LONG / 2 * v * v * v * (1 - v / 2); }

        /** After {@code s} blocks, seen from above: first up, then down. */
        Vec3 at(double s) {
            double a = from + s / radius();
            return foot.add(Math.cos(a) * radius(), high(s), Math.sin(a) * radius());
        }

        Vec3 ahead(double s) {
            double a = from + s / radius();
            return new Vec3(-Math.sin(a), 0, Math.cos(a));
        }
    }

    private ItemStack given = ItemStack.EMPTY;
    private @Nullable UUID wisher;
    private @Nullable Way way;
    private double gone;
    private Vec3 aside = Vec3.ZERO;
    private @Nullable RisenLetter lies;
    private int dark, struckAt = -LETS_BE;
    /** Whether Santa is free. The world knows that; only a test says it itself. */
    @Nullable Boolean free;

    public WishHart(EntityType<? extends WishHart> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() { return createAnimalAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.22).add(Attributes.STEP_HEIGHT, 1); }

    @Override protected Act[] repertoire() { return new Act[] {PICK, TAKE, REFUSE, CLIMB_ON, CLIMB, CLIMB_OFF, CLIMB_EMPTY_ON, CLIMB_EMPTY, CLIMB_EMPTY_OFF, DOWN_ON, DOWN, DOWN_OFF, DOWN_CARRYING_ON, DOWN_CARRYING, DOWN_CARRYING_OFF, OFFER, RECEIVE, LAY, LOOK}; }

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
        return way != null && now != null && (walk(now) >= 0 || now == OFFER || now == RECEIVE);
    }

    /** Which of its {@link #WALKS} this belongs to: the first two lead up. -1: none. */
    private static int walk(Act act) {
        for (int k = 0; k < WALKS.size(); k++) for (Act one : WALKS.get(k)) if (one == act) return k;
        return -1;
    }

    /** A light it can walk around, with nothing in the way as far as its antlers reach, and a place to step on and off. */
    private @Nullable Way plan(ServerLevel level) {
        BlockPos light = SolsticeLife.light(level, blockPosition(), SEES);
        if (light == null) return null;
        BlockPos ground = Footing.near(level, light, 2, 3, 3);
        if (ground == null) return null;
        Vec3 foot = Vec3.atBottomCenterOf(ground);
        int halves = 3;
        while (halves > 0 && !fits(level, new Way(foot, 0, halves))) halves--;
        if (halves == 0) return null;
        Way best = null;
        for (int k = 0; k < 8; k++) {
            Way one = new Way(foot, k * Math.PI / 4, halves);
            BlockPos at = BlockPos.containing(one.at(0).add(0, 0.2, 0));
            if (Footing.stands(level, at, 3) && (best == null || distanceToSqr(one.at(0)) < distanceToSqr(best.at(0)))) best = one;
        }
        return best;
    }

    private boolean fits(ServerLevel level, Way one) {
        double wide = one.radius() + 0.8;
        return level.noCollision(this, new AABB(one.foot.x - wide, one.foot.y + 0.6, one.foot.z - wide, one.foot.x + wide, one.foot.y + one.top() + 3, one.foot.z + wide));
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
            double a = random.nextDouble() * Math.PI * 2, far = there.radius() + 2 + random.nextDouble() * 3;
            BlockPos p = Footing.near(level, BlockPos.containing(there.foot.x + Math.cos(a) * far, there.foot.y + 0.5, there.foot.z + Math.sin(a) * far), 1, 1, 3);
            if (p == null) continue;
            Vec3 at = Vec3.atBottomCenterOf(p), here = position().subtract(at).multiply(1, 0, 1);
            Vec3 before = at.add(here.lengthSqr() < 0.01 ? new Vec3(BOWS, 0, 0) : here.normalize().scale(BOWS));       // it comes up to it and stops where its antlers reach it
            if (!Footing.stands(level, BlockPos.containing(before.add(0, 0.2, 0)), 3) || !goThen(before, at, () -> acts().start(PICK))) continue;
            lies = RisenLetter.lies(level, at, random.nextFloat() * 360);
            level.addFreshEntity(lies);
            return true;
        }
        acts().start(PICK);                                                                                       // then there is one right here
        return true;
    }

    /** It has not got there. Somebody else will find that letter, or the wind. */
    @Override
    protected void letItBe() {
        if (lies != null) lies.discard();
        lies = null;
    }

    /** On its way round the light it needs the light. */
    @Override public boolean goesOn(ServerLevel level, Act act, int gone) { return super.goesOn(level, act, gone) && (!climbs() || SolsticeLife.light(level, BlockPos.containing(way.foot()), 3) != null); }

    @Override
    public void brokenOff(ServerLevel level, Act act) {
        super.brokenOff(level, act);
        lose(level);
    }

    /** What it was to carry up it does not carry up now. A letter from the snow is gone with the wind; what somebody has given it falls to the ground, and they may ask again. An answer it keeps: that is for somebody. */
    private void lose(ServerLevel level) {
        if (letter() != FOUND && letter() != GIVEN) return;
        letter(NOTHING);
        Vec3 at = crown();
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Items.PAPER), at.x, at.y, at.z, 6, 0.2, 0.1, 0.2, 0.03);
        giveBack(level);
        wisher = null;
    }

    private void giveBack(ServerLevel level) {
        if (given.isEmpty()) return;
        spawnAtLocation(level, given);
        given = ItemStack.EMPTY;
        if (wisher != null && level.getServer().getPlayerList().getPlayer(wisher) instanceof ServerPlayer one) one.removeData(SolsticeLife.WISHED);
    }

    private boolean setOut(Way there) {
        Vec3 start = there.at(0);
        return goThen(start, start.add(there.ahead(0)), () -> {
            way = there;
            gone = 0;
            aside = position().subtract(start).multiply(1, 0, 1);
            acts().start(letter() == NOTHING ? CLIMB_EMPTY_ON : CLIMB_ON);
        });
    }

    @Override protected boolean inTheMood() { return !isDim() && tickCount - struckAt >= LETS_BE && super.inTheMood(); }

    /** With a letter on its head it does not wait long before it tries again. */
    @Override protected int urge() { return asked() ? 4 : super.urge(); }

    @Override protected boolean asked() { return letter() == GIVEN || letter() == FOUND; }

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
        int walk = walk(act);
        if (walk >= 0) {
            walk(level, act, walk, t);
            return;
        }
        if (act == OFFER || act == RECEIVE) stay(level, t == (act == RECEIVE && letter() == GIVEN ? 14 : 0));           // those from before go out just then
        Vec3 at = position().add(getForward().multiply(1, 0, 1).normalize().scale(BOWS));
        if (act == PICK && t == 20 && lies != null) lies.comes(at.add(0, 0.25, 0), 6);                               // the last bit it does by itself
        if (act == PICK && t == 26) {
            letItBe();
            letter(FOUND);
            playSound(SolsticeLife.PICK.get(), 1, 1);
            level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y + 0.2, at.z, 10, 0.3, 0.1, 0.3, 0.02);
        } else if (act == TAKE && t == 22) playSound(SolsticeLife.TAKE.get(), 1, 1);
        else if (act == REFUSE && t == 4) playSound(SolsticeLife.REFUSE.get(), 0.9F, 1);
        else if (act == OFFER && t == 24) {
            playSound(SolsticeLife.OFFER.get(), 1.6F, 1);                                                          // its head is laid back, and so the letter is right above it
            level.addFreshEntity(RisenLetter.up(level, position().add(0, 2.3, 0), getYRot()));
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
    private void walk(ServerLevel level, Act act, int walk, int t) {
        if (way == null) {
            acts().stop();
            return;
        }
        Act[] parts = WALKS.get(walk);
        boolean up = walk < 2;
        int before = act == parts[0] ? 0 : act == parts[1] ? STRIDE : way.ticks() - STRIDE, now = before + t;
        double from = up ? 0 : way.up();
        gone = from + way.after(now + 1);
        double off = up && now < STRIDE ? 1 - Mth.smoothstep((now + 1.0F) / STRIDE) : 0;                               // it never stands quite where the way begins
        Vec3 next = way.at(gone).add(aside.scale(off)).subtract(position());
        if (next.lengthSqr() > 1) {                                                                               // somebody has pushed it off, or built something here
            acts().stop();
            return;
        }
        setDeltaMovement(next);
        face(way.ahead(gone));
        resetFallDistance();
        for (double[] hoof : HOOVES) if (t % STRIDE == (int) (hoof[0] * STRIDE) && now > 0) {
            double over = from + (now > way.ticks() - STRIDE / 2 ? way.up() : way.after(now + STRIDE / 4.0));
            tread(level, over + hoof[1] + (up ? ACROSS : -ACROSS) * way.steep(over), hoof[2], 18);
        }
        if (act == parts[1] && now + 1 == way.ticks() - STRIDE) acts().start(parts[2]);
    }

    private void tread(ServerLevel level, double s, double beside, int life) {
        if (way == null || way.high(s) < 0.12) return;                                                            // there is snow there
        Vec3 ahead = way.ahead(s), at = way.at(s).add(ahead.z * beside, 0, -ahead.x * beside);
        level.addFreshEntity(new LightTread(level, at, (float) (Mth.atan2(ahead.z, ahead.x) * Mth.RAD_TO_DEG) - 90, life));
        if (life < 30) level.playSound(null, at.x, at.y, at.z, SolsticeLife.TREAD.get(), getSoundSource(), 0.7F, 0.9F + (float) (way.high(s) * 0.05));
    }

    /** At the top it stands on four of them, until it has lifted the last hoof from them. */
    private void stay(ServerLevel level, boolean lights) {
        if (way == null) return;
        setDeltaMovement(way.at(gone).subtract(position()));
        resetFallDistance();
        if (!lights) return;
        for (double[] hoof : HOOVES) {
            Vec3 ahead = way.ahead(way.up()), at = way.at(way.up()).add(ahead.scale(hoof[1])).add(ahead.z * hoof[2], 0, -ahead.x * hoof[2]);
            level.addFreshEntity(new LightTread(level, at, (float) (Mth.atan2(ahead.z, ahead.x) * Mth.RAD_TO_DEG) - 90, 82));
        }
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == PICK || act == TAKE) {
            Way there = plan(level);
            if (there != null) setOut(there);
        } else if (act == OFFER) acts().start(letter() == GIVEN ? RECEIVE : DOWN_ON);
        else if (act == RECEIVE) acts().start(DOWN_CARRYING_ON);
        int walk = walk(act);
        if (walk < 0) return;
        Act[] parts = WALKS.get(walk);
        if (act == parts[0]) acts().start(parts[1]);
        else if (act == parts[2] && walk < 2) acts().start(letter() == NOTHING ? RECEIVE : OFFER);
        else if (act == parts[2]) {
            way = null;
            setDeltaMovement(Vec3.ZERO);
        }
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
        if (!hurt || !isAlive()) return hurt;
        letItBe();
        lose(level);
        struckAt = tickCount;
        if (!(source.getEntity() instanceof LivingEntity)) return true;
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
        giveBack(level);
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
