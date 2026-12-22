package dev.frostbound.citadel;

import dev.frostbound.castle.SantaCitadel;
import dev.frostbound.core.FrostboundWorldData;
import dev.frostbound.entity.FrostSpawns;
import dev.frostbound.realm.CitadelSite;
import dev.frostbound.realm.RealmModule;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Sees to it that the right people are in the Great Hall: one sleeping king and one captive Santa while the winter is
 * cursed, one free Santa and no ice ever after. It also finishes a liberation that a server stop cut short.
 */
final class CitadelKeeper {
    private static final double CALL = 112.0;
    static final Arena ARENA = new Arena(CitadelSite.CENTRE);

    static void init(IEventBus gameBus) {
        gameBus.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel level && level.dimension() == RealmModule.REALM && level.getGameTime() % 40 == 0) keep(level, ARENA);
        });
    }

    static void keep(ServerLevel level, Arena arena) {
        Vec3 throne = Vec3.atBottomCenterOf(arena.at(SantaCitadel.KING));
        if (level.getPlayers(p -> p.position().closerThan(throne, CALL)).isEmpty() || !awake(level, arena)) return;
        boolean freed = FrostboundWorldData.get(level.getServer()).isSantaRescued();
        AABB hall = arena.hall().inflate(8.0);
        if (!freed && level.getEntitiesOfClass(FrostKing.class, hall).isEmpty()) {
            FrostSpawns.garrison(level, "frost_king", arena.at(SantaCitadel.KING), 180.0F);
        }
        var santas = Liberation.santas(level, arena);
        if (santas.isEmpty()) {
            FrostSpawns.garrison(level, "santa_claus", arena.at(SantaCitadel.SANTA), 180.0F);
        } else if (freed && !santas.getFirst().isFree() && santas.getFirst().tickCount < 400
                &&  level.getEntitiesOfClass(FrostKing.class, hall).isEmpty()) {
            Liberation.openCage(level, arena, 1);
            santas.getFirst().release(arena, Set.of());
        }
    }

    /** Whether every chunk of the hall is here with its entities, so that nobody is called twice. */
    private static boolean awake(ServerLevel level, Arena arena) {
        BlockPos from = arena.at(SantaCitadel.HALL_MIN), to = arena.at(SantaCitadel.HALL_MAX);
        for (int x = SectionPos.blockToSectionCoord(from.getX()); x <= SectionPos.blockToSectionCoord(to.getX()); x++)
            for (int z = SectionPos.blockToSectionCoord(from.getZ()); z <= SectionPos.blockToSectionCoord(to.getZ()); z++)
                if (!level.hasChunk(x, z) || !level.areEntitiesLoaded(ChunkPos.pack(x, z))) return false;
        return true;
    }

    private CitadelKeeper() {}
}
