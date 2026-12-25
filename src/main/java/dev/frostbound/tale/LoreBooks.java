package dev.frostbound.tale;

import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.network.Filterable;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.WrittenBookContent;

/** What still lies open on the lecterns of the archives. The pages are texts of the language file; tools/assets/tale_assets_7_9.py writes them and puts the same books into chests. */
public final class LoreBooks {
    public record Tale(String id, int pages) {
        public String page(int k) { return key(Integer.toString(k + 1)); }

        /** Every text of the language file it needs. */
        public List<String> texts() { return Stream.concat(Stream.of(key("title"), key("author")), IntStream.range(0, pages).mapToObj(this::page)).toList(); }

        private String key(String part) { return "book.frostbound." + id + "." + part; }

        /** The game takes only plain words for a title and an author. So the book has neither: its name and the lines under it say them, in the language of the reader. */
        public ItemStack book() {
            ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
            List<Filterable<Component>> text = IntStream.range(0, pages).mapToObj(k -> Filterable.<Component>passThrough(Component.translatable(page(k)))).toList();
            book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(""), "", 1, text, true));
            book.set(DataComponents.ITEM_NAME, Component.translatable(key("title")));
            book.set(DataComponents.LORE, new ItemLore(List.of(line(Component.translatable("book.byAuthor", Component.translatable(key("author")))), line(Component.translatable("book.generation.1")))));
            book.set(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.WRITTEN_BOOK_CONTENT, true));
            return book;
        }

        private static Component line(MutableComponent text) { return text.withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false)); }
    }

    public static final List<Tale> ALL = List.of(
            new Tale("pact", 3),
            new Tale("vaults", 3),
            new Tale("clouds", 3),
            new Tale("warmth", 3),
            new Tale("king", 3),
            new Tale("herbs", 3),
            new Tale("harbor", 3),
            new Tale("elegy", 2),
            new Tale("reef", 3),
            new Tale("solstice", 3),
            new Tale("eye", 2),
            new Tale("corvin_1", 3),
            new Tale("corvin_2", 3),
            new Tale("corvin_3", 3),
            new Tale("sexton", 3),
            new Tale("stone", 3),
            new Tale("emberly", 2),
            new Tale("post", 3),
            new Tale("feast", 3),
            new Tale("guests", 3),
            new Tale("candles", 3),
            new Tale("waltz", 3),
            new Tale("quilt", 3),
            new Tale("registry", 3),
            new Tale("bills", 3),
            new Tale("ledger", 3),
            new Tale("wrasse", 3),
            new Tale("slate", 2),
            new Tale("tides", 3),
            new Tale("tobin", 3),
            new Tale("stars", 3),
            new Tale("taster", 3),
            new Tale("valve_log", 5),
            new Tale("roll_call", 3),
            new Tale("halfway_log", 6),
            new Tale("gulch_gazette", 10),
            new Tale("survey_log", 6),
            new Tale("dizzy_log", 6),
            new Tale("scruple_ledger", 4),
            new Tale("washed_supper", 5),
            new Tale("glade_book", 6),
            new Tale("reef_log", 6),
            new Tale("damp_count", 3),
            new Tale("works_shift", 3),
            new Tale("works_post", 2),
            new Tale("works_ledger", 2),
            new Tale("works_board", 4),
            new Tale("works_clock", 2),
            new Tale("box", 3),
            new Tale("march_orders", 3),
            new Tale("dig_tally", 3),
            new Tale("last_watch", 3),
            new Tale("keepers_log", 4),
            new Tale("keepers_last_page", 3),
            new Tale("frostbeards_log", 4));

    public static ItemStack of(String id) {
        return ALL.stream().filter(tale -> tale.id().equals(id)).findFirst().orElseThrow().book();
    }

    /** These lie open in one place only: whoever wants to read them has to go there. */
    private static final Set<String> AT_THE_ABBEY = Set.of("corvin_1", "corvin_2", "corvin_3", "sexton", "stone", "emberly", "march_orders", "dig_tally", "last_watch",
            "keepers_log", "keepers_last_page", "frostbeards_log");
    private static final List<Tale> ELSEWHERE = ALL.stream().filter(tale -> !AT_THE_ABBEY.contains(tale.id())).toList();

    public static ItemStack any(RandomSource random) {
        return ELSEWHERE.get(random.nextInt(ELSEWHERE.size())).book();
    }

    private LoreBooks() {}
}
