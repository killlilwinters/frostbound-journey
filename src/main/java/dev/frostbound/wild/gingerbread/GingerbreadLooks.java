package dev.frostbound.wild.gingerbread;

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
public final class GingerbreadLooks {
    private GingerbreadLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(GingerbreadLife.WAFFLE_GOLEM, GolemRenderer::new);
        renderers.registerRenderer(GingerbreadLife.STALE_MAN, StaleRenderer::new);
        renderers.registerRenderer(GingerbreadLife.STALE_CRUMB, CrumbRenderer::new);
    }

    /** It waddles from one foot to the other, and the butter comes along a little later. Having no neck it turns altogether to look at something. */
    private static final class GolemRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<WaffleGolem, R> {
        /** Which corners are to be left out; none during an act, where the animation says what is off. */
        private static final DataTicket<Integer> OFF = DataTicket.create("frostbound_waffle_off", Integer.class);
        private static final DataTicket<Boolean> ACTS = DataTicket.create("frostbound_waffle_acts", Boolean.class);
        /** How big the corners are again that are growing back outside its scene. */
        private static final DataTicket<Float> GROWN = DataTicket.create("frostbound_waffle_grown", Float.class);

        GolemRenderer(EntityRendererProvider.Context context) { super(context, GingerbreadLife.WAFFLE_GOLEM.get(), Gait.NONE, 0.4F, false, false); }

        @Override
        public void addRenderData(WaffleGolem golem, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(golem, related, state, partialTick);
            boolean scene = golem.acts().busy() && !golem.acts().is(WaffleGolem.MEND);
            state.addGeckolibData(ACTS, scene);
            state.addGeckolibData(OFF, scene ? 0 : golem.missing());
            state.addGeckolibData(GROWN, golem.acts().is(WaffleGolem.MEND) ? rises((golem.acts().gone() + partialTick - 2) / 7) : 0F);
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            Integer off = state.getGeckolibData(OFF);
            Float grown = state.getGeckolibData(GROWN);
            corner(bones, "corner_r", off == null || (off & WaffleGolem.RIGHT) == 0, grown);
            corner(bones, "corner_l", off == null || (off & WaffleGolem.LEFT) == 0, grown);
            float pos = state.walkAnimationPos * 0.9F, speed = Math.min(1, state.walkAnimationSpeed * 1.4F);
            GeoRenderers.turn(bones, "leg_r", Mth.cos(pos) * 0.9F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_l", -Mth.cos(pos) * 0.9F * speed, 0, 0);
            GeoRenderers.turn(bones, "body", 0, 0, Mth.sin(pos) * 0.16F * speed);
            GeoRenderers.turn(bones, "arm_r", -Mth.cos(pos) * 0.4F * speed, 0, 0.12F * speed);
            GeoRenderers.turn(bones, "arm_l", Mth.cos(pos) * 0.4F * speed, 0, -0.12F * speed);
            GeoRenderers.turn(bones, "butter", 0, Mth.sin(pos - 0.9F) * 0.22F * speed, 0);
            if (!Boolean.TRUE.equals(state.getGeckolibData(ACTS))) GeoRenderers.turn(bones, "body", state.xRot * 0.3F * Mth.DEG_TO_RAD, state.yRot * 0.45F * Mth.DEG_TO_RAD, 0);
        }

        private static void corner(BoneSnapshots bones, String bone, boolean there, @Nullable Float grown) {
            boolean grows = !there && grown != null && grown > 0;
            GeoRenderers.show(bones, bone, there || grows);
            if (grows) bones.ifPresent(bone, b -> b.setScale(grown, grown, grown));
        }

        /** Like dough in the heat: a little too much at first. */
        private static float rises(float x) {
            float left = Math.clamp(x, 0F, 1F) - 1;
            return Math.max(0, 1 + 3.4F * left * left * left + 2.4F * left * left);
        }
    }

    /** Stiff as a board, from one corner to the other. What it has lost is not drawn; without legs it goes on all the same. */
    private static final class StaleRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<StaleMan, R> {
        private static final DataTicket<Integer> LOST = DataTicket.create("frostbound_stale_lost", Integer.class);
        private static final DataTicket<Boolean> HEAP = DataTicket.create("frostbound_stale_heap", Boolean.class);

        StaleRenderer(EntityRendererProvider.Context context) { super(context, GingerbreadLife.STALE_MAN.get(), Gait.NONE, 0.5F, false, false); }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        @Override
        public void addRenderData(StaleMan man, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(man, related, state, partialTick);
            int lost = 0;
            for (int part = 0; part < StaleMan.PARTS.size(); part++) if (man.lacks(part)) lost |= 1 << part;
            state.addGeckolibData(LOST, lost);
            state.addGeckolibData(HEAP, man.isHeap());
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            Integer lost = state.getGeckolibData(LOST);
            int off = lost == null ? 0 : lost;
            for (int part = 0; part < StaleMan.PARTS.size(); part++) GeoRenderers.show(bones, StaleMan.PARTS.get(part), (off & 1 << part) == 0);
            if (Boolean.TRUE.equals(state.getGeckolibData(HEAP))) return;
            float pos = state.walkAnimationPos * 0.55F, speed = Math.min(1, state.walkAnimationSpeed * 1.3F), roll = Mth.sin(pos) * 0.17F * speed;
            boolean right = (off & 1 << StaleMan.LEG_R) == 0, left = (off & 1 << StaleMan.LEG_L) == 0;
            GeoRenderers.turn(bones, "leg_r", Mth.cos(pos) * 0.45F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_l", -Mth.cos(pos) * 0.45F * speed, 0, 0);
            float lift = right != left ? Math.abs(Mth.sin(pos)) * 2.4F * speed : right ? 0 : -8.5F, lean = right == left ? 0 : right ? 0.1F : -0.1F;
            GeoRenderers.turn(bones, "root", 0, 0, roll + lean);
            float[] upright = {1};
            bones.ifPresent("board", b -> upright[0] = Math.max(0, Mth.cos(b.getRotX())));                             // while it lies there it lies on the ground
            if (lift != 0) bones.ifPresent("root", b -> b.setTranslateY(b.getTranslateY() + lift * upright[0]));
        }
    }

    private static final class CrumbRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<StaleCrumb, R> {
        CrumbRenderer(EntityRendererProvider.Context context) {
            super(context, GingerbreadLife.STALE_CRUMB.get());
            shadowRadius = 0.2F;
        }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return RenderTypes.entityTranslucent(texture); }
    }
}
