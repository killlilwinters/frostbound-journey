package dev.frostbound.citadel;

import com.geckolib.animation.RawAnimation;
import dev.frostbound.Frostbound;
import dev.frostbound.castle.SantaCitadel;
import dev.frostbound.entity.MobItems;
import dev.frostbound.registry.ModAttachments;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.TradeSet;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Santa Claus. Nothing can hurt him. Until the Frost King falls he waits in the ice around his throne; afterwards he walks
 * the Great Hall, thanks everyone who fought for him, greets guests by name, has an eye for hats and keeps a royal shop.
 */
public class SantaClaus extends WorkshopFolk {
    static final TagKey<Item> FESTIVE_HATS = TagKey.create(Registries.ITEM, Frostbound.id("festive_hats"));
    private static final EntityDataAccessor<Boolean> FREE = SynchedEntityData.defineId(SantaClaus.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation CAPTIVE = RawAnimation.begin().thenLoop("misc.captive");
    private static final int GREETINGS = 9, PLEAS = 5;
    private static final String[] SHOP = {"machines", "hats", "fireworks", "gear", "crystals"};

    /** Fighters he has not thanked yet. They get their due whenever they come to see him. */
    private final Set<UUID> owed = new HashSet<>();
    private final Map<UUID, Integer> greeted = new HashMap<>();
    private int nextThanks;

    public SantaClaus(EntityType<? extends SantaClaus> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 100.0).add(Attributes.MOVEMENT_SPEED, 0.5)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(FREE, false);
    }

    public boolean isFree() { return entityData.get(FREE); }

    /** They have earned his thanks. He can give them only when he is free. */
    void owe(Set<UUID> fighters) { owed.addAll(fighters); }

    /** The ice is gone. He comes down the stairs to the people who broke it. */
    void release(Arena arena, Set<UUID> fighters) {
        owe(fighters);
        if (isFree()) return;
        entityData.set(FREE, true);
        BlockPos hall = arena.at(SantaCitadel.KING).north(3);
        walkAbout(hall);
        getNavigation().moveTo(hall.getX() + 0.5, hall.getY(), hall.getZ() + 0.5, 0.55);
        nextThanks = tickCount + 60;
        playSound(CitadelSounds.SANTA_LAUGHS.get(), 3.0F, 1.0F);
    }

    private void walkAbout(BlockPos hall) {
        setHomeTo(hall, 14);
        goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 0.45));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.4));
    }

    // ------------------------------------------------------------------------------------------------------- manners
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (tickCount % 10 != 0 || isTrading()) return;
        for (ServerPlayer player : level.getPlayers(p -> p.isAlive() && !p.isSpectator() && distanceToSqr(p) < 100.0 && hasLineOfSight(p))) {
            if (isFree() && owed.contains(player.getUUID())) {
                if (tickCount >= nextThanks) { thank(level, player); return; }
            } else if (tickCount >= greeted.getOrDefault(player.getUUID(), 0)) {
                greet(player);
                return;
            }
        }
    }

    private void greet(ServerPlayer player) {
        greeted.put(player.getUUID(), tickCount + 6000);
        getLookControl().setLookAt(player);
        if (!isFree()) {
            say(player, "frostbound.santa.plea." + getRandom().nextInt(PLEAS), player.getDisplayName());
            return;
        }
        triggerAnim("action", "wave");
        ItemStack hat = player.getItemBySlot(EquipmentSlot.HEAD);
        if (hat.is(FESTIVE_HATS)) {
            var id = BuiltInRegistries.ITEM.getKey(hat.getItem());
            boolean known = id.getNamespace().equals(Frostbound.MODID);
            say(player, known ? "frostbound.santa.hat." + id.getPath() : "frostbound.santa.hat", player.getDisplayName(), hat.getHoverName());
            playSound(CitadelSounds.SANTA_LAUGHS.get(), 1.5F, 1.0F);
        } else {
            say(player, "frostbound.santa.greeting." + getRandom().nextInt(GREETINGS), player.getDisplayName());
        }
    }

    /** The scepter, the blueprint and a first heart to try it with, and his blessing for good. */
    private void thank(ServerLevel level, ServerPlayer player) {
        owed.remove(player.getUUID());
        greeted.put(player.getUUID(), tickCount + 6000);
        nextThanks = tickCount + 50;
        lookAt(player, 360.0F, 60.0F);
        triggerAnim("action", "give");
        say(player, "frostbound.santa.thanks", player.getDisplayName());
        playSound(CitadelSounds.SANTA_LAUGHS.get(), 2.0F, 1.0F);
        for (Item gift : List.of(CitadelModule.SCEPTER.get(), MobItems.CLOCKWORK_HEART_BLUEPRINT.get(), MobItems.CLOCKWORK_HEART.get())) {
            ItemEntity drop = new ItemEntity(level, getX(), getEyeY() - 0.4, getZ(), new ItemStack(gift));
            Vec3 way = player.position().subtract(position());
            drop.setDeltaMovement(way.normalize().scale(0.28).add(0.0, 0.25, 0.0));
            drop.setTarget(player.getUUID());
            drop.setUnlimitedLifetime();
            drop.setPermanentlyInvulnerable(true);
            level.addFreshEntity(drop);
        }
        player.setData(ModAttachments.BLESSED, true);
        Aftermath.bless(player);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY(0.6), player.getZ(), 20, 0.5, 0.7, 0.5, 0.0);
        level.playSound(null, player.blockPosition(), CitadelSounds.CHIMES.get(), getSoundSource(), 1.5F, 1.2F);
        Advances.grant(List.of(player), "santas_thanks");
    }

    @Override
    protected @Nullable InteractionResult answer(ServerLevel level, ServerPlayer player) {
        if (isFree()) return null;
        say(player, "frostbound.santa.plea." + getRandom().nextInt(PLEAS), player.getDisplayName());
        return InteractionResult.CONSUME;
    }

    @Override
    protected void updateTrades(ServerLevel level) {
        for (String shelf : SHOP) {
            addOffersFromTradeSet(level, getOffers(), ResourceKey.<TradeSet>create(Registries.TRADE_SET, Frostbound.id("santa_claus/" + shelf)));
        }
    }

    // -------------------------------------------------------------------------------------------------- indestructible
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurtServer(level, source, damage);
    }

    @Override public boolean canFreeze() { return false; }
    @Override public boolean isPushable() { return isFree(); }
    @Override public int getAmbientSoundInterval() { return isFree() ? 400 : 260; }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("Free", isFree());
        output.store("Owed", UUIDUtil.CODEC.listOf(), List.copyOf(owed));
        if (hasHome()) output.store("Hall", BlockPos.CODEC, getHomePosition());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        owed.addAll(input.read("Owed", UUIDUtil.CODEC.listOf()).orElse(List.of()));
        if (input.getBooleanOr("Free", false)) {
            entityData.set(FREE, true);
            walkAbout(input.read("Hall", BlockPos.CODEC).orElse(blockPosition()));
        }
    }

    @Override protected RawAnimation loop() { return isFree() ? super.loop() : CAPTIVE; }
    @Override protected String[] gestures() { return new String[]{"wave", "give"}; }
}
