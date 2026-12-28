package dev.frostbound.wild.snowglobe;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import dev.frostbound.Frostbound;
import dev.frostbound.entity.client.GeoRenderers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.common.NeoForge;
import org.jspecify.annotations.Nullable;

/** How they are drawn. Only ever loaded on a client. */
public final class SnowglobeLooks {
    private static final DataTicket<Boolean> BUSY = DataTicket.create("frostbound_terraces_busy", Boolean.class), CRACKED = DataTicket.create("frostbound_snow_globe_cracked", Boolean.class);
    /** 1 it is there, 0 it is not, -1 ask the animation. */
    private static final DataTicket<Integer> TOWEL = DataTicket.create("frostbound_macaque_towel", Integer.class);
    /** How far the world leans for somebody who sits in a globe while it is shaken, in degrees. Less than when one is hurt. */
    private static final float LEAN = 1.2F;

    private SnowglobeLooks() {}

    /** A whole creature goes up or down a little, in pixels: whoever takes a long step is lower than somebody who stands. */
    private static void lift(BoneSnapshots bones, float pixels) { bones.ifPresent("root", b -> b.setTranslateY(b.getTranslateY() + pixels)); }

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(SnowglobeLife.SNOW_MACAQUE, MacaqueRenderer::new);
        renderers.registerRenderer(SnowglobeLife.GLOBEBEARER, BearerRenderer::new);
        renderers.registerRenderer(SnowglobeLife.SNOW_GLOBE, GlobeRenderer::new);
        NeoForge.EVENT_BUS.addListener(SnowglobeLooks::lean);
    }

    /** Only while it is shaken, only a little, and not at all for those who have turned such things off. */
    private static void lean(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        float much = mc.options.screenEffectScale().get().floatValue();
        if (mc.player == null || mc.level == null || much <= 0 || mc.player.isSpectator()) return;
        for (SnowGlobe globe : mc.level.getEntitiesOfClass(SnowGlobe.class, mc.player.getBoundingBox().inflate(1))) {
            if (!globe.isShaken() || !globe.covers(mc.player)) continue;
            float time = mc.player.tickCount + (float) event.getPartialTick();
            event.setRoll(event.getRoll() + Mth.sin(time * 0.9F) * LEAN * much);
            return;
        }
    }

    private static final class MacaqueRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<SnowMacaque, R> {
        MacaqueRenderer(EntityRendererProvider.Context context) { super(context, SnowglobeLife.SNOW_MACAQUE.get(), Gait.NONE, 0.35F, false, false); }

        @Override
        public void addRenderData(SnowMacaque one, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(one, related, state, partialTick);
            state.addGeckolibData(BUSY, one.acts().still());
            state.addGeckolibData(TOWEL, one.towelMoves() ? -1 : one.hasTowel() ? 1 : 0);
        }

        /** On two legs, a little bent, its long arms swinging. */
        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            Integer towel = state.getGeckolibData(TOWEL);
            if (towel != null && towel >= 0) GeoRenderers.show(bones, "towel", towel == 1);
            if (Boolean.TRUE.equals(state.getGeckolibData(BUSY))) return;
            super.adjustModelBonesForRender(pass, bones);
            float pos = state.walkAnimationPos * 1.4F, speed = Math.min(1, state.walkAnimationSpeed);
            lift(bones, -Math.abs(Mth.cos(pos)) * 0.7F * speed);
            GeoRenderers.turn(bones, "leg_r", Mth.cos(pos) * 1.3F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_l", -Mth.cos(pos) * 1.3F * speed, 0, 0);
            GeoRenderers.turn(bones, "arm_r", -Mth.cos(pos) * 0.8F * speed, 0, 0);
            GeoRenderers.turn(bones, "arm_l", Mth.cos(pos) * 0.8F * speed, 0, 0);
            GeoRenderers.turn(bones, "body", 0.14F * speed, 0, Mth.sin(pos) * 0.08F * speed);
        }
    }

    private static final class BearerRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<Globebearer, R> {
        BearerRenderer(EntityRendererProvider.Context context) { super(context, SnowglobeLife.GLOBEBEARER.get(), Gait.NONE, 0.6F, true, false); }

        @Override
        public void addRenderData(Globebearer one, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(one, related, state, partialTick);
            state.addGeckolibData(BUSY, one.acts().still());
        }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        /** The steps of somebody who has carried trunks up stairs for forty winters: short, and the load rocks with every one of them. */
        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            if (Boolean.TRUE.equals(state.getGeckolibData(BUSY))) return;
            super.adjustModelBonesForRender(pass, bones);
            float pos = state.walkAnimationPos, speed = Math.min(1, state.walkAnimationSpeed * 1.4F);
            lift(bones, -Math.abs(Mth.cos(pos)) * 1.4F * speed);
            GeoRenderers.turn(bones, "leg_r", Mth.cos(pos) * 0.75F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_l", -Mth.cos(pos) * 0.75F * speed, 0, 0);
            GeoRenderers.turn(bones, "torso", 0, 0, Mth.sin(pos) * 0.07F * speed);
            GeoRenderers.turn(bones, "globe", 0, 0, -Mth.sin(pos - 0.6F) * 0.05F * speed);
            GeoRenderers.turn(bones, "skirt", Math.abs(Mth.sin(pos)) * 0.08F * speed, 0, 0);
        }
    }

    private static final class GlobeRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<SnowGlobe, R> {
        private static final Identifier WHOLE = Frostbound.id("textures/entity/snow_globe.png"), BROKEN = Frostbound.id("textures/entity/snow_globe_cracked.png");

        GlobeRenderer(EntityRendererProvider.Context context) {
            super(context, SnowglobeLife.SNOW_GLOBE.get());
            shadowRadius = 1.2F;
        }

        @Override public void addRenderData(SnowGlobe globe, @Nullable Void related, R state, float partialTick) { state.addGeckolibData(CRACKED, globe.isCracked()); }
        @Override public Identifier getTextureLocation(R state) { return Boolean.TRUE.equals(state.getGeckolibData(CRACKED)) ? BROKEN : WHOLE; }
        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return RenderTypes.entityTranslucent(texture); }
        @Override protected float calculateYRot(SnowGlobe globe, float yHeadRot, float partialTick) { return globe.getYRot(partialTick); }
    }
}
