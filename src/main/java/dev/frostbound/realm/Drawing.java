package dev.frostbound.realm;

import dev.frostbound.Frostbound;
import dev.frostbound.castle.BlockSpecs;
import dev.frostbound.castle.Canvas;
import dev.frostbound.tale.LoreBooks;
import dev.frostbound.tale.LoreSigns;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** A finished {@link Canvas} at its place in the realm. */
record Drawing(Canvas canvas, BlockState[] states, BlockPos centre) {
    static Drawing of(Canvas canvas, BlockPos centre) { return new Drawing(canvas, BlockSpecs.states(canvas), centre); }

    /** The block drawn at this spot in the world, or null where the drawing leaves the world alone. */
    BlockState at(BlockPos pos) {
        return states[canvas.cell(pos.getX() - centre.getX(), pos.getY() - centre.getY(), pos.getZ() - centre.getZ())];
    }

    /** Puts down the part of it that lies inside this box, with its chests and the mobs that wait there. */
    void place(WorldGenLevel level, BoundingBox clip, RandomSource random) {
        int r = canvas.reach, cx = centre.getX(), cy = centre.getY(), cz = centre.getZ();
        if (!clip.intersects(cx - r, cz - r, cx + r, cz + r)) return;
        var at = new BlockPos.MutableBlockPos();
        for (int x = Math.max(clip.minX(), cx - r); x <= Math.min(clip.maxX(), cx + r); x++)
            for (int z = Math.max(clip.minZ(), cz - r); z <= Math.min(clip.maxZ(), cz + r); z++)
                for (int y = -canvas.down; y <= canvas.up; y++) {
                    int id = canvas.cell(x - cx, y, z - cz);
                    if (id == 0) continue;
                    at.set(x, cy + y, z);
                    if (id > 1 || !level.getBlockState(at).isAir()) level.setBlock(at, states[id], Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
        for (var m : canvas.markers) {
            at.setWithOffset(centre, m.x(), m.y(), m.z());
            if (clip.isInside(at)) RealmResidents.await(level, m.name(), at.immutable());
        }
        for (var s : canvas.signs) {
            at.setWithOffset(centre, s.x(), s.y(), s.z());
            if (clip.isInside(at) && level.getBlockEntity(at) instanceof SignBlockEntity sign) LoreSigns.write(sign, s.key());
        }
        for (var b : canvas.books) {
            at.setWithOffset(centre, b.x(), b.y(), b.z());
            if (clip.isInside(at) && level.getBlockEntity(at) instanceof LecternBlockEntity desk) desk.setBook(LoreBooks.of(b.key()));
        }
        for (var c : canvas.chests) {
            at.setWithOffset(centre, c.x(), c.y(), c.z());
            if (clip.isInside(at)) RandomizableContainer.setBlockEntityLootTable(level, random, at.immutable(),
                    ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("chests/" + c.table())));
        }
    }
}
