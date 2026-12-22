package dev.frostbound.citadel;

import dev.frostbound.Frostbound;
import java.util.Collection;
import net.minecraft.server.level.ServerPlayer;

/** Hands out the story advancements that no vanilla trigger can see. */
public final class Advances {
    public static void grant(Collection<ServerPlayer> players, String name) {
        for (ServerPlayer player : players) {
            var advancement = player.level().getServer().getAdvancements().get(Frostbound.id("story/" + name));
            if (advancement == null) continue;
            for (String criterion : player.getAdvancements().getOrStartProgress(advancement).getRemainingCriteria()) {
                player.getAdvancements().award(advancement, criterion);
            }
        }
    }

    private Advances() {}
}
