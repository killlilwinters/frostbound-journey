package dev.frostbound.nether;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.level.Level;

/** The bastions' guard: a brute in gilded shoulder plates that no gold will calm. */
public class IcePiglinBrute extends PiglinBrute {
    public IcePiglinBrute(EntityType<? extends IcePiglinBrute> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean is(EntityType<?> type) {
        return type == EntityTypes.PIGLIN_BRUTE || super.is(type);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        NetherMobs.breathe(this);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return NetherSounds.voice("ice_piglin_brute", "ambient");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return NetherSounds.voice("ice_piglin_brute", "hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return NetherSounds.voice("ice_piglin_brute", "death");
    }
}
