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
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> STEAM =
        PARTICLES.register("steam", () -> new SimpleParticleType(true));

    private ModParticles() {}
}
