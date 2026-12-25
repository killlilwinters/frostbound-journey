package dev.frostbound.core;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.frostbound.Frostbound;
import dev.frostbound.tale.LoreBooks;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Everything the mod registers can be seen and heard: no purple and black item, no silent record. */
public final class AssetTests {
    private static final String ASSETS = "/assets/" + Frostbound.MODID + "/";

    public static void init(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("nothing_missing", () -> t -> {
            List<String> faults = new ArrayList<>();
            JsonObject names = read("lang/en_us.json"), sounds = read("sounds.json");
            for (Identifier id : ours(BuiltInRegistries.ITEM)) {
                if (!there("items/" + id.getPath() + ".json")) faults.add("item without a picture: " + id.getPath());
                if (!names.has("item.frostbound." + id.getPath()) && !names.has("block.frostbound." + id.getPath())) faults.add("item without a name: " + id.getPath());
            }
            for (Identifier id : ours(BuiltInRegistries.BLOCK)) if (!there("blockstates/" + id.getPath() + ".json")) faults.add("block without a state: " + id.getPath());
            for (Identifier id : ours(BuiltInRegistries.SOUND_EVENT)) if (!sounds.has(id.getPath())) faults.add("silent sound: " + id.getPath());
            for (Identifier id : ours(BuiltInRegistries.ENTITY_TYPE)) if (!names.has("entity.frostbound." + id.getPath())) faults.add("creature without a name: " + id.getPath());
            for (Identifier id : ours(BuiltInRegistries.MOB_EFFECT)) if (!there("textures/mob_effect/" + id.getPath() + ".png")) faults.add("effect without a picture: " + id.getPath());
            for (LoreBooks.Tale tale : LoreBooks.ALL) for (String part : tale.texts()) if (!names.has(part)) faults.add("book without a text: " + part);
            t.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).listElementIds().map(key -> key.identifier()).filter(id -> id.getNamespace().equals(Frostbound.MODID))
                .filter(id -> !names.has("biome.frostbound." + id.getPath())).forEach(id -> faults.add("land without a name: " + id.getPath()));
            t.assertTrue(faults.isEmpty(), faults.size() + " things are missing: " + String.join(", ", faults));
            t.succeed();
        });
        tests.register("texts_american", () -> t -> {
            List<String> faults = new ArrayList<>();
            read("lang/en_us.json").asMap().forEach((key, text) -> {
                Matcher word = BRITISH.matcher(text.getAsString());
                if (word.find()) faults.add(key + " (" + word.group() + ")");
            });
            t.assertTrue(faults.isEmpty(), "Not American English: " + String.join(", ", faults));
            t.succeed();
        });
        tests.register("texts_translated", () -> t -> {
            List<String> faults = new ArrayList<>();
            JsonObject english = read("lang/en_us.json");
            for (String file : languages()) {
                JsonObject other = read("lang/" + file);
                for (String key : english.keySet()) {
                    if (!other.has(key)) faults.add(file + " lacks " + key);
                    else {
                        String here = english.get(key).getAsString(), there = other.get(key).getAsString();
                        // the lines of a sign may be laid out differently, everything else says something where the English says something
                        if (!key.startsWith("sign.") && here.isBlank() != there.isBlank()) faults.add(file + " is empty at " + key);
                        if (!slots(here).equals(slots(there))) faults.add(file + " puts other things into " + key + ": " + there);
                    }
                }
                for (String key : other.keySet()) if (!english.has(key)) faults.add(file + " knows more than the English: " + key);
            }
            t.assertTrue(faults.isEmpty(), faults.size() + " faults: " + String.join(", ", faults.subList(0, Math.min(20, faults.size()))));
            t.succeed();
        });
        tests.register(bus);
    }

    /** Spellings and words that belong on the other side of the ocean. */
    private static final Pattern BRITISH = Pattern.compile("\\b(?:\\w*(?:col|arm|harb|fav|hon|neighb|lab|vap|od|rum|sav|flav|parl|hum|clam|splend|vig|behavi|endeav)our\\w*|grey\\w*|\\w*(?:cent|theat|met|lit|fib|spect|lust|calib|meag|mit|scept)re[sd]?"
        + "|jewellery|\\w*(?:travel|shovel|cancel|label|model|signal|tunnel|panel|carol|quarrel|marvel|wool|unravel)l(?:ed|ing|ers?|ous|en)|plough\\w*|draughts?|cos(?:y|ier|iest|ily)|licence|defence|offence|pretence|programmes?|pyjamas|mould\\w*|moult\\w*|smoulder\\w*|storeys?|kerb"
        + "|tyres?|cheques?|pedlars?|skilful\\w*|wilful\\w*|ageing|judgement|whilst|amongst|learnt|dreamt|\\w*(?:apolog|real|organ|recogn|memor|critic|special|author|civil|harmon|emphas|summar)is(?:e|ed|es|ing)|aluminium|aeroplane|spanners?|sledges?|railways?|trousers"
        + "|postman|biscuit for|sweetshop|lorry|rubbish|pavement|fairy.lights?|turn(?:ed)? round|any more|afterwards|north-(?:east|west)|south-(?:east|west)|mind (?:the|your)|\\d+ (?:January|February|November|December))\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern SLOT = Pattern.compile("%(?:(\\d+)\\$)?([sd%])");

    /** What the game fills in: the numbers of the pieces, whether they are counted or simply come one after the other. */
    private static List<String> slots(String text) {
        List<String> slots = new ArrayList<>();
        int next = 1;
        for (Matcher m = SLOT.matcher(text); m.find(); ) if (!m.group(2).equals("%")) slots.add(m.group(1) != null ? m.group(1) : Integer.toString(next++));
        return slots.stream().sorted().toList();
    }

    /** All the languages there are but the first. */
    private static List<String> languages() {
        try (var files = Files.list(Path.of(AssetTests.class.getResource(ASSETS + "lang/en_us.json").toURI()).getParent())) {
            return files.map(file -> file.getFileName().toString()).filter(name -> name.endsWith(".json") && !name.equals("en_us.json")).sorted().toList();
        } catch (IOException | URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    private static List<Identifier> ours(Registry<?> registry) {
        return registry.keySet().stream().filter(id -> id.getNamespace().equals(Frostbound.MODID)).sorted().toList();
    }

    private static boolean there(String file) { return AssetTests.class.getResource(ASSETS + file) != null; }

    /** What there is in the language file. */
    public static java.util.Set<String> texts() { return read("lang/en_us.json").keySet(); }

    private static JsonObject read(String file) {
        try (InputStream in = AssetTests.class.getResourceAsStream(ASSETS + file)) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private AssetTests() {}
}
