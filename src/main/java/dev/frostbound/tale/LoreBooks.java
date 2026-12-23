package dev.frostbound.tale;

import java.util.List;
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
            new Tale("stars", "Notes from the Upper Terrace", "The Night Astronomer", 3));

    public static ItemStack of(String id) {
        return ALL.stream().filter(tale -> tale.id().equals(id)).findFirst().orElseThrow().book();
    }

    public static ItemStack any(RandomSource random) {
        return ALL.get(random.nextInt(ALL.size())).book();
    }

    private LoreBooks() {}
}
