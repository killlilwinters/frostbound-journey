package dev.frostbound.citadel;

import com.mojang.authlib.GameProfile;
import dev.frostbound.Frostbound;
import dev.frostbound.castle.SantaCitadel;
import dev.frostbound.core.FrostboundWorldData;
import dev.frostbound.core.WorldState;
import dev.frostbound.entity.FrostSpawns;
import dev.frostbound.entity.MobItems;
import dev.frostbound.entity.golem.NutcrackerGolem;
import dev.frostbound.entity.mob.LegionMob;
import dev.frostbound.registry.ModAttachments;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.registry.ModItems;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.ChannelAttributes;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Fights the Frost King from the first step into the hall to Santa's thanks, on a bare stage with the hall's measurements. */
public final class CitadelTests {
    static void init(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("frost_king", () -> CitadelTests::king);
        tests.register("frost_king_sleeps", () -> CitadelTests::sleep);
        tests.register("frost_king_friends", () -> CitadelTests::friends);
        tests.register("citadel_folk", () -> CitadelTests::folk);
        tests.register("aftermath", () -> CitadelTests::aftermath);
        tests.register(bus);
    }

    /** A floor, two cold braziers and Santa's cage, all chunks held awake. */
    private static Arena stage(ServerLevel level, int x, int z, boolean awake) {
        Arena arena = new Arena(new BlockPos(x, 100, z));
        AABB hall = arena.hall();
        for (int cx = ((int) hall.minX >> 4) - 1; cx <= ((int) hall.maxX >> 4) + 1; cx++)
            for (int cz = ((int) hall.minZ >> 4) - 1; cz <= ((int) hall.maxZ >> 4) + 1; cz++) level.setChunkForced(cx, cz, awake);
        if (!awake) return arena;
        for (int fx = SantaCitadel.HALL_MIN[0] - 2; fx <= SantaCitadel.HALL_MAX[0] + 2; fx++)
            for (int fz = SantaCitadel.CAVALRY[2] - 4; fz <= SantaCitadel.HALL_MAX[2] + 2; fz++) set(level, arena.at(new int[]{fx, 0, fz}), Blocks.PACKED_ICE);
        for (int[] spot : SantaCitadel.BRAZIERS) set(level, arena.at(spot), CitadelModule.BRAZIER.get());
        for (int cx = -2; cx <= 2; cx++) for (int cy = 5; cy <= 11; cy++) for (int cz = 45; cz <= 49; cz++) {
            if (cy == 5) set(level, arena.at(new int[]{cx, cy, cz}), Blocks.STONE);
            else if (SantaCitadel.cage(cx, cy, cz)) set(level, arena.at(new int[]{cx, cy, cz}), CitadelModule.CAGE.get());
        }
        return arena;
    }

    private static void set(ServerLevel level, BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    /** A real player of the server, connected to nothing. {@link #leave} takes them out again. */
    public static ServerPlayer fighter(GameTestHelper t, Vec3 at) {
        ServerLevel level = t.getLevel();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "test-fighter"), false);
        ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation()) {
            @Override public GameType gameMode() { return GameType.SURVIVAL; }
        };
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        // Nothing was negotiated with this player, so say that they understand the animations of the mobs around them.
        ChannelAttributes.getOrCreateAdHocChannels(connection).add(Identifier.fromNamespaceAndPath("geckolib", "entity_anim_trigger"));
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        GameType.SURVIVAL.updatePlayerAbilities(player.getAbilities());
        player.teleportTo(level, at.x, at.y, at.z, Set.of(), 0.0F, 0.0F, true);
        // The blows are real, but this one has to live to tell the tale.
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, MobEffectInstance.INFINITE_DURATION, 4, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, MobEffectInstance.INFINITE_DURATION, 3, false, false));
        return player;
    }

    public static void leave(ServerPlayer player) {
        player.level().getServer().getPlayerList().remove(player);
    }

    private static void hit(ServerLevel level, LivingEntity victim, ServerPlayer by, float damage) {
        victim.damageCooldownTime = 0;
        victim.hurtServer(level, level.damageSources().playerAttack(by), damage);
    }

    private static void king(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        Arena arena = stage(level, 3000, 3000, true);
        FrostKing king = king(level, arena);
        SantaClaus santa = CitadelModule.SANTA.get().spawn(level, arena.at(SantaCitadel.SANTA), EntitySpawnReason.EVENT);
        ServerPlayer hero = fighter(t, Vec3.atBottomCenterOf(arena.at(new int[]{0, 1, 10})));
        AABB hall = arena.hall().inflate(8.0);
        t.assertTrue(king.mood() == FrostKing.Mood.DORMANT && !santa.isFree(), "The stage is not set");
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(king.mood() == FrostKing.Mood.FIGHTING, "He does not wake: " + king.mood()))
            .thenExecute(() -> {
                t.assertTrue(king.getMaxHealth() == 500.0F && king.headCount() == 1, "Health for one: " + king.getMaxHealth());
                hit(level, king, hero, 9000.0F);
                t.assertTrue(king.mood() == FrostKing.Mood.SHIELDED && king.phase() == 2 && king.getHealth() > 270.0F, "No storm at " + king.getHealth());
                t.assertTrue(arena.pylons(level).size() == 3, "Pylons: " + arena.pylons(level).size());
                float before = king.getHealth();
                hit(level, king, hero, 20.0F);
                t.assertTrue(before - king.getHealth() < 3.0F, "The shield leaks " + (before - king.getHealth()));
                BlockPos fire = arena.at(SantaCitadel.BRAZIERS[0]);
                level.setBlockAndUpdate(fire, level.getBlockState(fire).setValue(HearthBrazierBlock.LIT, true));
                hero.teleportTo(fire.getX() + 2.5, fire.getY(), fire.getZ() + 0.5);
            })
            .thenExecuteAfter(30, () -> {
                t.assertTrue(hero.hasEffect(ModEffects.HEARTHFIRE), "No Hearthfire by the brazier");
                for (PermafrostPylon pylon : arena.pylons(level)) {
                    float full = pylon.getHealth();
                    hit(level, pylon, hero, 10.0F);
                    t.assertTrue(full - pylon.getHealth() > 12.0F, "Hearthfire does not melt pylons: " + (full - pylon.getHealth()));
                    hit(level, pylon, hero, 9000.0F);
                }
            })
            .thenWaitUntil(() -> t.assertTrue(king.mood() == FrostKing.Mood.STUNNED, "He stands: " + king.mood()))
            .thenExecute(() -> {
                hit(level, king, hero, 9000.0F);
                t.assertTrue(king.isAlive() && king.phase() == 3 && king.getHealth() > 120.0F, "No last stand: phase " + king.phase() + " at " + king.getHealth());
                hit(level, king, hero, 60.0F);
            })
            .thenWaitUntil(() -> {
                int golems = level.getEntitiesOfClass(NutcrackerGolem.class, hall.inflate(16.0)).size();
                t.assertTrue(golems == 2, "Cavalry: " + golems + " at " + king.getHealth());
            })
            .thenExecuteAfter(60, () -> {
                BlockPos crack = king.blockPosition();
                boolean any = BlockPos.betweenClosedStream(crack.offset(-12, -1, -12), crack.offset(12, 1, 12)).anyMatch(p -> level.getBlockState(p).is(CitadelModule.FROST_CRACK));
                t.assertTrue(any, "The floor holds in the last stand");
                hit(level, king, hero, 9000.0F);
                t.assertTrue(king.isDeadOrDying() && !king.isRemoved(), "He goes without a farewell");
            })
            .thenWaitUntil(() -> t.assertTrue(king.isRemoved(), "He rises for ever"))
            .thenExecute(() -> {
                t.assertTrue(level.getEntitiesOfClass(LegionMob.class, hall).isEmpty(), "His guard still stands");
                t.assertTrue(drops(level, hall, MobItems.CLOCKWORK_HEART.get()), "No spoils");
                t.assertTrue(!FrostboundWorldData.get(level.getServer()).isSantaRescued(), "A king outside the Citadel changed the world");
            })
            .thenWaitUntil(() -> t.assertTrue(santa.isFree() && level.isEmptyBlock(arena.at(new int[]{2, 7, 47})), "Santa is still in the ice"))
            .thenExecute(() -> hero.teleportTo(santa.getX(), santa.getY(), santa.getZ() - 3.0))
            .thenWaitUntil(() -> {
                t.assertTrue(hero.getData(ModAttachments.BLESSED) && hero.hasEffect(ModEffects.SANTAS_BLESSING), "No blessing");
                for (Item gift : List.of(CitadelModule.SCEPTER.get(), MobItems.CLOCKWORK_HEART_BLUEPRINT.get(), MobItems.CLOCKWORK_HEART.get())) {
                    t.assertTrue(hero.getInventory().contains(s -> s.is(gift)) || drops(level, hall.inflate(8.0), gift), "Santa kept " + gift);
                }
            })
            .thenExecute(() -> {
                level.getEntitiesOfClass(NutcrackerGolem.class, hall.inflate(24.0)).forEach(NutcrackerGolem::discard);
                santa.discard();
                leave(hero);
                stage(level, 3000, 3000, false);
            })
            .thenSucceed();
    }

    private static boolean drops(ServerLevel level, AABB where, Item item) {
        return !level.getEntitiesOfClass(ItemEntity.class, where, e -> e.getItem().is(item)).isEmpty();
    }

    /** Two friends start, a third comes late, one falls and misses the end. All three are heroes; somebody who only watched is not. */
    private static void friends(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        Arena arena = stage(level, 3800, 3000, true);
        FrostKing king = king(level, arena);
        SantaClaus santa = CitadelModule.SANTA.get().spawn(level, arena.at(SantaCitadel.SANTA), EntitySpawnReason.EVENT);
        Vec3 door = Vec3.atBottomCenterOf(arena.at(new int[]{0, 1, 10})), away = door.add(400.0, 0.0, 0.0);
        ServerPlayer first = fighter(t, door), falls = fighter(t, door.add(2.0, 0.0, 0.0)), late = fighter(t, away), watcher = fighter(t, away);
        AABB hall = arena.hall().inflate(8.0);
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(king.mood() == FrostKing.Mood.FIGHTING, "He does not wake: " + king.mood()))
            .thenExecute(() -> {
                t.assertTrue(king.headCount() == 2 && king.getMaxHealth() == 760.0F, "Health for two: " + king.getMaxHealth());
                late.teleportTo(door.x, door.y, door.z);
            })
            .thenExecuteAfter(25, () -> {
                t.assertTrue(king.headCount() == 3 && king.getMaxHealth() == 1020.0F && king.getHealth() > 965.0F, "Health for three: " + king.getHealth() + " of " + king.getMaxHealth());
                falls.teleportTo(away.x, away.y, away.z);
                hit(level, king, first, 9000.0F);
                arena.pylons(level).forEach(pylon -> { for (int i = 0; i < 4; i++) hit(level, pylon, late, 9000.0F); });
            })
            .thenWaitUntil(() -> t.assertTrue(king.mood() == FrostKing.Mood.STUNNED, "He stands: " + king.mood() + ", pylons " + arena.pylons(level).size()))
            .thenExecute(() -> {
                t.assertTrue(king.getMaxHealth() == 1020.0F, "He weakens when somebody falls");
                hit(level, king, first, 9000.0F);
            })
            .thenExecuteAfter(5, () -> hit(level, king, late, 9000.0F))
            .thenExecuteAfter(5, () -> hit(level, king, late, 9000.0F))
            .thenWaitUntil(() -> t.assertTrue(santa.isFree(), "Santa is still in the ice, the king has " + king.getHealth()))
            .thenExecute(() -> List.of(first, falls, late, watcher).forEach(p -> p.teleportTo(santa.getX(), santa.getY(), santa.getZ() - 3.0)))
            .thenWaitUntil(() -> {
                int scepters = level.getEntitiesOfClass(ItemEntity.class, hall, e -> e.getItem().is(CitadelModule.SCEPTER)).size();
                for (ServerPlayer hero : List.of(first, falls, late)) {
                    t.assertTrue(hero.getData(ModAttachments.BLESSED), "A hero goes without a blessing");
                    scepters += hero.getInventory().countItem(CitadelModule.SCEPTER.get());
                }
                t.assertTrue(scepters + watcher.getInventory().countItem(CitadelModule.SCEPTER.get()) == 3, "Scepters: " + scepters);
            })
            .thenExecuteAfter(40, () -> t.assertTrue(!watcher.getData(ModAttachments.BLESSED), "A bystander is blessed"))
            .thenExecute(() -> {
                level.getEntitiesOfClass(NutcrackerGolem.class, hall.inflate(24.0)).forEach(NutcrackerGolem::discard);
                santa.discard();
                List.of(first, falls, late, watcher).forEach(CitadelTests::leave);
                stage(level, 3800, 3000, false);
            })
            .thenSucceed();
    }

    /** When everyone has fled he heals, his guard goes and the hall is as it was. */
    private static void sleep(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        Arena arena = stage(level, 3400, 3000, true);
        FrostKing king = king(level, arena);
        BlockPos lamp = arena.at(SantaCitadel.KING).offset(6, 5, -20);
        ServerPlayer coward = fighter(t, Vec3.atBottomCenterOf(arena.at(new int[]{0, 1, 10})));
        t.startSequence()
            .thenWaitUntil(() -> t.assertTrue(king.mood() == FrostKing.Mood.FIGHTING, "He does not wake"))
            .thenExecute(() -> {
                hit(level, king, coward, 9000.0F);
                arena.callGuard(level, coward, 1, false);
                // one of them has run after somebody, far out of the hall
                LegionMob far = level.getEntitiesOfClass(LegionMob.class, arena.hall().inflate(8.0), FrostKing::isGuard).getFirst();
                far.teleportTo(far.getX() + 44, far.getY() + 20, far.getZ());
                far.setNoGravity(true);
                leave(coward);
                // and the lamps he had put out before the server stopped are the ones he remembers
                level.setBlockAndUpdate(lamp, ModBlocks.ICE_LANTERN.get().defaultBlockState());
                king.arena().warmLamps(List.of(lamp));
            })
            .thenExecuteAfter(1, () -> {
                t.assertTrue(level.getEntitiesOfClass(LegionMob.class, arena.hall().inflate(8.0)).size() > 1, "No guard came");
                king.sleep(level);
                t.assertTrue(king.mood() == FrostKing.Mood.DORMANT && king.getHealth() == king.getMaxHealth() && king.phase() == 1, "He keeps his wounds");
                t.assertTrue(arena.pylons(level).isEmpty() && level.getEntitiesOfClass(LegionMob.class, new AABB(arena.centre()).inflate(110)).size() == 1, "His guard stays");
                t.assertTrue(level.getBlockState(lamp).is(ModBlocks.STAR_LANTERN), "The lamp stays cold");
                king.discard();
                stage(level, 3400, 3000, false);
            })
            .thenSucceed();
    }

    /** Santa and the elves have wares, and every one of them is a real thing. */
    private static void folk(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        SantaClaus santa = CitadelModule.SANTA.get().create(level, EntitySpawnReason.EVENT);
        WorkshopElf elf = CitadelModule.ELF.get().create(level, EntitySpawnReason.EVENT);
        for (WorkshopFolk one : List.of(santa, elf)) {
            one.snapTo(t.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
            int wares = one.getOffers().size();
            t.assertTrue(wares >= (one == santa ? 20 : 7), one.getName().getString() + " sells only " + wares);
            one.getOffers().forEach(o -> t.assertTrue(!o.getResult().isEmpty() && !o.getCostA().isEmpty(), "An empty offer"));
        }
        ServerPlayer one = fighter(t, t.absoluteVec(new Vec3(1.5, 2.0, 1.5))), two = fighter(t, t.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
        for (ServerPlayer guest : List.of(one, two, one)) elf.answer(level, guest);
        for (ServerPlayer guest : List.of(one, two)) {
            int treats = guest.getInventory().countItem(ModItems.GINGERBREAD_COOKIE.get()) + guest.getInventory().countItem(ModItems.PEPPERMINT_BARK.get()) + guest.getInventory().countItem(ModItems.HOT_COCOA_MUG.get());
            t.assertTrue(treats == 1, "An elf gives " + treats + " treats to one guest");
            leave(guest);
        }
        t.assertTrue(santa.getOffers().stream().anyMatch(o -> o.getResult().isEnchanted()), "No enchanted gear");
        t.assertTrue(!santa.hurtServer(level, level.damageSources().generic(), 50.0F), "Santa can be hurt");
        for (String name : List.of("root", "great_hall", "shattered_crown", "curse_broken", "santas_thanks", "nutcracker"))
            t.assertTrue(level.getServer().getAdvancements().get(Frostbound.id("story/" + name)) != null, "No advancement " + name);
        t.succeed();
    }

    /** The world turns once, tells everybody once, and the villagers of the New Year are generous. Runs alone. */
    private static void aftermath(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        var server = level.getServer();
        FrostboundWorldData data = FrostboundWorldData.get(server);
        t.assertTrue(!data.isSantaRescued(), "The world is free already");
        ServerPlayer hero = fighter(t, t.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
        Aftermath.spread(server);
        t.assertTrue(!data.newsSpread(), "News before the deed");
        Liberation.liberate(server);
        t.assertTrue(data.isSantaRescued() && data.celebrationNightsLeft() == 3, "Nights of celebration: " + data.celebrationNightsLeft());
        Aftermath.spread(server);
        var broken = server.getAdvancements().get(Frostbound.id("story/curse_broken"));
        t.assertTrue(data.newsSpread() && hero.getAdvancements().getOrStartProgress(broken).isDone(), "Nobody heard the news");
        t.assertTrue(!Aftermath.rocket(level.getRandom()).isEmpty(), "No fireworks");
        data.setState(WorldState.CURSED_WINTER);
        data.setCelebrationNightsLeft(0);
        leave(hero);
        t.succeed();
    }

    /** On his dais, the way {@link CitadelKeeper} puts him there. */
    private static FrostKing king(ServerLevel level, Arena arena) {
        return (FrostKing) FrostSpawns.garrison(level, "frost_king", arena.at(SantaCitadel.KING), 180.0F);
    }

    private CitadelTests() {}
}
