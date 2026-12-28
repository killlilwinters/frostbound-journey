package dev.frostbound.entity.client;

import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.frostbound.haunt.BuriedOne;
import dev.frostbound.keeper.client.IceSkins;
import dev.frostbound.wild.Performer;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.model.GeoModel;
import net.minecraft.core.registries.BuiltInRegistries;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.geckolib.renderer.layer.builtin.ItemInHandGeoLayer;
import com.geckolib.constant.dataticket.DataTicket;
import dev.frostbound.entity.animal.FestiveLlama;
import dev.frostbound.entity.animal.Reindeer;
import dev.frostbound.entity.mob.FrostWraith;
import dev.frostbound.entity.mob.GlacialForeman;
import dev.frostbound.entity.mob.LegionMob;
import dev.frostbound.entity.mob.SnowballGoblin;
import dev.frostbound.entity.mob.Spectre;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import java.util.Map;
import java.util.WeakHashMap;
import org.jspecify.annotations.Nullable;

/**
 * GeckoLib renderers for the mobs. Keyframes handle idling and attacks; walking and looking around follow the vanilla
 * formulas on top, so everything keeps the classic Minecraft gait. Bone rotations are radians with X and Y negated.
 * GeckoLib mixes {@link GeoRenderState} into the vanilla states at runtime, hence the {@code R} intersections.
 */
public final class GeoRenderers {
    private static final float DEG = Mth.DEG_TO_RAD;
    private static final DataTicket<Boolean> ICED = DataTicket.create("frostbound_iced", Boolean.class);
    private static final DataTicket<Fade> FADE = DataTicket.create("frostbound_fade", Fade.class);
    private static final DataTicket<Object> PLAYS = DataTicket.create("frostbound_plays", Object.class);
    private static final DataTicket<Boolean> ARMS_BUSY = DataTicket.create("frostbound_arms_busy", Boolean.class);
    private static final DataTicket<Boolean> TAMED = DataTicket.create("frostbound_tamed", Boolean.class);
    private static final DataTicket<Boolean> SADDLED = DataTicket.create("frostbound_saddled", Boolean.class);
    private static final DataTicket<Boolean> CHESTED = DataTicket.create("frostbound_chested", Boolean.class);
    private static final DataTicket<Boolean> RED_NOSE = DataTicket.create("frostbound_red_nose", Boolean.class);
    private static final DataTicket<Boolean> ARMOURED = DataTicket.create("frostbound_armoured", Boolean.class);
    private static final DataTicket<Boolean> LADEN = DataTicket.create("frostbound_laden", Boolean.class);
    private static final DataTicket<Boolean> PHASED = DataTicket.create("frostbound_phased", Boolean.class);
    private static final DataTicket<Boolean> OWN_MOUNT = DataTicket.create("frostbound_own_mount", Boolean.class);
    private static final DataTicket<Float> REARING = DataTicket.create("frostbound_rearing", Float.class);

    private GeoRenderers() {}

    /** Adds a rotation in Blockbench terms, like the animation files: positive x tips forward and down. */
    public static void turn(BoneSnapshots bones, String bone, float xRad, float yRad, float zRad) {
        bones.ifPresent(bone, b -> b.setRotX(b.getRotX() - xRad).setRotY(b.getRotY() - yRad).setRotZ(b.getRotZ() + zRad));
    }

    public static void show(BoneSnapshots bones, String bone, boolean visible) {
        bones.ifPresent(bone, b -> b.skipRender(!visible).skipChildrenRender(!visible));
    }

    /** Walks on two legs (or four, or none) and looks where it is looking. */
    public static class Walker<T extends LivingEntity & GeoEntity, R extends LivingEntityRenderState & GeoRenderState> extends GeoEntityRenderer<T, R> {
        public enum Gait { BIPED, HEAVY, QUADRUPED, NONE }

        private final Gait gait;
        private final Map<T, Fade> fades = new WeakHashMap<>();

        public Walker(EntityRendererProvider.Context context, EntityType<? extends T> type, Gait gait, float shadow, boolean glows, boolean holdsItems) {
            this(context, new DefaultedEntityGeoModel<>(BuiltInRegistries.ENTITY_TYPE.getKey(type)), gait, shadow, glows, holdsItems);
        }

        public Walker(EntityRendererProvider.Context context, GeoModel<T> model, Gait gait, float shadow, boolean glows, boolean holdsItems) {
            super(context, model);
            this.gait = gait;
            this.shadowRadius = shadow;
            if (glows) withRenderLayer(new AutoGlowingGeoLayer<>(this));
            if (holdsItems) withRenderLayer(new ItemInHandGeoLayer<>(context, this, "hand_item_r", "hand_item_l"));
        }

        @Override
        public void addRenderData(T mob, @Nullable Void related, R state, float partialTick) {
            state.addGeckolibData(ARMS_BUSY, mob instanceof LegionMob legion && legion.armsBusy());
        }

        /** Those whom the frost has caught are drawn in ice. */
        @Override
        public void extractRenderState(T mob, R state, float partialTick) {
            super.extractRenderState(mob, state, partialTick);
            state.addGeckolibData(ICED, IceSkins.hold(mob, state));                                                // the game's own render data is wiped after this
            if (!(mob instanceof Performer one)) return;
            state.addGeckolibData(FADE, fades.computeIfAbsent(mob, any -> new Fade()));
            state.addGeckolibData(PLAYS, new Fade.Plays(one.acts().played(), one.acts().run()));
        }

        /** After its animation and after its steps. */
        @Override
        public void preRenderPass(RenderPassInfo<R> pass, SubmitNodeCollector nodes) {
            super.preRenderPass(pass, nodes);
            R state = pass.renderState();
            Fade fade = state.getGeckolibData(FADE);
            Object plays = state.getGeckolibData(PLAYS);
            if (fade != null && plays != null) pass.addBoneUpdater((posed, bones) -> fade.pose(posed, bones, plays, state.ageInTicks));
        }

        @Override
        public void submit(R state, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
            super.submit(state, pose, Boolean.TRUE.equals(state.getGeckolibData(ICED)) ? IceSkins.over(nodes) : nodes, camera);
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            turn(bones, "head", state.xRot * DEG, state.yRot * DEG, 0.0F);
            if (state.isBaby) bones.ifPresent("head", b -> b.setScale(1.4F, 1.4F, 1.4F));
            float pos = state.walkAnimationPos;
            float speed = Math.min(1.0F, state.walkAnimationSpeed);
            switch (gait) {
                case BIPED -> {
                    float legs = Mth.cos(pos * 0.6662F) * 1.4F * speed;
                    turn(bones, "leg_r", legs, 0, 0);
                    turn(bones, "leg_l", -legs, 0, 0);
                    if (!Boolean.TRUE.equals(state.getGeckolibData(ARMS_BUSY))) {
                        float arms = Mth.cos(pos * 0.6662F) * speed;
                        turn(bones, "arm_r", -arms, 0, 0);
                        turn(bones, "arm_l", arms, 0, 0);
                    }
                }
                case HEAVY -> {
                    // The iron golem's triangular stomp, with the shoulders swaying against it.
                    float stomp = Mth.triangleWave(pos, 13.0F) * speed;
                    turn(bones, "leg_r", 1.1F * stomp, 0, 0);
                    turn(bones, "leg_l", -1.1F * stomp, 0, 0);
                    turn(bones, "arm_r", -0.45F * stomp, 0, 0);
                    turn(bones, "arm_l", 0.55F * stomp, 0, 0);
                    turn(bones, "torso", 0, 0.12F * stomp, 0.04F * stomp);
                }
                case QUADRUPED -> {
                    float legs = Mth.cos(pos * 0.6662F) * 1.3F * speed;
                    turn(bones, "leg_hr", legs, 0, 0);
                    turn(bones, "leg_hl", -legs, 0, 0);
                    turn(bones, "leg_fr", -legs, 0, 0);
                    turn(bones, "leg_fl", legs, 0, 0);
                }
                case NONE -> {}
            }
        }

        @Override
        public void scaleModelForRender(RenderPassInfo<R> pass, float width, float height) {
            float baby = pass.renderState().isBaby ? 0.55F : 1.0F;
            super.scaleModelForRender(pass, width * baby, height * baby);
        }
    }

    static final class WraithRenderer<R extends LivingEntityRenderState & GeoRenderState> extends Walker<FrostWraith, R> {
        WraithRenderer(EntityRendererProvider.Context context, EntityType<? extends FrostWraith> type) {
            super(context, type, Gait.NONE, 0.0F, true, false);
        }

        @Override
        public void addRenderData(FrostWraith wraith, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(wraith, related, state, partialTick);
            state.addGeckolibData(PHASED, wraith.isPhased());
        }

        @Override
        public int getRenderColor(FrostWraith wraith, @Nullable Void related, float partialTick) {
            int colour = super.getRenderColor(wraith, related, partialTick);
            return wraith.isPhased() ? net.minecraft.util.ARGB.color(70, colour) : colour;
        }

        @Override
        public @Nullable RenderType getRenderType(R state, Identifier texture) {
            return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture);
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            float drift = Math.min(1.0F, pass.renderState().walkAnimationSpeed) * 0.35F; // rags stream behind it
            turn(bones, "skirt", drift, 0, 0);
            turn(bones, "tail", drift, 0, 0);
        }
    }

    /** The crew of the ghost ship: they thin out towards the ground, and all of them when they turn to fog. They shine a little by themselves, as their ship does. */
    static final class SpectreRenderer<T extends Spectre, R extends LivingEntityRenderState & GeoRenderState> extends Walker<T, R> {
        private static final int PALE = 6;

        SpectreRenderer(EntityRendererProvider.Context context, EntityType<? extends T> type) {
            super(context, type, Gait.BIPED, 0.3F, true, true);
        }

        @Override
        public void extractRenderState(T mob, R state, float partialTick) {
            super.extractRenderState(mob, state, partialTick);
            state.lightCoords = LightCoordsUtil.lightCoordsWithEmission(state.lightCoords, PALE);
        }

        @Override
        public int getRenderColor(T mob, @Nullable Void related, float partialTick) {
            int colour = super.getRenderColor(mob, related, partialTick);
            return mob.isFog() ? net.minecraft.util.ARGB.color(80, colour) : colour;
        }

        @Override
        public @Nullable RenderType getRenderType(R state, Identifier texture) {
            return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture);
        }
    }

    /** Comes up behind people's backs, and has to be on time when they turn round: so it is reckoned with even while nobody looks. */
    static final class BuriedRenderer<R extends LivingEntityRenderState & GeoRenderState> extends Walker<BuriedOne, R> {
        private static final int PALE = 5;

        BuriedRenderer(EntityRendererProvider.Context context, EntityType<? extends BuriedOne> type) {
            super(context, type, Gait.NONE, 0.0F, false, false);
        }

        @Override protected boolean affectedByCulling(BuriedOne one) { return false; }

        @Override
        public void extractRenderState(BuriedOne one, R state, float partialTick) {
            super.extractRenderState(one, state, partialTick);
            state.lightCoords = LightCoordsUtil.lightCoordsWithEmission(state.lightCoords, PALE);
            state.xRot = state.yRot = 0;
        }

        @Override
        public @Nullable RenderType getRenderType(R state, Identifier texture) {
            return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture);
        }
    }

    static final class GoblinRenderer<R extends LivingEntityRenderState & GeoRenderState> extends Walker<SnowballGoblin, R> {
        GoblinRenderer(EntityRendererProvider.Context context, EntityType<? extends SnowballGoblin> type) {
            super(context, type, Gait.BIPED, 0.3F, true, false);
        }

        @Override
        public void addRenderData(SnowballGoblin goblin, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(goblin, related, state, partialTick);
            state.addGeckolibData(LADEN, goblin.hasLoot());
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            boolean laden = Boolean.TRUE.equals(pass.renderState().getGeckolibData(LADEN));
            show(bones, "snowball", !laden);
            if (laden) bones.ifPresent("sack", b -> b.setScale(1.35F, 1.35F, 1.35F));
        }
    }

    /** A brute whose ice comes off. */
    static final class ForemanRenderer<R extends LivingEntityRenderState & GeoRenderState> extends Walker<GlacialForeman, R> {
        private static final String[] PLATES = {"ice_torso", "ice_head", "ice_arm_r", "ice_arm_l", "ice_leg_r", "ice_leg_l"};

        ForemanRenderer(EntityRendererProvider.Context context, EntityType<? extends GlacialForeman> type) {
            super(context, type, Gait.HEAVY, 1.0F, true, false);
        }

        @Override
        public void addRenderData(GlacialForeman foreman, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(foreman, related, state, partialTick);
            state.addGeckolibData(ARMOURED, foreman.armoured());
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            boolean on = !Boolean.FALSE.equals(pass.renderState().getGeckolibData(ARMOURED));
            for (String plate : PLATES) show(bones, plate, on);
        }
    }

    static final class ReindeerRenderer<R extends LivingEntityRenderState & GeoRenderState> extends Walker<Reindeer, R> {
        ReindeerRenderer(EntityRendererProvider.Context context, EntityType<? extends Reindeer> type) {
            super(context, type, Gait.QUADRUPED, 0.7F, true, false);
        }

        @Override
        public void addRenderData(Reindeer deer, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(deer, related, state, partialTick);
            state.addGeckolibData(TAMED, deer.isTamed());
            state.addGeckolibData(SADDLED, deer.isSaddled());
            state.addGeckolibData(RED_NOSE, deer.hasRedNose());
            state.addGeckolibData(REARING, deer.getStandAnim(partialTick));
            Minecraft mc = Minecraft.getInstance();
            state.addGeckolibData(OWN_MOUNT, mc.options.getCameraType().isFirstPerson() && deer.getFirstPassenger() != null
                && deer.getFirstPassenger() == mc.getCameraEntity());
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            boolean red = Boolean.TRUE.equals(state.getGeckolibData(RED_NOSE));
            show(bones, "nose_red", red);
            show(bones, "nose_black", !red);
            show(bones, "antler_r", !state.isBaby);
            show(bones, "antler_l", !state.isBaby);
            show(bones, "collar", Boolean.TRUE.equals(state.getGeckolibData(TAMED)));
            show(bones, "saddle", Boolean.TRUE.equals(state.getGeckolibData(SADDLED)));
            if (Boolean.TRUE.equals(state.getGeckolibData(OWN_MOUNT))) {
                // From the saddle the antlers would fill the screen: the deer lowers its head and the rider looks over it.
                turn(bones, "neck", 0.85F, 0, 0);
                turn(bones, "head", -0.45F, 0, 0);
                turn(bones, "antler_r", 0, 0, -0.2F);
                turn(bones, "antler_l", 0, 0, 0.2F);
                bones.ifPresent("antler_r", b -> b.setScale(0.75F, 0.75F, 0.75F));
                bones.ifPresent("antler_l", b -> b.setScale(0.75F, 0.75F, 0.75F));
            }
            Float rearing = state.getGeckolibData(REARING);
            if (rearing != null && rearing > 0.0F) {
                // Rear up around the hind hooves, forelegs pawing the air.
                float r = rearing;
                bones.ifPresent("root", b -> b.setRotX(b.getRotX() + 0.5F * r).setTranslateY(b.getTranslateY() + 4.5F * r));
                turn(bones, "leg_hr", 0.5F * r, 0, 0);
                turn(bones, "leg_hl", 0.5F * r, 0, 0);
                turn(bones, "leg_fr", -0.9F * r, 0, 0);
                turn(bones, "leg_fl", -0.6F * r, 0, 0);
            }
        }
    }

    static final class LlamaRenderer<R extends LivingEntityRenderState & GeoRenderState> extends Walker<FestiveLlama, R> {
        LlamaRenderer(EntityRendererProvider.Context context, EntityType<? extends FestiveLlama> type) {
            super(context, type, Gait.QUADRUPED, 0.6F, false, false);
        }

        @Override
        public void addRenderData(FestiveLlama llama, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(llama, related, state, partialTick);
            state.addGeckolibData(CHESTED, llama.hasChest());
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            show(bones, "packs", Boolean.TRUE.equals(pass.renderState().getGeckolibData(CHESTED)));
        }
    }
}
