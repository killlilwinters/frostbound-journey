package dev.frostbound.client.sound;

import java.util.concurrent.CompletableFuture;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** One piece of music, going round until it is asked to leave. Two of them crossing keep the same loudness all the way. */
final class MusicVoice extends AbstractTickableSoundInstance {
    final String track;
    /** How far it may rise, 0 to 1. */
    float loudness;
    private float level, step;
    private float duck = 1.0F, duckTarget = 1.0F;
    private volatile double edge;
    private int age;

    MusicVoice(String track, SoundEvent event, float loudness, int fade, double edge) {
        super(event, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
        this.track = track;
        this.loudness = loudness;
        this.step = 1.0F / fade;
        this.edge = edge;
        this.looping = true;
        this.delay = 0;
        this.relative = true;
        this.attenuation = SoundInstance.Attenuation.NONE;
        this.volume = 0.0F;
    }

    /** Ticks since it began. */
    int age() { return age; }

    void leave(int ticks) { step = -1.0F / ticks; }

    void comeBack(int ticks) { step = 1.0F / ticks; }

    /** Steps back behind something else, 0 to 1. */
    void duck(float to) { duckTarget = to; }

    /** Everything above this frequency is swallowed on the way to the ear. */
    void muffle(double hertz) { edge = hertz; }

    @Override
    public void tick() {
        age++;
        level = Math.clamp(level + step, 0.0F, 1.0F);
        duck += (duckTarget - duck) * 0.06F;
        volume = (float) Math.sin(level * Math.PI / 2.0) * duck * loudness;
        if (level <= 0.0F && step < 0.0F) stop();
    }

    @Override
    public CompletableFuture<AudioStream> getStream(SoundBufferLibrary buffers, Sound sound, boolean looping) {
        return buffers.getStream(sound.getPath(), looping).thenApply(stream -> new MuffledStream(stream, () -> edge));
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }
}
