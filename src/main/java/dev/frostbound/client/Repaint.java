package dev.frostbound.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.util.ARGB;
import net.minecraft.util.ExtraCodecs;

/**
 * Recolours an existing texture with a few colour rules while it loads, so the Frozen Nether keeps vanilla's pixel art, contrast and
 * animations and no copied picture has to ship with the mod. The rules are tuned in tools/nether/frozen.py, which computes the same thing.
 */
public record Repaint(List<Rule> rules) {
    public static final Codec<Repaint> CODEC = Rule.CODEC.listOf().xmap(Repaint::new, Repaint::rules);

    /**
     * Pixels whose hue (degrees, may wrap past 360), saturation and brightness fit are painted along the ramp according to their brightness
     * within {@code light}. {@code keep} mixes some of the old colour back in. The first rule that fits wins.
     */
    public record Rule(List<Float> hue, List<Float> saturation, List<Float> only, List<Float> light, List<Integer> ramp, float keep) {
        private static final Codec<List<Float>> RANGE = Codec.FLOAT.listOf(2, 2);
        static final Codec<Rule> CODEC = RecordCodecBuilder.create(i -> i.group(
                RANGE.fieldOf("hue").forGetter(Rule::hue),
                RANGE.fieldOf("saturation").forGetter(Rule::saturation),
                RANGE.optionalFieldOf("only", List.of(0F, 1F)).forGetter(Rule::only),
                RANGE.fieldOf("light").forGetter(Rule::light),
                ExtraCodecs.STRING_RGB_COLOR.listOf(2, 16).fieldOf("ramp").forGetter(Rule::ramp),
                Codec.FLOAT.optionalFieldOf("keep", 0F).forGetter(Rule::keep)).apply(i, Rule::new));

        boolean fits(float h, float s, float l) {
            float from = hue.get(0), to = hue.get(1);
            return (from <= to ? h >= from && h <= to : h >= from || h <= to) && inside(s, saturation) && inside(l, only);
        }

        int paint(int argb, float l) {
            float at = Math.clamp((l - light.get(0)) / (light.get(1) - light.get(0)), 0F, 1F) * (ramp.size() - 1);
            int i = Math.min(ramp.size() - 2, (int)at);
            int a = ramp.get(i), b = ramp.get(i + 1);
            return ARGB.color(ARGB.alpha(argb), channel(ARGB.red(a), ARGB.red(b), at - i, ARGB.red(argb)),
                    channel(ARGB.green(a), ARGB.green(b), at - i, ARGB.green(argb)), channel(ARGB.blue(a), ARGB.blue(b), at - i, ARGB.blue(argb)));
        }

        private int channel(int a, int b, float t, int old) {
            return Math.round((a + (b - a) * t) * (1 - keep) + old * keep);
        }

        private static boolean inside(float value, List<Float> range) {
            return value >= range.get(0) && value <= range.get(1);
        }
    }

    public int paint(int argb) {
        if (ARGB.alpha(argb) == 0) return argb;
        float r = ARGB.red(argb) / 255F, g = ARGB.green(argb) / 255F, b = ARGB.blue(argb) / 255F;
        float max = Math.max(r, Math.max(g, b)), range = max - Math.min(r, Math.min(g, b));
        float hue = range == 0 ? 0 : 60 * (max == r ? (g - b) / range : max == g ? 2 + (b - r) / range : 4 + (r - g) / range);
        if (hue < 0) hue += 360;
        float saturation = max == 0 ? 0 : range / max, light = 0.299F * r + 0.587F * g + 0.114F * b;
        for (var rule : rules) if (rule.fits(hue, saturation, light)) return rule.paint(argb, light);
        return argb;
    }

    public void apply(NativeImage image) {
        for (int y = 0; y < image.getHeight(); y++)
            for (int x = 0; x < image.getWidth(); x++) image.setPixel(x, y, paint(image.getPixel(x, y)));
    }

    /** Pixels of the overlay replace those of the image; an almost invisible one (alpha 1) erases. */
    static void layOver(NativeImage image, NativeImage overlay) {
        for (int y = 0; y < Math.min(image.getHeight(), overlay.getHeight()); y++)
            for (int x = 0; x < Math.min(image.getWidth(), overlay.getWidth()); x++) {
                int pixel = overlay.getPixel(x, y);
                if (ARGB.alpha(pixel) > 0) image.setPixel(x, y, ARGB.alpha(pixel) > 1 ? pixel : 0);
            }
    }
}
