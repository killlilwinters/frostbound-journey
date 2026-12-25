package dev.frostbound.village.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.frostbound.Frostbound;
import dev.frostbound.village.VillageLife;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.npc.VillagerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/** Villagers hold things flat in front of them, as if to sell them. A child holds a lollipop upright and close to the mouth, or it would not be a lollipop. */
final class LollipopLayer extends RenderLayer<VillagerRenderState, VillagerModel> {
    private static final ContextKey<ItemStackRenderState> LOLLIPOP = new ContextKey<>(Frostbound.id("lollipop"));

    private LollipopLayer(RenderLayerParent<VillagerRenderState, VillagerModel> villager) { super(villager); }

    static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.AddLayers e) -> {
            if (e.getRenderer(EntityTypes.VILLAGER) instanceof VillagerRenderer renderer) renderer.addLayer(new LollipopLayer(renderer));
        });
        modBus.addListener((RegisterRenderStateModifiersEvent e) -> e.<Villager, VillagerRenderState>registerEntityModifier(VillagerRenderer.class, (villager, state) -> {
            if (!villager.isBaby() || !villager.getOffhandItem().is(VillageLife.SWEETS)) return;
            ItemStackRenderState held = new ItemStackRenderState();
            Minecraft.getInstance().getItemModelResolver().updateForLiving(held, villager.getOffhandItem(), ItemDisplayContext.NONE, villager);
            state.setRenderData(LOLLIPOP, held);
        }));
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector to, int light, VillagerRenderState state, float yRot, float xRot) {
        ItemStackRenderState held = state.getRenderData(LOLLIPOP);
        if (held == null || held.isEmpty() || state.isInvisible) return;
        pose.pushPose();
        // now and then it goes to the mouth
        float lick = Math.max(0, (float) Math.sin(state.ageInTicks * 0.16F)) * 0.6F;
        pose.translate(1.7F / 16, (17.6F - lick) / 16, -5.4F / 16);
        pose.rotate(Axis.XP, (float) Math.PI + 0.16F);
        pose.rotate(Axis.ZP, (float) Math.PI / 4 - 0.22F);                          // the picture of it lies on its side
        pose.scale(0.46F, 0.46F, 0.46F);
        held.submit(pose, to, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
        pose.popPose();
    }
}
