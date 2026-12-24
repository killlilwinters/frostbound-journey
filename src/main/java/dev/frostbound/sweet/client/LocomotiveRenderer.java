package dev.frostbound.sweet.client;

import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.frostbound.Frostbound;
import dev.frostbound.sweet.FestiveLocomotive;
import dev.frostbound.sweet.SweetModule;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/** The engine leans back on a climb, as everything on rails does. Its lamp and its panes are only bright while there is a fire in it. */
final class LocomotiveRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<FestiveLocomotive, R> {
    private static final DataTicket<Boolean> LIT = DataTicket.create("frostbound_lit", Boolean.class);
    private static final Identifier COLD = Frostbound.id("textures/entity/festive_locomotive_cold.png");

    LocomotiveRenderer(EntityRendererProvider.Context context) {
        super(context, SweetModule.FESTIVE_LOCOMOTIVE_TYPE.get());
        shadowRadius = 0.7F;
        withRenderLayer(new AutoGlowingGeoLayer<>(this) {
            @Override
            protected @Nullable RenderType getRenderType(R state) {
                return lit(state) ? super.getRenderType(state) : null;
            }
        });
    }

    private static boolean lit(GeoRenderState state) {
        return Boolean.TRUE.equals(state.getGeckolibData(LIT));
    }

    @Override
    public void addRenderData(FestiveLocomotive engine, @Nullable Void related, R state, float partialTick) {
        super.addRenderData(engine, related, state, partialTick);
        state.addGeckolibData(LIT, engine.lit());
    }

    @Override
    public Identifier getTextureLocation(R state) {
        return lit(state) ? super.getTextureLocation(state) : COLD;
    }

    @Override
    protected void applyRotations(RenderPassInfo<R> pass, PoseStack pose, float scale) {
        super.applyRotations(pass, pose, scale);
        pose.rotateDegrees(Axis.XP, -pass.renderState().getOrDefaultGeckolibData(DataTickets.ENTITY_PITCH, 0.0F));
    }
}
