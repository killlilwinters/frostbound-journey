package dev.frostbound.tale.world;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.phys.AABB;

/** Every house of Almond Gulch, built once on level ground and gone over piece by piece. */
final class GulchTests {
    private static final int X = 9000, Z = 9200, GROUND = 100;

    static void houses(GameTestHelper t) {
        ParishTests.held(t.getLevel(), X, Z, true);
        t.runAfterDelay(20, () -> build(t));                                                               // until then nobody could be seen there
    }

    private static void build(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        List<String> faults = new ArrayList<>();
        int[] lie = new int[2 * AlmondGulch.SPOTS];
        Arrays.fill(lie, 0, AlmondGulch.SPOTS, 24);
        Arrays.fill(lie, AlmondGulch.SPOTS, lie.length, -24);
        Settlement.Site site = new Settlement.Site(new BlockPos(X, GROUND, Z), Direction.SOUTH, lie, 4711);
        List<Town.Lot> lots = new ArrayList<>(AlmondGulch.town(site));
        for (int size : new int[] {8, 10}) {
            GulchOutskirts.Place ranch = new GulchOutskirts.Place(1, 1, 0, 0);
            lots.add(new Town.Lot(1, 1, size + 1, (p, b, at) -> GulchGrounds.ranch(p, b, ranch, size), true));
        }
        lots.add(new Town.Lot(1, 1, 5, (p, b, at) -> GulchGrounds.lookout(p, b, new GulchOutskirts.Place(1, 1, 0, 0)), true));
        GulchOutskirts.Place stand = new GulchOutskirts.Place(1, 1, 0, 0);
        lots.add(new Town.Lot(1, 1, 7, (p, b, at) -> GulchGrounds.range(p, b, stand), true));
        lots.add(new Town.Lot(1, 1, 6, (p, b, at) -> GulchGrounds.rail(p, b, stand), true));
        for (int k = 0; k < 6; k++) {
            int figure = k;
            lots.add(new Town.Lot(1, 1, 2, (p, b, at) -> GulchGrounds.target(p, b, at, new GulchOutskirts.Place(20, 5, 0, 0), new int[] {1, 1}, figure), true));
        }
        lots.add(new Town.Lot(1, 1, 2, (p, b, at) -> GulchGrounds.mark(p, b, stand, 20), true));
        int people = 0, horses = 0, stocked = 0, n = 0;
        lots.removeIf(lot -> lot.v() < -20);                                                              // the first shaft and the way up need a cliff
        for (Town.Lot lot : lots) {
            ParishTests.plate(level, X, Z);
            Brush b = new Brush(level, RandomSource.create(99 + n), new BlockPos(X, GROUND, Z));
            Plan p = new Plan(b, b.at(), Direction.from2DDataValue(n & 3));
            // the part finds itself where it would stand in its town
            BlockPos off = site.at(lot.u(), lot.v(), 0).subtract(site.heart());
            lot.part().build(p, b, new Settlement.Site(b.at().subtract(off), site.front(), lie, site.seed()));
            p.finish();
            stocked += ParishTests.look(level, X, Z, "lot " + n + " at " + lot.u() + ", " + lot.v(), lot.half(), faults);
            for (Entity e : level.getEntitiesOfClass(Entity.class, new AABB(b.at()).inflate(26))) {
                if (e instanceof Villager) people++;
                if (e instanceof AbstractHorse) horses++;
                e.discard();
            }
            n++;
            faults.removeIf(f -> f.contains("nothing was built"));                                       // not on every stretch of the street
        }
        ParishTests.plate(level, X, Z);
        ParishTests.held(level, X, Z, false);
        com.mojang.logging.LogUtils.getLogger().info("Almond Gulch on level ground: {} lots, {} people, {} horses, {} chests; {}", n, people, horses, stocked, String.join("; ", faults));
        t.assertTrue(faults.isEmpty(), String.join("; ", faults));
        t.assertTrue(people >= 10 && horses >= 4 && stocked >= 15, people + " people, " + horses + " horses, " + stocked + " chests");
        t.succeed();
    }

    private GulchTests() {}
}
