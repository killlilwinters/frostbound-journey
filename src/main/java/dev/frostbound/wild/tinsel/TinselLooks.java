package dev.frostbound.wild.tinsel;

import static dev.frostbound.entity.client.GeoRenderers.show;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.frostbound.Frostbound;
import dev.frostbound.entity.client.GeoRenderers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import org.jspecify.annotations.Nullable;

/** How they are drawn. Only ever loaded on a client. */
public final class TinselLooks {
    private static final DataTicket<Boolean> BUSY = DataTicket.create("frostbound_squirrel_busy", Boolean.class);
    private static final DataTicket<Vec3> BRANCH = DataTicket.create("frostbound_garland_branch", Vec3.class);
    private static final DataTicket<Float> SLACK = DataTicket.create("frostbound_garland_slack", Float.class), LOWER = DataTicket.create("frostbound_garland_lower", Float.class);

    private TinselLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(TinselLife.LANTERN_SQUIRREL, SquirrelRenderer::new);
        renderers.registerRenderer(TinselLife.GARLAND, GarlandRenderer::new);
    }

    /** It does not walk, it bounds: both hind legs together, then both forelegs, and the tail comes after in a wave. */
    private static final class SquirrelRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<LanternSquirrel, R> {
        SquirrelRenderer(EntityRendererProvider.Context context) { super(context, TinselLife.LANTERN_SQUIRREL.get(), Gait.NONE, 0.25F, true, false); }

        @Override
        public void addRenderData(LanternSquirrel squirrel, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(squirrel, related, state, partialTick);
            state.addGeckolibData(BUSY, squirrel.acts().busy());
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            if (Boolean.TRUE.equals(state.getGeckolibData(BUSY))) return;                                          // its head is busy enough as it is
            super.adjustModelBonesForRender(pass, bones);
            float pos = state.walkAnimationPos * 1.3F, speed = Math.min(1, state.walkAnimationSpeed * 1.4F), hop = Mth.sin(pos), high = Math.max(0, Mth.sin(pos + 0.9F)) * 1.8F * speed;
            bones.ifPresent("root", b -> b.setTranslateY(b.getTranslateY() + high));
            for (String side : new String[] {"r", "l"}) {
                GeoRenderers.turn(bones, "leg_h" + side, hop * 0.9F * speed, 0, 0);
                GeoRenderers.turn(bones, "leg_f" + side, -Mth.sin(pos + 0.5F) * 0.9F * speed, 0, 0);
            }
            GeoRenderers.turn(bones, "body", Mth.cos(pos) * 0.2F * speed, 0, 0);
            GeoRenderers.turn(bones, "tail", (0.75F + 0.2F * Mth.cos(pos - 0.6F)) * speed, 0, 0);
            GeoRenderers.turn(bones, "tail_up", (-0.35F + 0.25F * Mth.cos(pos - 1.4F)) * speed, 0, 0);
        }
    }

    /** The strand reaches from its upper end to the branch, however far that is. */
    private static final class GarlandRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<Garland, R> {
        private static final Identifier TINSEL = Frostbound.id("textures/entity/garland_cord.png");
        /** How high the model is, in blocks. */
        private static final float MODEL = 42 / 16F;

        GarlandRenderer(EntityRendererProvider.Context context) { super(context, TinselLife.GARLAND.get(), Gait.NONE, 0, false, false); }

        @Override protected AABB getBoundingBoxForCulling(Garland garland, float partialTick) { return super.getBoundingBoxForCulling(garland, partialTick).inflate(1, 0, 1).expandTowards(0, Garland.LONG, 0); }

        @Override
        public void addRenderData(Garland garland, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(garland, related, state, partialTick);
            BlockPos a = garland.anchor();
            state.addGeckolibData(BRANCH, a == null ? null : new Vec3(a.getX() + 0.5, a.getY() + 0.15, a.getZ() + 0.5).subtract(garland.getPosition(partialTick)));
            boolean limp = garland.acts().is(Garland.LIMP), lose = garland.acts().is(Garland.LOSE), whip = garland.acts().is(Garland.WHIP);
            float gone = garland.acts().gone() + partialTick, down = limp ? Math.min(1, gone / 6) * Math.clamp((48 - gone) / 10, 0F, 1F) : 0;
            state.addGeckolibData(LOWER, down * 21 / 16F);
            state.addGeckolibData(SLACK, limp ? 0.1F + 0.75F * down : lose ? 0.7F * Math.max(0, 1 - gone / 16) : whip ? 0.25F : 0.02F);
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            show(bones, "cord", false);                                                                           // it is in the model only for those who look at it without the game
            super.adjustModelBonesForRender(pass, bones);
        }

        @Override
        public void submit(R state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
            super.submit(state, pose, nodes, camera);
            Vec3 branch = state.getGeckolibData(BRANCH);
            Float slack = state.getGeckolibData(SLACK), lower = state.getGeckolibData(LOWER);
            if (branch == null || slack == null || lower == null) return;
            Vec3 top = new Vec3(0, MODEL - 0.15 - lower, 0);
            if (branch.y < top.y + 0.1) return;                                                                   // so high up that it is in the leaves altogether
            double t = state.ageInTicks * 0.045;
            Cord.draw(pose, nodes, TINSEL, top, branch, slack, new Vec3(Math.sin(t), 0, Math.cos(t * 0.8)).scale(0.05), 1, 0.5F, true, state.lightCoords);
        }
    }
}
