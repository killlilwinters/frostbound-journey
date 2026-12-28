package dev.frostbound.wild.tundra;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.google.common.reflect.TypeToken;
import dev.frostbound.Frostbound;
import dev.frostbound.entity.client.GeoRenderers;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jspecify.annotations.Nullable;

/** How they are drawn, and how the world looks from inside a sack. Only ever loaded on a client. */
public final class TundraLooks {
    private static final DataTicket<Integer> WRAP = DataTicket.create("frostbound_parcel_wrap", Integer.class), SLITS = DataTicket.create("frostbound_sack_slits", Integer.class);
    private static final DataTicket<Boolean> LADEN = DataTicket.create("frostbound_sack_laden", Boolean.class), BUSY = DataTicket.create("frostbound_sack_busy", Boolean.class);
    private static final ContextKey<Boolean> INSIDE = new ContextKey<>(Frostbound.id("in_the_sack"));
    private static final List<Identifier> SACK = IntStream.range(0, Sackbearer.HOLDS).mapToObj(k -> Frostbound.id("textures/misc/in_the_sack_" + k + ".png")).toList();

    private TundraLooks() {}

    public static void register(DependentDeferredRegister.EntityRenderers renderers) {
        renderers.registerRenderer(TundraLife.PARCEL_GOOSE, GooseRenderer::new);
        renderers.registerRenderer(TundraLife.GOOSE_PARCEL, ParcelRenderer::new);
        renderers.registerRenderer(TundraLife.SACKBEARER, SackbearerRenderer::new);
        var bus = ModLoadingContext.get().getActiveContainer().getEventBus();
        if (bus == null) return;
        bus.addListener((RegisterHudLayersEvent event) -> event.registerAbove(VanillaHudLayers.CAMERA_OVERLAYS, Frostbound.id("in_the_sack"), TundraLooks::cloth));
        bus.addListener((RegisterRenderStateModifiersEvent event) -> event.registerEntityModifier(new TypeToken<LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?>>() {}, TundraLooks::inside));
        NeoForge.EVENT_BUS.addListener(RenderLivingEvent.Pre.class, event -> { if (event.getRenderState().getRenderData(INSIDE) != null) event.setCanceled(true); });
    }

    /** Whoever is in the sack is not to be seen. But they do not vanish: they are drawn into it, and they come out of it, smaller the deeper they are in. */
    private static void inside(LivingEntity one, LivingEntityRenderState state) {
        float seen = Sackbearer.seen(one, state.partialTick);
        if (seen >= 1) return;
        if (seen <= 0) {
            state.setRenderData(INSIDE, true);
            return;
        }
        Vec3 at = one.getVehicle() instanceof Sackbearer bearer ? bearer.onTheWayIn(one, seen, state.partialTick) : null;
        if (at != null) {
            state.x = at.x;
            state.y = at.y;
            state.z = at.z;
        }
        state.scale *= 0.2F + 0.8F * seen;
    }

    /** Coarse cloth before one's eyes, swaying with every step. Each tear lets in a little more of the night. */
    private static void cloth(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.options.getCameraType().isFirstPerson() || !(mc.player.getVehicle() instanceof Sackbearer bearer)) return;
        float sway = bearer.tickCount + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        int w = g.guiWidth(), h = g.guiHeight(), room = w / 24, dx = Math.round(Mth.sin(sway * 0.31F) * room * 0.8F), dy = Math.round(Mth.sin(sway * 0.62F) * room * 0.5F);
        g.blit(GuiPipeline.TEXTURED, SACK.get(Math.clamp(bearer.tears(), 0, SACK.size() - 1)), dx - room, dy - room, 0.0F, 0.0F, w + room * 2, h + room * 2, w + room * 2, h + room * 2, ARGB.white(1));
    }

    /** It waddles: every step goes through the whole goose, and the head stays where it is. */
    private static final class GooseRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<ParcelGoose, R> {
        GooseRenderer(EntityRendererProvider.Context context) { super(context, TundraLife.PARCEL_GOOSE.get(), Gait.NONE, 0.35F, false, false); }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            float pos = state.walkAnimationPos * 1.1F, speed = Math.min(1, state.walkAnimationSpeed * 1.3F);
            GeoRenderers.turn(bones, "leg_r", Mth.cos(pos) * 0.85F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_l", -Mth.cos(pos) * 0.85F * speed, 0, 0);
            GeoRenderers.turn(bones, "body", 0, 0, Mth.sin(pos) * 0.13F * speed);
            GeoRenderers.turn(bones, "neck", Mth.cos(pos * 2) * 0.08F * speed, 0, -Mth.sin(pos) * 0.13F * speed);
            GeoRenderers.turn(bones, "tail", 0, Mth.sin(pos - 0.6F) * 0.3F * speed, 0);
        }
    }

    private static final class ParcelRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<GooseParcel, R> {
        ParcelRenderer(EntityRendererProvider.Context context) {
            super(context, TundraLife.GOOSE_PARCEL.get());
            shadowRadius = 0.25F;
        }

        @Override public void addRenderData(GooseParcel parcel, @Nullable Void related, R state, float partialTick) { state.addGeckolibData(WRAP, parcel.wrap()); }

        @Override public Identifier getTextureLocation(R state) {
            Integer wrap = state.getGeckolibData(WRAP);
            return Frostbound.id("textures/entity/goose_parcel_" + GooseParcel.WRAPS.get(wrap == null ? 0 : wrap) + ".png");
        }

        @Override protected float calculateYRot(GooseParcel parcel, float yHeadRot, float partialTick) { return parcel.getYRot(partialTick); }
    }

    private static final class SackbearerRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoRenderers.Walker<Sackbearer, R> {
        SackbearerRenderer(EntityRendererProvider.Context context) { super(context, TundraLife.SACKBEARER.get(), Gait.NONE, 0.55F, true, false); }

        /** One does not see from outside who carries one. */
        @Override
        public boolean shouldRender(Sackbearer one, Frustum culler, double x, double y, double z, float partialTick) {
            Minecraft mc = Minecraft.getInstance();
            return !(mc.player != null && mc.player.getVehicle() == one && mc.options.getCameraType().isFirstPerson()) && super.shouldRender(one, culler, x, y, z, partialTick);
        }

        @Override
        public void addRenderData(Sackbearer one, @Nullable Void related, R state, float partialTick) {
            super.addRenderData(one, related, state, partialTick);
            state.addGeckolibData(SLITS, (one.tears() + 1) / 2);
            state.addGeckolibData(LADEN, one.isLaden());
            state.addGeckolibData(BUSY, one.acts().busy());
        }

        @Override public @Nullable RenderType getRenderType(R state, Identifier texture) { return state.isInvisible ? super.getRenderType(state, texture) : RenderTypes.entityTranslucent(texture); }

        /** It drags its feet, and only one arm swings: the other one holds the sack. */
        @Override
        public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
            super.adjustModelBonesForRender(pass, bones);
            R state = pass.renderState();
            float pos = state.walkAnimationPos * 0.6662F, speed = Math.min(1, state.walkAnimationSpeed);
            GeoRenderers.turn(bones, "leg_r", Mth.cos(pos) * 0.8F * speed, 0, 0);
            GeoRenderers.turn(bones, "leg_l", -Mth.cos(pos) * 0.8F * speed, 0, 0);
            GeoRenderers.turn(bones, "torso", 0.04F * speed, 0, Mth.sin(pos) * 0.05F * speed);
            GeoRenderers.turn(bones, "bag", 0, 0, -Mth.sin(pos - 0.6F) * 0.08F * speed);
            if (!Boolean.TRUE.equals(state.getGeckolibData(BUSY))) {
                GeoRenderers.turn(bones, "arm_l", Mth.cos(pos) * 0.45F * speed, 0, 0);
                if (Boolean.TRUE.equals(state.getGeckolibData(LADEN))) bones.ifPresent("bag", b -> b.setScale(1.14F, 1.1F, 1.14F));
            }
            int slits = state.getGeckolibData(SLITS) instanceof Integer n ? n : 0;
            for (int k = 0; k < Math.min(3, slits); k++) bones.ifPresent("slit_" + k, b -> b.setScale(1, 1, 1));
        }
    }
}
