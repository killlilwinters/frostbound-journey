package dev.frostbound.wild.orchard;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.frostbound.cotton.Flavor;
import dev.frostbound.entity.client.GeoRenderers;
import dev.frostbound.wild.patchwork.Yarn;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

/** How they are drawn. Only ever loaded on a client. */
public final class OrchardLooks {
    private OrchardLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(OrchardLife.SUGAR_GLIDER, GliderRenderer::new);
        renderers.registerRenderer(OrchardLife.CARDER, CarderRenderer::new);
        renderers.registerRenderer(OrchardLife.CARDED_THREAD, ThreadRenderer::new);
    }

    /** By how many degrees a thread has turned this one. */
    static float turned(LivingEntity one, float partialTick) {
        if (Minecraft.getInstance().level == null || one instanceof Carder) return 0;
        for (CardedThread thread : one.level().getEntitiesOfClass(CardedThread.class, one.getBoundingBox().inflate(2.5))) if (thread.victim() == one) return thread.turned(partialTick) % 360;
        return CardedThread.loose(one, partialTick);
    }

    /** The animations only know a pink tail. Here it gets the color of the tree it comes from. */
    private static final class GliderRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<SugarGlider, R> {
        private static final DataTicket<Integer> FLAVOR = DataTicket.create("frostbound_glider_flavor", Integer.class);

        GliderRenderer(EntityRendererProvider.Context context) { super(context, OrchardLife.SUGAR_GLIDER.get(), Gait.QUADRUPED, 0.25F, false, false); }

        @Override
        public void addRenderData(SugarGlider glider, Void related, R state, float partialTick) {
            super.addRenderData(glider, related, state, partialTick);
            state.addGeckolibData(FLAVOR, glider.flavor().ordinal());
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            Integer flavor = pass.renderState().getGeckolibData(FLAVOR);
            for (int k = 1; k <= 3; k++) {
                int part = k;
                bones.ifPresent("pink_" + part, pink -> {
                    float x = pink.getScaleX(), y = pink.getScaleY(), z = pink.getScaleZ();
                    for (Flavor f : Flavor.values()) {
                        boolean on = flavor != null && f.ordinal() == flavor && x > 0.01F;
                        bones.ifPresent(f.getSerializedName() + "_" + part, b -> b.setScale(on ? x : 0, on ? y : 0, on ? z : 0));
                        GeoRenderers.show(bones, f.getSerializedName() + "_" + part, on);
                    }
                });
            }
        }
    }

    /** It takes long steps, and its combs hang quite still while it does. What it has wound up grows on the one in its right hand. */
    private static final class CarderRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<Carder, R> {
        private static final DataTicket<Float> SKEIN = DataTicket.create("frostbound_carder_skein", Float.class);

        CarderRenderer(EntityRendererProvider.Context context) { super(context, OrchardLife.CARDER.get(), Gait.NONE, 0.4F, false, false); }

        @Override
        public void extractRenderState(Carder carder, R state, float partialTick) {
            super.extractRenderState(carder, state, partialTick);
            float wound = -1;
            if (carder.acts().is(Carder.WIND)) for (CardedThread one : carder.level().getEntitiesOfClass(CardedThread.class, carder.getBoundingBox().inflate(CardedThread.LONGEST))) if (one.carder() == carder) wound = one.wound(partialTick);
            state.addGeckolibData(SKEIN, wound);
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            float speed = Math.min(1, state.walkAnimationSpeed), step = Mth.cos(state.walkAnimationPos * 0.55F);
            GeoRenderers.turn(bones, "leg_r", step * 0.75F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_l", -step * 0.75F * speed, 0, 0);
            GeoRenderers.turn(bones, "apron", -Math.abs(step) * 0.35F * speed, 0, 0);
            GeoRenderers.turn(bones, "chest", 0.06F * speed, step * 0.06F * speed, 0);
            Float wound = state.getGeckolibData(SKEIN);
            if (wound != null && wound >= 0) bones.ifPresent("skein", b -> b.setScale(0.35F + 0.65F * wound, 0.35F + 0.65F * wound, 0.35F + 0.65F * wound));
        }
    }

    /** From the combs to whoever it is, and a few times round them. */
    private static final class ThreadRenderer extends EntityRenderer<CardedThread, ThreadRenderer.State> {
        private static final class State extends EntityRenderState {
            List<Vec3> way = List.of();
        }

        private static final int[] COLORS = {0xFFF0E4D6, 0xFFE2D1C1, 0xFFDFB1BD, 0xFFF2D6DA};

        ThreadRenderer(EntityRendererProvider.Context context) { super(context); }

        @Override public State createRenderState() { return new State(); }
        @Override protected boolean affectedByCulling(CardedThread thread) { return false; }

        @Override
        public void extractRenderState(CardedThread thread, State state, float partialTick) {
            super.extractRenderState(thread, state, partialTick);
            LivingEntity victim = thread.victim();
            Carder carder = thread.carder();
            state.way = List.of();
            if (victim == null || carder == null || thread.spins() || !thread.isAlive()) return;
            Vec3 at = victim.getPosition(partialTick), here = thread.getPosition(partialTick);
            float wound = thread.wound(partialTick), turned = thread.turned(partialTick) * Mth.DEG_TO_RAD;
            double wide = victim.getBbWidth() / 2 + 0.06, low = victim.getBbHeight() * 0.42, rounds = 1.5 + 3 * (1 - wound);
            List<Vec3> way = new ArrayList<>();
            float yaw = Mth.rotLerp(partialTick, carder.yBodyRotO, carder.yBodyRot);
            Vec3 ahead = Vec3.directionFromRotation(0, yaw);
            float age = thread.tickCount + partialTick, winds = Math.clamp((age - CardedThread.FLIES - 2) / 5, 0, 1);                                              // thrown from low down in front of it, and then up to where it winds
            Vec3 hand = carder.getPosition(partialTick).add(ahead.scale(1.4 - 0.4 * winds)).add(new Vec3(-ahead.z, 0, ahead.x).scale(0.3)).add(0, 0.95 + winds * (0.6 + 0.25 * Mth.sin(age * 0.4F)), 0);
            Vec3 to = hand.subtract(at);
            if (age < CardedThread.FLIES) {
                Vec3 end = at.add(0, low, 0).subtract(hand).scale(age / CardedThread.FLIES);
                List<Vec3> thrown = new ArrayList<>();
                for (int k = 0; k <= 8; k++) thrown.add(hand.add(end.scale(k / 8.0)).add(0, 0.12 * Math.sin(k * Math.PI / 4), 0).subtract(here));
                state.way = thrown;
                return;
            }
            double first = Math.atan2(to.z, to.x);                                                                 // where it leaves them
            int bits = (int) (rounds * 10 * Math.clamp((age - CardedThread.FLIES) / 5, 0, 1));
            for (int k = bits; k >= 0; k--) {
                double a = first + (turned > 0 ? 1 : -1) * k * Math.PI / 5;
                way.add(at.add(Math.cos(a) * wide, low + 0.05 * k / 2.0 % 0.42, Math.sin(a) * wide));
            }
            Vec3 leaves = way.getLast();
            for (int k = 1; k <= 8; k++) {
                double t = k / 8.0;
                way.add(leaves.lerp(hand, t).add(0, -0.12 * (1 - wound) * Math.sin(Math.PI * t), 0));
            }
            way.replaceAll(v -> v.subtract(here));
            state.way = way;
        }

        @Override
        public void submit(State state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
            super.submit(state, pose, nodes, camera);
            Yarn.draw(pose, nodes, state.way, 0.02F, k -> COLORS[k / 3 % COLORS.length], state.lightCoords);
        }
    }
}
