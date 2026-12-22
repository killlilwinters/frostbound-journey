package dev.frostbound.party.client;

import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModParticles;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import org.joml.Quaternionf;

/** Sparks off a sparkler and paper from a party popper. */
final class PartyParticles {
    /** Red, green, gold, cream and frost blue, as dull as dyed paper. */
    private static final int[] PAPER = {0xB3403A, 0x4F8A4E, 0xD9A945, 0xE9E1CC, 0x6C9CC0, 0xC97FA0};

    static void init(IEventBus modBus) {
        var providers = DependentDeferredRegister.createParticleProviders(Frostbound.MODID);
        providers.registerSpriteRegistration(ModParticles.GOLDEN_SPARK, sprites -> (type, level, x, y, z, xd, yd, zd, random) -> new Spark(level, x, y, z, xd, yd, zd, sprites));
        providers.registerSpriteRegistration(ModParticles.CONFETTI, sprites -> (type, level, x, y, z, xd, yd, zd, random) -> new Confetti(level, x, y, z, xd, yd, zd, sprites));
        providers.register(modBus);
    }

    /** White hot when it leaves the wire, then gold, then a dull ember. */
    private static final class Spark extends SingleQuadParticle {
        Spark(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites) {
            super(level, x, y, z, sprites.get(level.getRandom()));
            this.xd = xd;
            this.yd = yd;
            this.zd = zd;
            gravity = 0.28F;
            friction = 0.9F;
            quadSize = 0.018F + random.nextFloat() * 0.02F;
            lifetime = 8 + random.nextInt(14);
            tint();
        }

        private void tint() {
            float t = (float) age / lifetime;
            if (t < 0.25F) setColor(1.0F, 0.97F, 0.82F);
            else if (t < 0.65F) setColor(1.0F, 0.80F, 0.38F);
            else setColor(0.86F, 0.48F, 0.18F);
        }

        @Override public void tick() { super.tick(); tint(); }
        @Override public float getQuadSize(float partial) { return quadSize * (1.0F - 0.6F * (age + partial) / lifetime); }
        @Override protected int getLightCoords(float partial) { return LightCoordsUtil.FULL_BRIGHT; }
        @Override protected Layer getLayer() { return Layer.OPAQUE; }
    }

    /** A scrap of paper: thrown hard, it slows at once, tumbles down and lies on the ground for a while. */
    private static final class Confetti extends SingleQuadParticle {
        private final float spinX = (random.nextFloat() - 0.5F) * 0.7F, spinY = (random.nextFloat() - 0.5F) * 0.5F, phase = random.nextFloat() * Mth.TWO_PI;
        private float turnX = random.nextFloat() * Mth.TWO_PI, turnY = random.nextFloat() * Mth.TWO_PI, oldX = turnX, oldY = turnY;

        Confetti(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites) {
            super(level, x, y, z, sprites.get(level.getRandom()));
            this.xd = xd;
            this.yd = yd;
            this.zd = zd;
            gravity = 0.09F;
            friction = 0.86F;
            quadSize = 0.04F + random.nextFloat() * 0.03F;
            lifetime = 90 + random.nextInt(70);
            int colour = PAPER[random.nextInt(PAPER.length)];
            setColor((colour >> 16 & 255) / 255.0F, (colour >> 8 & 255) / 255.0F, (colour & 255) / 255.0F);
        }

        @Override
        public void tick() {
            super.tick();
            oldX = turnX;
            oldY = turnY;
            if (onGround) { turnX = oldX = Mth.HALF_PI; return; }
            turnX += spinX;
            turnY += spinY;
            xd += Mth.sin(age * 0.23F + phase) * 0.0035;
            zd += Mth.cos(age * 0.19F + phase) * 0.0035;
        }

        @Override
        public void extract(QuadParticleRenderState state, Camera camera, float partial) {
            float x = Mth.lerp(partial, oldX, turnX), y = Mth.lerp(partial, oldY, turnY);
            extractRotatedQuad(state, camera, new Quaternionf().rotationYXZ(y, x, 0.0F), partial);
            extractRotatedQuad(state, camera, new Quaternionf().rotationYXZ(y, x + Mth.PI, 0.0F), partial);       // the back of the paper
        }

        @Override public float getQuadSize(float partial) { return quadSize * Math.clamp((lifetime - age - partial) / 12.0F, 0.0F, 1.0F); }
        @Override protected Layer getLayer() { return Layer.OPAQUE; }
    }

    private PartyParticles() {}
}
