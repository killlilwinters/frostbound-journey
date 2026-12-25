package dev.frostbound.gift;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;

/** What somebody has unwrapped of late, the newest last: the surprises themselves, and the things and variations that were in them. */
public record GiftMemory(List<String> events, List<String> things) {
    public static final GiftMemory NONE = new GiftMemory(List.of(), List.of());
    /** So many surprises are kept, the youngest of which do not come again at all. */
    static final int EVENTS = 26, FRESH = 14, THINGS = 72;

    public static final MapCodec<GiftMemory> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.listOf().optionalFieldOf("events", List.of()).forGetter(GiftMemory::events),
            Codec.STRING.listOf().optionalFieldOf("things", List.of()).forGetter(GiftMemory::things)).apply(i, GiftMemory::new));

    GiftMemory with(String event, List<String> what) {
        return new GiftMemory(grown(events, List.of(event), EVENTS), grown(things, what, THINGS));
    }

    private static List<String> grown(List<String> old, List<String> more, int most) {
        List<String> all = new ArrayList<>(old);
        all.removeAll(more);
        all.addAll(more);
        return List.copyOf(all.subList(Math.max(0, all.size() - most), all.size()));
    }

    /** How long ago this one was unwrapped, counted in presents. The last one is 0. */
    int ago(String event) {
        int at = events.lastIndexOf(event);
        return at < 0 ? Integer.MAX_VALUE : events.size() - 1 - at;
    }

    /** How much of its usual chance it has: none while it is fresh in the mind, little for a while after. */
    double chance(String event) {
        int ago = ago(event);
        return ago < FRESH ? 0 : ago < EVENTS ? 0.25 : 1;
    }

    /** How long ago this thing turned up, the same way. */
    int since(String thing) {
        int at = things.lastIndexOf(thing);
        return at < 0 ? Integer.MAX_VALUE : things.size() - 1 - at;
    }
}
