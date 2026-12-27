package dev.frostbound.realm;

import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.*;

final class PortalTravel {
    static final BlockPos ARRIVAL = new BlockPos(0, 91, -192);
    static final PortalFrame RETURN = new PortalFrame(ARRIVAL.offset(-2, 0, -5), Direction.EAST, 5, 5);
    private static final DeferredRegister<AttachmentType<?>> DATA =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Frostbound.MODID);
    private static final DeferredHolder<AttachmentType<?>, AttachmentType<BlockPos>> HOME = DATA.register("north_star_home",
            () -> AttachmentType.builder(() -> BlockPos.ZERO).serialize(BlockPos.CODEC.fieldOf("pos")).copyOnDeath().build());

    static void init(IEventBus bus) {
        DATA.register(bus);
    }

    static TeleportTransition destination(ServerLevel from, Entity entity, BlockPos pos) {
        boolean returning = from.dimension() == RealmModule.REALM;
        ServerLevel to = from.getServer().getLevel(returning ? Level.OVERWORLD : RealmModule.REALM);
        if (to == null) return null;
        BlockPos landing;
        if (returning) {
            landing = returnLanding(to, entity);
        } else {
            if (from.dimension() != Level.OVERWORLD) return null;
            entity.getSelfAndPassengers().forEach(e -> e.setData(HOME, pos.immutable()));
            landing = arrive(to, entity);
        }
        return new TeleportTransition(to, Vec3.atBottomCenterOf(landing), Vec3.ZERO, returning ? entity.getYRot() : 0,
                0, TeleportTransition.PLAY_PORTAL_SOUND.then(TeleportTransition.PLACE_PORTAL_TICKET).then(Entity::resetFallDistance));
    }

    /** Where this one comes out in Santa's realm, with room to stand and the way home beside it. */
    static BlockPos arrive(ServerLevel level, Entity entity) {
        prepareArrival(level);
        BlockPos feet = arrivalSlot(level, entity);
        if (!safe(level, feet, entity)) clear(level, feet, entity);
        return feet;
    }

    static BlockPos arrivalSlot(ServerLevel level, Entity entity) {
        // Earlier arrivals are already in the level when the next server-thread transition runs. What players have built here stays, so first look for a place between it.
        BlockPos built = null;
        for (int i = 0; i < 9; i++) {
            int slot = Math.floorMod(entity.getId() + i, 9);
            BlockPos p = ARRIVAL.offset((slot % 3 - 1) * 2, 0, (slot / 3 - 1) * 2);
            if (!level.getEntities(entity, entity.getDimensions(entity.getPose()).makeBoundingBox(Vec3.atBottomCenterOf(p))).isEmpty()) continue;
            if (safe(level, p, entity)) return p;
            if (built == null) built = p;
        }
        return built != null ? built : ARRIVAL;
    }

    /** Makes just enough room where somebody has filled the whole landing. What stood there drops. */
    private static void clear(ServerLevel level, BlockPos feet, Entity entity) {
        int radius = (int) Math.ceil((entity.getBbWidth() - 1) / 2), height = Math.max(2, (int) Math.ceil(entity.getBbHeight()) + (entity.isVehicle() ? 2 : 0));
        for (BlockPos p : BlockPos.betweenClosed(feet.offset(-radius, 0, -radius), feet.offset(radius, height - 1, radius))) if (!level.isEmptyBlock(p)) level.destroyBlock(p, true);
        if (!solidFloor(level, feet.below())) {
            level.destroyBlock(feet.below(), true);
            level.setBlock(feet.below(), ModBlocks.CLOUD_BLOCK.get().defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    private static BlockPos returnLanding(ServerLevel level, Entity entity) {
        BlockPos saved = entity.getExistingDataOrNull(HOME);
        if (saved != null && level.getWorldBorder().isWithinBounds(saved)) {
            var state = level.getBlockState(saved);
            if (state.is(RealmModule.PORTAL.get())) {
                var axis = state.getValue(AuroraPortalBlock.AXIS);
                var frame = PortalFrame.find(level, saved, axis, true);
                if (frame != null) {
                    BlockPos exit = frame.at(frame.width() / 2, 0);
                    Direction face = frame.across().getClockWise();
                    for (int offset : new int[]{1, -1, 0}) {
                        BlockPos test = exit.relative(face, offset);
                        if (safe(level, test, entity)) return test;
                    }
                }
            }
        }
        BlockPos spawn = level.getRespawnData().pos();
        if (safe(level, spawn, entity)) return spawn;
        for (BlockPos p : BlockPos.spiralAround(spawn, 8, Direction.EAST, Direction.SOUTH)) {
            BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p);
            if (safe(level, surface, entity)) return surface;
        }
        // Void presets and completely flooded spawns still need a floor.
        BlockPos pad = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, spawn);
        pad = pad.atY(Math.clamp(Math.max(pad.getY(), spawn.getY()), level.getMinY() + 1, level.getMaxY() - 5));
        clearPad(level, pad, 2);
        return pad;
    }

    static boolean safe(ServerLevel level, BlockPos feet, Entity entity) {
        if (!level.getWorldBorder().isWithinBounds(feet) || !solidFloor(level, feet.below())) return false;
        int radius = (int) Math.ceil((entity.getBbWidth() - 1) / 2);
        int height = Math.max(2, (int) Math.ceil(entity.getBbHeight()) + (entity.isVehicle() ? 2 : 0));
        for (BlockPos p : BlockPos.betweenClosed(feet.offset(-radius, 0, -radius), feet.offset(radius, height - 1, radius))) {
            var state = level.getBlockState(p);
            if (!state.isAir() && !state.is(RealmModule.PORTAL.get()) && !state.is(RealmModule.TUFT.get())
                    && !(state.is(Blocks.SNOW) && state.getCollisionShape(level, p).isEmpty())) return false;
        }
        return true;
    }

    private static boolean solidFloor(ServerLevel level, BlockPos floor) {
        var state = level.getBlockState(floor);
        return state.isFaceSturdy(level, floor, Direction.UP) && !state.is(Blocks.MAGMA_BLOCK)
                && state.getFluidState().isEmpty();
    }

    static void prepareArrival(ServerLevel level) {
        for (BlockPos floor : BlockPos.betweenClosed(ARRIVAL.offset(-3, -1, -3), ARRIVAL.offset(3, -1, 3)))
            if (level.isEmptyBlock(floor)) level.setBlock(floor, ModBlocks.CLOUD_BLOCK.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        if (PortalFrame.find(level, RETURN.foot(), Direction.Axis.X, true) != null) return;
        for (int x = -1; x <= RETURN.width(); x++) {
            for (int y = -1; y <= RETURN.height(); y++) {
                boolean side = x == -1 || x == RETURN.width(), cap = y == -1 || y == RETURN.height();
                if (side || cap) {
                    Block block = side && cap ? Blocks.JACK_O_LANTERN : ModBlocks.AURORA_STAR_BLOCK.get();
                    level.setBlock(RETURN.at(x, y), block.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        RETURN.light(level);
    }

    private static void clearPad(ServerLevel level, BlockPos center, int radius) {
        for (BlockPos floor : BlockPos.betweenClosed(center.offset(-radius, -1, -radius), center.offset(radius, -1, radius))) {
            if (!solidFloor(level, floor))
                level.setBlock(floor, ModBlocks.CLOUD_BLOCK.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            for (int y = 1; y <= 5; y++) {
                BlockPos p = floor.above(y);
                if (!level.isEmptyBlock(p)) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    private PortalTravel() {}
}
