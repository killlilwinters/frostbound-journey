package dev.frostbound.core;

import dev.frostbound.Frostbound;
import dev.frostbound.network.MusicCue;
import dev.frostbound.network.MusicCuePayload;
import dev.frostbound.outpost.OutpostModule;
import dev.frostbound.realm.RealmModule;
import dev.frostbound.tale.world.Minster;
import dev.frostbound.works.WorksKeeper;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Once a second: is this player fighting for an outpost, lost under one, at home in a village, on the dead ground round the cathedral, or inside the Works? The client is told when the answer changes. */
public final class MusicCues {
    private static final int EVERY = 20;
    /** A raid goes on for this long after the last raider has lost sight of the player. */
    private static final int AFTERMATH = 240;
    private static final Map<UUID, Heard> HEARD = new HashMap<>();

    private record Heard(MusicCue cue, long raidUntil) {}

    public static void install(IEventBus gameBus) {
        gameBus.addListener(MusicCues::onPlayerTick);
        gameBus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> HEARD.remove(e.getEntity().getUUID()));
        gameBus.addListener((ServerStoppedEvent e) -> HEARD.clear());
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || (player.tickCount + player.getId()) % EVERY != 0) return;
        if (!player.connection.hasChannel(MusicCuePayload.TYPE)) return;
        long now = player.level().getGameTime();
        Heard before = HEARD.getOrDefault(player.getUUID(), new Heard(MusicCue.NONE, 0));
        MusicCue cue = cueFor(player);
        long raidUntil = cue == MusicCue.RAID ? now + AFTERMATH : before.raidUntil;
        if (cue == MusicCue.NONE && before.cue == MusicCue.RAID && now < raidUntil) cue = MusicCue.RAID;
        HEARD.put(player.getUUID(), new Heard(cue, raidUntil));
        if (cue != before.cue) PacketDistributor.sendToPlayer(player, new MusicCuePayload(cue));
    }

    private static MusicCue cueFor(ServerPlayer player) {
        var level = player.level();
        if (level.dimension() == RealmModule.REALM) return switch (WorksKeeper.where(level, player.blockPosition())) {
            case OUTSIDE -> MusicCue.NONE;
            case WARM -> MusicCue.WORKS;
            case FROZEN -> MusicCue.WORKS_FROZEN;
        };
        if (level.dimension() != Level.OVERWORLD) return MusicCue.NONE;
        MusicCue outpost = OutpostModule.cue(player);
        if (outpost != MusicCue.NONE) return outpost;
        if (Minster.chill(level, player.blockPosition()) > 0.9) return MusicCue.ABBEY;
        var village = level.registryAccess().get(ResourceKey.create(Registries.STRUCTURE, Frostbound.id("festive_village")));
        return village.isPresent() && level.structureManager().getStructureAt(player.blockPosition(), village.get().value()) != null
            ? MusicCue.BAZAAR : MusicCue.NONE;
    }

    private MusicCues() {}
}
