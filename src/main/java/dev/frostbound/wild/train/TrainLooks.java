package dev.frostbound.wild.train;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.frostbound.Frostbound;
import dev.frostbound.entity.client.GeoRenderers;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import org.jspecify.annotations.Nullable;

/** How they are drawn. Only ever loaded on a client. */
public final class TrainLooks {
    private TrainLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(TrainLife.KEG_DOG, DogRenderer::new);
        renderers.registerRenderer(TrainLife.THE_SWITCHMAN, ManRenderer::new);
        renderers.registerRenderer(TrainLife.SWITCH_LEVER, LeverRenderer::new);
        renderers.registerRenderer(TrainLife.ICE_TRACK, TrackRenderer::new);
        renderers.registerRenderer(TrainLife.PALE_ENGINE, context -> new PaleRenderer<>(context, TrainLife.PALE_ENGINE.get(), true));
        renderers.registerRenderer(TrainLife.PALE_WAGON, context -> new PaleRenderer<>(context, TrainLife.PALE_WAGON.get(), false));
    }

    private static final class DogRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<KegDog, R> {
        private static final DataTicket<Boolean> BUSY = DataTicket.create("frostbound_keg_dog_busy", Boolean.class);

        DogRenderer(EntityRendererProvider.Context context) { super(context, TrainLife.KEG_DOG.get(), Gait.NONE, 0.6F, false, true); }

        @Override
        public void addRenderData(KegDog dog, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(dog, related, state, partialTick);
            state.addGeckolibData(BUSY, dog.acts().still());
        }

        @Override
        public void extractRenderState(KegDog dog, R state, float partialTick) {
            super.extractRenderState(dog, state, partialTick);
            if (dog.acts().still()) state.xRot = state.yRot = state.walkAnimationSpeed = 0;
        }

        /**
         * A dog has four legs and puts them down one after the other: hind, fore, hind, fore. When it hurries the two that stand crosswise come down together. A paw is on the ground longer than it is in the air, and in the
         * air it is lifted. The shoulders roll, the head nods, the keg swings behind all of it.
         */
        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            GeoRenderers.show(bones, "keg", !state.isBaby);
            if (Boolean.TRUE.equals(state.getGeckolibData(BUSY))) return;
            float pos = state.walkAnimationPos * 1.1F, speed = Math.min(1, state.walkAnimationSpeed), much = Math.min(1, speed * 2.2F), trot = Math.max(0, speed - 0.75F) * 4;
            leg(bones, "leg_hl", pos, much, trot);
            leg(bones, "leg_fl", pos - (1 + trot) * Mth.HALF_PI, much, trot);
            leg(bones, "leg_hr", pos - Mth.PI, much, trot);
            leg(bones, "leg_fr", pos - (3 + trot) * Mth.HALF_PI, much, trot);
            float twice = Mth.cos(pos * 2 - 0.6F) * much, once = Mth.sin(pos) * much;
            lift(bones, "body", twice * (0.4F + trot * 0.5F));
            GeoRenderers.turn(bones, "body", twice * 0.025F, once * 0.03F, once * 0.045F);
            GeoRenderers.turn(bones, "neck", Mth.cos(pos * 2 - 1.4F) * 0.07F * much, once * -0.03F, once * -0.045F);
            GeoRenderers.turn(bones, "keg", Mth.cos(pos * 2 - 1.9F) * 0.16F * much, 0, Mth.sin(pos - 0.7F) * 0.24F * much);
            GeoRenderers.turn(bones, "tail", twice * 0.08F, Mth.sin(pos - 0.5F) * 0.22F * much, 0);
            GeoRenderers.turn(bones, "ear_r", 0, 0, (0.5F + 0.5F * Mth.cos(pos * 2 - 2.2F)) * 0.22F * much);
            GeoRenderers.turn(bones, "ear_l", 0, 0, (0.5F + 0.5F * Mth.cos(pos * 2 - 2.2F)) * -0.22F * much);
        }

        /** Down in front, slowly back under it, and quickly forward again through the air. */
        private static void leg(BoneSnapshots bones, String leg, float pos, float much, float trot) {
            float step = pos - 0.3F + 0.3F * Mth.cos(pos);
            GeoRenderers.turn(bones, leg, Mth.cos(step) * -(0.52F + trot * 0.2F) * much, 0, 0);
            lift(bones, leg, Math.max(0, -Mth.sin(step)) * 1.7F * much);
        }

        private static void lift(BoneSnapshots bones, String bone, float much) {
            bones.ifPresent(bone, b -> b.setTranslateY(b.getTranslateY() + much));
        }
    }

    private static final class ManRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<TheSwitchman, R> {
        private static final DataTicket<Boolean> ARMED = DataTicket.create("frostbound_switchman_armed", Boolean.class), STILL = DataTicket.create("frostbound_switchman_still", Boolean.class);

        ManRenderer(EntityRendererProvider.Context context) { super(context, TrainLife.THE_SWITCHMAN.get(), Gait.NONE, 0.5F, true, false); }

        @Override
        public void addRenderData(TheSwitchman man, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(man, related, state, partialTick);
            state.addGeckolibData(ARMED, man.armed());
            state.addGeckolibData(STILL, man.acts().still());
        }

        /** The staff goes along with him, step by step; the lantern swings. */
        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            if (Boolean.FALSE.equals(state.getGeckolibData(ARMED))) GeoRenderers.show(bones, "stand", false);
            if (Boolean.TRUE.equals(state.getGeckolibData(STILL))) return;
            float pos = state.walkAnimationPos * 0.6662F, speed = Math.min(1, state.walkAnimationSpeed), swing = Mth.cos(pos) * speed;
            GeoRenderers.turn(bones, "leg_r", swing * 1.1F, 0, 0);
            GeoRenderers.turn(bones, "leg_l", -swing * 1.1F, 0, 0);
            GeoRenderers.turn(bones, "arm_r", -swing * 0.35F, 0, 0);
            GeoRenderers.turn(bones, "stand", swing * 0.35F, 0, 0);
            GeoRenderers.turn(bones, "arm_l", swing * 0.5F, 0, 0);
            GeoRenderers.turn(bones, "lantern", -swing * 0.8F, 0, Mth.sin(pos) * 0.2F * speed);
            GeoRenderers.turn(bones, "skirt", 0.12F * speed, 0, 0);
        }
    }

    private static final class LeverRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<SwitchLever, R> {
        LeverRenderer(EntityRendererProvider.Context context) {
            super(context, TrainLife.SWITCH_LEVER.get());
            shadowRadius = 0.2F;
        }

        @Override protected float calculateYRot(SwitchLever lever, float yHeadRot, float partialTick) { return lever.getYRot(partialTick); }
    }

    /** One sees through it, and its lamps shine by themselves. */
    private static final class PaleRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<PaleTrain, R> {
        private static final DataTicket<Float> THERE = DataTicket.create("frostbound_pale_train_there", Float.class), SLOPE = DataTicket.create("frostbound_pale_train_slope", Float.class),
            ROLLED = DataTicket.create("frostbound_pale_train_rolled", Float.class);
        private static final String[] WHEELS = {"wheel_r0", "wheel_l0", "wheel_r1", "wheel_l1", "wheel_r2", "wheel_l2"};
        private final float radius;

        PaleRenderer(EntityRendererProvider.Context context, EntityType<? extends PaleTrain> type, boolean lamps) {
            super(context, type);
            radius = lamps ? 0.25F : 0.1875F;
            if (lamps) withRenderLayer(new AutoGlowingGeoLayer<>(this));
        }

        @Override protected float calculateYRot(PaleTrain train, float yHeadRot, float partialTick) { return train.getYRot(partialTick); }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return RenderTypes.entityTranslucent(texture); }

        @Override public int getRenderColor(PaleTrain train, @Nullable Void related, float partialTick) { return ARGB.color((int) (255 * train.there()), 255, 255, 255); }

        @Override
        public void addRenderData(PaleTrain train, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(train, related, state, partialTick);
            state.addGeckolibData(SLOPE, train.getXRot(partialTick));
            state.addGeckolibData(ROLLED, train.rolled(partialTick));
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            Float slope = pass.renderState().getGeckolibData(SLOPE);
            if (slope != null) GeoRenderers.turn(bones, "root", -slope * Mth.DEG_TO_RAD, 0, 0);
            Float rolled = pass.renderState().getGeckolibData(ROLLED);
            if (rolled == null) return;
            float turn = rolled / radius % Mth.TWO_PI;                                                              // as far as it has come, and not a hair farther
            for (String wheel : WHEELS) GeoRenderers.turn(bones, wheel, turn, 0, 0);
            for (String rod : new String[] {"rod_r", "rod_l"}) bones.ifPresent(rod, b -> b.setTranslateY(b.getTranslateY() + 1.5F * Mth.cos(turn) - 1.5F).setTranslateZ(b.getTranslateZ() - 1.5F * Mth.sin(turn)));
        }
    }

    private static final class TrackState extends EntityRenderState {
        final List<IceTrack.Cell> cells = new ArrayList<>();
        final List<Integer> colors = new ArrayList<>();
        Vec3 from = Vec3.ZERO;
    }

    /** Ice on the ground, as rails of the game lie on it. */
    private static final class TrackRenderer extends EntityRenderer<IceTrack, TrackState> {
        private static final Identifier TEXTURE = Frostbound.id("textures/entity/ice_track.png");

        TrackRenderer(EntityRendererProvider.Context context) { super(context); }

        @Override public TrackState createRenderState() { return new TrackState(); }

        @Override protected boolean affectedByCulling(IceTrack track) { return false; }                             // it is much longer than its first block

        /** The branch the train will take is bright, the other one pale. */
        @Override
        public void extractRenderState(IceTrack track, TrackState state, float partialTick) {
            super.extractRenderState(track, state, partialTick);
            state.cells.clear();
            state.colors.clear();
            state.from = track.position();
            int trunk = track.trunk(), alpha = track.melts() ? (int) (255 * Math.max(0, 1 - (track.melting() + partialTick) / 14)) : 255;
            for (int branch : new int[] {track.set() ? IceTrack.OUT : IceTrack.BACK, track.set() ? IceTrack.BACK : IceTrack.OUT}) {
                boolean on = branch == (track.set() ? IceTrack.BACK : IceTrack.OUT);
                List<IceTrack.Cell> way = track.way(branch);
                for (int k = on ? 0 : trunk + 1; k < way.size(); k++) {
                    state.cells.add(way.get(k));
                    state.colors.add(ARGB.color(on ? alpha : alpha * 5 / 9, 255, 255, 255));
                }
            }
        }

        @Override
        public void submit(TrackState state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
            super.submit(state, pose, nodes, camera);
            if (state.cells.isEmpty()) return;
            nodes.submitCustomGeometry(pose, RenderTypes.entityTranslucent(TEXTURE), (at, out) -> {
                for (int k = 0; k < state.cells.size(); k++) draw(at, out, state, state.cells.get(k), state.colors.get(k));
            });
        }

        /** Straight: from the edge one comes in by to the other. Bent: the picture goes round its lower right corner, so it is turned until that is where the curve is. */
        private static void draw(PoseStack.Pose at, VertexConsumer out, TrackState state, IceTrack.Cell cell, int color) {
            Vec3 middle = new Vec3(cell.pos().getX() + 0.5 - state.from.x, 0.05 - state.from.y, cell.pos().getZ() + 0.5 - state.from.z);
            Vec3 ahead = cell.in().getUnitVec3().scale(0.5), right = cell.in().getClockWise().getUnitVec3().scale(0.5);
            boolean bends = cell.bends(), mirror = bends && cell.out() == cell.in().getCounterClockWise();
            float u0 = bends ? 0.5F : 0, u1 = u0 + 0.5F, left = mirror ? u1 : u0, to = mirror ? u0 : u1;
            vertex(at, out, state, middle.subtract(ahead).subtract(right).add(0, cell.from(), 0), left, 1, color);
            vertex(at, out, state, middle.subtract(ahead).add(right).add(0, cell.from(), 0), to, 1, color);
            vertex(at, out, state, middle.add(ahead).add(right).add(0, cell.to(), 0), to, 0, color);
            vertex(at, out, state, middle.add(ahead).subtract(right).add(0, cell.to(), 0), left, 0, color);
        }

        private static void vertex(PoseStack.Pose at, VertexConsumer out, TrackState state, Vec3 p, float u, float v, int color) {
            out.addVertex(at, (float) p.x, (float) p.y, (float) p.z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(state.lightCoords).setNormal(at, 0, 1, 0);
        }
    }
}
