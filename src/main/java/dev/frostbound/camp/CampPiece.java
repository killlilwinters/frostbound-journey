package dev.frostbound.camp;

import dev.frostbound.tale.world.LegionCamps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import org.jspecify.annotations.Nullable;

/** One thing in a camp, or the trodden ground of all of it. A thing is built in one go by the chunk its middle lies in. */
final class CampPiece extends StructurePiece {
    private final LegionCamps.Kind kind;
    private final long camp;
    private final BlockPos heart;
    private final LegionCamps.@Nullable Lot lot;
    private final BlockPos at;

    LegionCamps.Kind kind() { return kind; }

    /** The ground. */
    CampPiece(LegionCamps.Kind kind, long camp, BlockPos heart) {
        super(CampModule.LOT.get(), 0, new BoundingBox(heart).inflatedBy(LegionCamps.radius(kind)));
        this.kind = kind;
        this.camp = camp;
        this.heart = this.at = heart;
        this.lot = null;
    }

    CampPiece(LegionCamps.Kind kind, long camp, BlockPos heart, LegionCamps.Lot lot, int y) {
        super(CampModule.LOT.get(), 0, new BoundingBox(heart.getX() + lot.dx() - lot.half() - 2, y - 14, heart.getZ() + lot.dz() - lot.half() - 2,
                heart.getX() + lot.dx() + lot.half() + 2, y + 18, heart.getZ() + lot.dz() + lot.half() + 2));
        this.kind = kind;
        this.camp = camp;
        this.heart = heart;
        this.lot = lot;
        this.at = new BlockPos(heart.getX() + lot.dx(), y, heart.getZ() + lot.dz());
    }

    CampPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(CampModule.LOT.get(), tag);
        kind = LegionCamps.Kind.valueOf(tag.getStringOr("Kind", "MARCH"));
        camp = tag.getLongOr("Camp", 0);
        heart = BlockPos.of(tag.getLongOr("Heart", 0));
        at = BlockPos.of(tag.getLongOr("At", 0));
        String part = tag.getStringOr("Part", "");
        lot = part.isEmpty() ? null : new LegionCamps.Lot(part, at.getX() - heart.getX(), at.getZ() - heart.getZ(), tag.getIntOr("Half", 3),
                Direction.from2DDataValue(tag.getIntOr("Front", 0)), tag.getLongOr("Seed", 0));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("Kind", kind.name());
        tag.putLong("Camp", camp);
        tag.putLong("Heart", heart.asLong());
        tag.putLong("At", at.asLong());
        if (lot == null) return;
        tag.putString("Part", lot.part());
        tag.putInt("Half", lot.half());
        tag.putInt("Front", lot.front().get2DDataValue());
        tag.putLong("Seed", lot.seed());
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator, RandomSource random, BoundingBox clip, ChunkPos chunk, BlockPos reference) {
        if (lot == null) LegionCamps.trample(level, heart, kind, camp, clip);
        else if (clip.isInside(new BlockPos(at.getX(), clip.minY(), at.getZ()))) LegionCamps.build(level, kind, camp, lot, at, heart);
    }
}
