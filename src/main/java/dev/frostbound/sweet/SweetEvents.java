package dev.frostbound.sweet;

import dev.frostbound.entity.MobTags;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;

/** What the candy-forged arsenal does beyond an ordinary axe. */
final class SweetEvents {
    /** Bonus of the battleaxe against everything that is made of ice or wears it. */
    static final float SHATTER = 0.35F;

    static void install(IEventBus bus) {
        bus.addListener((LivingIncomingDamageEvent event) -> {
            var source = event.getSource();
            if (event.getEntity().is(MobTags.FROST_LEGION) && source.getDirectEntity() instanceof LivingEntity && source.getWeaponItem() != null && source.getWeaponItem().is(SweetItems.CANDY_CANE_BATTLEAXE)) {
                event.setAmount(event.getAmount() * (1 + SHATTER));
            }
        });
        bus.addListener((CriticalHitEvent event) -> {
            Player player = event.getEntity();
            if (event.isCriticalHit() && player.level() instanceof ServerLevel level && player.getMainHandItem().is(SweetItems.CANDY_CANE_BATTLEAXE)) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, SweetBlocks.PEPPERMINT_STONE.get().defaultBlockState()),
                    event.getTarget().getX(), event.getTarget().getY(0.6), event.getTarget().getZ(), 26, 0.3, 0.4, 0.3, 0.12);
            }
        });
    }

    private SweetEvents() {}
}
