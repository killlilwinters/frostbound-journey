package dev.frostbound.nether;

import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModFeatures;
import dev.frostbound.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The Frozen Nether (spec section 11). Most of it is data: tools/nether/gen_nether.py rewrites vanilla's Nether biomes and dimension
 * type, tools/nether/frozen.py says how vanilla's textures turn cold, and {@link FrozenNetherPass} weathers every new chunk.
 * {@link NetherMobs} holds the mobs.
 */
public final class NetherModule {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Frostbound.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Frostbound.MODID);

    public static final DeferredBlock<EverfrostIcicleBlock> EVERFROST_ICICLE = BLOCKS.registerBlock("everfrost_icicle", EverfrostIcicleBlock::new,
            p -> BlockBehaviour.Properties.ofFullCopy(Blocks.ICICLE));
    /** A Frost Ghast's ammunition, and yours to throw back. */
    public static final DeferredItem<FrostChargeItem> FROST_CHARGE = ITEMS.registerItem("frost_charge", FrostChargeItem::new);

    public static void init(IEventBus modBus) {
        ModItems.CREATIVE_ORDER.add(ITEMS.registerSimpleBlockItem(EVERFROST_ICICLE));
        ModItems.CREATIVE_ORDER.add(FROST_CHARGE);
        for (var mob : NetherMobs.ALL) {
            ModItems.CREATIVE_ORDER.add(ITEMS.registerItem(mob.getId().getPath() + "_spawn_egg", SpawnEggItem::new, p -> p.spawns(mob.get())));
        }
        ModFeatures.FEATURE_TYPES.register("frozen_nether_pass", () -> FrozenNetherPass.CODEC);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        NetherSounds.SOUNDS.register(modBus);
        NetherMobs.init(modBus, NeoForge.EVENT_BUS);
        NetherGameTests.register(modBus);
    }

    /** Throws a small {@link SleetCharge}. */
    public static final class FrostChargeItem extends Item {
        public FrostChargeItem(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.8F, 0.5F);
            if (level instanceof ServerLevel) {
                var aim = player.getLookAngle();
                SleetCharge.launch(player, player.getEyePosition().add(aim.scale(0.8)).subtract(0.0, 0.5, 0.0), aim, 1.0);
            }
            player.getCooldowns().addCooldown(stack, 20);
            stack.consume(1, player);
            return InteractionResult.SUCCESS;
        }
    }

    private NetherModule() {}
}
