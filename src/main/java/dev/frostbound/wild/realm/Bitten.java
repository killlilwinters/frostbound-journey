package dev.frostbound.wild.realm;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.TriState;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.jspecify.annotations.Nullable;

/**
 * Whose blade a {@link Rimecracker} has between his teeth. <b>He never has it.</b> It lies where it always lay, in the inventory of its owner, and is saved with them as ever; he knows which one it is, and as long as he
 * bites on it nobody strikes, digs or shoots with it. What one sees in his mouth is a picture of it. So there is nothing that could be lost or doubled, and nothing that has to be given back:
 *
 * <ul>
 * <li>his death, {@code /kill}, despawning, his chunk being unloaded: {@link Rimecracker#letGo} forgets who and what, and it can be used again
 * <li>the death of its owner: what happens to it is what happens to everything they carry, on the ground or kept with keepInventory
 * <li>its owner leaves, goes to another dimension, falls into the void: it goes with them; he notices, and shuts his mouth on nothing
 * <li>the server stops or crashes: nothing about this is ever written down, and afterwards nobody knows of it any more
 * <li>a full inventory: it never left its slot, so it needs none
 * <li>creative mode: he does not bite on what costs nothing; whoever changes into it meanwhile has it back
 * <li>it breaks, is moved into a chest, thrown away or taken by a command: he holds nothing but that very stack, and if that is no longer there he holds nothing
 * <li>two of them, several players: each of them has at most one blade between his teeth, and nobody can lose the use of a second one to another before the first is free
 * </ul>
 */
final class Bitten {
    private static final Map<UUID, Rimecracker> BY = new HashMap<>();

    private Bitten() {}

    static void install(IEventBus bus) {
        bus.addListener((AttackEntityEvent event) -> { if (stuck(event.getEntity(), event.getEntity().getMainHandItem())) event.setCanceled(true); });
        bus.addListener((PlayerInteractEvent.LeftClickBlock event) -> { if (stuck(event.getEntity(), event.getItemStack())) event.setCanceled(true); });
        bus.addListener((PlayerInteractEvent.RightClickBlock event) -> { if (stuck(event.getEntity(), event.getItemStack())) event.setUseItem(TriState.FALSE); });
        bus.addListener((PlayerInteractEvent.RightClickItem event) -> {
            if (stuck(event.getEntity(), event.getItemStack())) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.FAIL);
            } else if (event.getItemStack().is(RealmLife.WALNUT.get()) && ThankfulCap.wornBy(event.getEntity())) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
                if (event.getLevel() instanceof net.minecraft.server.level.ServerLevel level) RealmLife.crack(level, event.getEntity(), event.getEntity(), event.getItemStack());
            }
        });
        bus.addListener(Bitten::dropped);
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> free(event.getEntity()));
        bus.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> free(event.getEntity()));
        bus.addListener((ServerStoppedEvent event) -> BY.clear());
    }

    static @Nullable Rimecracker by(Player owner) { return BY.get(owner.getUUID()); }

    static void hold(Player owner, Rimecracker who) { BY.put(owner.getUUID(), who); }

    static void forget(UUID owner, Rimecracker who) { BY.remove(owner, who); }

    private static void free(Player owner) {
        Rimecracker who = by(owner);
        if (who != null) who.letGo();
    }

    /** Is it this one, and between somebody's teeth? */
    private static boolean stuck(Player who, ItemStack with) {
        if (with.isEmpty()) return false;
        if (who.level().isClientSide()) return seems(who, with);
        Rimecracker one = by(who);
        if (one == null || one.blade() != with) return false;
        if (one.isRemoved() || one.level() != who.level() || one.distanceToSqr(who) > 4 * Rimecracker.TETHER * Rimecracker.TETHER) {      // they are somewhere else at one stroke, and where he is nothing moves any more
            one.letGo();
            return false;
        }
        if (who instanceof ServerPlayer player) player.sendOverlayMessage(Component.translatable("message.frostbound.blade_bitten"));
        return true;
    }

    /** What a client knows about it: somebody near has something in his mouth that looks just like it, and it belongs to them. */
    static boolean seems(Player who, ItemStack with) {
        if (with.isEmpty()) return false;
        for (Rimecracker one : who.level().getEntitiesOfClass(Rimecracker.class, who.getBoundingBox().inflate(Rimecracker.TETHER + 2)))
            if (one.whose() == who.getId() && ItemStack.isSameItem(one.shown(), with)) return true;
        return false;
    }

    /** Whoever lets go of it lets it fall from where everybody sees it. */
    private static void dropped(ItemTossEvent event) {
        Rimecracker one = by(event.getPlayer());
        if (one == null || !one.isAlive() || one.blade() != null && !one.blade().isEmpty() || !ItemStack.isSameItem(event.getEntity().getItem(), one.shown())) return;
        event.getEntity().setPos(one.mouth());
        event.getEntity().setDeltaMovement(0, 0.1, 0);
        one.letGo();
    }
}
