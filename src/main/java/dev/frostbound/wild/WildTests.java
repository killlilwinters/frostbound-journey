package dev.frostbound.wild;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.frostbound.Frostbound;
import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.registry.ModAttachments;
import dev.frostbound.wild.train.TrainLife;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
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
        tests.register("wild_kicked", () -> WildTests::kicked);
        tests.register("wild_mortal", () -> WildTests::mortal);
        tests.register("wild_rare", () -> WildTests::rare);
        tests.register("wild_rooted", () -> WildTests::rooted);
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

    /** Whatever a fairy-tale animal is doing: a blow ends it, at once, and nothing of it stays behind. */
    private static void kicked(GameTestHelper t) {
        List<String> faults = new ArrayList<>();
        Player somebody = t.makeMockPlayer(GameType.SURVIVAL);
        for (Wild.Creature<?> c : Wild.all()) {
            if (!c.tale()) continue;
            int acts = ((Performer) c.type().get().create(t.getLevel(), EntitySpawnReason.COMMAND)).acts().all().size();
            for (int k = 0; k < acts; k++) {
                Mob one = t.spawn(c.type().get(), new BlockPos(7, 2, 7));                                              // a new one each time: after a blow one feels nothing for a moment
                boolean floats = one.isNoGravity();
                Act act = ((Performer) one).acts().all().get(k);
                ((Performer) one).acts().start(act);
                if (!one.isPickable()) {                                                                               // it is in a pipe, or under a blanket: nobody can hit it there
                    one.discard();
                    continue;
                }
                if (!one.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(somebody), 1)) faults.add(c.id() + " does not feel a blow during " + act.animation());
                else if (((Performer) one).acts().is(act)) faults.add(c.id() + " goes on with " + act.animation() + " after a blow");
                if (one.isNoGravity() != floats || one.isInvisible() || one.isInvulnerable()) faults.add(c.id() + " is not itself after " + act.animation());
                one.discard();
            }
        }
        t.assertTrue(faults.isEmpty(), faults.size() + " faults: " + String.join(", ", faults));
        t.succeed();
    }

    /** Nobody stays rooted by something that is gone, or that has been left behind where nothing moves. */
    private static void rooted(GameTestHelper t) {
        floor(t, Blocks.SNOW_BLOCK);
        Mob held = t.spawnWithNoFreeWill(EntityTypes.COW, 3, 2, 3), left = t.spawnWithNoFreeWill(EntityTypes.COW, 7, 2, 3), freed = t.spawnWithNoFreeWill(EntityTypes.COW, 11, 2, 3);
        Mob holder = t.spawnWithNoFreeWill(EntityTypes.PIG, 3, 2, 8), goes = t.spawnWithNoFreeWill(EntityTypes.PIG, 11, 2, 8);
        Entity asleep = EntityTypes.PIG.create(t.getLevel(), EntitySpawnReason.COMMAND);                             // it is in no world, so it never moves on
        Identifier name = Frostbound.id("rooted_test");
        Mob[] those = {held, left, freed};
        Entity[] by = {holder, asleep, goes};
        for (int k = 0; k < 3; k++) {
            for (var what : List.of(Attributes.MOVEMENT_SPEED, Attributes.JUMP_STRENGTH)) {
                var one = those[k].getAttribute(what);
                if (one != null) one.addOrUpdateTransientModifier(new AttributeModifier(name, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
            Rooted.by(those[k], name, by[k]);
        }
        goes.discard();
        t.runAfterDelay(20, () -> {
            t.assertTrue(held.getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(name), "it was let go although its holder is there");
            t.assertFalse(left.getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(name), "it is held by something that stands still");
            t.assertFalse(freed.getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(name), "it is held by something that is gone");
            holder.discard();
        });
        t.runAfterDelay(26, () -> {
            t.assertFalse(held.getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(name), "it is still held, and its holder is gone");
            t.succeed();
        });
    }

    /** Nobody sees two scenes on one day, nor the same one twice within the same few days; and what has not come off has not been seen. */
    private static void rare(GameTestHelper t) {
        floor(t, Blocks.SNOW_BLOCK);
        double near = 6;                                                                                          // there are other people about in the arenas next to this one
        ServerPlayer guest = CitadelTests.fighter(t, t.absoluteVec(new Vec3(4.5, 2, 4.5)));
        WildAnimal dog = t.spawn(TrainLife.KEG_DOG.get(), new BlockPos(7, 2, 7));
        long now = t.getLevel().getGameTime();
        t.assertTrue(SceneMemory.due(dog, near), "Somebody who has never seen one does not get to see it");
        SceneMemory once = SceneMemory.NONE.with("a", now), twice = once.with("a", now + SceneMemory.AGAIN);
        t.assertTrue(once.quiet() == now + SceneMemory.BETWEEN && once.longs("b", now), "A second scene comes too early");
        t.assertTrue(!once.longs("a", now + SceneMemory.AGAIN - 1) && once.longs("a", now + SceneMemory.AGAIN), "The same scene does not come again after five days");
        t.assertTrue(!twice.longs("a", now + SceneMemory.AGAIN * 3L - 1) && twice.longs("a", now + SceneMemory.AGAIN * 3L), "It does not take longer the second time");
        var saved = SceneMemory.CODEC.codec().encodeStart(JsonOps.INSTANCE, twice).getOrThrow();
        t.assertTrue(SceneMemory.CODEC.codec().parse(JsonOps.INSTANCE, saved).getOrThrow().equals(twice), "The memory is lost: " + saved);
        String[] who = {"frostbound:keg_dog"};
        boolean[] set = {false};
        t.startSequence()
            .thenWaitUntil(() -> {
                if (!set[0]) set[0] = dog.ofItself(t.getLevel());
                t.assertTrue(set[0], "It finds nothing to do on a whole floor of snow");
            })
            .thenExecute(() -> t.assertTrue(!SceneMemory.due(dog, near), "A second one sets out while the first is on its way"))
            .thenWaitUntil(() -> t.assertTrue(SceneMemory.of(guest).seen().containsKey(who[0]), "It has begun and nobody remembers it"))
            .thenExecute(() -> {
                SceneMemory has = SceneMemory.of(guest);
                t.assertTrue(has.seen().get(who[0]).times() == 1 && has.quiet() > t.getLevel().getGameTime() + SceneMemory.BETWEEN - 100, "It is remembered wrongly: " + has);
                t.assertFalse(SceneMemory.due(dog, near), "It would do it again at once");
                guest.setData(ModAttachments.SCENE_MEMORY, new SceneMemory(0, has.seen()));
                t.assertFalse(SceneMemory.due(dog, near), "It would do the same again after a day");
                guest.setData(ModAttachments.SCENE_MEMORY, new SceneMemory(0, Map.of(who[0], new SceneMemory.Scene(t.getLevel().getGameTime() - SceneMemory.AGAIN, 1))));
                t.assertTrue(SceneMemory.due(dog, near), "It never comes again");
                guest.discard();
            }).thenSucceed();
    }

    private static final int BLOWS = 45;

    /** Every monster dies of plain blows with an iron sword, whatever it is doing and from wherever they come: nobody has to know its secret. */
    private static void mortal(GameTestHelper t) {
        floor(t, Blocks.STONE);
        Player somebody = t.makeMockPlayer(GameType.SURVIVAL);
        Map<Mob, Integer> blows = new LinkedHashMap<>();
        for (Wild.Creature<?> c : Wild.all()) if (!c.tale()) blows.put(t.spawn(c.type().get(), new BlockPos(3 + blows.size() * 5 % 9, 2, 3 + blows.size() * 7 % 9)), 0);
        Runnable all = () -> blows.replaceAll((one, how) -> {
            if (!one.isAlive()) return how;
            one.setInvulnerableTime(0);
            one.hurtServer(t.getLevel(), t.getLevel().damageSources().playerAttack(somebody), 6);
            return how + 1;
        });
        var course = t.startSequence();
        for (int k = 0; k < BLOWS; k++) course.thenExecute(all).thenIdle(12);
        course.thenExecute(() -> {
            blows.forEach((one, how) -> Frostbound.LOGGER.info("{} takes {} blows{}", one.getType().toShortString(), how, one.isAlive() ? " and lives" : ""));
            List<String> left = blows.keySet().stream().filter(Mob::isAlive).map(m -> m.getType().toShortString() + " (" + m.getHealth() + " left)").toList();
            blows.keySet().forEach(net.minecraft.world.entity.Entity::discard);
            t.assertTrue(left.isEmpty(), "Not even " + BLOWS + " blows kill " + left);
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
