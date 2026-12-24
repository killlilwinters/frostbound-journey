package dev.frostbound.tale;

import dev.frostbound.registry.ModSounds;
import dev.frostbound.tale.world.Sites;
import dev.frostbound.worldgen.FrostboundBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

/** At midnight the one bell left in the cathedral strikes, though nobody pulls the rope. It strikes thirteen. And whoever stands in the nave by night may hear a single pipe of the organ. */
final class MidnightBell {
    private static final int MIDNIGHT = 18000, PAUSE = 84, STROKES = 13, FAR = 260;

    private MidnightBell() {}

    static void tick(ServerLevel level, ServerPlayer player) {
        if (level.dimension() != Level.OVERWORLD) return;
        long clock = Math.floorMod(level.getOverworldClockTime(), 24000L), since = clock - MIDNIGHT;
        boolean stroke = since >= 0 && since < (long) PAUSE * STROKES && since % PAUSE == 0, breath = clock > 13500 && clock < 22800 && (level.getGameTime() + player.getId() * 31L) % 400 == 0 && level.getRandom().nextInt(3) == 0;
        if (!stroke && !breath || !level.getBiome(player.blockPosition()).is(k -> k == FrostboundBiomes.STAINED_GLASS_CATHEDRAL_GLADE || k == FrostboundBiomes.HUSHED_PARISH)) return;
        Sites.Place church = Sites.abbey(level, player.blockPosition());
        if (church == null) return;
        if (stroke) {
            BlockPos bell = church.at(16, 42, 60);
            if (bell.distSqr(player.blockPosition()) < FAR * FAR) sound(player, SoundEvents.BELL_BLOCK, bell, FAR / 16.0F, 0.5F);
            return;
        }
        BlockPos loft = church.at(level.getRandom().nextInt(9) - 4, 34, 17);
        BlockPos in = player.blockPosition().subtract(church.heart());
        if (in.getY() > -2 && in.getY() < 30 && loft.distSqr(player.blockPosition()) < 86 * 86 && !level.canSeeSky(player.blockPosition())) {
            sound(player, ModSounds.ORGAN_PIPE.get(), loft, 5.5F, 0.5F + 0.12F * level.getRandom().nextInt(4));
        }
    }

    private static void sound(ServerPlayer player, SoundEvent what, BlockPos at, float volume, float pitch) {
        Holder<SoundEvent> sound = BuiltInRegistries.SOUND_EVENT.wrapAsHolder(what);
        player.connection.send(new ClientboundSoundPacket(sound, SoundSource.AMBIENT, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, volume, pitch, player.level().getRandom().nextLong()));
    }
}
