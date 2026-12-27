package dev.frostbound.village;

import com.mojang.serialization.Codec;
import dev.frostbound.Frostbound;
import dev.frostbound.core.ServerTasks;
import dev.frostbound.entity.ModEntities;
import dev.frostbound.entity.golem.NutcrackerGolem;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.sensing.GolemSensor;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Whom the villagers call when they are afraid. In the snow it is a nutcracker, in the canyon an iron golem to whom somebody has given a hat and a coat. Which land wears what is decided by the
 * data map of villager types, so a village in a land we know nothing about gets the golem it always had.
 */
public final class VillageGuards {
    private static final DeferredRegister<VillagerType> TYPES = DeferredRegister.create(Registries.VILLAGER_TYPE, Frostbound.MODID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Frostbound.MODID);

    /** The people of the praline canyons. */
    public static final ResourceKey<VillagerType> CANYON = ResourceKey.create(Registries.VILLAGER_TYPE, Frostbound.id("canyon"));
    /** An iron golem in a hat and a duster coat. It is the same golem underneath, cracks and poppies included. */
    public static final Supplier<AttachmentType<Boolean>> DUSTER = ATTACHMENTS.register("duster_coat", () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL.fieldOf("worn")).sync(ByteBufCodecs.BOOL).build());

    static void init(IEventBus modBus) {
        TYPES.register("canyon", VillagerType::new);
        TYPES.register(modBus);
        ATTACHMENTS.register(modBus);
        NeoForge.EVENT_BUS.addListener(VillageGuards::called);
    }

    private static void called(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getLevel() instanceof ServerLevel level) || event.getEntity().getType() != EntityTypes.IRON_GOLEM || !(event.getEntity() instanceof IronGolem golem)
            || golem.getSpawnType() != EntitySpawnReason.MOB_SUMMONED) return;
        ResourceKey<VillagerType> people = VillagerType.byBiome(level.getBiome(golem.blockPosition()));
        if (people == VillagerType.SNOW) {
            event.setCanceled(true);
            ServerTasks.schedule(1, () -> nutcracker(level, golem));
        } else dress(golem, people);
    }

    public static void dress(IronGolem golem, ResourceKey<VillagerType> people) {
        if (people == CANYON) golem.setData(DUSTER, true);
    }

    static NutcrackerGolem nutcracker(ServerLevel level, IronGolem instead) {
        NutcrackerGolem guard = ModEntities.NUTCRACKER_GOLEM.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        if (guard == null) return null;
        guard.snapTo(instead.position(), instead.getYRot(), 0);
        if (!level.noCollision(guard)) {                                                                          // a nutcracker is taller than an iron golem, and its hat should not end up in a roof
            for (BlockPos p : BlockPos.withinClippedManhattan(instead.blockPosition(), 8, 4, 8)) {
                guard.snapTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, instead.getYRot(), 0);
                if (level.noCollision(guard) && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)) break;
                guard.snapTo(instead.position(), instead.getYRot(), 0);
            }
        }
        level.addFreshEntity(guard);
        return guard;
    }

    /** Villagers only know iron golems by sight. Without this they would call one nutcracker after another. */
    public static void showUp(ServerLevel level, IronGolem guard) {
        for (Villager villager : level.getEntitiesOfClass(Villager.class, guard.getBoundingBox().inflate(16, 8, 16))) GolemSensor.golemDetected(villager);
    }

    private VillageGuards() {}
}
