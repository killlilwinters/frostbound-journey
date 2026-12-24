package dev.frostbound.sweet;

import com.mojang.serialization.MapCodec;
import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModItems;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.core.cauldron.CauldronInteractions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractCauldronBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterCauldronInteractionEvent;
import net.neoforged.neoforge.fluids.FluidInstance;
import net.neoforged.neoforge.fluids.RegisterCauldronFluidContentEvent;

/** A cauldron full of one of the warm liquids. One bucket fills it, one bucket empties it, and whoever climbs in warms up as in a river of it. */
public class SweetCauldronBlock extends AbstractCauldronBlock {
    private static final Map<SweetLiquidBlock.Manner, CauldronInteraction.Dispatcher> WAYS = new EnumMap<>(SweetLiquidBlock.Manner.class);
    static {
        for (SweetLiquidBlock.Manner manner : SweetLiquidBlock.Manner.values()) WAYS.put(manner, new CauldronInteraction.Dispatcher());
    }
    private static final VoxelShape FILLED = Shapes.or(AbstractCauldronBlock.SHAPE, Block.column(12.0, 4.0, 15.0));

    private final SweetLiquidBlock.Manner manner;

    public SweetCauldronBlock(SweetLiquidBlock.Manner manner, Properties properties) {
        super(properties, WAYS.get(manner));
        this.manner = manner;
    }

    static void install(IEventBus modBus) {
        modBus.addListener((RegisterCauldronInteractionEvent.Dispatcher event) ->
            SweetBlocks.CAULDRONS.forEach((manner, block) -> event.register(block.getId(), WAYS.get(manner))));
        modBus.addListener((RegisterCauldronInteractionEvent.Interaction event) -> SweetBlocks.CAULDRONS.forEach((manner, block) -> {
            Identifier me = block.getId();
            CauldronInteractions.addDefaultInteractions(WAYS.get(manner));
            var bucket = BuiltInRegistries.ITEM.getValueOrThrow(manner.liquid().getBucket());
            event.registerToAll(bucket, (state, level, pos, player, hand, stack) ->
                CauldronInteractions.emptyBucket(level, pos, player, hand, stack, block.get().defaultBlockState(), SoundEvents.BUCKET_EMPTY));
            event.register(me, net.minecraft.world.item.Items.BUCKET, (state, level, pos, player, hand, stack) ->
                CauldronInteractions.fillBucket(state, level, pos, player, hand, stack, new ItemStack(bucket), s -> true, SoundEvents.BUCKET_FILL));
            if (manner == SweetLiquidBlock.Manner.CHOCOLATE) {
                event.register(me, ModItems.EMPTY_MUG.get(), (state, level, pos, player, hand, stack) -> SweetLiquidBlock.dip(stack, level, pos, player, hand));
            }
        }));
        modBus.addListener((RegisterCauldronFluidContentEvent event) ->
            SweetBlocks.CAULDRONS.forEach((manner, block) -> event.register(block.get(), manner.liquid(), FluidInstance.BUCKET_VOLUME, null)));
    }

    @Override protected double getContentHeight(BlockState state) { return 0.9375; }
    @Override public boolean isFull(BlockState state) { return true; }
    @Override protected VoxelShape getEntityInsideCollisionShape(BlockState state, BlockGetter level, BlockPos pos, Entity entity) { return FILLED; }
    @Override protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) { return 3; }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean isPrecise) {
        if (!level.isClientSide()) SweetLiquidBlock.warm(this.manner, level, entity);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        SweetLiquidBlock.steam(this.manner, level, pos, random);
    }
}
