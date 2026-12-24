package dev.frostbound.keeper;

import dev.frostbound.citadel.CitadelSounds;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.Frostbound;
import dev.frostbound.citadel.Advances;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * A creature that the cold of the open door has caught in the middle of a step. It is still the same creature, only it does nothing any more: it neither thinks nor breathes, and it
 * slides like a block of ice when somebody leans against it. A player may break a beast or a monster and take what is in it, meat above all. People cannot be hurt, nor can the golem that
 * went to meet the frost: they are waiting for somebody.
 *
 * @param stride where in its walk it was caught, @param pace how fast it was running then (0 to 1)
 */
public record IceBound(float stride, float pace) {
    private static final MapCodec<IceBound> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Codec.FLOAT.optionalFieldOf("stride", 0F).forGetter(IceBound::stride),
        Codec.FLOAT.optionalFieldOf("pace", 0F).forGetter(IceBound::pace)).apply(i, IceBound::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, IceBound> STREAM = StreamCodec.composite(ByteBufCodecs.FLOAT, IceBound::stride, ByteBufCodecs.FLOAT, IceBound::pace, IceBound::new);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Frostbound.MODID);
    public static final Supplier<AttachmentType<IceBound>> HELD = ATTACHMENTS.register("ice_bound", () -> AttachmentType.builder(() -> new IceBound(0, 0)).serialize(CODEC).sync(STREAM).build());
    private static final double FASTEST = 0.30;

    static void init(IEventBus modBus, IEventBus gameBus) {
        ATTACHMENTS.register(modBus);
        gameBus.addListener(IceBound::onTick);
        gameBus.addListener(IceBound::onHurt);
        gameBus.addListener((LivingChangeTargetEvent e) -> {
            if (e.getNewAboutToBeSetTarget() != null && holds(e.getNewAboutToBeSetTarget())) e.setCanceled(true);
        });
        gameBus.addListener((PlayerInteractEvent.EntityInteract e) -> {
            if (!holds(e.getTarget())) return;
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.SUCCESS);
            if (e.getTarget() instanceof Mob mob && e.getEntity() instanceof ServerPlayer player) touch(player, mob, e.getItemStack());
        });
    }

    public static boolean holds(Entity entity) {
        return entity.hasData(HELD);
    }

    public static void bind(Mob mob, float stride, float pace) {
        mob.setData(HELD, new IceBound(stride, pace));
        mob.setPersistenceRequired();
    }

    /** Puts a new creature here that will never take its next step. Also works while the land is being made. */
    public static <T extends Mob> T place(ServerLevelAccessor level, EntityType<? extends T> type, Vec3 at, float yaw, RandomSource random, java.util.function.Consumer<T> dress) {
        T mob = type.create(level.getLevel(), EntitySpawnReason.CHUNK_GENERATION);
        if (mob == null) return null;
        mob.snapTo(at.x, at.y, at.z, yaw, 0);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), EntitySpawnReason.CHUNK_GENERATION, null);
        mob.setYBodyRot(yaw);
        mob.setYHeadRot(yaw + (random.nextInt(5) == 0 ? random.nextFloat() * 120 - 60 : random.nextFloat() * 24 - 12));                    // some looked back
        mob.setXRot(random.nextFloat() * 16 - 8);
        dress.accept(mob);
        bind(mob, random.nextFloat() * 12, 0.55F + random.nextFloat() * 0.45F);
        level.addFreshEntityWithPassengers(mob);
        return mob;
    }

    // ------------------------------------------------------------------------- what is left of its life
    private static void onTick(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide() || !holds(mob)) return;
        event.setCanceled(true);
        if (mob.damageCooldownTime > 0) mob.damageCooldownTime--;
        if (mob.isDeadOrDying()) {                                                                                          // ice does not fall over, it breaks
            if (mob.level() instanceof ServerLevel level) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLUE_ICE.defaultBlockState()), mob.getX(), mob.getY(0.5), mob.getZ(), 40, mob.getBbWidth() * 0.4, mob.getBbHeight() * 0.3, mob.getBbWidth() * 0.4, 0.1);
                level.playSound(null, mob.blockPosition(), CitadelSounds.vanilla("block.glass.break"), SoundSource.NEUTRAL, 1.0F, 0.7F);
            }
            mob.discard();
            return;
        }
        if (mob.isPassenger()) mob.stopRiding();
        mob.setOldPosAndRot();
        Vec3 v = mob.getDeltaMovement().add(0, mob.isInWater() ? 0.01 : -0.08, 0);
        double run = v.horizontalDistance(), most = run > FASTEST ? FASTEST / run : 1;
        v = new Vec3(v.x * most, v.y, v.z * most);
        mob.setDeltaMovement(v);
        mob.move(MoverType.SELF, v);
        double slip = mob.onGround() ? 0.93 : 0.98, left = mob.getDeltaMovement().horizontalDistance() < 0.004 ? 0 : slip;
        mob.setDeltaMovement(mob.getDeltaMovement().multiply(left, 0.98, left));
        if (left > 0) for (Entity other : mob.level().getEntities(mob, mob.getBoundingBox(), o -> o instanceof Mob && holds(o))) mob.push(other);
        if (mob.getY() < mob.level().getMinY() - 32) mob.discard();
    }

    private static void onHurt(LivingIncomingDamageEvent event) {
        if (!holds(event.getEntity()) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (event.getSource().getEntity() instanceof Player && !waits(event.getEntity())) event.getEntity().setSilent(true);              // no lowing out of the ice
        else event.setCanceled(true);
        if (event.getSource().getDirectEntity() instanceof Player && event.getEntity().level() instanceof ServerLevel level) chips(level, event.getEntity(), 6);
    }

    /** Whoever wants to be woken one day. */
    private static boolean waits(Entity mob) {
        return mob instanceof AbstractVillager || mob instanceof IronGolem;
    }

    private static void chips(ServerLevel level, Entity mob, int many) {
        level.sendParticles(ParticleTypes.SNOWFLAKE, mob.getX(), mob.getY(0.6), mob.getZ(), many, mob.getBbWidth() * 0.4, mob.getBbHeight() * 0.25, mob.getBbWidth() * 0.4, 0.03);
        level.playSound(null, mob.blockPosition(), CitadelSounds.vanilla("block.glass.hit"), SoundSource.NEUTRAL, 0.8F, 1.3F + level.getRandom().nextFloat() * 0.4F);
    }

    // ------------------------------------------------------------------------- and how it gets the rest of it back
    private static void touch(ServerPlayer player, Mob mob, ItemStack with) {
        ServerLevel level = player.level();
        if (!with.is(KeeperTags.THAWS)) {
            player.sendOverlayMessage(Component.translatable("frostbound.ice_bound.cold", mob.getType().getDescription()));
            chips(level, mob, 3);
            return;
        }
        if (!CathedralData.get(level.getServer()).fallen()) {
            player.sendOverlayMessage(Component.translatable("frostbound.ice_bound.held"));
            level.playSound(null, mob.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.4F, 1.6F);
            return;
        }
        thaw(level, mob);
        if (mob instanceof AbstractVillager) player.giveExperiencePoints(12);
        Advances.grant(List.of(player), "thaw");
        if (with.isDamageableItem()) with.hurtAndBreak(1, player, player.getUsedItemHand());
    }

    public static void thaw(ServerLevel level, Mob mob) {
        mob.removeData(HELD);
        mob.setSilent(false);
        level.sendParticles(ParticleTypes.SPLASH, mob.getX(), mob.getY(0.6), mob.getZ(), 40, mob.getBbWidth() * 0.5, mob.getBbHeight() * 0.35, mob.getBbWidth() * 0.5, 0.1);
        level.sendParticles(ParticleTypes.CLOUD, mob.getX(), mob.getY(0.8), mob.getZ(), 10, 0.3, 0.3, 0.3, 0.02);
        level.playSound(null, mob.blockPosition(), CitadelSounds.vanilla("block.glass.break"), SoundSource.NEUTRAL, 0.9F, 0.8F);
        mob.playAmbientSound();
    }
}
