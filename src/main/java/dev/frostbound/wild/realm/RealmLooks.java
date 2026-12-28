package dev.frostbound.wild.realm;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.ItemInHandGeoLayer;
import com.geckolib.util.RenderUtil;
import com.google.common.reflect.TypeToken;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.frostbound.Frostbound;
import dev.frostbound.entity.client.GeoRenderers;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jspecify.annotations.Nullable;

/** How they are drawn. Only ever loaded on a client. */
public final class RealmLooks {
    private static final DataTicket<Integer> STAGE = DataTicket.create("frostbound_stoat_stage", Integer.class), PRIZE = DataTicket.create("frostbound_stoat_prize", Integer.class),
        CRACKS = DataTicket.create("frostbound_rimecracker_cracks", Integer.class);
    private static final DataTicket<Boolean> GREEN = DataTicket.create("frostbound_stoat_green", Boolean.class), BUSY = DataTicket.create("frostbound_rimecracker_busy", Boolean.class),
        BARE = DataTicket.create("frostbound_thawed_bare", Boolean.class);
    private static final Identifier GREEN_SOCK = Frostbound.id("textures/entity/stocking_stoat_green.png");
    private static final List<String> PRIZES = List.of("prize_candy", "prize_coin", "prize_walnut");

    private RealmLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(RealmLife.STOCKING_STOAT, StoatRenderer::new);
        renderers.registerRenderer(RealmLife.RIMECRACKER, CrackerRenderer::new);
        renderers.registerRenderer(RealmLife.THAWED_GUARD, ThawedRenderer::new);
        NeoForge.EVENT_BUS.addListener((RenderHandEvent event) -> {
            Player own = Minecraft.getInstance().player;
            if (own != null && Bitten.seems(own, event.getItemStack())) event.setCanceled(true);
        });
        var bus = ModLoadingContext.get().getActiveContainer().getEventBus();
        if (bus != null) bus.addListener((RegisterRenderStateModifiersEvent event) -> event.registerEntityModifier(new TypeToken<LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?>>() {}, RealmLooks::disarmed));
    }

    /** What a nutcracker has between his teeth is not in anybody's hand. */
    private static void disarmed(LivingEntity one, LivingEntityRenderState state) {
        if (!(one instanceof Player player) || !(state instanceof ArmedEntityRenderState armed) || !Bitten.seems(player, player.getMainHandItem())) return;
        armed.getMainHandItemState().clear();
        if (armed.mainArm == HumanoidArm.RIGHT) armed.rightArmPose = net.minecraft.client.model.HumanoidModel.ArmPose.EMPTY;
        else armed.leftArmPose = net.minecraft.client.model.HumanoidModel.ArmPose.EMPTY;
    }

    private static final class StoatRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<StockingStoat, R> {
        StoatRenderer(EntityRendererProvider.Context context) { super(context, RealmLife.STOCKING_STOAT.get(), Gait.NONE, 0.25F, false, false); }

        @Override
        public void addRenderData(StockingStoat stoat, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(stoat, related, state, partialTick);
            state.addGeckolibData(STAGE, stoat.stage());
            state.addGeckolibData(PRIZE, stoat.prize());
            state.addGeckolibData(GREEN, stoat.green());
        }

        @Override public Identifier getTextureLocation(R state) { return Boolean.TRUE.equals(state.getGeckolibData(GREEN)) ? GREEN_SOCK : super.getTextureLocation(state); }

        /** It bounds: both forelegs, then both hind legs, and the back goes up and down over them. */
        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            int stage = state.getGeckolibData(STAGE) instanceof Integer n ? n : 0;
            if (stage != StockingStoat.INSIDE) {
                super.adjustModelBonesForRender(pass, bones);
                float pos = state.walkAnimationPos * 0.9F, speed = Math.min(1, state.walkAnimationSpeed * 1.4F), fore = Mth.cos(pos) * 0.9F * speed, hind = -Mth.cos(pos - 0.5F) * 0.9F * speed;
                GeoRenderers.turn(bones, "leg_fr", fore, 0, 0);
                GeoRenderers.turn(bones, "leg_fl", Mth.cos(pos - 0.25F) * 0.9F * speed, 0, 0);
                GeoRenderers.turn(bones, "leg_hr", hind, 0, 0);
                GeoRenderers.turn(bones, "leg_hl", -Mth.cos(pos - 0.75F) * 0.9F * speed, 0, 0);
                GeoRenderers.turn(bones, "body", Mth.sin(pos) * 0.12F * speed, 0, 0);
                GeoRenderers.turn(bones, "tail", -Mth.sin(pos - 0.6F) * 0.25F * speed, 0, 0);
            }
            int prize = state.getGeckolibData(PRIZE) instanceof Integer n ? n : 0;
            if (prize == 0) return;
            bones.ifPresent("prize_candy", candy -> {                                                                  // the animations only know of the candy
                float x = candy.getScaleX(), y = candy.getScaleY(), z = candy.getScaleZ();
                bones.ifPresent(PRIZES.get(prize), other -> other.setScale(x, y, z));
                candy.setScale(0, 0, 0);
            });
        }
    }

    private static final class CrackerRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<Rimecracker, R> {
        CrackerRenderer(EntityRendererProvider.Context context) {
            super(context, RealmLife.RIMECRACKER.get(), Gait.NONE, 0.5F, false, false);
            withRenderLayer(new Teeth<>(context, this));
        }

        @Override protected float getDeathMaxRotation(GeoRenderState state) { return 0; }

        @Override
        public void addRenderData(Rimecracker one, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(one, related, state, partialTick);
            state.addGeckolibData(CRACKS, one.cracks());
            state.addGeckolibData(BUSY, one.acts().busy());
        }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        /** Stiff knees, and the whole of him tilts from one foot to the other. There is ice in every joint. His steps are as long as the way he goes with them. */
        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            R state = pass.renderState();
            boolean busy = Boolean.TRUE.equals(state.getGeckolibData(BUSY));
            GeoRenderers.turn(bones, "head", busy ? 0 : state.xRot * 0.5F * Mth.DEG_TO_RAD, busy ? 0 : state.yRot * Mth.DEG_TO_RAD, 0);
            float pos = state.walkAnimationPos, speed = Math.min(1, state.walkAnimationSpeed * 2.4F);
            GeoRenderers.turn(bones, "leg_r", Mth.cos(pos) * 0.5F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_l", -Mth.cos(pos) * 0.5F * speed, 0, 0);
            GeoRenderers.turn(bones, "torso", 0, 0, Mth.sin(pos) * 0.07F * speed);
            if (!busy) {
                GeoRenderers.turn(bones, "arm_r", -Mth.cos(pos) * 0.2F * speed, 0, 0);
                GeoRenderers.turn(bones, "arm_l", Mth.cos(pos) * 0.2F * speed, 0, 0);
            }
            int off = state.getGeckolibData(CRACKS) instanceof Integer n ? n : 0;
            for (int k = 0; k < Rimecracker.PIECES; k++) GeoRenderers.show(bones, "ice_" + k, k >= off);
            GeoRenderers.show(bones, "ice_hat", off < 2);
        }
    }

    /** Across his mouth, by the middle. */
    private static final class Teeth<R extends LivingEntityRenderState & GeoRenderState> extends ItemInHandGeoLayer<Rimecracker, Void, R> {
        Teeth(EntityRendererProvider.Context context, GeoRenderer<Rimecracker, Void, R> renderer) { super(context, renderer, "bite", null); }

        @Override
        protected RenderData renderDataForHand(String bone, HumanoidArm arm, Rimecracker one, R state) {
            return RenderData.item(bone, ItemDisplayContext.NONE, RenderUtil.createRenderStateForItem(one.shown(), itemModelResolver, ItemDisplayContext.NONE, one));
        }

        @Override
        protected void submitItemStackRender(PoseStack pose, GeoBone bone, ItemStackRenderState stack, ItemDisplayContext context, R state, SubmitNodeCollector tasks, int light) {
            pose.pushPose();
            pose.translate(0, 0, -0.12F);
            pose.rotateDegrees(Axis.XP, 90);
            pose.rotateDegrees(Axis.ZP, -45);                                                                        // the point to one side, the grip to the other
            super.submitItemStackRender(pose, bone, stack, context, state, tasks, light);
            pose.popPose();
        }
    }

    private static final class ThawedRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<ThawedGuard, R> {
        ThawedRenderer(EntityRendererProvider.Context context) {
            super(context, RealmLife.THAWED_GUARD.get());
            shadowRadius = 0.5F;
        }

        @Override public void addRenderData(ThawedGuard one, @Nullable Void related, R state, float partialTick) { state.addGeckolibData(BARE, one.isBareheaded()); }

        @Override protected float calculateYRot(ThawedGuard one, float yHeadRot, float partialTick) { return one.getYRot(partialTick); }

        @Override public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) { if (Boolean.TRUE.equals(pass.renderState().getGeckolibData(BARE))) GeoRenderers.show(bones, "hat", false); }
    }
}
