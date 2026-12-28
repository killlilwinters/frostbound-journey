package dev.frostbound.wild.glacier;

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
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import org.jspecify.annotations.Nullable;

/** How they are drawn. Only ever loaded on a client. */
public final class GlacierLooks {
    private static final DataTicket<Float> TILT = DataTicket.create("frostbound_penguin_tilt", Float.class), LAG = DataTicket.create("frostbound_penguin_lag", Float.class),
        SPIN = DataTicket.create("frostbound_penguin_spin", Float.class), SLANT = DataTicket.create("frostbound_serac_slant", Float.class);
    private static final DataTicket<Integer> STANDING = DataTicket.create("frostbound_serac_standing", Integer.class);
    private static final DataTicket<Boolean> AWAKE = DataTicket.create("frostbound_serac_awake", Boolean.class), LIES = DataTicket.create("frostbound_penguin_lies", Boolean.class);
    private static final DataTicket<Float> WENT = DataTicket.create("frostbound_growler_went", Float.class), ROCKS = DataTicket.create("frostbound_growler_rocks", Float.class);
    private static final DataTicket<GlacierCrack> CRACK = DataTicket.create("frostbound_glacier_crack", GlacierCrack.class);

    private GlacierLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(GlacierLife.TOBOGGAN_PENGUIN, PenguinRenderer::new);
        renderers.registerRenderer(GlacierLife.SERAC, SeracRenderer::new);
        renderers.registerRenderer(GlacierLife.GROWLER, GrowlerRenderer::new);
        renderers.registerRenderer(GlacierLife.GLACIER_CRACK, CrackRenderer::new);
    }

    /** It waddles, with both flippers held away from the body; and on its belly it lies as the slope does. */
    private static final class PenguinRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<TobogganPenguin, R> {
        PenguinRenderer(EntityRendererProvider.Context context) { super(context, GlacierLife.TOBOGGAN_PENGUIN.get(), Gait.NONE, 0.3F, false, false); }

        @Override
        public void addRenderData(TobogganPenguin penguin, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(penguin, related, state, partialTick);
            state.addGeckolibData(TILT, penguin.tilt(partialTick));
            state.addGeckolibData(LAG, penguin.lag(partialTick));
            state.addGeckolibData(SPIN, penguin.spin(partialTick));
            state.addGeckolibData(LIES, penguin.lies());
        }

        @Override
        public void extractRenderState(TobogganPenguin penguin, R state, float partialTick) {
            super.extractRenderState(penguin, state, partialTick);
            if (penguin.acts().still()) state.xRot = state.yRot = 0;
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            Float tilt = state.getGeckolibData(TILT);
            Float lag = state.getGeckolibData(LAG), spin = state.getGeckolibData(SPIN);
            if (tilt != null) GeoRenderers.turn(bones, "tilt", tilt, 0, 0);
            if (lag != null && lag > 0) bones.ifPresent("tilt", b -> b.setTranslateZ(b.getTranslateZ() + lag * 16));
            if (spin != null && spin > 0) GeoRenderers.turn(bones, "root", 0, spin * Mth.DEG_TO_RAD, 0);
            if (Boolean.TRUE.equals(state.getGeckolibData(LIES))) return;
            float pos = state.walkAnimationPos * 1.3F, speed = Math.min(1, state.walkAnimationSpeed * 2);
            GeoRenderers.turn(bones, "leg_r", Mth.cos(pos) * 0.6F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_l", -Mth.cos(pos) * 0.6F * speed, 0, 0);
            GeoRenderers.turn(bones, "body", 0, Mth.cos(pos) * 0.1F * speed, Mth.sin(pos) * 0.15F * speed);
            GeoRenderers.turn(bones, "head", 0, 0, -Mth.sin(pos) * 0.1F * speed);
            GeoRenderers.turn(bones, "arm_r", 0, 0, 0.35F * speed);
            GeoRenderers.turn(bones, "arm_l", 0, 0, -0.35F * speed);
        }
    }

    /** What is missing is not drawn, and what is above it sits lower. The pieces shift against each other when it walks, the upper ones later. */
    private static final class SeracRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<Serac, R> {
        SeracRenderer(EntityRendererProvider.Context context) { super(context, GlacierLife.SERAC.get(), Gait.NONE, 0.6F, true, false); }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        @Override protected AABB getBoundingBoxForCulling(Serac serac, float partialTick) { return super.getBoundingBoxForCulling(serac, partialTick).inflate(4.5, 1.5, 4.5); }

        @Override
        public void addRenderData(Serac serac, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(serac, related, state, partialTick);
            state.addGeckolibData(STANDING, serac.standing());
            state.addGeckolibData(AWAKE, serac.awake());
            float gone = serac.acts().gone() + partialTick;
            state.addGeckolibData(SLANT, serac.acts().is(Serac.TOPPLE) ? serac.slant() * Math.clamp((gone - 32) / 8, 0, 1) : serac.acts().is(Serac.HEAVE) ? serac.slant() * Math.clamp(1 - gone / 6, 0, 1) : 0F);
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            Integer standing = state.getGeckolibData(STANDING);
            Float slant = state.getGeckolibData(SLANT);
            int all = standing == null ? Serac.ALL : standing;
            float pos = state.walkAnimationPos * 0.9F, speed = Math.min(1, state.walkAnimationSpeed * 2), down = 0;
            for (int k = 1; k <= Serac.PIECES; k++) {
                boolean there = (all & 1 << k) != 0;
                GeoRenderers.show(bones, "piece_" + k, there);
                float lower = down;
                if (there && lower > 0) bones.ifPresent("piece_" + k, b -> b.setTranslateY(b.getTranslateY() - lower));
                if (!there) down += Serac.TALL[k];
                GeoRenderers.turn(bones, "piece_" + k, 0, Mth.sin(pos - 0.7F * k) * 0.16F * speed, Mth.cos(pos - 0.7F * k) * 0.03F * speed);
            }
            GeoRenderers.show(bones, "flame", Boolean.TRUE.equals(state.getGeckolibData(AWAKE)));
            GeoRenderers.turn(bones, "tower", slant == null ? 0 : -slant, Mth.sin(pos) * 0.12F * speed, Mth.sin(pos) * 0.05F * speed);
        }
    }

    private static final class GrowlerRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<Growler, R> {
        GrowlerRenderer(EntityRendererProvider.Context context) {
            super(context, GlacierLife.GROWLER.get());
            shadowRadius = 0.4F;
        }

        /** What does not live has no body that turns; without this it would always look to the south. */
        @Override protected float calculateYRot(Growler growler, float yHeadRot, float partialTick) { return growler.getYRot(partialTick); }

        @Override
        public void addRenderData(Growler growler, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(growler, related, state, partialTick);
            state.addGeckolibData(WENT, growler.went(partialTick));
            state.addGeckolibData(ROCKS, growler.rocks(partialTick));
        }

        /** From one corner onto the other. The same as move.corners in tools/mobs/wild/aurora_glacier.py. */
        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            Float went = state.getGeckolibData(WENT), rocks = state.getGeckolibData(ROCKS);
            if (went == null || rocks == null || rocks <= 0) return;
            float side = Mth.sin(went * Mth.TWO_PI), turn = Mth.cos(went * Mth.TWO_PI);
            GeoRenderers.turn(bones, "root", 0, 0.24F * turn * rocks, 0.14F * side * rocks);
            bones.ifPresent("root", b -> b.setTranslateY(b.getTranslateY() + 0.9F * Math.abs(side) * rocks));
        }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return RenderTypes.entityTranslucent(texture); }
    }

    /** Every half block at its own height, a hair over the ground. */
    private static final class CrackRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<GlacierCrack, R> {
        CrackRenderer(EntityRendererProvider.Context context) { super(context, GlacierLife.GLACIER_CRACK.get()); }

        /** What does not live has no body that turns; without this it would always look to the south. */
        @Override protected float calculateYRot(GlacierCrack crack, float yHeadRot, float partialTick) { return crack.getYRot(partialTick); }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return RenderTypes.entityTranslucent(texture); }

        @Override protected boolean affectedByCulling(GlacierCrack crack) { return false; }                        // it is five blocks long and has the size of its first one

        @Override
        public void addRenderData(GlacierCrack crack, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(crack, related, state, partialTick);
            state.addGeckolibData(CRACK, crack);
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            GlacierCrack crack = pass.renderState().getGeckolibData(CRACK);
            if (crack == null) return;
            for (int k = 0; k < GlacierCrack.STEPS; k++) {
                Integer high = crack.height(k);
                GeoRenderers.show(bones, "part_" + k, high != null);
                if (high != null) bones.ifPresent("part_" + k, b -> b.setTranslateY(b.getTranslateY() + high));
            }
        }
    }
}
