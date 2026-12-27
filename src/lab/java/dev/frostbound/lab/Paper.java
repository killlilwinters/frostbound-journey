package dev.frostbound.lab;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.zip.Deflater;

/** The files of one lab world: lines of text, and packed blobs with an index beside them ({@code <name>.bin}, {@code <name>.tsv}: what, where in the file, how long). */
final class Paper {
    /** Known before the server starts: the first chunks are made on its way up. */
    static final Path folder = folder();
    private static final Map<String, BufferedWriter> LINES = new HashMap<>();
    private static final Map<String, Bin> BINS = new HashMap<>();

    private static final class Bin {
        final OutputStream out;
        long at;
        Bin(OutputStream out) { this.out = out; }
    }

    private static Path folder() {
        try {
            for (String line : Files.readAllLines(Path.of(System.getProperty("frostbound.lab")))) if (line.startsWith("out ")) return Files.createDirectories(Path.of(line.substring(4).strip()));
        } catch (IOException e) { throw new UncheckedIOException(e); }
        throw new IllegalStateException("the order does not say where to");
    }

    static void line(String file, String text) {
        synchronized (LINES) {
            try {
                BufferedWriter w = LINES.get(file);
                if (w == null) LINES.put(file, w = Files.newBufferedWriter(folder.resolve(file)));
                w.write(text);
                w.write('\n');
            } catch (IOException e) { throw new UncheckedIOException(e); }
        }
    }

    static void blob(String file, String what, int size, Consumer<ByteBuffer> fill) {
        ByteBuffer raw = ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN);
        fill.accept(raw);
        Deflater d = new Deflater(2);
        d.setInput(raw.array(), 0, raw.position());
        d.finish();
        byte[] packed = new byte[raw.position() + raw.position() / 100 + 64];
        int n = d.deflate(packed);
        d.end();
        synchronized (BINS) {
            try {
                Bin b = BINS.get(file);
                if (b == null) BINS.put(file, b = new Bin(Files.newOutputStream(folder.resolve(file + ".bin"))));
                b.out.write(packed, 0, n);
                line(file + ".tsv", what + "\t" + b.at + "\t" + n);
                b.at += n;
            } catch (IOException e) { throw new UncheckedIOException(e); }
        }
    }

    static void write(String file, String text) {
        try { Files.writeString(folder.resolve(file), text, StandardCharsets.UTF_8); } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    static void close() {
        try {
            synchronized (LINES) { for (var w : LINES.values()) w.close(); }
            synchronized (BINS) { for (var b : BINS.values()) b.out.close(); }
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    private Paper() {}
}
