package dev.frostbound.gift;

import dev.frostbound.skill.WinterSkill;
import dev.frostbound.skill.Skills;
import dev.frostbound.Frostbound;
import dev.frostbound.castle.BlockSpecs;
import dev.frostbound.castle.Canvas;
import dev.frostbound.castle.GiantGift;
import dev.frostbound.castle.LittleBuild;
import dev.frostbound.citadel.CitadelModule;
import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.core.AssetTests;
import dev.frostbound.core.ServerTasks;
import dev.frostbound.entity.ModEntities;
import dev.frostbound.entity.mob.FrostBrute;
import dev.frostbound.gift.LuckyGifts.GiftEvent;
import dev.frostbound.gift.LuckyGifts.Kind;
import dev.frostbound.registry.ModAttachments;
import dev.frostbound.block.GiftBlock;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.tale.world.ParishTests;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Hardly ever the same thing twice, every surprise works with everything it can be, and nothing that somebody has built is in the way of one. */
final class GiftTests {
    private static final int X = 9000, Z = 9800, GROUND = ParishTests.GROUND;
    /** These need the night, or a map of a world that has something in it. */
    private static final Set<String> SELDOM = Set.of("wraith", "map", "buried", "band", "weather");

    static void init(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("gift_memory", () -> GiftTests::memory);
        tests.register("gift_tables", () -> GiftTests::tables);
        tests.register("gift_surprises", () -> GiftTests::surprises);
        tests.register("gift_houses", () -> GiftTests::houses);
        tests.register("gift_creatures", () -> GiftTests::creatures);
        tests.register("gift_giants", () -> GiftTests::giants);
        tests.register("gift_leavings", () -> GiftTests::leavings);
        tests.register("gift_sleeper", () -> GiftTests::sleeper);
        tests.register("gift_nested", () -> GiftTests::nested);
        tests.register("skills_of_santas_helper", () -> GiftTests::helper);
        tests.register(bus);
    }

    // ---------------------------------------------------------------------------------------------------- never the same thing twice
    private static void memory(GameTestHelper t) {
        ServerPlayer player = CitadelTests.fighter(t, Vec3.atBottomCenterOf(t.absolutePos(new BlockPos(1, 2, 1))));
        ServerLevel level = t.getLevel();
        Map<String, Integer> last = new TreeMap<>();
        int soon = 0, all = 0, twice = 0;
        List<String> found = new ArrayList<>();
        for (int n = 0; n < 800; n++) {
            GiftTier tier = GiftTier.values()[n % 7 == 6 ? 3 : n % 3];
            Unwrapping u = new Unwrapping(level, player.blockPosition(), player, tier);
            GiftEvent event = LuckyGifts.pick(LuckyGifts.rollKind(tier, u.random), u, Set.of());
            Integer before = last.put(event.id(), n);
            if (before != null && n - before <= GiftMemory.FRESH) soon++;
            if (event.id().equals("treasure")) {
                u.treasure(tier == GiftTier.GOLD ? "gifts/treasure_rare" : "gifts/treasure");
                String thing = u.shown().getFirst();
                if (found.subList(Math.max(0, found.size() - 30), found.size()).contains(thing)) twice++;
                found.add(thing);
            }
            player.setData(ModAttachments.GIFT_MEMORY, player.getData(ModAttachments.GIFT_MEMORY).with(event.id(), u.shown()));
            all++;
        }
        Frostbound.LOGGER.info("{} presents: {} different surprises, {} of them came again within {}; {} treasures, {} of them a second time within 30", all, last.size(), soon, GiftMemory.FRESH, found.size(), twice);
        CitadelTests.leave(player);
        t.assertTrue(soon == 0, soon + " of " + all + " surprises came again too soon");
        t.assertTrue(twice <= found.size() / 20, twice + " of " + found.size() + " treasures were there a moment ago");
        t.assertTrue(last.size() > LuckyGifts.EVENTS.size() - 4, "Only " + last.size() + " of " + LuckyGifts.EVENTS.size() + " surprises ever come");
        t.succeed();
    }

    // ---------------------------------------------------------------------------------------------------- something in every box
    private static void tables(GameTestHelper t) {
        ServerPlayer player = CitadelTests.fighter(t, Vec3.atBottomCenterOf(t.absolutePos(new BlockPos(1, 2, 1))));
        Unwrapping u = new Unwrapping(t.getLevel(), player.blockPosition(), player, GiftTier.RED);
        List<String> faults = new ArrayList<>();
        Set<String> texts = AssetTests.texts();
        int n = 0;
        for (var key : t.getLevel().getServer().reloadableRegistries().lookup().lookupOrThrow(Registries.LOOT_TABLE).listElementIds().toList()) {
            if (!key.identifier().getNamespace().equals(Frostbound.MODID) || !key.identifier().getPath().startsWith("gifts/") || key.identifier().getPath().startsWith("gifts/map_")) continue;
            n++;
            int empty = 0;
            for (int k = 0; k < 24; k++) {
                List<ItemStack> all = u.roll(key);
                if (all.isEmpty()) empty++;
                for (ItemStack stack : all) named(stack, texts, faults);
            }
            if (empty > 0) faults.add(key.identifier().getPath() + " was empty " + empty + " times of 24");
        }
        CitadelTests.leave(player);
        t.assertTrue(n > 40, "Only " + n + " tables");
        t.assertTrue(faults.isEmpty(), String.join("; ", new HashSet<>(faults)));
        t.succeed();
    }

    // ---------------------------------------------------------------------------------------------------- every surprise, with everything it can be
    /** Takes the variations one after the other, whatever has been there before. */
    private static final class Turn extends Unwrapping {
        private final int turn;
        private int most = 1;

        Turn(ServerLevel level, BlockPos pos, Player player, GiftTier tier, int turn) {
            super(level, pos, player, tier);
            this.turn = turn;
        }

        @Override
        String draw(String what, String... options) {
            most = Math.max(most, options.length);
            return options[turn % options.length];
        }
    }

    private static final class Round {
        final Set<String> texts = AssetTests.texts();
        final Map<String, Integer> done = new TreeMap<>();
        final Set<String> faults = new java.util.TreeSet<>();
        int event, turn, wait, turns;
    }

    private static void surprises(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        ParishTests.held(level, X, Z, true);
        ParishTests.plate(level, X, Z);
        Vec3 mine = new Vec3(X + 0.5, GROUND + 1, Z + 2.5), theirs = new Vec3(X + 5.5, GROUND + 1, Z + 4.5);
        ServerPlayer player = CitadelTests.fighter(t, mine), friend = CitadelTests.fighter(t, theirs);
        for (ServerPlayer p : List.of(player, friend)) p.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        Round round = new Round();
        for (int k = 1; k <= GoofyGifts.JOKES; k++) for (String half : List.of("ask", "answer")) known("gift.frostbound.joke." + k + "." + half, round.texts, round.faults);
        for (int k = 1; k <= GoofyGifts.FORTUNES; k++) known("gift.frostbound.fortune." + k, round.texts, round.faults);
        for (int k = 1; k <= GoodGifts.NAMES; k++) known("gift.frostbound.pet." + k, round.texts, round.faults);
        for (GiftTier tier : GiftTier.values()) known("gift.frostbound.tier." + tier.id, round.texts, round.faults);
        int failed = ServerTasks.failures();
        boolean[] over = {false};
        t.onEachTick(() -> {
            if (over[0] || round.wait-- > 0) return;
            if (round.event == LuckyGifts.EVENTS.size()) {
                over[0] = true;
                CitadelTests.leave(player);
                CitadelTests.leave(friend);
                // whoever leaves in the middle of a surprise does not break it
                t.runAfterDelay(760, () -> {
                    sweep(level);
                    ParishTests.plate(level, X, Z);
                    ParishTests.held(level, X, Z, false);
                    LuckyGifts.EVENTS.stream().map(GiftEvent::id).filter(id -> !round.done.containsKey(id) && !SELDOM.contains(id)).forEach(id -> round.faults.add(id + " never happens"));
                    if (ServerTasks.failures() > failed) round.faults.add(ServerTasks.failures() - failed + " things went wrong later on, see the log");
                    Frostbound.LOGGER.info("{} surprises in {} turns: {}", round.done.size(), round.turns, round.done);
                    t.assertTrue(round.faults.isEmpty(), String.join("; ", round.faults));
                    t.succeed();
                });
                return;
            }
            sweep(level);
            GiftEvent event = LuckyGifts.EVENTS.get(round.event);
            if (round.turn == 0 || !player.isAlive()) ParishTests.plate(level, X, Z);
            for (ServerPlayer p : List.of(player, friend)) {
                p.stopRiding();
                p.getInventory().clearContent();
                p.setDeltaMovement(Vec3.ZERO);
                Vec3 at = p == player ? mine : theirs;
                p.teleportTo(level, at.x, at.y, at.z, Set.of(), 180, 0, true);
            }
            ItemStack worn = new ItemStack(Items.IRON_PICKAXE);
            worn.setDamageValue(100);
            player.getInventory().add(worn);
            for (int k = 0; k < 3; k++) EntityTypes.COW.spawn(level, new BlockPos(X - 5 + k, GROUND + 1, Z + 6), net.minecraft.world.entity.EntitySpawnReason.EVENT);
            GiftTier tier = event.tiers().contains(GiftTier.values()[round.turn % 4]) ? GiftTier.values()[round.turn % 4] : event.tiers().iterator().next();
            Turn u = new Turn(level, new BlockPos(X, GROUND + 1, Z), player, tier, round.turn);
            boolean raises = false;
            if (!event.id().equals("map") && !event.id().equals("weather")) {
                Component text;
                try {
                    text = event.surprise().unwrap(u);
                } catch (RuntimeException e) {
                    Frostbound.LOGGER.error("Surprise {} turn {}", event.id(), round.turn, e);
                    round.faults.add(event.id() + " fails in turn " + round.turn + ": " + e);
                    text = null;
                }
                round.turns++;
                if (text != null) {
                    round.done.merge(event.id(), 1, Integer::sum);
                    read(text, round.texts, round.faults);
                } else if (!SELDOM.contains(event.id())) round.faults.add(event.id() + " cannot happen in turn " + round.turn);
                for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, area())) named(item.getItem(), round.texts, round.faults);
                raises = Set.of("house", "tree", "railway", "feast", "globe", "snowman", "coal", "trap", "garden", "parcels").contains(event.id());
            }
            round.wait = 3;
            if (++round.turn >= u.most) {
                round.turn = 0;
                round.event++;
            } else if (raises) {
                round.wait = 60;
                t.runAfterDelay(58, () -> ParishTests.plate(level, X, Z));
            }
            if (raises && round.turn == 0) round.wait = 60;
        });
    }

    private static AABB area() { return new AABB(X - 24, GROUND - 12, Z - 24, X + 24, GROUND + 60, Z + 24); }

    private static void sweep(ServerLevel level) {
        for (Entity e : level.getEntitiesOfClass(Entity.class, area(), e -> !(e instanceof Player))) e.discard();
    }

    /** Every line of it is in the language file, the ones inside it as well. */
    private static void read(Component text, Set<String> texts, java.util.Collection<String> faults) {
        if (text.getContents() instanceof TranslatableContents words) {
            if (words.getKey().contains("frostbound")) known(words.getKey(), texts, faults);
            for (Object with : words.getArgs()) if (with instanceof Component inner) read(inner, texts, faults);
        }
        for (Component more : text.getSiblings()) read(more, texts, faults);
    }

    private static void known(String key, Set<String> texts, java.util.Collection<String> faults) { if (!texts.contains(key)) faults.add("no text for " + key); }

    private static void named(ItemStack stack, Set<String> texts, java.util.Collection<String> faults) {
        read(stack.getHoverName(), texts, faults);
        var lore = stack.get(DataComponents.LORE);
        if (lore != null) for (Component line : lore.lines()) read(line, texts, faults);
    }

    // ---------------------------------------------------------------------------------------------------- the little houses
    private static void houses(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        int x = X + 200, z = Z;
        List<String> faults = new ArrayList<>();
        Set<String> texts = AssetTests.texts();
        for (LittleBuild.Kind kind : LittleBuild.Kind.values()) for (long seed = 1; seed <= 12; seed++) {
            LittleBuild build = new LittleBuild(kind, seed * 7919);
            BlockSpecs.states(build);
            int far = 0;
            for (int dx = -build.reach; dx <= build.reach; dx++) for (int dz = -build.reach; dz <= build.reach; dz++) for (int y = 0; y <= build.up; y++) if (build.cell(dx, y, dz) != 0) far = Math.max(far, Math.max(Math.abs(dx), Math.abs(dz)));
            if (far > kind.half + 2) faults.add(kind + " reaches " + far + " and says " + kind.half);
            for (Canvas.Chest c : build.chests) if (level.getServer().reloadableRegistries().getLootTable(Unwrapping.table(c.table())) == LootTable.EMPTY) faults.add(kind + " has a chest of " + c.table());
            for (Canvas.Text s : build.signs) known("sign.frostbound." + s.key() + ".1", texts, faults);
        }
        ParishTests.held(level, x, z, true);
        ParishTests.plate(level, x, z);
        BlockPos gift = new BlockPos(x, GROUND + 1, z);
        // somebody lives here already: a wall behind the present, a chest beside it and a floor under it
        Map<BlockPos, net.minecraft.world.level.block.state.BlockState> theirs = new java.util.HashMap<>();
        for (int k = -7; k <= 7; k++) for (int y = 0; y < 4; y++) theirs.put(gift.offset(k, y, -4), Blocks.OAK_PLANKS.defaultBlockState());
        for (int dx = -7; dx <= 7; dx++) for (int dz = -7; dz <= 7; dz++) theirs.put(gift.offset(dx, -1, dz), Blocks.BIRCH_PLANKS.defaultBlockState());
        theirs.put(gift.offset(2, 0, -1), Blocks.CHEST.defaultBlockState());
        theirs.put(gift.offset(-3, 0, 1), Blocks.OAK_FENCE.defaultBlockState());
        theirs.forEach((at, state) -> level.setBlock(at, state, 2));
        ServerPlayer player = CitadelTests.fighter(t, new Vec3(x + 0.5, GROUND + 1, z + 3.5));
        int raised = 0;
        for (LittleBuild.Kind kind : LittleBuild.Kind.values()) if (Raising.beside(new Unwrapping(level, gift, player, GiftTier.RED), kind)) raised++;
        int inside = raised;
        t.runAfterDelay(60, () -> {
            theirs.forEach((at, state) -> { if (!level.getBlockState(at).is(state.getBlock())) faults.add("the " + state.getBlock().getName().getString() + " at " + at.subtract(gift).toShortString() + " is now " + level.getBlockState(at).getBlock().getName().getString()); });
            Frostbound.LOGGER.info("{} of {} little builds found room in somebody's yard", inside, LittleBuild.Kind.values().length);
            CitadelTests.leave(player);
            for (Entity e : level.getEntitiesOfClass(Entity.class, new AABB(gift).inflate(24), e -> !(e instanceof Player))) e.discard();
            ParishTests.plate(level, x, z);
            ParishTests.held(level, x, z, false);
            t.assertTrue(faults.isEmpty(), String.join("; ", faults));
            t.succeed();
        });
    }

    // ---------------------------------------------------------------------------------------------------- the two that are alive
    private static void creatures(GameTestHelper t) {
        for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) t.setBlock(new BlockPos(x, 1, z), Blocks.SNOW_BLOCK);
        ServerLevel level = t.getLevel();
        ServerPlayer player = CitadelTests.fighter(t, Vec3.atBottomCenterOf(t.absolutePos(new BlockPos(12, 2, 12))));
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        GiftMimic mimic = t.spawn(GiftModule.GIFT_MIMIC.get(), new BlockPos(3, 2, 3));
        Vec3 bed = mimic.position();
        AABB box = new AABB(t.absolutePos(new BlockPos(7, 3, 7))).inflate(8);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(mimic.tickCount > 60, "The far chunk sleeps"))
            .thenExecute(() -> {
                t.assertTrue(mimic.isLurking() && mimic.position().distanceTo(bed) < 0.8, "It gives itself away: " + (mimic.isLurking() ? mimic.position().subtract(bed) : "it is awake"));
                Vec3 near = mimic.position().add(1.6, 0, 1.2);
                player.teleportTo(level, near.x, near.y, near.z, Set.of(), 0, 0, true);
            })
            .thenWaitUntil(() -> t.assertTrue(!mimic.isLurking() && mimic.getTarget() == player, "It sleeps on"))
            .thenWaitUntil(() -> t.assertTrue(player.getTicksFrozen() > 0, "It never bites"))
            .thenExecute(() -> {
                level.getEntitiesOfClass(ItemEntity.class, box).forEach(Entity::discard);
                mimic.damageCooldownTime = 0;
                mimic.hurtServer(level, level.damageSources().playerAttack(player), 900);
                t.assertFalse(mimic.isAlive(), "It cannot be killed");
                t.assertFalse(level.getEntitiesOfClass(ItemEntity.class, box).isEmpty(), "There was nothing in it");
                level.getEntitiesOfClass(ItemEntity.class, box).forEach(Entity::discard);
                RunawayParcel parcel = t.spawn(GiftModule.RUNAWAY_PARCEL.get(), new BlockPos(7, 2, 7)).wrap(GiftTier.GOLD);
                player.teleportTo(level, parcel.getX() + 2, parcel.getY(), parcel.getZ(), Set.of(), 0, 0, true);
                Vec3 from = parcel.position();
                t.startSequence().thenWaitUntil(() -> {
                    t.assertTrue(parcel.isAlive(), "It is gone before anybody caught it");
                    t.assertTrue(parcel.position().distanceTo(from) > 1.5, "It does not run: " + parcel.position().distanceTo(from) + " in " + parcel.tickCount + " ticks");
                }).thenExecute(() -> {
                    t.assertTrue(parcel.tickCount < 100, "It takes its time: " + parcel.tickCount);                       // its own ticks: the chunk may have been asleep
                    parcel.hurtServer(level, level.damageSources().playerAttack(player), 1);
                    t.assertTrue(parcel.isRemoved(), "It gets away");
                    t.assertFalse(level.getEntitiesOfClass(ItemEntity.class, box).isEmpty(), "Nothing in the parcel");
                }).thenExecuteAfter(6, () -> {
                    CitadelTests.leave(player);
                    level.getEntitiesOfClass(Entity.class, box, e -> !(e instanceof Player)).forEach(Entity::discard);
                    t.succeed();
                });
            });
    }

    // ---------------------------------------------------------------------------------------------------- the ones one can walk into
    private static final int GX = 9400;

    private static void giants(GameTestHelper t) {
        ParishTests.held(t.getLevel(), GX, Z, true);
        t.startSequence().thenIdle(25).thenWaitUntil(() -> ParishTests.awake(t, GX, Z)).thenExecute(() -> {
            ServerLevel level = t.getLevel();
            ServerPlayer player = CitadelTests.fighter(t, Vec3.atBottomCenterOf(t.absolutePos(new BlockPos(1, 2, 1))));
            List<String> faults = new ArrayList<>();
            Set<String> texts = AssetTests.texts();
            Map<String, Integer> met = new TreeMap<>();
            BlockPos at = new BlockPos(GX, GROUND + 1, Z);
            for (GiantGift.Kind kind : GiantGift.Kind.values()) for (long seed = 1; seed <= 8; seed++) {
                String name = kind + " " + seed;
                ParishTests.plate(level, GX, Z);
                var piece = new GiantGiftPiece(kind, seed * 7919, (int) (seed & 3), at);
                piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), RandomSource.create(seed), piece.getBoundingBox(), ChunkPos.containing(at), at);
                int stocked = ParishTests.look(level, GX, Z, name, kind.half, faults, true);
                var gift = new GiantGift(kind, seed * 7919);
                if (stocked < gift.chests.size()) faults.add(name + ": " + stocked + " of " + gift.chests.size() + " chests hold something");
                for (var c : gift.chests) if (level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id(c.table()))) == LootTable.EMPTY) faults.add("there is no " + c.table());
                for (var s : gift.signs) for (int line = 1; line <= 4; line++) if (!texts.contains("sign.frostbound." + s.key() + "." + line)) faults.add("sign " + s.key() + " says nothing in line " + line);
                for (var b : gift.books) if (!texts.contains("book.frostbound." + b.key() + ".1")) faults.add("book " + b.key() + " is empty");
                var there = level.getEntitiesOfClass(Entity.class, new AABB(at).inflate(26), e -> !(e instanceof Player) && !(e instanceof ItemEntity));
                if (there.size() != gift.markers.size()) faults.add(name + ": " + there.size() + " are there, " + gift.markers.size() + " should be");
                for (Entity e : there) {
                    met.merge(e.getType().toShortString(), 1, Integer::sum);
                    if (!level.noCollision(e, e.getBoundingBox().deflate(0.05))) faults.add(name + ": " + e.getType().toShortString() + " stands in a wall");
                }
                if (kind == GiantGift.Kind.SENTRIES) {
                    var barrel = gift.chests.getFirst();
                    int up = TinSentry.rouse(level, piece.at(barrel.x(), barrel.y(), barrel.z()), player);
                    var sentries = level.getEntitiesOfClass(TinSentry.class, new AABB(at).inflate(12));
                    if (up != 4 || sentries.size() != 4) faults.add(name + ": " + up + " of 4 step down, " + sentries.size() + " walk");
                    for (TinSentry s : sentries) if (!s.isInvisible() || s.getItemBySlot(EquipmentSlot.CHEST).isEmpty() || s.getMainHandItem().isEmpty() || s.getTarget() != player) faults.add(name + ": a sentry has forgotten its armor or its orders");
                    if (TinSentry.rouse(level, piece.at(barrel.x(), barrel.y(), barrel.z()), player) != 0) faults.add(name + ": they step down twice");
                }
                level.getEntitiesOfClass(Entity.class, new AABB(at).inflate(26), e -> !(e instanceof Player)).forEach(Entity::discard);
            }
            ParishTests.plate(level, GX, Z);
            ParishTests.held(level, GX, Z, false);
            CitadelTests.leave(player);
            Frostbound.LOGGER.info("Giant gifts on level ground, with {}: {}", met, String.join("; ", faults));
            t.assertTrue(faults.isEmpty(), String.join("; ", faults));
            t.succeed();
        });
    }

    // ---------------------------------------------------------------------------------------------------- what is left of it
    /** Ice, powder snow and the glass dome go again, after a restart too, and what somebody has put there since stays. Nobody important is moved about. */
    private static void leavings(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        int x = X, z = Z + 200;
        ParishTests.held(level, x, z, true);
        ServerPlayer player = CitadelTests.fighter(t, new Vec3(x + 0.5, GROUND + 1, z + 0.5));
        BlockPos feet = new BlockPos(x, GROUND + 1, z), ice = feet.offset(9, 0, 0), taken = feet.offset(9, 0, 2), wall = feet.offset(4, 1, 0), roof = feet.offset(0, 4, 0);
        t.startSequence().thenIdle(25).thenWaitUntil(() -> ParishTests.awake(t, x, z)).thenExecute(() -> {
            ParishTests.plate(level, x, z);
            Unwrapping u = new Unwrapping(level, feet, player, GiftTier.RED);
            level.setBlockAndUpdate(ice, Blocks.SHORT_GRASS.defaultBlockState());
            t.assertTrue(u.lend(ice, Blocks.PACKED_ICE.defaultBlockState(), 1200) && u.lend(taken, Blocks.POWDER_SNOW.defaultBlockState(), 1200), "No room for a little ice");
            t.assertFalse(u.lend(feet.below(), Blocks.PACKED_ICE.defaultBlockState(), 1200), "It takes the ground away");
            t.assertTrue(Raising.around(u, LittleBuild.Kind.GLOBE, feet, 700), "No room for the dome");

            for (var mob : List.of(CitadelModule.FROST_KING.get(), CitadelModule.SANTA.get(), CitadelModule.PYLON.get(), ModEntities.ICE_WALKER.get())) t.assertFalse(Unwrapping.playful(mob.create(level, EntitySpawnReason.EVENT)), mob + " is moved about");
            t.assertTrue(Unwrapping.playful(player) && Unwrapping.playful(EntityTypes.COW.create(level, EntitySpawnReason.EVENT)), "Nobody plays");

            // a parcel that was still ticking when the server stopped
            PrimedTnt parcel = new PrimedTnt(level, x, GROUND + 1, z, null);
            var plain = new EntityJoinLevelEvent(parcel, level, true);
            NastyGifts.wake(plain);
            parcel.addTag(NastyGifts.TICKING);
            var fresh = new EntityJoinLevelEvent(parcel, level, false);
            NastyGifts.wake(fresh);
            var late = new EntityJoinLevelEvent(parcel, level, true);
            NastyGifts.wake(late);
            t.assertTrue(!plain.isCanceled() && !fresh.isCanceled() && late.isCanceled(), "The parcel of yesterday goes off");

            List<String> bare = new ArrayList<>();
            for (var land : level.registryAccess().lookupOrThrow(Registries.BIOME).listElementIds().toList()) if (land.identifier().getNamespace().equals(Frostbound.MODID)) {
                int n = 0;
                for (ItemStack stack : u.roll(Unwrapping.table("chests/camp/" + land.identifier().getPath()))) if (!stack.isEmpty()) n++;
                if (n < 3) bare.add(land.identifier().getPath());
            }
            t.assertTrue(bare.isEmpty(), "No harvest in " + bare);
        }).thenIdle(30).thenExecute(() -> {
            t.assertTrue(level.getBlockState(wall).is(Blocks.GLASS) && level.getBlockState(roof).is(Blocks.GLASS), "There is no dome: " + level.getBlockState(wall));
            level.setBlockAndUpdate(taken, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());
        }).thenIdle(25).thenExecute(() -> {
            level.setBlockAndUpdate(taken, Blocks.POWDER_SNOW.defaultBlockState());
            level.setBlockAndUpdate(wall, Blocks.GLASS.defaultBlockState());
            Fleeting kept = Fleeting.CODEC.parse(NbtOps.INSTANCE, Fleeting.CODEC.encodeStart(NbtOps.INSTANCE, Fleeting.get(level.getServer())).getOrThrow()).getOrThrow();
            kept.sweep(level.getServer(), 0);
            t.assertTrue(level.getBlockState(ice).is(Blocks.PACKED_ICE) && level.getBlockState(roof).is(Blocks.GLASS), "It is gone too soon");
            kept.sweep(level.getServer(), 700);
            t.assertTrue(level.getBlockState(ice).is(Blocks.PACKED_ICE) && level.getBlockState(roof).isAir(), "The dome stays");
            kept.sweep(level.getServer(), 1600);
            t.assertTrue(level.getBlockState(ice).is(Blocks.SHORT_GRASS), "Under the ice is " + level.getBlockState(ice));
            t.assertTrue(level.getBlockState(taken).is(Blocks.POWDER_SNOW) && level.getBlockState(wall).is(Blocks.GLASS), "It takes what somebody else has put there");
            CitadelTests.leave(player);
            ParishTests.plate(level, x, z);
            ParishTests.held(level, x, z, false);
        }).thenSucceed();
    }

    private static void nested(GameTestHelper t) {
        for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) t.setBlock(new BlockPos(x, 1, z), Blocks.SNOW_BLOCK);
        ServerLevel level = t.getLevel();
        BlockPos at = t.absolutePos(new BlockPos(7, 2, 7));
        ServerPlayer player = CitadelTests.fighter(t, Vec3.atBottomCenterOf(t.absolutePos(new BlockPos(10, 2, 7))));
        t.assertTrue(LuckyGifts.open(level, at, player, GiftTier.RED, "nested"), "There is no present in it");
        t.startSequence()
            .thenIdle(5)
            .thenExecute(() -> {
                t.assertTrue(level.getBlockState(at).getBlock() instanceof GiftBlock && !level.getBlockState(at).is(ModBlocks.GOLD_GIFT_BLOCK.get()), "No second present");
                level.removeBlock(at, false);
                LuckyGifts.open(level, at, player, GiftTier.GREEN);
            })
            .thenIdle(5)
            .thenExecute(() -> {
                t.assertTrue(level.getBlockState(at).is(ModBlocks.GOLD_GIFT_BLOCK.get()), "The third one is not golden");
                level.removeBlock(at, false);
                t.assertTrue(!GoofyGifts.isNested(level, at), "It would never end");
                CitadelTests.leave(player);
            })
            .thenSucceed();
    }

    private static void sleeper(GameTestHelper t) {
        for (int x = 1; x < 14; x++) for (int z = 1; z < 14; z++) t.setBlock(new BlockPos(x, 1, z), Blocks.SNOW_BLOCK);
        ServerLevel level = t.getLevel();
        ServerPlayer player = CitadelTests.fighter(t, Vec3.atBottomCenterOf(t.absolutePos(new BlockPos(12, 2, 7))));
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        FrostBrute brute = t.spawn(ModEntities.FROST_BRUTE.get(), new BlockPos(4, 2, 7));
        brute.sleep();
        Vec3 bed = brute.position();
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(brute.tickCount > 60, "The far chunk sleeps"))
            .thenExecute(() -> {
                t.assertTrue(brute.isAsleep() && brute.position().distanceTo(bed) < 0.6, "It does not sleep");
                player.setShiftKeyDown(true);
                player.teleportTo(level, bed.x + 3, bed.y, bed.z, Set.of(), 0, 0, true);
            })
            .thenIdle(40)
            .thenExecute(() -> {
                t.assertTrue(brute.isAsleep() && brute.getTarget() == null, "It hears people creep");
                player.setShiftKeyDown(false);
                player.teleportTo(level, bed.x + 1.8, bed.y, bed.z, Set.of(), 0, 0, true);
            })
            .thenWaitUntil(() -> t.assertTrue(!brute.isAsleep() && brute.getTarget() == player, "It sleeps on"))
            .thenExecute(() -> {
                brute.setTarget(null);
                brute.sleep();
                brute.hurtServer(level, level.damageSources().playerAttack(player), 1);
                t.assertTrue(!brute.isAsleep(), "It sleeps through a blow");
                brute.discard();
                CitadelTests.leave(player);
            })
            .thenSucceed();
    }

    private GiftTests() {}

    /** One thing more for the helper, and one for the friend beside the present; nothing for the friend far off, and nothing from somebody else's present. */
    private static void helper(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos here = t.absolutePos(new BlockPos(1, 3, 1));
        ServerPlayer player = CitadelTests.fighter(t, Vec3.atBottomCenterOf(here)), friend = CitadelTests.fighter(t, Vec3.atBottomCenterOf(here.east(2))), far = CitadelTests.fighter(t, Vec3.atBottomCenterOf(here.east(14)));
        try {
            Skills.set(player, WinterSkill.SANTAS_HELPER, 1);
            t.assertTrue(extras(level, here, friend) == 0, "Anybody finds something more");
            t.assertTrue(extras(level, here, player) == 2, "Two people do not get two things");
            friend.teleportTo(here.getX() + 14.5, here.getY(), here.getZ() + 0.5);
            t.assertTrue(extras(level, here, player) == 1, "Somebody alone does not get one thing");
        } finally {
            for (ServerPlayer one : List.of(player, friend, far)) CitadelTests.leave(one);
        }
        t.succeed();
    }

    private static int extras(ServerLevel level, BlockPos at, ServerPlayer by) {
        LuckyGifts.help(new Unwrapping(level, at, by, GiftTier.RED));
        var found = level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(3));
        found.forEach(net.minecraft.world.entity.Entity::discard);
        return found.size();
    }
}
