package dev.frostbound.client.particle;

import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

/** Client particle providers for the blizzard: wind-driven snow sheets and long wind streaks. */
public final class BlizzardParticles {
    private static final DependentDeferredRegister.ParticleProviders PROVIDERS =
        DependentDeferredRegister.createParticleProviders(Frostbound.MODID);

    static {
        PROVIDERS.registerSpriteRegistration(ModParticles.BLIZZARD_FLAKE, sprites -> new FlakeProvider(sprites));
        PROVIDERS.registerSpriteRegistration(ModParticles.WIND_STREAK, sprites -> new StreakProvider(sprites));
        PROVIDERS.registerSpriteRegistration(ModParticles.DRIFTING_SNOW, sprites -> new DriftProvider(sprites));
        PROVIDERS.registerSpriteRegistration(ModParticles.STEAM, SteamParticle.Provider::new);
        PROVIDERS.registerSpriteRegistration(ModParticles.GEYSER_JET, GeyserParticles::jet);
        PROVIDERS.registerSpriteRegistration(ModParticles.GEYSER_CLOUD, GeyserParticles::cloud);
        PROVIDERS.registerSpriteRegistration(ModParticles.AURORA_GLINT, sprites -> (type, level, x, y, z, xd, yd, zd, random) -> new GlintParticle(level, x, y, z, xd, yd, zd, sprites));
        PROVIDERS.registerSpriteRegistration(ModParticles.HEAVEN_DUST, sprites -> (type, level, x, y, z, xd, yd, zd, random) -> new HeavenDustParticle(level, x, y, z, xd, yd, zd, sprites));
        PROVIDERS.registerSpriteRegistration(ModParticles.SUGAR_DUST, sprites -> (type, level, x, y, z, xd, yd, zd, random) -> new HeavenDustParticle(level, x, y, z, xd, yd, zd, sprites));
        PROVIDERS.registerSpriteRegistration(ModParticles.POLLEN, sprites -> (type, level, x, y, z, xd, yd, zd, random) -> new PollenParticle(level, x, y, z, xd, yd, zd, sprites));
        PROVIDERS.registerSpriteRegistration(ModParticles.ARCHIVE_PAGE, sprites -> (type, level, x, y, z, xd, yd, zd, random) -> new PageParticle(level, x, y, z, xd, yd, zd, sprites));
    }

    private BlizzardParticles() {}

    public static void init(IEventBus modBus) {
        PROVIDERS.register(modBus);
    }

    /** A snowflake riding the wind; it settles and melts away when it lands. */
    static final class Flake extends SingleQuadParticle {
        private final float spin;

        Flake(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites) {
            super(level, x, y, z, sprites.get(level.getRandom()));
            this.xd = xd;
            this.yd = yd;
            this.zd = zd;
            this.gravity = 0.0F;
            this.friction = 1.0F;
            this.quadSize = 0.045F + this.random.nextFloat() * 0.06F;
            this.lifetime = 50 + this.random.nextInt(30);
            this.spin = (this.random.nextFloat() - 0.5F) * 0.3F;
            this.alpha = 0.95F;
            this.setColor(0.94F, 0.97F, 1.0F);
        }

        /** Flakes right before your eyes stay small: they should not hide what is coming through the storm. */
        @Override
        public float getQuadSize(float partial) {
            var viewer = Minecraft.getInstance().player;
            double away = viewer == null ? 9 : Math.sqrt(viewer.getEyePosition(partial).distanceToSqr(this.x, this.y, this.z));
            return this.quadSize * (float) Math.clamp(away / 4.5, 0.2, 1.0);
        }

        @Override
        public void tick() {
            super.tick();
            this.oRoll = this.roll;
            this.roll += this.spin;
            if (this.onGround) {
                this.xd *= 0.2;
                this.zd *= 0.2;
                this.alpha -= 0.12F;
                if (this.alpha <= 0.0F) this.remove();
            } else {
                // a little turbulence
                this.yd += (this.random.nextFloat() - 0.5F) * 0.02F;
            }
            if (this.age > this.lifetime - 10) this.alpha = Math.max(0.0F, this.alpha - 0.09F);
        }

        @Override
        protected Layer getLayer() {
            return Layer.TRANSLUCENT;
        }
    }

    /** A thin white streak whipping across the drifts. */
    static final class Streak extends SingleQuadParticle {
        Streak(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites) {
            super(level, x, y, z, sprites.get(level.getRandom()));
            this.xd = xd;
            this.yd = yd;
            this.zd = zd;
            this.gravity = 0.0F;
            this.friction = 1.0F;
            this.hasPhysics = false;
            this.quadSize = 0.35F + this.random.nextFloat() * 0.45F;
            this.lifetime = 10 + this.random.nextInt(10);
            this.alpha = 0.0F;
        }

        @Override
        public void tick() {
            super.tick();
            float t = (float) this.age / this.lifetime;
            this.alpha = 0.38F * (float) Math.sin(Math.PI * Math.min(1.0F, t));
        }

        @Override
        protected Layer getLayer() {
            return Layer.TRANSLUCENT;
        }
    }

    record FlakeProvider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xd, double yd, double zd, RandomSource random) {
            return new Flake(level, x, y, z, xd, yd, zd, sprites);
        }
    }

    record DriftProvider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xd, double yd, double zd, RandomSource random) {
            if (!level.canSeeSky(BlockPos.containing(x, y, z))) return null;
            Flake flake = new Flake(level, x, y, z, (random.nextFloat() - 0.5F) * 0.05, -0.05 - random.nextFloat() * 0.04, (random.nextFloat() - 0.5F) * 0.05, sprites);
            flake.scale(0.7F);
            flake.setLifetime(90 + random.nextInt(60));
            return flake;
        }
    }

    record StreakProvider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xd, double yd, double zd, RandomSource random) {
            return new Streak(level, x, y, z, xd, yd, zd, sprites);
        }
    }
}
