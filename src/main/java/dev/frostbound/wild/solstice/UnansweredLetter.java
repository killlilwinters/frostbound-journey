package dev.frostbound.wild.solstice;

import dev.frostbound.citadel.Advances;
import dev.frostbound.entity.MobItems;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;

/** One of those nobody has answered. It can be read aloud, and everybody near can hear it. */
public class UnansweredLetter extends MobItems.HintItem {
    static final int LINES = 8;
    private static final double HEARD = 16, LISTENS = 12;

    public UnansweredLetter(Properties properties) { super(properties, ChatFormatting.DARK_GRAY); }

    private static MutableComponent line(int k) { return Component.translatable("letter.frostbound.unanswered." + k); }

    /** One with something in it. */
    static ItemStack written(RandomSource random) {
        ItemStack letter = SolsticeLife.UNANSWERED_LETTER.toStack();
        write(letter, random);
        return letter;
    }

    private static void write(ItemStack letter, RandomSource random) { letter.set(DataComponents.LORE, new ItemLore(List.of(line(random.nextInt(LINES)).withStyle(ChatFormatting.GRAY)))); }

    @Override
    public InteractionResult use(Level where, Player player, InteractionHand hand) {
        ItemStack letter = player.getItemInHand(hand);
        if (!(where instanceof ServerLevel level) || !(player instanceof ServerPlayer reader)) return InteractionResult.SUCCESS;
        ItemLore lore = letter.get(DataComponents.LORE);
        if (lore == null || lore.lines().isEmpty()) {                                                            // nobody has opened it yet
            write(letter, level.getRandom());
            lore = letter.get(DataComponents.LORE);
        }
        Component said = Component.translatable("item.frostbound.unanswered_letter.read", reader.getDisplayName(), lore.lines().getFirst().plainCopy());
        for (ServerPlayer one : level.players()) if (one.distanceToSqr(reader) < HEARD * HEARD) one.sendSystemMessage(said);
        level.playSound(null, reader.getX(), reader.getY(), reader.getZ(), SolsticeLife.READ.get(), reader.getSoundSource(), 1, 1);
        boolean heard = false;
        for (TheUnanswered one : level.getEntitiesOfClass(TheUnanswered.class, reader.getBoundingBox().inflate(LISTENS))) heard |= one.listen(level, reader);
        if (heard) Advances.grant(List.of(reader), "read_aloud");
        reader.getCooldowns().addCooldown(letter, 100);
        return InteractionResult.SUCCESS_SERVER;
    }
}
