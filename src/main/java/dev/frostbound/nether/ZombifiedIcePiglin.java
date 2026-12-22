package dev.frostbound.nether;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.level.Level;

/** What the cold leaves of a piglin that strays into the Overworld. Peaceful until one of them is hit. */
public class ZombifiedIcePiglin extends ZombifiedPiglin {
    public ZombifiedIcePiglin(EntityType<? extends ZombifiedIcePiglin> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean is(EntityType<?> type) {
        return type == EntityTypes.ZOMBIFIED_PIGLIN || super.is(type);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isAngry() ? super.getAmbientSound() : NetherSounds.voice("zombified_ice_piglin", "ambient");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return NetherSounds.voice("zombified_ice_piglin", "hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return NetherSounds.voice("zombified_ice_piglin", "death");
    }
}
