package dev.frostbound.nether;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** A frostbitten piglin. Gold still calms it and it still barters; its blows leave you {@code chilled} (see {@link NetherMobs}). */
public class IcePiglin extends Piglin {
    public IcePiglin(EntityType<? extends IcePiglin> type, Level level) {
        super(type, level);
    }

    /** Hoglins, brutes and other piglins ask for vanilla's type and should find one of their own. */
    @Override
    public boolean is(EntityType<?> type) {
        return type == EntityTypes.PIGLIN || super.is(type);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        NetherMobs.breathe(this);
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        SoundEvent sound = super.getAmbientSound();
        return sound == SoundEvents.PIGLIN_AMBIENT ? NetherSounds.voice("ice_piglin", "ambient") : sound;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return NetherSounds.voice("ice_piglin", "hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return NetherSounds.voice("ice_piglin", "death");
    }
}
