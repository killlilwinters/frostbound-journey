package dev.frostbound.works;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.Frostbound;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** How far the Confectionery Works have been brought back to life, and by whom. */
public final class WorksData extends SavedData {
    /** In the order in which one usually gets there. None of them is ever undone. */
    public enum Step { STEAM, GOBLINS, THAWED, VAULT, EXPRESS }

    private static final Codec<WorksData> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.INT.optionalFieldOf("steps", 0).forGetter(d -> d.steps),
        UUIDUtil.CODEC.listOf().optionalFieldOf("crew", List.of()).forGetter(d -> new ArrayList<>(d.crew))).apply(i, WorksData::new));
    private static final SavedDataType<WorksData> TYPE = new SavedDataType<>(Frostbound.id("confectionery_works"), WorksData::new, CODEC);

    private int steps;
    private final Set<UUID> crew = new HashSet<>();

    public WorksData() {}

    private WorksData(int steps, List<UUID> crew) {
        this.steps = steps;
        this.crew.addAll(crew);
    }

    public static WorksData get(MinecraftServer server) { return server.getDataStorage().computeIfAbsent(TYPE); }

    public boolean done(Step step) { return (steps & 1 << step.ordinal()) != 0; }

    /** False if that had been done before. */
    public boolean mark(Step step) {
        if (done(step)) return false;
        steps |= 1 << step.ordinal();
        setDirty();
        return true;
    }

    public void join(UUID player) { if (crew.add(player)) setDirty(); }
    public int crew() { return crew.size(); }

    /** As if nobody had ever been there: for the tests and the debug command. */
    void forget() {
        steps = 0;
        crew.clear();
        setDirty();
    }
}
