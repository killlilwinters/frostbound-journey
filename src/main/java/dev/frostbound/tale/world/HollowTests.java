package dev.frostbound.tale.world;

import dev.frostbound.cotton.Raccoon;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

/** Every part of Spindle Hollow, built once on level ground and gone over piece by piece. */
final class HollowTests {
    private static final int X = 9200, Z = 9200, GROUND = 100;

    private HollowTests() {}

    static void town(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        ParishTests.held(level, X, Z, true);
        // before the land is awake nobody can be counted who walks about in it
        t.startSequence().thenWaitUntil(() -> {
            for (int x = -24; x <= 24; x += 16) for (int z = -24; z <= 24; z += 16) t.assertTrue(level.isPositionEntityTicking(new BlockPos(X + x, GROUND, Z + z)), "The land sleeps at " + x + ", " + z);
        }).thenExecute(() -> build(t)).thenSucceed();
    }

    private static void build(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        List<String> faults = new ArrayList<>();
        Settlement.Site site = SpindleHollow.pattern(new BlockPos(X, GROUND, Z), Direction.SOUTH);
        int n = 0, stocked = 0, raccoons = 0;
        for (Town.Lot lot : SpindleHollow.plan(site)) {
            ParishTests.plate(level, X, Z);
            Brush b = new Brush(level, RandomSource.create(77 + n), new BlockPos(X, GROUND, Z));
            Plan p = new Plan(b, b.at(), Direction.from2DDataValue(n & 3));
            // the part finds itself where it would stand in its town
            BlockPos off = site.at(lot.u(), lot.v(), 0).subtract(site.heart());
            lot.part().build(p, b, new Settlement.Site(b.at().subtract(off), site.front(), site.lie(), site.seed()));
            p.finish();
            stocked += ParishTests.look(level, X, Z, "lot " + n + " at " + lot.u() + ", " + lot.v(), lot.half(), faults, true);
            int before = raccoons;
            for (Entity e : level.getEntitiesOfClass(Entity.class, new AABB(b.at()).inflate(26))) {
                if (e instanceof Raccoon) raccoons++;
                e.discard();
            }
            if (raccoons > before) com.mojang.logging.LogUtils.getLogger().info("Lot {} has {} raccoons", n, raccoons - before);
            n++;
        }
        ParishTests.plate(level, X, Z);
        ParishTests.held(level, X, Z, false);
        com.mojang.logging.LogUtils.getLogger().info("Spindle Hollow on level ground: {} lots, {} raccoons, {} chests; {}", n, raccoons, stocked, String.join("; ", faults));
        t.assertTrue(faults.isEmpty(), String.join("; ", faults));
        t.assertTrue(n >= 16 && raccoons >= 3 && stocked >= 10, n + " lots, " + raccoons + " raccoons, " + stocked + " chests");
    }
}
