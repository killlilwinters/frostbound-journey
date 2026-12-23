package dev.frostbound.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;

/** A small four-pointed star, cyan, gold or violet, that opens, hangs in the air and closes again. */
final class GlintParticle extends SingleQuadParticle {
    GlintParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites) {
        super(level, x, y, z, sprites.get(level.getRandom()));
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        gravity = 0.0F;
        friction = 0.9F;
        quadSize = 0.05F + random.nextFloat() * 0.07F;
        lifetime = 22 + random.nextInt(20);
    }

    @Override public float getQuadSize(float partial) { return quadSize * Mth.sin(Mth.PI * Math.min(1.0F, (age + partial) / lifetime)); }
    @Override protected int getLightCoords(float partial) { return LightCoordsUtil.FULL_BRIGHT; }
    @Override protected Layer getLayer() { return Layer.OPAQUE; }
}
