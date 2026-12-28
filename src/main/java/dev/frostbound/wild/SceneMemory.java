package dev.frostbound.wild;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.registry.ModAttachments;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

/**
 * Which scenes somebody has seen, how often and when for the last time. It keeps them rare: between any two there is a good while, and the same one comes again only after days, later each time. Only what an animal does
 * by itself goes by this; whoever feeds one or hands it something gets what they asked for.
 *
 * @param quiet game time before which nothing is played for this one
 */
public record SceneMemory(long quiet, Map<String, Scene> seen) {
    public static final SceneMemory NONE = new SceneMemory(0, Map.of());
    /** Between any two scenes: a whole day. While one is on its way there is not to be a second one. */
    static final int BETWEEN = 24000, ON_THE_WAY = 700;
    /** The same one again: after five days, then after ten, then after fifteen, and so on. */
    static final int AGAIN = 5 * 24000, MOST = 8;

    public record Scene(long last, int times) {
        static final Codec<Scene> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("last").forGetter(Scene::last), Codec.INT.fieldOf("times").forGetter(Scene::times)).apply(i, Scene::new));

        boolean faded(long now) { return now - last >= (long) AGAIN * Math.min(times, MOST); }
    }

    public static final MapCodec<SceneMemory> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.LONG.optionalFieldOf("quiet", 0L).forGetter(SceneMemory::quiet),
            Codec.unboundedMap(Codec.STRING, Scene.CODEC).optionalFieldOf("seen", Map.of()).forGetter(SceneMemory::seen)).apply(i, SceneMemory::new));

    SceneMemory with(String who, long now) {
        Map<String, Scene> all = new HashMap<>(seen);
        all.merge(who, new Scene(now, 1), (old, fresh) -> new Scene(now, old.times + 1));
        return new SceneMemory(now + BETWEEN, Map.copyOf(all));
    }

    boolean longs(String who, long now) {
        Scene scene = seen.get(who);
        return scene == null || scene.faded(now);
    }

    /** Is it time for one of these to show what it can do? Everybody near has had their rest from scenes, and for one of them at least it is new, or as good as new. */
    static boolean due(Mob one, double near) {
        List<Player> all = audience(one, near);
        long now = one.level().getGameTime();
        String who = name(one);
        return all.stream().noneMatch(p -> now < of(p).quiet) && all.stream().anyMatch(p -> of(p).longs(who, now));
    }

    /** It has set out. If nothing comes of it, nobody has seen anything. */
    static void expected(Mob one, double near) {
        long until = one.level().getGameTime() + ON_THE_WAY;
        for (Player p : audience(one, near)) p.setData(ModAttachments.SCENE_MEMORY, new SceneMemory(Math.max(until, of(p).quiet), of(p).seen));
    }

    /** It has begun. */
    static void seen(Mob one, double near) {
        for (Player p : audience(one, near)) p.setData(ModAttachments.SCENE_MEMORY, of(p).with(name(one), one.level().getGameTime()));
    }

    static SceneMemory of(Player player) { return player.getData(ModAttachments.SCENE_MEMORY); }

    private static String name(Mob one) { return BuiltInRegistries.ENTITY_TYPE.getKey(one.getType()).toString(); }

    private static List<Player> audience(Mob one, double near) { return one.level().players().stream().filter(p -> p.isAlive() && !p.isSpectator() && p.distanceToSqr(one) < near * near).map(p -> (Player) p).toList(); }
}
