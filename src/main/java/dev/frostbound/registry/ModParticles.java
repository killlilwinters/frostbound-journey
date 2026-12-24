package dev.frostbound.registry;

import dev.frostbound.Frostbound;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, Frostbound.MODID);

    /** Wind-driven snow for blizzards. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLIZZARD_FLAKE =
        PARTICLES.register("blizzard_flake", () -> new SimpleParticleType(true));
    /** Long horizontal wind streaks whipping across the drifts. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> WIND_STREAK =
        PARTICLES.register("wind_streak", () -> new SimpleParticleType(true));

    /** Snow on still air. It only falls under the open sky, never through a roof. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> DRIFTING_SNOW =
        PARTICLES.register("drifting_snow", () -> new SimpleParticleType(false));

    /** Pale puffs over the lava of the Frozen Nether. */
    /** What rises in the light of a solstice glade. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> HEAVEN_DUST = PARTICLES.register("heaven_dust", () -> new SimpleParticleType(true));
    /** Spun sugar in the air of the cloud reefs. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SUGAR_DUST = PARTICLES.register("sugar_dust", () -> new SimpleParticleType(false));
    /** The white core of an eruption; the x speed it is given is the height it goes up to. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GEYSER_JET = PARTICLES.register("geyser_jet", () -> new SimpleParticleType(true));
    /** A cloud that comes loose from it and drifts off. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GEYSER_CLOUD = PARTICLES.register("geyser_cloud", () -> new SimpleParticleType(true));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> STEAM =
        PARTICLES.register("steam", () -> new SimpleParticleType(true));

    /** Off the tip of a sparkler. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GOLDEN_SPARK =
        PARTICLES.register("golden_spark", () -> new SimpleParticleType(false));

    /** Paper from a party popper, or thrown by the clock at midnight. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CONFETTI =
        PARTICLES.register("confetti", () -> new SimpleParticleType(true));

    /** Starlight that comes off Aurora Star ore. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> AURORA_GLINT =
        PARTICLES.register("aurora_glint", () -> new SimpleParticleType(false));

    /** Shining pollen that sinks from a giant bellflower to the ground. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> POLLEN =
        PARTICLES.register("pollen", () -> new SimpleParticleType(false));

    /** A leaf of old paper that floats up out of the archives, still shining a little with what was written on it. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ARCHIVE_PAGE =
        PARTICLES.register("archive_page", () -> new SimpleParticleType(false));

    private ModParticles() {}
}
