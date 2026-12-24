package dev.frostbound.sweet;

import dev.frostbound.entity.MobTags;
import dev.frostbound.registry.ModFluids;
import dev.frostbound.registry.ModItems;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** What the candy-forged arsenal does beyond an ordinary axe, and what else the sweet lands have to listen for. */
final class SweetEvents {
    /** Bonus of the battleaxe against everything that is made of ice or wears it. */
    static final float SHATTER = 0.35F;

    static void install(IEventBus bus) {
        bus.addListener(PipeAmbush::tick);
        bus.addListener(GoblinHide::tick);
        Trains.install(bus);
        bus.addListener((LivingIncomingDamageEvent event) -> {
            var source = event.getSource();
            if (event.getEntity().is(MobTags.FROST_LEGION) && source.getDirectEntity() instanceof LivingEntity && source.getWeaponItem() != null && source.getWeaponItem().is(SweetItems.CANDY_CANE_BATTLEAXE)) {
                event.setAmount(event.getAmount() * (1 + SHATTER));
            }
        });
        // Whoever sneaks puts the mug down instead of using it.
        bus.addListener((PlayerInteractEvent.RightClickBlock event) -> {
            if (!event.getEntity().isSecondaryUseActive() || event.getFace() == null || !CocoaMugsBlock.putDown(event.getLevel(), event.getPos(), event.getFace(), event.getEntity(), event.getHand())) return;
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        });
        // A river, a spring or a basin fills a mug as well as a cauldron does.
        bus.addListener((PlayerInteractEvent.RightClickItem event) -> {
            Player player = event.getEntity();
            if (!event.getItemStack().is(ModItems.EMPTY_MUG)) return;
            Vec3 eye = player.getEyePosition();
            var hit = event.getLevel().clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(player.blockInteractionRange())), ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player));
            FluidState found = event.getLevel().getFluidState(hit.getBlockPos());
            if (!found.is(SweetFluids.CHOCOLATE.get()) && !found.is(ModFluids.HOT_COCOA.get())) return;
            event.setCanceled(true);
            event.setCancellationResult(SweetLiquidBlock.dip(event.getItemStack(), event.getLevel(), hit.getBlockPos(), player, event.getHand()));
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
