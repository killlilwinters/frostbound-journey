package dev.frostbound.keeper;

import dev.frostbound.citadel.Advances;
import dev.frostbound.citadel.CitadelSounds;
import dev.frostbound.core.ServerTasks;
import dev.frostbound.tale.CandleShrineBlock;
import dev.frostbound.tale.world.Minster;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What happens when the keeper is gone: the bells ring by themselves, and from the altar to the west door one light after the other turns warm. */
final class Relief {
    /** Half an hour in steps of five seconds. */
    private static final int SLICE = 3, PATIENCE = 360;

    private Relief() {}

    static void begin(ServerLevel level, Church church, Vec3 at, Set<UUID> fighters) {
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 180, 0.4, 0.4, 0.4, 0.35);
        level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 220, 0.8, 0.8, 0.8, 0.3);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLUE_ICE.defaultBlockState()), at.x, at.y, at.z, 200, 1.0, 1.0, 1.0, 0.35);
        level.playSound(null, BlockPos.containing(at), CitadelSounds.PYLON_SHATTERS.get(), SoundSource.HOSTILE, 5.0F, 0.5F);

        Set<UUID> heroes = Set.copyOf(fighters);
        List<ServerPlayer> present = level.getPlayers(p -> heroes.contains(p.getUUID()));
        Advances.grant(Advances.online(level.getServer(), heroes), "arch_deacon");
        for (ServerPlayer p : present) p.sendOverlayMessage(Component.translatable("frostbound.keeper.falls"));
        if (Church.of(level).filter(church::equals).isEmpty()) return;                                         // somebody else's keeper: his church is not this one
        CathedralData.get(level.getServer()).fall();
        Minster.lift(level);
        for (WeepingFrostStatue statue : level.getEntitiesOfClass(WeepingFrostStatue.class, church.hall().inflate(20, 50, 20))) statue.crumble(level);
        ServerTasks.schedule(30, () -> Seal.shatter(level, church, Seal.chapels()));
        for (int i = 0; i < 12; i++) {
            boolean southern = i % 2 == 0;
            ServerTasks.schedule(50 + i * 34, () -> Seal.toll(church.near(level, 220), SoundEvents.BELL_BLOCK, 1.6F, southern ? 0.5F : 0.6F));
        }
        for (int z = 107, k = 0; z >= -12; z -= SLICE, k++) {
            int from = z;
            ServerTasks.schedule(30 + k * 4, () -> warm(level, church, from, PATIENCE));
        }
    }

    /** Lights every lamp in a slice of the church again, with a flame that belongs there. Where nobody is near yet it waits until somebody comes. */
    private static void warm(ServerLevel level, Church church, int from, int patience) {
        boolean any = false;
        boolean whole = true;
        for (int x : new int[]{-34, -18, -2, 14, 30, 34}) whole &= level.isLoaded(church.at(x, 0, from)) && level.isLoaded(church.at(x, 0, from - SLICE + 1));
        if (!whole) {
            if (patience > 0) ServerTasks.schedule(100, () -> warm(level, church, from, patience - 1));
            if (patience < PATIENCE) return;
        }
        for (int z = from; z > from - SLICE; z--) for (int x = -34; x <= 34; x++) for (int y = 0; y <= 56; y++) {
            BlockPos p = church.at(x, y, z);
            if (!level.isLoaded(p)) continue;
            BlockState old = level.getBlockState(p), lit = rekindled(old);
            if (lit == old) continue;
            level.setBlock(p, lit, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            level.sendParticles(ParticleTypes.WAX_ON, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0);
            any = true;
        }
        if (any) level.playSound(null, church.at(0, 2, from), SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.6F, 0.7F);
    }

    static BlockState rekindled(BlockState s) {
        if (s.is(Blocks.SOUL_LANTERN) || s.is(KeeperBlocks.FROZEN_LANTERN.get())) return Blocks.LANTERN.withPropertiesOf(s);
        if (s.is(Blocks.SOUL_CAMPFIRE)) return Blocks.CAMPFIRE.withPropertiesOf(s);
        if (s.is(Blocks.SOUL_WALL_TORCH)) return Blocks.WALL_TORCH.withPropertiesOf(s);
        if (s.is(Blocks.SOUL_TORCH)) return Blocks.TORCH.defaultBlockState();
        if (s.getBlock() instanceof CandleBlock) return s.setValue(CandleBlock.LIT, true);
        if (s.getBlock() instanceof CandleShrineBlock) return s.setValue(CandleShrineBlock.LIT, true);
        return s;
    }
}
