package dev.frostbound.realm;

import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

record PortalFrame(BlockPos foot, Direction across, int width, int height) {
    private static final TagKey<Block> CORNERS = TagKey.create(Registries.BLOCK, Frostbound.id("portal_corners"));

    // Foot is the lowest interior cell on the negative end of the horizontal axis.
    static PortalFrame find(BlockGetter level, BlockPos inside, Direction.Axis axis, boolean lit) {
        Direction across = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
        BlockPos foot = inside;
        for (int i = 0; i < 10 && open(level.getBlockState(foot.below()), axis, lit); i++) foot = foot.below();
        for (int i = 0; i < 10 && open(level.getBlockState(foot.relative(across, -1)), axis, lit); i++)
            foot = foot.relative(across, -1);
        int w = 0, h = 0;
        while (w <= 10 && open(level.getBlockState(foot.relative(across, w)), axis, lit)) w++;
        while (h <= 10 && open(level.getBlockState(foot.above(h)), axis, lit)) h++;
        if (w < 2 || w > 10 || h < 3 || h > 10) return null;
        PortalFrame frame = new PortalFrame(foot, across, w, h);
        if (!frame.contains(inside)) return null;
        for (int x = -1; x <= w; x++) {
            for (int y = -1; y <= h; y++) {
                BlockState state = level.getBlockState(frame.at(x, y));
                boolean side = x == -1 || x == w, cap = y == -1 || y == h;
                if (side || cap) {
                    if (!state.is(ModBlocks.AURORA_STAR_BLOCK.get())
                            && !(side && cap && (state.isAir() || state.is(CORNERS)))) return null;
                } else if (!open(state, axis, lit)) return null;
            }
        }
        return frame;
    }

    private static boolean open(BlockState state, Direction.Axis axis, boolean lit) {
        return lit ? state.is(RealmModule.PORTAL.get()) && state.getValue(AuroraPortalBlock.AXIS) == axis : state.isAir();
    }

    boolean contains(BlockPos pos) {
        int dx = across.getAxis().choose(pos.getX() - foot.getX(), 0, pos.getZ() - foot.getZ());
        return dx >= 0 && dx < width && pos.getY() >= foot.getY() && pos.getY() < foot.getY() + height;
    }

    BlockPos at(int x, int y) {
        return foot.relative(across, x).above(y);
    }

    void light(Level level) {
        BlockState portal = RealmModule.PORTAL.get().defaultBlockState().setValue(AuroraPortalBlock.AXIS, across.getAxis());
        for (int x = 0; x < width; x++)
            for (int y = 0; y < height; y++)
                level.setBlock(at(x, y), portal, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }
}
