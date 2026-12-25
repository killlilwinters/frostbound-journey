import dev.frostbound.castle.Canvas;
import dev.frostbound.castle.CloudBridge;
import dev.frostbound.castle.CloudIsland;
import dev.frostbound.castle.ConfectioneryWorks;
import dev.frostbound.castle.LighthouseIsle;
import dev.frostbound.castle.GiantGift;
import dev.frostbound.castle.LittleBuild;
import dev.frostbound.castle.RaiderCastle;
import dev.frostbound.castle.ReefIsland;
import dev.frostbound.castle.ReefLink;
import dev.frostbound.castle.SantaCitadel;
import dev.frostbound.castle.SkyRail;
import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Writes castles to disk for render.py. Arguments: output folder, then one {@code seed[:KEEP[:GATE]]} per castle, {@code CITADEL}, {@code ISLE:kind:radius:seed}, {@code BRIDGE:length:rise:seed}, {@code REEF:kind:radius:seed}, {@code LINK:tie:length:rise:seed}, {@code WORKS} or {@code SKYRAIL}. */
public final class Preview {
    private static List<CloudIsland.Quay> quays(String kind, long seed) {
        return switch (kind) {
            case "ARRIVAL" -> List.of(new CloudIsland.Quay(2, 2), new CloudIsland.Quay(1, -5));
            case "APPROACH" -> List.of(new CloudIsland.Quay(0, -2), new CloudIsland.Quay(2, 0));
            case "SKERRY" -> List.of();
            default -> List.of(new CloudIsland.Quay((int) (seed % 4), 5), new CloudIsland.Quay((int) (seed + 1) % 4, -4), new CloudIsland.Quay((int) (seed + 2) % 4, 2));
        };
    }

    private static List<ReefIsland.Quay> ties(String kind, long seed) {
        int s = (int) (seed & 3);
        return kind.equals("PUFF") ? List.of() : List.of(new ReefIsland.Quay(s, 4, ReefIsland.Tie.RAIL), new ReefIsland.Quay(s + 1 & 3, -3, ReefIsland.Tie.PIPE),
                new ReefIsland.Quay(s + (seed % 2 == 0 ? 2 : 3) & 3, -2, ReefIsland.Tie.RAIL));
    }

    public static void main(String[] args) throws IOException {
        for (int i = 1; i < args.length; i++) {
            String[] p = args[i].split(":");
            long start = System.nanoTime();
            Canvas castle = p[0].equals("GIANT") ? new GiantGift(GiantGift.Kind.valueOf(p[1]), Long.parseLong(p[2])) : p[0].equals("LITTLE") ? new LittleBuild(LittleBuild.Kind.valueOf(p[1]), Long.parseLong(p[2])) : p[0].equals("LIGHT") ? new LighthouseIsle(Long.parseLong(p[1])) : p[0].equals("WORKS") ? new ConfectioneryWorks(true) : p[0].equals("SKYRAIL") ? new SkyRail(128, -92, 118) : p[0].equals("ISLE") ? new CloudIsland(CloudIsland.Kind.valueOf(p[1]), Integer.parseInt(p[2]), Long.parseLong(p[3]), quays(p[1], Long.parseLong(p[3])))
                    : p[0].equals("REEF") ? new ReefIsland(ReefIsland.Kind.valueOf(p[1]), Integer.parseInt(p[2]), Long.parseLong(p[3]), ties(p[1], Long.parseLong(p[3])))
                    : p[0].equals("LINK") ? new ReefLink(ReefIsland.Tie.valueOf(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]), true, Long.parseLong(p[4]))
                    : p[0].equals("BRIDGE") ? new CloudBridge(Integer.parseInt(p[1]), Integer.parseInt(p[2]), true, Long.parseLong(p[3])) : p[0].equals("CITADEL") || p[0].equals("ANNEX") ? new SantaCitadel(true, p[0].equals("ANNEX")) : new RaiderCastle(Long.parseLong(p[0]), p.length > 1 && !p[1].isEmpty() ? RaiderCastle.Keep.valueOf(p[1]) : null,
                    p.length > 2 ? RaiderCastle.Gate.valueOf(p[2]) : null);
            long took = (System.nanoTime() - start) / 1_000_000;
            Path file = Path.of(args[0], args[i].replace(':', '_') + ".bin");
            try (var out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(file), 1 << 20))) {
                out.writeInt(castle.reach);
                out.writeInt(castle.down);
                out.writeInt(castle.up);
                out.writeInt(castle instanceof RaiderCastle r ? r.facing : castle instanceof LighthouseIsle ? 200 : castle instanceof LittleBuild || castle instanceof GiantGift ? 300 : 100);     // 100: floats in the sky
                out.writeInt(castle.palette.size());
                for (String s : castle.palette) out.writeUTF(s);
                for (int x = -castle.reach; x <= castle.reach; x++) for (int z = -castle.reach; z <= castle.reach; z++)
                    for (int y = -castle.down; y <= castle.up; y++) out.writeShort(castle instanceof GiantGift g && p.length > 3 && (y >= g.kind.tall - 1 || z >= g.kind.half) ? 0 : castle.cell(x, y, z));     // GIANT:kind:seed:CUT shows what is in it
                if (castle instanceof SantaCitadel) for (int x = -castle.reach; x <= castle.reach; x++) for (int z = -castle.reach; z <= castle.reach; z++) castle.low[castle.column(x, z)] = (short) (1000 * (p[0].equals("ANNEX") ? Math.hypot(x, z) / 17 : SantaCitadel.rim(x, z)));
                if (castle instanceof CloudIsland || castle instanceof CloudBridge || castle instanceof ReefIsland || castle instanceof ReefLink || castle instanceof SkyRail || castle instanceof ConfectioneryWorks) java.util.Arrays.fill(castle.low, (short) 2000);        // draws its own cloud
                for (short[] map : new short[][]{castle.low, castle.high, castle.leg}) for (short v : map) out.writeShort(v);
            }
            System.out.println(args[i] + (castle instanceof RaiderCastle r ? " " + r.keep + " " + r.gate + " facing " + r.facing : "") + " palette " + castle.palette.size()
                    + " markers " + castle.markers.size() + " in " + took + " ms");
        }
    }
}
