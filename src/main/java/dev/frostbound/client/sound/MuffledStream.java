package dev.frostbound.client.sound;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.function.DoubleSupplier;
import javax.sound.sampled.AudioFormat;
import net.minecraft.client.sounds.AudioStream;

/**
 * Music heard through something: water, or a hillside. A low-pass over the samples themselves, whose edge glides, so that going down into a cave
 * closes it and stepping into the next one opens it. It works on any sound card and needs nothing from OpenAL.
 */
final class MuffledStream implements AudioStream {
    /** Above this nothing is held back. */
    static final double OPEN = 18_000.0;
    private static final int STEP = 64;
    /** Seconds in which the edge covers about two thirds of its way. */
    private static final double GLIDE = 1.4;
    private final AudioStream inner;
    private final DoubleSupplier edge;
    private final int channels;
    private final double rate;
    private final double[] z1, z2;
    private double now;
    private boolean filtering;
    private double b0, b1, b2, a1, a2;

    MuffledStream(AudioStream inner, DoubleSupplier edge) {
        this.inner = inner;
        this.edge = edge;
        this.channels = inner.getFormat().getChannels();
        this.rate = inner.getFormat().getSampleRate();
        this.z1 = new double[channels];
        this.z2 = new double[channels];
        this.now = Math.min(OPEN, edge.getAsDouble());
    }

    @Override
    public AudioFormat getFormat() {
        return inner.getFormat();
    }

    /** Four of these are always waiting in line. While something is muffling, they are short, so that the ear follows the feet. */
    @Override
    public ByteBuffer read(int size) throws IOException {
        double target = Math.min(OPEN, edge.getAsDouble());
        ByteBuffer pcm = inner.read(target < OPEN ? size / 2 : size);
        if (target >= OPEN && now >= OPEN * 0.98) {
            now = OPEN;
            filtering = false;
            return pcm;
        }
        ByteOrder order = pcm.order();
        pcm.order(ByteOrder.nativeOrder());
        int frame = channels * 2, frames = pcm.remaining() / frame, at = pcm.position();
        double glide = 1.0 - Math.exp(-STEP / (rate * GLIDE));
        for (int i = 0; i < frames; i++, at += frame) {
            if (i % STEP == 0) {
                now *= Math.pow(target / now, glide);
                tune(now);
            }
            for (int c = 0; c < channels; c++) {
                double x = pcm.getShort(at + c * 2);
                if (!filtering) {                       // as if it had always been running, or it would click
                    z1[c] = x * (1.0 - b0);
                    z2[c] = x * (b2 - a2);
                }
                double y = b0 * x + z1[c];
                z1[c] = b1 * x - a1 * y + z2[c];
                z2[c] = b2 * x - a2 * y;
                pcm.putShort(at + c * 2, (short) Math.clamp(Math.round(y), Short.MIN_VALUE, Short.MAX_VALUE));
            }
            filtering = true;
        }
        pcm.order(order);
        return pcm;
    }

    /** Butterworth, two poles. */
    private void tune(double cutoff) {
        double w = 2.0 * Math.PI * cutoff / rate, cos = Math.cos(w), alpha = Math.sin(w) * Math.sqrt(0.5), a0 = 1.0 + alpha;
        b1 = (1.0 - cos) / a0;
        b0 = b2 = b1 / 2.0;
        a1 = -2.0 * cos / a0;
        a2 = (1.0 - alpha) / a0;
    }

    @Override
    public void close() throws IOException {
        inner.close();
    }
}
