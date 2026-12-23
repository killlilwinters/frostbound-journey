package dev.frostbound.keeper;

import net.minecraft.util.Prediction;
import dev.frostbound.citadel.Advances;
import dev.frostbound.realm.RealmModule;
import dev.frostbound.registry.ModItems;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** The Solstice Spark over the altar: the first who takes it takes it for everybody. A light that is shared does not get less, so it never runs out for those who come later. */
final class Spark {
    private Spark() {}

    static void init(IEventBus gameBus) {
        gameBus.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && CathedralData.get(p.level().getServer()).sparks() > 0) Advances.grant(List.of(p), "keeper_of_the_spark");
        });
    }

    /** Someone reaches for the stone on the altar, with something in the hand or nothing. */
    static void take(ServerLevel level, BlockPos altar, ServerPlayer guest, ItemStack held) {
        CathedralData data = CathedralData.get(level.getServer());
        boolean ours = Church.of(level).filter(c -> c.shrine().equals(altar)).isPresent();
        if (ours && !data.fallen()) {
            guest.sendOverlayMessage(Component.translatable("frostbound.spark.guarded"));
            return;
        }
        boolean first = ours && data.sparks() == 0;
        if (!first) {
            if (!held.is(ModItems.AURORA_STAR_INGOT.get())) {
                guest.sendOverlayMessage(Component.translatable("frostbound.spark.share"));
                return;
            }
            held.consume(1, guest);
        }
        if (ours) data.light();
        ItemStack spark = new ItemStack(RealmModule.SPARK.get());
        if (!guest.getInventory().add(spark)) guest.drop(spark, false, Prediction.SERVER_ONLY);
        level.playSound(null, altar, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2.0F, 0.6F);
        level.playSound(null, altar, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, first ? 1.0F : 0.4F, 1.4F);
        for (int i = 0; i < 48; i++) {
            double a = i * Math.PI / 24;
            level.sendParticles(ParticleTypes.END_ROD, altar.getX() + 0.5, altar.getY() + 1.4, altar.getZ() + 0.5, 0, Math.cos(a), 0.5 + 0.4 * Math.sin(a * 6), Math.sin(a), 0.18);
        }
        if (!first) return;
        var everybody = level.getServer().getPlayerList();
        everybody.broadcastSystemMessage(Component.translatable("frostbound.spark.taken", guest.getDisplayName()).withStyle(ChatFormatting.GOLD), false);
        Advances.grant(everybody.getPlayers(), "keeper_of_the_spark");
    }
}
