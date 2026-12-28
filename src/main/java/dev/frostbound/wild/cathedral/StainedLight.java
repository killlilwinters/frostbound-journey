package dev.frostbound.wild.cathedral;

import dev.frostbound.tale.CathedralBlocks;
import dev.frostbound.tale.StainedLightBlock;
import dev.frostbound.tale.StainedLightBlock.Tint;
import dev.frostbound.wild.tinsel.Footing;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What a window lets fall on the snow. Nothing is put into the world: it is only shown to those who are near ({@link CathedralBlocks#STAINED_LIGHT_SNOW}), and in the end they are told what is really there. So there is nothing that
 * could be left over, and nothing anybody could pick up.
 */
final class StainedLight {
    /** Round the window, one after the other. There is no blue among them: it would lie between the red and the snow. */
    private static final Tint[] ROUND = {Tint.RUBY, Tint.GOLD, Tint.EMERALD, Tint.AMETHYST};

    /** @param sector which one of the window falls on it; -1 for the middle
     *  @param far how far from the middle it is */
    record Spot(int sector, double far) {}

    private final Map<BlockPos, Spot> on = new LinkedHashMap<>();
    private final Vec3 middle;
    private final double wide;

    StainedLight(Vec3 middle, double wide) {
        this.middle = middle;
        this.wide = wide;
    }

    Map<BlockPos, Spot> on() { return on; }
    Vec3 middle() { return middle; }

    /** @param turned by how many sectors the window has gone round
     *  @param reach so far from the middle the light has got */
    void show(ServerLevel level, int turned, double reach) {
        if (on.isEmpty()) find(level);
        for (var one : on.entrySet()) {
            int sector = one.getValue().sector;
            if (one.getValue().far > reach) continue;
            Tint tint = sector < 0 ? Tint.GOLD : ROUND[(sector + turned) % ROUND.length];
            BlockPos p = one.getKey();
            tell(level, p, bare(level, p) && ground(level, p) ? CathedralBlocks.STAINED_LIGHT_SNOW.get().defaultBlockState().setValue(StainedLightBlock.TINT, tint) : level.getBlockState(p));
        }
    }

    /** Has nobody dug away what it lies on? */
    boolean lies(ServerLevel level) { return on.keySet().stream().allMatch(p -> ground(level, p)); }

    private static boolean ground(ServerLevel level, BlockPos p) { return !level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty(); }

    /** Beyond {@code reach} there is only snow again. */
    void fade(ServerLevel level, double reach) { on.forEach((p, spot) -> { if (spot.far > reach && level.isLoaded(p)) tell(level, p, level.getBlockState(p)); }); }

    void gone(ServerLevel level) {
        for (BlockPos p : on.keySet()) if (level.isLoaded(p)) tell(level, p, level.getBlockState(p));
        on.clear();
    }

    private void find(ServerLevel level) {
        int far = (int) Math.ceil(wide);
        BlockPos at = BlockPos.containing(middle);
        for (int dx = -far; dx <= far; dx++) for (int dz = -far; dz <= far; dz++) {
            double r = Math.hypot(dx, dz);
            if (r > wide) continue;
            BlockPos p = Footing.near(level, at.offset(dx, 0, dz), 1, 3, 1);
            if (p != null && bare(level, p)) on.put(p, new Spot(r < 0.8 ? -1 : Math.floorMod((int) Math.floor(Math.atan2(dz, dx) / (Math.PI / 2) + 0.25), 4), r));
        }
    }

    /** Only where nothing is, or a thin cover of snow. */
    private static boolean bare(ServerLevel level, BlockPos p) {
        BlockState there = level.getBlockState(p);
        return there.isAir() || there.is(Blocks.SNOW) && there.getValue(SnowLayerBlock.LAYERS) == 1;
    }

    private static void tell(ServerLevel level, BlockPos p, BlockState what) {
        for (ServerPlayer one : level.getChunkSource().chunkMap.getPlayers(ChunkPos.containing(p), false)) one.connection.send(new ClientboundBlockUpdatePacket(p, what));
    }
}
