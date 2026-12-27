package dev.frostbound.tale;

import dev.frostbound.Frostbound;
import dev.frostbound.entity.ModEntities;
import dev.frostbound.entity.mob.GildedWarden;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Whoever is the first to open the chest beneath the altar may find that it is guarded after all. */
final class Reliquary {
    private static final ResourceKey<LootTable> TABLE = ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("chests/reliquary"));

    /** On a chest whose guard has been asked once whether it wakes. */
    private static final String ASKED = "frostbound_guard_asked";

    private Reliquary() {}

    static void install(IEventBus bus) {
        bus.addListener(Reliquary::onOpen);
    }

    private static void onOpen(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(level.getBlockEntity(event.getPos()) instanceof RandomizableContainerBlockEntity chest) || !TABLE.equals(chest.getLootTable())) return;
        Player thief = event.getEntity();
        boolean builds = thief.isSecondaryUseActive() && !(thief.getMainHandItem().isEmpty() && thief.getOffhandItem().isEmpty());      // then the chest stays shut
        if (level.getDifficulty() == Difficulty.PEACEFUL || thief.isSpectator() || builds || chest.getPersistentData().getBooleanOr(ASKED, false)) return;
        chest.getPersistentData().putBoolean(ASKED, true);
        chest.setChanged();
        if (level.getRandom().nextFloat() <= 0.65F) awaken(level, event.getPos(), thief);
    }

    /** It stands up between the thief and the stairs. */
    static boolean awaken(ServerLevel level, BlockPos chest, Player thief) {
        BlockPos at = null;
        for (int far = 9; far >= 4 && at == null; far--) for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos p = chest.relative(d, far);
            if (level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getBlockState(p.above()).isAir() && level.getBlockState(p.above(2)).isAir() && level.getBlockState(p.below()).canOcclude()) at = p;
        }
        if (at == null) return false;
        GildedWarden warden = ModEntities.GILDED_WARDEN.get().create(level, EntitySpawnReason.TRIGGERED);
        if (warden == null) return false;
        warden.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        warden.setPersistenceRequired();
        level.addFreshEntity(warden);
        warden.setTarget(thief);
        level.sendParticles(ParticleTypes.WAX_ON, at.getX() + 0.5, at.getY() + 1.2, at.getZ() + 0.5, 40, 0.5, 0.9, 0.5, 0);
        level.playSound(null, at, SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 3.0F, 0.45F);
        return true;
    }
}
