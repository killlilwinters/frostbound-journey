package dev.frostbound.realm;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.Frostbound;
import dev.frostbound.core.ServerTasks;
import dev.frostbound.entity.FrostSpawns;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerLevelAccessor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.registries.*;

/** Elves, prisoners and guards of the realm. World generation runs on workers, so they are noted there and appear when the chunk first loads. */
final class RealmResidents {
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

    static void init(IEventBus bus) {
        DATA.register(bus);
        NeoForge.EVENT_BUS.addListener(RealmResidents::load);
    }

    /** Notes that this mob should stand here once the chunk is loaded for the first time. */
    static void await(ServerLevelAccessor level, String mob, BlockPos pos) {
        var chunk = level.getChunk(pos);
        var pending = new ArrayList<>(chunk.getData(SPAWNS));
        Spawn spawn = new Spawn(mob, pos.immutable());
        if (pending.contains(spawn)) return;
        pending.add(spawn);
        chunk.setData(SPAWNS, List.copyOf(pending));
    }

    static boolean queued(ServerLevel level, BlockPos pos) {
        var pending = level.getChunk(pos).getExistingDataOrNull(SPAWNS);
        return pending != null && pending.stream().filter(spawn -> spawn.pos.equals(pos)).count() == 1;
    }

    // The note survives promotion of the proto-chunk and is used up on the first full load.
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

    private RealmResidents() {}
}
