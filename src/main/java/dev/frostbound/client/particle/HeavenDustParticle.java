package dev.frostbound.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;

/** A grain of gold on its way up the light of a Solstice Glade. It sways a little, twinkles, and is gone before it gets anywhere. */
final class HeavenDustParticle extends SingleQuadParticle {
    private final double climb;
    private final float phase;

    HeavenDustParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites) {
        super(level, x, y, z, sprites.get(level.getRandom()));
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        climb = yd;
        phase = random.nextFloat() * Mth.TWO_PI;
        gravity = 0.0F;
        friction = 0.98F;
        quadSize = 0.07F + random.nextFloat() * 0.09F;
        lifetime = 70 + random.nextInt(60);
        hasPhysics = false;
    }

    @Override
    public void tick() {
        super.tick();
        yd = climb;
        xd += Mth.sin(age * 0.09F + phase) * 0.0006;
        zd += Mth.cos(age * 0.07F + phase) * 0.0006;
    }

    @Override
    public float getQuadSize(float partial) {
        float t = (age + partial) / lifetime;
        return quadSize * Mth.sin(Mth.PI * Math.min(1.0F, t)) * (0.8F + 0.2F * Mth.sin((age + partial) * 0.35F + phase));
    }

    @Override protected int getLightCoords(float partial) { return LightCoordsUtil.FULL_BRIGHT; }
    @Override protected Layer getLayer() { return Layer.OPAQUE; }
}
