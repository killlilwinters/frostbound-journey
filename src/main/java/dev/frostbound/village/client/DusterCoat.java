package dev.frostbound.village.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.frostbound.Frostbound;
import dev.frostbound.client.RigMesh;
import dev.frostbound.village.VillageGuards;
import net.minecraft.client.model.animal.golem.IronGolemModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.IronGolemRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.IronGolemRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/** Hat, coat and belt over vanilla's iron golem, drawn as one more layer on it. The rig is tools/villagers/duster.py. */
final class DusterCoat extends RenderLayer<IronGolemRenderState, IronGolemModel> {
    private static final ContextKey<Boolean> WORN = new ContextKey<>(Frostbound.id("duster_coat"));
    private static final ModelLayerLocation LAYER = new ModelLayerLocation(Frostbound.id("duster_coat"), "main");
    private static final Identifier TEXTURE = Frostbound.id("textures/entity/iron_golem/duster_coat.png");
    private final Clothes clothes;

    private DusterCoat(RenderLayerParent<IronGolemRenderState, IronGolemModel> golem, ModelPart root) {
        super(golem);
        clothes = new Clothes(root);
    }

    static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions e) -> e.registerLayerDefinition(LAYER, () -> RigMesh.load("duster_coat")));
        modBus.addListener((EntityRenderersEvent.AddLayers e) -> {
            if (e.getRenderer(EntityTypes.IRON_GOLEM) instanceof IronGolemRenderer renderer) renderer.addLayer(new DusterCoat(renderer, e.getEntityModels().bakeLayer(LAYER)));
        });
        modBus.addListener((RegisterRenderStateModifiersEvent e) -> e.<IronGolem, IronGolemRenderState>registerEntityModifier(IronGolemRenderer.class, (golem, state) -> {
            if (golem.getExistingData(VillageGuards.DUSTER).orElse(false)) state.setRenderData(WORN, true);
        }));
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector to, int light, IronGolemRenderState state, float yRot, float xRot) {
        if (state.isInvisible || state.getRenderData(WORN) == null) return;
        renderColoredCutoutModel(clothes, TEXTURE, pose, to, light, state, -1, 2);
    }

    /** It moves with the golem's own bones. The tails of the coat give way to the legs, but not all the way. */
    private static final class Clothes extends IronGolemModel {
        private final ModelPart rightLeg, leftLeg, rightTail, leftTail;

        Clothes(ModelPart root) {
            super(root);
            rightLeg = root.getChild("right_leg");
            leftLeg = root.getChild("left_leg");
            rightTail = root.getChild("body").getChild("right_tail");
            leftTail = root.getChild("body").getChild("left_tail");
        }

        @Override
        public void setupAnim(IronGolemRenderState state) {
            super.setupAnim(state);
            rightTail.xRot = rightLeg.xRot * 0.62F;
            leftTail.xRot = leftLeg.xRot * 0.62F;
        }
    }
}
