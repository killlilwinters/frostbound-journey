package dev.frostbound.tale.world;

import dev.frostbound.entity.ModEntities;
import dev.frostbound.keeper.IceBound;
import dev.frostbound.keeper.KeeperBlocks;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.phys.Vec3;

/**
 * Whoever was out of doors on the solstice, when the door between the worlds stood open for one breath. They all ran the same way, and none of them got far: herds, the wolves
 * among them, creepers, the wedding guests on the road, the people of the village, and the golem that turned round.
 */
final class Caught {
    /** One kind of company: who, how many, and how fast it was running (0 stood still, 1 as fast as it could). */
    private record Band(EntityType<? extends Mob> type, int least, int most, double spread) {}

    private static final int CELL = 34;

    private Caught() {}

    private static List<Band> bands() {
        return List.of(new Band(EntityTypes.COW, 3, 6, 4.5), new Band(EntityTypes.SHEEP, 4, 7, 4.5), new Band(EntityTypes.PIG, 3, 5, 3.5), new Band(ModEntities.REINDEER.get(), 3, 5, 5.5),
            new Band(EntityTypes.CREEPER, 1, 3, 3.5), new Band(EntityTypes.CHICKEN, 3, 6, 3), new Band(EntityTypes.ZOMBIE, 2, 4, 3.5), new Band(EntityTypes.WOLF, 3, 4, 3.5), new Band(EntityTypes.SKELETON, 1, 3, 3),
            new Band(EntityTypes.COW, 2, 4, 3.5), new Band(EntityTypes.SHEEP, 3, 5, 4), new Band(EntityTypes.CREEPER, 1, 2, 2.5), new Band(EntityTypes.FOX, 1, 2, 2), new Band(EntityTypes.RABBIT, 2, 5, 3));
    }

    static void place(Brush b, Settlement.Site s, Dom dom, int x0, int z0) {
        herds(b, s, dom, x0, z0);
        road(b, s, x0, z0);
        if (s.lie()[0] != Settlement.NONE) village(b, s, x0, z0);
    }

    private static void herds(Brush b, Settlement.Site s, Dom dom, int x0, int z0) {
        List<Band> bands = bands();
        for (int i = Math.floorDiv(x0 - 8, CELL); i <= Math.floorDiv(x0 + 24, CELL); i++) for (int j = Math.floorDiv(z0 - 8, CELL); j <= Math.floorDiv(z0 + 24, CELL); j++) {
            RandomSource random = RandomSource.create(s.seed() ^ i * 341873128712L ^ j * 132897987541L ^ 77);
            int cx = i * CELL + 4 + random.nextInt(CELL - 8), cz = j * CELL + 4 + random.nextInt(CELL - 8);
            Band band = bands.get(random.nextInt(bands.size()));
            double share = DeadZone.share(s, cx, cz);
            boolean first = share < 0.35;                                                                             // the first sign of all, long before the ruins: a sheep or a hare that does not move
            while (first && (band.type == EntityTypes.CREEPER || band.type == EntityTypes.ZOMBIE || band.type == EntityTypes.SKELETON)) band = bands.get(random.nextInt(bands.size()));
            if (share < 0.04 || random.nextDouble() > 0.85 * Math.max(share * Math.sqrt(share), 0.9) || Dom.outside(dom.x(cx, cz), dom.z(cx, cz)) < 14) continue;
            int many = first ? random.nextInt(3) == 0 ? 2 : 1 : band.least + random.nextInt(band.most - band.least + 1);
            for (int k = 0; k < many; k++) {
                double a = random.nextDouble() * Math.PI * 2, r = k == 0 ? 0 : 1.3 + random.nextDouble() * band.spread;
                double x = cx + 0.5 + Math.cos(a) * r, z = cz + 0.5 + Math.sin(a) * r;
                boolean young = random.nextInt(4) == 0;
                float turn = random.nextFloat() * 50 - 25;
                set(b, s, x0, z0, band.type, x, z, turn, random, m -> {
                    if (young && m instanceof AgeableMob child) child.setBaby(true);
                });
            }
        }
    }

    /** The guests of the wedding, who had been let out of the west door last. */
    private static void road(Brush b, Settlement.Site s, int x0, int z0) {
        int tv = s.lie()[0] == Settlement.NONE ? 124 : s.lie()[1] - 24;
        for (int v = 60; v < tv; v += 6) {
            RandomSource random = s.random(9100 + v);
            if (random.nextInt(5) == 0 || Math.abs(v - Abbey.GATE) < 5) continue;
            double u = Abbey.middle(s, v) + random.nextDouble() * 5 - 2.5;
            if (Math.abs(v - Parish.COURT) < 11) u += (random.nextBoolean() ? 1 : -1) * Math.sqrt(125 - (v - Parish.COURT) * (v - Parish.COURT));             // round the fountain
            BlockPos q = s.at((int) Math.round(u), v + random.nextInt(3), 0);
            boolean child = random.nextInt(5) == 0;
            guest(b, s, x0, z0, q, random, child, any(random));
            if (random.nextInt(3) == 0) guest(b, s, x0, z0, q.relative(s.side(), 1).relative(s.front(), 1), random, !child && random.nextBoolean(), any(random));
        }
        // a pedlar who had come up with two llamas, and the golem of the village, which went to meet it
        RandomSource random = s.random(9099);
        BlockPos trader = s.at((int) Math.round(Abbey.middle(s, 104)) + 2, 104, 0);
        set(b, s, x0, z0, EntityTypes.WANDERING_TRADER, trader.getX() + 0.5, trader.getZ() + 0.5, 12, random, m -> {});
        for (int k = 0; k < 2; k++) {
            BlockPos l = trader.relative(s.front(), -3 - k * 3).relative(s.side(), k);
            set(b, s, x0, z0, EntityTypes.TRADER_LLAMA, l.getX() + 0.5, l.getZ() + 0.5, k * 30 - 10, random, m -> {});
        }
        BlockPos golem = s.at((int) Math.round(Abbey.middle(s, 98)), 98, 0);
        set(b, s, x0, z0, EntityTypes.IRON_GOLEM, golem.getX() + 0.5, golem.getZ() + 0.5, 180, random, m -> {});
    }

    private static void village(Brush b, Settlement.Site s, int x0, int z0) {
        int[][] where = {{-4, -4}, {5, -3}, {-8, 2}, {9, 1}, {-3, 9}, {4, 12}, {-9, 17}, {1, 20}, {15, 20}, {-6, -9}, {2, 28}, {-24, 14}};
        ResourceKey<?>[] none = {};
        for (int k = 0; k < where.length; k++) {
            RandomSource random = s.random(9200 + k);
            guest(b, s, x0, z0, s.at(s.lie()[0] + where[k][0], s.lie()[1] + where[k][1], 0), random, k % 4 == 3, k == 0 ? VillagerProfession.CLERIC : any(random));
        }
        RandomSource random = s.random(9198);
        for (int k = 0; k < 3; k++) {
            BlockPos q = s.at(s.lie()[0] - 6 + k * 7, s.lie()[1] + 15 + k * 3, 0);
            set(b, s, x0, z0, EntityTypes.CAT, q.getX() + 0.5, q.getZ() + 0.5, random.nextFloat() * 60 - 30, random, m -> {});
        }
    }

    private static ResourceKey<VillagerProfession> any(RandomSource random) {
        return List.of(VillagerProfession.FARMER, VillagerProfession.SHEPHERD, VillagerProfession.LIBRARIAN, VillagerProfession.FISHERMAN, VillagerProfession.MASON, VillagerProfession.BUTCHER, VillagerProfession.LEATHERWORKER,
            VillagerProfession.NONE, VillagerProfession.TOOLSMITH).get(random.nextInt(9));
    }

    private static void guest(Brush b, Settlement.Site s, int x0, int z0, BlockPos at, RandomSource random, boolean child, ResourceKey<VillagerProfession> work) {
        set(b, s, x0, z0, EntityTypes.VILLAGER, at.getX() + 0.5, at.getZ() + 0.5, random.nextFloat() * 36 - 18, random, m -> {
            Villager v = (Villager) m;
            var all = b.level().registryAccess();
            v.setVillagerData(v.getVillagerData().withType(all, VillagerType.SNOW).withProfession(all, child ? VillagerProfession.NONE : work).withLevel(1 + random.nextInt(4)));
            if (child) v.setBaby(true);
        });
    }

    /** Puts one of them down, if the place is in this chunk and free, with its back to the church. {@code turn}: how far it looks aside from its way. */
    private static void set(Brush b, Settlement.Site s, int x0, int z0, EntityType<? extends Mob> type, double x, double z, float turn, RandomSource random, Consumer<Mob> dress) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        long own = random.nextLong();
        if ((bx & ~15) != x0 || (bz & ~15) != z0) return;
        int y = b.ground(bx, bz, Settlement.NONE);
        if (y == Settlement.NONE) return;
        for (int k = 0; k < 40 && (!b.get(new BlockPos(bx, y + 1, bz)).getFluidState().isEmpty() || b.get(new BlockPos(bx, y + 1, bz)).is(BlockTags.ICE)); k++) y++;       // out on a frozen lake
        BlockPos on = new BlockPos(bx, y, bz);
        int tall = (int) Math.ceil(type.getHeight());
        for (int k = 1; k <= tall; k++) for (int dx = type.getWidth() > 1 ? -1 : 0; dx <= (type.getWidth() > 1 ? 1 : 0); dx++) if (!b.isOpen(on.offset(dx, k, 0)) && !b.get(on.offset(dx, k, 0)).is(KeeperBlocks.CREEPING_FROST.get())) return;
        if (!b.get(on).canOcclude() && !b.get(on).is(BlockTags.ICE) || DeadZone.share(s, x, z) < 0.03) return;
        double ax = x - s.heart().getX() - 0.5, az = z - s.heart().getZ() - 0.5;
        float yaw = (float) Math.toDegrees(Math.atan2(-ax, az)) + turn;
        IceBound.place(b.level(), type, new Vec3(x, y + 1, z), yaw, RandomSource.create(own), dress);
    }
}
