package dev.frostbound.outpost;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.frostbound.Frostbound;
import dev.frostbound.castle.Canvas;
import dev.frostbound.castle.RaiderCastle;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.neoforged.neoforge.common.world.PieceBeardifierModifier;

/** Sets a {@link RaiderCastle} into the land. Only the seed is saved; every chunk draws the same castle from it again. */
final class CastlePiece extends StructurePiece implements PieceBeardifierModifier {
    /** The keep stands this far south of the start chunk's centre, over the labyrinth shaft. */
    static final int KEEP_Z = 9;
    private static final int REACH = 16;
    private static final Map<Design, Plan> PLANS = new LinkedHashMap<>(4, 0.75F, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<Design, Plan> eldest) { return size() > 2; }
    };

    /** What a castle is drawn from. */
    record Design(long seed, RaiderCastle.Keep keep, RaiderCastle.Gate gate) {
        /** Outposts next to each other on the map never share a keep or a gate. */
        static Design at(long seed, int regionX, int regionZ) {
            var keeps = RaiderCastle.Keep.values();
            var gates = RaiderCastle.Gate.values();
            return new Design(seed, keeps[Math.floorMod(regionX * 2 + regionZ, keeps.length)], gates[Math.floorMod(regionX + regionZ, gates.length)]);
        }
    }

    record Plan(RaiderCastle castle, BlockState[] states) {
        static Plan of(Design design) {
            synchronized (PLANS) { return PLANS.computeIfAbsent(design, d -> draw(new RaiderCastle(d.seed, d.keep, d.gate))); }
        }

        static Plan draw(RaiderCastle castle) {
            var states = new BlockState[castle.palette.size()];
            for (int i = 1; i < states.length; i++) states[i] = parse(castle.palette.get(i));
            return new Plan(castle, states);
        }

        private static BlockState parse(String spec) {
            if (spec.startsWith("icicle")) spec = "frostbound:everfrost_" + spec;   // vanilla's fall beside the soul lanterns
            int space = spec.indexOf(' ');
            String text = space < 0 ? spec : spec.substring(0, space) + "[" + spec.substring(space + 1).replace(' ', ',') + "]";
            try {
                return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, text, false).blockState();
            } catch (CommandSyntaxException e) {
                throw new IllegalStateException("Castle uses an unknown block: " + spec, e);
            }
        }
    }

    private final Design design;
    private final BlockPos yard;

    CastlePiece(Design design, BlockPos yard) {
        super(OutpostModule.CASTLE.get(), 0, new BoundingBox(yard.getX() - Canvas.R, yard.getY() - Canvas.DOWN, yard.getZ() - Canvas.R,
                yard.getX() + Canvas.R, yard.getY() + Canvas.UP, yard.getZ() + Canvas.R));
        this.design = design;
        this.yard = yard;
    }

    CastlePiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(OutpostModule.CASTLE.get(), tag);
        design = new Design(tag.getLongOr("Seed", 0), RaiderCastle.Keep.valueOf(tag.getStringOr("Keep", "CROWN")),
                RaiderCastle.Gate.valueOf(tag.getStringOr("Gate", "TIMBER")));
        yard = new BlockPos(boundingBox.minX() + Canvas.R, boundingBox.minY() + Canvas.DOWN, boundingBox.minZ() + Canvas.R);
    }

    double[] view() {
        var castle = Plan.of(design).castle;
        Frostbound.LOGGER.info("Castle {} at {}: {} keep, {} gate", design.seed, yard.toShortString(), castle.keep, castle.gate);
        return new double[]{yard.getX() + 0.5, yard.getY() + 1, yard.getZ() + 0.5, (castle.facing * 90 + 180) % 360};
    }

    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putLong("Seed", design.seed);
        tag.putString("Keep", design.keep.name());
        tag.putString("Gate", design.gate.name());
    }

    // The castle shapes its own mound, block by block.
    @Override public BoundingBox getBeardifierBox() { return boundingBox; }
    @Override public TerrainAdjustment getTerrainAdjustment() { return TerrainAdjustment.NONE; }
    @Override public int getBeardifierGroundLevelDelta() { return 0; }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator, RandomSource random,
                            BoundingBox clip, ChunkPos chunk, BlockPos reference) {
        Plan plan = Plan.of(design);
        var castle = plan.castle;
        var at = new BlockPos.MutableBlockPos();
        int minX = Math.max(clip.minX(), boundingBox.minX()), maxX = Math.min(clip.maxX(), boundingBox.maxX());
        int minZ = Math.max(clip.minZ(), boundingBox.minZ()), maxZ = Math.min(clip.maxZ(), boundingBox.maxZ());
        for (int x = minX; x <= maxX; x++) for (int z = minZ; z <= maxZ; z++) {
            int cx = x - yard.getX(), cz = z - yard.getZ(), column = Canvas.column(cx, cz);
            int ground = shape(level, at, x, z, castle.low[column], castle.high[column], castle.bare[column]);
            int first = Integer.MAX_VALUE;
            for (int y = -Canvas.DOWN; y <= Canvas.UP; y++) {
                int id = castle.cell(cx, y, cz);
                if (id == 0) continue;
                at.set(x, yard.getY() + y, z);
                if (id > 1 || !level.getBlockState(at).isAir()) level.setBlock(at, plan.states[id], Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                if (id > 1) first = Math.min(first, at.getY());
            }
            if (castle.leg[column] != 0 && first != Integer.MAX_VALUE)
                for (int y = first - 1; y > ground; y--) level.setBlock(at.set(x, y, z), plan.states[castle.leg[column]], Block.UPDATE_CLIENTS);
        }
        // Trees and landmarks of this chunk may already have grown into parts of the castle that were finished before it.
        for (int x = minX - REACH; x <= maxX + REACH; x++) for (int z = minZ - REACH; z <= maxZ + REACH; z++) {
            int cx = x - yard.getX(), cz = z - yard.getZ();
            if (x >= minX && x <= maxX && z >= minZ && z <= maxZ || !Canvas.inside(cx, 0, cz)) continue;
            int column = Canvas.column(cx, cz);
            if (!castle.bare[column] || castle.leg[column] != 0) continue;
            int was = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1, floor = fit(was, castle.low[column], castle.high[column]);
            for (int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z); y > floor; y--) {
                if (castle.cell(cx, y - yard.getY(), cz) != 0) continue;
                var state = level.getBlockState(at.set(x, y, z));
                if (!state.isAir() && !state.is(Blocks.SNOW)) level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        for (var m : castle.markers) {
            at.set(yard.getX() + m.x(), yard.getY() + m.y(), yard.getZ() + m.z());
            if (!clip.isInside(at)) continue;
            int mob = OutpostStructure.Part.mob(m.name());
            if (mob >= 0) OutpostStructure.Part.sentry(level, at.immutable(), mob);
            else if (m.name().equals("weapon_rack")) RackBlock.place(level, at.immutable(), Direction.byName(m.facing()), false);
            else {
                BlockState state = fixture(m);
                level.setBlock(at, state, Block.UPDATE_CLIENTS);
                if (state.is(OutpostModule.BALLISTA.get())) level.scheduleTick(at.immutable(), state.getBlock(), 5);
            }
        }
        for (var c : castle.chests) {
            at.set(yard.getX() + c.x(), yard.getY() + c.y(), yard.getZ() + c.z());
            if (clip.isInside(at)) RandomizableContainer.setBlockEntityLootTable(level, random, at.immutable(),
                    ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("chests/outpost_" + c.table())));
        }
    }

    static BlockState fixture(Canvas.Marker m) {
        Block block = switch (m.name()) {
            case "war_banner" -> OutpostModule.BANNER.get();
            case "ice_ballista" -> OutpostModule.BALLISTA.get();
            case "weapon_rack" -> OutpostModule.RACK.get();
            case "squall_emitter" -> OutpostModule.SQUALL.get();
            default -> throw new IllegalArgumentException("Unhandled castle marker " + m.name());
        };
        BlockState state = block.defaultBlockState();
        return state.hasProperty(FixtureBlock.FACING) ? state.setValue(FixtureBlock.FACING, Direction.byName(m.facing())) : state;
    }

    private int fit(int ground, int low, int high) {
        if (low != Short.MIN_VALUE) ground = Math.max(ground, yard.getY() + low);
        return high == Short.MAX_VALUE ? ground : Math.min(ground, yard.getY() + high);
    }

    /** Raises or cuts one column of land to fit the castle and returns its new height. */
    private int shape(WorldGenLevel level, BlockPos.MutableBlockPos at, int x, int z, int low, int high, boolean bare) {
        int was = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
        while (was > level.getMinY() && !level.getBlockState(at.set(x, was, z)).isSolidRender()) was--;     // caves may have opened it
        int target = fit(was, low, high);
        boolean yardFloor = low == high;
        if (target == was && !yardFloor && !bare) return was;
        int keep = target == was ? Math.max(was, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1) : target;      // spare open water
        for (int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z); y > keep; y--)
            if (!level.getBlockState(at.set(x, y, z)).isAir()) level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        if (target == was && !yardFloor) return was;
        var dice = RandomSource.create(at.set(x, 0, z).asLong() * 31 + design.seed);
        int depth = 2 + dice.nextInt(2);
        for (int y = Math.min(was + 1, target - depth); y <= target; y++) {
            Block block = y < target - depth || target - was > 5 && dice.nextInt(4) == 0 ? ROCK[dice.nextInt(ROCK.length)]
                    : y < target ? Blocks.DIRT : yardFloor ? FLOOR[dice.nextInt(FLOOR.length)] : SLOPE[dice.nextInt(SLOPE.length)];
            level.setBlock(at.set(x, y, z), block.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        return target;
    }

    private static final Block[] ROCK = {Blocks.STONE, Blocks.STONE, Blocks.STONE, Blocks.COBBLESTONE, Blocks.ANDESITE, Blocks.TUFF};
    private static final Block[] SLOPE = {Blocks.GRASS_BLOCK, Blocks.GRASS_BLOCK, Blocks.GRASS_BLOCK, Blocks.GRASS_BLOCK, Blocks.STONE, Blocks.COARSE_DIRT, Blocks.SNOW_BLOCK};
    private static final Block[] FLOOR = {Blocks.GRASS_BLOCK, Blocks.COARSE_DIRT, Blocks.GRAVEL, Blocks.GRASS_BLOCK, Blocks.SNOW_BLOCK, Blocks.COBBLESTONE, Blocks.PACKED_ICE};
}
