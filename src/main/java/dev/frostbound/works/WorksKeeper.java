package dev.frostbound.works;

import dev.frostbound.castle.ConfectioneryWorks;
import dev.frostbound.citadel.Advances;
import dev.frostbound.citadel.WorkshopElf;
import dev.frostbound.core.ServerTasks;
import dev.frostbound.entity.FrostSpawns;
import dev.frostbound.entity.mob.GlacialForeman;
import dev.frostbound.entity.mob.GoblinForeman;
import dev.frostbound.entity.mob.LegionMob;
import dev.frostbound.realm.RealmModule;
import dev.frostbound.realm.WorksSite;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.registry.ModParticles;
import dev.frostbound.registry.ModSounds;
import dev.frostbound.survival.WarmthManager;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.tale.ReefBlocks;
import dev.frostbound.sweet.CopperFittingBlock;
import dev.frostbound.sweet.FestiveLocomotive;
import dev.frostbound.sweet.PipeContents;
import dev.frostbound.sweet.PipeNet;
import dev.frostbound.sweet.SkyExpress;
import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.sweet.SweetItems;
import dev.frostbound.works.WorksData.Step;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Prediction;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CopperBulbBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Looks after the Confectionery Works: three wheels bring the steam back, steam raises the shutter and warms the taps, the foreman's fall thaws the spout, his key opens the vault, and the wrench
 * of the other foreman mends the switch on the roof. Every step is written down in {@link WorksData}. Whatever was not loaded when it happened is put right as soon as somebody gets there.
 */
public final class WorksKeeper {
    private static final double CALL = 112;
    private static final int BREATH = 13;

    /** A block that looks different once a step is done. It is left alone if somebody has put something else there. */
    private record Change(BlockPos at, Block was, BlockState then) {}

    /** What is where in the drawing. Looked up once. */
    private static final class Plan {
        static final List<Change> STEAM = new ArrayList<>(), THAW = new ArrayList<>(), DEPARTURE = new ArrayList<>();
        static final List<BlockPos> LAMPS = new ArrayList<>();

        static {
            WorksSite.each((at, s) -> {
                int x = at.getX(), y = at.getY(), z = at.getZ();
                if (s.getBlock() instanceof CopperBulbBlock && !s.getValue(CopperBulbBlock.LIT)) STEAM.add(new Change(at, s.getBlock(), s.setValue(CopperBulbBlock.LIT, true)));
                else if (s.is(WorksModule.SHUTTER)) STEAM.add(new Change(at, s.getBlock(), Blocks.AIR.defaultBlockState()));
                else if (Arrays.stream(ConfectioneryWorks.COLD).anyMatch(top -> is(at, top)) || is(at, ConfectioneryWorks.FURNACE)) STEAM.add(new Change(at, s.getBlock(), s.setValue(BlockStateProperties.LIT, true)));
                else if (s.getBlock() instanceof RedstoneLampBlock) LAMPS.add(at);
                else if (inside(at, ConfectioneryWorks.SPOUT) && (s.is(SweetBlocks.STRATA.get("milk_chocolate_stone").get()) || s.is(ReefBlocks.GLACIER_GLASS_ICE))) THAW.add(new Change(at, s.getBlock(), thawed(x, y, z, s)));
                else if (inside(at, ConfectioneryWorks.FROZEN) && s.is(ModBlocks.ICE_LANTERN)) THAW.add(new Change(at, s.getBlock(), Blocks.LANTERN.withPropertiesOf(s)));
                else if (inside(at, ConfectioneryWorks.FROZEN) && (s.getBlock() instanceof SnowLayerBlock || s.is(WorksModule.LANCE) || s.is(Blocks.ICICLE))) THAW.add(new Change(at, s.getBlock(), Blocks.AIR.defaultBlockState()));
                else if (z == ConfectioneryWorks.STATION[2] && y == ConfectioneryWorks.STATION[1] - 1 && x % 6 == 0 && x >= -60 && x <= -20) DEPARTURE.add(new Change(at, s.getBlock(), Blocks.REDSTONE_BLOCK.defaultBlockState()));
            });
        }

        /** What had set in the spout: it runs again out of the mouth, three wide and two deep, and stands in the basin. Everything that hung on it is gone. */
        private static BlockState thawed(int x, int y, int z, BlockState s) {
            BlockState liquid = dev.frostbound.sweet.SweetFluids.CHOCOLATE.get().defaultFluidState().createLegacyBlock();
            if (s.is(ReefBlocks.GLACIER_GLASS_ICE)) return Blocks.AIR.defaultBlockState();
            if (y >= 10 || y <= 2) return liquid;
            return x >= -26 && x <= -24 && z >= 3 && z <= 4 ? liquid.setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL, 8) : Blocks.AIR.defaultBlockState();
        }
    }

    /** The game tests build one of their own. */
    static @Nullable BlockPos trial;
    /** Until then things in the building move by themselves, and nobody tidies up after them. */
    private static long busy;
    private static int waiting;

    static void init(IEventBus gameBus) {
        gameBus.addListener((ServerStoppedEvent e) -> busy = 0);                                             // the next world has a clock of its own
        gameBus.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel level && level.dimension() == RealmModule.REALM && level.getGameTime() % 20 == 7) keep(level, WorksSite.CENTRE);
        });
    }

    // ------------------------------------------------------------------------- places
    private static @Nullable BlockPos centre(Level level) { return level.dimension() == RealmModule.REALM ? WorksSite.CENTRE : trial; }

    private static BlockPos at(BlockPos centre, int... local) { return centre.offset(local[0], local[1], local[2]); }

    private static AABB box(BlockPos centre, int[][] corners) { return AABB.encapsulatingFullBlocks(at(centre, corners[0]), at(centre, corners[1])); }

    private static boolean is(BlockPos local, int[] spot) { return local.getX() == spot[0] && local.getY() == spot[1] && local.getZ() == spot[2]; }

    private static boolean inside(BlockPos local, int[][] box) {
        return local.getX() >= box[0][0] && local.getX() <= box[1][0] && local.getY() >= box[0][1] && local.getY() <= box[1][1] && local.getZ() >= box[0][2] && local.getZ() <= box[1][2];
    }

    private static final int[][] WALLS = {{-47, -6, -48}, {46, 45, 42}};

    /** Whether somebody is inside the building or on its roof, and if so, whether in the part the ice has. */
    public enum Where { OUTSIDE, WARM, FROZEN }

    public static Where where(ServerLevel level, BlockPos pos) {
        BlockPos c = centre(level);
        if (c == null) return Where.OUTSIDE;
        BlockPos local = pos.subtract(c);
        if (!inside(local, WALLS)) return Where.OUTSIDE;
        return inside(local, ConfectioneryWorks.FROZEN) && !WorksData.get(level.getServer()).done(Step.THAWED) ? Where.FROZEN : Where.WARM;
    }

    /** What the frozen wing takes from everybody in it, on top of the cold outside. */
    public static float chill(ServerLevel level, BlockPos pos) { return where(level, pos) == Where.FROZEN ? 2.2F : 0; }

    private static List<ServerPlayer> crewOf(ServerLevel level, BlockPos c) { return level.getPlayers(p -> !p.isSpectator() && inside(p.blockPosition().subtract(c), WALLS)); }

    /** Whether this wheel is one of the three. They do not turn back. */
    static boolean owns(ServerLevel level, BlockPos pos) { return wheel(centre(level), pos) >= 0; }

    private static int wheel(@Nullable BlockPos c, BlockPos pos) {
        if (c != null) for (int i = 0; i < ConfectioneryWorks.VALVES.length; i++) if (at(c, ConfectioneryWorks.VALVES[i]).equals(pos)) return i;
        return -1;
    }

    // ------------------------------------------------------------------------- every second
    static void keep(ServerLevel level, BlockPos c) {
        Vec3 middle = Vec3.atCenterOf(c);
        List<ServerPlayer> near = level.getPlayers(p -> !p.isSpectator() && p.position().closerThan(middle, CALL));
        WorksData data = WorksData.get(level.getServer());
        train(level, c, data);
        if (near.isEmpty()) return;
        List<ServerPlayer> crew = crewOf(level, c);
        crew.forEach(p -> data.join(p.getUUID()));
        long second = level.getGameTime() / 20;
        if (level.getGameTime() >= busy && second % 5 == 0) settle(level, c, data);
        foremen(level, c, data);
        ovens(level, c);
        if (!data.done(Step.STEAM)) return;
        if (second % BREATH == 0) breathe(level, c);
        for (BlockPos lamp : Plan.LAMPS) {
            BlockPos at = c.offset(lamp);
            if (level.getRandom().nextInt(3) != 0 || !level.isLoaded(at) || crew.stream().noneMatch(p -> p.blockPosition().closerThan(at, 28))) continue;
            BlockState s = level.getBlockState(at);
            if (s.getBlock() instanceof RedstoneLampBlock) level.setBlock(at, s.cycle(RedstoneLampBlock.LIT), Block.UPDATE_CLIENTS);
        }
    }

    /** Puts right whatever happened while its chunk was away. */
    static void settle(ServerLevel level, BlockPos c, WorksData data) {
        if (data.done(Step.STEAM)) {
            Plan.STEAM.forEach(change -> apply(level, c, change));
            taps(level, c);
        }
        if (data.done(Step.THAWED)) Plan.THAW.forEach(change -> apply(level, c, change));
        if (data.done(Step.EXPRESS)) {
            Plan.DEPARTURE.forEach(change -> apply(level, c, change));
            pipeline(level);
        }
        if (data.done(Step.VAULT)) doors(level, c, 4);
    }

    /** For the operator command: this step counts as done, without the show. Without a step everything is forgotten, but nothing is built back. */
    public static void skip(MinecraftServer server, WorksData.@Nullable Step step) {
        WorksData data = WorksData.get(server);
        ServerLevel realm = server.getLevel(RealmModule.REALM);
        if (step == null) data.forget();
        else if (data.mark(step) && realm != null) settle(realm, WorksSite.CENTRE, data);
    }

    private static void apply(ServerLevel level, BlockPos c, Change change) {
        BlockPos at = c.offset(change.at);
        if (!level.isLoaded(at)) return;
        BlockState now = level.getBlockState(at);
        if (now.is(change.was) && now != change.then) level.setBlock(at, change.then, Block.UPDATE_ALL);
    }

    private static void foremen(ServerLevel level, BlockPos c, WorksData data) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) return;
        AABB belts = box(c, ConfectioneryWorks.BELTS), wing = box(c, ConfectioneryWorks.FROZEN);
        if (!data.done(Step.GOBLINS) && awake(level, belts) && level.getEntitiesOfClass(GoblinForeman.class, belts.inflate(30)).isEmpty()) post(level, "goblin_foreman", at(c, ConfectioneryWorks.GOBLINS), 180);
        if (!data.done(Step.THAWED) && awake(level, wing) && level.getEntitiesOfClass(GlacialForeman.class, wing.inflate(30)).isEmpty()) post(level, "glacial_foreman", at(c, ConfectioneryWorks.FOREMAN), 0);
    }

    private static void post(ServerLevel level, String who, BlockPos at, float yaw) {
        if (FrostSpawns.garrison(level, who, at, yaw) instanceof Mob mob) mob.setHomeTo(at, 14);
    }

    /** Whether both rooms with a foreman in them are here. */
    static boolean awake(ServerLevel level, BlockPos c) { return awake(level, box(c, ConfectioneryWorks.BELTS)) && awake(level, box(c, ConfectioneryWorks.FROZEN)); }

    /** Whether every chunk of this room is here with its entities, so that nobody is called twice. */
    private static boolean awake(ServerLevel level, AABB room) {
        for (int x = SectionPos.blockToSectionCoord(room.minX); x <= SectionPos.blockToSectionCoord(room.maxX); x++)
            for (int z = SectionPos.blockToSectionCoord(room.minZ); z <= SectionPos.blockToSectionCoord(room.maxZ); z++)
                if (!level.hasChunk(x, z) || !level.areEntitiesLoaded(ChunkPos.pack(x, z))) return false;
        return true;
    }

    /** By the ovens nobody is cold, and nothing made of ice lasts long. */
    private static void ovens(ServerLevel level, BlockPos c) {
        AABB room = box(c, ConfectioneryWorks.OVENS);
        for (Player player : level.getEntitiesOfClass(Player.class, room)) {
            WarmthManager.set(player, WarmthManager.MAX);
            player.removeEffect(ModEffects.CHILLED);
        }
        for (LegionMob mob : level.getEntitiesOfClass(LegionMob.class, room)) {
            mob.setTarget(null);
            mob.hurtServer(level, level.damageSources().inFire(), 5);
            level.sendParticles(ModParticles.STEAM.get(), mob.getX(), mob.getY(0.7), mob.getZ(), 10, 0.3, 0.4, 0.3, 0.02);
        }
    }

    /** The great chimney: in, and out again. One can see it from the Citadel. */
    private static void breathe(ServerLevel level, BlockPos c) {
        BlockPos top = at(c, ConfectioneryWorks.SMOKE);
        if (!level.isLoaded(top)) return;
        for (ServerPlayer player : level.players()) for (int i = 0; i < 12; i++)
            level.sendParticles(player, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, true, top.getX() + 0.5 + level.getRandom().nextGaussian(), top.getY() + 1 + i * 0.4, top.getZ() + 0.5 + level.getRandom().nextGaussian(), 0, 0, 1, 0, 0.09);
        level.playSound(null, top, ModSounds.TRAIN_CHUG.get(), SoundSource.BLOCKS, 4, 0.45F);
    }

    // ------------------------------------------------------------------------- steam
    static void valveOpened(ServerLevel level, BlockPos pos, Player player) {
        BlockPos c = centre(level);
        int which = wheel(c, pos);
        if (which < 0) return;
        int open = 0;
        for (int[] valve : ConfectioneryWorks.VALVES) {
            BlockState s = level.getBlockState(at(c, valve));
            if (s.is(WorksModule.VALVE) && s.getValue(PressureValveBlock.TURNS) == PressureValveBlock.OPEN) open++;
        }
        bulb(level, pos.above());
        bulb(level, at(c, ConfectioneryWorks.SHUTTER_BOX[0][0] + which, 6, 13));
        level.playSound(null, pos, ModSounds.PIPE_THRUM.get(), SoundSource.BLOCKS, 1.6F, 0.7F + open * 0.12F);
        for (ServerPlayer p : crewOf(level, c)) p.sendOverlayMessage(Component.translatable("message.frostbound.works.valve", open, ConfectioneryWorks.VALVES.length));
        if (open == ConfectioneryWorks.VALVES.length) steam(level, c);
    }

    private static void bulb(ServerLevel level, BlockPos at) {
        BlockState s = level.getBlockState(at);
        if (!(s.getBlock() instanceof CopperBulbBlock) || s.getValue(CopperBulbBlock.LIT)) return;
        level.setBlock(at, s.setValue(CopperBulbBlock.LIT, true), Block.UPDATE_ALL);
        level.playSound(null, at, SoundEvents.COPPER_BULB_TURN_ON, SoundSource.BLOCKS, 1, 1);
    }

    /** The fire goes on, the pressure climbs, lamp after lamp comes back, and at the end the whole building draws breath. */
    static void steam(ServerLevel level, BlockPos c) {
        if (!WorksData.get(level.getServer()).mark(Step.STEAM)) return;
        busy = level.getGameTime() + 260;
        BlockPos fire = at(c, ConfectioneryWorks.FURNACE);
        level.playSound(null, fire, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 2, 0.6F);
        level.playSound(null, fire, ModSounds.PIPE_THRUM.get(), SoundSource.BLOCKS, 3, 0.5F);
        for (Change change : Plan.STEAM) {
            BlockPos l = change.at;
            int delay = change.was == WorksModule.SHUTTER.get() ? 60 + 14 * (l.getY() - ConfectioneryWorks.SHUTTER_BOX[0][1]) : change.was == Blocks.CAMPFIRE && l.getY() > 20 ? 200 : 6 + (int) (Math.sqrt(c.offset(l).distSqr(fire)) * 1.6);
            ServerTasks.schedule(delay, () -> apply(level, c, change));
        }
        for (int row = 0; row < 4; row++) {
            BlockPos edge = at(c, 30, 1 + row, 14);
            ServerTasks.schedule(60 + 14 * row, () -> {
                level.playSound(null, edge, ModSounds.GEAR_CLACK.get(), SoundSource.BLOCKS, 1.6F, 0.6F);
                level.playSound(null, edge, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 1.2F, 0.5F);
                level.sendParticles(ModParticles.STEAM.get(), edge.getX() + 0.5, edge.getY() + 0.5, edge.getZ() + 0.5, 24, 1.2, 0.3, 0.5, 0.03);
            });
        }
        ServerTasks.schedule(120, () -> taps(level, c));
        ServerTasks.schedule(205, () -> breathe(level, c));
        List<ServerPlayer> crew = crewOf(level, c);
        crew.forEach(p -> p.sendOverlayMessage(Component.translatable("message.frostbound.works.steam")));
        Advances.grant(crew, "full_steam");
    }

    private static void taps(ServerLevel level, BlockPos c) {
        for (int[] tap : ConfectioneryWorks.STEAM_TAPS) {
            BlockPos at = at(c, tap[0], 2, tap[1]);
            if (level.isLoaded(at) && level.getBlockState(at).getBlock() instanceof CopperFittingBlock && PipeNet.contents(level.getBlockState(at.above())) == PipeContents.EMPTY) PipeNet.fill(level, at, PipeContents.STEAM);
        }
    }

    // ------------------------------------------------------------------------- the foremen
    /** One of the two has fallen. */
    public static void beaten(ServerLevel level, Mob mob, Step step) {
        BlockPos c = centre(level);
        if (c == null || !mob.blockPosition().closerThan(c, 100) || !WorksData.get(level.getServer()).mark(step)) return;
        List<ServerPlayer> crew = crewOf(level, c);
        crew.forEach(p -> p.sendOverlayMessage(Component.translatable(step == Step.THAWED ? "message.frostbound.works.thawed" : "message.frostbound.works.goblins")));
        Advances.grant(crew, step == Step.THAWED ? "glacial_foreman" : "goblin_foreman");
        if (step != Step.THAWED) return;
        busy = level.getGameTime() + 200;
        BlockPos spout = at(c, -25, 8, 3);
        level.playSound(null, spout, SoundEvents.GLASS.breakSound().orElseThrow().value(), SoundSource.BLOCKS, 2, 0.5F);
        for (Change change : Plan.THAW) {
            boolean fall = inside(change.at, ConfectioneryWorks.SPOUT) && change.at.getY() > 2;
            int delay = fall ? 40 + (12 - change.at.getY()) * 6 : 30 + level.getRandom().nextInt(120);              // from the top down
            ServerTasks.schedule(delay, () -> {
                BlockPos at = c.offset(change.at);
                if (level.isLoaded(at) && level.getBlockState(at).is(change.was) && level.getRandom().nextInt(4) == 0)
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.05);
                apply(level, c, change);
            });
        }
        ServerTasks.schedule(45, () -> level.playSound(null, spout, ModSounds.PIPE_GURGLE.get(), SoundSource.BLOCKS, 2, 0.6F));
    }

    // ------------------------------------------------------------------------- the vault
    static boolean unlock(ServerLevel level, BlockPos pos, BlockState state) {
        BlockPos c = centre(level);
        if (c == null || !at(c, ConfectioneryWorks.LOCK).equals(pos) || !WorksData.get(level.getServer()).mark(Step.VAULT)) return false;
        busy = level.getGameTime() + 160;
        level.playSound(null, pos, ModSounds.VAULT_UNLOCK.get(), SoundSource.BLOCKS, 1.6F, 0.9F);
        for (int k = 1; k <= 4; k++) {
            int step = k;
            ServerTasks.schedule(24 + 16 * k, () -> {
                doors(level, c, step);
                level.playSound(null, pos, ModSounds.VAULT_GRIND.get(), SoundSource.BLOCKS, 1.4F, 0.8F + step * 0.03F);
                level.sendParticles(ModParticles.GOLDEN_SPARK.get(), pos.getX() + 0.5, pos.getY() - 1, pos.getZ() + 0.5, 10, step * 0.7, 1.8, 0.2, 0.02);
            });
        }
        Advances.grant(crewOf(level, c), "golden_vault");
        return true;
    }

    /** The two leaves slide into the walls. After {@code step} steps so much of each is gone; four are all of it. */
    private static void doors(ServerLevel level, BlockPos c, int step) {
        int[][] box = ConfectioneryWorks.VAULT_BOX;
        int middle = ConfectioneryWorks.LOCK[0], z = box[0][2];
        for (int y = box[0][1]; y <= box[1][1]; y++) for (int dx = -3; dx <= 3; dx++) {
            BlockPos at = at(c, middle + dx, y, z);
            if (!level.isLoaded(at)) continue;
            BlockState now = level.getBlockState(at);
            if (!now.is(WorksModule.VAULT_PLATE) && !now.is(WorksModule.VAULT_RIB) && !now.is(WorksModule.LOCK)) continue;
            int from = Math.abs(dx) - step;                                                                          // what stands there now stood that much nearer the middle
            BlockState then = from < 0 ? Blocks.AIR.defaultBlockState() : WorksSite.drawn(middle + Integer.signum(dx) * from, y, z);
            if (then != null && then.is(WorksModule.LOCK)) then = WorksModule.VAULT_RIB.get().defaultBlockState();
            if (then != null && now != then) level.setBlock(at, then, Block.UPDATE_ALL);
        }
    }

    /** For how many the treasury is laid out. */
    static int crew(ServerLevel level, BlockPos chest, Player player) {
        BlockPos c = centre(level);
        boolean ours = c != null && at(c, ConfectioneryWorks.CHEST).equals(chest);
        return Math.clamp(Math.max(ours ? WorksData.get(level.getServer()).crew() : 0, level.getPlayers(p -> !p.isSpectator() && p.blockPosition().closerThan(chest, 24)).size()), 1, 8);
    }

    // ------------------------------------------------------------------------- the Sky-Rail
    static void dispatch(ServerLevel level, BlockPos pos, Player player) {
        BlockPos c = centre(level);
        if (c == null || !at(c, ConfectioneryWorks.LEVER).equals(pos)) return;
        WorksData data = WorksData.get(level.getServer());
        if (!data.mark(Step.EXPRESS)) return;
        for (Change change : Plan.DEPARTURE) ServerTasks.schedule(20 + 2 * (change.at.getX() + 60), () -> apply(level, c, change));
        ServerTasks.schedule(30, () -> pipeline(level));
        ServerTasks.schedule(110, () -> {
            FestiveLocomotive engine = SkyExpress.find(level);
            if (engine != null) SkyExpress.fire(engine);
        });
        List<ServerPlayer> crew = crewOf(level, c);
        crew.forEach(p -> p.sendOverlayMessage(Component.translatable("message.frostbound.works.express")));
        Advances.grant(crew, "sky_rail_express");
    }

    /** Pulled again, the lever only rings for the train. */
    static void call(ServerLevel level, BlockPos pos, Player player) {
        level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 1, 0.6F);
        level.playSound(null, pos, ModSounds.TRAIN_BELL.get(), SoundSource.BLOCKS, 1.4F, 1);
        FestiveLocomotive engine = SkyExpress.find(level);
        boolean here = engine != null && engine.blockPosition().closerThan(pos, 40);
        if (here) SkyExpress.whistle(engine);
        else waiting = Math.max(waiting, 25);
        player.sendOverlayMessage(Component.translatable(here ? "message.frostbound.works.here" : "message.frostbound.works.called"));
    }

    private static void pipeline(ServerLevel level) {
        for (BlockPos at : WorksSite.PIPELINE) if (level.isLoaded(at) && PipeNet.joins(level.getBlockState(at)) && PipeNet.contents(level.getBlockState(at)) == PipeContents.EMPTY) PipeNet.fill(level, at, PipeContents.CHOCOLATE);
    }

    /**
     * There is one train, and it is wherever somebody can see it. Cold, it stands at the works. Under steam it goes to and fro by itself; if it was left behind in a part of the sky that is asleep, it
     * is taken from there and comes in to whoever has been waiting at a stop for half a minute.
     */
    private static void train(ServerLevel level, BlockPos c, WorksData data) {
        boolean fired = data.done(Step.EXPRESS);
        for (WorksSite.Stop stop : new WorksSite.Stop[]{WorksSite.STATION, WorksSite.HALT}) {
            if (!fired && stop == WorksSite.HALT || !level.isPositionEntityTicking(stop.rail()) || !level.getBlockState(stop.rail()).is(BlockTags.RAILS)) continue;
            FestiveLocomotive engine = SkyExpress.find(level);
            boolean guests = !level.getPlayers(p -> !p.isSpectator() && p.blockPosition().closerThan(stop.rail(), 36)).isEmpty();
            if (engine == null) {
                if (!guests || !fired || waiting > 5) {
                    call(level, stop, guests && fired);
                    waiting = 0;
                } else waiting++;
                return;
            }
            if (guests && fired && !engine.blockPosition().closerThan(stop.rail(), 90) && !level.isPositionEntityTicking(engine.blockPosition())) {
                if (++waiting < 30) return;
                waiting = 0;
                SkyExpress.remove(engine);
                call(level, stop, true);
                return;
            }
        }
    }

    /** To somebody who is looking it comes along the line, if that much of the line is awake. Otherwise it simply stands there. */
    private static void call(ServerLevel level, WorksSite.Stop stop, boolean seen) {
        boolean comes = seen && level.isPositionEntityTicking(stop.entry()) && level.getBlockState(stop.entry()).is(BlockTags.RAILS);
        if (!comes || !SkyExpress.come(level, stop.entry(), stop.there(), stop.backwards())) SkyExpress.stand(level, stop.rail(), stop.heading(), WorksData.get(level.getServer()).done(Step.EXPRESS));
    }

    // ------------------------------------------------------------------------- Nettie Nougat
    /** What the forewoman has to say depends on how far things have come. She also has a second key and a second wrench, for people who lose things. */
    public static String nettie(ServerLevel level, ServerPlayer player, int asked) {
        WorksData data = WorksData.get(level.getServer());
        boolean peaceful = level.getDifficulty() == Difficulty.PEACEFUL;
        if (!data.done(Step.STEAM)) return "steam." + Math.floorMod(asked, 3);
        if (!data.done(Step.THAWED)) {
            if (!peaceful) return Math.floorMod(asked, 4) == 3 && !data.done(Step.GOBLINS) ? "goblins" : "frozen." + Math.floorMod(asked, 3);
            BlockPos c = centre(level);
            if (c == null) return "frozen.0";
            data.mark(Step.THAWED);
            data.mark(Step.GOBLINS);
        }
        if (!data.done(Step.VAULT)) return spare(level, player, SweetItems.CONFECTIONER_KEY.get()) ? "spare_key" : "vault";
        if (!data.done(Step.EXPRESS)) return (data.done(Step.GOBLINS) || peaceful) && spare(level, player, SweetItems.CONFECTIONERS_WRENCH.get()) ? "spare_wrench" : data.done(Step.GOBLINS) || peaceful ? "roof" : "goblins";
        return "done." + Math.floorMod(asked, 4);
    }

    private static boolean spare(ServerLevel level, ServerPlayer player, Item item) {
        if (level.getServer().getPlayerList().getPlayers().stream().anyMatch(p -> p.getInventory().contains(new ItemStack(item)))) return false;
        BlockPos c = centre(level);
        if (c == null || !level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(c).inflate(90), e -> e.getItem().is(item)).isEmpty()) return false;       // it is only lying about
        player.getInventory().placeItemBackInInventory(new ItemStack(item), Prediction.SERVER_ONLY);
        level.playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6F, 1);
        return true;
    }

    private WorksKeeper() {}
}
