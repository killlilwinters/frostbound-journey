package dev.frostbound.wild.sleighbell;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.frostbound.Frostbound;
import dev.frostbound.entity.client.GeoRenderers;
import dev.frostbound.wild.tinsel.Cord;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import org.jspecify.annotations.Nullable;

/** How they are drawn. Only ever loaded on a client. */
public final class SleighBellLooks {
    private static final DataTicket<Boolean> BUSY = DataTicket.create("frostbound_mail_busy", Boolean.class);
    private static final DataTicket<Float> TAUT = DataTicket.create("frostbound_trace_taut", Float.class);
    private static final DataTicket<Vec3> TRACE = DataTicket.create("frostbound_trace_end", Vec3.class);

    private SleighBellLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(SleighBellLife.POSTAL_OWL, OwlRenderer::new);
        renderers.registerRenderer(SleighBellLife.TRACE_HOUND, HoundRenderer::new);
    }

    /** On foot it rocks from one leg to the other, with its hands behind its back so to speak. */
    private static final class OwlRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<PostalOwl, R> {
        OwlRenderer(EntityRendererProvider.Context context) { super(context, SleighBellLife.POSTAL_OWL.get(), Gait.NONE, 0.3F, false, false); }

        @Override
        public void addRenderData(PostalOwl owl, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(owl, related, state, partialTick);
            state.addGeckolibData(BUSY, owl.acts().busy() || !owl.onGround());                                 // and nobody walks in the air
            if (owl.acts().busy()) state.xRot = state.yRot = 0;                                                    // it has eyes for nothing but the letter
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            if (Boolean.TRUE.equals(state.getGeckolibData(BUSY))) return;
            float pos = state.walkAnimationPos * 1.2F, speed = Math.min(1, state.walkAnimationSpeed * 1.5F);
            GeoRenderers.turn(bones, "leg_r", Mth.cos(pos) * 0.8F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_l", -Mth.cos(pos) * 0.8F * speed, 0, 0);
            GeoRenderers.turn(bones, "body", 0, 0, Mth.sin(pos) * 0.12F * speed);
        }
    }

    /** One can see through them, and each of the two draws the half of the rope that begins with it. */
    private static final class HoundRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<TraceHound, R> {
        private static final Identifier LEATHER = Frostbound.id("textures/entity/trace_rope.png");
        /** The ring on the harness: how high it is, and how far from the middle. */
        private static final double RING = 0.64, OUT = 0.24;

        HoundRenderer(EntityRendererProvider.Context context) { super(context, SleighBellLife.TRACE_HOUND.get(), Gait.NONE, 0.35F, false, false); }

        @Override protected AABB getBoundingBoxForCulling(TraceHound hound, float partialTick) { return super.getBoundingBoxForCulling(hound, partialTick).inflate(3.5, 0.5, 3.5); }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        @Override
        public void addRenderData(TraceHound hound, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(hound, related, state, partialTick);
            TraceHound other = hound.partner();
            state.addGeckolibData(TRACE, other == null ? null : other.getPosition(partialTick).subtract(hound.getPosition(partialTick)));
            state.addGeckolibData(TAUT, hound.taut(partialTick));
            if (hound.acts().is(TraceHound.RUN) || hound.acts().is(TraceHound.HALT)) state.walkAnimationSpeed = 0;           // a gallop is an animation of its own, and nobody trots in the middle of it
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            float pos = state.walkAnimationPos * 0.8F, speed = Math.min(1, state.walkAnimationSpeed), legs = Mth.cos(pos) * 1.05F * speed;
            for (String leg : new String[] {"leg_hr", "leg_fl"}) GeoRenderers.turn(bones, leg, legs, 0, 0);
            for (String leg : new String[] {"leg_hl", "leg_fr"}) GeoRenderers.turn(bones, leg, -legs, 0, 0);
            float bob = Math.abs(Mth.sin(pos)) * 0.7F * speed;
            bones.ifPresent("root", b -> b.setTranslateY(b.getTranslateY() + bob));
            for (int k = 0; k < 4; k++) GeoRenderers.turn(bones, new String[] {"shin_hr", "shin_hl", "shin_fl", "shin_fr"}[k], Math.max(0, Mth.sin(pos + (k % 2) * Mth.PI)) * 0.9F * speed, 0, 0);
        }

        @Override
        public void submit(R state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
            super.submit(state, pose, nodes, camera);
            Vec3 other = state.getGeckolibData(TRACE);
            if (state.isInvisible) return;
            double turn = Math.toRadians(state.bodyRot);
            Vec3 side = new Vec3(Math.cos(turn), 0, Math.sin(turn)), back = new Vec3(Math.sin(turn), 0, -Math.cos(turn));
            if (other == null || other.lengthSqr() > 100) {                                                       // the loose end
                Vec3 from = side.scale(OUT).add(0, RING, 0), to = back.scale(1.9).add(side.scale(0.5)).add(0, 0.05, 0);
                Cord.draw(pose, nodes, LEATHER, from, to, 0.16, Vec3.ZERO, 1, 0.045F, false, state.lightCoords);
                return;
            }
            Vec3 from = side.scale(other.dot(side) >= 0 ? OUT : -OUT).add(0, RING, 0), to = other.add(other.multiply(-1, 0, -1).normalize().scale(OUT)).add(0, RING, 0);
            double apart = to.subtract(from).length(), loose = Math.min(RING - 0.03 + Math.abs(other.y) / 2, Cord.sag(TraceHound.ROPE, apart));
            Float taut = state.getGeckolibData(TAUT);
            double sag = Mth.lerp(taut == null ? 0 : taut, loose, 0.06);
            Cord.draw(pose, nodes, LEATHER, from, to, sag, Vec3.ZERO, 0.5F, 0.045F, false, state.lightCoords);
        }
    }
}
