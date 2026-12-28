package dev.frostbound.wild.cathedral;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModTags;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The ice a {@link Downspout} puts up round somebody. Real blocks, so that one can break them, lean on them and hide behind them. They only stand where nothing was, or snow, and never where somebody stands. They melt by themselves
 * after a few seconds, at once if there is a torch or a fire next to them, and as soon as the gargoyle is gone.
 *
 * <p>What stood there before is kept with the world, so that a server that stops in between gives it back too. The neighbors are not told: nothing falls, breaks or opens because of it.
 */
final class Gutter extends SavedData {
    private record Piece(ResourceKey<Level> world, BlockPos at, BlockState was, long until) {
        private static final Codec<Piece> CODEC = RecordCodecBuilder.create(i -> i.group(Level.RESOURCE_KEY_CODEC.fieldOf("world").forGetter(Piece::world), BlockPos.CODEC.fieldOf("at").forGetter(Piece::at),
            BlockState.CODEC.fieldOf("was").forGetter(Piece::was), Codec.LONG.fieldOf("until").forGetter(Piece::until)).apply(i, Piece::new));
    }

    static final Codec<Gutter> CODEC = Piece.CODEC.listOf().fieldOf("pieces").xmap(Gutter::new, g -> g.pieces).codec();
    private static final SavedDataType<Gutter> TYPE = new SavedDataType<>(Frostbound.id("wild_gutters"), Gutter::new, CODEC);
    private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE, EVERY = 4;

    private final List<Piece> pieces = new ArrayList<>();

    Gutter() {}

    private Gutter(List<Piece> pieces) { this.pieces.addAll(pieces); }

    static Gutter get(MinecraftServer server) { return server.getDataStorage().computeIfAbsent(TYPE); }

    /** One block of it, if there may be one: false if something is there, or somebody, or if creatures may not change this world. */
    static boolean put(ServerLevel level, BlockPos at, int ticks) {
        if (!level.getGameRules().get(GameRules.MOB_GRIEFING)) return false;
        BlockState was = level.getBlockState(at);
        if (!was.isAir() && !was.is(Blocks.SNOW)) return false;
        if (warm(level, at) || !level.getEntitiesOfClass(LivingEntity.class, new AABB(at).inflate(0.12, 0, 0.12), LivingEntity::isAlive).isEmpty()) return false;
        if (!level.setBlock(at, Blocks.PACKED_ICE.defaultBlockState(), QUIETLY)) return false;
        Gutter all = get(level.getServer());
        all.pieces.add(new Piece(level.dimension(), at.immutable(), was, level.getGameTime() + ticks));
        all.setDirty();
        return true;
    }

    static void tick(ServerTickEvent.Post event) { if (event.getServer().getTickCount() % EVERY == 0) get(event.getServer()).sweep(event.getServer(), List.of()); }

    /** Its gargoyle is gone. */
    static void melt(ServerLevel level, Collection<BlockPos> these) { if (!these.isEmpty()) get(level.getServer()).sweep(level.getServer(), these); }

    private void sweep(MinecraftServer server, Collection<BlockPos> now) {
        if (pieces.isEmpty()) return;
        List<Piece> due = new ArrayList<>();
        for (Iterator<Piece> it = pieces.iterator(); it.hasNext(); ) {
            Piece p = it.next();
            ServerLevel level = server.getLevel(p.world);
            if (level != null && !level.isLoaded(p.at)) continue;
            if (level != null && level.getBlockState(p.at).is(Blocks.PACKED_ICE) && level.getGameTime() < p.until && !now.contains(p.at) && !warm(level, p.at)) continue;
            it.remove();
            if (level != null) due.add(p);
            setDirty();
        }
        if (due.isEmpty()) return;
        for (Piece p : due) giveBack(server.getLevel(p.world), p);
        Piece one = due.getFirst();
        server.getLevel(one.world).playSound(null, one.at, CathedralLife.MELT.get(), SoundSource.BLOCKS, 0.6F, 1);
    }

    /** If somebody has put something else there in the meantime it is theirs. If they have only broken the ice, there is snow again where there was snow. */
    private static void giveBack(ServerLevel level, Piece p) {
        BlockState there = level.getBlockState(p.at);
        boolean ice = there.is(Blocks.PACKED_ICE);
        if (!ice && !(there.isAir() && !p.was.isAir())) return;
        level.setBlock(p.at, p.was.isAir() || p.was.canSurvive(level, p.at) ? p.was : Blocks.AIR.defaultBlockState(), QUIETLY);
        if (ice) level.sendParticles(ParticleTypes.FALLING_WATER, p.at.getX() + 0.5, p.at.getY() + 0.6, p.at.getZ() + 0.5, 5, 0.3, 0.3, 0.3, 0);
    }

    /** A torch or a fire two blocks away at most. The windows of this land shine as well, but they are cold. */
    static boolean warm(ServerLevel level, BlockPos at) {
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-2, -1, -2), at.offset(2, 2, 2))) if (burns(level.getBlockState(p))) return true;
        return false;
    }

    private static boolean burns(BlockState state) {
        if (state.isAir()) return false;
        if (state.is(Blocks.TORCH) || state.is(Blocks.WALL_TORCH) || state.is(Blocks.FIRE) || state.is(Blocks.LAVA)) return true;
        return state.is(ModTags.Blocks.WARMTH_SOURCES) && state.getOptionalValue(BlockStateProperties.LIT).orElse(true);
    }
}
