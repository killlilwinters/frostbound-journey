package dev.frostbound.entity.mob;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Mob;

/** The bar at the top of the screen. It shows for everybody near enough once the mob has somebody in its sight, and leaves those who have gone. */
final class BossBar {
    private final Mob mob;
    private final double range;
    private final ServerBossEvent bar;

    BossBar(Mob mob, BossEvent.BossBarColor colour, BossEvent.BossBarOverlay notches, double range) { this(mob, colour, notches, range, mob.getDisplayName()); }

    BossBar(Mob mob, BossEvent.BossBarColor colour, BossEvent.BossBarOverlay notches, double range, Component title) {
        this.mob = mob;
        this.range = range;
        bar = new ServerBossEvent(mob.getUUID(), title, colour, notches);
    }

    void tick(ServerLevel level) {
        bar.setProgress(mob.getHealth() / mob.getMaxHealth());
        if (mob.tickCount % 10 != 0) return;
        for (ServerPlayer player : List.copyOf(bar.getPlayers()))
            if (player.level() != level || mob.distanceToSqr(player) > range * range * 1.5) bar.removePlayer(player);
        if (mob.getTarget() == null) return;
        for (ServerPlayer player : level.players()) if (mob.distanceToSqr(player) < range * range && !bar.getPlayers().contains(player)) bar.addPlayer(player);
    }

    /** Their fight has a piece of its own. */
    BossBar music() {
        bar.setPlayBossMusic(true);
        return this;
    }

    void colour(BossEvent.BossBarColor colour) { bar.setColor(colour); }

    void lose(ServerPlayer player) { bar.removePlayer(player); }

    void clear() { bar.removeAllPlayers(); }
}
