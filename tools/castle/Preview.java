import dev.frostbound.castle.Canvas;
import dev.frostbound.castle.RaiderCastle;
import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Writes castles to disk for render.py. Arguments: output folder, then one {@code seed[:KEEP[:GATE]]} per castle. */
public final class Preview {
    public static void main(String[] args) throws IOException {
        for (int i = 1; i < args.length; i++) {
            String[] p = args[i].split(":");
            long start = System.nanoTime();
            var castle = new RaiderCastle(Long.parseLong(p[0]), p.length > 1 && !p[1].isEmpty() ? RaiderCastle.Keep.valueOf(p[1]) : null,
                    p.length > 2 ? RaiderCastle.Gate.valueOf(p[2]) : null);
            long took = (System.nanoTime() - start) / 1_000_000;
            Path file = Path.of(args[0], args[i].replace(':', '_') + ".bin");
            try (var out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(file), 1 << 20))) {
                out.writeInt(Canvas.R);
                out.writeInt(Canvas.DOWN);
                out.writeInt(Canvas.UP);
                out.writeInt(castle.facing);
                out.writeInt(castle.palette.size());
                for (String s : castle.palette) out.writeUTF(s);
                for (int x = -Canvas.R; x <= Canvas.R; x++) for (int z = -Canvas.R; z <= Canvas.R; z++)
                    for (int y = -Canvas.DOWN; y <= Canvas.UP; y++) out.writeShort(castle.cell(x, y, z));
                for (short[] map : new short[][]{castle.low, castle.high, castle.leg}) for (short v : map) out.writeShort(v);
            }
            System.out.println(args[i] + " " + castle.keep + " " + castle.gate + " facing " + castle.facing + " palette " + castle.palette.size()
                    + " markers " + castle.markers.size() + " in " + took + " ms");
        }
    }
}
