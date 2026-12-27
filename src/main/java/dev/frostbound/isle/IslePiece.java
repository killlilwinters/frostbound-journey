package dev.frostbound.isle;

import dev.frostbound.Frostbound;
import dev.frostbound.castle.BlockSpecs;
import dev.frostbound.castle.Canvas;
import dev.frostbound.castle.LighthouseIsle;
import dev.frostbound.entity.FrostSpawns;
import dev.frostbound.entity.mob.FrostCorsair;
import dev.frostbound.outpost.OutpostModule;
import dev.frostbound.tale.LoreBooks;
import dev.frostbound.tale.LoreSigns;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import org.jspecify.annotations.Nullable;

/** Sets a {@link LighthouseIsle} into the sea. Only the seed and the turn are saved; every chunk draws the same island from them again. */
final class IslePiece extends StructurePiece {
    private static final int R = LighthouseIsle.REACH, DOWN = LighthouseIsle.DOWN, UP = LighthouseIsle.UP, NEAR = 16, WIDE = R + 24, ROW = 2 * WIDE + 1;
    private static final Map<Long, Plan> PLANS = new LinkedHashMap<>(4, 0.75F, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<Long, Plan> eldest) { return size() > 2; }
    };

    /** The drawing, its blocks turned the right way, and for every column how high the ice of the sea may stand there: not at all near rock, pier and ship, further out more and more. */
    record Plan(LighthouseIsle isle, BlockState[] states, short[] ice) {
        static Plan of(long design, int turn) {
            synchronized (PLANS) {
                return PLANS.computeIfAbsent(design * 4 + turn, key -> {
                    var isle = new LighthouseIsle(design);
                    var states = BlockSpecs.states(isle);
                    for (int i = 1; i < states.length; i++) states[i] = states[i].rotate(Rotation.values()[turn]);
                    return new Plan(isle, states, ice(isle, states));
                });
            }
        }

        private static short[] ice(LighthouseIsle isle, BlockState[] states) {
            short[] far = new short[ROW * ROW];
            for (int x = -WIDE; x <= WIDE; x++) for (int z = -WIDE; z <= WIDE; z++) {
                int c = column(x, z);
                far[c] = 3000;
                for (int y = 2; y <= UP && far[c] > 0 && isle.inside(x, 0, z); y++) {
                    int id = isle.cell(x, y, z);
                    if (id > 1 && !states[id].is(Blocks.PACKED_ICE) && !states[id].is(Blocks.SNOW_BLOCK) && !states[id].is(Blocks.SNOW)) far[c] = 0;
                }
            }
            // how far it is to the nearest of them, in thirds of a block
            for (int x = -WIDE; x <= WIDE; x++) for (int z = -WIDE; z <= WIDE; z++) far[column(x, z)] = (short) Math.min(far[column(x, z)], Math.min(step(far, x - 1, z, 3), Math.min(step(far, x, z - 1, 3), Math.min(step(far, x - 1, z - 1, 4), step(far, x - 1, z + 1, 4)))));
            for (int x = WIDE; x >= -WIDE; x--) for (int z = WIDE; z >= -WIDE; z--) far[column(x, z)] = (short) Math.min(far[column(x, z)], Math.min(step(far, x + 1, z, 3), Math.min(step(far, x, z + 1, 3), Math.min(step(far, x + 1, z + 1, 4), step(far, x + 1, z - 1, 4)))));
            for (int i = 0; i < far.length; i++) far[i] = (short) Math.max(0, (far[i] / 3.0 - 26) * 1.6);
            return far;
        }

        private static int step(short[] far, int x, int z, int more) { return Math.abs(x) > WIDE || Math.abs(z) > WIDE ? 3000 : far[column(x, z)] + more; }

        static int column(int x, int z) { return (x + WIDE) * ROW + z + WIDE; }
    }

    private final long design;
    private final int turn;
    private final BlockPos centre;

    IslePiece(long design, int turn, BlockPos centre) {
        super(IsleModule.ROCK.get(), 0, new BoundingBox(centre.getX() - WIDE, centre.getY() - DOWN, centre.getZ() - WIDE, centre.getX() + WIDE, centre.getY() + UP, centre.getZ() + WIDE));
        this.design = design;
        this.turn = turn;
        this.centre = centre;
    }

    IslePiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(IsleModule.ROCK.get(), tag);
        design = tag.getLongOr("Seed", 0);
        turn = tag.getIntOr("Turn", 0) & 3;
        centre = new BlockPos(boundingBox.minX() + WIDE, boundingBox.minY() + DOWN, boundingBox.minZ() + WIDE);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putLong("Seed", design);
        tag.putInt("Turn", turn);
    }

    /** A place of the drawing, turned as the island is turned. */
    static BlockPos turned(int x, int y, int z, int turn) {
        return switch (turn) {
            case 1 -> new BlockPos(-z, y, x);
            case 2 -> new BlockPos(-x, y, -z);
            case 3 -> new BlockPos(z, y, -x);
            default -> new BlockPos(x, y, z);
        };
    }

    BlockPos at(int x, int y, int z) { return centre.offset(turned(x, y, z, turn)); }

    /** In the open part of the lamp room, or anywhere near it. */
    boolean atop(BlockPos pos) { return pos.getY() >= centre.getY() + LighthouseIsle.LAMP - 7 && pos.distSqr(at(LighthouseIsle.TX, LighthouseIsle.STAR, LighthouseIsle.TZ)) < 16 * 16; }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator, RandomSource random, BoundingBox clip, ChunkPos chunk, BlockPos reference) {
        Plan plan = Plan.of(design, turn);
        var isle = plan.isle;
        var at = new BlockPos.MutableBlockPos();
        int minX = Math.max(clip.minX(), boundingBox.minX()), maxX = Math.min(clip.maxX(), boundingBox.maxX()), minZ = Math.max(clip.minZ(), boundingBox.minZ()), maxZ = Math.min(clip.maxZ(), boundingBox.maxZ());
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        for (int x = minX - NEAR; x <= maxX + NEAR; x++) for (int z = minZ - NEAR; z <= maxZ + NEAR; z++) {
            BlockPos drawn = turned(x - centre.getX(), 0, z - centre.getZ(), 4 - turn & 3);
            int cx = drawn.getX(), cz = drawn.getZ();
            if (Math.abs(cx) > WIDE || Math.abs(cz) > WIDE) continue;
            boolean mine = x >= minX && x <= maxX && z >= minZ && z <= maxZ, drawnHere = isle.inside(cx, 0, cz);
            // icebergs that grew here before, and those that reach over from a chunk that is only now being decorated
            for (int y = Math.min(level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), centre.getY() + UP), low = centre.getY() + plan.ice[Plan.column(cx, cz)]; y > low; y--) {
                if (drawnHere && isle.cell(cx, y - centre.getY(), cz) > 1) continue;
                BlockState there = level.getBlockState(at.set(x, y, z));
                if (there.is(Blocks.PACKED_ICE) || there.is(Blocks.BLUE_ICE) || there.is(Blocks.SNOW_BLOCK) || there.is(Blocks.SNOW)) level.setBlock(at, Blocks.AIR.defaultBlockState(), flags);
            }
            if (!mine || !drawnHere) continue;
            int column = isle.column(cx, cz);
            int first = Integer.MAX_VALUE;
            for (int y = -DOWN; y <= UP; y++) {
                int id = isle.cell(cx, y, cz);
                if (id == 0) continue;
                at.set(x, centre.getY() + y, z);
                if (id > 1 || !level.getBlockState(at).isAir()) level.setBlock(at, plan.states[id], flags);
                if (id > 1) first = Math.min(first, at.getY());
            }
            if (isle.leg[column] == 0 || first == Integer.MAX_VALUE) continue;
            int ground = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
            for (int y = first - 1; y >= ground; y--) level.setBlock(at.set(x, y, z), plan.states[isle.leg[column]], flags);
        }
        furnish(level, isle, clip, random);
    }

    private void furnish(WorldGenLevel level, LighthouseIsle isle, BoundingBox clip, RandomSource random) {
        for (var s : isle.signs) if (clip.isInside(at(s.x(), s.y(), s.z())) && level.getBlockEntity(at(s.x(), s.y(), s.z())) instanceof SignBlockEntity sign) LoreSigns.write(sign, s.key());
        for (var b : isle.books) if (clip.isInside(at(b.x(), b.y(), b.z())) && level.getBlockEntity(at(b.x(), b.y(), b.z())) instanceof LecternBlockEntity desk) desk.setBook(LoreBooks.of(b.key()));
        for (var c : isle.chests) {
            BlockPos p = at(c.x(), c.y(), c.z());
            if (clip.isInside(p)) RandomizableContainer.setBlockEntityLootTable(level, random, p, ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("chests/" + c.table())));
        }
        BlockPos lamp = at(LighthouseIsle.TX, LighthouseIsle.STAR - 1, LighthouseIsle.TZ);
        if (clip.isInside(lamp) && level.getBlockEntity(lamp) instanceof LampCradleBlock.Lamp held) held.found(at(-35, 4, -17));
        for (var m : isle.markers) {
            BlockPos p = at(m.x(), m.y(), m.z());
            if (clip.isInside(p)) await(level, m, p, Rotation.values()[turn].rotate(Direction.byName(m.facing())), lamp, random);
        }
    }

    private static void await(WorldGenLevel level, Canvas.Marker m, BlockPos at, Direction look, BlockPos lamp, RandomSource random) {
        switch (m.name()) {
            case "war_banner" -> level.setBlock(at, OutpostModule.warBanner(look), Block.UPDATE_CLIENTS);
            case "weapon_rack" -> OutpostModule.rack(level, at, look);
            case "ice_ballista" -> {
                level.setBlock(at, OutpostModule.ballista(look), Block.UPDATE_CLIENTS);
                level.scheduleTick(at, OutpostModule.ballista(look).getBlock(), 5);
            }
            case "crew_ballista" -> OutpostModule.crewedBallista(level, at, look);
            case "boat" -> add(level, EntityTypes.SPRUCE_BOAT, at, look);
            case "captain" -> post(level, "frost_pirate_captain", at, look, lamp, 9);
            case "corsair" -> arm(post(level, "frost_corsair", at, look, at, 11), false);
            case "corsair_shot" -> arm(post(level, "frost_corsair", at, look, at, 7), true);
            case "wraith" -> post(level, "frost_wraith", at, look, at, 16);
            case "walker" -> post(level, random.nextInt(4) == 0 ? "undead_iceman" : "ice_walker", at, look, at, 9);
            case "archer" -> post(level, "ice_archer", at, look, at, 6);
            case "pillager" -> post(level, "frost_pillager", at, look, at, 8);
            case "brute" -> post(level, "frost_brute", at, look, at, 5);
            default -> throw new IllegalArgumentException("Nobody by the name of " + m.name());
        }
    }

    private static @Nullable Entity add(WorldGenLevel level, EntityType<?> type, BlockPos at, Direction look) {
        Entity entity = type.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
        if (entity == null) return null;
        entity.snapTo(at.getX() + 0.5, at.getY() + 0.02, at.getZ() + 0.5, look.toYRot(), 0);
        level.addFreshEntityWithPassengers(entity);
        return entity;
    }

    /** Somebody who stands watch here, and comes back when he has been led away. */
    private static @Nullable Mob post(WorldGenLevel level, String who, BlockPos at, Direction look, BlockPos home, int range) {
        EntityType<?> type = FrostSpawns.type(who);
        if (type == null || !(type.create(level.getLevel(), EntitySpawnReason.STRUCTURE) instanceof Mob mob)) return null;
        mob.snapTo(at.getX() + 0.5, at.getY() + (level.getBlockState(at).getCollisionShape(level, at).isEmpty() ? 0 : 0.5), at.getZ() + 0.5, look.toYRot(), 0);
        mob.setYHeadRot(look.toYRot());
        mob.setYBodyRot(look.toYRot());
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), EntitySpawnReason.STRUCTURE, null);
        mob.setPersistenceRequired();
        mob.setHomeTo(home, range);
        level.addFreshEntityWithPassengers(mob);
        return mob;
    }

    private static void arm(@Nullable Mob mob, boolean repeater) { if (mob instanceof FrostCorsair corsair) corsair.arm(repeater); }
}
