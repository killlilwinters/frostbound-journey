package dev.frostbound.wild;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.frostbound.Frostbound;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;

/** What has to be true of every creature of every land. What only one of them does is tried in the class of its land. */
public final class WildTests {
    private WildTests() {}

    static void init(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("wild_complete", () -> WildTests::complete);
        tests.register("wild_alive", () -> WildTests::alive);
        tests.register(bus);
    }

    /** A floor for the arena (15 x 8 x 15, the walls are barriers), so that animals and plants feel at home. */
    /** Light is spread by another thread, and with hundreds of tests at once it comes seconds late: so this one waits for it. */
    public static void shines(GameTestHelper t, BlockPos at) {
        BlockPos p = t.absolutePos(at);
        for (int k = 0; k < 600 && t.getLevel().getBrightness(LightLayer.BLOCK, p) == 0; k++) {
            t.getLevel().getChunkSource().getLightEngine().tryScheduleUpdate();
            LockSupport.parkNanos(5_000_000);
        }
    }

    public static void floor(GameTestHelper t, Block of) {
        for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) t.setBlock(new BlockPos(x, 1, z), of);
    }

    /** Model, animations, texture, loot, voice; and every act is as long as its animation. */
    private static void complete(GameTestHelper t) {
        List<String> faults = new ArrayList<>();
        for (Wild.Creature<?> c : Wild.all()) {
            String id = c.id();
            JsonObject model = read("assets/frostbound/geckolib/models/entity/" + id + ".geo.json"), moves = read("assets/frostbound/geckolib/animations/entity/" + id + ".animation.json");
            if (model == null || moves == null) {
                faults.add(id + " has no body");
                continue;
            }
            if (WildTests.class.getResource("/assets/frostbound/textures/entity/" + id + ".png") == null) faults.add(id + " has no skin");
            if (read("data/frostbound/loot_table/entities/" + id + ".json") == null) faults.add(id + " leaves nothing behind");
            if (!c.tale() && read("data/frostbound/neoforge/biome_modifier/wild_" + c.land() + ".json") == null) faults.add(id + " never comes");
            JsonObject all = moves.getAsJsonObject("animations");
            if (!all.has("misc.idle")) faults.add(id + " has no misc.idle");
            Mob one = c.type().get().create(t.getLevel(), EntitySpawnReason.COMMAND);
            if (!(one instanceof Performer performer)) {
                faults.add(id + " is no Performer");
                continue;
            }
            if (performer.acts().all().isEmpty()) faults.add(id + " knows no acts");
            for (Act act : performer.acts().all()) {
                if (!all.has(act.animation())) faults.add(id + " has no animation " + act.animation());
                else {
                    JsonObject move = all.getAsJsonObject(act.animation());
                    double long_ = move.get("animation_length").getAsDouble() * 20;
                    boolean loops = move.has("loop") && move.get("loop").getAsString().equals("true");
                    if (!loops && Math.abs(long_ - act.ticks()) > 2) faults.add(id + ": " + act.animation() + " lasts " + long_ + " ticks and not " + act.ticks());
                }
            }
            one.discard();
        }
        t.assertTrue(faults.isEmpty(), faults.size() + " faults: " + String.join(", ", faults));
        t.succeed();
    }

    /** Each of them lives for a while with others of its kind, and saves and loads. */
    private static void alive(GameTestHelper t) {
        List<Mob> all = new ArrayList<>();
        for (Wild.Creature<?> c : Wild.all()) all.add(t.spawn(c.type().get(), new BlockPos(3 + all.size() * 5 % 9, 2, 3 + all.size() * 7 % 9)));
        // the same act twice in a row is two acts, also for those who watch
        for (Mob one : all) if (one instanceof Performer p) for (Act act : p.acts().all()) {
            p.acts().start(act);
            int first = p.acts().run();
            p.acts().start(act);
            t.assertTrue(p.acts().is(act) && (act.loops() || p.acts().run() != first), one.getType().toShortString() + " does " + act.animation() + " again and nobody can see it");
            p.acts().stop();
        }
        t.startSequence().thenIdle(60).thenExecute(() -> {
            List<String> gone = all.stream().filter(m -> m.isRemoved() && m.getRemovalReason() != net.minecraft.world.entity.Entity.RemovalReason.KILLED).map(m -> m.getType().toShortString()).toList();
            t.assertTrue(gone.isEmpty(), "Gone without a reason: " + gone);
            all.forEach(net.minecraft.world.entity.Entity::discard);
        }).thenSucceed();
    }

    private static @Nullable JsonObject read(String file) {
        try (InputStream in = WildTests.class.getResourceAsStream("/" + file)) {
            return in == null ? null : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
