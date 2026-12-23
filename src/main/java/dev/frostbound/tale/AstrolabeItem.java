package dev.frostbound.tale;

import dev.frostbound.Frostbound;
import dev.frostbound.outpost.OutpostTracker;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** A brass compass whose rule can be set: on the nearest raider outpost, on the nearest village, or on home. */
public class AstrolabeItem extends Item {
    private enum Aim {
        OUTPOST, VILLAGE, HOME;

        String key() {
            return "item.frostbound.astrolabe_compass." + name().toLowerCase(Locale.ROOT);
        }
    }

    private static final String AIM = "aim";

    public AstrolabeItem(Properties properties) {
        super(properties);
    }

    private static Aim aim(ItemStack stack) {
        int k = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getIntOr(AIM, -1);
        return k < 0 || k >= Aim.values().length ? null : Aim.values()[k];
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server && player instanceof ServerPlayer reader) {
            Aim now = aim(stack), next = now == null ? Aim.OUTPOST : Aim.values()[(now.ordinal() + 1) % Aim.values().length];
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(AIM, next.ordinal()));
            Optional<GlobalPos> target = find(server, reader, next);
            stack.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(target, false));
            player.sendOverlayMessage(Component.translatable(target.isPresent() ? next.key() : "item.frostbound.astrolabe_compass.lost"));
            level.playSound(null, player.blockPosition(), SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 0.7F, 0.9F + 0.15F * next.ordinal());
            player.getCooldowns().addCooldown(stack, 12);
        }
        return InteractionResult.SUCCESS;
    }

    private static Optional<GlobalPos> find(ServerLevel level, ServerPlayer reader, Aim aim) {
        if (aim == Aim.HOME) {
            var home = reader.getRespawnConfig();
            return Optional.of(home == null ? level.getRespawnData().globalPos() : home.respawnData().globalPos());
        }
        if (level.dimension() != Level.OVERWORLD) return Optional.empty();
        BlockPos from = reader.blockPosition(), found;
        if (aim == Aim.OUTPOST) {
            found = OutpostTracker.nearestUnconquered(level, from).orElse(null);
        } else {
            var village = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(ResourceKey.create(Registries.STRUCTURE, Frostbound.id("festive_village")));
            found = village.isEmpty() ? null : level.findNearestMapStructure(HolderSet.direct(village.get()), from, 40, false);
        }
        return Optional.ofNullable(found).map(p -> GlobalPos.of(level.dimension(), p));
    }

    /** Once an outpost has fallen the rule swings on to the next. */
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, EquipmentSlot slot) {
        if (owner.tickCount % 100 != 0 || !(owner instanceof ServerPlayer reader) || aim(stack) != Aim.OUTPOST || level.dimension() != Level.OVERWORLD) return;
        var tracker = new LodestoneTracker(find(level, reader, Aim.OUTPOST), false);
        if (!tracker.equals(stack.get(DataComponents.LODESTONE_TRACKER))) stack.set(DataComponents.LODESTONE_TRACKER, tracker);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        Aim aim = aim(stack);
        if (aim != null) lines.accept(Component.translatable(aim.key()).withStyle(ChatFormatting.GOLD));
        lines.accept(Component.translatable("item.frostbound.astrolabe_compass.desc").withStyle(ChatFormatting.GRAY));
    }
}
