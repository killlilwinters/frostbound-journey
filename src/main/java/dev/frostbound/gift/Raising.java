package dev.frostbound.gift;

import dev.frostbound.castle.BlockSpecs;
import dev.frostbound.castle.Canvas;
import dev.frostbound.castle.LittleBuild;
import dev.frostbound.core.ServerTasks;
import dev.frostbound.sweet.SweetModule;
import dev.frostbound.tale.LoreSigns;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A {@link LittleBuild} that stands up out of a present, layer by layer. It takes the place of air, snow and grass and of nothing else, so whatever somebody has built stays as it is. */
final class Raising {
    private static final int LAYER = 2, FOOT = 3;

    private record Part(BlockPos at, BlockState state, int layer) {}

    private final Unwrapping u;
    private final LittleBuild build;
    private final BlockState[] states;
    private final Rotation turn;
    private final BlockPos middle;
    private final List<Part> parts = new ArrayList<>();
    /** For how long it stands, or 0 for good. */
    private int ticks;

    private Raising(Unwrapping u, LittleBuild build, BlockPos middle, Direction front) {
        this.u = u;
        this.build = build;
        this.middle = middle;
        states = BlockSpecs.states(build);
        turn = switch (front) {
            case WEST -> Rotation.CLOCKWISE_90;
            case NORTH -> Rotation.CLOCKWISE_180;
            case EAST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    /** Beside the one who unwraps it, its front towards them. False when there is no room. */
    static boolean beside(Unwrapping u, LittleBuild.Kind kind) {
        Direction front = u.toward();
        LittleBuild build = new LittleBuild(kind, u.random.nextLong());
        for (int away = kind.half - 1; away <= kind.half + 3; away += 2) {
            Raising r = new Raising(u, build, u.pos.relative(front.getOpposite(), Math.max(0, away)), front);
            if (!r.fits()) continue;
            r.go();
            return true;
        }
        return false;
    }

    /** Around somebody, for a while. Whatever of it is still there when the time is over goes again, and nothing else. */
    static boolean around(Unwrapping u, LittleBuild.Kind kind, BlockPos middle, int ticks) {
        Raising r = new Raising(u, new LittleBuild(kind, u.random.nextLong()), middle, Direction.SOUTH);
        if (!r.fits()) return false;
        r.ticks = ticks;
        r.go();
        return true;
    }

    private BlockPos at(int x, int y, int z) { return middle.offset(new BlockPos(x, y, z).rotate(turn)); }

    /** Gathers what has to be set, and says whether nearly all of it can be. */
    private boolean fits() {
        ServerLevel level = u.level;
        int blocked = 0;
        for (int x = -build.reach; x <= build.reach; x++) for (int z = -build.reach; z <= build.reach; z++) {
            for (int y = 0; y <= build.up; y++) {
                int cell = build.cell(x, y, z);
                if (cell == 0) continue;
                BlockPos at = at(x, y, z);
                if (!level.isLoaded(at) || level.isOutsideBuildHeight(at)) return false;
                BlockState there = level.getBlockState(at);
                if (!there.canBeReplaced() || !there.getFluidState().isEmpty()) {
                    // the ground may look in at the foot of a wall, but not at a door, and nothing that somebody has put there is in the way
                    if (y > 1 || there.hasBlockEntity() || !states[cell].canOcclude() && y > 0) return false;
                    blocked++;
                } else if (cell > 1 || !there.isAir()) parts.add(new Part(at, states[cell], y));
            }
            int foot = build.leg[build.column(x, z)];
            if (foot == 0) continue;
            int deep = 1;
            while (deep <= FOOT && level.getBlockState(at(x, -deep, z)).canBeReplaced()) deep++;
            if (deep > FOOT) return false;
            for (int k = 1; k < deep; k++) parts.add(new Part(at(x, -k, z), states[foot], 0));
        }
        return parts.size() > blocked * 9;
    }

    private void go() {
        ServerLevel level = u.level;
        for (int layer = 0; layer <= build.up; layer++) {
            int now = layer;
            List<Part> these = parts.stream().filter(p -> p.layer == now).toList();
            if (these.isEmpty()) continue;
            ServerTasks.schedule(1 + layer * LAYER, () -> {
                for (Part p : these) {
                    BlockState was = level.getBlockState(p.at);
                    if (!was.canBeReplaced()) continue;
                    if (ticks > 0 && !p.state.isAir()) Fleeting.put(level, p.at, p.state.rotate(turn), was, ticks);
                    level.setBlock(p.at, p.state.rotate(turn), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    if (!p.state.isAir() && u.random.nextInt(3) == 0) u.puff(new BlockParticleOption(ParticleTypes.BLOCK, p.state), Vec3.atCenterOf(p.at), 5, 0.4, 0.05);
                }
                these.stream().filter(p -> !p.state.isAir()).findAny().ifPresent(p -> p.state.getSoundsAsHolder(level).flatMap(s -> s.value().placeSound()).ifPresent(h -> level.playSound(null, p.at, h.value(), SoundSource.BLOCKS, 0.9F, 0.8F + now * 0.05F)));
            });
        }
        ServerTasks.schedule(2 + (build.up + 1) * LAYER, this::furnish);
    }

    /** Fences and panes reach for each other, chests are filled, signs are written, and whoever belongs to it moves in. */
    private void furnish() {
        ServerLevel level = u.level;
        for (Part p : parts) {
            BlockState now = level.getBlockState(p.at), joined = Block.updateFromNeighbourShapes(now, level, p.at);
            if (joined != now && !joined.isAir()) level.setBlock(p.at, joined, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        for (Canvas.Chest c : build.chests) if (level.getBlockEntity(at(c.x(), c.y(), c.z())) instanceof RandomizableContainerBlockEntity box) box.setLootTable(Unwrapping.table(c.table()), u.random.nextLong());
        for (Canvas.Text t : build.signs) if (level.getBlockEntity(at(t.x(), t.y(), t.z())) instanceof SignBlockEntity sign) LoreSigns.write(sign, t.key());
        for (Canvas.Marker m : build.markers) {
            BlockPos at = at(m.x(), m.y(), m.z());
            if (m.name().equals("face")) face(at);
            else if (m.name().equals("cart")) u.spawn(SweetModule.GIFT_MINECART_TYPE.get(), Vec3.atBottomCenterOf(at).add(0, 0.1, 0), cart -> {
                Direction way = turn.rotate(Direction.EAST);
                cart.setLootTable(u.tier.lootTable("good"), u.random.nextLong());
                cart.setDeltaMovement(way.getStepX() * 0.4, 0, way.getStepZ() * 0.4);
            });
        }
    }

    /** The head of whoever opened the present, looking at them. */
    private void face(BlockPos at) {
        if (!u.level.getBlockState(at).canBeReplaced()) return;
        float yaw = (float) Math.toDegrees(Math.atan2(u.player.getX() - at.getX() - 0.5, at.getZ() + 0.5 - u.player.getZ()));
        u.level.setBlockAndUpdate(at, Blocks.PLAYER_HEAD.defaultBlockState().setValue(SkullBlock.ROTATION, RotationSegment.convertToSegment(yaw)));
        if (u.level.getBlockEntity(at) instanceof SkullBlockEntity head) head.applyComponentsFromItemStack(head(u.player));
    }

    static ItemStack head(net.minecraft.world.entity.player.Player of) {
        ItemStack head = new ItemStack(Items.PLAYER_HEAD);
        head.set(DataComponents.PROFILE, ResolvableProfile.createResolved(of.getGameProfile()));
        return head;
    }
}
