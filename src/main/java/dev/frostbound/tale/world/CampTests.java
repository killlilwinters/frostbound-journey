package dev.frostbound.tale.world;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;

/** Every part of every camp, built on level ground and gone over block by block; nobody camps without a watch or without something worth taking. */
final class CampTests {
    private static final int X = 9000, Z = 9400, GROUND = 100;

    static void parts(GameTestHelper t) {
        ParishTests.held(t.getLevel(), X, Z, true);
        t.runAfterDelay(25, () -> build(t));                                                               // until then nobody could be seen there
    }

    private static void build(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        List<String> faults = new ArrayList<>();
        for (String land : LegionCamps.lands())
            if (level.getServer().reloadableRegistries().getLootTable(LegionCamps.table(land)) == LootTable.EMPTY) faults.add("nothing to find in the camps of " + land);
        int parts = 0;
        for (LegionCamps.Kind kind : LegionCamps.Kind.values()) {
            for (long camp : new long[] {11, 7001}) {
                int stocked = 0, watch = 0;
                List<LegionCamps.Lot> lots = LegionCamps.plan(kind, camp);
                for (int i = 0; i < lots.size(); i++) for (int j = 0; j < i; j++) {
                    LegionCamps.Lot a = lots.get(i), b = lots.get(j);
                    if (Math.max(Math.abs(a.dx() - b.dx()), Math.abs(a.dz() - b.dz())) < Math.min(a.half(), b.half())) faults.add(kind + " " + camp + ": " + a.part() + " stands in " + b.part());
                }
                for (LegionCamps.Lot lot : lots) {
                    ParishTests.plate(level, X, Z);
                    BlockPos at = new BlockPos(X, GROUND, Z);
                    LegionCamps.build(level, kind, camp, lot, at, at);
                    List<String> wrong = new ArrayList<>();
                    stocked += ParishTests.look(level, X, Z, kind + " " + camp + ": " + lot.part(), lot.half(), wrong);
                    if (lot.part().equals("spoil") || lot.part().equals("stakes")) wrong.removeIf(f -> f.contains("nothing was built"));
                    faults.addAll(wrong);
                    for (Entity e : level.getEntitiesOfClass(Entity.class, new AABB(at).inflate(26), e -> !(e instanceof Player))) {
                        if (e instanceof Mob mob && mob.hasHome()) watch++;
                        e.discard();
                    }
                    parts++;
                }
                if (stocked == 0) faults.add(kind + " " + camp + ": nothing to find");
                if (watch < 2) faults.add(kind + " " + camp + ": only " + watch + " on watch");
            }
        }
        ParishTests.plate(level, X, Z);
        ParishTests.held(level, X, Z, false);
        com.mojang.logging.LogUtils.getLogger().info("Camps on level ground: {} parts; {}", parts, String.join("; ", faults));
        t.assertTrue(faults.isEmpty(), String.join("; ", faults));
        t.succeed();
    }

    private CampTests() {}
}
