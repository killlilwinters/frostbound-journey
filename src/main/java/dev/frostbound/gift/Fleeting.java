package dev.frostbound.gift;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.Frostbound;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * What a present has put into the world for a while only. It is kept with the world, so that a server that stops in between does not leave it there for good. As soon as somebody has taken a piece of it
 * away the place belongs to them, and whatever they put there stays.
 */
final class Fleeting extends SavedData {
    private record Piece(ResourceKey<Level> world, BlockPos at, BlockState state, BlockState was, long until) {
        private static final Codec<Piece> CODEC = RecordCodecBuilder.create(i -> i.group(
            Level.RESOURCE_KEY_CODEC.fieldOf("world").forGetter(Piece::world), BlockPos.CODEC.fieldOf("at").forGetter(Piece::at), BlockState.CODEC.fieldOf("state").forGetter(Piece::state),
            BlockState.CODEC.fieldOf("was").forGetter(Piece::was), Codec.LONG.fieldOf("until").forGetter(Piece::until)).apply(i, Piece::new));
    }

    static final Codec<Fleeting> CODEC = Piece.CODEC.listOf().fieldOf("pieces").xmap(Fleeting::new, f -> f.pieces).codec();
    private static final SavedDataType<Fleeting> TYPE = new SavedDataType<>(Frostbound.id("gift_leavings"), Fleeting::new, CODEC);

    private final List<Piece> pieces = new ArrayList<>();

    Fleeting() {}

    private Fleeting(List<Piece> pieces) { this.pieces.addAll(pieces); }

    static Fleeting get(MinecraftServer server) { return server.getDataStorage().computeIfAbsent(TYPE); }

    /** @param was what stood there before and comes back */
    static void put(ServerLevel level, BlockPos at, BlockState state, BlockState was, int ticks) {
        Fleeting all = get(level.getServer());
        all.pieces.add(new Piece(level.dimension(), at.immutable(), state, was.getBlock() instanceof DoublePlantBlock ? Blocks.AIR.defaultBlockState() : was, level.getGameTime() + ticks));
        all.setDirty();
    }

    static void tick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 20 == 0) get(event.getServer()).sweep(event.getServer(), 0);
    }

    /** @param ahead how much later than now it is taken to be: for the tests */
    void sweep(MinecraftServer server, int ahead) {
        boolean changed = false;
        for (Iterator<Piece> it = pieces.iterator(); it.hasNext(); ) {
            Piece p = it.next();
            ServerLevel level = server.getLevel(p.world);
            if (level != null && !level.isLoaded(p.at)) continue;
            boolean there = level != null && level.getBlockState(p.at).is(p.state.getBlock());
            if (there && level.getGameTime() + ahead < p.until) continue;
            it.remove();
            changed = true;
            if (there) take(level, p);
        }
        if (changed) setDirty();
    }

    /** Ice and snow melt, anything else goes to pieces. */
    private static void take(ServerLevel level, Piece p) {
        if (p.state.is(Blocks.POWDER_SNOW) || p.state.is(Blocks.PACKED_ICE)) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, p.at.getX() + 0.5, p.at.getY() + 0.5, p.at.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.01);
            level.setBlock(p.at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        } else level.destroyBlock(p.at, false);
        if (!p.was.isAir() && p.was.canSurvive(level, p.at)) level.setBlock(p.at, p.was, Block.UPDATE_ALL);
    }
}
