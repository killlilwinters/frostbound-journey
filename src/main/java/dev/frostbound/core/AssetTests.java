package dev.frostbound.core;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.frostbound.Frostbound;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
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
            t.assertTrue(faults.isEmpty(), faults.size() + " things are missing: " + String.join(", ", faults));
            t.succeed();
        });
        tests.register(bus);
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
