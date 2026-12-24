package dev.frostbound.keeper;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.Frostbound;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Where the one cathedral of this world stands, and how far its guests have come. The place is found once and then kept, whatever later versions would choose. */
public final class CathedralData extends SavedData {
    /** @param lie the middle of the village as u, v and the height of the ground there, as the builders want it */
    public record Stand(BlockPos heart, Direction front, List<Integer> lie, long seed) {
        static final Codec<Stand> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockPos.CODEC.fieldOf("heart").forGetter(Stand::heart),
            Direction.CODEC.fieldOf("front").forGetter(Stand::front),
            Codec.INT.listOf(3, 3).fieldOf("village").forGetter(Stand::lie),
            Codec.LONG.fieldOf("seed").forGetter(Stand::seed)).apply(i, Stand::new));
    }

    private static final Codec<CathedralData> CODEC = RecordCodecBuilder.create(i -> i.group(
        Stand.CODEC.optionalFieldOf("stand").forGetter(d -> d.stand),
        Codec.BOOL.optionalFieldOf("searched", false).forGetter(d -> d.searched),
        Codec.BOOL.optionalFieldOf("south_anchor_broken", false).forGetter(d -> d.south),
        Codec.BOOL.optionalFieldOf("north_anchor_broken", false).forGetter(d -> d.north),
        Codec.BOOL.optionalFieldOf("keeper_fallen", false).forGetter(d -> d.fallen),
        Codec.INT.optionalFieldOf("sparks_lit", 0).forGetter(d -> d.sparks)).apply(i, CathedralData::new));
    private static final SavedDataType<CathedralData> TYPE = new SavedDataType<>(Frostbound.id("cathedral"), CathedralData::new, CODEC);

    private Optional<Stand> stand = Optional.empty();
    private boolean searched, south, north, fallen;
    private int sparks;

    public CathedralData() {}

    private CathedralData(Optional<Stand> stand, boolean searched, boolean south, boolean north, boolean fallen, int sparks) {
        this.stand = stand;
        this.searched = searched;
        this.south = south;
        this.north = north;
        this.fallen = fallen;
        this.sparks = sparks;
    }

    public static CathedralData get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public Optional<Stand> stand() { return stand; }
    /** False in a world that has never been asked; true with no place in one that has no room for a cathedral. */
    public boolean searched() { return searched; }
    /** Whether the anchor in this tower still holds its chain. */
    public boolean holds(boolean southern) { return !(southern ? south : north); }
    public int chains() { return (south ? 0 : 1) + (north ? 0 : 1); }
    public boolean fallen() { return fallen; }
    public int sparks() { return sparks; }

    public void settle(Optional<Stand> where) {
        stand = where;
        searched = true;
        setDirty();
    }

    public void letGo(boolean southern) {
        if (southern) south = true;
        else north = true;
        setDirty();
    }

    /** Puts both chains back, for the debug command. */
    public void seal() {
        south = north = fallen = false;
        setDirty();
    }

    /** For the tests: as if none of this had happened. */
    void forget(Optional<Stand> where) {
        stand = where;
        south = north = fallen = false;
        sparks = 0;
        setDirty();
    }

    public void fall() {
        fallen = true;
        setDirty();
    }

    public void light() {
        sparks++;
        setDirty();
    }
}
