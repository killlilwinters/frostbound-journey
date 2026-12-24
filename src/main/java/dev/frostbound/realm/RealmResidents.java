package dev.frostbound.realm;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.Frostbound;
import dev.frostbound.citadel.WorkshopElf;
import dev.frostbound.core.ServerTasks;
import dev.frostbound.entity.FrostSpawns;
import dev.frostbound.sweet.SweetModule;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.properties.RailShape;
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
                for (Spawn spawn : pending) {
                    if (spawn.id.equals("gift_cart")) roll(level, spawn.pos);
                    else if (spawn.id.equals("nettie_nougat")) {
                        if (FrostSpawns.garrison(level, "workshop_elf", spawn.pos, 90) instanceof WorkshopElf elf) elf.beNettie();
                    }
                    else FrostSpawns.garrison(level, spawn.id, spawn.pos, spawn.id.equals("workshop_elf") ? 90 : 180);
                }
            }
        });
    }

    /** A cart with presents that nobody has sent and nobody waits for: it starts off as soon as somebody is near enough to see it. */
    private static void roll(ServerLevel level, BlockPos rail) {
        var state = level.getBlockState(rail);
        if (!(state.getBlock() instanceof BaseRailBlock track)) return;
        var cart = SweetModule.GIFT_MINECART_TYPE.get().create(level, EntitySpawnReason.STRUCTURE);
        if (cart == null) return;
        boolean northSouth = state.getValue(track.getShapeProperty()) == RailShape.NORTH_SOUTH;
        cart.setInitialPos(rail.getX() + 0.5, rail.getY() + 0.0625, rail.getZ() + 0.5);
        cart.setYRot(northSouth ? 90 : 0);
        cart.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("chests/gift_cart")), level.getRandom().nextLong());
        double push = (Math.floorDiv(northSouth ? rail.getX() : rail.getZ(), 3) & 1) == 0 ? 0.35 : -0.35;       // carts that stand together go the same way
        cart.setDeltaMovement(northSouth ? 0 : push, 0, northSouth ? push : 0);
        level.addFreshEntity(cart);
    }

    private RealmResidents() {}
}
