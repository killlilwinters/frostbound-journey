package dev.frostbound.wild.toybox;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import dev.frostbound.entity.client.GeoRenderers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import org.jspecify.annotations.Nullable;

/** How they are drawn. Only ever loaded on a client. */
public final class ToyboxLooks {
    private static final DataTicket<float[]> ROW = DataTicket.create("frostbound_duckling_row", float[].class);
    private static final DataTicket<Float> ROLLED = DataTicket.create("frostbound_duck_rolled", Float.class);
    private static final DataTicket<Float> FLAPS = DataTicket.create("frostbound_duck_flaps", Float.class);
    private static final DataTicket<Float> CRANK = DataTicket.create("frostbound_drift_crank", Float.class);
    private static final DataTicket<Float> JOLT = DataTicket.create("frostbound_drift_jolt", Float.class);
    private static final DataTicket<Float> SPRUNG = DataTicket.create("frostbound_drift_sprung", Float.class);
    private static final DataTicket<Float> TILT = DataTicket.create("frostbound_drift_tilt", Float.class);

    private ToyboxLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(ToyboxLife.PULL_ALONG_DUCK, DuckRenderer::new);
        renderers.registerRenderer(ToyboxLife.JACK_IN_THE_DRIFT, DriftJackRenderer::new);
    }

    /** Its wheels turn as far as it goes, its wings go up and down with them, and the small ones stand where {@link Ducklings} says. */
    private static final class DuckRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<PullAlongDuck, R> {
        /** Where things are in the model, in its own units: the middle of the first duckling, from one to the next, from its middle to its hook, and the hook of the mother. */
        private static final float FIRST = 17, NEXT = 12, HOOK = 3, MOTHER = 6, LOW = 2.4F;
        private static final String[] WHEELS = {"wheel_fr", "wheel_fl", "wheel_hr", "wheel_hl"};

        DuckRenderer(EntityRendererProvider.Context context) { super(context, ToyboxLife.PULL_ALONG_DUCK.get(), Gait.NONE, 0.35F, false, false); }

        @Override protected AABB getBoundingBoxForCulling(PullAlongDuck duck, float partialTick) { return super.getBoundingBoxForCulling(duck, partialTick).inflate(3, 1, 3); }

        /** For each duckling: aside, up, back, and which way it looks; measured from its mother and in the units of the model. */
        @Override
        public void addRenderData(PullAlongDuck duck, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(duck, related, state, partialTick);
            state.addGeckolibData(ROLLED, duck.row.rolled(partialTick));
            state.addGeckolibData(FLAPS, duck.row.busy());
            if (!duck.row.known()) return;
            float yaw = Mth.rotLerp(partialTick, duck.yBodyRotO, duck.yBodyRot);
            Vec3 ahead = Vec3.directionFromRotation(0, yaw), right = Vec3.directionFromRotation(0, yaw + 90), at = duck.getPosition(partialTick), leader = at;
            float[] row = new float[4 * Ducklings.MANY];
            for (int k = 0; k < Ducklings.MANY; k++) {
                Vec3 p = duck.row.at(k, partialTick), off = p.subtract(at), to = leader.subtract(p);
                row[4 * k] = (float) -off.dot(right) * 16;
                row[4 * k + 1] = (float) off.y * 16;
                row[4 * k + 2] = (float) -off.dot(ahead) * 16;
                row[4 * k + 3] = to.horizontalDistanceSqr() < 0.01 ? 0 : (float) Mth.atan2(to.dot(right), to.dot(ahead));
                leader = p;
            }
            state.addGeckolibData(ROW, row);
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            Float rolled = state.getGeckolibData(ROLLED), flaps = state.getGeckolibData(FLAPS);
            float[] row = state.getGeckolibData(ROW);
            for (int k = 0; k < Ducklings.MANY; k++) {
                GeoRenderers.show(bones, "duckling_" + k, !state.isBaby);
                GeoRenderers.show(bones, "string_" + k, !state.isBaby);
            }
            if (rolled == null || flaps == null) return;
            float turn = rolled * 8;                                                                      // a wheel of four units across: eight radians to a block
            for (String wheel : WHEELS) GeoRenderers.turn(bones, wheel, turn, 0, 0);
            float wing = (0.5F - 0.5F * Mth.cos(turn * 0.5F)) * 0.75F * flaps;
            GeoRenderers.turn(bones, "wing_r", 0, 0, wing);
            GeoRenderers.turn(bones, "wing_l", 0, 0, -wing);
            GeoRenderers.turn(bones, "body", 0, 0, Mth.sin(turn * 0.5F) * 0.05F * flaps);
            GeoRenderers.turn(bones, "head", Mth.sin(turn) * 0.09F * flaps, 0, 0);
            if (row == null || state.isBaby) return;
            float hx = 0, hy = 0, hz = MOTHER;                                                            // the hook the next string is tied to
            for (int k = 0; k < Ducklings.MANY; k++) {
                float x = row[4 * k], y = row[4 * k + 1], z = row[4 * k + 2], yaw = row[4 * k + 3], home = FIRST + k * NEXT;
                float sin = Mth.sin(yaw) * HOOK, cos = Mth.cos(yaw) * HOOK;
                shift(bones, "duckling_" + k, x, y, z - home);
                GeoRenderers.turn(bones, "duckling_" + k, 0, yaw, 0);
                for (int n = 0; n < 4; n++) GeoRenderers.turn(bones, "duckling_wheel_" + k + n, turn * 2, 0, 0);
                float vx = x - sin - hx, vy = y - hy, vz = z - cos - hz, flat = Mth.sqrt(vx * vx + vz * vz), long_ = Mth.sqrt(flat * flat + vy * vy), usual = k == 0 ? FIRST - HOOK - MOTHER : NEXT - 2 * HOOK;
                shift(bones, "string_" + k, hx, hy, hz - (k == 0 ? MOTHER : home - NEXT + HOOK));
                GeoRenderers.turn(bones, "string_" + k, (float) Mth.atan2(vy, flat), (float) Mth.atan2(vx, vz), 0);
                bones.ifPresent("string_" + k, b -> b.setScaleZ(b.getScaleZ() * long_ / usual));
                hx = x + sin;
                hy = y;
                hz = z + cos;
            }
        }

        private static void shift(BoneSnapshots bones, String bone, float x, float y, float z) {
            bones.ifPresent(bone, b -> b.setTranslation(b.getTranslateX() + x, b.getTranslateY() + y, b.getTranslateZ() + z));
        }
    }

    /** The crank turns by an eighth with every note, and the spring gets only as long as there is room for it. */
    private static final class DriftJackRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<DriftJack, R> {
        private static final int COILS = 15;

        DriftJackRenderer(EntityRendererProvider.Context context) { super(context, ToyboxLife.JACK_IN_THE_DRIFT.get(), Gait.NONE, 0.5F, true, false); }

        @Override protected AABB getBoundingBoxForCulling(DriftJack jack, float partialTick) { return super.getBoundingBoxForCulling(jack, partialTick).inflate(DriftJack.REACH, 2, DriftJack.REACH); }

        @Override
        public void addRenderData(DriftJack jack, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(jack, related, state, partialTick);
            boolean springs = jack.acts().is(DriftJack.POP);
            state.addGeckolibData(CRANK, jack.crank(partialTick));
            state.addGeckolibData(JOLT, jack.acts().is(DriftJack.SHUT) ? jack.jolt() : 0);
            state.addGeckolibData(SPRUNG, springs ? (float) (jack.sprung() / DriftJack.REACH) : 1);
            state.addGeckolibData(TILT, springs ? jack.tilt() * Math.clamp((17 - jack.acts().gone() - partialTick) / 5, 0F, 1F) : 0F);
        }

        @Override
        public void extractRenderState(DriftJack jack, R state, float partialTick) {
            super.extractRenderState(jack, state, partialTick);
            if (jack.acts().still()) state.xRot = state.yRot = 0;
        }

        @Override
        public @Nullable RenderType getRenderType(R state, Identifier texture) {
            return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture);
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            Float crank = state.getGeckolibData(CRANK), jolt = state.getGeckolibData(JOLT), sprung = state.getGeckolibData(SPRUNG), tilt = state.getGeckolibData(TILT);
            if (crank == null || jolt == null || sprung == null || tilt == null) return;
            GeoRenderers.turn(bones, "crank", crank * Mth.HALF_PI / 2, 0, 0);
            GeoRenderers.turn(bones, "lid", -jolt * 0.2F, 0, 0);
            GeoRenderers.turn(bones, "neck", -tilt, 0, 0);
            if (sprung >= 1) return;
            for (int k = 0; k < COILS; k++) bones.ifPresent("coil_" + k, b -> b.setTranslateY(b.getTranslateY() * sprung));
            bones.ifPresent("bust", b -> b.setTranslateY(b.getTranslateY() * sprung));
        }
    }
}
