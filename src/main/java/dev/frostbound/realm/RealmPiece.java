package dev.frostbound.realm;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.Frostbound;
import dev.frostbound.core.ServerTasks;
import dev.frostbound.entity.FrostSpawns;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.registries.*;

final class RealmPiece extends TemplateStructurePiece {
    private record Spawn(String id, BlockPos pos) {
        static final Codec<Spawn> CODEC = RecordCodecBuilder.create(b -> b.group(
                Codec.STRING.fieldOf("id").forGetter(Spawn::id), BlockPos.CODEC.fieldOf("pos").forGetter(Spawn::pos)
        ).apply(b, Spawn::new));
    }

    private static final DeferredRegister<AttachmentType<?>> DATA =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Frostbound.MODID);
    private static final DeferredHolder<AttachmentType<?>, AttachmentType<List<Spawn>>> SPAWNS =
            DATA.register("realm_spawns", () -> AttachmentType.builder(() -> List.<Spawn>of())
                    .serialize(Spawn.CODEC.listOf().fieldOf("pending")).build());
    private static final Set<String> ANCHORS = Set.of("bridge_anchor", "cottage_entrance", "chimney_smoke",
            "frost_king_spawn", "santa_cage_origin", "pylon_1", "pylon_2", "pylon_3", "brazier_left", "brazier_right",
            "cavalry_gate_origin", "clockwork_gear_5", "clockwork_gear_7", "nutcracker_sentinel");

    static void init(IEventBus bus) {
        DATA.register(bus);
        NeoForge.EVENT_BUS.addListener(RealmPiece::load);
    }

    private static StructurePlaceSettings settings(Rotation rotation) {
        return new StructurePlaceSettings().setRotation(rotation).setKnownShape(true).setIgnoreEntities(true)
                .addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK);
    }

    RealmPiece(StructureTemplateManager manager, Identifier template, BlockPos pos, Rotation rotation) {
        super(RealmModule.PIECE.get(), 0, manager, template, template.toString(), settings(rotation), pos);
    }

    RealmPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(RealmModule.PIECE.get(), tag, context.structureTemplateManager(),
                id -> settings(Rotation.valueOf(tag.getStringOr("Rotation", "NONE"))));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putString("Rotation", getRotation().name());
    }

    static boolean handles(String name) {
        return ANCHORS.contains(name) || name.equals("workshop_elf") || name.equals("courtyard_spawn");
    }

    @Override
    protected void handleDataMarker(String name, BlockPos pos, ServerLevelAccessor level, RandomSource random, BoundingBox box) {
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        if (!handles(name)) Frostbound.LOGGER.warn("Unknown realm marker {} at {}", name, pos);
        String mob = switch (name) {
            case "workshop_elf" -> "workshop_elf";
            case "courtyard_spawn" -> switch (CitadelAnchors.COURTYARD_SPAWNS.indexOf(pos) / 2) {
                case 0 -> "nutcracker_golem";
                case 1 -> "ice_walker";
                default -> "frost_brute";
            };
            default -> null;
        };
        if (mob != null) {
            var chunk = level.getChunk(pos);
            var pending = new ArrayList<>(chunk.getData(SPAWNS));
            Spawn spawn = new Spawn(mob, pos.immutable());
            if (pending.contains(spawn)) return;
            pending.add(spawn);
            chunk.setData(SPAWNS, List.copyOf(pending));
        }
    }

    static boolean queued(ServerLevel level, BlockPos pos) {
        var pending = level.getChunk(pos).getExistingDataOrNull(SPAWNS);
        return pending != null && pending.stream().filter(spawn -> spawn.pos.equals(pos)).count() == 1;
    }

    // Worldgen runs on workers. Persist intent through proto-chunk promotion and consume on the first full load.
    private static void load(ChunkEvent.Load event) {
        var chunk = event.getChunk();
        if (!(event.getLevel() instanceof ServerLevel level) || !chunk.hasData(SPAWNS)) return;
        ServerTasks.schedule(1, () -> {
            var cp = chunk.getPos();
            if (level.getChunkSource().getChunkNow(cp.x(), cp.z()) != chunk) return;
            var pending = chunk.removeData(SPAWNS);
            if (pending != null) {
                for (Spawn spawn : pending) FrostSpawns.garrison(level, spawn.id, spawn.pos, spawn.id.equals("workshop_elf") ? 90 : 180);
            }
        });
    }
}
