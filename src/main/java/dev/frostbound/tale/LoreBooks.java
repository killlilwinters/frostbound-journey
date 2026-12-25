package dev.frostbound.tale;

import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

/** What still lies open on the lecterns of the archives. The pages are texts of the language file; tools/assets/tale_assets_7_9.py writes them and puts the same books into chests. */
public final class LoreBooks {
    public record Tale(String id, String title, String author, int pages) {
        public String page(int k) {
            return "book.frostbound." + id + "." + (k + 1);
        }

        public ItemStack book() {
            ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
            List<Filterable<Component>> text = IntStream.range(0, pages).mapToObj(k -> Filterable.<Component>passThrough(Component.translatable(page(k)))).toList();
            book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(title), author, 1, text, true));
            return book;
        }
    }

    public static final List<Tale> ALL = List.of(
            new Tale("pact", "What I Saw at the Gate", "A Scribe in Hiding", 3),
            new Tale("vaults", "Under the Stockades", "Prisoner No. 9", 3),
            new Tale("clouds", "The House Above the Weather", "Old Tale, Copied Thrice", 3),
            new Tale("warmth", "On Keeping Warm", "Sister Emberly", 3),
            new Tale("king", "The King Who Was Cold", "Unsigned", 3),
            new Tale("herbs", "Three Herbs of the Mire", "The Apothecary", 3),
            new Tale("harbor", "Log of the Marigold", "Her Last Captain", 3),
            new Tale("elegy", "The Last Reader", "The Librarian", 2),
            new Tale("reef", "Log of the Cormorant", "Her First Mate", 3),
            new Tale("solstice", "Tablet from Beneath the Altar", "The Last Sexton", 3),
            new Tale("eye", "How to Find What Is Lost", "The Night Astronomer", 2),
            new Tale("corvin_1", "Sermons for the Longest Night", "Arch-Deacon Corvin", 3),
            new Tale("corvin_2", "An Account of the Light", "Arch-Deacon Corvin", 3),
            new Tale("corvin_3", "The Last Entry", "Arch-Deacon Corvin", 3),
            new Tale("sexton", "The Sexton's Diary", "The Last Sexton", 3),
            new Tale("stone", "Day Book of the Masons' Lodge", "Osric Mason", 3),
            new Tale("emberly", "Solstice, After Supper", "Sister Emberly", 2),
            new Tale("post", "The Route Book", "Postmistress Finch", 3),
            new Tale("feast", "Seating Plan, Fourth Version", "Mother of the Bride", 3),
            new Tale("guests", "Guest Book of the Warm Inn", "Many Hands", 3),
            new Tale("candles", "Order Book of the Guild", "Master Tallow", 3),
            new Tale("waltz", "Notes on a Music Box", "Bram, Toymaker", 3),
            new Tale("quilt", "Minutes of the Quilting Circle", "Secretary: Ida", 3),
            new Tale("registry", "The Register, Open Page", "The Registrar", 3),
            new Tale("bills", "Bills, Paid and Otherwise", "The Apothecary", 3),
            new Tale("ledger", "Customs Ledger, Volume IX", "Inspector Hale", 3),
            new Tale("wrasse", "To the Inspector, with Regards", "Captain Wrasse", 3),
            new Tale("slate", "The Slate of the Drowned Bell", "Mother Bream", 2),
            new Tale("tides", "The Harbour Master's Book", "Harbour Master Oake", 3),
            new Tale("tobin", "Letters to Marigold", "Tobin", 3),
            new Tale("stars", "Notes from the Upper Terrace", "The Night Astronomer", 3),
            new Tale("taster", "The Taster's Notebook", "Ottoline Fenn", 3),
            new Tale("valve_log", "The Valve Log", "Gus Tappet", 5),
            new Tale("roll_call", "The Roll of Camp Toastwood", "Marlow Crumb", 3),
            new Tale("halfway_log", "The Station Book of Halfway", "Hortensia Bell", 6),
            new Tale("gulch_gazette", "The Gulch Gazette, Two Issues", "Edith Inkwell", 10),
            new Tale("survey_log", "The Log of the Geyser Survey", "Ottoline Fizz", 6),
            new Tale("dizzy_log", "Old Dizzy, Running Log", "Dorrit Whorl", 6),
            new Tale("scruple_ledger", "The Weigher's Ledger", "Ambrose Scruple", 4),
            new Tale("washed_supper", "The Raccoon Who Washed His Food", "Pip Wisp, aged eight", 5),
            new Tale("glade_book", "To Whoever Sits Down", "Anselm Still", 6),
            new Tale("reef_log", "The Log of Lookout No. 7", "Juniper Tock", 6),
            new Tale("damp_count", "Further Observations", "Bartholomew Damp", 3),
            new Tale("works_shift", "Rules of the Night Shift", "Nettie Nougat", 3),
            new Tale("works_post", "Post, In and Out", "Quillon Stamp", 2),
            new Tale("works_ledger", "The Ledger of Sweets", "Penny Ganache", 2),
            new Tale("works_board", "The Board by the Ovens", "Nettie Nougat", 4),
            new Tale("works_clock", "Care of the Great Clock", "Tobias Tick", 2),
            new Tale("box", "The Winter I Lived in a Box", "A Lodger", 3),
            new Tale("march_orders", "Orders of the Third Band", "Captain Rusk", 3),
            new Tale("dig_tally", "Tally of a Hole", "Digger Moll", 3),
            new Tale("last_watch", "Whoever Finds This Camp", "The Second Band", 3),
            new Tale("keepers_log", "Log of the Aurora Light", "Keeper Halvard Moe", 4),
            new Tale("keepers_last_page", "The Last Page", "Keeper Halvard Moe", 3),
            new Tale("frostbeards_log", "Ship's Log", "Captain Frostbeard", 4));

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
