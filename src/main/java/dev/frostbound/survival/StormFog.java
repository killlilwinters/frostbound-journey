package dev.frostbound.survival;

import net.minecraft.util.Mth;

/**
 * How far one sees in a blizzard. Only the numbers, without anything of the client, so that they can be tested.
 *
 * @param start where the fog begins, in blocks from the camera
 * @param end   where nothing can be seen any more
 */
public record StormFog(float start, float end) {
    /** Blocks around the camera that stay crisp in a whiteout: enough to fight in. */
    public static final float NEAR_CLEAR = 7.0F;
    /** Where the game's own fog ends on a clear day. */
    private static final float CLEAR_DAY = 1024.0F;

    /**
     * Mods that switch the game's own fog off (Distant Horizons does) push it trillions of blocks away. Nothing can be blended with such a number: it swallows ours,
     * and in a full storm both ends of the fog came out at 0, which hid everything down to the block in front of one's nose. So the fog we start from is never further away than matters.
     *
     * @param strength 0 for no storm at all, 1 for the thick of it
     * @param start    where the fog would begin without the storm
     * @param end      where it would end
     * @param sight    how far one sees in the thick of it
     * @param edge     how far away the last drawn chunks are
     */
    public static StormFog of(float strength, float start, float end, float sight, float edge) {
        float clearStart = Math.min(start, edge);
        float clearEnd = Math.min(end, edge + CLEAR_DAY);
        return new StormFog(Mth.lerp(strength, clearStart, NEAR_CLEAR), Mth.lerp(strength, clearEnd, Math.min(clearEnd, sight)));
    }

    /** 0..1, how much of the fog lies over something that far away. */
    public float over(float distance) {
        if (distance <= start) return 0.0F;
        return distance >= end ? 1.0F : (distance - start) / (end - start);
    }
}
