package dev.frostbound.wild.fjord;

import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import dev.frostbound.entity.client.GeoRenderers;
import dev.frostbound.wild.Act;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.common.NeoForge;
import org.jspecify.annotations.Nullable;

/** How they are drawn. Only ever loaded on a client. */
public final class FjordLooks {
    /** How much of the deck's heel the eye of whoever stands on it goes along with, and with a firm hold. */
    private static final float EYE = 0.34F, STEADY = 0.12F;

    private FjordLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(FjordLife.BOSUN_SEAL, SealRenderer::new);
        renderers.registerRenderer(FjordLife.THE_FIGUREHEAD, FigureheadRenderer::new);
        renderers.registerRenderer(FjordLife.BREAKER, BreakerRenderer::new);
        NeoForge.EVENT_BUS.addListener(FjordLooks::heel);
    }

    /** Where she sings the ice is a deck, and whoever stands on it heels over with it. Less with "Distortion Effects" turned down in the options, and not at all when they are off. */
    private static void heel(ViewportEvent.ComputeCameraAngles event) {
        Minecraft game = Minecraft.getInstance();
        LocalPlayer me = game.player;
        if (me == null || game.level == null || me.isSpectator()) return;
        float much = game.options.screenEffectScale().get().floatValue(), partial = (float) event.getPartialTick(), roll = 0, pitch = 0;
        if (much <= 0) return;
        Vec3 sees = Vec3.directionFromRotation(0, event.getYaw());
        for (Figurehead one : game.level.getEntitiesOfClass(Figurehead.class, me.getBoundingBox().inflate(Figurehead.DECK + 4), f -> f.acts().is(Figurehead.ROLL))) {
            float near = (float) Math.clamp((Figurehead.DECK + 3 - one.distanceTo(me)) / 3, 0, 1), heel = one.heel(partial) * near * (Figurehead.braced(me) ? STEADY : EYE);
            Vec3 ahead = one.ahead();
            roll -= heel * (float) sees.dot(ahead);
            pitch += heel * 0.5F * (float) (sees.x * ahead.z - sees.z * ahead.x);
        }
        if (roll == 0 && pitch == 0) return;
        event.setRoll(event.getRoll() + roll * much);
        event.setPitch(Math.clamp(event.getPitch() + pitch * much, -90, 90));
    }

    /** It heaves itself along, the front first and the rest after it. */
    private static final class SealRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<BosunSeal, R> {
        SealRenderer(EntityRendererProvider.Context context) { super(context, FjordLife.BOSUN_SEAL.get(), Gait.NONE, 0.6F, false, false); }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        /** The float goes up three blocks. */
        @Override protected AABB getBoundingBoxForCulling(BosunSeal seal, float partialTick) { return super.getBoundingBoxForCulling(seal, partialTick).inflate(1, 3, 1); }

        @Override
        public void extractRenderState(BosunSeal seal, R state, float partialTick) {
            super.extractRenderState(seal, state, partialTick);
            Act now = seal.acts().now();
            if (now != null && now != BosunSeal.WATCH && now != BosunSeal.CLAP && now != BosunSeal.CLAP_ONCE) state.xRot = state.yRot = 0;
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            float pos = state.walkAnimationPos * 1.4F, speed = Math.min(1, state.walkAnimationSpeed * 2.5F), heave = Mth.sin(pos) * speed, hump = Math.max(0, Mth.sin(pos - 0.9F)) * speed;
            bones.ifPresent("body", b -> b.setTranslateY(b.getTranslateY() + 1.7F * hump));                       // the belly comes off the ground, and down it flops
            GeoRenderers.turn(bones, "body", 0.1F * Mth.sin(pos - 1.1F) * speed, 0, 0.03F * Mth.sin(pos * 0.5F) * speed);
            GeoRenderers.turn(bones, "chest", -0.3F * heave - 0.05F * speed, 0, 0);
            GeoRenderers.turn(bones, "head", 0.2F * heave, 0, 0);
            GeoRenderers.turn(bones, "rear", 0.24F * Mth.sin(pos - 1.7F) * speed - 0.08F * speed, 0, 0);
            GeoRenderers.turn(bones, "tail", 0.32F * Mth.sin(pos - 2.4F) * speed, 0, 0);
            GeoRenderers.turn(bones, "arm_r", 0.3F * heave, 0.7F * Mth.cos(pos) * speed, 0);
            GeoRenderers.turn(bones, "arm_l", 0.3F * heave, -0.7F * Mth.cos(pos) * speed, 0);
        }
    }

    /** She has no feet. She goes as a ship does. */
    private static final class FigureheadRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<Figurehead, R> {
        FigureheadRenderer(EntityRendererProvider.Context context) { super(context, FjordLife.THE_FIGUREHEAD.get(), Gait.NONE, 0.7F, true, false); }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        @Override protected AABB getBoundingBoxForCulling(Figurehead one, float partialTick) { return super.getBoundingBoxForCulling(one, partialTick).inflate(1.2, 0.6, 1.2); }

        @Override
        public void extractRenderState(Figurehead one, R state, float partialTick) {
            super.extractRenderState(one, state, partialTick);
            if (one.acts().still()) state.xRot = state.yRot = 0;
            else state.yRot = Math.clamp(state.yRot, -35, 35);                                                     // it is wood, after all
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            float pos = state.walkAnimationPos * 0.7F, speed = Math.min(1, state.walkAnimationSpeed * 2);
            GeoRenderers.turn(bones, "hull", Mth.sin(pos) * 0.09F * speed - 0.03F * speed, 0, Mth.sin(pos * 0.5F) * 0.12F * speed);
        }
    }

    private static final class BreakerRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<Breaker, R> {
        BreakerRenderer(EntityRendererProvider.Context context) { super(context, FjordLife.BREAKER.get()); }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return RenderTypes.entityTranslucent(texture); }

        @Override protected float calculateYRot(Breaker sea, float yHeadRot, float partialTick) { return sea.getYRot(partialTick); }

        @Override protected AABB getBoundingBoxForCulling(Breaker sea, float partialTick) { return super.getBoundingBoxForCulling(sea, partialTick).inflate(2.5, 0.5, 2.5); }
    }
}
