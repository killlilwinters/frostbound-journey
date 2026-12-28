package dev.frostbound.wild;

import com.geckolib.animation.RawAnimation;

/**
 * Something a creature does with its whole body for a while: one animation, held on its last frame, and how many ticks it takes. A test compares the two, so
 * {@code ticks} is the length of the animation times twenty. While a {@code still} act lasts the creature neither walks nor looks about.
 */
public record Act(String animation, int ticks, boolean still, boolean loops, RawAnimation played) {
    public static Act still(String animation, int ticks) { return new Act(animation, ticks, true, false, RawAnimation.begin().thenPlayAndHold(animation)); }

    /** It goes on walking and looking while it does this. */
    public static Act moving(String animation, int ticks) { return new Act(animation, ticks, false, false, RawAnimation.begin().thenPlayAndHold(animation)); }

    /** An animation that loops for as long as the act lasts. */
    public static Act looping(String animation, int ticks, boolean still) { return new Act(animation, ticks, still, true, RawAnimation.begin().thenLoop(animation)); }
}
