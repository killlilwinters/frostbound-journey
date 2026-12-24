package dev.frostbound.sweet;

import dev.frostbound.core.FrostboundWorldData;
import dev.frostbound.registry.ModSounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The darkness at the far end of a railway tunnel. Trains come out of it and drive into it, and nobody has ever seen the other side. Only the block that a line of rails runs up to does
 * anything. The timetable follows from the clock alone: trains that go east or south leave first, the ones the other way half a round later, so both ends of a bridge take turns.
 */
public class RailPortalBlock extends Block implements EntityBlock {
    /** How much room there is in the rock for a train that has not come out yet. */
    static final int DEEP = 16;
    static final int ROUND = 4800, NOTICE = 120;
    private static final double NEAR = 112;
    /** Lines on which a train is due, for the signals along them. */
    private static final Map<Level, Map<BlockPos, Long>> DUE = new WeakHashMap<>();

    public RailPortalBlock(Properties properties) { super(properties); }

    static void tick(Level level, BlockPos pos, BlockState state, BlockEntity self) {
        long now = level.getGameTime();
        if (now % 20 != 0 || !(level instanceof ServerLevel world)) return;
        for (Direction out : Direction.Plane.HORIZONTAL) {
            long phase = Math.floorMod(now + (out.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 0 : ROUND / 2), (long) ROUND);
            if (phase != 0 && phase != ROUND - NOTICE) continue;
            if (!world.hasNearbyAlivePlayer(pos.getX(), pos.getY(), pos.getZ(), NEAR)) continue;
            if (phase == 0) send(world, pos, out);
            else if (RailLine.at(world, pos.relative(out), out) != null) announce(world, pos);
        }
    }

    /** A whistle from deep inside the mountain, and the signals change. */
    static void announce(ServerLevel level, BlockPos pos) {
        DUE.computeIfAbsent(level, l -> new HashMap<>()).put(pos.immutable(), level.getGameTime() + NOTICE + 60);
        level.playSound(null, pos, ModSounds.TRAIN_WHISTLE.get(), SoundSource.NEUTRAL, 3.5F, 0.72F);
    }

    static boolean due(Level level, BlockPos near, double within) {
        Map<BlockPos, Long> all = DUE.get(level);
        if (all == null) return false;
        all.values().removeIf(until -> until < level.getGameTime());
        return all.keySet().stream().anyMatch(p -> p.closerThan(near, within));
    }

    /** Now and then one of the cars is not a present at all. Nobody at the station has signed for it. */
    static @Nullable FestiveLocomotive send(ServerLevel level, BlockPos portal, Direction out) {
        return send(level, portal, out, level.getRandom().nextInt(6) == 0 ? 1 + level.getRandom().nextInt(4) : 0);
    }

    /** A train of four cars, or six once the year has turned. The last but one is open, for whoever wants to come along. {@code powder} is the car with the TNT, 0 for none. */
    static @Nullable FestiveLocomotive send(ServerLevel level, BlockPos portal, Direction out, int powder) {
        RailLine line = RailLine.outOf(level, portal.relative(out), out, DEEP);
        if (line == null) return null;
        Vec3 mouth = line.at(line.entrance());
        if (!level.getEntitiesOfClass(FestiveLocomotive.class, new AABB(mouth, mouth).inflate(96, 24, 96), l -> l.express() || l.distanceToSqr(mouth) < 14 * 14).isEmpty()) return null;
        FestiveLocomotive engine = SweetModule.FESTIVE_LOCOMOTIVE_TYPE.get().create(level, EntitySpawnReason.EVENT);
        if (engine == null) return null;
        boolean newYear = FrostboundWorldData.get(level.getServer()).isSantaRescued();
        List<AbstractMinecart> cars = new ArrayList<>();
        int many = newYear ? 6 : 4;
        for (int k = 0; k < many; k++) {
            AbstractMinecart car = (k == many - 2 ? EntityTypes.MINECART : k > 0 && k == powder ? EntityTypes.TNT_MINECART : SweetModule.GIFT_MINECART_TYPE.get()).create(level, EntitySpawnReason.EVENT);
            if (car instanceof GiftMinecart gifts) gifts.carry(k);
            if (car != null) cars.add(car);
        }
        engine.depart(line, cars, newYear);
        level.addFreshEntity(engine);
        cars.forEach(level::addFreshEntity);
        return engine;
    }

    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new SweetModule.PortalEntity(pos, state); }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return !level.isClientSide() && type == SweetModule.PORTAL.get() ? (BlockEntityTicker<T>) (BlockEntityTicker<BlockEntity>) RailPortalBlock::tick : null;
    }
}
