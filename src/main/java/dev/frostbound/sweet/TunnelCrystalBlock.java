package dev.frostbound.sweet;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.jspecify.annotations.Nullable;

/** A cluster in one of three colours of the aurora. */
public class TunnelCrystalBlock extends AmethystClusterBlock {
    public enum Hue implements StringRepresentable {
        CYAN, VIOLET, GOLD;
        @Override public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }

    public static final EnumProperty<Hue> HUE = EnumProperty.create("hue", Hue.class);

    public TunnelCrystalBlock(Properties properties) {
        super(7.0F, 3.0F, properties);
        registerDefaultState(defaultBlockState().setValue(HUE, Hue.CYAN));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(HUE);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state == null ? null : state.setValue(HUE, Hue.values()[context.getLevel().getRandom().nextInt(3)]);
    }
}
