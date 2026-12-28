package dev.frostbound.dev;

import dev.frostbound.Frostbound;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import com.mojang.datafixers.util.Pair;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Developer-only screenshot director. Inactive unless the JVM is started with
 * {@code -Dfrostbound.autoshot=<script>} (the {@code runAutoshot} Gradle task does this).
 *
 * <p>Script lines, executed once the singleplayer world is loaded:
 * <pre>
 *   wait 40            # wait N client ticks
 *   cmd time set 6000  # run a command on the integrated server (full permissions)
 *   hud off|on         # hide or show the HUD
 *   shot my_name       # save run/screenshots/my_name.png
 *   goto ns:biome [d]  # fly to the nearest biome of that id and frame it from d blocks back (default 26)
 *   near ns:block [r] [back] [up] [yaw]
 *                      # frame the nearest such block within r blocks (default 64) from back blocks away and up
 *                      # blocks higher, looking along yaw, or "front"/"behind" for blocks with a facing
 *                      # (default "front"; blocks without a facing are viewed from the player's side)
 *   frame ns:block [r] [back] [up]
 *                      # like near, but tries every such block within r and every direction, and takes the view that shows most
 *                      # of the mod's own blocks
 *   gorge x z [up] [pitch] [turn]
 *                      # hover over the middle line of the canyon near x/z, up blocks above its floor, and look along it (turn 180: the
 *                      # other way)
 *   struct ns:id [back] [up]
 *                      # load and frame the nearest natural structure and log its pieces. A marker tagged "origin" is left on
 *                      # the lowest corner of the first piece, so scenes can move around in template coordinates:
 *                      # cmd execute at @e[tag=origin] run tp @a ~23.5 ~8 ~-20 0 5
 *   hold up jump|none  # hold keys down (up, down, left, right, jump, sneak, sprint, use, attack) until the next hold
 *   view first|back|front
 *                      # camera perspective, like F5
 *   press Start        # push the button with this label on the open screen; "press" alone closes the screen
 *   inventory          # open the survival inventory
 *   focus Start        # go to the widget with this label as with the tab key, which shows its tooltip
 *   lang uk_ua         # read everything in this language from now on. Buttons then answer to their keys: press gui.done
 *   read taster 2      # open this lore book at this page
 *   advancements       # open the advancements at the mod's own tab
 *   isle 0 9 0 5 8 0   # stand on the lighthouse island here and look at a point of it, both in the coordinates of its drawing
 *   film sheep 400 [2] # from now on save every tick as run/screenshots/film_sheep/00001.png, so many of them, made smaller so many
 *                      # times; the steps after it go on meanwhile. "cmd tick rate 5" before it gives a slow computer the time for that
 *   quit               # close the game
 * </pre>
 */
public final class AutoShot {
    private final Deque<String> steps = new ArrayDeque<>();
    private int waitTicks = 0;
    private volatile int warmup = 60;
    private String film = "";
    private int frames, filmed, smaller = 2;

    private AutoShot(Path script) throws IOException {
        for (String raw : Files.readAllLines(script)) {
            String line = raw.strip();
            if (!line.isEmpty() && !line.startsWith("#")) steps.add(line);
        }
    }

    public static void installIfRequested(IEventBus gameBus) {
        String path = System.getProperty("frostbound.autoshot");
        if (path == null || path.isBlank()) return;
        try {
            AutoShot director = new AutoShot(Path.of(path));
            gameBus.addListener(ClientTickEvent.Post.class, e -> director.tick());
            Thread.ofPlatform().daemon().name("autoshot limit").start(() -> director.limit());
            Frostbound.LOGGER.info("[AutoShot] loaded {} steps from {}", director.steps.size(), path);
        } catch (IOException e) {
            Frostbound.LOGGER.error("[AutoShot] cannot read script {}", path, e);
        }
    }

    /** A game that nobody watches must not run for ever: it is over after a quarter of an hour, or after six minutes if no world has opened by then. */
    private void limit() {
        try {
            for (int minute = 1; minute <= 15; minute++) {
                Thread.sleep(60_000);
                if (minute == 6 && warmup == 60) break;
            }
        } catch (InterruptedException e) {
            return;
        }
        Frostbound.LOGGER.error("[AutoShot] gave up, {} steps left", steps.size());
        Runtime.getRuntime().halt(3);
    }

    private void tick() {
        Minecraft mc = Minecraft.getInstance();
        IntegratedServer server = mc.getSingleplayerServer();
        if (mc.level == null || mc.player == null) return;
        if (warmup > 0) { warmup--; return; }
        if (filmed < frames) Screenshot.grab(mc.gameDirectory, String.format(Locale.ROOT, "film_%s/%05d.png", film, ++filmed), mc.gameRenderer.mainRenderTarget(), smaller, msg -> {});
        if (waitTicks > 0) { waitTicks--; return; }

        while (!steps.isEmpty() && waitTicks == 0) {
            String line = steps.poll();
            String op = line.contains(" ") ? line.substring(0, line.indexOf(' ')) : line;
            String arg = line.contains(" ") ? line.substring(line.indexOf(' ') + 1).strip() : "";
            if (server == null && java.util.Set.of("goto", "near", "frame", "gorge", "struct", "clearing", "site", "ruin", "isle").contains(op)) {
                Frostbound.LOGGER.warn("[AutoShot] only in single player: {}", line);
                continue;
            }
            switch (op) {
                case "wait" -> waitTicks = Integer.parseInt(arg);
                case "fov" -> mc.options.fov().set(Integer.parseInt(arg));
                case "cmd" -> {
                    // On somebody else's server the player has to type it; the answer comes back as chat.
                    if (server == null) mc.player.connection.sendCommand(arg);
                    else server.execute(() -> server.getCommands().performPrefixedCommand(source(server, arg), arg));
                }
                case "hud" -> {
                    boolean wantHidden = arg.equals("off");
                    if (mc.gui.hud.isHidden() != wantHidden) mc.gui.hud.toggle();
                }
                case "shot" -> {
                    Screenshot.grab(mc.gameDirectory, arg + ".png", mc.gameRenderer.mainRenderTarget(), 1,
                            msg -> Frostbound.LOGGER.info("[AutoShot] {}", msg.getString()));
                    waitTicks = 5;
                }
                case "film" -> {
                    String[] a = arg.split(" ");
                    film = a[0];
                    filmed = 0;
                    frames = Integer.parseInt(a[1]);
                    smaller = a.length > 2 ? Integer.parseInt(a[2]) : 2;
                    try {
                        Files.createDirectories(mc.gameDirectory.toPath().resolve("screenshots/film_" + film));
                    } catch (IOException e) {
                        Frostbound.LOGGER.error("[AutoShot] no film", e);
                    }
                }
                case "goto" -> {
                    String[] a = arg.split(" ");
                    double back = a.length > 1 ? Double.parseDouble(a[1]) : 26;
                    server.execute(() -> gotoBiome(server, a[0], back));
                }
                case "near" -> {
                    String[] a = arg.split(" ");
                    server.execute(() -> frameBlock(server, a));
                }
                case "frame" -> {
                    String[] a = arg.split(" ");
                    server.execute(() -> frameBest(server, a));
                }
                case "gorge" -> {
                    double[] a = java.util.Arrays.stream(arg.split(" ")).mapToDouble(Double::parseDouble).toArray();
                    server.execute(() -> alongGorge(server, a));
                }
                case "clearing" -> server.execute(() -> clearing(server));
                case "site" -> {
                    String[] a = arg.split(" ");
                    server.execute(() -> standIn(server, a));
                }
                case "isle" -> {
                    int[] a = java.util.Arrays.stream(arg.split(" ")).mapToInt(Integer::parseInt).toArray();
                    server.execute(() -> onIsle(server, a));
                }
                case "ruin" -> {
                    String[] a = arg.split(" ");
                    server.execute(() -> seeRuin(server, a));
                }
                case "struct" -> {
                    String[] a = arg.split(" ");
                    server.execute(() -> gotoStructure(server, a));
                }
                case "view" -> mc.options.setCameraType(switch (arg) {
                    case "back" -> net.minecraft.client.CameraType.THIRD_PERSON_BACK;
                    case "front" -> net.minecraft.client.CameraType.THIRD_PERSON_FRONT;
                    default -> net.minecraft.client.CameraType.FIRST_PERSON;
                });
                case "hold" -> holdKeys(mc, List.of(arg.split(" ")));
                case "press" -> press(mc, arg);
                case "key" -> net.minecraft.client.KeyMapping.click(com.mojang.blaze3d.platform.InputConstants.getKey(arg.startsWith("mouse.") ? "key." + arg : "key.keyboard." + arg));
                case "inventory" -> mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
                case "focus" -> {
                    // as if somebody had come to it with the tab key: that shows its tooltip without a mouse
                    mc.setLastInputType(net.minecraft.client.InputType.KEYBOARD_TAB);
                    if (mc.gui.screen() != null) for (var child : mc.gui.screen().children())
                        if (child instanceof net.minecraft.client.gui.components.AbstractWidget widget && called(widget, arg)) mc.gui.screen().setFocused(widget);
                }
                // "music" says what is playing; "music 10" turns the music to a tenth first
                case "music" -> {
                    if (!arg.isBlank()) mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MUSIC).set(Integer.parseInt(arg) / 100.0);
                    Frostbound.LOGGER.info("[AutoShot] {}", dev.frostbound.client.sound.BiomeMusicController.report());
                }
                // only the texts are loaded anew, not the pictures and sounds as from the language menu: that takes a minute here
                case "lang" -> {
                    mc.getLanguageManager().setSelected(arg);
                    mc.getLanguageManager().onResourceManagerReload(mc.getResourceManager());
                }
                case "read" -> {
                    String[] a = arg.split(" ");
                    var book = new net.minecraft.client.gui.screens.inventory.BookViewScreen(net.minecraft.client.gui.screens.inventory.BookViewScreen.BookAccess.fromItem(dev.frostbound.tale.LoreBooks.of(a[0])));
                    mc.gui.setScreen(book);
                    if (a.length > 1) book.setPage(Integer.parseInt(a[1]) - 1);
                }
                case "advancements" -> {
                    var all = mc.player.connection.getAdvancements();
                    all.setSelectedTab(all.get(Frostbound.id("story/root")), false);
                    mc.gui.setScreen(new net.minecraft.client.gui.screens.advancements.AdvancementsScreen(all));
                }
                case "mods" -> mc.gui.setScreen(net.neoforged.neoforge.client.gui.modlist.ModListScreen.create(null));
                case "quit" -> { Frostbound.LOGGER.info("[AutoShot] done"); mc.stop(); return; }
                default -> Frostbound.LOGGER.warn("[AutoShot] unknown step: {}", line);
            }
        }
    }

    /** Server command source that echoes every command's feedback and failure into the log. */
    private static net.minecraft.commands.CommandSourceStack source(IntegratedServer server, String cmd) {
        net.minecraft.commands.CommandSource logger = new net.minecraft.commands.CommandSource() {
            @Override public void sendSystemMessage(net.minecraft.network.chat.Component message) {
                Frostbound.LOGGER.info("[AutoShot] /{} -> {}", cmd, message.getString());
            }
            @Override public boolean acceptsSuccess() { return true; }
            @Override public boolean acceptsFailure() { return true; }
            @Override public boolean shouldInformAdmins() { return false; }
        };
        return server.createCommandSourceStack().withSource(logger);
    }

    /** {@code site <kind> u v y lookU lookV lookY}: stands in the nearest town or abbey, in its own coordinates, and looks at a point of it. */
    private static void standIn(IntegratedServer server, String[] a) {
        var players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) return;
        ServerLevel level = players.getFirst().level();
        BlockPos from = players.getFirst().blockPosition();
        var place = dev.frostbound.tale.world.Sites.find(level, a[0], from.getX(), from.getZ(), 3);
        if (place == null) {
            Frostbound.LOGGER.warn("[AutoShot] no {} near {}", a[0], from.toShortString());
            return;
        }
        int[] n = java.util.Arrays.stream(a).skip(1).mapToInt(Integer::parseInt).toArray();
        BlockPos eye = place.at(n[0], n[1], n[2]), look = place.at(n[3], n[4], n[5]);
        double dx = look.getX() - eye.getX(), dy = look.getY() - eye.getY(), dz = look.getZ() - eye.getZ();
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) Math.toDegrees(-Math.atan2(dy, Math.hypot(dx, dz)));
        Frostbound.LOGGER.info("[AutoShot] {} at {} facing {}; camera {}", a[0], place.heart().toShortString(), place.front(), eye.toShortString());
        server.getCommands().performPrefixedCommand(source(server, "site"), String.format(java.util.Locale.ROOT, "tp @a %.2f %.2f %.2f %.1f %.1f", eye.getX() + 0.5, eye.getY() - 0.62, eye.getZ() + 0.5, yaw, pitch));
    }

    /** {@code isle x y z lookX lookY lookZ}: stands on the lighthouse island one is at, in the coordinates of its drawing, and looks at a point of it. */
    private static void onIsle(IntegratedServer server, int[] n) {
        var players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) return;
        ServerLevel level = players.getFirst().level();
        BlockPos here = players.getFirst().blockPosition(), eye = dev.frostbound.isle.IsleModule.place(level, here, n[0], n[1], n[2]), look = dev.frostbound.isle.IsleModule.place(level, here, n[3], n[4], n[5]);
        if (eye == null) {
            Frostbound.LOGGER.warn("[AutoShot] no lighthouse island at {}", here.toShortString());
            return;
        }
        server.getCommands().performPrefixedCommand(source(server, "isle"), String.format(java.util.Locale.ROOT, "tp @a %.1f %.2f %.1f facing %.1f %.1f %.1f", eye.getX() + 0.5, eye.getY() - 0.62, eye.getZ() + 0.5, look.getX() + 0.5, look.getY() + 0.5, look.getZ() + 0.5));
    }

    /** {@code ruin <kind> <n> [back] [up] [turn]}: before the n-th ruin of this kind, counted from the cathedral outward. */
    private static void seeRuin(IntegratedServer server, String[] a) {
        var players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) return;
        ServerLevel level = players.getFirst().level();
        var place = dev.frostbound.tale.world.Sites.ruin(level, a[0], Integer.parseInt(a[1]));
        if (place == null) {
            Frostbound.LOGGER.warn("[AutoShot] no {} number {}", a[0], a[1]);
            return;
        }
        double back = a.length > 2 ? Double.parseDouble(a[2]) : 16, up = a.length > 3 ? Double.parseDouble(a[3]) : 6, turn = Math.toRadians(a.length > 4 ? Double.parseDouble(a[4]) : 25);
        BlockPos at = place.heart();
        level.getChunk(at);
        double y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX() + place.front().getStepX() * 11, at.getZ() + place.front().getStepZ() * 11);
        double fx = place.front().getStepX(), fz = place.front().getStepZ(), ox = fx * Math.cos(turn) - fz * Math.sin(turn), oz = fz * Math.cos(turn) + fx * Math.sin(turn);
        float yaw = (float) Math.toDegrees(Math.atan2(ox, -oz)), pitch = (float) Math.toDegrees(Math.atan2(up - 2, back));
        Frostbound.LOGGER.info("[AutoShot] {} {} at {}", a[0], a[1], at.toShortString());
        server.getCommands().performPrefixedCommand(source(server, "ruin"), String.format(java.util.Locale.ROOT, "tp @a %.2f %.2f %.2f %.1f %.1f", at.getX() + 0.5 + ox * back, y + up, at.getZ() + 0.5 + oz * back, yaw, pitch));
    }

    /** Teleports every player to a framed view of the nearest biome {@code id}; caverns get an open cave pocket. */
    private static void gotoBiome(IntegratedServer server, String id, double back) {
        var players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) return;
        ServerLevel level = players.getFirst().level();
        ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, Identifier.parse(id));
        boolean nether = level.dimension() == net.minecraft.world.level.Level.NETHER, cave = nether || id.endsWith("caverns");
        BlockPos from = players.getFirst().blockPosition();
        BlockPos origin = new BlockPos(from.getX(), nether ? 60 : cave ? 0 : 100, from.getZ());
        Pair<BlockPos, Holder<Biome>> found = level.findClosestBiome3d(h -> h.is(key), origin, 6400, 32, cave ? 16 : 64);
        if (found == null) {
            Frostbound.LOGGER.warn("[AutoShot] biome {} not found", id);
            return;
        }
        BlockPos p = found.getFirst();
        double dx = p.getX() - origin.getX(), dz = p.getZ() - origin.getZ();
        double len = Math.max(1, Math.sqrt(dx * dx + dz * dz));
        dx /= len;
        dz /= len;
        if (len < 2) { dx = 0.7071; dz = 0.7071; }
        double cx, cy, cz;
        float pitch;
        float caveYaw = Float.NaN;
        if (cave) {
            BlockPos air = findCavePocket(level, p, key);
            if (air == null) air = p;
            // face the longest open sightline from the pocket
            int bestRun = -1;
            for (int a = 0; a < 16; a++) {
                double ang = a * Math.PI / 8;
                double ux = -Math.sin(ang), uz = Math.cos(ang);
                int run = 0;
                while (run < 40 && level.getBlockState(BlockPos.containing(air.getX() + 0.5 + ux * (run + 1), air.getY() + 0.5,
                        air.getZ() + 0.5 + uz * (run + 1))).isAir()) run++;
                if (run > bestRun) { bestRun = run; caveYaw = (float) Math.toDegrees(ang); }
            }
            cx = air.getX() + 0.5;
            cy = air.getY() + 0.6;
            cz = air.getZ() + 0.5;
            pitch = 12;
        } else {
            // the hit is the biome's near edge: walk inward while the surface biome still matches
            int tx = p.getX(), tz = p.getZ();
            for (int step = 64; step >= 16; step -= 16) {
                int nx = (int) (p.getX() + dx * step), nz = (int) (p.getZ() + dz * step);
                level.getChunk(nx >> 4, nz >> 4);
                int ny = level.getHeight(Heightmap.Types.MOTION_BLOCKING, nx, nz);
                if (level.getBiome(new BlockPos(nx, ny, nz)).is(key)) { tx = nx; tz = nz; break; }
            }
            level.getChunk(tx >> 4, tz >> 4);
            int ty = level.getHeight(Heightmap.Types.MOTION_BLOCKING, tx, tz);
            cx = tx - dx * back;
            cz = tz - dz * back;
            level.getChunk((int) Math.floor(cx) >> 4, (int) Math.floor(cz) >> 4);
            int cyGround = level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(cx), (int) Math.floor(cz));
            cy = Math.max(ty, cyGround) + back * 0.55;
            // never start inside an overhang: climb until there are 3 free blocks
            BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
            for (int i = 0; i < 80; i++) {
                probe.set(Math.floor(cx), Math.floor(cy), Math.floor(cz));
                if (level.getBlockState(probe).isAir() && level.getBlockState(probe.above()).isAir()
                        && level.getBlockState(probe.above(2)).isAir()) break;
                cy += 1;
            }
            pitch = (float) Math.toDegrees(Math.atan2(cy - ty - 4, back));
            Frostbound.LOGGER.info("[AutoShot] {} framed at {} {} {} (target {} {} {})", id, (int) cx, (int) cy, (int) cz, tx, ty, tz);
        }
        float yaw = Float.isNaN(caveYaw) ? (float) Math.toDegrees(Math.atan2(-dx, dz)) : caveYaw;
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(level),
                String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f %.1f %.1f", cx, cy, cz, yaw, pitch));
    }

    private static void press(Minecraft mc, String label) {
        var screen = mc.gui.screen();
        if (screen == null) { Frostbound.LOGGER.warn("[AutoShot] no screen to press {} on", label); return; }
        if (label.isEmpty() || label.equals("press")) { screen.onClose(); return; }
        for (var child : screen.children()) {
            if (child instanceof net.minecraft.client.gui.components.Button button && button.active && called(button, label)) {
                button.onPress(new net.minecraft.client.input.KeyEvent(257, 0, 0, false));
                return;
            }
        }
        Frostbound.LOGGER.warn("[AutoShot] no button {} on this screen", label);
    }

    /** By the label itself, or by its key, which is the same in every language. */
    private static boolean called(net.minecraft.client.gui.components.AbstractWidget widget, String name) {
        String label = widget.getMessage().getString();
        return label.equals(name) || label.equals(net.minecraft.network.chat.Component.translatable(name).getString());
    }

    private static void holdKeys(Minecraft mc, java.util.List<String> keys) {
        mc.options.keyUp.setDown(keys.contains("up"));
        mc.options.keyDown.setDown(keys.contains("down"));
        mc.options.keyLeft.setDown(keys.contains("left"));
        mc.options.keyRight.setDown(keys.contains("right"));
        mc.options.keyJump.setDown(keys.contains("jump"));
        mc.options.keyShift.setDown(keys.contains("sneak"));
        mc.options.keySprint.setDown(keys.contains("sprint"));
        mc.options.keyUse.setDown(keys.contains("use"));
        mc.options.keyAttack.setDown(keys.contains("attack"));
    }

    /** Finds a structure the world generated by itself and looks at its middle from the south, {@code back} away and {@code up} above. */
    private static void gotoStructure(IntegratedServer server, String[] a) {
        var players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) return;
        ServerLevel level = players.getFirst().level();
        var key = ResourceKey.create(Registries.STRUCTURE, Identifier.parse(a[0]));
        var holder = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(key);
        if (holder.isEmpty()) {
            Frostbound.LOGGER.warn("[AutoShot] no structure {}", a[0]);
            return;
        }
        double back = a.length > 1 ? Double.parseDouble(a[1]) : 60;
        double up = a.length > 2 ? Double.parseDouble(a[2]) : 35;
        var found = level.getChunkSource().getGenerator()
                .findNearestMapStructure(level, net.minecraft.core.HolderSet.direct(holder.get()), players.getFirst().blockPosition(), 100, false);
        if (found == null) {
            Frostbound.LOGGER.warn("[AutoShot] structure {} not found within 100 regions", a[0]);
            return;
        }
        BlockPos p = found.getFirst();
        var start = level.getChunk(p.getX() >> 4, p.getZ() >> 4).getStartForStructure(holder.get().value());
        BlockPos middle = start == null || start.getPieces().isEmpty() ? p : start.getBoundingBox().getCenter();
        int ground = level.dimensionType().hasCeiling() ? middle.getY() : level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ());
        Frostbound.LOGGER.info("[AutoShot] structure {} start {} box {} pieces {} ground {}", a[0], p.toShortString(),
                start == null ? "none" : start.getBoundingBox(), start == null ? 0 : start.getPieces().size(), ground);
        if (start != null) Frostbound.LOGGER.info("[AutoShot] pieces: {}", start.getPieces().stream()
                .filter(piece -> piece instanceof net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece)
                .map(piece -> ((net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece) piece).getElement().toString().replaceAll(".*/([a-z_]+)\\]*.*", "$1") + "@" + piece.getBoundingBox().getCenter().toShortString())
                .filter(name -> name.matches("(fair|holiday|market_s|high|village_sq|kiosk|game|sight|stall).*")).toList());
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "kill @e[type=minecraft:marker,tag=origin]");
        if (start != null && !start.getPieces().isEmpty()) {
            var corner = start.getPieces().getFirst().getBoundingBox();
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), String.format(Locale.ROOT,
                    "execute in " + level.dimension().identifier() + " run summon minecraft:marker %d %d %d {Tags:[\"origin\"]}", corner.minX(), corner.minY(), corner.minZ()));
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "kill @e[type=minecraft:marker,tag=deep]");
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), String.format(Locale.ROOT,
                    "execute in " + level.dimension().identifier() + " run summon minecraft:marker %d %d %d {Tags:[\"deep\"]}", middle.getX(), start.getBoundingBox().minY() + 12, middle.getZ()));
            double[] gate = dev.frostbound.outpost.OutpostModule.castleView(start.getPieces().getFirst());
            if (gate != null) {
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "kill @e[type=minecraft:marker,tag=gate]");
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), String.format(Locale.ROOT,
                        "summon minecraft:marker %.1f %.1f %.1f {Tags:[\"gate\"],Rotation:[%.1ff,0f]}", gate[0], gate[1], gate[2], gate[3]));
            }
        }
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(level), String.format(Locale.ROOT,
                "tp @a %.2f %.2f %.2f 180 %.1f", middle.getX() + 0.5, ground + up, middle.getZ() + back, Math.toDegrees(Math.atan2(up - 6, back))));
    }

    /** The line tools/worldgen/gen_terrain.py carves the canyons by: follow its noise downhill to the middle, then look along it. */
    private static void alongGorge(IntegratedServer server, double[] a) {
        ServerLevel level = server.overworld();
        var line = level.getChunkSource().randomState().getOrCreateNoise(ResourceKey.create(Registries.NOISE, Frostbound.id("gorge")));
        double x = a[0], z = a[1], gx = 0, gz = 0;
        for (int i = 0; i < 40; i++) {
            double here = line.get(x, 0, z);
            gx = (line.get(x + 1, 0, z) - line.get(x - 1, 0, z)) / 2;
            gz = (line.get(x, 0, z + 1) - line.get(x, 0, z - 1)) / 2;
            double steep = Math.max(1e-6, gx * gx + gz * gz), step = Math.clamp(-here / steep, -8 / Math.sqrt(steep), 8 / Math.sqrt(steep));
            x += gx * step;
            z += gz * step;
        }
        level.getChunk(BlockPos.containing(x, 64, z));
        int floor = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) x, (int) z);
        double yaw = Math.toDegrees(Math.atan2(-gz, -gx)) + (a.length > 4 ? a[4] : 0);      // the line runs across its own slope
        String tp = String.format(Locale.ROOT, "tp @a %.1f %.1f %.1f %.1f %.1f", x, floor + (a.length > 2 ? a[2] : 12), z, yaw, a.length > 3 ? a[3] : 5);
        Frostbound.LOGGER.info("[AutoShot] gorge floor {} -> {}", floor, tp);
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(level), tp);
    }

    /** Walks around up to thirty blocks of a kind and keeps the camera that sees the most of the mod's own scenery. */
    private static void frameBest(IntegratedServer server, String[] a) {
        var players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) return;
        ServerLevel level = players.getFirst().level();
        Block block = BuiltInRegistries.BLOCK.getValue(Identifier.parse(a[0]));
        int radius = a.length > 1 ? Integer.parseInt(a[1]) : 64;
        double back = a.length > 2 ? Double.parseDouble(a[2]) : 12, up = a.length > 3 ? Double.parseDouble(a[3]) : 3;
        BlockPos from = players.getFirst().blockPosition();
        List<BlockPos> targets = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(from.offset(-radius, -48, -radius), from.offset(radius, 48, radius))) {
            if (targets.size() < 30 && level.getBlockState(pos).is(block) && targets.stream().noneMatch(p -> p.distSqr(pos) < 100)) targets.add(pos.immutable());
        }
        String best = null;
        double bestScore = -1;
        for (BlockPos target : targets) {
            Vec3 at = Vec3.atCenterOf(target);
            for (int yaw = 0; yaw < 360; yaw += 20) {
                double rad = Math.toRadians(yaw);
                Vec3 eye = at.add(Math.sin(rad) * back, up, -Math.cos(rad) * back);
                if (!level.getBlockState(BlockPos.containing(eye)).isAir() || !level.getBlockState(BlockPos.containing(eye.subtract(0, 1, 0))).isAir()) continue;
                float pitch = (float) Math.toDegrees(Math.atan2(up, back));
                double score = view(level, players.getFirst(), eye, yaw, pitch, at);
                if (score > bestScore) {
                    bestScore = score;
                    best = String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f %d %.1f", eye.x, eye.y - 1.62, eye.z, yaw, pitch);
                }
            }
        }
        Frostbound.LOGGER.info("[AutoShot] {}: {} places, best view {} at {}", a[0], targets.size(), bestScore, best);
        if (best != null) server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(level), best);
    }

    /** What a camera sees: rays through a coarse picture, one point for ours, a little for depth, nothing for a wall in the face. */
    private static double view(ServerLevel level, Entity viewer, Vec3 eye, float yaw, float pitch, Vec3 target) {
        double score = 0;
        for (int i = -7; i <= 7; i++) {
            for (int j = -4; j <= 4; j++) {
                Vec3 ray = Vec3.directionFromRotation(pitch + j * 7, yaw + i * 6.5F).scale(72);
                var hit = level.clip(new ClipContext(eye, eye.add(ray), ClipContext.Block.OUTLINE,
                    ClipContext.Fluid.ANY, viewer));
                double far = hit.getLocation().distanceTo(eye);
                if (far < 3) score -= 1;
                else if (hit.getType() != HitResult.Type.MISS
                    && BuiltInRegistries.BLOCK.getKey(level.getBlockState(hit.getBlockPos()).getBlock()).getNamespace().equals(Frostbound.MODID)) score += 1;
                else score += Math.min(far, 48) / 160;
            }
        }
        var direct = level.clip(new ClipContext(eye, target, ClipContext.Block.OUTLINE,
            ClipContext.Fluid.ANY, viewer));
        return direct.getLocation().distanceTo(target) < 2 ? score : score * 0.4;
    }

    /** Marks ("spot") the nearest level ground without trees: 13 blocks wide and 14 deep to the south of the marker, room for a scene. */
    private static void clearing(IntegratedServer server) {
        var player = server.getPlayerList().getPlayers().getFirst();
        ServerLevel level = player.level();
        BlockPos from = player.blockPosition(), best = null;
        int bestScore = Integer.MAX_VALUE;
        for (int x = -88; x <= 88; x += 2) {
            for (int z = -88; z <= 88; z += 2) {
                int bx = from.getX() + x, bz = from.getZ() + z, h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz), rough = 0;
                if (!level.getFluidState(new BlockPos(bx, h - 1, bz)).isEmpty() || level.getBlockState(new BlockPos(bx, h - 1, bz)).is(net.minecraft.tags.BlockTags.ICE)) continue;
                for (int dx = -6; dx <= 6; dx += 2) for (int dz = -1; dz <= 13; dz += 2) {
                    int off = Math.abs(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx + dx, bz + dz) - h);
                    rough += off > 2 ? 40 : off;
                }
                int score = rough * 12 + (Math.abs(x) + Math.abs(z)) / 4;
                if (score < bestScore) { bestScore = score; best = new BlockPos(bx, h, bz); }
            }
        }
        if (best == null) { Frostbound.LOGGER.warn("[AutoShot] no clearing here"); return; }
        Frostbound.LOGGER.info("[AutoShot] clearing at {} (score {})", best.toShortString(), bestScore);
        String at = best.getX() + " " + best.getY() + " " + best.getZ();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "kill @e[type=minecraft:marker,tag=spot]");
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "execute in " + level.dimension().identifier() + " run summon minecraft:marker " + at + " {Tags:[\"spot\"]}");
    }

    private static void frameBlock(IntegratedServer server, String[] a) {
        var players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) return;
        ServerLevel level = players.getFirst().level();
        Block block = BuiltInRegistries.BLOCK.getValue(Identifier.parse(a[0]));
        int radius = a.length > 1 ? Integer.parseInt(a[1]) : 64;
        double back = a.length > 2 ? Double.parseDouble(a[2]) : 10;
        double up = a.length > 3 ? Double.parseDouble(a[3]) : 4;
        BlockPos from = players.getFirst().blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(from.offset(-radius, -40, -radius), from.offset(radius, 40, radius))) {
            if (level.getBlockState(pos).is(block)) {
                double d = pos.distSqr(from);
                if (d < bestDist) {
                    bestDist = d;
                    best = pos.immutable();
                }
            }
        }
        if (best == null) {
            Frostbound.LOGGER.warn("[AutoShot] no {} within {} blocks of {}", a[0], radius, from);
            return;
        }
        double tx = best.getX() + 0.5, ty = best.getY() + 0.5, tz = best.getZ() + 0.5;
        // Blocks with a facing are shot from the front (or from behind with "behind"); others from the player's side.
        var state = level.getBlockState(best);
        boolean faced = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING);
        String mode = a.length > 4 ? a[4] : "front";
        float yaw;
        if (faced && mode.equals("front")) yaw = state.getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite().toYRot();
        else if (faced && mode.equals("behind")) yaw = state.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot();
        else if (!mode.equals("front") && !mode.equals("behind")) yaw = Float.parseFloat(mode);
        else yaw = (float) Math.toDegrees(Math.atan2(-(tx - from.getX()), tz - from.getZ()));
        if (a.length <= 4 || mode.equals("front")) yaw = clearest(level, best, yaw, faced ? 60 : 180, back, up);
        double lx = -Math.sin(Math.toRadians(yaw)), lz = Math.cos(Math.toRadians(yaw));
        double cx = tx - lx * back, cy = ty + up, cz = tz - lz * back;
        float pitch = (float) Math.toDegrees(Math.atan2(up, back));
        Frostbound.LOGGER.info("[AutoShot] {} found at {}; camera {} {} {}", a[0], best.toShortString(), (int) cx, (int) cy, (int) cz);
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(level),
                String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f %.1f %.1f", cx, cy - 1.62, cz, yaw, pitch));
    }

    /** The view with the fewest blocks in front of the lens, no farther than {@code most} degrees from the one asked for. */
    private static float clearest(ServerLevel level, BlockPos at, float wanted, int most, double back, double up) {
        float best = wanted;
        double least = Double.MAX_VALUE;
        for (int k = 0; k <= most / 15; k++) for (int side = -1; side <= 1; side += 2) {
            float yaw = wanted + 15 * k * side;
            double lx = -Math.sin(Math.toRadians(yaw)), lz = Math.cos(Math.toRadians(yaw)), cost = k * 0.15;
            for (int i = 0; i <= 40; i++) {
                double t = i / 40.0;
                for (int wide = -1; wide <= 1; wide++) {
                    BlockPos p = BlockPos.containing(at.getX() + 0.5 - lx * back * t - lz * wide * (1 + 2 * (1 - t)), at.getY() + 0.8 + up * t, at.getZ() + 0.5 - lz * back * t + lx * wide * (1 + 2 * (1 - t)));
                    if (t * back > 1.6 && !level.getBlockState(p).isAir()) cost += t > 0.7 ? 3 : 1;
                }
            }
            if (cost < least) {
                least = cost;
                best = yaw;
            }
        }
        return best;
    }

    /** An air block inside the biome with at least 4 air blocks above it and solid floor below. */
    private static BlockPos findCavePocket(ServerLevel level, BlockPos near, ResourceKey<Biome> key) {
        BlockPos best = null;
        int bestScore = 0;
        for (int r = 0; r <= 48; r += 4) {
            for (int ox = -r; ox <= r; ox += 4) {
                for (int oz = -r; oz <= r; oz += 4) {
                    if (Math.max(Math.abs(ox), Math.abs(oz)) != r) continue;
                    int x = near.getX() + ox, z = near.getZ() + oz;
                    level.getChunk(x >> 4, z >> 4);
                    int surface = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
                    for (int y = Math.max(level.getMinY() + 6, near.getY() - 32); y < Math.min(surface - 16, near.getY() + 32); y++) {
                        BlockPos pos = new BlockPos(x, y, z);
                        if (!level.getBlockState(pos).isAir() || level.getBlockState(pos.below()).isAir()) continue;
                        int open = 0;
                        while (open < 12 && level.getBlockState(pos.above(open + 1)).isAir()) open++;
                        if (open < 4 || !level.getBiome(pos).is(key)) continue;
                        BlockPos eye = pos.above(Math.min(open / 2, 3));
                        int width = 0;
                        for (var dir : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                            int run = 0;
                            while (run < 24 && level.getBlockState(eye.relative(dir, run + 1)).isAir()) run++;
                            width += run;
                        }
                        int score = open * 2 + width;
                        if (score > bestScore) {
                            best = eye;
                            bestScore = score;
                        }
                    }
                }
            }
            if (bestScore >= 70) break;
        }
        return best;
    }
}
