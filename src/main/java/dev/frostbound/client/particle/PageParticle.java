package dev.frostbound.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;

/** A loose leaf on its way up: it sways like something falling, only the other way round. */
final class PageParticle extends SingleQuadParticle {
    private final float phase, sway;

    PageParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites) {
        super(level, x, y, z, sprites.get(level.getRandom()));
        this.xd = xd;
        this.zd = zd;
        gravity = 0.0F;
        friction = 1.0F;
        quadSize = 0.10F + random.nextFloat() * 0.07F;
        lifetime = 160 + random.nextInt(140);
        phase = random.nextFloat() * Mth.TWO_PI;
        sway = 0.35F + random.nextFloat() * 0.35F;
        roll = oRoll = (random.nextFloat() - 0.5F) * 1.4F;
        this.yd = 0.006 + random.nextFloat() * 0.012;
    }

    @Override
    public void tick() {
        super.tick();
        float t = phase + age * 0.055F;
        xd = 0.016 * Mth.sin(t);
        zd = 0.012 * Mth.cos(t * 0.8F);
        oRoll = roll;
        roll += 0.03F * sway * Mth.cos(t);
    }

    @Override public float getQuadSize(float partial) { return quadSize * Math.clamp(Math.min((age + partial) / 14, (lifetime - age - partial) / 24), 0.0F, 1.0F); }
    @Override protected int getLightCoords(float partial) { return LightCoordsUtil.FULL_BRIGHT; }
    @Override protected Layer getLayer() { return Layer.OPAQUE; }
}
