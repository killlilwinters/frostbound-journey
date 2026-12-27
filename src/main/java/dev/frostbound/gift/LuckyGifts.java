package dev.frostbound.gift;

import dev.frostbound.Frostbound;
import dev.frostbound.config.FrostboundConfig;
import dev.frostbound.registry.ModAttachments;
import dev.frostbound.skill.Skills;
import dev.frostbound.skill.WinterSkill;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * What is in a Lucky Gift (spec §5.8). Every unwrapping rolls good, goofy or hostile with the weights of the config, scaled by the wrapping, and then draws one surprise of that kind that nobody standing by has
 * seen lately. The surprises themselves are in {@link GoodGifts}, {@link GoofyGifts} and {@link NastyGifts}.
 */
public final class LuckyGifts {
    public enum Kind { GOOD, GOOFY, HOSTILE }

    /** Something a present can do. Says what it was, or null when it cannot happen here and another one has to be drawn. */
    @FunctionalInterface
    interface Surprise {
        @Nullable Component unwrap(Unwrapping u);
    }

    record GiftEvent(String id, Kind kind, int weight, Set<GiftTier> tiers, Surprise surprise) {}

    static final Set<GiftTier> ALL = EnumSet.allOf(GiftTier.class);
    static final List<GiftEvent> EVENTS = new ArrayList<>();

    static {
        GoodGifts.load();
        GoofyGifts.load();
        NastyGifts.load();
    }

    private LuckyGifts() {}

    static void add(String id, Kind kind, int weight, Surprise surprise) { add(id, kind, weight, ALL, surprise); }

    static void add(String id, Kind kind, int weight, Set<GiftTier> tiers, Surprise surprise) {
        EVENTS.add(new GiftEvent(id, kind, weight, tiers, surprise));
    }

    /** Unwrap a gift at {@code pos}. Called on the server after the block is broken. */
    public static void open(ServerLevel level, BlockPos pos, Player player, GiftTier tier) {
        open(level, pos, player, tier, false);
    }

    /** @param blessed it grew on a living ribbon: there is nothing bad in it, and twice as much of the good */
    public static void open(ServerLevel level, BlockPos pos, Player player, GiftTier tier, boolean blessed) {
        Unwrapping u = new Unwrapping(level, pos, player, tier);
        u.paper();
        if (GoofyGifts.isNested(level, pos)) for (GiftEvent event : EVENTS) if (event.id().equals("nested") && unwrap(u, event)) return;
        help(u);
        Kind kind = blessed ? Kind.GOOD : rollKind(player, tier, u.random);
        if (kind == Kind.HOSTILE && level.getDifficulty() == Difficulty.PEACEFUL) kind = Kind.GOOFY;
        if (blessed) u.loot(tier.lootTable("good"), 1);
        Set<GiftEvent> impossible = new HashSet<>();
        for (int t = 0; t < 12; t++) {
            GiftEvent event = pick(kind, u, impossible);
            if (event == null) return;
            if (unwrap(u, event)) return;
            impossible.add(event);
        }
    }

    /** One particular surprise, for operators and tests. False when there is none of that name, or when it cannot happen here. */
    static boolean open(ServerLevel level, BlockPos pos, Player player, GiftTier tier, String id) {
        for (GiftEvent event : EVENTS) if (event.id().equals(id)) return unwrap(new Unwrapping(level, pos, player, tier), event);
        return false;
    }

    /** For operators: the names of all surprises, and one of them before somebody's feet. A variation follows after a dash, as in {@code house-igloo}. */
    public static List<String> names() { return EVENTS.stream().map(GiftEvent::id).toList(); }

    public static boolean demand(net.minecraft.server.level.ServerPlayer player, String name, String wrapping) {
        GiftTier tier = java.util.Arrays.stream(GiftTier.values()).filter(t -> t.id.equals(wrapping)).findFirst().orElse(GiftTier.RED);
        BlockPos at = player.blockPosition().relative(player.getDirection(), 2);
        String[] parts = name.split("-", 2);
        for (GiftEvent event : EVENTS) {
            if (!event.id().equals(parts[0])) continue;
            Unwrapping u = new Unwrapping(player.level(), at, player, tier);
            if (parts.length > 1) u.wanted = parts[1];
            u.paper();
            return unwrap(u, event);
        }
        return false;
    }

    private static boolean unwrap(Unwrapping u, GiftEvent event) {
        Component text = event.surprise().unwrap(u);
        if (text == null) {
            u.forget();
            return false;
        }
        u.player.sendOverlayMessage(Component.translatable("gift.frostbound.tier." + u.tier.id).withStyle(u.tier.colour).append(text));
        for (Player witness : u.witnesses()) witness.setData(ModAttachments.GIFT_MEMORY, witness.getData(ModAttachments.GIFT_MEMORY).with(event.id(), u.shown()));
        Frostbound.LOGGER.debug("Lucky gift {} -> {} {}", u.tier, event.id(), u.shown());
        return true;
    }

    /** Santa's helper finds something on top: one for themselves, and one for each friend who stands beside the present. */
    static void help(Unwrapping u) {
        if (!Skills.has(u.player, WinterSkill.SANTAS_HELPER)) return;
        long people = u.witnesses().stream().filter(p -> p == u.player || p.isAlive() && p.distanceToSqr(u.middle()) <= HELPED * HELPED).count();
        u.loot(Unwrapping.table("gifts/santas_helper"), (int) people);
    }

    private static final double HELPED = 8.0;

    /** Whoever has been good this year finds fewer nasty surprises. */
    public static Kind rollKind(Player player, GiftTier tier, RandomSource random) {
        Kind kind = rollKind(tier, random);
        return kind == Kind.HOSTILE && random.nextFloat() < Skills.share(player, WinterSkill.BEEN_GOOD) ? Kind.GOOD : kind;
    }

    public static Kind rollKind(GiftTier tier, RandomSource random) {
        FrostboundConfig.Server c = FrostboundConfig.SERVER;
        double good = c.giftGoodWeight.get() * tier.goodScale;
        double goofy = c.giftGoofyWeight.get() * tier.goofyScale;
        double hostile = c.giftHostileWeight.get() * tier.hostileScale;
        double roll = random.nextDouble() * (good + goofy + hostile);
        if (roll < good) return Kind.GOOD;
        if (roll < good + goofy) return Kind.GOOFY;
        return Kind.HOSTILE;
    }

    /** One that is new to whoever unwraps it. When everything has been seen lately, the one that was longest ago. */
    static @Nullable GiftEvent pick(Kind kind, Unwrapping u, Set<GiftEvent> impossible) {
        GiftMemory memory = u.player.getData(ModAttachments.GIFT_MEMORY);
        List<GiftEvent> open = EVENTS.stream().filter(e -> e.kind() == kind && e.tiers().contains(u.tier) && !impossible.contains(e)).toList();
        double total = 0;
        for (GiftEvent e : open) total += e.weight() * memory.chance(e.id());
        double roll = u.random.nextDouble() * total;
        GiftEvent oldest = null;
        for (GiftEvent e : open) {
            double share = e.weight() * memory.chance(e.id());
            if (share > 0 && (roll -= share) < 0) return e;
            if (oldest == null || memory.ago(e.id()) > memory.ago(oldest.id())) oldest = e;
        }
        return oldest;
    }
}
