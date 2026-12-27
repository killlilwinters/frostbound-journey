package dev.frostbound.wild.solstice;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Something {@link TheUnanswered} has taken out of somebody's hand, and the place it was taken from.
 *
 * <p><b>It is never lost</b>, because it never leaves its owner. In the same tick in which it goes out of the inventory it goes into this, and this is a part of the player: it is written into the same file as the inventory, at the same moment. The
 * swirl has nothing but a picture of it. So nothing that happens to the swirl can happen to the thing. And there is only one rule for when it comes back, looked at every tick by {@link #look}: whenever there is no swirl that carries it for this very
 * player in this very world. From that follows:
 * <ul>
 * <li>the swirl is beaten, answered, unloaded, removed, falls out of the world, or changes its mind: there is no carrier, it comes back in the next tick;</li>
 * <li>the player dies, with or without keepInventory: it does not lie among what they have dropped, it is copied to the player who wakes up, and that one has no carrier;</li>
 * <li>the player leaves the game, the server stops or crashes: it stands in their file, and whoever comes back has no carrier. If the file is older than the theft, then the thing is still in the inventory there;</li>
 * <li>the player changes the world, or is taken far away: the carrier is not where they are, so it is none;</li>
 * <li>the player turns to creative or looks on: the same as before, nothing depends on that. Only nothing is taken from them in the first place;</li>
 * <li>two swirls: whoever has something in here is not robbed again, and only the one that has robbed them carries it;</li>
 * <li>the inventory is full: the place it was taken from holds a letter now, and that makes way. If everything is full with other things it goes on waiting in here, says so, and tries again every second. It is never thrown on the ground.</li>
 * </ul>
 */
public record Keepsake(ItemStack stack, int slot) {
    static final Keepsake NONE = new Keepsake(ItemStack.EMPTY, 0);
    static final MapCodec<Keepsake> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(ItemStack.OPTIONAL_CODEC.fieldOf("stack").forGetter(Keepsake::stack), Codec.INT.fieldOf("slot").forGetter(Keepsake::slot)).apply(i, Keepsake::new));
    /** Farther away than this nobody carries anything for anybody. */
    private static final double FAR = 48;

    /** Who has it. */
    static final class Carrier {
        @Nullable TheUnanswered who;
    }

    static boolean has(ServerPlayer player) { return player.hasData(SolsticeLife.KEEPSAKE) && !player.getData(SolsticeLife.KEEPSAKE).stack.isEmpty(); }

    /** One tool, one weapon: something one works with, and of which there is only one. */
    static boolean wanted(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        return !player.isCreative() && !player.isSpectator() && player.isAlive() && !has(player) && held.getCount() == 1 && held.getMaxStackSize() == 1 && (held.isDamageableItem() || held.has(DataComponents.TOOL) || held.has(DataComponents.WEAPON));
    }

    /** Takes it, and leaves a letter in the hand. What comes back is only a picture. */
    static ItemStack take(ServerPlayer player, TheUnanswered by) {
        if (!wanted(player)) return ItemStack.EMPTY;
        Inventory all = player.getInventory();
        int slot = all.getSelectedSlot();
        ItemStack held = all.getItem(slot);
        player.stopUsingItem();
        player.setData(SolsticeLife.KEEPSAKE, new Keepsake(held.copy(), slot));
        all.setItem(slot, UnansweredLetter.written(player.getRandom()));
        player.getData(SolsticeLife.CARRIER).who = by;
        return held.copy();
    }

    static boolean carries(TheUnanswered one, ServerPlayer player) {
        return one.isAlive() && !one.isRemoved() && one.level() == player.level() && one.owner() == player && player.isAlive() && one.distanceToSqr(player) < FAR * FAR;
    }

    /** Every tick of every player. For nearly all of them it is one look at a map. */
    static void look(ServerPlayer player) {
        if (!has(player) || !player.isAlive()) return;
        TheUnanswered who = player.getData(SolsticeLife.CARRIER).who;
        if (who != null && carries(who, player)) return;
        if (who != null) player.getData(SolsticeLife.CARRIER).who = null;
        else if (player.tickCount % 20 != 0 && player.tickCount > 1) return;                                      // it could not be given back a moment ago
        giveBack(player);
    }

    /** Back into the hand it came from, if that is free or holds only a letter. True if they have it. */
    static boolean giveBack(ServerPlayer player) {
        Keepsake kept = player.getData(SolsticeLife.KEEPSAKE);
        Inventory all = player.getInventory();
        int to = fits(all, kept.slot) ? kept.slot : -1;
        for (int k = 0; k < Inventory.INVENTORY_SIZE && to < 0; k++) if (all.getItem(k).isEmpty()) to = k;
        for (int k = 0; k < Inventory.INVENTORY_SIZE && to < 0; k++) if (fits(all, k)) to = k;
        if (to < 0) {
            player.sendOverlayMessage(Component.translatable("message.frostbound.unanswered.full"));
            return false;
        }
        ItemStack letter = all.getItem(to);
        all.setItem(to, kept.stack.copy());
        player.setData(SolsticeLife.KEEPSAKE, NONE);
        player.getData(SolsticeLife.CARRIER).who = null;
        if (!letter.isEmpty() && !all.add(letter)) player.drop(letter, false, Prediction.SERVER_ONLY);
        player.sendOverlayMessage(Component.translatable("message.frostbound.unanswered.back"));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SolsticeLife.GIVE.get(), player.getSoundSource(), 1, 1);
        return true;
    }

    private static boolean fits(Inventory all, int slot) { return slot >= 0 && slot < Inventory.INVENTORY_SIZE && (all.getItem(slot).isEmpty() || all.getItem(slot).is(SolsticeLife.UNANSWERED_LETTER)); }
}
