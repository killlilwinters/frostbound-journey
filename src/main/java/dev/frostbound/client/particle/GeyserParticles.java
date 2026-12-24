package dev.frostbound.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.GeyserPlumeParticle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.GeyserParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;

/** The peppermint geysers: the plume of the sulfur springs, lit from below by the glowing water it is made of, and clouds that hang about for a while. */
final class GeyserParticles {
    private GeyserParticles() {}

    static ParticleProvider<SimpleParticleType> jet(SpriteSet sprites) {
        return (type, level, x, y, z, high, unused, unused2, random) -> new Jet(level, x, y, z, Math.max(1, (int) Math.round((high + 1) / 5)), sprites);
    }

    static ParticleProvider<SimpleParticleType> cloud(SpriteSet sprites) {
        return (type, level, x, y, z, xd, yd, zd, random) -> new Cloud(level, x, y, z, xd, yd, zd, sprites, random);
    }

    private static int lit(int coords, int least) {
        return LightCoordsUtil.pack(Math.max(LightCoordsUtil.block(coords), least), LightCoordsUtil.sky(coords));
    }

    private static final class Jet extends GeyserPlumeParticle {
        Jet(ClientLevel level, double x, double y, double z, int size, SpriteSet sprites) {
            super(level, x, y, z, 0, 0, 0, new GeyserParticleOptions(ParticleTypes.GEYSER_PLUME, size), sprites);
        }

        @Override
        protected int getLightCoords(float partial) {
            return lit(super.getLightCoords(partial), 14);
        }
    }

    private static final class Cloud extends SingleQuadParticle {
        private final SpriteSet sprites;
        private final float full;

        Cloud(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites, RandomSource random) {
            super(level, x, y, z, sprites.first());
            this.sprites = sprites;
            this.xd = xd;
            this.yd = yd;
            this.zd = zd;
            this.friction = 0.975F;
            this.gravity = 0;
            this.hasPhysics = false;
            this.lifetime = 45 + random.nextInt(50);
            this.full = 0.45F + random.nextFloat() * 0.55F;
            this.quadSize = this.full * 0.5F;
            float tone = 0.86F + random.nextFloat() * 0.14F;
            setColor(tone * 0.97F, tone, tone);
            this.setSpriteFromAge(sprites);
        }

        @Override
        public void tick() {
            super.tick();
            double t = this.age / (double) this.lifetime;
            this.quadSize = this.full * (float) (t < 0.25 ? 0.5 + 2 * t : 1.0);
            this.setSpriteFromAge(this.sprites);
        }

        @Override
        protected SingleQuadParticle.Layer getLayer() {
            return SingleQuadParticle.Layer.OPAQUE;
        }

        @Override
        protected int getLightCoords(float partial) {
            return lit(super.getLightCoords(partial), 9);
        }
    }
}
