package dev.frostbound.fair;

import dev.frostbound.config.FrostboundConfig;
import dev.frostbound.registry.ModItems;
import java.util.function.Supplier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** The visible line is also the payout record. All 6^3 possible lines fit in one block-event byte. */
public record SlotLine(Symbol left, Symbol middle, Symbol right) {
    public enum Symbol {
        COAL(() -> Items.COAL), SNOWBALL(() -> Items.SNOWBALL), GINGERBREAD(ModItems.GINGERBREAD_COOKIE),
        EMERALD(() -> Items.EMERALD), DIAMOND(() -> Items.DIAMOND), STAR(ModItems.RAW_AURORA_STAR);

        private final Supplier<Item> item;

        Symbol(Supplier<Item> item) {
            this.item = item;
        }

        public Item item() {
            return item.get();
        }
    }

    enum Prize { BUST, SMALL, MEDIUM, BIG, JACKPOT }

    private static final Symbol[] SYMBOLS = Symbol.values();
    private static final int COUNT = SYMBOLS.length;
    static final SlotLine IDLE = new SlotLine(Symbol.SNOWBALL, Symbol.STAR, Symbol.GINGERBREAD);

    static SlotLine roll(RandomSource random, boolean diamond) {
        var config = FrostboundConfig.SERVER;
        double high = config.slotsJackpotDiamond.get();
        double jackpot = diamond ? high : config.slotsJackpotEmerald.get();
        // In Prize order. Move the unused jackpot share to bust, then normalize custom weights.
        double[] payoutWeights = {
                Math.max(0, config.slotsBust.get() + high - jackpot), config.slotsSmall.get(),
                config.slotsMedium.get(), config.slotsBig.get(), jackpot
        };
        double total = 0;
        for (double weight : payoutWeights) total += weight;
        double draw = random.nextDouble() * total;
        for (Prize prize : Prize.values()) {
            draw -= payoutWeights[prize.ordinal()];
            if (draw < 0) return switch (prize) {
                case BUST -> bust(random);
                case SMALL -> triple(random.nextBoolean() ? Symbol.GINGERBREAD : Symbol.SNOWBALL);
                case MEDIUM -> triple(Symbol.EMERALD);
                case BIG -> triple(Symbol.DIAMOND);
                case JACKPOT -> triple(Symbol.STAR);
            };
        }
        return bust(random); // All weights disabled
    }

    private static SlotLine triple(Symbol symbol) {
        return new SlotLine(symbol, symbol, symbol);
    }

    private static SlotLine bust(RandomSource random) {
        int a = 1 + random.nextInt(COUNT - 1);
        Symbol first = SYMBOLS[a];
        Symbol second = SYMBOLS[1 + (a + random.nextInt(COUNT - 2)) % (COUNT - 1)];
        return switch (random.nextInt(3)) {
            case 0 -> new SlotLine(Symbol.COAL, first, second);
            case 1 -> new SlotLine(first, Symbol.COAL, second);
            default -> new SlotLine(first, second, Symbol.COAL);
        };
    }

    Prize prize() {
        if (left != middle || middle != right) return Prize.BUST;
        return switch (left) {
            case COAL -> Prize.BUST;
            case GINGERBREAD, SNOWBALL -> Prize.SMALL;
            case EMERALD -> Prize.MEDIUM;
            case DIAMOND -> Prize.BIG;
            case STAR -> Prize.JACKPOT;
        };
    }

    int encode() {
        return (left.ordinal() * COUNT + middle.ordinal()) * COUNT + right.ordinal();
    }

    static SlotLine decode(int code) {
        if (code < 0 || code >= COUNT * COUNT * COUNT) return IDLE;
        return new SlotLine(SYMBOLS[code / COUNT / COUNT], SYMBOLS[code / COUNT % COUNT], SYMBOLS[code % COUNT]);
    }

    public Symbol symbol(int reel, int offset) {
        Symbol stop = reel == 0 ? left : reel == 1 ? middle : right;
        return SYMBOLS[Math.floorMod(stop.ordinal() + offset, COUNT)];
    }
}
