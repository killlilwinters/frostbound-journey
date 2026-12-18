package dev.frostbound.block;

import dev.frostbound.gift.GiftTier;
import dev.frostbound.gift.LuckyGifts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * A wrapped Lucky Gift. Breaking it in survival (without Silk Touch) unwraps it and fires a Lucky Gift event.
 * Silk Touch lifts the parcel intact so it can be carried home and opened with friends.
 */
public class GiftBlock extends Block {
    private final GiftTier tier;

    public GiftBlock(Properties properties, GiftTier tier) {
        super(properties);
        this.tier = tier;
    }

    public GiftTier tier() {
        return tier;
    }

    @Override
    public void playerDestroy(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, ItemStack tool) {
        if (!hasSilkTouch(level, tool)) {
            player.awardStat(net.minecraft.stats.Stats.BLOCK_MINED.get(this));
            player.causeFoodExhaustion(0.005F);
            LuckyGifts.open(level, pos, player, tier);
            return;
        }
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
    }

    private static boolean hasSilkTouch(ServerLevel level, ItemStack tool) {
        return level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Enchantments.SILK_TOUCH)
            .map(h -> EnchantmentHelper.getItemEnchantmentLevel(h, tool) > 0)
            .orElse(false);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(tier == GiftTier.GOLD ? 6 : 14) == 0) {
            level.addParticle(new DustParticleOptions(tier.rgb, 0.8F), pos.getX() + random.nextDouble(),
                pos.getY() + 1.05, pos.getZ() + random.nextDouble(), 0.0, 0.02, 0.0);
        }
    }
}
