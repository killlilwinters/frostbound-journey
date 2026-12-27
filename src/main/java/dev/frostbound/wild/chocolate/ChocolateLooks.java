package dev.frostbound.wild.chocolate;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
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
public final class ChocolateLooks {
    private ChocolateLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(ChocolateLife.TRUFFLE_PIG, PigRenderer::new);
        renderers.registerRenderer(ChocolateLife.THE_UNSET, UnsetRenderer::new);
        renderers.registerRenderer(ChocolateLife.CHOCOLATE_CAST, CastRenderer::new);
    }

    /** What has been taken from it does not lie there any more. And while it is busy it looks at nobody. */
    private static final class PigRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<TrufflePig, R> {
        private static final DataTicket<Boolean> ROBBED = DataTicket.create("frostbound_truffle_taken", Boolean.class), BUSY = DataTicket.create("frostbound_truffle_busy", Boolean.class);

        PigRenderer(EntityRendererProvider.Context context) { super(context, ChocolateLife.TRUFFLE_PIG.get(), Gait.QUADRUPED, 0.55F, false, false); }

        @Override
        public void addRenderData(TrufflePig pig, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(pig, related, state, partialTick);
            state.addGeckolibData(ROBBED, pig.isRobbed());
            state.addGeckolibData(BUSY, pig.acts().busy());
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            GeoRenderers.show(bones, "truffle", !Boolean.TRUE.equals(state.getGeckolibData(ROBBED)));
            if (!Boolean.TRUE.equals(state.getGeckolibData(BUSY))) super.adjustModelBonesForRender(pass, bones);
        }
    }

    /** He has no legs. Soft, he pours himself forward, with one shoulder after the other; hard, he rocks from edge to edge like a cupboard that somebody moves. */
    private static final class UnsetRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<TheUnset, R> {
        private static final DataTicket<Boolean> COLD = DataTicket.create("frostbound_unset_cold", Boolean.class), LOW = DataTicket.create("frostbound_unset_low", Boolean.class);

        UnsetRenderer(EntityRendererProvider.Context context) { super(context, ChocolateLife.THE_UNSET.get(), Gait.NONE, 0.6F, false, false); }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        @Override
        public void addRenderData(TheUnset one, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(one, related, state, partialTick);
            state.addGeckolibData(COLD, one.isCold());
            state.addGeckolibData(LOW, one.flat());
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            if (Boolean.TRUE.equals(state.getGeckolibData(LOW))) return;
            super.adjustModelBonesForRender(pass, bones);
            float pos = state.walkAnimationPos, speed = Math.min(1, state.walkAnimationSpeed);
            if (Boolean.TRUE.equals(state.getGeckolibData(COLD))) {
                float rock = Mth.sin(pos * 0.7F);
                GeoRenderers.turn(bones, "figure", 0, rock * 0.16F * speed, Math.signum(rock) * Mth.sqrt(Math.abs(rock)) * 0.09F * speed);
            } else {
                float flows = Mth.sin(pos * 0.45F);
                GeoRenderers.turn(bones, "torso", (0.16F + 0.07F * Mth.cos(pos * 0.9F)) * speed, flows * 0.24F * speed, -flows * 0.09F * speed);
                GeoRenderers.turn(bones, "arm_r", flows * 0.4F * speed, 0, 0);
                GeoRenderers.turn(bones, "arm_l", -flows * 0.4F * speed, 0, 0);
            }
        }
    }

    private static final class CastRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<ChocolateCast, R> {
        CastRenderer(EntityRendererProvider.Context context) { super(context, ChocolateLife.CHOCOLATE_CAST.get()); }
    }
}
