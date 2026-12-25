package dev.frostbound.entity;

import dev.frostbound.Frostbound;
import dev.frostbound.entity.animal.FestiveLlama;
import dev.frostbound.entity.animal.Reindeer;
import dev.frostbound.entity.golem.FestiveSnowGolem;
import dev.frostbound.entity.golem.NutcrackerGolem;
import dev.frostbound.entity.mob.FrostBrute;
import dev.frostbound.entity.mob.FrostCorsair;
import dev.frostbound.entity.mob.FrostPillager;
import dev.frostbound.entity.mob.FrostPirateCaptain;
import dev.frostbound.entity.mob.FrostWraith;
import dev.frostbound.entity.mob.GildedWarden;
import dev.frostbound.entity.mob.GlacialForeman;
import dev.frostbound.entity.mob.GoblinForeman;
import dev.frostbound.entity.mob.IceArcher;
import dev.frostbound.entity.mob.IceWalker;
import dev.frostbound.entity.mob.LabyrinthWarden;
import dev.frostbound.entity.mob.SnowballGoblin;
import dev.frostbound.entity.mob.TallowMimic;
import dev.frostbound.entity.mob.UndeadIceArcher;
import dev.frostbound.entity.mob.UndeadIceman;
import dev.frostbound.entity.projectile.FrostArrow;
import dev.frostbound.entity.projectile.FrostBolt;
import dev.frostbound.entity.projectile.IceChunk;
import dev.frostbound.entity.projectile.PackedSnowball;
import dev.frostbound.entity.projectile.SnowballGrenade;
import dev.frostbound.entity.vehicle.Sled;
import dev.frostbound.raid.LobbedIce;
import dev.frostbound.raid.Lobber;
import dev.frostbound.raid.Rimehorn;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Every Overworld creature of Milestone 4 (spec sections 8 and 9), their projectiles and the sled. Ids: docs/ENTITIES.md. */
public final class ModEntities {
    public static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(Frostbound.MODID);

    // ---- wildlife and constructs -----------------------------------------------------------------------------------
    public static final DeferredHolder<EntityType<?>, EntityType<Reindeer>> REINDEER = ENTITIES.registerEntityType("reindeer", Reindeer::new,
        MobCategory.CREATURE, b -> b.sized(1.4F, 1.7F).eyeHeight(1.75F).passengerAttachments(1.4F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<FestiveLlama>> FESTIVE_LLAMA = ENTITIES.registerEntityType("festive_llama",
        FestiveLlama::new, MobCategory.CREATURE, b -> b.sized(0.9F, 1.87F).eyeHeight(1.7765F).passengerAttachments(1.37F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<FestiveSnowGolem>> FESTIVE_SNOW_GOLEM = ENTITIES.registerEntityType(
        "festive_snow_golem", FestiveSnowGolem::new, MobCategory.MISC, b -> b.sized(0.7F, 1.9F).eyeHeight(1.7F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<NutcrackerGolem>> NUTCRACKER_GOLEM = ENTITIES.registerEntityType(
        "nutcracker_golem", NutcrackerGolem::new, MobCategory.MISC, b -> b.sized(1.4F, 3.0F).eyeHeight(2.5F).clientTrackingRange(10));

    // ---- the Frost Legion ------------------------------------------------------------------------------------------
    public static final DeferredHolder<EntityType<?>, EntityType<IceWalker>> ICE_WALKER = ENTITIES.registerEntityType("ice_walker",
        IceWalker::new, MobCategory.MONSTER, b -> b.sized(0.6F, 1.95F).eyeHeight(1.74F).notInPeaceful().clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<IceArcher>> ICE_ARCHER = ENTITIES.registerEntityType("ice_archer",
        IceArcher::new, MobCategory.MONSTER, b -> b.sized(0.6F, 1.99F).eyeHeight(1.74F).notInPeaceful().clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<FrostWraith>> FROST_WRAITH = ENTITIES.registerEntityType("frost_wraith",
        FrostWraith::new, MobCategory.MONSTER, b -> b.sized(0.7F, 2.0F).eyeHeight(1.7F).notInPeaceful().clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<SnowballGoblin>> SNOWBALL_GOBLIN = ENTITIES.registerEntityType(
        "snowball_goblin", SnowballGoblin::new, MobCategory.MONSTER, b -> b.sized(0.5F, 1.0F).eyeHeight(0.75F).notInPeaceful().clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<FrostPillager>> FROST_PILLAGER = ENTITIES.registerEntityType(
        "frost_pillager", FrostPillager::new, MobCategory.MONSTER, b -> b.sized(0.6F, 1.95F).eyeHeight(1.7F).notInPeaceful().canSpawnFarFromPlayer().clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<FrostBrute>> FROST_BRUTE = ENTITIES.registerEntityType("frost_brute",
        FrostBrute::new, MobCategory.MONSTER, b -> b.sized(1.4F, 2.9F).eyeHeight(2.45F).notInPeaceful().canSpawnFarFromPlayer().clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<UndeadIceman>> UNDEAD_ICEMAN = ENTITIES.registerEntityType("undead_iceman",
        UndeadIceman::new, MobCategory.MONSTER, b -> b.sized(0.6F, 1.95F).eyeHeight(1.74F).notInPeaceful().clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<UndeadIceArcher>> UNDEAD_ICE_ARCHER = ENTITIES.registerEntityType(
        "undead_ice_archer", UndeadIceArcher::new, MobCategory.MONSTER, b -> b.sized(0.6F, 1.99F).eyeHeight(1.74F).notInPeaceful().clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<LabyrinthWarden>> LABYRINTH_WARDEN = ENTITIES.registerEntityType(
        "labyrinth_warden", LabyrinthWarden::new, MobCategory.MONSTER, b -> b.sized(0.9F, 2.6F).eyeHeight(2.3F).notInPeaceful().canSpawnFarFromPlayer().clientTrackingRange(10));

    /** The two who give the orders in the Confectionery Works: one on the belts, one in the frozen wing. */
    public static final DeferredHolder<EntityType<?>, EntityType<GoblinForeman>> GOBLIN_FOREMAN = ENTITIES.registerEntityType(
        "goblin_foreman", GoblinForeman::new, MobCategory.MONSTER, b -> b.sized(0.5F, 1.15F).eyeHeight(0.75F).notInPeaceful().canSpawnFarFromPlayer().clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<GlacialForeman>> GLACIAL_FOREMAN = ENTITIES.registerEntityType(
        "glacial_foreman", GlacialForeman::new, MobCategory.MONSTER, b -> b.sized(1.5F, 3.0F).eyeHeight(2.5F).notInPeaceful().canSpawnFarFromPlayer().clientTrackingRange(10));

    /** The two who come only when the Legion marches on a village: the beast in front and the one who throws. */
    public static final DeferredHolder<EntityType<?>, EntityType<Rimehorn>> RIMEHORN = ENTITIES.registerEntityType("rimehorn",
        Rimehorn::new, MobCategory.MONSTER, b -> b.sized(2.1F, 2.4F).eyeHeight(1.75F).notInPeaceful().canSpawnFarFromPlayer().clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.frostbound.haunt.BuriedOne>> BURIED_ONE = ENTITIES.registerEntityType("buried_one",
        dev.frostbound.haunt.BuriedOne::new, MobCategory.MONSTER, b -> b.sized(0.9F, 2.2F).eyeHeight(1.8F).notInPeaceful().noSave().fireImmune().clientTrackingRange(6).updateInterval(20));
    public static final DeferredHolder<EntityType<?>, EntityType<Lobber>> LOBBER = ENTITIES.registerEntityType("lobber",
        Lobber::new, MobCategory.MONSTER, b -> b.sized(0.95F, 2.0F).eyeHeight(1.7F).notInPeaceful().canSpawnFarFromPlayer().clientTrackingRange(10));

    /** The crew of the ghost ship at the Aurora Light. */
    public static final DeferredHolder<EntityType<?>, EntityType<FrostCorsair>> FROST_CORSAIR = ENTITIES.registerEntityType("frost_corsair",
        FrostCorsair::new, MobCategory.MONSTER, b -> b.sized(0.6F, 1.95F).eyeHeight(1.7F).notInPeaceful().canSpawnFarFromPlayer().clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<FrostPirateCaptain>> FROST_PIRATE_CAPTAIN = ENTITIES.registerEntityType("frost_pirate_captain",
        FrostPirateCaptain::new, MobCategory.MONSTER, b -> b.sized(0.85F, 2.6F).eyeHeight(2.25F).fireImmune().notInPeaceful().canSpawnFarFromPlayer().clientTrackingRange(10));

    /** Keeps the crypt beneath the abbey. */
    public static final DeferredHolder<EntityType<?>, EntityType<GildedWarden>> GILDED_WARDEN = ENTITIES.registerEntityType(
        "gilded_warden", GildedWarden::new, MobCategory.MONSTER, b -> b.sized(0.9F, 2.6F).eyeHeight(2.3F).notInPeaceful().canSpawnFarFromPlayer().clientTrackingRange(10));
    /** Lies among the candles of the waxwood and is not one. */
    public static final DeferredHolder<EntityType<?>, EntityType<TallowMimic>> TALLOW_MIMIC = ENTITIES.registerEntityType(
        "tallow_mimic", TallowMimic::new, MobCategory.MONSTER, b -> b.sized(1.0F, 1.2F).eyeHeight(0.7F).notInPeaceful().clientTrackingRange(8));

    // ---- projectiles and vehicles ----------------------------------------------------------------------------------
    public static final DeferredHolder<EntityType<?>, EntityType<FrostArrow>> FROST_ARROW = ENTITIES.registerEntityType("frost_arrow",
        FrostArrow::new, MobCategory.MISC, b -> b.noLootTable().sized(0.5F, 0.5F).eyeHeight(0.13F).clientTrackingRange(4).updateInterval(20));
    public static final DeferredHolder<EntityType<?>, EntityType<FrostBolt>> FROST_BOLT = ENTITIES.registerEntityType("frost_bolt",
        FrostBolt::new, MobCategory.MISC, b -> b.noLootTable().sized(0.4F, 0.4F).eyeHeight(0.13F).clientTrackingRange(4).updateInterval(20));
    public static final DeferredHolder<EntityType<?>, EntityType<PackedSnowball>> PACKED_SNOWBALL = ENTITIES.registerEntityType("packed_snowball",
        PackedSnowball::new, MobCategory.MISC, b -> b.noLootTable().sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10));
    public static final DeferredHolder<EntityType<?>, EntityType<IceChunk>> ICE_CHUNK = ENTITIES.registerEntityType("ice_chunk",
        IceChunk::new, MobCategory.MISC, b -> b.noLootTable().sized(0.9F, 0.9F).clientTrackingRange(6).updateInterval(4));
    public static final DeferredHolder<EntityType<?>, EntityType<LobbedIce>> LOBBED_ICE = ENTITIES.registerEntityType("lobbed_ice",
        LobbedIce::new, MobCategory.MISC, b -> b.noLootTable().sized(0.5F, 0.5F).clientTrackingRange(6).updateInterval(4));
    public static final DeferredHolder<EntityType<?>, EntityType<SnowballGrenade>> SNOWBALL_GRENADE = ENTITIES.registerEntityType("snowball_grenade",
        SnowballGrenade::new, MobCategory.MISC, b -> b.noLootTable().sized(0.3F, 0.3F).clientTrackingRange(4).updateInterval(10));
    public static final DeferredHolder<EntityType<?>, EntityType<Sled>> SLED = ENTITIES.registerEntityType("sled",
        Sled::new, MobCategory.MISC, b -> b.noLootTable().sized(1.35F, 0.85F).clientTrackingRange(10));

    private ModEntities() {}

    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
        MobSounds.SOUNDS.register(modBus);
        MobItems.init(modBus);
        LegionSpawns.init(modBus, NeoForge.EVENT_BUS);
        MobGameTests.register(modBus);
        modBus.addListener(ModEntities::attributes);
        NeoForge.EVENT_BUS.addListener(ModEntities::dressSnowGolem);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(REINDEER.get(), Reindeer.createAttributes().build());
        event.put(FESTIVE_LLAMA.get(), FestiveLlama.createAttributes().build());
        event.put(FESTIVE_SNOW_GOLEM.get(), FestiveSnowGolem.createAttributes().build());
        event.put(NUTCRACKER_GOLEM.get(), NutcrackerGolem.createAttributes().build());
        event.put(ICE_WALKER.get(), IceWalker.createAttributes().build());
        event.put(ICE_ARCHER.get(), IceArcher.createAttributes().build());
        event.put(FROST_WRAITH.get(), FrostWraith.createAttributes().build());
        event.put(SNOWBALL_GOBLIN.get(), SnowballGoblin.createAttributes().build());
        event.put(FROST_PILLAGER.get(), FrostPillager.createAttributes().build());
        event.put(FROST_BRUTE.get(), FrostBrute.createAttributes().build());
        event.put(GOBLIN_FOREMAN.get(), GoblinForeman.createAttributes().build());
        event.put(GLACIAL_FOREMAN.get(), GlacialForeman.createAttributes().build());
        event.put(UNDEAD_ICEMAN.get(), UndeadIceman.createAttributes().build());
        event.put(UNDEAD_ICE_ARCHER.get(), UndeadIceArcher.createAttributes().build());
        event.put(LABYRINTH_WARDEN.get(), LabyrinthWarden.createAttributes().build());
        event.put(RIMEHORN.get(), Rimehorn.createAttributes().build());
        event.put(LOBBER.get(), Lobber.createAttributes().build());
        event.put(BURIED_ONE.get(), dev.frostbound.haunt.BuriedOne.createAttributes().build());
        event.put(FROST_CORSAIR.get(), FrostCorsair.createAttributes().build());
        event.put(FROST_PIRATE_CAPTAIN.get(), FrostPirateCaptain.createAttributes().build());
        event.put(GILDED_WARDEN.get(), GildedWarden.createAttributes().build());
        event.put(TALLOW_MIMIC.get(), TallowMimic.createAttributes().build());
    }

    /** Give a vanilla snow golem a winter hat or a festive scarf and it becomes a Festive Snow Golem. */
    private static void dressSnowGolem(PlayerInteractEvent.EntityInteract event) {
        Entity target = event.getTarget();
        ItemStack held = event.getItemStack();
        if (!target.is(EntityTypes.SNOW_GOLEM) || !(target instanceof SnowGolem golem) || !held.is(MobTags.DRESSES_SNOW_GOLEMS)) return;
        if (!event.getLevel().isClientSide()) {
            FestiveSnowGolem dressed = golem.convertTo(FESTIVE_SNOW_GOLEM.get(), ConversionParams.single(golem, true, true), g -> {
                g.setHealth(g.getMaxHealth());
                g.setPersistenceRequired();
            });
            if (dressed != null) {
                held.consume(1, event.getEntity());
                dressed.playSound(MobSounds.SLEIGH_BELLS.get(), 1.0F, 1.0F);
            }
        }
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }
}
