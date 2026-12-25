package dev.frostbound.entity;

import dev.frostbound.Frostbound;
import dev.frostbound.block.FrostPlantBlock;
import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.entity.block.CarvedHolidayPumpkinBlock;
import dev.frostbound.entity.block.FrostShardsBlock;
import dev.frostbound.entity.block.ReindeerGlowBlock;
import dev.frostbound.entity.projectile.FrostArrow;
import dev.frostbound.entity.projectile.FrostBolt;
import dev.frostbound.entity.projectile.SnowballGrenade;
import dev.frostbound.registry.ModItems;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Items and blocks that belong to the mobs: the Legion's weapons, golem parts, the sled and the spawn eggs. */
public final class MobItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Frostbound.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Frostbound.MODID);

    public static final ToolMaterial RIMEFORGED = new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL, 420, 6.5F, 2.0F, 17, MobTags.REPAIRS_ICE_WEAPONS);

    // ---- blocks ----------------------------------------------------------------------------------------------------
    public static final DeferredBlock<CarvedHolidayPumpkinBlock> CARVED_HOLIDAY_PUMPKIN = BLOCKS.registerBlock("carved_holiday_pumpkin",
        CarvedHolidayPumpkinBlock::new, p -> p.mapColor(MapColor.COLOR_ORANGE).strength(1.0F).sound(BlockSoundSets.WOOD).lightLevel(s -> 9)
            .isValidSpawn((state, level, pos, type) -> true));
    /** Pale tundra lichen: what reindeer dig through the snow for. */
    public static final DeferredBlock<FrostPlantBlock> SNOW_LICHEN = BLOCKS.registerBlock("snow_lichen", p -> new FrostPlantBlock(p, 12, 9),
        p -> p.mapColor(MapColor.TERRACOTTA_WHITE).noCollision().instabreak().sound(BlockSoundSets.GRASS)
            .offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<FrostShardsBlock> FROST_SHARDS = BLOCKS.registerBlock("frost_shards", FrostShardsBlock::new,
        p -> p.mapColor(MapColor.ICE).noCollision().noOcclusion().instabreak().replaceable().noLootTable().sound(BlockSoundSets.GLASS)
            .lightLevel(s -> 3).pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<ReindeerGlowBlock> REINDEER_GLOW = BLOCKS.registerBlock("reindeer_glow", ReindeerGlowBlock::new,
        p -> p.noCollision().noOcclusion().replaceable().noLootTable().lightLevel(s -> 11).pushReaction(PushReaction.POPPED));

    // ---- the Legion's weapons --------------------------------------------------------------------------------------
    /** Seven damage and a chill on every hit. Dropped by Ice Walkers. */
    public static final DeferredItem<IcicleBlade> ICICLE_BLADE = register(ITEMS.registerItem("icicle_blade", IcicleBlade::new,
        p -> p.sword(RIMEFORGED, 4.0F, -2.3F)));
    /** Turns ordinary arrows into freezing ones. */
    public static final DeferredItem<CrystallineBow> CRYSTALLINE_BOW = register(ITEMS.registerItem("crystalline_bow", CrystallineBow::new,
        p -> p.durability(460).enchantable(12).repairable(MobTags.REPAIRS_ICE_WEAPONS)));
    /** The Frost-Sworn Pillagers' crossbow. Turns arrows into glowing Frost Bolts. */
    public static final DeferredItem<FrostRepeater> FROST_REPEATER = register(ITEMS.registerItem("frost_repeater", FrostRepeater::new,
        p -> p.durability(520).enchantable(10).repairable(MobTags.REPAIRS_ICE_WEAPONS)));
    public static final DeferredItem<GrenadeItem> SNOWBALL_GRENADE = register(ITEMS.registerItem("snowball_grenade", GrenadeItem::new, p -> p.stacksTo(16)));

    // ---- golem craft and travel ------------------------------------------------------------------------------------
    public static final DeferredItem<Item> FESTIVE_SCARF = register(ITEMS.registerItem("festive_scarf", p -> new HintItem(p, ChatFormatting.GRAY), p -> p.stacksTo(16)));
    public static final DeferredItem<Item> CLOCKWORK_HEART_BLUEPRINT = register(ITEMS.registerItem("clockwork_heart_blueprint",
        BlueprintItem::new, p -> p.stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<Item> CLOCKWORK_HEART = register(ITEMS.registerItem("clockwork_heart",
        p -> new HintItem(p, ChatFormatting.GOLD), p -> p.stacksTo(16).rarity(Rarity.RARE)));
    public static final DeferredItem<BoatItem> SLED = register(ITEMS.registerItem("sled", BoatItem::new, p -> p.stacksTo(1).spawns(ModEntities.SLED.get())));

    static {
        ModItems.CREATIVE_ORDER.add(ITEMS.registerSimpleBlockItem(CARVED_HOLIDAY_PUMPKIN));
        ModItems.CREATIVE_ORDER.add(ITEMS.registerSimpleBlockItem(SNOW_LICHEN));
        egg("reindeer", ModEntities.REINDEER);
        egg("festive_llama", ModEntities.FESTIVE_LLAMA);
        egg("festive_snow_golem", ModEntities.FESTIVE_SNOW_GOLEM);
        egg("nutcracker_golem", ModEntities.NUTCRACKER_GOLEM);
        egg("ice_walker", ModEntities.ICE_WALKER);
        egg("ice_archer", ModEntities.ICE_ARCHER);
        egg("frost_wraith", ModEntities.FROST_WRAITH);
        egg("snowball_goblin", ModEntities.SNOWBALL_GOBLIN);
        egg("frost_pillager", ModEntities.FROST_PILLAGER);
        egg("frost_brute", ModEntities.FROST_BRUTE);
        egg("goblin_foreman", ModEntities.GOBLIN_FOREMAN);
        egg("glacial_foreman", ModEntities.GLACIAL_FOREMAN);
        egg("rimehorn", ModEntities.RIMEHORN);
        egg("lobber", ModEntities.LOBBER);
        egg("frost_corsair", ModEntities.FROST_CORSAIR);
        egg("frost_pirate_captain", ModEntities.FROST_PIRATE_CAPTAIN);
        egg("buried_one", ModEntities.BURIED_ONE);
        egg("undead_iceman", ModEntities.UNDEAD_ICEMAN);
        egg("undead_ice_archer", ModEntities.UNDEAD_ICE_ARCHER);
        egg("labyrinth_warden", ModEntities.LABYRINTH_WARDEN);
        egg("gilded_warden", ModEntities.GILDED_WARDEN);
        egg("tallow_mimic", ModEntities.TALLOW_MIMIC);
    }

    private MobItems() {}

    static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
    }

    private static <T extends Item> DeferredItem<T> register(DeferredItem<T> item) {
        ModItems.CREATIVE_ORDER.add(item);
        return item;
    }

    private static void egg(String mob, Supplier<? extends EntityType<?>> type) {
        register(ITEMS.registerItem(mob + "_spawn_egg", SpawnEggItem::new, p -> p.spawns(type.get())));
    }

    // ---- item behaviour --------------------------------------------------------------------------------------------
    public static class IcicleBlade extends Item {
        public IcicleBlade(Properties properties) {
            super(properties);
        }

        @Override
        public void hurtEnemy(ItemStack stack, LivingEntity victim, LivingEntity attacker) {
            super.hurtEnemy(stack, victim, attacker);
            if (attacker instanceof Player) ChilledEffect.apply(victim, 4, 0, attacker); // the Legion applies its own chill
        }
    }

    public static class CrystallineBow extends BowItem {
        public CrystallineBow(Properties properties) {
            super(properties);
        }

        @Override
        public AbstractArrow customArrow(AbstractArrow arrow, ItemStack projectile, ItemStack weapon) {
            if (!(arrow instanceof Arrow) || !(arrow.getOwner() instanceof LivingEntity shooter)) return arrow;
            FrostArrow frost = new FrostArrow(arrow.level(), shooter, weapon);
            frost.setCritArrow(arrow.isCritArrow());
            frost.pickup = arrow.pickup;
            return frost;
        }
    }

    public static class FrostRepeater extends CrossbowItem {
        public FrostRepeater(Properties properties) {
            super(properties);
        }

        @Override
        public AbstractArrow customArrow(AbstractArrow arrow, ItemStack projectile, ItemStack weapon) {
            if (!(arrow instanceof Arrow) || !(arrow.getOwner() instanceof LivingEntity shooter)) return arrow;
            FrostBolt bolt = new FrostBolt(arrow.level(), shooter, weapon);
            bolt.setCritArrow(arrow.isCritArrow());
            return bolt;
        }
    }

    public static class GrenadeItem extends Item {
        public GrenadeItem(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.7F, 0.6F);
            if (level instanceof ServerLevel server) {
                Projectile.spawnProjectileFromRotation((l, owner, s) -> new SnowballGrenade(l, owner, s), server, stack, player, 0.0F, 1.2F, 1.0F);
            }
            player.getCooldowns().addCooldown(stack, 12);
            stack.consume(1, player);
            return InteractionResult.SUCCESS;
        }
    }

    /** Santa's drawing stays in the crafting grid. */
    public static class BlueprintItem extends HintItem {
        public BlueprintItem(Properties properties) {
            super(properties, ChatFormatting.GOLD);
        }

        @Override
        public ItemStackTemplate getCraftingRemainder(ItemInstance instance) {
            return new ItemStackTemplate(this);
        }
    }

    /** An item with one line of advice under its name ({@code <item key>.desc}). */
    public static class HintItem extends Item {
        private final ChatFormatting colour;

        public HintItem(Properties properties, ChatFormatting colour) {
            super(properties);
            this.colour = colour;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
            builder.accept(Component.translatable(getDescriptionId() + ".desc").withStyle(colour));
        }
    }
}
