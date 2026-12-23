package dev.frostbound.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;

/** A grain of light that sways down from a giant bellflower and goes out on the ground. */
final class PollenParticle extends SingleQuadParticle {
    private final float phase;

    PollenParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites) {
        super(level, x, y, z, sprites.get(level.getRandom()));
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        gravity = 0.0F;
        friction = 1.0F;
        quadSize = 0.03F + random.nextFloat() * 0.045F;
        lifetime = 110 + random.nextInt(90);
        phase = random.nextFloat() * Mth.TWO_PI;
    }

    @Override
    public void tick() {
        super.tick();
        xd = 0.008 * Mth.sin(phase + age * 0.09F);
        zd = 0.008 * Mth.cos(phase + age * 0.07F);
        if (onGround && age < lifetime - 16) age = lifetime - 16;
    }

    @Override public float getQuadSize(float partial) { return quadSize * Math.min(1.0F, (lifetime - age - partial) / 16); }
    @Override protected int getLightCoords(float partial) { return LightCoordsUtil.FULL_BRIGHT; }
    @Override protected Layer getLayer() { return Layer.OPAQUE; }
}
