package dev.frostbound.citadel;

import dev.frostbound.Frostbound;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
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

    /** Those of them who are here, in whatever world: some have fallen and wake up at home. */
    public static List<ServerPlayer> online(MinecraftServer server, Set<UUID> who) {
        return server.getPlayerList().getPlayers().stream().filter(p -> who.contains(p.getUUID())).toList();
    }

    /** Whether somebody has done this before. */
    public static boolean has(ServerPlayer player, String name) {
        var advancement = player.level().getServer().getAdvancements().get(Frostbound.id("story/" + name));
        return advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
    }

    private Advances() {}
}
