package dev.frostbound.sweet.client;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.client.ClientFrostState;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;
import org.jspecify.annotations.Nullable;

/**
 * Shows one model while the winter is cursed and another one once the year has turned. No block has to change for it, anywhere in the world:
 * {@link SweetClient} only has the chunks drawn anew. With a {@code share}, only that part of all stretches of four blocks shows anything.
 */
final class ByYearModel implements DynamicBlockStateModel {
    private final BlockStateModel winter;
    private final @Nullable BlockStateModel newYear;
    private final float share;

    private ByYearModel(BlockStateModel winter, @Nullable BlockStateModel newYear, float share) {
        this.winter = winter;
        this.newYear = newYear;
        this.share = share;
    }

    private @Nullable BlockStateModel now(BlockPos pos) {
        if (this.share < 1 && (Mth.getSeed(pos.getX() >> 2, pos.getY() >> 2, pos.getZ() >> 2) >>> 8 & 0xFFFF) / 65536.0F >= this.share) return null;
        return ClientFrostState.state().liberated() ? this.newYear : this.winter;
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
        BlockStateModel model = now(pos);
        if (model != null) model.collectParts(level, pos, state, random, parts);
    }

    @Override
    public @Nullable Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
        BlockStateModel model = now(pos);
        return model == null ? this : model.createGeometryKey(level, pos, state, random);
    }

    @Override public Material.Baked particleMaterial() { return this.winter.particleMaterial(); }
    @Override public @BakedQuad.MaterialFlags int materialFlags() { return this.winter.materialFlags() | (this.newYear == null ? 0 : this.newYear.materialFlags()); }

    record Unbaked(BlockStateModel.Unbaked winter, Optional<BlockStateModel.Unbaked> newYear, float share) implements CustomUnbakedBlockStateModel {
        static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BlockStateModel.Unbaked.CODEC.fieldOf("winter").forGetter(Unbaked::winter),
            BlockStateModel.Unbaked.CODEC.optionalFieldOf("new_year").forGetter(Unbaked::newYear),
            Codec.floatRange(0, 1).optionalFieldOf("share", 1.0F).forGetter(Unbaked::share)).apply(i, Unbaked::new));

        @Override public BlockStateModel bake(ModelBaker baker) { return new ByYearModel(this.winter.bake(baker), this.newYear.map(m -> m.bake(baker)).orElse(null), this.share); }

        @Override
        public void resolveDependencies(Resolver resolver) {
            this.winter.resolveDependencies(resolver);
            this.newYear.ifPresent(m -> m.resolveDependencies(resolver));
        }

        @Override public MapCodec<? extends CustomUnbakedBlockStateModel> codec() { return CODEC; }
    }
}
