package dev.frostbound.survival;

import dev.frostbound.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;

/** Settled snow crunches underfoot. A thin dusting keeps the soft vanilla step. */
public final class SnowSteps {
    private static final Identifier STEP = Identifier.withDefaultNamespace("block.snow.step"), FALL = Identifier.withDefaultNamespace("block.snow.fall");
    /** From this many layers on, a boot sinks in. */
    private static final int DEEP = 3;

    private SnowSteps() {}

    public static void install(IEventBus bus) {
        // A step comes in one shape from the player at this computer and in the other from everybody else.
        bus.addListener((PlayLevelSoundEvent.AtEntity event) -> crunch(event, event.getEntity().getX(), event.getEntity().getY(), event.getEntity().getZ()));
        bus.addListener((PlayLevelSoundEvent.AtPosition event) -> crunch(event, event.getPosition().x, event.getPosition().y, event.getPosition().z));
    }

    private static void crunch(PlayLevelSoundEvent event, double x, double y, double z) {
        if (event.getSound() == null) return;
        boolean landing = event.getSound().is(FALL);
        if (!landing && !event.getSound().is(STEP) || !deep(event.getLevel(), BlockPos.containing(x, y + 0.02, z))) return;
        event.setSound(ModSounds.DEEP_SNOW_STEP);
        event.setNewVolume(event.getNewVolume() * (landing ? 1.6F : 1.25F));
        event.setNewPitch((landing ? 0.72F : 0.92F) + event.getLevel().getRandom().nextFloat() * 0.16F);
    }

    /** The sound already says that there is snow under the feet; a whole block of it is always deep. */
    static boolean deep(Level level, BlockPos feet) {
        BlockState state = level.getBlockState(feet);
        if (!(state.getBlock() instanceof SnowLayerBlock)) return true;
        return state.getValue(SnowLayerBlock.LAYERS) >= DEEP || level.getBlockState(feet.below()).is(Blocks.SNOW_BLOCK);
    }
}
