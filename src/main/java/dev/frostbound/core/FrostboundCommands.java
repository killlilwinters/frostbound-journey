package dev.frostbound.core;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.context.CommandContext;
import dev.frostbound.config.FrostboundConfig;
import dev.frostbound.network.FrostboundNetworking;
import dev.frostbound.survival.BlizzardManager;
import dev.frostbound.survival.Exposure;
import dev.frostbound.survival.WarmthManager;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** {@code /frostbound} operator command: inspect and drive the world arc while testing. */
public final class FrostboundCommands {
    private FrostboundCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("frostbound")
            .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
            .then(Commands.literal("info").executes(FrostboundCommands::info))
            .then(Commands.literal("state")
                .then(Commands.literal("cursed").executes(c -> setState(c, WorldState.CURSED_WINTER)))
                .then(Commands.literal("liberated").executes(c -> setState(c, WorldState.LIBERATED_NEW_YEAR))))
            .then(Commands.literal("blizzard")
                .then(Commands.literal("start").executes(c -> setBlizzard(c, true)))
                .then(Commands.literal("stop").executes(c -> setBlizzard(c, false))))
            .then(Commands.literal("warmth")
                .executes(FrostboundCommands::showWarmth)
                .then(Commands.argument("value", FloatArgumentType.floatArg(0, 100)).executes(FrostboundCommands::setWarmth))));
    }

    private static int info(CommandContext<CommandSourceStack> ctx) {
        MinecraftServer server = ctx.getSource().getServer();
        FrostboundWorldData d = FrostboundWorldData.get(server);
        long day = FrostboundServerEvents.currentDay(server);
        ctx.getSource().sendSuccess(() -> Component.literal(
            "Frostbound: state=" + d.state().getSerializedName()
                + ", day=" + day
                + ", grace=" + (day <= FrostboundConfig.SERVER.graceDays.get())
                + ", blizzard=" + d.blizzardActive()
                + ", celebrationNightsLeft=" + d.celebrationNightsLeft()), false);
        return 1;
    }

    private static int setState(CommandContext<CommandSourceStack> ctx, WorldState state) {
        MinecraftServer server = ctx.getSource().getServer();
        FrostboundWorldData d = FrostboundWorldData.get(server);
        if (state.liberated()) {
            d.liberate(FrostboundServerEvents.currentDay(server), FrostboundConfig.SERVER.celebrationNights.get());
        } else {
            d.setState(state);
            d.setCelebrationNightsLeft(0);
        }
        FrostboundNetworking.syncWorldState(server);
        ctx.getSource().sendSuccess(() -> Component.literal("World state set to " + state.getSerializedName()), true);
        return 1;
    }

    private static int setBlizzard(CommandContext<CommandSourceStack> ctx, boolean active) {
        MinecraftServer server = ctx.getSource().getServer();
        if (active) BlizzardManager.start(server);
        else BlizzardManager.stop(server, true);
        ctx.getSource().sendSuccess(() -> Component.literal(active ? "Blizzard started" : "Blizzard stopped"), true);
        return 1;
    }

    private static int showWarmth(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        float warmth = WarmthManager.get(player);
        float insulation = WarmthManager.insulation(player);
        ctx.getSource().sendSuccess(() -> Component.literal(String.format(java.util.Locale.ROOT,
            "Warmth %.1f / 100, insulation %.0f%%, exposure %.2f", warmth, insulation * 100, Exposure.of(player.level(), player))), false);
        return Math.round(warmth);
    }

    private static int setWarmth(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        float value = FloatArgumentType.getFloat(ctx, "value");
        WarmthManager.set(player, value);
        ctx.getSource().sendSuccess(() -> Component.literal("Warmth set to " + value), true);
        return 1;
    }
}
