package dev.frostbound.core;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.Frostbound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Server-wide persistent state for the curse/liberation arc. Saved in {@code <world>/data/frostbound/world_state.dat}.
 */
public final class FrostboundWorldData extends SavedData {
    public static final Codec<FrostboundWorldData> CODEC = RecordCodecBuilder.create(i -> i.group(
            WorldState.CODEC.optionalFieldOf("state", WorldState.CURSED_WINTER).forGetter(d -> d.state),
            Codec.LONG.optionalFieldOf("last_seen_day", 1L).forGetter(d -> d.lastSeenDay),
            Codec.BOOL.optionalFieldOf("blizzard_active", false).forGetter(d -> d.blizzardActive),
            Codec.LONG.optionalFieldOf("blizzard_rolled_for_day", 0L).forGetter(d -> d.blizzardRolledForDay),
            Codec.INT.optionalFieldOf("celebration_nights_left", 0).forGetter(d -> d.celebrationNightsLeft),
            Codec.LONG.optionalFieldOf("liberated_on_day", 0L).forGetter(d -> d.liberatedOnDay),
            Codec.BOOL.optionalFieldOf("news_spread", false).forGetter(d -> d.newsSpread),
            Codec.LONG.optionalFieldOf("last_celebration", 0L).forGetter(d -> d.lastCelebration)
        ).apply(i, FrostboundWorldData::new));

    public static final SavedDataType<FrostboundWorldData> TYPE =
        new SavedDataType<>(Frostbound.id("world_state"), FrostboundWorldData::new, CODEC);

    private WorldState state = WorldState.CURSED_WINTER;
    private long lastSeenDay = 1L;
    private boolean blizzardActive;
    private long blizzardRolledForDay;
    private int celebrationNightsLeft;
    private long liberatedOnDay;
    /** Whether someone has brought the news home to the Overworld yet. */
    private boolean newsSpread;
    /** The day of the festive night that is under way, or 0. */
    private long lastCelebration;

    public FrostboundWorldData() {}

    private FrostboundWorldData(WorldState state, long lastSeenDay, boolean blizzardActive, long blizzardRolledForDay,
                                int celebrationNightsLeft, long liberatedOnDay, boolean newsSpread, long lastCelebration) {
        this.state = state;
        this.lastSeenDay = lastSeenDay;
        this.blizzardActive = blizzardActive;
        this.blizzardRolledForDay = blizzardRolledForDay;
        this.celebrationNightsLeft = celebrationNightsLeft;
        this.liberatedOnDay = liberatedOnDay;
        this.newsSpread = newsSpread;
        this.lastCelebration = lastCelebration;
    }

    public static FrostboundWorldData get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public WorldState state() { return state; }
    public boolean isSantaRescued() { return state.liberated(); }
    public long lastSeenDay() { return lastSeenDay; }
    public boolean blizzardActive() { return blizzardActive; }
    public long blizzardRolledForDay() { return blizzardRolledForDay; }
    public int celebrationNightsLeft() { return celebrationNightsLeft; }
    public long liberatedOnDay() { return liberatedOnDay; }
    public boolean newsSpread() { return newsSpread; }
    public long lastCelebration() { return lastCelebration; }

    public void setState(WorldState state) {
        if (this.state != state) {
            this.state = state;
            setDirty();
        }
    }

    public void setLastSeenDay(long day) {
        if (lastSeenDay != day) {
            lastSeenDay = day;
            setDirty();
        }
    }

    public void setBlizzard(boolean active, long rolledForDay) {
        if (blizzardActive != active || blizzardRolledForDay != rolledForDay) {
            blizzardActive = active;
            blizzardRolledForDay = rolledForDay;
            setDirty();
        }
    }

    public void setCelebrationNightsLeft(int nights) {
        if (celebrationNightsLeft != nights) {
            celebrationNightsLeft = nights;
            setDirty();
        }
    }

    public void setNewsSpread() {
        newsSpread = true;
        setDirty();
    }

    public void setLastCelebration(long day) {
        if (lastCelebration != day) {
            lastCelebration = day;
            setDirty();
        }
    }

    /** Flip the world to LIBERATED_NEW_YEAR permanently. Returns false if it already was. */
    public boolean liberate(long onDay, int celebrationNights) {
        if (state.liberated()) return false;
        state = WorldState.LIBERATED_NEW_YEAR;
        liberatedOnDay = onDay;
        celebrationNightsLeft = celebrationNights;
        blizzardActive = false;
        setDirty();
        return true;
    }
}
