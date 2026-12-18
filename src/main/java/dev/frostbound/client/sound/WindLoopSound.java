package dev.frostbound.client.sound;

import java.util.function.DoubleSupplier;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** A non-positional looping ambience whose volume follows a supplier and that ends itself when it falls silent. */
public final class WindLoopSound extends AbstractTickableSoundInstance {
    private final DoubleSupplier targetVolume;
    private final DoubleSupplier alive;

    public WindLoopSound(SoundEvent event, DoubleSupplier targetVolume, DoubleSupplier alive) {
        super(event, SoundSource.WEATHER, SoundInstance.createUnseededRandom());
        this.targetVolume = targetVolume;
        this.alive = alive;
        this.looping = true;
        this.delay = 0;
        this.relative = true;
        this.attenuation = SoundInstance.Attenuation.NONE;
        this.volume = 0.01F;
    }

    @Override
    public void tick() {
        if (alive.getAsDouble() <= 0.001) {
            stop();
            return;
        }
        float target = (float) Math.clamp(targetVolume.getAsDouble(), 0.0, 1.0);
        // ease so stepping through a door muffles smoothly
        this.volume += (Math.max(0.001F, target) - this.volume) * 0.15F;
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }
}
