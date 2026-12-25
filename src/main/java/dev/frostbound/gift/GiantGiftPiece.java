package dev.frostbound.gift;

import dev.frostbound.Frostbound;
import dev.frostbound.castle.BlockSpecs;
import dev.frostbound.castle.Canvas;
import dev.frostbound.castle.GiantGift;
import dev.frostbound.entity.ModEntities;
import dev.frostbound.entity.mob.FrostBrute;
import dev.frostbound.sweet.SweetModule;
import dev.frostbound.tale.LoreBooks;
import dev.frostbound.tale.LoreSigns;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import org.jspecify.annotations.Nullable;

/** Puts a {@link GiantGift} into the snow, and somebody into it. Only the kind, the seed and the turn are saved. */
final class GiantGiftPiece extends StructurePiece {
    private static final int R = GiantGift.REACH, DOWN = GiantGift.DOWN, UP = GiantGift.UP, FOOT = 9;
    private static final Map<String, Plan> PLANS = new LinkedHashMap<>(8, 0.75F, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, Plan> eldest) { return size() > 6; }
    };

    private record Plan(GiantGift gift, BlockState[] states) {
        static Plan of(GiantGift.Kind kind, long design, int turn) {
            synchronized (PLANS) {
                return PLANS.computeIfAbsent(kind + ":" + design + ":" + turn, key -> {
                    var gift = new GiantGift(kind, design);
                    var states = BlockSpecs.states(gift);
                    for (int i = 1; i < states.length; i++) states[i] = states[i].rotate(Rotation.values()[turn]);
                    return new Plan(gift, states);
                });
            }
        }
    }

    final GiantGift.Kind kind;
    private final long design;
    private final int turn;
    private final BlockPos at;

    GiantGiftPiece(GiantGift.Kind kind, long design, int turn, BlockPos at) {
        super(GiftModule.GIANT_GIFT_BOX.get(), 0, new BoundingBox(at.getX() - R, at.getY() - DOWN - FOOT, at.getZ() - R, at.getX() + R, at.getY() + UP, at.getZ() + R));
        this.kind = kind;
        this.design = design;
        this.turn = turn;
        this.at = at;
    }

    GiantGiftPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(GiftModule.GIANT_GIFT_BOX.get(), tag);
        kind = GiantGift.Kind.valueOf(tag.getStringOr("Kind", "NESTED"));
        design = tag.getLongOr("Seed", 0);
        turn = tag.getIntOr("Turn", 0) & 3;
        at = new BlockPos(boundingBox.minX() + R, boundingBox.minY() + DOWN + FOOT, boundingBox.minZ() + R);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("Kind", kind.name());
        tag.putLong("Seed", design);
        tag.putInt("Turn", turn);
    }

    /** A place of the drawing in the world. */
    BlockPos at(int x, int y, int z) { return at.offset(new BlockPos(x, y, z).rotate(Rotation.values()[turn])); }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator, RandomSource random, BoundingBox clip, ChunkPos chunk, BlockPos reference) {
        Plan plan = Plan.of(kind, design, turn);
        var gift = plan.gift;
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) {
            BlockPos column = at(x, 0, z);
            if (!clip.isInside(new BlockPos(column.getX(), clip.minY(), column.getZ()))) continue;
            boolean box = Math.max(Math.abs(x), Math.abs(z)) <= kind.half;
            int lowest = Integer.MAX_VALUE;
            for (int y = -DOWN; y <= UP; y++) {
                int id = gift.cell(x, y, z);
                if (id == 0) continue;
                BlockPos p = column.above(y);
                BlockState there = level.getBlockState(p), wanted = plan.states[id];
                if (id == 1 && there.isAir()) continue;
                // what lies round about it does not cut into a hill, and does not hang over a dip either
                if (!box && y < kind.tall - 1 && !(there.canBeReplaced() || there.getBlock() instanceof LeavesBlock)) continue;
                if (!box && y == 0 && !wanted.canSurvive(level, p)) {
                    BlockState below = level.getBlockState(p.below());
                    if (!below.canBeReplaced() || !level.getBlockState(p.below(2)).isFaceSturdy(level, p.below(2), Direction.UP)) continue;
                    level.setBlock(p.below(), Blocks.SNOW_BLOCK.defaultBlockState(), flags);
                    if (!wanted.canSurvive(level, p)) continue;
                }
                level.setBlock(p, wanted, flags);
                if (wanted.getBlock() instanceof CrossCollisionBlock) level.getChunk(p).markPosForPostProcessing(p);
                if (id > 1) lowest = Math.min(lowest, y);
            }
            int foot = gift.leg[gift.column(x, z)];
            if (foot == 0 || lowest == Integer.MAX_VALUE) continue;
            for (int k = 1; k <= FOOT; k++) {
                BlockPos p = column.above(lowest - k);
                if (!level.getBlockState(p).canBeReplaced()) break;
                level.setBlock(p, plan.states[foot], flags);
            }
        }
        for (var s : gift.signs) if (clip.isInside(at(s.x(), s.y(), s.z())) && level.getBlockEntity(at(s.x(), s.y(), s.z())) instanceof SignBlockEntity sign) LoreSigns.write(sign, s.key());
        for (var b : gift.books) if (clip.isInside(at(b.x(), b.y(), b.z())) && level.getBlockEntity(at(b.x(), b.y(), b.z())) instanceof LecternBlockEntity desk) desk.setBook(LoreBooks.of(b.key()));
        for (var c : gift.chests) if (clip.isInside(at(c.x(), c.y(), c.z()))) RandomizableContainer.setBlockEntityLootTable(level, random, at(c.x(), c.y(), c.z()), ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id(c.table())));
        for (var m : gift.markers) {
            BlockPos p = at(m.x(), m.y(), m.z());
            if (!clip.isInside(p)) continue;
            if (Math.max(Math.abs(m.x()), Math.abs(m.z())) > kind.half) p = new BlockPos(p.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ()), p.getZ());
            await(level, m, p, Rotation.values()[turn].rotate(Direction.byName(m.facing())), random);
        }
    }

    // ---------------------------------------------------------------------------------------------------- whoever is in it
    private static void await(WorldGenLevel level, Canvas.Marker m, BlockPos at, Direction look, RandomSource random) {
        switch (m.name()) {
            case "pet" -> {
                EntityType<? extends Mob> type = switch (random.nextInt(5)) {
                    case 0, 1 -> EntityTypes.WOLF;
                    case 2 -> EntityTypes.FOX;
                    default -> EntityTypes.CAT;
                };
                add(level, type, at, look, pet -> {
                    if (pet instanceof AgeableMob young) young.setAge(-24000);
                    if (type == EntityTypes.FOX) pet.setComponent(DataComponents.FOX_VARIANT, net.minecraft.world.entity.animal.fox.Fox.Variant.SNOW);
                });
            }
            case "goblin" -> add(level, ModEntities.SNOWBALL_GOBLIN.get(), at, look, g -> ((Mob) g).setHomeTo(at, 10));
            case "thief" -> add(level, ModEntities.SNOWBALL_GOBLIN.get(), at, look, g -> {
                g.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(GiftTier.values()[random.nextInt(4)].block()));
                g.setGuaranteedDrop(EquipmentSlot.OFFHAND);
            });
            case "sled" -> add(level, ModEntities.SLED.get(), at, look, s -> {});
            case "brute" -> add(level, ModEntities.FROST_BRUTE.get(), at, look, FrostBrute::sleep);
            case "mimic" -> add(level, GiftModule.GIFT_MIMIC.get(), at, look, g -> g.wrap(GiftTier.values()[random.nextInt(4)]));
            case "sentry" -> TinSentry.stand(level, at, look);
            case "cart" -> add(level, SweetModule.GIFT_MINECART_TYPE.get(), at, look, cart -> {
                cart.setLootTable(GiftTier.GREEN.lootTable("good"), random.nextLong());
                cart.setDeltaMovement(look.getStepX() * 0.4, 0, look.getStepZ() * 0.4);
            });
            default -> throw new IllegalArgumentException("Nobody by the name of " + m.name());
        }
    }

    private static <T extends Entity> @Nullable T add(WorldGenLevel level, EntityType<T> type, BlockPos at, Direction look, Consumer<T> dress) {
        T entity = type.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
        if (entity == null) return null;
        var ground = level.getBlockState(at).getCollisionShape(level, at);                                   // snow lies deep in places
        entity.snapTo(at.getX() + 0.5, at.getY() + 0.02 + (ground.isEmpty() ? 0 : ground.max(Direction.Axis.Y)), at.getZ() + 0.5, look.toYRot(), 0);
        for (int k = 0; k < 6 && !level.noCollision(entity, entity.getBoundingBox().deflate(0.05)); k++) entity.setPos(entity.getX(), entity.getY() + 0.5, entity.getZ());
        if (entity instanceof Mob mob) {
            mob.setYHeadRot(look.toYRot());
            mob.setYBodyRot(look.toYRot());
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), EntitySpawnReason.STRUCTURE, null);
            mob.setPersistenceRequired();
        }
        dress.accept(entity);
        level.addFreshEntityWithPassengers(entity);
        return entity;
    }

}
