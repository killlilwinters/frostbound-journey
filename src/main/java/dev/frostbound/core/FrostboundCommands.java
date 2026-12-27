package dev.frostbound.core;

import dev.frostbound.cotton.Raccoon;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.arguments.FloatArgument;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.context.CommandContext;
import dev.frostbound.block.StockingBlock;
import dev.frostbound.config.FrostboundConfig;
import dev.frostbound.gift.LuckyGifts;
import dev.frostbound.haunt.Haunts;
import dev.frostbound.network.FrostboundNetworking;
import dev.frostbound.prank.Pranks;
import dev.frostbound.raid.LegionRaids;
import dev.frostbound.skill.Skills;
import dev.frostbound.skill.WinterSkill;
import dev.frostbound.survival.BlizzardManager;
import dev.frostbound.survival.Exposure;
import dev.frostbound.survival.WarmthManager;
import dev.frostbound.village.VillageLife;
import dev.frostbound.works.WorksData;
import dev.frostbound.works.WorksKeeper;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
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
            .then(works())
            .then(raid())
            .then(skills())
            .then(Commands.literal("prank").executes(c -> say(c, Pranks.now(c.getSource().getPlayerOrException()))))
            .then(Commands.literal("buried")
                .then(Commands.literal("bells").executes(c -> say(c, Haunts.call(c.getSource().getPlayerOrException(), false))))
                .then(Commands.literal("scream").executes(c -> say(c, Haunts.call(c.getSource().getPlayerOrException(), true)))))
            .then(Commands.literal("village")
                .then(Commands.literal("carols").executes(c -> say(c, VillageLife.now(c.getSource().getPlayerOrException(), true))))
                .then(Commands.literal("present").executes(c -> say(c, VillageLife.now(c.getSource().getPlayerOrException(), false))))
                .then(Commands.literal("scene").executes(c -> say(c, dev.frostbound.wild.WildSpawns.scene(c.getSource().getLevel(), c.getSource().getPosition()))))
                .then(Commands.literal("supper").executes(c -> say(c, Raccoon.supper(c.getSource().getLevel(), c.getSource().getPosition()))))
                .then(Commands.literal("stocking").executes(c -> {
                    ServerPlayer player = c.getSource().getPlayerOrException();
                    return say(c, text(StockingBlock.visit(player.level(), player, player.blockPosition()) ? "stocking.start" : "stocking.none"));
                })))
            .then(Commands.literal("gift").then(Commands.argument("what", StringArgument.word())
                .suggests(net.minecraft.commands.suggestions.SuggestionProviders.serverOnly((server, c, all) -> offer(LuckyGifts.names(), all))).executes(c -> gift(c, "red"))
                .then(Commands.argument("wrapping", StringArgument.word()).suggests(net.minecraft.commands.suggestions.SuggestionProviders.serverOnly((server, c, all) -> offer(List.of("red", "green", "blue", "gold"), all)))
                    .executes(c -> gift(c, StringArgument.getString(c, "wrapping"))))))
            .then(Commands.literal("blizzard")
                .then(Commands.literal("start").executes(c -> setBlizzard(c, true)))
                .then(Commands.literal("stop").executes(c -> setBlizzard(c, false))))
            .then(Commands.literal("warmth")
                .executes(FrostboundCommands::showWarmth)
                .then(Commands.argument("value", FloatArgument.floatArg(0.0F, 100.0F)).executes(FrostboundCommands::setWarmth))));
    }

    private static java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> offer(List<String> names, com.mojang.brigadier.suggestion.SuggestionsBuilder all) {
        for (String name : names) if (name.startsWith(all.getRemainingLowerCase())) all.suggest(name);
        return all.buildFuture();
    }

    /** One particular surprise, two steps in front of whoever asks for it. */
    private static int gift(CommandContext<CommandSourceStack> c, String wrapping) throws CommandSyntaxException {
        return LuckyGifts.demand(c.getSource().getPlayerOrException(), StringArgument.getString(c, "what"), wrapping) ? 1 : say(c, text("gift.none"));
    }

    /** One word for every step of the Confectionery Works, and one to begin again. */
    private static LiteralArgumentBuilder<CommandSourceStack> works() {
        var works = Commands.literal("works").then(Commands.literal("forget").executes(c -> { WorksKeeper.skip(c.getSource().getServer(), null); return 1; }));
        for (WorksData.Step step : WorksData.Step.values()) works.then(Commands.literal(step.name().toLowerCase(Locale.ROOT)).executes(c -> {
            WorksKeeper.skip(c.getSource().getServer(), step);
            c.getSource().sendSuccess(() -> text("works", step.name().toLowerCase(Locale.ROOT)), true);
            return 1;
        }));
        return works;
    }

    /** Everything learned at once, everything forgotten, or what there is. */
    private static LiteralArgumentBuilder<CommandSourceStack> skills() {
        return Commands.literal("skills")
            .executes(c -> {
                ServerPlayer player = c.getSource().getPlayerOrException();
                MutableComponent known = text("skills");
                for (WinterSkill skill : WinterSkill.values()) known.append("\n").append(Component.translatable("skill.frostbound." + skill.getSerializedName())).append(" " + Skills.rank(player, skill) + "/" + skill.ranks());
                return say(c, known);
            })
            .then(Commands.literal("all").executes(c -> {
                for (WinterSkill skill : WinterSkill.values()) Skills.set(c.getSource().getPlayerOrException(), skill, skill.ranks());
                return say(c, text("skills.all"));
            }))
            .then(Commands.literal("forget").executes(c -> {
                for (WinterSkill skill : WinterSkill.values()) Skills.set(c.getSource().getPlayerOrException(), skill, 0);
                return say(c, text("skills.forget"));
            }));
    }

    /** The march on the village one stands in, without waiting for a storm. */
    private static LiteralArgumentBuilder<CommandSourceStack> raid() {
        return Commands.literal("raid")
            .then(Commands.literal("start").executes(c -> say(c, LegionRaids.start(c.getSource().getPlayerOrException()))))
            .then(Commands.literal("hurry").executes(c -> say(c, LegionRaids.hurry(c.getSource().getPlayerOrException()))))
            .then(Commands.literal("info").executes(c -> say(c, LegionRaids.info(c.getSource().getPlayerOrException()))))
            .then(Commands.literal("stop").executes(c -> say(c, LegionRaids.stop(c.getSource().getServer().overworld()))));
    }

    /** What this command and its relatives answer, in the language of whoever asked. */
    public static MutableComponent text(String key, Object... with) { return Component.translatable("command.frostbound." + key, with); }

    private static Component state(WorldState state) { return text("state." + state.getSerializedName()); }

    private static Component yes(boolean so) { return so ? CommonComponents.GUI_YES : CommonComponents.GUI_NO; }

    private static int say(CommandContext<CommandSourceStack> ctx, Component what) {
        ctx.getSource().sendSuccess(() -> what, true);
        return 1;
    }

    private static int info(CommandContext<CommandSourceStack> ctx) {
        MinecraftServer server = ctx.getSource().getServer();
        FrostboundWorldData d = FrostboundWorldData.get(server);
        long day = FrostboundServerEvents.currentDay(server);
        ctx.getSource().sendSuccess(() -> text("info", state(d.state()), day, yes(day <= FrostboundConfig.SERVER.graceDays.get()), yes(d.blizzardActive()), d.celebrationNightsLeft()), false);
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
        ctx.getSource().sendSuccess(() -> text("state", state(state)), true);
        return 1;
    }

    private static int setBlizzard(CommandContext<CommandSourceStack> ctx, boolean active) {
        MinecraftServer server = ctx.getSource().getServer();
        if (active) BlizzardManager.start(server);
        else BlizzardManager.stop(server, true);
        ctx.getSource().sendSuccess(() -> text(active ? "blizzard.start" : "blizzard.stop"), true);
        return 1;
    }

    private static int showWarmth(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        float warmth = WarmthManager.get(player);
        float insulation = WarmthManager.insulation(player);
        ctx.getSource().sendSuccess(() -> text("warmth", String.format(Locale.ROOT, "%.1f", warmth), String.format(Locale.ROOT, "%.0f", insulation * 100),
            String.format(Locale.ROOT, "%.2f", Exposure.of(player.level(), player))), false);
        return Math.round(warmth);
    }

    private static int setWarmth(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        float value = FloatArgument.getFloat(ctx, "value");
        WarmthManager.set(player, value);
        ctx.getSource().sendSuccess(() -> text("warmth.set", Float.toString(value)), true);
        return 1;
    }
}
