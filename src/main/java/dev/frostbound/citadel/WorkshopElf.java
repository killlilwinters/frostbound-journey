package dev.frostbound.citadel;

import com.mojang.serialization.Codec;
import dev.frostbound.Frostbound;
import dev.frostbound.core.FrostboundServerEvents;
import dev.frostbound.entity.mob.LegionMob;
import dev.frostbound.registry.ModItems;
import dev.frostbound.works.WorksKeeper;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.TradeSet;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * One of Santa's toymakers. While the king holds the Citadel they hide in their cottages and side rooms, share a biscuit
 * and whisper what they have seen of him. Once Santa is free they trade in everything the clouds have to offer.
 */
public class WorkshopElf extends WorkshopFolk {
    public static final int COATS = 3;
    private static final Codec<Map<UUID, Long>> TREATED = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.LONG);
    private static final int WHISPERS = 11, CHEERS = 6;
    private static final EntityDataAccessor<Byte> COAT = SynchedEntityData.defineId(WorkshopElf.class, EntityDataSerializers.BYTE);
    private static final List<Supplier<? extends Item>> TREATS = List.of(ModItems.GINGERBREAD_COOKIE, ModItems.PEPPERMINT_BARK, ModItems.HOT_COCOA_MUG);

    /** Who has had a treat from this one, and on which day. */
    private final Map<UUID, Long> treated = new HashMap<>();
    private int lastLine = -1, asked;

    public WorkshopElf(EntityType<? extends WorkshopElf> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.5);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, LegionMob.class, 8.0F, 0.6, 0.7));
        goalSelector.addGoal(1, new PanicGoal(this, 0.7));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.45));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.4, 0.0005F));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(COAT, (byte) 0);
    }

    /** Which of the coats this one wears. */
    public int coat() { return Math.floorMod(entityData.get(COAT), COATS + 1); }

    /** The forewoman of the night shift has a coat of her own. */
    private boolean nettie() { return coat() == COATS; }

    /** Makes this one Nettie Nougat, who has kept the ovens of the Confectionery Works warm since everything stopped. */
    public void beNettie() {
        entityData.set(COAT, (byte) COATS);
        setCustomName(Component.translatable("entity.frostbound.nettie_nougat"));
        setPersistenceRequired();
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        entityData.set(COAT, (byte) getRandom().nextInt(COATS));
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    @Override
    public void tick() {
        super.tick();
        // They keep to the place where they were found; the clouds have edges.
        if (tickCount == 5 && !level().isClientSide() && !hasHome()) setHomeTo(blockPosition(), 7);
    }

    @Override
    protected @Nullable InteractionResult answer(ServerLevel level, ServerPlayer player) {
        long today = FrostboundServerEvents.currentDay(level.getServer());
        boolean free = freed(level);
        if (treated.getOrDefault(player.getUUID(), -1L) != today) {
            treated.values().removeIf(day -> day != today);
            treated.put(player.getUUID(), today);
            triggerAnim("action", "wave");
            ItemStack treat = new ItemStack(TREATS.get(getRandom().nextInt(TREATS.size())).get());
            say(player, free ? "frostbound.elf.treat.free" : "frostbound.elf.treat", treat.getHoverName());
            player.getInventory().placeItemBackInInventory(treat, net.minecraft.util.Prediction.SERVER_ONLY);
            level.playSound(null, blockPosition(), SoundEvents.ITEM_PICKUP, getSoundSource(), 0.6F, 1.2F);
            return InteractionResult.SUCCESS_SERVER;
        }
        if (nettie()) {
            say(player, "frostbound.nettie." + WorksKeeper.nettie(level, player, asked++));
            return InteractionResult.SUCCESS_SERVER;
        }
        if (free) {
            if (getRandom().nextInt(3) == 0) say(player, "frostbound.elf.cheer." + getRandom().nextInt(CHEERS));
            return null;
        }
        lastLine = lastLine < 0 ? getRandom().nextInt(WHISPERS) : (lastLine + 1) % WHISPERS;
        say(player, "frostbound.elf.whisper." + lastLine);
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    protected void updateTrades(ServerLevel level) {
        addOffersFromTradeSet(level, getOffers(), ResourceKey.<TradeSet>create(Registries.TRADE_SET, Frostbound.id("workshop_elf/goods")));
    }

    @Override public boolean canFreeze() { return false; }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putByte("Coat", (byte) coat());
        output.store("Treated", TREATED, treated);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(COAT, input.getByteOr("Coat", (byte) 0));
        treated.clear();
        input.read("Treated", TREATED).ifPresent(treated::putAll);
    }

    @Override protected String[] gestures() { return new String[]{"wave"}; }
}
