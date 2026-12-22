package dev.frostbound.realm;

import dev.frostbound.config.FrostboundConfig;
import dev.frostbound.registry.ModBlocks;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

public final class CloudUpdraftHandler {
    private static final Map<Entity, BlockPos> LAST_GROUND = new WeakHashMap<>();
    private static ServerPlayer chilling;

    static void init(IEventBus bus) {
        bus.addListener(CloudUpdraftHandler::tick);
        bus.addListener(CloudUpdraftHandler::fall);
        bus.addListener(EventPriority.LOWEST, CloudUpdraftHandler::capDamage);
    }

    private static boolean cloud(Entity e) {
        var level = e.level();
        BlockPos floor = e.getOnPos();
        if (level.getBlockState(floor).is(Blocks.SNOW)) floor = floor.below();
        return level.getBlockState(floor).is(ModBlocks.CLOUD_BLOCK.get());
    }

    private static void fall(LivingFallEvent event) {
        if (cloud(event.getEntity())) event.setDamageMultiplier(event.getDamageMultiplier()
                * (1 - FrostboundConfig.SERVER.cloudFallDamageReduction.get().floatValue()));
    }

    private static void tick(EntityTickEvent.Post event) {
        Entity e = event.getEntity();
        if (!(e.level() instanceof ServerLevel level) || e.isPassenger() || !e.isAlive() || e.isSpectator()) return;
        if (e instanceof ServerPlayer && e.onGround() && e.tickCount % 5 == 0
                && e.getDeltaMovement().horizontalDistanceSqr() > .002 && cloud(e))
            level.sendParticles(ParticleTypes.CLOUD, e.getX(), e.getY() + .04, e.getZ(), 2, .16, .01, .16, .008);
        if (level.dimension() != RealmModule.REALM || !(e instanceof LivingEntity || e instanceof ItemEntity
                || e instanceof AbstractBoat || e.isVehicle())) return;
        int threshold = FrostboundConfig.SERVER.voidUpdraftY.get();
        if (threshold == 0) return;
        if (e.onGround()) {
            if (e instanceof ServerPlayer || e.isVehicle()) {
                BlockPos feet = e.blockPosition();
                if (level.getBlockState(feet.below()).is(ModBlocks.CLOUD_BLOCK.get())) LAST_GROUND.put(e, feet);
            }
            return;
        }
        if (e.getY() >= threshold || e.getDeltaMovement().y >= 0 || e.getY() >= 65 && e.fallDistance < 4) return;
        rescue(level, e);
    }

    static BlockPos landing(ServerLevel level, Entity entity) {
        BlockPos best = LAST_GROUND.get(entity);
        if (best != null && !PortalTravel.safe(level, best, entity)) best = null;
        var candidates = new ArrayList<BlockPos>();
        for (var island : Archipelago.near(level.getSeed(), entity.getBlockX(), entity.getBlockZ())) {
            int dx = entity.getBlockX() - island.x(), dz = entity.getBlockZ() - island.z();
            double scale = Math.min(1, (island.radius() - 4) / Math.max(1, Math.hypot(dx, dz)));
            BlockPos target = new BlockPos(island.x() + (int) (dx * scale), island.top() + 1, island.z() + (int) (dz * scale));
            candidates.add(target);
        }
        // Check the nearest projected shoreline first, so a rescue doesn't force-load every adjacent island.
        candidates.sort(Comparator.comparingDouble(pos -> pos.distSqr(entity.blockPosition())));
        for (BlockPos target : candidates) {
            if (best != null && best.distSqr(entity.blockPosition()) <= target.distSqr(entity.blockPosition())) return best;
            for (BlockPos p : BlockPos.spiralAround(target, 3, Direction.EAST, Direction.SOUTH)) {
                if (level.getBlockState(p.below()).is(ModBlocks.CLOUD_BLOCK.get()) && PortalTravel.safe(level, p, entity))
                    return p.immutable();
            }
        }
        if (best != null) return best;
        PortalTravel.prepareArrival(level);
        return PortalTravel.ARRIVAL;
    }

    static void rescue(ServerLevel level, Entity e) {
        BlockPos feet = landing(level, e);
        level.playSound(null, e.blockPosition(), SoundEvents.BREEZE_INHALE, SoundSource.PLAYERS, 1.5F, 1.25F);
        level.playSound(null, feet, SoundEvents.BREEZE_JUMP, SoundSource.PLAYERS, 1.3F, .8F);
        for (int y = e.getBlockY(); y <= feet.getY(); y += 3) {
            level.sendParticles(ParticleTypes.CLOUD, e.getX() + Math.cos(y * .42), y, e.getZ() + Math.sin(y * .42),
                    5, .45, .9, .45, .04);
        }
        e.teleport(new TeleportTransition(level, Vec3.atBottomCenterOf(feet), new Vec3(0, .36, 0),
                e.getYRot(), e.getXRot(), Entity::resetFallDistance));
        level.sendParticles(ParticleTypes.SNOWFLAKE, feet.getX() + .5, feet.getY() + .4, feet.getZ() + .5, 35, .6, .5, .6, .08);
        e.getSelfAndPassengers().forEach(rider -> {
            rider.resetFallDistance();
            if (rider instanceof ServerPlayer player) {
                float damage = nonlethal(player.getHealth(), FrostboundConfig.SERVER.voidUpdraftDamageHearts.get() * 2);
                if (damage > 0) {
                    chilling = player;
                    try {
                        player.hurtServer(level, player.damageSources().freeze(), damage);
                    } finally {
                        chilling = null;
                    }
                }
            }
        });
    }

    static float nonlethal(float health, float amount) {
        return Math.max(0, Math.min(health - 1, amount));
    }

    private static void capDamage(LivingDamageEvent.Pre event) {
        if (event.getEntity() == chilling) event.setNewDamage(nonlethal(chilling.getHealth(), event.getNewDamage()));
    }

    private CloudUpdraftHandler() {}
}
