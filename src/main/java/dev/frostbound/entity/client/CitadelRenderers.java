package dev.frostbound.entity.client;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.frostbound.Frostbound;
import dev.frostbound.citadel.CitadelModule;
import dev.frostbound.citadel.FrostKing;
import dev.frostbound.citadel.FrostNova;
import dev.frostbound.citadel.IceFissure;
import dev.frostbound.citadel.PermafrostPylon;
import dev.frostbound.citadel.WorkshopElf;
import dev.frostbound.entity.client.GeoRenderers.Walker;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import org.jspecify.annotations.Nullable;

/** What the Great Hall looks like in motion: the Frost King and his ice, Santa and his elves, the scepter's stars. */
final class CitadelRenderers {
    private static final DataTicket<Integer> COAT = DataTicket.create("frostbound_coat", Integer.class);
    private static final DataTicket<Boolean> SHIELDED = DataTicket.create("frostbound_shielded", Boolean.class);
    private static final DataTicket<Vec3> FEEDS = DataTicket.create("frostbound_feeds", Vec3.class);
    private static final Identifier BLUE_ICE = Identifier.withDefaultNamespace("textures/block/blue_ice.png");
    private static final Identifier ICE = Identifier.withDefaultNamespace("textures/block/ice.png");
    private static final Identifier BEAM = Frostbound.id("textures/entity/frost_beam.png");

    static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(CitadelModule.FROST_KING, c -> new KingRenderer<>(c, CitadelModule.FROST_KING.get()));
        renderers.registerRenderer(CitadelModule.SANTA, c -> new Walker<>(c, CitadelModule.SANTA.get(), Walker.Gait.BIPED, 0.5F, false, false));
        renderers.registerRenderer(CitadelModule.ELF, c -> new ElfRenderer<>(c, CitadelModule.ELF.get()));
        renderers.registerRenderer(CitadelModule.PYLON, c -> new PylonRenderer<>(c, CitadelModule.PYLON.get()));
        renderers.registerRenderer(CitadelModule.ICE_FISSURE, c -> new FissureRenderer<>(c, CitadelModule.ICE_FISSURE.get()));
        renderers.registerRenderer(CitadelModule.FROST_NOVA, NovaRenderer::new);
        renderers.registerRenderer(CitadelModule.SOLSTICE_STAR, c -> new ThrownItemRenderer<>(c, 0.9F, true));
    }

    private CitadelRenderers() {}

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, int colour, int light, float x, float y, float z, float u, float v, float ny) {
        buffer.addVertex(pose, x, y, z).setColor(colour).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0.0F, ny, 0.0F);
    }

    // ---------------------------------------------------------------------------------------------------------- the king
    /** He does not topple when he dies: he bursts. While the pylons stand, splinters of ice circle him. */
    private static final class KingRenderer<R extends LivingEntityRenderState & GeoRenderState> extends Walker<FrostKing, R> {
        private static final int SHARDS = 11, LIGHT = LightCoordsUtil.pack(13, 0);

        KingRenderer(EntityRendererProvider.Context context, EntityType<? extends FrostKing> type) {
            super(context, type, Gait.HEAVY, 1.1F, true, false);
        }

        @Override
        public void addRenderData(FrostKing king, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(king, related, state, partialTick);
            state.addGeckolibData(SHIELDED, king.mood() == FrostKing.Mood.SHIELDED && king.isAlive());
        }

        @Override protected float getDeathMaxRotation(GeoRenderState state) { return 0.0F; }

        @Override
        public void submit(R state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
            super.submit(state, pose, nodes, camera);
            if (!Boolean.TRUE.equals(state.getGeckolibData(SHIELDED))) return;
            float turn = state.ageInTicks * 1.3F;
            for (int i = 0; i < SHARDS; i++) {
                float jitter = Mth.frac(Mth.sin(i * 12.9898F) * 43758.547F);
                pose.pushPose();
                pose.rotateDegrees(Axis.YP, turn + (i + jitter * 0.5F) * 360.0F / SHARDS);
                pose.translate(0.0F, 0.1F + 0.15F * Mth.sin(state.ageInTicks * 0.06F + i * 1.7F), 1.75F + 0.35F * (i % 2));
                pose.rotateDegrees(Axis.XP, 6.0F + 10.0F * jitter);
                pose.rotateDegrees(Axis.ZP, (jitter - 0.5F) * 16.0F);
                float high = 2.5F + 1.9F * jitter;
                nodes.submitCustomGeometry(pose, RenderTypes.entityTranslucent(ICE), (at, buffer) -> shard(at, buffer, 0.34F + 0.16F * (1.0F - jitter), high));
                pose.popPose();
            }
        }

        /** A long splinter of clear ice: four sides and a point. */
        private static void shard(PoseStack.Pose at, VertexConsumer out, float w, float h) {
            float[][] foot = {{-w * 0.6F, -0.1F}, {w * 0.6F, -0.1F}, {w * 0.6F, 0.1F}, {-w * 0.6F, 0.1F}}, waist = {{-w, -0.17F}, {w, -0.17F}, {w, 0.17F}, {-w, 0.17F}};
            float shoulder = h * 0.62F;
            for (int c = 0; c < 4; c++) {
                int d = (c + 1) % 4, colour = c % 2 == 0 ? 0xB4FFFFFF : 0xB4C8D4E4;
                float u = c % 2 == 0 ? w * 2.0F : 0.34F;
                vertex(at, out, colour, LIGHT, foot[c][0], 0, foot[c][1], 0, 1, 1);
                vertex(at, out, colour, LIGHT, foot[d][0], 0, foot[d][1], u, 1, 1);
                vertex(at, out, colour, LIGHT, waist[d][0], shoulder, waist[d][1], u, 0, 1);
                vertex(at, out, colour, LIGHT, waist[c][0], shoulder, waist[c][1], 0, 0, 1);
                vertex(at, out, colour, LIGHT, waist[c][0], shoulder, waist[c][1], 0, 1, 1);
                vertex(at, out, colour, LIGHT, waist[d][0], shoulder, waist[d][1], u, 1, 1);
                vertex(at, out, colour, LIGHT, 0, h, 0, u / 2, 0, 1);
                vertex(at, out, colour, LIGHT, 0, h, 0, u / 2, 0, 1);
            }
        }
    }

    // ----------------------------------------------------------------------------------------------------------- the ice
    /** A shard that turns in the air and sends its cold to the king in a thin beam. */
    private static final class PylonRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoEntityRenderer<PermafrostPylon, R> {
        private static final float HEART = 1.3F;

        PylonRenderer(EntityRendererProvider.Context context, EntityType<? extends PermafrostPylon> type) {
            super(context, type);
            shadowRadius = 0.6F;
            withRenderLayer(new AutoGlowingGeoLayer<>(this));
        }

        @Override
        public void addRenderData(PermafrostPylon pylon, @Nullable Void related, R state, float partialTick) {
            Vec3 king = pylon.feeds();
            if (king != null) state.addGeckolibData(FEEDS, king.subtract(pylon.getPosition(partialTick)).subtract(0.0, HEART, 0.0));
        }

        /** The beam is still there when the pylon itself is behind you. */
        @Override protected boolean affectedByCulling(PermafrostPylon pylon) { return false; }
        @Override protected float getDeathMaxRotation(GeoRenderState state) { return 0.0F; }

        @Override
        public void submit(R state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
            super.submit(state, pose, nodes, camera);
            Vec3 to = state.getGeckolibData(FEEDS);
            if (to == null) return;
            pose.pushPose();
            pose.translate(0.0F, HEART, 0.0F);
            beam(pose, nodes, to, state.ageInTicks, 0.07F, 0.2F);
            pose.popPose();
        }
    }

    /** A shaft of cold light from here to there: a hard core and a soft coat, both running. */
    static void beam(PoseStack pose, SubmitNodeCollector nodes, Vec3 to, float time, float core, float coat) {
        float length = (float) to.length(), flow = -time * 0.06F;
        pose.pushPose();
        pose.rotate(Axis.YP, (float) Math.atan2(to.x, to.z));
        pose.rotate(Axis.XP, (float) Math.acos(Math.clamp(to.y / length, -1.0, 1.0)));
        pose.rotateDegrees(Axis.YP, time * 4.0F);
        nodes.submitCustomGeometry(pose, RenderTypes.beaconBeam(BEAM, false), (at, out) -> shaft(at, out, 0xFFFFFFFF, core, length, flow));
        nodes.submitCustomGeometry(pose, RenderTypes.beaconBeam(BEAM, true), (at, out) -> shaft(at, out, 0x48FFFFFF, coat, length, flow * 0.6F));
        pose.popPose();
    }

    private static void shaft(PoseStack.Pose at, VertexConsumer out, int colour, float r, float length, float flow) {
        float[][] corners = {{-r, -r}, {-r, r}, {r, r}, {r, -r}};
        for (int i = 0; i < 4; i++) {
            float[] a = corners[i], b = corners[(i + 1) % 4];
            vertex(at, out, colour, LightCoordsUtil.FULL_BRIGHT, a[0], length, a[1], 1, length * 0.5F + flow, 1);
            vertex(at, out, colour, LightCoordsUtil.FULL_BRIGHT, a[0], 0, a[1], 1, flow, 1);
            vertex(at, out, colour, LightCoordsUtil.FULL_BRIGHT, b[0], 0, b[1], 0, flow, 1);
            vertex(at, out, colour, LightCoordsUtil.FULL_BRIGHT, b[0], length, b[1], 0, length * 0.5F + flow, 1);
        }
    }

    private static final class FissureRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<IceFissure, R> {
        FissureRenderer(EntityRendererProvider.Context context, EntityType<? extends IceFissure> type) {
            super(context, type);
            withRenderLayer(new AutoGlowingGeoLayer<>(this));
        }
    }

    private static final class NovaState extends EntityRenderState {
        float radius, strength;
    }

    /** A ring of ice teeth, leaning outward, that thaws away as it runs out of breath. */
    private static final class NovaRenderer extends EntityRenderer<FrostNova, NovaState> {
        private static final int TEETH = 128;

        NovaRenderer(EntityRendererProvider.Context context) { super(context); }

        @Override public NovaState createRenderState() { return new NovaState(); }
        @Override protected boolean affectedByCulling(FrostNova nova) { return false; }
        @Override protected int getBlockLightLevel(FrostNova nova, BlockPos pos) { return Math.max(12, super.getBlockLightLevel(nova, pos)); }

        @Override
        public void extractRenderState(FrostNova nova, NovaState state, float partialTick) {
            super.extractRenderState(nova, state, partialTick);
            state.radius = (float) nova.radius(partialTick);
            state.strength = nova.strength(partialTick);
        }

        @Override
        public void submit(NovaState state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
            float radius = state.radius;
            int step = radius < 5.0F ? 4 : radius < 11.0F ? 2 : 1;
            float gap = Mth.TWO_PI * radius * step / TEETH;
            nodes.submitCustomGeometry(pose, RenderTypes.entityCutout(BLUE_ICE), (at, out) -> {
                for (int i = 0; i < TEETH; i += step) tooth(at, out, state, i, gap);
            });
            super.submit(state, pose, nodes, camera);
        }

        private static void tooth(PoseStack.Pose at, VertexConsumer out, NovaState state, int i, float gap) {
            float jitter = Mth.frac(Mth.sin(i * 12.9898F) * 43758.547F);
            float angle = Mth.TWO_PI * i / TEETH, cos = Mth.cos(angle), sin = Mth.sin(angle);
            float r = state.radius + (jitter - 0.5F) * 0.35F, high = (0.55F + 0.55F * jitter) * state.strength, half = gap * 0.46F, deep = 0.26F;
            float[][] foot = new float[4][];
            float[][] corners = {{-half, -deep}, {half, -deep}, {half, deep}, {-half, deep}};
            for (int c = 0; c < 4; c++) foot[c] = new float[]{cos * (r + corners[c][1]) - sin * corners[c][0], sin * (r + corners[c][1]) + cos * corners[c][0]};
            float tipX = cos * (r + 0.32F * high) - sin * (jitter - 0.5F) * half, tipZ = sin * (r + 0.32F * high) + cos * (jitter - 0.5F) * half;
            for (int c = 0; c < 4; c++) {
                float[] a = foot[c], b = foot[(c + 1) % 4];
                // Shaded like a block: the sides facing in and out are lighter than the flanks.
                int colour = c % 2 == 0 ? 0xFFFFFFFF : 0xFFC4CCD6;
                vertex(at, out, colour, state.lightCoords, a[0], -0.05F, a[1], jitter * 0.4F, 1, 1);
                vertex(at, out, colour, state.lightCoords, b[0], -0.05F, b[1], jitter * 0.4F + 0.6F, 1, 1);
                vertex(at, out, colour, state.lightCoords, tipX, high, tipZ, jitter * 0.4F + 0.3F, 0, 1);
                vertex(at, out, colour, state.lightCoords, tipX, high, tipZ, jitter * 0.4F + 0.3F, 0, 1);
            }
        }
    }

    // ----------------------------------------------------------------------------------------------------------- the elves
    private static final class ElfRenderer<R extends LivingEntityRenderState & GeoRenderState> extends Walker<WorkshopElf, R> {
        private static final Identifier[] COATS = {elf(""), elf("_red"), elf("_blue"), elf("_brown")};

        ElfRenderer(EntityRendererProvider.Context context, EntityType<? extends WorkshopElf> type) {
            super(context, type, Gait.BIPED, 0.3F, false, false);
        }

        private static Identifier elf(String coat) { return Frostbound.id("textures/entity/workshop_elf" + coat + ".png"); }

        @Override
        public void addRenderData(WorkshopElf elf, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(elf, related, state, partialTick);
            state.addGeckolibData(COAT, elf.coat());
        }

        @Override
        public Identifier getTextureLocation(R state) {
            Integer coat = state.getGeckolibData(COAT);
            return COATS[coat == null ? 0 : coat];
        }
    }
}
