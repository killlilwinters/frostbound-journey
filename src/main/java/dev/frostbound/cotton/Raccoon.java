package dev.frostbound.cotton;

import dev.frostbound.core.FrostboundCommands;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.frostbound.Frostbound;
import dev.frostbound.citadel.Advances;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.registry.ModItems;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * It washes everything it eats, cotton candy too. Whatever of it lies about or is held out to it, it takes; and if there is water near it may well carry it down to the bank, sit up and wash it with both paws.
 * Then it is gone. It feels about for it in the water, it looks at its paws, and the next time it does the same again. Whoever feeds it rips by hand a few times has a friend, and a friend brings things that shine.
 */
public class Raccoon extends Animal implements GeoEntity {
    /** What it is doing with its paws, and how long each of these takes. */
    public enum Act {
        NONE(0), WASH(64), SEARCH(56), LOOK(56), EAT(36);

        final int ticks;
        Act(int ticks) { this.ticks = ticks; }
    }

    private static final EntityDataAccessor<Integer> CARRIED = SynchedEntityData.defineId(Raccoon.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(Raccoon.class, EntityDataSerializers.INT);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("misc.idle"), BEG = RawAnimation.begin().thenLoop("misc.beg"), WASH = RawAnimation.begin().thenPlayAndHold("misc.wash"),
        SEARCH = RawAnimation.begin().thenPlayAndHold("misc.search"), LOOK = RawAnimation.begin().thenPlayAndHold("misc.look");
    static final ResourceKey<LootTable> TREASURE = ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("gameplay/raccoon_treasure"));
    /** How often it gets as far as the water, when there is any. */
    static final double CLEANLY = 0.65;
    static final float FINDERS = 0.25F;
    static final int FRIENDS = 3, REACH = 18;
    private static final int DAY = 24000;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final Map<UUID, Integer> fedBy = new HashMap<>();
    /** Null while it has not made up its mind, or means to eat. */
    private @Nullable BlockPos water;
    private int actLeft, eyesOff, nextGift = DAY / 2;

    public Raccoon(EntityType<? extends Raccoon> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createAnimalAttributes().add(Attributes.MAX_HEALTH, 12).add(Attributes.MOVEMENT_SPEED, 0.26).add(Attributes.STEP_HEIGHT, 1.0).add(Attributes.SAFE_FALL_DISTANCE, 5);
    }

    static boolean maySettle(EntityType<Raccoon> type, LevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        BlockState ground = level.getBlockState(pos.below());
        return ground.is(BlockTags.DIRT) || ground.is(BlockTags.ANIMALS_SPAWNABLE_ON) || ground.is(BlockTags.SNOW);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(CARRIED, 0);
        data.define(ACT, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.5));
        goalSelector.addGoal(2, new Errand());
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new Present());
        goalSelector.addGoal(5, new TemptGoal(this, 1.15, Raccoon::treat, false));
        goalSelector.addGoal(6, new AvoidEntityGoal<>(this, Player.class, 7, 1.1, 1.4, who -> who instanceof Player p && !p.isSpectator() && !p.isSteppingCarefully() && !knows(p) && !treat(p.getMainHandItem()) && !treat(p.getOffhandItem())));
        goalSelector.addGoal(7, new Snatch());
        goalSelector.addGoal(8, new FollowParentGoal(this, 1.15));
        goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    private static boolean treat(ItemStack stack) { return stack.is(Cotton.TREATS) || Cotton.flavor(stack) != null; }

    // ------------------------------------------------------------------------- what it has got hold of
    public @Nullable Flavor carried() {
        int k = entityData.get(CARRIED);
        return k == 0 ? null : Flavor.values()[Math.clamp(k - 1, 0, 2)];
    }

    void carry(@Nullable Flavor flavor) { entityData.set(CARRIED, flavor == null ? 0 : flavor.ordinal() + 1); }

    public Act act() { return Act.values()[Math.clamp(entityData.get(ACT), 0, Act.values().length - 1)]; }

    private void act(Act act) {
        entityData.set(ACT, act.ordinal());
        actLeft = act.ticks;
    }

    // ------------------------------------------------------------------------- what it has found
    /** One in four has something in its mouth that shines, as foxes have. Now and then somebody else would call it treasure too. */
    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        if (random.nextFloat() >= FINDERS) return;
        Item[] finds = {Items.GOLDEN_APPLE, Items.GOLDEN_APPLE, Items.GOLDEN_APPLE, Items.EMERALD, Items.EMERALD, Items.EMERALD, Items.AMETHYST_SHARD, Items.AMETHYST_SHARD, Items.AMETHYST_SHARD, Items.GOLD_INGOT, Items.GOLD_INGOT,
            Items.RABBIT_FOOT, Items.NAME_TAG, Items.DIAMOND, ModItems.GOLD_SOLSTICE_SHARD.get(), ModItems.RUBY_SOLSTICE_SHARD.get(), Items.GLASS_BOTTLE, Items.GLASS_BOTTLE, Items.CLOCK, Items.SPYGLASS};
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(finds[random.nextInt(finds.length)]));
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        SpawnGroupData all = super.finalizeSpawn(level, difficulty, reason, group);
        if (!isBaby() && getMainHandItem().isEmpty()) populateDefaultEquipmentSlots(level.getRandom(), difficulty);
        return all;
    }

    /** It has only one mouth. For something sweet it lets go of whatever is in it, and whoever offered the sweet may keep that. */
    private void letGo(@Nullable Entity whom) {
        ItemStack find = getMainHandItem();
        if (find.isEmpty() || !(level() instanceof ServerLevel)) return;
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        BehaviorUtils.throwItem(this, find, whom == null ? position().add(getLookAngle()) : whom.position());
        if (whom instanceof ServerPlayer one) Advances.grant(List.of(one), "fair_trade");
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
        super.dropCustomDeathLoot(level, source, killedByPlayer);
        Flavor sweet = carried();
        if (sweet == null) return;
        carry(null);
        spawnAtLocation(level, new ItemStack(Cotton.CANDY.get(sweet)));
    }

    /** Takes it, and decides what to do with it: down to the water, or straight into the mouth. */
    void take(Flavor flavor, boolean wash) {
        letGo(null);
        carry(flavor);
        water = wash ? shore() : null;
        playSound(SoundEvents.FOX_SNIFF, 0.8F, 1.5F);
    }

    /** For whoever wants to see it: the nearest one gets a piece, and washes it if there is anywhere to wash it. */
    public static Component supper(ServerLevel level, Vec3 near) {
        Raccoon one = level.getEntitiesOfClass(Raccoon.class, AABB.ofSize(near, 48, 24, 48), r -> !r.isBaby() && r.carried() == null && r.act() == Act.NONE).stream().min(java.util.Comparator.comparingDouble(r -> r.distanceToSqr(near))).orElse(null);
        if (one == null) return FrostboundCommands.text("supper.none");
        one.take(Flavor.values()[level.getRandom().nextInt(3)], true);
        return one.water == null ? FrostboundCommands.text("supper.dry") : FrostboundCommands.text("supper.start", one.water.toShortString());
    }

    /** The nearest water with a dry place beside it, or null. */
    @Nullable BlockPos shore() {
        for (BlockPos p : BlockPos.withinBoxByManhattanDistance(blockPosition(), REACH, 6, REACH)) {
            if (CottonCandyBlock.wet(level().getFluidState(p)) && level().getBlockState(p.above()).isAir() && bank(p) != null) return p.immutable();
        }
        return null;
    }

    /** Where it can sit beside this water. */
    private @Nullable BlockPos bank(BlockPos p) {
        BlockPos best = null;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos ground = p.relative(d);
            if (!level().getBlockState(ground).isFaceSturdy(level(), ground, Direction.UP) || !level().getBlockState(ground.above()).getCollisionShape(level(), ground.above()).isEmpty()) continue;
            if (best == null || ground.distSqr(blockPosition()) < best.distSqr(blockPosition())) best = ground.above();
        }
        return best;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        boolean rip = isFood(held);
        Flavor flavor = rip ? null : Cotton.flavor(held);
        if (!rip && flavor == null) return super.mobInteract(player, hand);
        if (carried() != null || act() != Act.NONE) return InteractionResult.CONSUME;                                                      // its paws are full
        if (flavor != null && !isBaby()) {
            if (level() instanceof ServerLevel) {
                usePlayerItem(player, hand, held);
                letGo(player);
                take(flavor, random.nextDouble() < CLEANLY);
            }
            return InteractionResult.SUCCESS;
        }
        if (level() instanceof ServerLevel level) befriend(level, player);
        InteractionResult result = rip ? super.mobInteract(player, hand) : InteractionResult.PASS;
        if (result.consumesAction() && result != InteractionResult.CONSUME) return result;
        if (!level().isClientSide()) {                                                                                                     // it is in no mood for love, but never too full
            usePlayerItem(player, hand, held);
            heal(2);
            playEatingSound();
        }
        return InteractionResult.SUCCESS;
    }

    @Override protected void playEatingSound() { playSound(SoundEvents.FOX_EAT, 0.8F, 1.3F); }

    @Override public boolean isFood(ItemStack stack) { return stack.is(Cotton.TREATS); }

    // ------------------------------------------------------------------------- friends
    public boolean knows(Player player) { return fedBy.getOrDefault(player.getUUID(), 0) >= FRIENDS; }

    private void befriend(ServerLevel level, Player player) {
        letGo(player);
        int times = fedBy.merge(player.getUUID(), 1, Integer::sum);
        level.sendParticles(times >= FRIENDS ? ParticleTypes.HEART : ParticleTypes.HAPPY_VILLAGER, getX(), getY(1.1), getZ(), times >= FRIENDS ? 4 : 5, 0.25, 0.2, 0.25, 0);
        if (times != FRIENDS) return;
        setPersistenceRequired();
        nextGift = DAY / 8;
        if (player instanceof ServerPlayer one) Advances.grant(List.of(one), "raccoon_friend");
    }

    // ------------------------------------------------------------------------- from tick to tick
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (eyesOff > 0) eyesOff--;
        if (nextGift > 0) nextGift--;
        Act act = act();
        if (act == Act.NONE) return;
        int gone = act.ticks - actLeft;
        switch (act) {
            case WASH -> wash(level, gone);
            case SEARCH -> {
                if (gone % 14 == 4) splash(level, 0.35F);
            }
            case LOOK -> {
                if (gone == 6) playSound(MobSounds.RACCOON_SAD.get(), 0.8F, 1.0F);
            }
            case EAT -> {
                if (gone % 5 == 2 && carried() != null) {
                    Vec3 mouth = getEyePosition().add(getLookAngle().scale(0.35)).add(0, -0.15, 0);
                    level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Cotton.CANDY.get(carried()).get().asItem()), mouth.x, mouth.y, mouth.z, 4, 0.08, 0.06, 0.08, 0.02);
                    playEatingSound();
                }
            }
            default -> {}
        }
        if (--actLeft > 0) return;
        switch (act) {
            case WASH -> act(Act.SEARCH);
            case SEARCH -> act(Act.LOOK);
            case EAT -> {
                carry(null);
                heal(4);
                rest();
            }
            default -> rest();
        }
    }

    private void rest() {
        act(Act.NONE);
        water = null;
        eyesOff = 200 + random.nextInt(300);                                                                                               // and then it has forgotten all about it
    }

    private void splash(ServerLevel level, float loud) {
        if (water == null) return;
        Vec3 at = Vec3.atCenterOf(water).add(position().subtract(Vec3.atCenterOf(water)).multiply(0.35, 0, 0.35));
        level.sendParticles(CottonCandyBlock.drops(level.getFluidState(water)), at.x, water.getY() + 0.95, at.z, 4, 0.14, 0.02, 0.14, 0.04);
        level.playSound(null, water, SoundEvents.PLAYER_SWIM, getSoundSource(), loud * 0.5F, 1.7F + random.nextFloat() * 0.3F);
    }

    private void wash(ServerLevel level, int gone) {
        if (water == null) return;
        if (gone % 8 == 0) splash(level, 0.6F);
        Flavor flavor = carried();
        if (flavor == null) return;
        Vec3 at = Vec3.atCenterOf(water).add(position().subtract(Vec3.atCenterOf(water)).multiply(0.3, 0, 0.3));
        if (gone % 3 == 0) level.sendParticles(new DustParticleOptions(flavor.rgb, 0.8F + gone * 0.008F), at.x, water.getY() + 0.95, at.z, 1 + gone / 14, 0.1 + gone * 0.006, 0.01, 0.1 + gone * 0.006, 0);        // more and more of it is in the water
        if (gone < 52) return;
        carry(null);
        CottonCandyBlock.fizz(level, at.x, water.getY() + 0.95, at.z, 0.5, flavor, 18);
        for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < 16 * 16 && !one.isSpectator()) Advances.grant(List.of(one), "please_do_not_wash");
    }

    /** Carries it to the bank, or sits down with it where it is. */
    private final class Errand extends Goal {
        private int patience;

        Errand() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP)); }

        @Override public boolean canUse() { return carried() != null || act() != Act.NONE; }
        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void start() {
            patience = 260;
            getNavigation().stop();
        }

        @Override
        public void stop() {
            if (carried() == null || act() == Act.NONE) return;                                                                            // somebody frightened it in the middle of it
            act(Act.NONE);
        }

        @Override
        public void tick() {
            if (act() != Act.NONE) {
                if (water != null && act() != Act.LOOK) getLookControl().setLookAt(Vec3.atCenterOf(water));
                else if (act() == Act.LOOK && level().getNearestPlayer(Raccoon.this, 10) instanceof Player witness && actLeft < 16) getLookControl().setLookAt(witness);
                return;
            }
            BlockPos seat = water == null || !CottonCandyBlock.wet(level().getFluidState(water)) ? null : bank(water);
            if (seat == null || --patience <= 0) {
                water = null;
                getNavigation().stop();
                if (onGround() || isInWater()) act(Act.EAT);
                return;
            }
            Vec3 to = Vec3.atBottomCenterOf(seat);
            if (position().distanceToSqr(to) < 0.5 && Math.abs(getY() - to.y) < 0.6) {
                getNavigation().stop();
                Vec3 face = Vec3.atCenterOf(water).subtract(position());
                float yaw = (float) Math.toDegrees(Math.atan2(face.z, face.x)) - 90;
                setYRot(yaw);
                yBodyRot = yHeadRot = yaw;
                act(Act.WASH);
            } else if (getNavigation().isDone() || patience % 40 == 0) {
                if (!getNavigation().moveTo(to.x, to.y, to.z, 0, 1.15) && position().distanceToSqr(to) < 2.6) getMoveControl().setWantedPosition(to.x, to.y, to.z, 1.0);
            } else if (position().distanceToSqr(to) < 2) getMoveControl().setWantedPosition(to.x, to.y, to.z, 1.0);
        }
    }

    /** Goes for whatever sweet lies on the ground. */
    private final class Snatch extends Goal {
        private @Nullable ItemEntity prize;

        Snatch() { setFlags(EnumSet.of(Flag.MOVE)); }

        @Override
        public boolean canUse() {
            if (eyesOff > 0 || isBaby() || carried() != null || random.nextInt(reducedTickDelay(8)) != 0) return false;
            prize = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(12, 5, 12), i -> treat(i.getItem()) && !i.hasPickUpDelay() && !i.isInWater()).stream()
                .min(java.util.Comparator.comparingDouble(i -> i.distanceToSqr(Raccoon.this))).orElse(null);
            return prize != null && getNavigation().moveTo(prize, 1.2);
        }

        @Override public boolean canContinueToUse() { return prize != null && prize.isAlive() && carried() == null && !getNavigation().isDone() || prize != null && prize.isAlive() && distanceToSqr(prize) < 2.5; }

        @Override public void stop() { prize = null; }

        @Override
        public void tick() {
            if (prize == null) return;
            getLookControl().setLookAt(prize);
            if (distanceToSqr(prize) > 1.9) return;
            Flavor flavor = Cotton.flavor(prize.getItem());
            letGo(prize.getOwner());
            ItemStack rest = prize.getItem().copy();
            rest.shrink(1);
            if (rest.isEmpty()) prize.discard();
            else prize.setItem(rest);
            prize = null;
            take(flavor == null ? Flavor.PINK : flavor, random.nextDouble() < CLEANLY);
        }
    }

    /** Now and then it has found something, and knows who would like it. */
    private final class Present extends Goal {
        private @Nullable Player friend;

        Present() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override
        public boolean canUse() {
            if (nextGift > 0 || isBaby() || random.nextInt(reducedTickDelay(40)) != 0) return false;
            friend = level().getNearestPlayer(getX(), getY(), getZ(), 14, p -> p instanceof Player one && !one.isSpectator() && knows(one));
            return friend != null;
        }

        /** One can see from afar that it is bringing something. */
        @Override
        public void start() {
            if (!(level() instanceof ServerLevel level) || !getMainHandItem().isEmpty()) return;
            dropFromGiftLootTable(level, TREASURE, (l, stack) -> {
                if (getMainHandItem().isEmpty()) setItemSlot(EquipmentSlot.MAINHAND, stack);
            });
        }

        @Override public boolean canContinueToUse() { return friend != null && friend.isAlive() && nextGift <= 0 && distanceToSqr(friend) < 400; }

        @Override
        public void tick() {
            if (friend == null || level().isClientSide()) return;
            getLookControl().setLookAt(friend);
            if (distanceToSqr(friend) > 5) {
                getNavigation().moveTo(friend, 1.2);
                return;
            }
            BehaviorUtils.throwItem(Raccoon.this, getMainHandItem(), friend.position());
            setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            playSound(MobSounds.voice(Raccoon.this, "ambient"), 1, 1.2F);
            nextGift = DAY + random.nextInt(DAY * 2);
            friend = null;
        }
    }

    // ------------------------------------------------------------------------- the rest of it
    @Override public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) { return Cotton.RACCOON.get().create(level, EntitySpawnReason.BREEDING); }

    @Override public boolean isPushable() { return act() == Act.NONE && super.isPushable(); }

    @Override protected @Nullable SoundEvent getAmbientSound() { return act() == Act.NONE ? MobSounds.voice(this, "ambient") : null; }

    @Override protected SoundEvent getHurtSound(DamageSource source) { return MobSounds.voice(this, "hurt"); }

    @Override protected SoundEvent getDeathSound() { return MobSounds.voice(this, "death"); }

    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(SoundEvents.WOLF_STEP, 0.1F, 1.3F); }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("carried", entityData.get(CARRIED));
        output.putInt("next_gift", nextGift);
        ValueOutput.ValueOutputList friends = output.childrenList("fed_by");
        fedBy.forEach((who, times) -> {
            ValueOutput one = friends.addChild();
            one.store("who", UUIDUtil.CODEC, who);
            one.putInt("times", times);
        });
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(CARRIED, input.getIntOr("carried", 0));
        nextGift = input.getIntOr("next_gift", DAY / 2);
        fedBy.clear();
        for (ValueInput one : input.childrenListOrEmpty("fed_by")) {
            Optional<UUID> who = one.read("who", UUIDUtil.CODEC);
            who.ifPresent(id -> fedBy.put(id, one.getIntOr("times", 1)));
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<Raccoon>("paws", 4, test -> test.setAndContinue(switch (act()) {
            case WASH -> WASH;
            case SEARCH -> SEARCH;
            case LOOK -> LOOK;
            case EAT -> BEG;
            case NONE -> IDLE;
        })));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}
