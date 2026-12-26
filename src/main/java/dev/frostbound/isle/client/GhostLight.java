package dev.frostbound.isle.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.frostbound.client.ShaderPacks;
import dev.frostbound.isle.IsleModule;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * The green shine of the ghost ship's timber and sails under a shader pack. A pack lights every block that shines like a torch, or not at all, so the ship would lie there dark.
 * This lays a breath of light of its own over it, which ripples slowly from stem to stern.
 */
public final class GhostLight {
    private static final int TIMBER = 0x38D873, SAIL = 0x2CDE78, WINDOW = 0xA6FFC4, LANTERN = 0xC8FFDA, MIST = 0x2FD98A;
    /** Chunks looked through in a tick. All of them in sight take a few seconds. */
    private static final int A_TICK = 16;

    /** A side of a block that shines. The corners go round against the clock, seen from outside. */
    private record Face(float[] corners, Direction out, int color, int full, float beat) {}

    /** What shines in one chunk, measured from its corner at height 0. {@code middle} is there only where there is much of it. */
    private record Shine(int hash, List<Face> faces, List<Vector3f> lanterns, @Nullable Vector3f middle) {}

    private static final Map<Long, Shine> SHINES = new HashMap<>();
    private static @Nullable ClientLevel seen;
    private static int next;

    private GhostLight() {}

    public static void install(IEventBus bus) {
        bus.addListener((ClientTickEvent.Post event) -> look());
        bus.addListener(GhostLight::draw);
    }

    private static Set<Block> spectral() {
        return Set.of(IsleModule.LOG.get(), IsleModule.PLANKS.get(), IsleModule.STAIRS.get(), IsleModule.SLAB.get(), IsleModule.FENCE.get(), IsleModule.WINDOW.get(), IsleModule.SAIL.get(), IsleModule.LANTERN.get());
    }

    private static void look() {
        var mc = Minecraft.getInstance();
        if (mc.level != seen || !ShaderPacks.on()) {
            SHINES.clear();
            seen = mc.level;
        }
        if (mc.level == null || !ShaderPacks.on()) return;
        int r = mc.options.getEffectiveRenderDistance(), wide = 2 * r + 1;
        BlockPos eye = mc.gameRenderer.mainCamera().blockPosition();
        int cx = eye.getX() >> 4, cz = eye.getZ() >> 4;
        Set<Block> spectral = spectral();
        for (int k = 0; k < A_TICK; k++) {
            next = (next + 1) % (wide * wide);
            int x = cx - r + next % wide, z = cz - r + next / wide;
            LevelChunk chunk = mc.level.getChunkSource().getChunkNow(x, z);
            if (chunk == null) SHINES.remove(ChunkPos.pack(x, z));
            else look(mc.level, chunk, x, z, spectral);
        }
        if (next < A_TICK) SHINES.keySet().removeIf(key -> Math.abs(ChunkPos.getX(key) - cx) > r || Math.abs(ChunkPos.getZ(key) - cz) > r);
    }

    private static void look(ClientLevel level, LevelChunk chunk, int cx, int cz, Set<Block> spectral) {
        List<BlockPos> found = new ArrayList<>();
        int hash = 1;
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            if (sections[i].hasOnlyAir() || !sections[i].maybeHas(s -> spectral.contains(s.getBlock()))) continue;
            int low = level.getSectionYFromSectionIndex(i) << 4;
            for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                BlockState s = sections[i].getBlockState(x, y, z);
                if (!spectral.contains(s.getBlock())) continue;
                BlockPos p = new BlockPos((cx << 4) + x, low + y, (cz << 4) + z);
                found.add(p);
                hash = hash * 31 + p.hashCode() * 7 + System.identityHashCode(s);
            }
        }
        long key = ChunkPos.pack(cx, cz);
        if (found.isEmpty()) {
            SHINES.remove(key);
            return;
        }
        // the sides toward a neighbor that was not there yet are looked at again when it is
        for (Direction d : Direction.Plane.HORIZONTAL) hash = hash * 31 + (level.getChunkSource().getChunkNow(cx + d.getStepX(), cz + d.getStepZ()) == null ? 0 : 1);
        Shine old = SHINES.get(key);
        if (old != null && old.hash == hash) return;
        List<Face> faces = new ArrayList<>();
        List<Vector3f> lanterns = new ArrayList<>();
        Vector3f sum = new Vector3f();
        for (BlockPos p : found) {
            BlockState s = level.getBlockState(p);
            float x = p.getX() - (cx << 4), y = p.getY(), z = p.getZ() - (cz << 4);
            sum.add(x + 0.5F, y + 0.5F, z + 0.5F);
            boolean sail = s.is(IsleModule.SAIL.get()), window = s.is(IsleModule.WINDOW.get()), lantern = s.is(IsleModule.LANTERN.get());
            if (lantern) lanterns.add(new Vector3f(x + 0.5F, y + 0.4F, z + 0.5F));
            int color = sail ? SAIL : window ? WINDOW : lantern ? LANTERN : TIMBER, full = sail ? 60 : window ? 120 : lantern ? 130 : 27;
            float beat = p.getX() * 0.13F + p.getY() * 0.09F + p.getZ() * 0.11F;
            for (AABB box : s.getShape(level, p).toAabbs()) for (Direction d : Direction.values()) {
                if (flush(box, d)) {
                    BlockState beside = level.getBlockState(p.relative(d));
                    if (beside.canOcclude() && beside.isCollisionShapeFullBlock(level, p.relative(d)) || sail && beside.is(IsleModule.SAIL.get()) || !beside.getFluidState().isEmpty()) continue;
                }
                faces.add(new Face(corners(box, d, x, y, z), d, color, full, beat));
            }
        }
        SHINES.put(key, new Shine(hash, faces, lanterns, found.size() < 40 ? null : sum.div(found.size())));
    }

    private static boolean flush(AABB b, Direction d) {
        return switch (d) {
            case UP -> b.maxY > 0.999;
            case DOWN -> b.minY < 0.001;
            case NORTH -> b.minZ < 0.001;
            case SOUTH -> b.maxZ > 0.999;
            case WEST -> b.minX < 0.001;
            case EAST -> b.maxX > 0.999;
        };
    }

    private static float[] corners(AABB b, Direction d, float x, float y, float z) {
        float x0 = x + (float) b.minX, x1 = x + (float) b.maxX, y0 = y + (float) b.minY, y1 = y + (float) b.maxY, z0 = z + (float) b.minZ, z1 = z + (float) b.maxZ;
        return switch (d) {
            case UP -> new float[] {x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0};
            case DOWN -> new float[] {x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1};
            case NORTH -> new float[] {x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0};
            case SOUTH -> new float[] {x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1};
            case WEST -> new float[] {x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1};
            case EAST -> new float[] {x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0};
        };
    }

    private static void draw(SubmitCustomGeometryEvent event) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || SHINES.isEmpty() || !ShaderPacks.on()) return;
        Vec3 eye = event.getLevelRenderState().cameraRenderState.pos;
        float time = (float) ((mc.level.getGameTime() + (double) mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)) * 0.045 % Mth.TWO_PI), night = AuroraBeams.night(mc.level, eye);
        var pose = event.getPoseStack();
        for (var entry : SHINES.entrySet()) {
            Vector3f way = new Vector3f((float) ((ChunkPos.getX(entry.getKey()) << 4) - eye.x), (float) -eye.y, (float) ((ChunkPos.getZ(entry.getKey()) << 4) - eye.z));
            Shine shine = entry.getValue();
            pose.pushPose();
            pose.scale(0.9985F, 0.9985F, 0.9985F);                                  // a hair nearer than the timber it lies on, however far away
            pose.translate(way.x, way.y, way.z);
            event.getSubmitNodeCollector().submitCustomGeometry(pose, AuroraBeams.CURTAIN, (at, out) -> cover(at, out, shine, way, time, night));
            pose.popPose();
            for (Vector3f lantern : shine.lanterns) disc(event, pose, new Vector3f(way).add(lantern), 1.7F, LANTERN, 95 * night);
            if (shine.middle != null) {
                Vector3f to = new Vector3f(way).add(shine.middle);
                disc(event, pose, to, 13, MIST, 34 * night * Math.clamp((to.length() - 14) / 24, 0F, 1F));     // from the deck there is no mist to be seen
            }
        }
    }

    private static void cover(PoseStack.Pose at, VertexConsumer out, Shine shine, Vector3f way, float time, float night) {
        for (Face f : shine.faces) {
            float[] c = f.corners;
            if ((way.x + c[0]) * f.out.getStepX() + (way.y + c[1]) * f.out.getStepY() + (way.z + c[2]) * f.out.getStepZ() >= 0) continue;       // it looks away
            float ripple = 0.74F + 0.26F * Mth.sin(f.beat - time);
            int color = Math.clamp((int) (f.full * ripple * night), 0, 255) << 24 | f.color;
            for (int k = 0; k < 12; k += 3) out.addVertex(at, c[k], c[k + 1], c[k + 2]).setColor(color);
        }
    }

    private static void disc(SubmitCustomGeometryEvent event, PoseStack pose, Vector3f to, float size, int color, float full) {
        if (full < 1) return;
        pose.pushPose();
        pose.translate(to.x, to.y, to.z);
        event.getSubmitNodeCollector().submitCustomGeometry(pose, AuroraBeams.CURTAIN, (at, out) -> AuroraBeams.glow(at, out, new Vector3f(to).negate(), size, color, full));
        pose.popPose();
    }
}
