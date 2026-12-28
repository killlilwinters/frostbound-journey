package dev.frostbound.wild.bellflower;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.frostbound.entity.client.GeoRenderers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.common.NeoForge;
import org.jspecify.annotations.Nullable;

/** How they are drawn. Only ever loaded on a client. */
public final class BellflowerLooks {
    private static final DataTicket<Boolean> BEE_BUSY = DataTicket.create("frostbound_muff_bee_busy", Boolean.class), DANCE_BUSY = DataTicket.create("frostbound_last_dance_busy", Boolean.class);

    private BellflowerLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(BellflowerLife.MUFF_BEE, BeeRenderer::new);
        renderers.registerRenderer(BellflowerLife.FROSTBELL_STALK, StalkRenderer::new);
        renderers.registerRenderer(BellflowerLife.LAST_DANCE, DanceRenderer::new);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> LastDance.whirl = Minecraft.getInstance().options.screenEffectScale().get() <= 0 ? 0 : 1);     // not for those who have turned off such things
    }

    /** It does not walk. It flies, two hands above the snow, and one sees what that costs. */
    private static final class BeeRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<MuffBee, R> {
        BeeRenderer(EntityRendererProvider.Context context) { super(context, BellflowerLife.MUFF_BEE.get(), Gait.NONE, 0.4F, false, false); }

        @Override
        public void addRenderData(MuffBee bee, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(bee, related, state, partialTick);
            state.addGeckolibData(BEE_BUSY, bee.acts().busy());
        }

        /** One sees the snow through its wings. */
        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            if (Boolean.TRUE.equals(state.getGeckolibData(BEE_BUSY))) return;
            super.adjustModelBonesForRender(pass, bones);
            float goes = Math.min(1, state.walkAnimationSpeed * 2.2F), age = state.ageInTicks, beat = Mth.sin(age * 2.3F);
            bones.ifPresent("root", b -> b.setTranslateY(b.getTranslateY() + goes * (4.5F + 1.6F * Mth.sin(age * 0.33F) + 0.4F * beat)));
            GeoRenderers.turn(bones, "body", 0.14F * goes, 0, Mth.sin(age * 0.21F) * 0.12F * goes);
            GeoRenderers.turn(bones, "wing_r", 0, 0, (0.35F + 0.75F * beat) * goes);
            GeoRenderers.turn(bones, "wing_l", 0, 0, -(0.35F + 0.75F * beat) * goes);
            for (int k = 0; k < 6; k++) {                                                                                // it paddles, one leg after another, as if that were a help
                float paddles = Mth.sin(age * 0.7F + k / 2 * 1.3F + (k % 2) * Mth.PI);
                GeoRenderers.turn(bones, "leg_" + "fmh".charAt(k / 2) + "rl".charAt(k % 2), (0.3F + 0.42F * paddles) * goes, 0, 0);
            }
        }
    }

    /** The picture of the flower itself, drawn as the game draws it, only that its stalk is not straight. */
    private static final class StalkRenderer extends EntityRenderer<FrostbellStalk, StalkRenderer.State> {
        private static final class State extends EntityRenderState {
            float bend, yaw;
            @Nullable Identifier picture;
        }

        /** Half the width of the two crossed pictures of a plant, in blocks. */
        private static final double HALF = 0.45 * Math.sqrt(2);
        private static final int PIECES = 8;

        StalkRenderer(EntityRendererProvider.Context context) { super(context); }

        @Override public State createRenderState() { return new State(); }

        @Override protected AABB getBoundingBoxForCulling(FrostbellStalk stalk, float partialTick) { return super.getBoundingBoxForCulling(stalk, partialTick).inflate(1); }

        @Override
        public void extractRenderState(FrostbellStalk stalk, State state, float partialTick) {
            super.extractRenderState(stalk, state, partialTick);
            state.bend = Mth.lerp(partialTick, stalk.before, stalk.bend);
            state.yaw = stalk.getYRot();
            Identifier id = BuiltInRegistries.BLOCK.getKey(stalk.flower().getBlock());
            state.picture = stalk.flower().isAir() ? null : Identifier.fromNamespaceAndPath(id.getNamespace(), "textures/block/" + id.getPath() + ".png");
        }

        @Override
        public void submit(State state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
            super.submit(state, pose, nodes, camera);
            if (state.picture == null) return;
            Vec3 way = Vec3.directionFromRotation(0, state.yaw), side = new Vec3(-way.z, 0, way.x);
            double over = FrostbellStalk.OVER * state.bend / FrostbellStalk.LONG;
            nodes.submitCustomGeometry(pose, RenderTypes.entityCutout(state.picture), (at, out) -> {
                for (int turn = -1; turn <= 1; turn += 2) {
                    Vec3 a = Vec3.ZERO, across = side.add(way.scale(turn)).normalize().scale(HALF);
                    for (int k = 0; k < PIECES; k++) {
                        double from = k / (double) PIECES, to = (k + 1) / (double) PIECES;
                        Vec3 b = place(way, over, to), next = across(way, side, over * to, turn);
                        float v = (float) (1 - from), w = (float) (1 - to);
                        corner(at, out, a.subtract(across), 0, v, state.lightCoords);
                        corner(at, out, a.add(across), 1, v, state.lightCoords);
                        corner(at, out, b.add(next), 1, w, state.lightCoords);
                        corner(at, out, b.subtract(next), 0, w, state.lightCoords);
                        a = b;
                        across = next;
                    }
                }
            });
        }

        /** A point on the middle line of the stalk, so far up it. */
        private static Vec3 place(Vec3 way, double over, double up) {
            double a = over * up;
            return Math.abs(over) < 1.0E-3 ? new Vec3(0, up, 0) : way.scale((1 - Math.cos(a)) / over).add(0, Math.sin(a) / over, 0);
        }

        /** Both pictures lean over with the stalk. */
        private static Vec3 across(Vec3 way, Vec3 side, double lean, int turn) {
            return side.add(way.scale(turn * Math.cos(lean))).add(0, -turn * Math.sin(lean), 0).normalize().scale(HALF);
        }

        private static void corner(PoseStack.Pose at, VertexConsumer out, Vec3 p, float u, float v, int light) {
            out.addVertex(at, (float) p.x, (float) p.y, (float) p.z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(at, 0, 1, 0);
        }
    }

    /** It takes small, even steps under a coat that does not move, and rises a little on every second and third one. */
    private static final class DanceRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<LastDance, R> {
        DanceRenderer(EntityRendererProvider.Context context) { super(context, BellflowerLife.LAST_DANCE.get(), Gait.NONE, 0.45F, false, false); }

        @Override
        public void addRenderData(LastDance dance, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(dance, related, state, partialTick);
            state.addGeckolibData(DANCE_BUSY, dance.acts().still());
        }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            if (Boolean.TRUE.equals(state.getGeckolibData(DANCE_BUSY))) return;
            super.adjustModelBonesForRender(pass, bones);
            float goes = Math.min(1, state.walkAnimationSpeed * 1.5F), pos = state.walkAnimationPos * 0.9F, leg = Mth.cos(pos) * 0.55F * goes;
            GeoRenderers.turn(bones, "leg_r", leg, 0, 0);
            GeoRenderers.turn(bones, "leg_l", -leg, 0, 0);
            GeoRenderers.turn(bones, "tail_r", 0.16F * goes + Math.max(0, leg) * 0.8F, 0, 0);
            GeoRenderers.turn(bones, "tail_l", 0.16F * goes + Math.max(0, -leg) * 0.8F, 0, 0);
            GeoRenderers.turn(bones, "body", 0, leg * 0.12F, 0);
            bones.ifPresent("body", b -> b.setTranslateY(b.getTranslateY() + (0.5F - 0.5F * Mth.cos(pos * 2)) * 0.8F * goes));
        }
    }
}
