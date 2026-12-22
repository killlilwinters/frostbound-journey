package dev.frostbound.nether;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.cubemob.MagmaCube;
import net.minecraft.world.level.Level;

/** A magma cube frozen to slate, with a dim cyan core. It still drops magma cream. */
public class CryoSlime extends MagmaCube {
    public CryoSlime(EntityType<? extends CryoSlime> type, Level level) {
        super(type, level);
    }

    @Override
    protected ParticleOptions getParticleType() {
        return ParticleTypes.SNOWFLAKE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return NetherSounds.voice("cryo_slime", "hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return NetherSounds.voice("cryo_slime", "death");
    }
}
