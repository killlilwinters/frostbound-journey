package dev.frostbound.lab;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;

/** What the game itself has to say about the blocks and creatures of a chunk. */
final class Facts {
    private static final Names<String> BIOMES = new Names<>("none");
    private static final Map<Class<?>, Integer> TOUCHY = new HashMap<>();
    private static final int LISTENS = 1, NEEDS = 2, FALLS = 4;

    /** Whether blocks of this kind look at their neighbors, need something to stand on, or fall. */
    private static int touchy(Block block) {
        return TOUCHY.computeIfAbsent(block.getClass(), c -> (overrides(c, "updateShape") ? LISTENS : 0) | (overrides(c, "canSurvive") ? NEEDS : 0) | (block instanceof FallingBlock ? FALLS : 0));
    }

    private static boolean overrides(Class<?> c, String name) {
        for (; c != null && c != BlockBehaviour.class && c != Block.class; c = c.getSuperclass()) for (var m : c.getDeclaredMethods()) if (m.getName().equals(name)) return true;
        return false;
    }

    static void chunk(ServerLevel level, LevelChunk chunk, ExecutorService pack) {
        int low = level.getMinY(), high = level.getMaxY() + 1, x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        String dim = level.dimension().identifier().toString();
        short[] ids = new short[(high - low) * 256];
        byte[] light = new byte[ids.length];
        short[] biomes = new short[(high - low) / 4 * 16];
        var pos = new BlockPos.MutableBlockPos();
        LevelChunkSection[] sections = chunk.getSections();
        DataLayer[] skies = new DataLayer[sections.length];
        for (int s = 0; s < sections.length; s++) skies[s] = level.getLightEngine().getLayerListener(LightLayer.SKY).getDataLayerData(SectionPos.of(chunk.getPos().x(), (low >> 4) + s, chunk.getPos().z()));
        BlockState last = null;
        int lastId = 0;
        for (int s = 0; s < sections.length; s++) {
            int y0 = low + s * 16;
            var at = SectionPos.of(chunk.getPos().x(), y0 >> 4, chunk.getPos().z());
            int over = s;
            while (over < skies.length && skies[over] == null) over++;                       // the game leaves out layers and then looks at the bottom of the next one above
            DataLayer sky = over < skies.length ? skies[over] : null;
            boolean own = over == s;
            var lamp = level.getLightEngine().getLayerListener(LightLayer.BLOCK).getDataLayerData(at);
            var kinds = sections[s].getBiomes();
            for (int y = 0; y < 4; y++) for (int z = 0; z < 4; z++) for (int x = 0; x < 4; x++) biomes[(s * 4 + y) * 16 + z * 4 + x] = (short) BIOMES.id(name(kinds.get(x, y, z)));
            boolean empty = sections[s].hasOnlyAir();
            for (int i = 0; i < 4096; i++) {
                int x = i & 15, z = i >> 4 & 15, y = i >> 8;
                light[s * 4096 + i] = (byte) ((lamp == null ? 0 : lamp.get(x, y, z)) | (sky == null ? 15 : sky.get(x, own ? y : 0, z)) << 4);
                if (empty) continue;
                BlockState state = sections[s].getBlockState(x, y, z);
                if (state != last) lastId = Witness.STATES.id(last = state);
                ids[s * 4096 + i] = (short) lastId;
                if (state.isAir()) continue;
                int t = touchy(state.getBlock());
                if (t == 0) continue;
                pos.set(x0 + x, y0 + y, z0 + z);
                if ((t & NEEDS) != 0 && !state.canSurvive(level, pos)) fact(dim, pos, "falls off", state, null);
                else if ((t & LISTENS) != 0) {
                    BlockState next = Block.updateFromNeighbourShapes(state, level, pos.immutable());
                    if (next != state) fact(dim, pos, "would change", state, next);
                }
                if ((t & FALLS) != 0 && FallingBlock.isFree(level.getBlockState(pos.below()))) fact(dim, pos, "falls down", state, null);
            }
        }
        for (BlockEntity e : chunk.getBlockEntities().values()) thing(level, dim, e);
        for (Entity e : level.getEntities((Entity) null, new AABB(x0, low, z0, x0 + 16, high, z0 + 16), e -> true)) if (chunk.getPos().equals(e.chunkPosition())) creature(level, dim, e);
        var page = Witness.take(level.dimension(), chunk.getPos());
        pack.submit(() -> {
            try {
                Paper.blob("chunks", dim + "\t" + chunk.getPos().x() + "\t" + chunk.getPos().z() + "\t" + low + "\t" + (high - low) + "\t" + page.n, ids.length * 3 + biomes.length * 2 + page.n * 20, out -> {
                    for (short id : ids) out.putShort(id);
                    out.put(light);
                    for (short b : biomes) out.putShort(b);
                    for (int[] row : List.of(page.pos, page.who, page.run, page.order)) for (int i = 0; i < page.n; i++) out.putInt(row[i]);
                    for (short[] row : List.of(page.before, page.after)) for (int i = 0; i < page.n; i++) out.putShort(row[i]);
                });
            } catch (Throwable t) { WorldLab.LOG.error("[lab] chunk {} was not written", chunk.getPos(), t); }
        });
    }

    private static String name(Holder<Biome> b) { return b.unwrapKey().map(k -> k.identifier().toString()).orElse("?"); }

    private static void fact(String dim, BlockPos p, String what, BlockState is, BlockState next) {
        Paper.line("facts.tsv", dim + "\t" + p.getX() + "\t" + p.getY() + "\t" + p.getZ() + "\t" + what + "\t" + BlockStateParser.serialize(is) + "\t" + (next == null ? "" : BlockStateParser.serialize(next)));
    }

    private static void thing(ServerLevel level, String dim, BlockEntity e) {
        var o = new JsonObject();
        BlockPos p = e.getBlockPos();
        o.addProperty("id", BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(e.getType()).toString());
        o.addProperty("dim", dim);
        o.add("at", WorldLab.numbers(p.getX(), p.getY(), p.getZ()));
        if (e instanceof RandomizableContainer c && c.getLootTable() != null) {
            o.addProperty("loot", c.getLootTable().identifier().toString());
            if (level.getServer().reloadableRegistries().getLootTable(c.getLootTable()) == LootTable.EMPTY) o.addProperty("missing", true);
        } else if (e instanceof BaseContainerBlockEntity c) {
            int n = 0;
            for (int i = 0; i < c.getContainerSize(); i++) if (!c.getItem(i).isEmpty()) n++;
            o.addProperty("items", n);
        }
        if (e.getBlockState().getBlock() instanceof ChestBlock && ChestBlock.isChestBlockedAt(level, p)) o.addProperty("blocked", true);
        if (e instanceof SignBlockEntity sign) {
            var text = new JsonArray();
            for (var slot : SignTextSlot.values()) for (var line : sign.getText(slot).getMessages(false)) if (!line.getString().isBlank()) text.add(line.getString());
            o.add("text", text);
        }
        if (e instanceof LecternBlockEntity desk) o.addProperty("book", desk.getBook().isEmpty() ? "" : desk.getBook().getHoverName().getString());
        Paper.line("things.jsonl", o.toString());
    }

    private static void creature(ServerLevel level, String dim, Entity e) {
        var o = new JsonObject();
        o.addProperty("id", BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString());
        o.addProperty("dim", dim);
        var at = new JsonArray();
        for (double v : new double[]{e.getX(), e.getY(), e.getZ()}) at.add(Math.round(v * 100) / 100.0);
        o.add("at", at);
        o.addProperty("yaw", Math.round(e.getYRot()));
        o.add("size", WorldLab.numbers(Math.round(e.getBbWidth() * 16), Math.round(e.getBbHeight() * 16)));
        if (e instanceof BlockAttachedEntity h) { if (!h.survives()) o.addProperty("falls", true); }
        else if (!level.noCollision(e, e.getBoundingBox().deflate(0.05))) o.addProperty("stuck", true);
        if (e.hasCustomName()) o.addProperty("name", e.getCustomName().getString());
        Paper.line("creatures.jsonl", o.toString());
    }

    /** At the very end: what every kind of block that turned up is like. */
    static void states() {
        int i = 0;
        for (BlockState s : Witness.STATES.all()) {
            var o = new JsonObject();
            o.addProperty("i", i++);
            o.addProperty("s", BlockStateParser.serialize(s));
            var full = new JsonObject();
            for (var p : s.getProperties()) full.addProperty(p.getName(), value(s, p));
            if (!full.isEmpty()) o.add("p", full);
            int t = touchy(s.getBlock());
            var flags = new StringBuilder();
            if (s.isAir()) flags.append('a');
            if (s.getFluidState().is(FluidTags.LAVA)) flags.append('L');
            else if (!s.getFluidState().isEmpty()) flags.append(s.getFluidState().isSource() ? 'W' : 'w');
            if (s.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) flags.append('F');
            if (s.canBeReplaced()) flags.append('r');
            if (s.is(BlockTags.CLIMBABLE)) flags.append('c');
            if (s.is(BlockTags.LEAVES)) flags.append('v');
            if (s.is(BlockTags.LOGS)) flags.append('l');
            if (s.is(BlockTags.DOORS) || s.is(BlockTags.FENCE_GATES) || s.is(BlockTags.TRAPDOORS)) flags.append('d');
            if (s.canOcclude()) flags.append('o');
            if (s.isRedstoneConductor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) flags.append('q');
            if (s.hasBlockEntity()) flags.append('e');
            if ((t & NEEDS) != 0) flags.append('n');
            if ((t & FALLS) != 0) flags.append('g');
            o.addProperty("f", flags.toString());
            if (s.getLightEmission() > 0) o.addProperty("l", s.getLightEmission());
            int sturdy = 0;
            for (Direction d : Direction.values()) if (s.isFaceSturdy(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, d)) sturdy |= 1 << d.ordinal();
            o.addProperty("t", sturdy);
            o.add("c", boxes(s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, CollisionContext.empty()).toAabbs()));
            if (s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty()) o.add("h", boxes(s.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).toAabbs()));
            Paper.line("states.jsonl", o.toString());
        }
        for (String b : BIOMES.all()) Paper.line("biomes.txt", b);
        for (String b : Sketch.SPECS.all()) Paper.line("specs.txt", b);
    }

    private static <T extends Comparable<T>> String value(BlockState s, net.minecraft.world.level.block.state.properties.Property<T> p) { return p.getName(s.getValue(p)); }

    private static JsonArray boxes(List<AABB> all) {
        var a = new JsonArray();
        for (AABB b : all) for (double v : new double[]{b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ}) a.add(Math.round(v * 16 * 100) / 100.0);
        return a;
    }

    private Facts() {}
}
