package dev.frostbound.gear;

import dev.frostbound.Frostbound;
import dev.frostbound.registry.ModItems;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Winter clothing and armour (spec section 7): five knit and fur hats, the fur-lined explorer set, snowshoes and the
 * endgame Aurora-Infused armour. Cold insulation values live in the {@code frostbound:insulation} data map.
 */
public final class WinterGear {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Frostbound.MODID);

    public static final TagKey<Item> REPAIRS_FUR_LINED = itemTag("repairs_fur_lined_armor");
    public static final TagKey<Item> REPAIRS_AURORA = itemTag("repairs_aurora_armor");
    /** Ground that snowshoes glide over (+25% speed). */
    public static final TagKey<Block> SNOWSHOE_SURFACES = TagKey.create(Registries.BLOCK, Frostbound.id("snowshoe_surfaces"));

    // ---- materials -------------------------------------------------------------------------------------------------
    private static final ArmorMaterial FUR_LINED = new ArmorMaterial(15, defense(2, 5, 6, 2), 12,
        SoundEvents.ARMOR_EQUIP_LEATHER, 0.0F, 0.0F, REPAIRS_FUR_LINED, asset("fur_lined"));
    private static final ArmorMaterial SNOWSHOE = new ArmorMaterial(10, defense(1, 0, 0, 0), 10,
        SoundEvents.ARMOR_EQUIP_LEATHER, 0.0F, 0.0F, ItemTags.PLANKS, asset("snowshoes"));
    private static final ArmorMaterial AURORA = new ArmorMaterial(40, defense(3, 6, 8, 3), 18,
        SoundEvents.ARMOR_EQUIP_DIAMOND, 3.0F, 0.1F, REPAIRS_AURORA, asset("aurora_infused"));

    // ---- hats (helmet slot) ----------------------------------------------------------------------------------------
    public static final DeferredItem<Item> RED_POM_POM_BEANIE = hat("red_pom_pom_beanie");
    public static final DeferredItem<Item> SANTA_HAT = hat("santa_hat");
    public static final DeferredItem<Item> FUR_TRAPPER_HAT = hat("fur_trapper_hat");
    public static final DeferredItem<Item> ELF_CAP = hat("elf_cap");
    public static final DeferredItem<Item> WOOLEN_EAR_FLAP_HAT = hat("woolen_ear_flap_hat");

    // ---- fur-lined explorer set ------------------------------------------------------------------------------------
    public static final DeferredItem<Item> FUR_LINED_PARKA = armor("fur_lined_parka", FUR_LINED, ArmorType.CHESTPLATE);
    public static final DeferredItem<Item> FUR_LINED_TROUSERS = armor("fur_lined_trousers", FUR_LINED, ArmorType.LEGGINGS);
    public static final DeferredItem<SnowWalkerItem> FUR_LINED_BOOTS = snowBoots("fur_lined_boots", FUR_LINED);
    public static final DeferredItem<SnowWalkerItem> SNOWSHOES = snowBoots("snowshoes", SNOWSHOE);

    // ---- aurora-infused (smithing upgrade from diamond or netherite) ------------------------------------------------
    public static final DeferredItem<Item> AURORA_UPGRADE_SMITHING_TEMPLATE = register(ITEMS.registerSimpleItem("aurora_upgrade_smithing_template"));
    public static final DeferredItem<Item> AURORA_INFUSED_HELMET = armor("aurora_infused_helmet", AURORA, ArmorType.HELMET);
    public static final DeferredItem<Item> AURORA_INFUSED_CHESTPLATE = armor("aurora_infused_chestplate", AURORA, ArmorType.CHESTPLATE);
    public static final DeferredItem<Item> AURORA_INFUSED_LEGGINGS = armor("aurora_infused_leggings", AURORA, ArmorType.LEGGINGS);
    public static final DeferredItem<SnowWalkerItem> AURORA_INFUSED_BOOTS = snowBoots("aurora_infused_boots", AURORA);

    // ---- charms ----------------------------------------------------------------------------------------------------
    /** Carried anywhere in the inventory, a Winter Charm cuts warmth loss by a fifth (see WarmthManager). */
    public static final DeferredItem<WinterCharmItem> WINTER_CHARM = register(ITEMS.registerItem("winter_charm",
            WinterCharmItem::new, p -> p.stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final float CHARM_LOSS_FACTOR = 0.8F;

    private static final Identifier SNOWSHOE_SPEED = Frostbound.id("snowshoe_speed");

    private WinterGear() {}

    public static void init(IEventBus modBus, IEventBus gameBus) {
        ITEMS.register(modBus);
        gameBus.addListener(WinterGear::onPlayerTick);
    }

    public static boolean wearsFullAuroraSet(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.HEAD).is(AURORA_INFUSED_HELMET.get())
            && entity.getItemBySlot(EquipmentSlot.CHEST).is(AURORA_INFUSED_CHESTPLATE.get())
            && entity.getItemBySlot(EquipmentSlot.LEGS).is(AURORA_INFUSED_LEGGINGS.get())
            && entity.getItemBySlot(EquipmentSlot.FEET).is(AURORA_INFUSED_BOOTS.get());
    }

    /** Snowshoes: +25% speed on snow and packed ice (spec section 7). */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.tickCount % 5 != 0) return;
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        boolean onSnow = false;
        if (boots.is(SNOWSHOES.get()) && player.onGround()) {
            BlockState feet = player.level().getBlockState(player.blockPosition());
            BlockState below = player.level().getBlockState(player.blockPosition().below());
            onSnow = feet.is(SNOWSHOE_SURFACES) || below.is(SNOWSHOE_SURFACES);
        }
        boolean has = speed.hasModifier(SNOWSHOE_SPEED);
        if (onSnow && !has) {
            speed.addTransientModifier(new AttributeModifier(SNOWSHOE_SPEED, 0.25, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        } else if (!onSnow && has) {
            speed.removeModifier(SNOWSHOE_SPEED);
        }
    }

    // ---- helpers ---------------------------------------------------------------------------------------------------
    private static DeferredItem<Item> hat(String name) {
        ArmorMaterial knit = new ArmorMaterial(8, defense(0, 0, 0, 1), 15, SoundEvents.ARMOR_EQUIP_LEATHER, 0.0F, 0.0F,
            ItemTags.WOOL, asset(name));
        return armor(name, knit, ArmorType.HELMET);
    }

    private static DeferredItem<Item> armor(String name, ArmorMaterial material, ArmorType type) {
        return register(ITEMS.registerItem(name, Item::new, p -> p.humanoidArmor(material, type)));
    }

    private static DeferredItem<SnowWalkerItem> snowBoots(String name, ArmorMaterial material) {
        return register(ITEMS.registerItem(name, SnowWalkerItem::new, p -> p.humanoidArmor(material, ArmorType.BOOTS)));
    }

    private static <T extends Item> DeferredItem<T> register(DeferredItem<T> item) {
        ModItems.CREATIVE_ORDER.add(item);
        return item;
    }

    private static Map<ArmorType, Integer> defense(int boots, int leggings, int chestplate, int helmet) {
        Map<ArmorType, Integer> map = new EnumMap<>(ArmorType.class);
        map.put(ArmorType.BOOTS, boots);
        map.put(ArmorType.LEGGINGS, leggings);
        map.put(ArmorType.CHESTPLATE, chestplate);
        map.put(ArmorType.HELMET, helmet);
        map.put(ArmorType.BODY, chestplate);
        return map;
    }

    private static ResourceKey<EquipmentAsset> asset(String name) {
        return ResourceKey.create(EquipmentAssets.ROOT_ID, Frostbound.id(name));
    }

    private static TagKey<Item> itemTag(String name) {
        return TagKey.create(Registries.ITEM, Frostbound.id(name));
    }

    public static boolean carriesWinterCharm(Player player) {
        return player.getInventory().contains(stack -> stack.is(WINTER_CHARM.get()));
    }

    public static class WinterCharmItem extends Item {
        public WinterCharmItem(Properties properties) {
            super(properties);
        }

        @Override
        public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                    Consumer<Component> builder, TooltipFlag flag) {
            builder.accept(Component.translatable("item.frostbound.winter_charm.desc").withStyle(ChatFormatting.AQUA));
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return true;
        }
    }

    /** Boots that let the wearer walk on powder snow, like leather boots. */
    public static class SnowWalkerItem extends Item {
        public SnowWalkerItem(Properties properties) {
            super(properties);
        }

        @Override
        public boolean canWalkOnPowderedSnow(ItemStack stack, LivingEntity wearer) {
            return true;
        }
    }
}
