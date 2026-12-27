package dev.frostbound.isle;

import dev.frostbound.Frostbound;
import dev.frostbound.effect.ChilledEffect;
import dev.frostbound.entity.MobItems;
import dev.frostbound.entity.MobTags;
import dev.frostbound.registry.ModItems;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.MapDecorations;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Aurora Light, far out at sea, and the ghost ship at its pier. {@link dev.frostbound.castle.LighthouseIsle} draws both. */
public final class IsleModule {
    public static final String ID = "aurora_lighthouse";
    public static final ResourceKey<Structure> STRUCTURE = ResourceKey.create(Registries.STRUCTURE, Frostbound.id(ID));

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Frostbound.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Frostbound.MODID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Frostbound.MODID);
    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, Frostbound.MODID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, Frostbound.MODID);
    private static final DeferredRegister<MapDecorationType> MARKS = DeferredRegister.create(Registries.MAP_DECORATION_TYPE, Frostbound.MODID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Frostbound.MODID);

    public static final DeferredBlock<RotatedPillarBlock> LOG = BLOCKS.registerBlock("spectral_log", RotatedPillarBlock::new, IsleModule::timber);
    public static final DeferredBlock<Block> PLANKS = BLOCKS.registerSimpleBlock("spectral_planks", IsleModule::timber);
    public static final DeferredBlock<StairBlock> STAIRS = BLOCKS.registerBlock("spectral_stairs", p -> new StairBlock(PLANKS.get().defaultBlockState(), p), IsleModule::timber);
    public static final DeferredBlock<SlabBlock> SLAB = BLOCKS.registerBlock("spectral_slab", SlabBlock::new, IsleModule::timber);
    public static final DeferredBlock<FenceBlock> FENCE = BLOCKS.registerBlock("spectral_fence", FenceBlock::new, IsleModule::timber);
    public static final DeferredBlock<TransparentBlock> WINDOW = BLOCKS.registerBlock("spectral_window", TransparentBlock::new, p -> timber(p).lightLevel(s -> 12).noOcclusion()
            .isValidSpawn((s, l, at, type) -> false).isRedstoneConductor(IsleModule::never).isSuffocating(IsleModule::never).isViewBlocking(IsleModule::never));
    public static final DeferredBlock<TransparentBlock> SAIL = BLOCKS.registerBlock("spectral_sail", TransparentBlock::new, p -> p.mapColor(MapColor.COLOR_CYAN).strength(0.8F).sound(BlockSoundSets.WOOL)
            .lightLevel(s -> 5).noOcclusion().isValidSpawn((s, l, at, type) -> false).isRedstoneConductor(IsleModule::never).isSuffocating(IsleModule::never).isViewBlocking(IsleModule::never));
    public static final DeferredBlock<LanternBlock> LANTERN = BLOCKS.registerBlock("spectral_lantern", LanternBlock::new, p -> p.mapColor(MapColor.COLOR_CYAN).forceSolidOn().strength(3.5F).sound(BlockSoundSets.LANTERN)
            .lightLevel(s -> 14).noOcclusion());
    public static final DeferredBlock<LampCradleBlock> CRADLE = BLOCKS.registerBlock("aurora_lamp_cradle", LampCradleBlock::new, p -> p.mapColor(MapColor.GOLD).strength(3.0F, 1200).requiresCorrectToolForDrops().sound(BlockSoundSets.COPPER).noOcclusion());

    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LampCradleBlock.Lamp>> LAMP = ENTITIES.register("aurora_lamp", () -> new BlockEntityType<>(LampCradleBlock.Lamp::new, CRADLE.get()));
    static final DeferredHolder<StructureType<?>, StructureType<IsleStructure>> ISLE = TYPES.register(ID, () -> () -> IsleStructure.CODEC);
    static final DeferredHolder<StructurePieceType, StructurePieceType> ROCK = PIECES.register(ID, () -> IslePiece::new);

    private static final TagKey<Item> ICE_REPAIR = MobTags.REPAIRS_ICE_WEAPONS;
    /** What the crew fights with: quicker than a sword of iron, and as cold as the water it lay in. */
    public static final DeferredItem<Cutlass> RIMED_CUTLASS = ITEMS.registerItem("rimed_cutlass", p -> new Cutlass(p, 0), p -> p.sword(MobItems.RIMEFORGED, 3.5F, -2.1F));
    /** The captain's own. Whoever fells somebody with it is on their way to the next one already. */
    public static final DeferredItem<Cutlass> GLACIAL_CUTLASS = ITEMS.registerItem("glacial_cutlass", p -> new Cutlass(p, 1),
            p -> p.sword(new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1900, 8.5F, 3.5F, 18, ICE_REPAIR), 4.0F, -2.0F).rarity(Rarity.EPIC));
    private static final ArmorMaterial FELT = new ArmorMaterial(28, Map.of(ArmorType.HELMET, 3, ArmorType.CHESTPLATE, 3, ArmorType.LEGGINGS, 3, ArmorType.BOOTS, 3, ArmorType.BODY, 3), 18, SoundEvents.ARMOR_EQUIP_LEATHER, 1.0F, 0,
            ICE_REPAIR, ResourceKey.create(EquipmentAssets.ROOT_ID, Frostbound.id("captain_tricorn")));
    /** The sea is no colder than the air to whoever wears it, and gets out of their way. */
    public static final DeferredItem<Item> TRICORN = ITEMS.registerItem("captain_tricorn", dev.frostbound.tale.TaleItems.Charm::new, p -> p.humanoidArmor(FELT, ArmorType.HELMET)
            .component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD).setEquipSound(SoundEvents.ARMOR_EQUIP_LEATHER).build())                      // drawn as it is, not as a helmet
            .attributes(FELT.createAttributes(ArmorType.HELMET).withModifierAdded(NeoForgeMod.SWIM_SPEED, new AttributeModifier(Frostbound.id("captain_tricorn"), 0.35, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), EquipmentSlotGroup.HEAD))
            .rarity(Rarity.EPIC));

    public static final DeferredHolder<SoundEvent, SoundEvent> LAMP_OUT = sound("block.aurora_lamp.out"), LAMP_LIT = sound("block.aurora_lamp.lit"), WARD = sound("block.aurora_lamp.ward"), WARD_GONE = sound("block.aurora_lamp.ward_gone"),
            FOGHORN = sound("ambient.lighthouse.horn"), FOG_BELL = sound("ambient.lighthouse.bell"), HULL = sound("ambient.lighthouse.hull"), WHISTLE = sound("entity.frost_pirate_captain.whistle"), DASH = sound("entity.frost_pirate_captain.dash");

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) { return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(Frostbound.id(name))); }

    private static boolean never(BlockState state, BlockGetter level, BlockPos pos) { return false; }

    private static boolean never(BlockState state, BlockGetter level, BlockPos pos, net.minecraft.world.phys.AABB box) { return false; }

    /** It gives a little light of its own, too little to keep anything away. */
    private static BlockBehaviour.Properties timber(BlockBehaviour.Properties p) {
        return p.mapColor(MapColor.TERRACOTTA_CYAN).strength(2.0F, 4.0F).sound(BlockSoundSets.WOOD).lightLevel(s -> 3);
    }

    public static void init(IEventBus modBus) {
        ITEMS.registerItem("aurora_light_chart", MapItem::new, p -> p.component(DataComponents.MAP_DECORATIONS, MapDecorations.EMPTY));
        MARKS.register("aurora_light", () -> new MapDecorationType(Frostbound.id("aurora_light"), true, false));
        MARKS.register(modBus);
        for (var block : List.of(LOG, PLANKS, STAIRS, SLAB, FENCE, WINDOW, SAIL, LANTERN, CRADLE)) ModItems.CREATIVE_ORDER.add(ITEMS.registerSimpleBlockItem(block));
        ModItems.CREATIVE_ORDER.addAll(List.of(RIMED_CUTLASS, GLACIAL_CUTLASS, TRICORN));
        IsleTests.init(modBus);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        TYPES.register(modBus);
        PIECES.register(modBus);
        SOUNDS.register(modBus);
        LampCradleBlock.install(NeoForge.EVENT_BUS);
        NeoForge.EVENT_BUS.addListener(IsleModule::row);
        NeoForge.EVENT_BUS.addListener(AuroraLights::tick);
        NeoForge.EVENT_BUS.addListener(AuroraLights::leave);
    }

    /** Whether this place lies on the rock of an Aurora Light, on its pier or on its ship. */
    public static boolean near(ServerLevel level, BlockPos pos) {
        var found = level.registryAccess().get(STRUCTURE);
        return found.isPresent() && level.structureManager().getStructureAt(pos, found.get().value()) != null;
    }

    /** For the screenshot tool: a place of the drawing on the island that stands here, or null. */
    public static BlockPos place(ServerLevel level, BlockPos here, int x, int y, int z) {
        var start = level.structureManager().getStructureAt(here, level.registryAccess().getOrThrow(STRUCTURE).value());
        if (start != null) for (var piece : start.getPieces()) if (piece instanceof IslePiece isle) return isle.at(x, y, z);
        return null;
    }

    public static boolean wearsTricorn(LivingEntity who) { return who.getItemBySlot(EquipmentSlot.HEAD).is(TRICORN.get()); }

    /** A boat is steered by the game of whoever sits in it, so that is where the hat has to do its work. */
    private static void row(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof AbstractBoat boat) || !boat.isInWater() || !boat.isLocalInstanceAuthoritative() || !(boat.getControllingPassenger() instanceof Player rower) || !wearsTricorn(rower)) return;
        if (!boat.getPaddleState(0) || !boat.getPaddleState(1)) return;
        float yaw = boat.getYRot() * Mth.DEG_TO_RAD;
        boat.addDeltaMovement(new Vec3(-Mth.sin(yaw) * 0.022, 0, Mth.cos(yaw) * 0.022));
    }

    /** Chills whoever it hits. The better one gives wings to whoever kills with it. */
    public static final class Cutlass extends Item {
        private final int depth;

        Cutlass(Properties p, int depth) {
            super(p);
            this.depth = depth;
        }

        @Override
        public void hurtEnemy(ItemStack stack, LivingEntity victim, LivingEntity attacker) {
            super.hurtEnemy(stack, victim, attacker);
            if (!(attacker instanceof Player)) return;                                                                                       // the crew sees to its own chill
            ChilledEffect.apply(victim, 4 + 2 * depth, depth, attacker);
            if (depth > 0 && victim.isDeadOrDying()) {
                attacker.addEffect(new MobEffectInstance(MobEffects.SPEED, 120, 1), attacker);
                attacker.level().playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(), DASH.get(), SoundSource.PLAYERS, 0.7F, 1.3F);
            }
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
            if (depth > 0) lines.accept(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.AQUA));
        }
    }

    private IsleModule() {}
}
