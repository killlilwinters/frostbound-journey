package dev.frostbound.wild.apothecary;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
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
public final class ApothecaryLooks {
    private static final DataTicket<Boolean> BUSY = DataTicket.create("frostbound_bog_busy", Boolean.class), TEAL = DataTicket.create("frostbound_bog_teal", Boolean.class);
    private static final DataTicket<Integer> HERB = DataTicket.create("frostbound_toad_herb", Integer.class), STEP = DataTicket.create("frostbound_toad_step", Integer.class);
    private static final DataTicket<Float> GROWN = DataTicket.create("frostbound_toad_grown", Float.class);
    private static final DataTicket<float[]> GROUND = DataTicket.create("frostbound_draught_ground", float[].class);

    private ApothecaryLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(ApothecaryLife.TONIC_TOAD, ToadRenderer::new);
        renderers.registerRenderer(ApothecaryLife.BOG_DISTILLER, DistillerRenderer::new);
        renderers.registerRenderer(ApothecaryLife.BOG_DRAUGHT, DraughtRenderer::new);
    }

    private static final class ToadRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<TonicToad, R> {
        private static final String[] HERBS = {"sage", "thyme", "mint"};
        private static final Identifier PLAIN = Frostbound.id("textures/entity/tonic_toad.png");
        private static final Identifier[][] DYED = new Identifier[3][3];

        static {
            for (int h = 0; h < 3; h++) for (int s = 0; s < 3; s++) DYED[h][s] = Frostbound.id("textures/entity/tonic_toad_" + HERBS[h] + "_" + (s + 1) + ".png");
        }

        ToadRenderer(EntityRendererProvider.Context context) { super(context, ApothecaryLife.TONIC_TOAD.get(), Gait.NONE, 0.5F, false, false); }

        @Override
        public void addRenderData(TonicToad one, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(one, related, state, partialTick);
            state.addGeckolibData(BUSY, one.acts().still());
            state.addGeckolibData(HERB, one.herb() == null ? -1 : one.herb().ordinal());
            state.addGeckolibData(STEP, one.step());
            state.addGeckolibData(GROWN, Mth.lerp(partialTick, one.grownBefore, one.grown));
        }

        @Override
        public Identifier getTextureLocation(R state) {
            Integer herb = state.getGeckolibData(HERB), step = state.getGeckolibData(STEP);
            return herb == null || step == null || herb < 0 || step <= 0 ? PLAIN : DYED[herb][Math.min(step, 3) - 1];
        }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        /** Seedlings of all three stand in the glass; what it has eaten shoots up. It walks as toads do: heavily, one corner after the other. */
        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            Integer herb = state.getGeckolibData(HERB);
            Float grown = state.getGeckolibData(GROWN);
            for (int k = 0; k < 3; k++) {
                float high = 0.5F + (herb != null && herb == k && grown != null ? grown * 0.52F : 0), wide = 0.6F + (high - 0.5F) * 0.8F;
                bones.ifPresent(HERBS[k], b -> b.setScale(wide, high, wide));
            }
            if (!Boolean.TRUE.equals(state.getGeckolibData(BUSY))) GeoRenderers.turn(bones, "head", state.xRot * Mth.DEG_TO_RAD * 0.5F, Math.clamp(state.yRot, -35, 35) * Mth.DEG_TO_RAD, 0);
            if (state.isBaby) bones.ifPresent("head", b -> b.setScale(1.25F, 1.25F, 1.25F));
            float pos = state.walkAnimationPos * 1.1F, speed = Math.min(1, state.walkAnimationSpeed * 1.5F);                   // in every act as well: the last step to the herb is taken when it has seen it
            GeoRenderers.turn(bones, "arm_r", Mth.cos(pos) * 0.7F * speed, 0, 0);
            GeoRenderers.turn(bones, "arm_l", -Mth.cos(pos) * 0.7F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_r", -Mth.cos(pos) * 0.6F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_l", Mth.cos(pos) * 0.6F * speed, 0, 0);
            GeoRenderers.turn(bones, "body", 0, 0, Mth.sin(pos) * 0.06F * speed);
            GeoRenderers.turn(bones, "house", 0, 0, -Mth.sin(pos - 0.5F) * 0.07F * speed);
            bones.ifPresent("body", b -> b.setTranslateY(b.getTranslateY() + Math.abs(Mth.sin(pos)) * 0.7F * speed));
        }
    }

    private static final class DistillerRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<BogDistiller, R> {
        DistillerRenderer(EntityRendererProvider.Context context) { super(context, ApothecaryLife.BOG_DISTILLER.get(), Gait.NONE, 0.6F, true, false); }

        @Override
        public void addRenderData(BogDistiller one, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(one, related, state, partialTick);
            state.addGeckolibData(BUSY, one.acts().still());
        }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        /** Three legs: one after the other, and all that is on top of them sways. */
        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            if (Boolean.TRUE.equals(state.getGeckolibData(BUSY))) return;
            GeoRenderers.turn(bones, "bulb", state.xRot * Mth.DEG_TO_RAD * 0.3F, Math.clamp(state.yRot, -50, 50) * Mth.DEG_TO_RAD, 0);
            float pos = state.walkAnimationPos * 0.9F, speed = Math.min(1, state.walkAnimationSpeed * 1.4F), third = Mth.TWO_PI / 3;
            GeoRenderers.turn(bones, "leg_r", Mth.cos(pos) * 0.6F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_l", Mth.cos(pos + third) * 0.6F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_b", Mth.cos(pos + third * 2) * 0.6F * speed, 0, 0);
            GeoRenderers.turn(bones, "torso", Mth.cos(pos + third * 2) * 0.05F * speed, 0, Mth.sin(pos) * 0.09F * speed);
            GeoRenderers.turn(bones, "beak", Mth.sin(pos * 2) * 0.07F * speed, 0, 0);
            GeoRenderers.turn(bones, "arm_r", -Mth.cos(pos) * 0.35F * speed, 0, 0);
            GeoRenderers.turn(bones, "arm_l", Mth.cos(pos) * 0.35F * speed, 0, 0);
        }
    }

    private static final class DraughtRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<BogDraught, R> {
        private static final Identifier AMBER = Frostbound.id("textures/entity/bog_draught.png"), GREEN = Frostbound.id("textures/entity/bog_draught_teal.png");

        DraughtRenderer(EntityRendererProvider.Context context) {
            super(context, ApothecaryLife.BOG_DRAUGHT.get());
            shadowRadius = 0;
        }

        @Override
        public void addRenderData(BogDraught one, @Nullable Void related, R state, float partialTick) {
            state.addGeckolibData(TEAL, one.isTeal());
            state.addGeckolibData(GROUND, one.ground.clone());
        }

        @Override public Identifier getTextureLocation(R state) { return Boolean.TRUE.equals(state.getGeckolibData(TEAL)) ? GREEN : AMBER; }
        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return RenderTypes.entityTranslucent(texture); }
        @Override protected float calculateYRot(BogDraught one, float yHeadRot, float partialTick) { return 180; }

        /** Every piece lies on the block that is under it, a hair above it; where there is none there is no puddle. The two kinds never lie in one plane. */
        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            float[] ground = state.getGeckolibData(GROUND);
            float over = Boolean.TRUE.equals(state.getGeckolibData(TEAL)) ? -0.62F : -0.8F;
            if (ground == null) return;
            for (int k = 0; k < 9; k++) {
                float high = ground[k];
                GeoRenderers.show(bones, "cell_" + k, !Float.isNaN(high));
                if (!Float.isNaN(high)) bones.ifPresent("cell_" + k, b -> b.setTranslateY(b.getTranslateY() + high + over));
            }
        }
    }
}
