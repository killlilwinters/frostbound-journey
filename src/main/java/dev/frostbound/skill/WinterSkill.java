package dev.frostbound.skill;

import com.mojang.serialization.Codec;
import dev.frostbound.config.FrostboundConfig;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import org.jspecify.annotations.Nullable;

/**
 * What a player can learn about living in the winter, for experience levels. Every path begins with one skill and parts into two lanes of four.
 * Both lanes can be walked up to the signpost behind their first skill. There one has to choose: whoever goes on in one lane closes the other.
 * A skill opens at rank II of the one before it, or at its only rank.
 */
public enum WinterSkill implements StringRepresentable {
    THICK_SKIN(Path.COLD, 0, 8, 3, 5, 8, 12, 16),
    WARM_BLOOD(Path.COLD, 0, 20, 5, 9, 14),
    WALKING_STOVE(Path.COLD, 0, 30, 13),
    HUDDLE(Path.COLD, 0, 10, 19),
    FIRE_KEEPER(Path.COLD, 0, 10, 26),
    LONG_EMBER(Path.COLD, 0, 20, 5, 9, 14),
    ICE_BATHER(Path.COLD, 0, 1, 13),
    STAMP_YOUR_FEET(Path.COLD, 0, 2, 19),
    SNOW_FOX(Path.COLD, 0, 80, 26),

    SNOW_LEGS(Path.TRAIL, 0, 5, 3, 5, 8),
    SECOND_WIND(Path.TRAIL, 0, 20, 5, 9, 14),
    KEEN_EARS(Path.TRAIL, 0, 24, 13),
    STORM_EYES(Path.TRAIL, 0, 1, 19),
    TRAIL_BREAKER(Path.TRAIL, 0, 16, 26),
    SOFT_LANDING(Path.TRAIL, 3, 1, 5, 9, 14),
    WARM_SADDLE(Path.TRAIL, 0, 50, 13),
    SLEIGH_BELLS(Path.TRAIL, 0, 128, 19),
    SLEIGH_DRIVER(Path.TRAIL, 0, 25, 26),

    QUICK_HANDS(Path.CRAFT, 0, 15, 3, 5, 8),
    STAR_FINDER(Path.CRAFT, 0, 10, 5, 9, 14),
    STEADY_HAND(Path.CRAFT, 0, 1, 13),
    SNOW_MASON(Path.CRAFT, 0, 2, 19),
    TOYMAKER(Path.CRAFT, 0, 50, 26),
    SWEET_TOOTH(Path.CRAFT, 0, 25, 5, 9, 14),
    BEEN_GOOD(Path.CRAFT, 0, 50, 13),
    SWEET_BRIBE(Path.CRAFT, 0, 10, 19),
    SANTAS_HELPER(Path.CRAFT, 0, 1, 26),

    STOUT_HEART(Path.COURAGE, 0, 1, 3, 5, 8, 12, 16),
    SNOWBALL_ARM(Path.COURAGE, 0, 1, 5, 9, 14),
    FACE_FULL_OF_SNOW(Path.COURAGE, 0, 3, 13),
    FIRE_ARROWS(Path.COURAGE, 0, 5, 19),
    LONG_SHOT(Path.COURAGE, 0, 40, 26),
    ICEBREAKER(Path.COURAGE, 0, 10, 5, 9, 14),
    OVER_HERE(Path.COURAGE, 0, 12, 13),
    LAST_CANDLE(Path.COURAGE, 0, 3, 19),
    AVALANCHE(Path.COURAGE, 0, 12, 26);

    public enum Path {
        COLD, TRAIL, CRAFT, COURAGE;

        public String key() { return "skill.frostbound.path." + name().toLowerCase(Locale.ROOT); }

        /** The root is 0, then come the two lanes one after the other. */
        public WinterSkill skill(int place) { return ALL[ordinal() * PLACES + place]; }
    }

    /** From this rank on the next skill of the path can be learned. */
    public static final int OPENS_NEXT = 2;
    public static final int MOST_RANKS = 5;
    /** The root and two lanes of {@link #LANE}; the signpost stands before the step {@link #FORK}. */
    public static final int LANE = 4, PLACES = 1 + 2 * LANE, STEPS = 1 + LANE, FORK = 2;
    public static final Codec<WinterSkill> CODEC = StringRepresentable.fromEnum(WinterSkill::values);
    private static final WinterSkill[] ALL = values();
    public static final StreamCodec<ByteBuf, WinterSkill> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(i -> ALL[Math.floorMod(i, ALL.length)], Enum::ordinal);

    public final Path path;
    /** What one has without the skill, and what every rank adds to it: percent, seconds, blocks, hearts. */
    public final int base, worth;
    private final int[] prices;

    WinterSkill(Path path, int base, int worth, int... prices) {
        this.path = path;
        this.base = base;
        this.worth = worth;
        this.prices = prices;
    }

    public int ranks() { return prices.length; }

    private int place() { return ordinal() % PLACES; }

    /** How far along the path it is, from 0. */
    public int step() { return place() == 0 ? 0 : (place() - 1) % LANE + 1; }

    /** 0 or 1; the root lies before both. */
    public int lane() { return place() == 0 ? 0 : (place() - 1) / LANE; }

    /** The last of its lane. */
    public boolean crowns() { return step() == LANE; }

    /** Whether it lies behind the signpost, where only one lane can be walked. */
    public boolean chosen() { return step() >= FORK; }

    public @Nullable WinterSkill before() { return step() == 0 ? null : step() == 1 ? path.skill(0) : ALL[ordinal() - 1]; }

    /** Levels for this rank, from 1. */
    public int price(int rank) { return Math.max(1, (int) Math.round(prices[rank - 1] * FrostboundConfig.SERVER.skillPriceMultiplier.get())); }

    public int value(int rank) { return base + worth * rank; }

    public String key() { return "skill.frostbound." + getSerializedName(); }

    @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
}
