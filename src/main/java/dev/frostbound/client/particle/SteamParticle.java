package dev.frostbound.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** A pale puff that swells while it rises off hot ground into freezing air, and is gone before it reaches the ceiling. */
final class SteamParticle extends SingleQuadParticle {
    private static final float DENSITY = 0.24F;
    private final float full;

    private SteamParticle(ClientLevel level, double x, double y, double z, double rise, TextureAtlasSprite sprite, RandomSource random) {
        super(level, x, y, z, sprite);
        full = 0.6F + random.nextFloat() * 0.8F;
        lifetime = 110 + random.nextInt(70);
        hasPhysics = false;
        roll = oRoll = random.nextInt(4) * Mth.HALF_PI;
        xd = (random.nextDouble() - 0.5) * 0.012;
        zd = (random.nextDouble() - 0.5) * 0.012;
        yd = 0.03 + rise + random.nextDouble() * 0.03;
        alpha = 0.0F;
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= lifetime) {
            remove();
            return;
        }
        yd *= 0.992;
        move(xd, yd, zd);
        alpha = DENSITY * Mth.sin(Mth.PI * Mth.sqrt((float) age / lifetime));
    }

    @Override
    public float getQuadSize(float partial) {
        return full * (0.35F + 0.65F * Math.min(1.0F, (age + partial) / lifetime));
    }

    @Override
    public Layer getLayer() {
        return Layer.TRANSLUCENT;
    }

    record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xa, double ya, double za, RandomSource random) {
            return new SteamParticle(level, x, y, z, ya, sprites.get(random), random);
        }
    }
}
