package dev.frostbound.tale.world;

import dev.frostbound.Frostbound;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * The parts of a village are placed exactly as they are written down, so whatever joins its neighbours has to be joined in the file: panes, fences, walls and the corners of roofs. The game
 * itself is asked here how each of them ought to look. tools/spatial_blueprints/join_templates.py puts right what is wrong.
 */
final class TemplateTests {
    private static final BlockPos AT = new BlockPos(9600, 100, 9600);

    private TemplateTests() {}

    static void joined(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        List<String> faults = new ArrayList<>();
        Map<String, Integer> count = new TreeMap<>();
        List<Identifier> all = level.getStructureTemplateManager().listTemplates().filter(id -> id.getNamespace().equals(Frostbound.MODID)).distinct().sorted().toList();
        for (Identifier id : all) check(level, id, faults, count);
        com.mojang.logging.LogUtils.getLogger().info("{} templates, {} joints wrong {}\n{}", all.size(), faults.size(), count, String.join("\n", faults));
        t.assertTrue(all.size() > 90, "only " + all.size() + " templates");
        t.assertTrue(faults.isEmpty(), faults.size() + " joints are not as the game would have them: " + String.join("; ", faults.subList(0, Math.min(12, faults.size()))));
        t.succeed();
    }

    private static void check(ServerLevel level, Identifier id, List<String> faults, Map<String, Integer> count) {
        CompoundTag file = level.getStructureTemplateManager().getOrEmpty(id).save(new CompoundTag());
        List<BlockState> palette = new ArrayList<>();
        file.getListOrEmpty("palette").forEach(e -> palette.add(NbtUtils.readBlockState(BuiltInRegistries.BLOCK, (CompoundTag) e)));
        ListTag size = file.getListOrEmpty("size");
        Vec3i span = new Vec3i(size.getIntOr(0, 0), size.getIntOr(1, 0), size.getIntOr(2, 0));
        List<BlockPos> places = new ArrayList<>();
        List<BlockState> states = new ArrayList<>();
        file.getListOrEmpty("blocks").forEach(e -> {
            CompoundTag block = (CompoundTag) e;
            ListTag pos = block.getListOrEmpty("pos");
            places.add(AT.offset(pos.getIntOr(0, 0), pos.getIntOr(1, 0), pos.getIntOr(2, 0)));
            states.add(palette.get(block.getIntOr("state", 0)));
        });
        for (int i = 0; i < places.size(); i++) if (!states.get(i).isAir()) level.setBlock(places.get(i), states.get(i), Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS, 0);
        for (int i = 0; i < places.size(); i++) {
            BlockState s = states.get(i);
            if (!(s.getBlock() instanceof CrossCollisionBlock || s.getBlock() instanceof WallBlock || s.getBlock() instanceof StairBlock)) continue;
            BlockPos p = places.get(i);
            BlockState now = Block.updateFromNeighbourShapes(s, level, p);
            boolean edge = !(s.getBlock() instanceof StairBlock) && Direction.Plane.HORIZONTAL.stream().anyMatch(d -> beyond(p.relative(d), span));
            // beyond the edge stands another part of the village, and an arm toward it may be meant
            if (edge) for (Direction d : Direction.Plane.HORIZONTAL) if (beyond(p.relative(d), span)) for (Property<?> side : s.getProperties()) if (side.getName().equals(d.getName())) now = with(now, side, s);
            if (now.isAir() || now == s) continue;
            BlockPos q = p.subtract(AT);
            count.merge(s.getBlock() instanceof StairBlock ? "stairs" : s.getBlock() instanceof WallBlock ? "walls" : "fences and panes", 1, Integer::sum);
            StringBuilder near = new StringBuilder();
            for (Direction d : Direction.Plane.HORIZONTAL) near.append(' ').append(d.getName().charAt(0)).append('=').append(BlockStateParser.serialize(level.getBlockState(p.relative(d))));
            faults.add(id.getPath() + " " + q.toShortString() + ": " + BlockStateParser.serialize(s) + " should be " + BlockStateParser.serialize(now) + " beside" + near);
        }
        for (BlockPos p : places) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS, 0);
    }

    private static boolean beyond(BlockPos p, Vec3i span) {
        BlockPos q = p.subtract(AT);
        return q.getX() < 0 || q.getZ() < 0 || q.getX() >= span.getX() || q.getZ() >= span.getZ();
    }

    private static <T extends Comparable<T>> BlockState with(BlockState now, Property<T> side, BlockState from) {
        return now.setValue(side, from.getValue(side));
    }
}
