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
 * What a player can learn about living in the winter, for experience levels. Four paths of four skills each; a skill opens at rank II of
 * the one before it, and the last of a path has a single rank.
 */
public enum WinterSkill implements StringRepresentable {
    THICK_SKIN(Path.COLD, 0, 8, 3, 5, 8, 12, 16),
    WARM_BLOOD(Path.COLD, 0, 20, 5, 9, 14),
    LONG_EMBER(Path.COLD, 0, 20, 8, 13, 19),
    HUDDLE(Path.COLD, 0, 10, 30),

    SNOW_LEGS(Path.TRAIL, 0, 5, 3, 5, 8),
    SOFT_LANDING(Path.TRAIL, 3, 1, 5, 9, 14),
    SECOND_WIND(Path.TRAIL, 0, 20, 8, 13, 19),
    STORM_EYES(Path.TRAIL, 0, 1, 30),

    QUICK_HANDS(Path.CRAFT, 0, 15, 3, 5, 8),
    STAR_FINDER(Path.CRAFT, 0, 10, 5, 9, 14),
    SWEET_TOOTH(Path.CRAFT, 0, 25, 8, 13, 19),
    BEEN_GOOD(Path.CRAFT, 0, 50, 30),

    STOUT_HEART(Path.COURAGE, 0, 1, 3, 5, 8, 12, 16),
    SNOWBALL_ARM(Path.COURAGE, 0, 1, 5, 9, 14),
    ICEBREAKER(Path.COURAGE, 0, 10, 8, 13, 19),
    LAST_CANDLE(Path.COURAGE, 0, 3, 30);

    public enum Path {
        COLD, TRAIL, CRAFT, COURAGE;

        public String key() { return "skill.frostbound.path." + name().toLowerCase(Locale.ROOT); }
    }

    /** From this rank on the next skill of the path can be learned. */
    public static final int OPENS_NEXT = 2;
    public static final int MOST_RANKS = 5;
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

    /** The last of its path. */
    public boolean crowns() { return prices.length == 1; }

    /** The place in its path, from 0. */
    public int step() { return ordinal() % 4; }

    public @Nullable WinterSkill before() { return step() == 0 ? null : ALL[ordinal() - 1]; }

    /** Levels for this rank, from 1. */
    public int price(int rank) { return Math.max(1, (int) Math.round(prices[rank - 1] * FrostboundConfig.SERVER.skillPriceMultiplier.get())); }

    public int value(int rank) { return base + worth * rank; }

    public String key() { return "skill.frostbound." + getSerializedName(); }

    @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
}
