package dev.frostbound.entity.client;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * How one creature gets from one animation into the next. GeckoLib holds the new one back until it has blended into it; by then the server is four ticks ahead, every blow lands before one
 * sees it, and no animation gets to its end. Here the new one runs at once, and the last pose of the old one, steps and all, fades out over it.
 */
final class Fade {
    private static final int TICKS = 4, EACH = 9;
    /** If nobody has seen it for so many ticks, nobody knows how it stood. */
    private static final int FORGETS = 5;

    /** What a creature does: which animation, and for the how manyth time. */
    record Plays(Object animation, int run) {}

    private @Nullable BakedGeoModel model;
    private GeoBone[] all = {};
    private float[] old = {}, last = {};
    private @Nullable Object plays;
    private float since = Float.NEGATIVE_INFINITY, seen = Float.NEGATIVE_INFINITY;

    /** @param playing what it does now: another one than last time, and it begins to fade
     *  @param now     in ticks, and parts of a tick */
    void pose(RenderPassInfo<?> pass, BoneSnapshots bones, Object playing, float now) {
        if (pass.model() != model) begin(pass.model());
        if (!playing.equals(plays)) {
            since = now >= seen && now - seen < FORGETS ? now : Float.NEGATIVE_INFINITY;
            plays = playing;
            System.arraycopy(last, 0, old, 0, last.length);
        }
        seen = now;
        float t = Math.clamp((now - since) / TICKS, 0, 1), much = t * t * (3 - 2 * t);
        for (int k = 0; k < all.length; k++) {
            BoneSnapshot bone = bones.get(all[k]);
            int at = k * EACH;
            if (much < 1) mix(bone, at, much);
            last[at] = bone.getRotX();
            last[at + 1] = bone.getRotY();
            last[at + 2] = bone.getRotZ();
            last[at + 3] = bone.getTranslateX();
            last[at + 4] = bone.getTranslateY();
            last[at + 5] = bone.getTranslateZ();
            last[at + 6] = bone.getScaleX();
            last[at + 7] = bone.getScaleY();
            last[at + 8] = bone.getScaleZ();
        }
    }

    /** What was not there before grows where it is going to be, and what is no longer there shrinks where it was. */
    private void mix(BoneSnapshot bone, int at, float much) {
        boolean comes = old[at + 6] + old[at + 7] + old[at + 8] < 0.01F, goes = bone.getScaleX() + bone.getScaleY() + bone.getScaleZ() < 0.01F;
        float way = comes ? 1 : goes ? 0 : much;
        bone.setRotation(round(old[at], bone.getRotX(), way), round(old[at + 1], bone.getRotY(), way), round(old[at + 2], bone.getRotZ(), way));
        bone.setTranslation(Mth.lerp(way, old[at + 3], bone.getTranslateX()), Mth.lerp(way, old[at + 4], bone.getTranslateY()), Mth.lerp(way, old[at + 5], bone.getTranslateZ()));
        bone.setScale(Mth.lerp(much, old[at + 6], bone.getScaleX()), Mth.lerp(much, old[at + 7], bone.getScaleY()), Mth.lerp(much, old[at + 8], bone.getScaleZ()));
    }

    /** The short way round. */
    private static float round(float from, float to, float much) {
        float off = to - from;
        off -= Mth.TWO_PI * Math.round(off / Mth.TWO_PI);
        return to - off * (1 - much);
    }

    private void begin(BakedGeoModel model) {
        this.model = model;
        List<GeoBone> found = new ArrayList<>();
        for (GeoBone one : model.topLevelBones()) collect(one, found);
        all = found.toArray(GeoBone[]::new);
        old = new float[all.length * EACH];
        last = new float[all.length * EACH];
        seen = Float.NEGATIVE_INFINITY;
        plays = null;
    }

    private static void collect(GeoBone bone, List<GeoBone> into) {
        into.add(bone);
        for (GeoBone one : bone.children()) collect(one, into);
    }
}
