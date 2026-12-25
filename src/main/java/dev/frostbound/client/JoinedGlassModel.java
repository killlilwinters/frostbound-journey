package dev.frostbound.client;

import com.mojang.blaze3d.platform.Transparency;
import com.mojang.math.Quadrant;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.resources.model.cuboid.FaceBakery;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;
import org.joml.Vector3f;

/**
 * Glass that becomes one window with the glass beside it: a frame runs round all of it, and only thin bars are left between the blocks. No block has to know about its neighbours for this, they are looked at
 * when the chunk is drawn, so every window that was ever built joins up.
 * <p>Each face is made of four quarters. A quarter looks at the two neighbours it touches, and at the one across the corner, and takes its piece of one of five textures.
 */
public final class JoinedGlassModel implements DynamicBlockStateModel {
    /** Nobody beside or above it, somebody beside it only, above it only, both but nobody across the corner, all three. */
    private static final String[] TEXTURES = {"", "_beside", "_above", "_corner", "_open"};
    private static final int ALONE = 0, BESIDE = 1, ABOVE = 2, CORNER = 3, OPEN = 4, KINDS = 5, ALL = KINDS * KINDS * KINDS * KINDS, HIDDEN = ALL;

    /** A face of the block, and what lies to the right of it and below it in its texture. */
    private enum Side {
        DOWN(Direction.DOWN, Direction.EAST, Direction.NORTH), UP(Direction.UP, Direction.EAST, Direction.SOUTH), NORTH(Direction.NORTH, Direction.WEST, Direction.DOWN),
        SOUTH(Direction.SOUTH, Direction.EAST, Direction.DOWN), WEST(Direction.WEST, Direction.SOUTH, Direction.DOWN), EAST(Direction.EAST, Direction.NORTH, Direction.DOWN);

        static final Side[] ALL = values();
        final Direction face, right, below;

        Side(Direction face, Direction right, Direction below) {
            this.face = face;
            this.right = right;
            this.below = below;
        }
    }

    private final Material.Baked[] glass;
    private final BakedQuad[][][] quarters = new BakedQuad[Side.ALL.length][4][KINDS];
    private final BakedQuad[][] whole = new BakedQuad[Side.ALL.length][KINDS];
    private final BlockStateModelPart[][] made = new BlockStateModelPart[Side.ALL.length][ALL];

    private JoinedGlassModel(ModelBaker baker, Material.Baked[] glass, int light) {
        this.glass = glass;
        for (int kind = 0; kind < KINDS; kind++) {
            var info = baker.interner().materialInfo(BakedQuad.MaterialInfo.of(glass[kind], Transparency.TRANSLUCENT, -1, null, light, true));
            for (Side side : Side.ALL) {
                this.whole[side.ordinal()][kind] = piece(baker, info, side, 0, 0, 16);
                for (int q = 0; q < 4; q++) this.quarters[side.ordinal()][q][kind] = piece(baker, info, side, (q & 1) * 8, (q >> 1) * 8, 8);
            }
        }
    }

    private static BakedQuad piece(ModelBaker baker, BakedQuad.MaterialInfo info, Side side, float u, float v, float size) {
        Vector3f from = new Vector3f(0, 0, 0), to = new Vector3f(16, 16, 16);
        span(from, to, side.right, u, size);
        span(from, to, side.below, v, size);
        return FaceBakery.bakeQuad(baker.interner(), from, to, new CuboidFace.UVs(u, v, u + size, v + size), Quadrant.R0, info, side.face, BlockModelRotation.IDENTITY, null);
    }

    private static void span(Vector3f from, Vector3f to, Direction along, float start, float size) {
        float low = along.getAxisDirection() == Direction.AxisDirection.POSITIVE ? start : 16 - start - size;
        from.setComponent(along.getAxis().ordinal(), low);
        to.setComponent(along.getAxis().ordinal(), low + size);
    }

    // ------------------------------------------------------------------------- the neighbours
    /** Whether this block shows its face to the same side as its neighbour there. */
    private static boolean joins(BlockAndTintGetter level, BlockPos there, BlockState state, Direction face) {
        return level.getBlockState(there).is(state.getBlock()) && !level.getBlockState(there.relative(face)).is(state.getBlock());
    }

    /** The four quarters of a face in one number, or {@link #HIDDEN} if there is more glass before it. */
    private static int look(BlockAndTintGetter level, BlockPos pos, BlockState state, Side side) {
        if (level.getBlockState(pos.relative(side.face)).is(state.getBlock())) return HIDDEN;
        int code = 0;
        for (int q = 3; q >= 0; q--) {
            Direction across = (q & 1) == 0 ? side.right.getOpposite() : side.right, up = (q >> 1) == 0 ? side.below.getOpposite() : side.below;
            boolean beside = joins(level, pos.relative(across), state, side.face), above = joins(level, pos.relative(up), state, side.face);
            int kind = beside && above ? joins(level, pos.relative(across).relative(up), state, side.face) ? OPEN : CORNER : beside ? BESIDE : above ? ABOVE : ALONE;
            code = code * KINDS + kind;
        }
        return code;
    }

    private BlockStateModelPart part(int side, int code) {
        BlockStateModelPart part = this.made[side][code];
        if (part != null) return part;
        var quads = new QuadCollection.Builder();
        Direction face = Side.ALL[side].face;
        int first = code % KINDS;
        if (code == first * (1 + KINDS + KINDS * KINDS + KINDS * KINDS * KINDS)) quads.addCulledFace(face, this.whole[side][first]);
        else for (int q = 0, rest = code; q < 4; q++, rest /= KINDS) quads.addCulledFace(face, this.quarters[side][q][rest % KINDS]);
        return this.made[side][code] = new SimpleModelWrapper(quads.build(), true, this.glass[ALONE]);                    // two threads may make the same one, which does no harm
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
        for (Side side : Side.ALL) {
            int code = look(level, pos, state, side);
            if (code != HIDDEN) parts.add(part(side.ordinal(), code));
        }
    }

    private record Key(JoinedGlassModel model, long faces) {}

    @Override
    public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
        long faces = 0;
        for (Side side : Side.ALL) faces = faces * (ALL + 1) + look(level, pos, state, side);
        return new Key(this, faces);
    }

    @Override public Material.Baked particleMaterial() { return this.glass[ALONE]; }
    @Override public @BakedQuad.MaterialFlags int materialFlags() { return BakedQuad.FLAG_TRANSLUCENT; }

    /** @param texture the glass on its own; the four others are named after it */
    public record Unbaked(Identifier texture, int light) implements CustomUnbakedBlockStateModel {
        public static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Identifier.CODEC.fieldOf("texture").forGetter(Unbaked::texture),
            Codec.intRange(0, 15).optionalFieldOf("light", 0).forGetter(Unbaked::light)).apply(i, Unbaked::new));

        @Override
        public BlockStateModel bake(ModelBaker baker) {
            var glass = new Material.Baked[KINDS];
            for (int kind = 0; kind < KINDS; kind++) glass[kind] = baker.materials().get(new Material(this.texture.withSuffix(TEXTURES[kind])), () -> "joined glass " + this.texture);
            return new JoinedGlassModel(baker, glass, this.light);
        }

        @Override public void resolveDependencies(Resolver resolver) {}
        @Override public MapCodec<? extends CustomUnbakedBlockStateModel> codec() { return CODEC; }
    }
}
