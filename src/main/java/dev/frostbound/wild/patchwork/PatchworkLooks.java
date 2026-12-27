package dev.frostbound.wild.patchwork;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.frostbound.entity.client.GeoRenderers;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

/** How they are drawn. Only ever loaded on a client. */
public final class PatchworkLooks {
    private PatchworkLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(PatchworkLife.PATCHWORK_LAMB, LambRenderer::new);
        renderers.registerRenderer(PatchworkLife.COVERLET, CoverletRenderer::new);
    }

    /** And its thread, from what it has caught on to where its last row of stitches is. */
    private static final class LambRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<PatchworkLamb, R> {
        private static final DataTicket<Boolean> MISFIT = DataTicket.create("frostbound_lamb_misfit", Boolean.class);
        @SuppressWarnings("unchecked")
        private static final DataTicket<List<Vec3>> THREAD = (DataTicket<List<Vec3>>) (DataTicket<?>) DataTicket.create("frostbound_lamb_thread", List.class);
        /** The rows are of different wool, so the thread is too: oats, rose, sage, gold. */
        private static final int[] WOOL = {0xFFD9CCAC, 0xFFB5706A, 0xFFD9CCAC, 0xFF8A9A6B, 0xFFD9CCAC, 0xFFC9A562};

        LambRenderer(EntityRendererProvider.Context context) { super(context, PatchworkLife.PATCHWORK_LAMB.get(), Gait.QUADRUPED, 0.4F, false, false); }

        @Override protected boolean affectedByCulling(PatchworkLamb lamb) { return lamb.anchor() == null; }       // the thread may be in sight when the lamb is not

        @Override
        public void extractRenderState(PatchworkLamb lamb, R state, float partialTick) {
            super.extractRenderState(lamb, state, partialTick);
            boolean apart = lamb.acts().is(PatchworkLamb.REWIND) || lamb.acts().is(PatchworkLamb.WRONG) || lamb.acts().is(PatchworkLamb.MENDED);
            state.addGeckolibData(MISFIT, lamb.misfit() && lamb.acts().busy() && !apart);
            BlockPos hangs = lamb.anchor();
            state.addGeckolibData(THREAD, hangs == null || !lamb.acts().busy() ? List.of() : thread(lamb, hangs, partialTick));
        }

        private static List<Vec3> thread(PatchworkLamb lamb, BlockPos hangs, float partialTick) {
            Vec3 here = lamb.getPosition(partialTick);
            List<Vec3> way = lamb.trail(), p = new ArrayList<>();
            Vec3 first = way.isEmpty() ? here : way.getFirst(), knot = Vec3.atCenterOf(hangs), out = first.subtract(knot).multiply(1, 0, 1);
            double wide = lamb.level().getBlockState(hangs).getCollisionShape(lamb.level(), hangs).isEmpty() || lamb.level().getBlockState(hangs).is(net.minecraft.tags.BlockTags.FENCES) ? 0.14 : 0.5;
            double most = Math.max(Math.abs(out.x), Math.abs(out.z));
            knot = knot.add(most < 0.01 ? Vec3.ZERO : out.scale(wide / most)).add(0, wide > 0.3 ? 0 : -0.02, 0);
            p.add(knot);
            Vec3 down = way.isEmpty() ? null : way.getFirst();
            if (down != null) p.add(knot.lerp(down, 0.55).add(0, -(knot.y - down.y) * 0.25, 0));                    // it hangs down to the ground, and from there on it lies
            for (int k = 0; k < way.size(); k++) {
                Vec3 a = way.get(k), ahead = (k + 1 < way.size() ? way.get(k + 1) : here).subtract(way.get(Math.max(0, k - 1))).multiply(1, 0, 1);
                double aside = 0.09 * Math.sin(k * 1.7) + 0.05 * Math.sin(k * 0.9 + 2);
                if (ahead.lengthSqr() > 1.0E-4) ahead = ahead.normalize();
                p.add(a.add(-ahead.z * aside, 0, ahead.x * aside));
            }
            float size = lamb.acts().is(PatchworkLamb.NOTICE) ? 0.5F : lamb.acts().is(PatchworkLamb.SNAG) ? 1 : 0.75F;
            Vec3 back = Vec3.directionFromRotation(0, Mth.rotLerp(partialTick, lamb.yBodyRotO, lamb.yBodyRot)).scale(-0.42 * size);
            p.add(here.add(back).add(0, 0.42 * size, 0));
            p.replaceAll(v -> v.subtract(here));
            return p;
        }

        @Override
        public void submit(R state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
            super.submit(state, pose, nodes, camera);
            List<Vec3> thread = state.getGeckolibData(THREAD);
            if (thread != null && thread.size() > 1) Yarn.draw(pose, nodes, thread, 0.022F, k -> WOOL[k / 4 % WOOL.length], state.lightCoords);
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            if (!Boolean.TRUE.equals(pass.renderState().getGeckolibData(MISFIT))) return;
            bones.ifPresent("patch_right", right -> {
                float x = right.getScaleX(), y = right.getScaleY(), z = right.getScaleZ();
                bones.ifPresent("patch_wrong", wrong -> wrong.setScale(x, y, z));
                right.setScale(0, 0, 0);
            });
        }
    }

    /** It rolls when it goes anywhere. When it dies it stays where it lies. */
    private static final class CoverletRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<Coverlet, R> {
        private static final DataTicket<Float> ROLL = DataTicket.create("frostbound_coverlet_roll", Float.class);

        CoverletRenderer(EntityRendererProvider.Context context) { super(context, PatchworkLife.COVERLET.get(), Gait.NONE, 0, false, false); }

        @Override protected float getDeathMaxRotation(GeoRenderState state) { return 0; }

        @Override
        public void extractRenderState(Coverlet blanket, R state, float partialTick) {
            super.extractRenderState(blanket, state, partialTick);
            state.addGeckolibData(ROLL, blanket.flat() || blanket.acts().busy() ? 0F : Mth.lerp(partialTick, blanket.rollBefore, blanket.roll));
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            Float roll = pass.renderState().getGeckolibData(ROLL);
            if (roll != null) GeoRenderers.turn(bones, "roll", roll, 0, 0);
        }
    }
}
