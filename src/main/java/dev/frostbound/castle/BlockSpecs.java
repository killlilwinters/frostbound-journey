package dev.frostbound.castle;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.frostbound.Frostbound;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;

/** Turns a {@link Canvas} palette into block states. The only class here that knows the game; the offline preview leaves it out. */
public final class BlockSpecs {
    private static final java.util.Map<String, BlockState> PARSED = new java.util.concurrent.ConcurrentHashMap<>();

    /** One state per palette entry. Entry 0 is null: the castle leaves those cells alone. */
    public static BlockState[] states(Canvas canvas) {
        var states = new BlockState[canvas.palette.size()];
        var unknown = new java.util.ArrayList<String>();
        for (int i = 1; i < states.length; i++) {
            try {
                String spec = canvas.palette.get(i);
                var known = PARSED.get(spec);
                if (known == null) PARSED.put(spec, known = parse(spec));
                states[i] = known;
            } catch (CommandSyntaxException e) {
                unknown.add(canvas.palette.get(i) + ": " + e.getMessage());
            }
        }
        if (!unknown.isEmpty()) {
            // the game keeps what goes wrong while a chunk is made to itself until the next tick, which then never comes: so it is said here as well
            Frostbound.LOGGER.error("{} uses unknown blocks: {}", canvas.getClass().getSimpleName(), unknown);
            throw new IllegalStateException("Castle uses unknown blocks: " + unknown);
        }
        return states;
    }

    private static BlockState parse(String spec) throws CommandSyntaxException {
        if (spec.startsWith("icicle")) spec = "frostbound:everfrost_" + spec;   // vanilla's fall beside the soul lanterns
        int space = spec.indexOf(' ');
        String text = space < 0 ? spec : spec.substring(0, space) + "[" + spec.substring(space + 1).replace(' ', ',') + "]";
        return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, text, false).blockState();
    }

    private BlockSpecs() {}
}
