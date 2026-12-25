package dev.frostbound.gift;

import dev.frostbound.core.ServerTasks;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Old tunes that everybody knows and nobody owns, for the notes a note block can play: F sharp 3 to F sharp 5. A note is a pitch and how many beats it lasts; two pitches with a plus sound together.
 */
public enum Carol {
    JINGLE_BELLS(2.6, "E4-2 E4-2 E4-4 E4-2 E4-2 E4-4 E4-2 G4-2 C4-3 D4-1 E4-8 F4-2 F4-2 F4-3 F4-1 F4-2 E4-2 E4-2 E4-1 E4-1 G4-2 G4-2 F4-2 D4-2 C4+G4-8"),
    DECK_THE_HALLS(2.8, "G4-3 F4-1 E4-2 D4-2 C4-2 D4-2 E4-2 C4-2 D4-1 E4-1 F4-1 D4-1 E4-3 D4-1 C4-2 B3-2 C4-4 D4-3 E4-1 F4-2 D4-2 E4-3 F4-1 G4-2 D4-2 E4-1 F#4-1 G4-2 A4-1 B4-1 C5-2 B4-2 A4-2 G4+B4-6"),
    MERRY_CHRISTMAS(3.0, "D4-2 G4-2 G4-1 A4-1 G4-1 F#4-1 E4-2 E4-2 E4-2 A4-2 A4-1 B4-1 A4-1 G4-1 F#4-2 D4-2 D4-2 B4-2 B4-1 C5-1 B4-1 A4-1 G4-2 E4-2 D4-1 D4-1 E4-2 A4-2 F#4-2 G4+D4-6"),
    CHRISTMAS_TREE(2.2, "D4-4 G4-3 G4-1 G4-4 A4-4 B4-3 B4-1 B4-6 B4-2 A4-2 B4-2 C5-4 F#4-4 A4-4 G4-6 D5-2 D5-2 B4-2 E5-6 D5-2 D5-2 C5-2 C5-6 C5-2 C5-2 A4-2 D5-6 C5-2 C5-2 B4-2 B4+G4-6"),
    SILENT_NIGHT(2.9, "G4-3 A4-1 G4-2 E4-6 G4-3 A4-1 G4-2 E4-6 D5-4 D5-2 B4-6 C5-4 C5-2 G4-6 A4-4 A4-2 C5-3 B4-1 A4-2 G4-3 A4-1 G4-2 E4-6"),
    CAROL_OF_THE_BELLS(3.1, "G4-2 F#4-1 G4-1 E4-2 G4-2 F#4-1 G4-1 E4-2 G4-2 F#4-1 G4-1 E4-2 G4-2 F#4-1 G4-1 E4-2 G4+E4-2 F#4-1 G4-1 E4-2 G4+D4-2 F#4-1 G4-1 E4-2 G4+C4-2 F#4-1 G4-1 E4-2 G4+B3-2 F#4-1 G4-1 E4-2 G4+E4-2 F#4-1 G4-1 E4+B4-6"),
    ALL_YE_FAITHFUL(3.0, "G4-2 G4-4 D4-2 G4-2 A4-4 D4-4 B4-2 A4-2 B4-2 C5-2 B4-4 A4-2 G4-2 G4-4 F#4-2 E4-2 F#4-2 G4-2 A4-2 B4-2 F#4-4 E4-3 D4-1 D4+A4-6"),
    MERRY_GENTLEMEN(2.7, "E4-2 E4-2 B4-2 B4-2 A4-2 G4-2 F#4-2 E4-2 D4-2 E4-2 F#4-2 G4-2 A4-2 B4-6 B4-2 C5-2 A4-2 B4-2 C5-2 D5-2 E5-2 B4-2 A4-2 G4-2 E4-2 F#4-2 G4-2 A4+E4-6"),
    FIRST_NOEL(3.0, "F#4-1 E4-1 D4-3 E4-1 F#4-1 G4-1 A4-4 B4-1 C#5-1 D5-2 C#5-2 B4-2 A4-4 B4-1 C#5-1 D5-2 C#5-2 B4-2 A4-2 B4-2 C#5-2 D5-2 A4-2 G4-2 F#4+D4-6"),
    GOOD_KING(2.8, "G4-2 G4-2 G4-2 A4-2 G4-2 G4-2 D4-4 E4-2 D4-2 E4-2 F#4-2 G4-4 G4-4 G4-2 G4-2 G4-2 A4-2 G4-2 G4-2 D4-4 E4-2 D4-2 E4-2 F#4-2 G4-4 G4+D4-6"),
    JOY_TO_THE_WORLD(2.2, "D5-4 C#5-3 B4-1 A4-6 G4-2 F#4-4 E4-4 D4-6 A4-2 B4-6 B4-2 C#5-6 C#5-2 D5+F#4-10"),
    AULD_LANG_SYNE(2.9, "D4-2 G4-3 G4-1 G4-2 B4-2 A4-3 G4-1 A4-2 B4-2 G4-3 G4-1 B4-2 D5-2 E5-6 E5-2 D5-3 B4-1 B4-2 G4-2 A4-3 G4-1 A4-2 B4-2 G4-3 E4-1 E4-2 D4-2 G4+B3-8");

    /** What it can be played on. */
    static final List<Holder<SoundEvent>> INSTRUMENTS = List.of(SoundEvents.NOTE_BLOCK_BELL, SoundEvents.NOTE_BLOCK_CHIME, SoundEvents.NOTE_BLOCK_FLUTE, SoundEvents.NOTE_BLOCK_HARP, SoundEvents.NOTE_BLOCK_XYLOPHONE,
            SoundEvents.NOTE_BLOCK_IRON_XYLOPHONE, SoundEvents.NOTE_BLOCK_GUITAR, SoundEvents.NOTE_BLOCK_COW_BELL);
    private static final int LOWEST = 54, HIGHEST = 78;

    public record Note(int tick, int pitch) {
        /** As a note block is tuned. */
        public float speed() { return (float) Math.pow(2, (pitch - 66) / 12.0); }
    }

    public final List<Note> notes;
    /** How long it takes, in ticks. */
    public final int length;

    Carol(double beat, String score) {
        List<Note> all = new ArrayList<>();
        double at = 0;
        for (String token : score.split(" ")) {
            int dash = token.lastIndexOf('-');
            for (String name : token.substring(0, dash).split("\\+")) all.add(new Note((int) Math.round(at), pitch(name)));
            at += beat * Integer.parseInt(token.substring(dash + 1));
        }
        notes = List.copyOf(all);
        length = (int) Math.round(at);
    }

    private static int pitch(String name) {
        int step = "C D EF G A B".indexOf(name.charAt(0)) + (name.indexOf('#') > 0 ? 1 : 0), octave = name.charAt(name.length() - 1) - '0';
        int pitch = 12 * (octave + 1) + step;
        if (pitch < LOWEST || pitch > HIGHEST) throw new IllegalArgumentException("No note block plays " + name);
        return pitch;
    }

    /** Plays it from wherever {@code from} is just then. */
    void play(ServerLevel level, Supplier<Vec3> from, Holder<SoundEvent> instrument, float volume) {
        for (Note note : notes) ServerTasks.schedule(1 + note.tick(), () -> {
            Vec3 at = from.get();
            level.playSound(null, at.x, at.y, at.z, instrument.value(), SoundSource.RECORDS, volume, note.speed());
            level.sendParticles(ParticleTypes.NOTE, at.x, at.y + 1.2, at.z, 0, (note.pitch() - LOWEST) / 24.0, 0, 0, 1);
        });
    }
}
