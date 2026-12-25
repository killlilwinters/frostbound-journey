package dev.frostbound.cotton;

import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.material.MapColor;

/** What spun sugar comes in. There is no blue one. */
public enum Flavor implements StringRepresentable {
    PINK(0xE6A6C1, MapColor.COLOR_PINK), LILAC(0xCAB8E5, MapColor.TERRACOTTA_WHITE), LEMON(0xEFDBA2, MapColor.SAND);

    public final int rgb;
    final MapColor map;

    Flavor(int rgb, MapColor map) {
        this.rgb = rgb;
        this.map = map;
    }

    @Override public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }

    public static Flavor any(RandomSource random) { return values()[random.nextInt(values().length)]; }
}
