package dev.frostbound.citadel;

import com.mojang.serialization.Codec;
import dev.frostbound.Frostbound;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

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

    /** To those of them who are here, in whatever world: some have fallen and wake up at home. Whoever has left the game finds it when they come back. */
    public static void grant(MinecraftServer server, Set<UUID> who, String name) {
        Owed owed = server.getDataStorage().computeIfAbsent(Owed.TYPE);
        for (UUID id : who) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null) grant(List.of(player), name);
            else if (owed.names.computeIfAbsent(id, k -> new ArrayList<>()).add(name)) owed.setDirty();
        }
    }

    static void init(IEventBus bus) {
        bus.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) back(player);
        });
    }

    static void back(ServerPlayer player) {
        Owed owed = player.level().getServer().getDataStorage().computeIfAbsent(Owed.TYPE);
        List<String> names = owed.names.remove(player.getUUID());
        if (names == null) return;
        owed.setDirty();
        names.forEach(name -> grant(List.of(player), name));
    }

    /** What somebody has earned who was not there at that moment. */
    private static final class Owed extends SavedData {
        private static final Codec<Owed> CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.STRING.listOf()).fieldOf("owed").xmap(Owed::new, o -> Map.copyOf(o.names)).codec();
        static final SavedDataType<Owed> TYPE = new SavedDataType<>(Frostbound.id("owed_advancements"), Owed::new, CODEC);
        final Map<UUID, List<String>> names = new HashMap<>();

        Owed() {}

        private Owed(Map<UUID, List<String>> saved) { saved.forEach((id, all) -> names.put(id, new ArrayList<>(all))); }
    }

    /** Whether somebody has done this before. */
    public static boolean has(ServerPlayer player, String name) {
        var advancement = player.level().getServer().getAdvancements().get(Frostbound.id("story/" + name));
        return advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
    }

    private Advances() {}
}
