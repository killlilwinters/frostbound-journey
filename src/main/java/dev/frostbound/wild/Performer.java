package dev.frostbound.wild;

import com.geckolib.animatable.GeoEntity;
import net.minecraft.server.level.ServerLevel;

/** A creature with acts: the scene of a fairy-tale animal, the special attack of a monster. {@link WildAnimal} and {@link WildMonster} are ready to use; whoever has to extend another class of the game (a spider, a
 * slime) implements this with an {@link Acts} of its own. */
public interface Performer extends GeoEntity {
    Acts acts();

    /** Every tick of an act on the server, {@code gone} = 0, 1, 2 ... {@link Act#ticks()} - 1. Particles, sounds, blows and the next act belong here. */
    default void onAct(ServerLevel level, Act act, int gone) {}

    /** The act has run its whole length. A new act may be started from here: this is how scenes of several parts are made. */
    default void onActEnd(ServerLevel level, Act act) {}

    /**
     * Is everything this act takes still there: the candle, the water, the tree, the partner, whoever it is done to? Asked every {@value Acts#ASKED} ticks for as long as it lasts, not at its beginning. If not, it breaks off then and
     * there, and {@link #brokenOff} is called: nobody plays with something that is gone.
     */
    default boolean goesOn(ServerLevel level, Act act, int gone) { return true; }

    /** Something it takes was gone in the middle of the act. {@link #onActEnd} is not called. What it still has in its hands, and whoever it holds, it has to let go of here. */
    default void brokenOff(ServerLevel level, Act act) {}

    /** Begins what this creature is known for, if everything it takes is here (water it can get to, a second one, a target). If it has to walk there first, the scene begins when it has arrived ({@link Errand}).
     * False, and nothing has happened, if not. {@code /frostbound scene} asks for it too. */
    boolean perform(ServerLevel level);
}
