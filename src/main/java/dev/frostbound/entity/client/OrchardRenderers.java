package dev.frostbound.entity.client;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.layer.builtin.ItemInHandGeoLayer;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import static dev.frostbound.entity.client.GeoRenderers.show;
import static dev.frostbound.entity.client.GeoRenderers.turn;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import dev.frostbound.cotton.Cotton;
import dev.frostbound.cotton.Flavor;
import dev.frostbound.cotton.Raccoon;
import dev.frostbound.cotton.RimeWeaver;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import org.jspecify.annotations.Nullable;

/** Those of the Cotton Candy Orchard. */
final class OrchardRenderers {
    private static final DataTicket<Integer> CANDY = DataTicket.create("frostbound_candy", Integer.class);
    private static final DataTicket<Boolean> BUSY = DataTicket.create("frostbound_paws_busy", Boolean.class);
    private static final DataTicket<Float> THREAD = DataTicket.create("frostbound_thread", Float.class);

    static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(Cotton.RACCOON, RaccoonRenderer::new);
        renderers.registerRenderer(Cotton.RIME_WEAVER, WeaverRenderer::new);
    }

    private OrchardRenderers() {}

    private static final class RaccoonRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<Raccoon, R> {
        RaccoonRenderer(EntityRendererProvider.Context context) { super(context, Cotton.RACCOON.get(), Gait.QUADRUPED, 0.4F, false, false); withRenderLayer(new Mouth<>(context, this)); }

        @Override
        public void addRenderData(Raccoon raccoon, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(raccoon, related, state, partialTick);
            Flavor flavor = raccoon.carried();
            state.addGeckolibData(CANDY, flavor == null ? -1 : flavor.ordinal());
            state.addGeckolibData(BUSY, raccoon.act() != Raccoon.Act.NONE);
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            Integer candy = state.getGeckolibData(CANDY);
            for (Flavor f : Flavor.values()) show(bones, "candy_" + f.getSerializedName(), candy != null && candy == f.ordinal());
            if (!Boolean.TRUE.equals(state.getGeckolibData(BUSY))) super.adjustModelBonesForRender(pass, bones);                // else its eyes are on its paws
        }
    }

    /** Hangs from its teeth, not as flat as with a fox: one should see from afar what it has got. */
    private static final class Mouth<R extends LivingEntityRenderState & GeoRenderState> extends ItemInHandGeoLayer<Raccoon, Void, R> {
        Mouth(EntityRendererProvider.Context context, GeoRenderer<Raccoon, Void, R> renderer) { super(context, renderer, "mouth", null); }

        @Override
        protected RenderData renderDataForHand(String bone, HumanoidArm arm, Raccoon raccoon, R state) {
            return RenderData.item(bone, ItemDisplayContext.GROUND, RenderUtil.createRenderStateForItem(raccoon.getMainHandItem(), itemModelResolver, ItemDisplayContext.GROUND, raccoon));
        }

        @Override
        protected void submitItemStackRender(PoseStack pose, GeoBone bone, ItemStackRenderState stack, ItemDisplayContext context, R state, SubmitNodeCollector tasks, int light) {
            pose.pushPose();
            pose.translate(0, -0.12F, -0.13F);
            pose.rotateDegrees(Axis.XP, 42);
            pose.scale(0.86F, 0.86F, 0.86F);
            pose.translate(0, -0.125F, 0);                                                             // things that lie about float a little
            super.submitItemStackRender(pose, bone, stack, context, state, tasks, light);
            pose.popPose();
        }
    }

    private static final class WeaverRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<RimeWeaver, R> {
        /** How long the thread of the model is, in blocks, and how high above the feet it begins. */
        private static final float MODEL = 7 * 15.4F / 16, FROM = 28 / 16F;

        WeaverRenderer(EntityRendererProvider.Context context) { super(context, Cotton.RIME_WEAVER.get(), Gait.NONE, 0.7F, false, false); }

        @Override
        public void addRenderData(RimeWeaver weaver, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(weaver, related, state, partialTick);
            float thread = 0;
            if (weaver.isHanging()) {
                double foot = weaver.getY(partialTick);
                BlockPos.MutableBlockPos p = weaver.blockPosition().mutable();
                for (int k = 0; k < 20 && thread == 0; k++) {
                    BlockState s = weaver.level().getBlockState(p.move(0, 1, 0));
                    if (!s.getCollisionShape(weaver.level(), p).isEmpty()) thread = (float) Math.max(0.05, p.getY() + 0.4 - foot - FROM);
                }
                if (thread == 0) thread = MODEL;
            }
            state.addGeckolibData(THREAD, thread);
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            Float thread = state.getGeckolibData(THREAD);
            boolean hangs = thread != null && thread > 0;
            show(bones, "thread", hangs);
            if (hangs) {
                bones.ifPresent("thread", b -> b.setScale(1, thread / MODEL, 1));
                return;
            }
            super.adjustModelBonesForRender(pass, bones);
            // the game's own spider walks like this: each pair a quarter of a turn behind the next one
            float pos = state.walkAnimationPos * 0.6662F, speed = Math.min(1, state.walkAnimationSpeed);
            float[] phase = {0, Mth.PI, Mth.HALF_PI, Mth.PI * 1.5F};
            for (int k = 0; k < 4; k++) {
                float swing = -Mth.cos(pos * 2 + phase[k]) * 0.4F * speed, lift = Math.abs(Mth.sin(pos + phase[k]) * 0.4F) * speed;
                turn(bones, "leg_" + k + "r", 0, swing, 0);
                turn(bones, "leg_" + k + "l", 0, -swing, 0);
                turn(bones, "thigh_" + k + "r", 0, 0, lift);
                turn(bones, "thigh_" + k + "l", 0, 0, -lift);
            }
        }
    }
}
