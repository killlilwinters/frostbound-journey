package dev.frostbound.wild.tundra;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.frostbound.Frostbound;
import java.util.List;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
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

/** What a {@link ParcelGoose} lays. It is wrapped, the bow is a little crooked, and once a day there is something in it. A hand or a blow opens it. */
public class GooseParcel extends Entity implements GeoEntity {
    /** The papers, as in the names of the skins. */
    static final List<String> WRAPS = List.of("green", "plum", "rust");
    private static final EntityDataAccessor<Integer> WRAP = SynchedEntityData.defineId(GooseParcel.class, EntityDataSerializers.INT), STATE = SynchedEntityData.defineId(GooseParcel.class, EntityDataSerializers.INT);
    static final int LIES = 0, NEW = 1, TUGGED = 2, SPOILED = 3, OPENING = 4;
    private static final List<RawAnimation> LOOKS = List.of(RawAnimation.begin().thenLoop("misc.idle"), RawAnimation.begin().thenPlay("misc.land").thenLoop("misc.idle"), RawAnimation.begin().thenPlayAndHold("misc.tug"),
        RawAnimation.begin().thenLoop("misc.spoiled"), RawAnimation.begin().thenPlayAndHold("misc.open"));
    private static final ResourceKey<LootTable> CONTENTS = ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("goose_parcel"));
    /** As long as a thing somebody has dropped; and how long the lid takes. */
    private static final int STAYS = 6000, LID = 6, GONE = 12;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private int age, opening;
    private boolean full;

    public GooseParcel(EntityType<? extends GooseParcel> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(WRAP, 0);
        data.define(STATE, LIES);
    }

    void fill(int wrap, boolean full) {
        entityData.set(WRAP, wrap);
        this.full = full;
    }

    public int wrap() { return Math.floorMod(entityData.get(WRAP), WRAPS.size()); }

    boolean isFull() { return full; }

    int state() { return entityData.get(STATE); }

    void state(int state) { if (state() != OPENING) entityData.set(STATE, state); }

    /** Nobody has begun to open it. */
    boolean isWhole() { return !isRemoved() && state() != OPENING; }

    // ------------------------------------------------------------------------- it lies there
    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (!onGround()) {
            setDeltaMovement(getDeltaMovement().multiply(0.9, 0.98, 0.9).add(0, -0.04, 0));
            move(MoverType.SELF, getDeltaMovement());
        } else if (tickCount % 10 == 0) move(MoverType.SELF, new Vec3(0, -0.04, 0));                               // is the ground still there?
        if (state() == OPENING) {
            if (++opening == LID) unpack(level);
            if (opening >= GONE) discard();
        } else if (++age > STAYS || getY() < level.getMinY() - 16) discard();
    }

    // ------------------------------------------------------------------------- until somebody comes
    @Override public boolean isPickable() { return !isRemoved(); }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (player.isSpectator() || !isWhole()) return InteractionResult.PASS;
        if (!level().isClientSide()) open();
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!isWhole() || source.getEntity() == null) return false;
        open();
        return true;
    }

    void open() {
        entityData.set(STATE, OPENING);
        playSound(TundraLife.UNWRAP.get(), 0.9F, 0.95F + random.nextFloat() * 0.1F);
    }

    private void unpack(ServerLevel level) {
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Items.PAPER), getX(), getY() + 0.35, getZ(), 10, 0.15, 0.1, 0.15, 0.06);
        if (!full) {
            if (random.nextBoolean()) spawnAtLocation(level, new ItemStack(Items.PAPER), 0.3F);
            return;
        }
        full = false;
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, position()).withParameter(LootContextParams.THIS_ENTITY, this).create(LootContextParamSets.GIFT);
        for (ItemStack stack : level.getServer().reloadableRegistries().getLootTable(CONTENTS).getRandomItems(params)) spawnAtLocation(level, stack, 0.3F);
    }

    /** One that is saved half open is shut again when it comes back: its contents are not lost. */
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        fill(input.getIntOr("wrap", 0), input.getBooleanOr("full", false));
        entityData.set(STATE, input.getBooleanOr("spoiled", false) ? SPOILED : LIES);
        age = input.getIntOr("age", 0);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("wrap", wrap());
        output.putBoolean("full", full);
        output.putBoolean("spoiled", state() == SPOILED || state() == TUGGED);
        output.putInt("age", age);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<GooseParcel>("parcel", 0, test -> test.setAndContinue(LOOKS.get(Math.clamp(state(), 0, OPENING)))));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}
