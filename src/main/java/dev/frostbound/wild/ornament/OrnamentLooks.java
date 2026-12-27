package dev.frostbound.wild.ornament;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import dev.frostbound.Frostbound;
import dev.frostbound.entity.client.GeoRenderers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import org.jspecify.annotations.Nullable;

/** How they are drawn. Only ever loaded on a client. */
public final class OrnamentLooks {
    private static final DataTicket<Integer> COLOR = DataTicket.create("frostbound_hermit_color", Integer.class);
    private static final DataTicket<Boolean> BARE = DataTicket.create("frostbound_hermit_bare", Boolean.class), IMAGE = DataTicket.create("frostbound_mirror_image", Boolean.class),
        BUSY = DataTicket.create("frostbound_shattered_busy", Boolean.class);

    private OrnamentLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(OrnamentLife.BAUBLE_HERMIT, HermitRenderer::new);
        renderers.registerRenderer(OrnamentLife.HERMIT_BAUBLE, BaubleRenderer::new);
        renderers.registerRenderer(OrnamentLife.THE_SHATTERED, ShatteredRenderer::new);
    }

    private static Identifier picture(String of, @Nullable Integer color) { return Frostbound.id("textures/entity/" + of + "_" + Bauble.of(color == null ? 0 : color).file() + ".png"); }

    /** Six legs. With its house on it plods forward; without it runs sideways, as crabs do that are in a hurry. */
    private static final class HermitRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<BaubleHermit, R> {
        HermitRenderer(EntityRendererProvider.Context context) { super(context, OrnamentLife.BAUBLE_HERMIT.get(), Gait.NONE, 0.35F, true, false); }

        @Override
        public void addRenderData(BaubleHermit hermit, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(hermit, related, state, partialTick);
            state.addGeckolibData(COLOR, hermit.color().ordinal());
            state.addGeckolibData(BARE, hermit.isBare());
        }

        @Override public Identifier getTextureLocation(R state) { return picture("bauble_hermit", state.getGeckolibData(COLOR)); }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            boolean bare = Boolean.TRUE.equals(state.getGeckolibData(BARE));
            GeoRenderers.show(bones, "shell", !bare);
            float pos = state.walkAnimationPos * (bare ? 1.6F : 1.3F), speed = Math.min(1, state.walkAnimationSpeed * 1.6F);
            if (bare) GeoRenderers.turn(bones, "root", 0, 1.2F * Math.min(1, speed * 2), 0);
            for (int k = 0; k < 3; k++) {
                float phase = pos + k * Mth.PI;
                float lift = Math.max(0, Mth.sin(phase)) * 0.45F * speed, other = Math.max(0, Mth.sin(phase + Mth.PI)) * 0.45F * speed, swing = Mth.cos(phase) * 0.35F * speed;
                GeoRenderers.turn(bones, "leg_" + k + "r", 0, swing, lift);
                GeoRenderers.turn(bones, "leg_" + k + "l", 0, swing, -other);
            }
            GeoRenderers.turn(bones, "body", 0, 0, Mth.sin(pos) * 0.05F * speed);
        }
    }

    private static final class BaubleRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<HermitBauble, R> {
        BaubleRenderer(EntityRendererProvider.Context context) {
            super(context, OrnamentLife.HERMIT_BAUBLE.get());
            shadowRadius = 0.3F;
            withRenderLayer(new AutoGlowingGeoLayer<>(this));
        }

        @Override public void addRenderData(HermitBauble bauble, @Nullable Void related, R state, float partialTick) { state.addGeckolibData(COLOR, bauble.color().ordinal()); }

        @Override public Identifier getTextureLocation(R state) { return picture("hermit_bauble", state.getGeckolibData(COLOR)); }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        @Override protected float calculateYRot(HermitBauble bauble, float yHeadRot, float partialTick) { return bauble.getYRot(partialTick); }
    }

    private static final class ShatteredRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<TheShattered, R> {
        ShatteredRenderer(EntityRendererProvider.Context context) { super(context, OrnamentLife.THE_SHATTERED.get(), Gait.NONE, 0.45F, false, false); }

        @Override
        public void addRenderData(TheShattered one, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(one, related, state, partialTick);
            state.addGeckolibData(IMAGE, one.isImage());
            state.addGeckolibData(BUSY, one.acts().still());
        }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        /** What stands in a mirror has the blade in the other hand. */
        @Override
        public void scaleModelForRender(RenderPassInfo<R> pass, float width, float height) {
            super.scaleModelForRender(pass, width, height);
            if (Boolean.TRUE.equals(pass.renderState().getGeckolibData(IMAGE))) pass.poseStack().scale(-1, 1, 1);
        }

        /** Stiff in the knees, and the panes on its back sway late. In the ring its feet do as the ring does. */
        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            if (Boolean.TRUE.equals(state.getGeckolibData(BUSY))) return;
            super.adjustModelBonesForRender(pass, bones);
            float pos = state.walkAnimationPos * 0.6662F, speed = Math.min(1, state.walkAnimationSpeed);
            GeoRenderers.turn(bones, "leg_r", Mth.cos(pos) * 0.95F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_l", -Mth.cos(pos) * 0.95F * speed, 0, 0);
            GeoRenderers.turn(bones, "arm_l", Mth.cos(pos) * 0.6F * speed, 0, 0);
            GeoRenderers.turn(bones, "arm_r", -Mth.cos(pos) * 0.35F * speed, 0, 0);
            GeoRenderers.turn(bones, "rack", 0, 0, Mth.sin(pos - 0.7F) * 0.07F * speed);
            GeoRenderers.turn(bones, "torso", 0.05F * speed, 0, -Mth.sin(pos) * 0.05F * speed);
        }
    }
}
