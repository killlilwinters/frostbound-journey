package dev.frostbound.citadel;

import dev.frostbound.castle.SantaCitadel;
import dev.frostbound.config.FrostboundConfig;
import dev.frostbound.core.FrostboundServerEvents;
import dev.frostbound.core.FrostboundWorldData;
import dev.frostbound.core.ServerTasks;
import dev.frostbound.entity.FrostSpawns;
import dev.frostbound.entity.mob.LegionMob;
import dev.frostbound.network.FrostboundNetworking;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The moment the Frost King bursts, and everything it sets free. */
final class Liberation {
    private static final int[] AURORA = {0x6FC7A4, 0x7CB9D6, 0x9A86C9, 0xC98FB4, 0xD9C48A};
    static final double CITADEL = 110.0;

    static DustParticleOptions aurora(RandomSource random) {
        return new DustParticleOptions(AURORA[random.nextInt(AURORA.length)], 1.4F);
    }

    /** @param at the heart of the burst */
    static void victory(ServerLevel level, Arena arena, Vec3 at, Set<UUID> fighters) {
        burst(level, at);
        for (LegionMob mob : level.getEntitiesOfClass(LegionMob.class, new AABB(arena.centre()).inflate(CITADEL), m -> !(m instanceof FrostKing) && m.isAlive())) {
            Arena.dissolve(level, mob);
        }
        for (Entity straw : level.getEntitiesOfClass(PermafrostPylon.class, new AABB(arena.centre()).inflate(CITADEL))) straw.discard();
        arena.restore(level, true);
        Set<UUID> heroes = Set.copyOf(fighters);
        Advances.grant(Advances.online(level.getServer(), heroes), "shattered_crown");
        santas(level, arena).forEach(santa -> santa.owe(heroes));                                       // at once: a server that stops now has not forgotten them
        openCage(level, arena, 40);
        ServerTasks.schedule(75, () -> santas(level, arena).forEach(santa -> santa.release(arena, heroes)));
        for (int i = 0; i < SantaCitadel.HOMECOMING.length; i++) {
            int[] spot = SantaCitadel.HOMECOMING[i];
            ServerTasks.schedule(140 + i * 12, () -> comeHome(level, arena.at(spot)));
        }
        if (arena.isCitadel(level)) liberate(level.getServer());
    }

    /** One of the elves who hid from the king is back at work. The hall is lived in again before Santa has finished his thanks. */
    private static void comeHome(ServerLevel level, BlockPos at) {
        if (!level.isLoaded(at) || !level.getBlockState(at).getCollisionShape(level, at).isEmpty()) return;
        if (level.getEntitiesOfClass(WorkshopElf.class, new AABB(at).inflate(3.0)).size() > 1) return;
        FrostSpawns.spawn(level, "workshop_elf", at, level.getRandom().nextInt(4) * 90.0F, EntitySpawnReason.EVENT, true, e -> {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, e.getX(), e.getY() + 0.8, e.getZ(), 12, 0.4, 0.5, 0.4, 0.0);
            level.playSound(null, at, SoundEvents.VILLAGER_CELEBRATE, SoundSource.NEUTRAL, 0.8F, 1.7F);
        });
    }

    /** The world turns from the cursed winter to the New Year, for good. */
    static void liberate(MinecraftServer server) {
        FrostboundWorldData data = FrostboundWorldData.get(server);
        if (!data.liberate(FrostboundServerEvents.currentDay(server), FrostboundConfig.SERVER.celebrationNights.get())) return;
        FrostboundNetworking.syncWorldState(server);
    }

    private static void burst(ServerLevel level, Vec3 at) {
        RandomSource random = level.getRandom();
        for (int i = 0; i < 260; i++) {
            Vec3 ray = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize().scale(0.6 + random.nextDouble() * 5.5);
            level.sendParticles(aurora(random), at.x + ray.x, at.y + ray.y * 0.8, at.z + ray.z, 1, 0.1, 0.1, 0.1, 0.0);
        }
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 180, 0.3, 0.5, 0.3, 0.35);
        level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 260, 0.6, 0.8, 0.6, 0.35);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLUE_ICE.defaultBlockState()), at.x, at.y, at.z, 220, 0.8, 1.2, 0.8, 0.4);
        BlockPos pos = BlockPos.containing(at);
        level.playSound(null, pos, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 4.0F, 0.9F);
        level.playSound(null, pos, CitadelSounds.PYLON_SHATTERS.get(), SoundSource.HOSTILE, 5.0F, 0.6F);
        for (int i = 0; i < 4; i++) {
            float pitch = new float[]{0.75F, 0.94F, 1.12F, 1.5F}[i];
            ServerTasks.schedule(8 + i * 14, () -> level.playSound(null, pos, CitadelSounds.CHIMES.get(), SoundSource.NEUTRAL, 5.0F, pitch));
        }
    }

    /** The ice around the throne breaks from the top down in a shower of golden sparks. */
    static void openCage(ServerLevel level, Arena arena, int delay) {
        for (int y = 11; y >= 6; y--) {
            int row = y;
            ServerTasks.schedule(delay + (11 - y) * 5, () -> {
                boolean any = false;
                for (int x = -2; x <= 2; x++) for (int z = 45; z <= 49; z++) {
                    BlockPos pos = arena.at(new int[]{x, row, z});
                    if (!SantaCitadel.cage(x, row, z) || !level.getBlockState(pos).is(CitadelModule.CAGE)) continue;
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    level.sendParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.4, 0.4, 0.4, 0.0);
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0.12);
                    any = true;
                }
                if (any) level.playSound(null, arena.at(new int[]{0, row, 47}), CitadelSounds.vanilla("block.glass.break"), SoundSource.BLOCKS, 2.0F, 0.7F + (11 - row) * 0.08F);
            });
        }
    }

    static List<SantaClaus> santas(ServerLevel level, Arena arena) {
        return level.getEntitiesOfClass(SantaClaus.class, arena.hall().inflate(8.0));
    }

    private Liberation() {}
}
