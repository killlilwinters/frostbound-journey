package dev.frostbound;

import com.mojang.logging.LogUtils;
import dev.frostbound.citadel.CitadelModule;
import dev.frostbound.config.FrostboundConfig;
import dev.frostbound.core.FrostboundServerEvents;
import dev.frostbound.dev.DevServerHooks;
import dev.frostbound.entity.ModEntities;
import dev.frostbound.fair.HolidayFair;
import dev.frostbound.gear.WinterGear;
import dev.frostbound.keeper.KeeperModule;
import dev.frostbound.nether.NetherModule;
import dev.frostbound.network.FrostboundNetworking;
import dev.frostbound.outpost.OutpostModule;
import dev.frostbound.outpost.OutpostTracker;
import dev.frostbound.party.PartyModule;
import dev.frostbound.realm.NorthStarTargets;
import dev.frostbound.realm.RealmModule;
import dev.frostbound.registry.ModAttachments;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.registry.ModCreativeTabs;
import dev.frostbound.registry.ModDataMaps;
import dev.frostbound.registry.ModItems;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.registry.ModFeatures;
import dev.frostbound.registry.ModFluids;
import dev.frostbound.registry.ModParticles;
import dev.frostbound.registry.ModSounds;
import dev.frostbound.core.MusicCues;
import dev.frostbound.core.MusicTests;
import dev.frostbound.core.ServerTasks;
import dev.frostbound.survival.BlizzardManager;
import dev.frostbound.survival.SnowSteps;
import dev.frostbound.survival.SurvivalTests;
import dev.frostbound.tale.world.ParishTests;
import dev.frostbound.survival.WarmthManager;
import dev.frostbound.sweet.SweetModule;
import dev.frostbound.tale.CandleBlocks;
import dev.frostbound.tale.HarborBlocks;
import dev.frostbound.tale.TaleBlocks;
import dev.frostbound.tale.TaleEvents;
import dev.frostbound.tale.TaleItems;
import dev.frostbound.village.WinterVillagers;
import dev.frostbound.works.WorksModule;
import dev.frostbound.worldgen.FrostboundWorldgen;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(Frostbound.MODID)
public final class Frostbound {
    public static final String MODID = "frostbound";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Frostbound(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SYNCED, FrostboundConfig.SERVER_SPEC);
        ModFluids.FLUIDS.register(modBus);
        TaleBlocks.load();
        CandleBlocks.init(modBus);
        HarborBlocks.init(modBus);
        dev.frostbound.tale.StarBlocks.init(modBus);
        dev.frostbound.keeper.KeeperBlocks.load();                 // before the first item: that is when the list of blocks with items is read
        SweetModule.load();
        TaleItems.load();
        dev.frostbound.cotton.Cotton.load();
        dev.frostbound.wild.Wild.load();
        SweetModule.init(modBus);
        KeeperModule.init(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModEffects.EFFECTS.register(modBus);
        ModEffects.POTIONS.register(modBus);
        ModAttachments.ATTACHMENTS.register(modBus);
        ModParticles.PARTICLES.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        ModDataMaps.init(modBus);
        dev.frostbound.registry.Kindling.init(modBus);
        WinterGear.init(modBus, NeoForge.EVENT_BUS);
        ModEntities.init(modBus);
        ModFeatures.FEATURE_TYPES.register(modBus);
        ModFeatures.PLACEMENTS.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        FrostboundNetworking.init(modBus);
        FrostboundWorldgen.init(modBus);
        HolidayFair.init(modBus);
        WinterVillagers.init(modBus);
        OutpostModule.init(modBus);
        NetherModule.init(modBus);
        RealmModule.init(modBus);
        CitadelModule.init(modBus);
        WorksModule.init(modBus);
        dev.frostbound.range.RangeModule.init(modBus);
        dev.frostbound.gift.GiftModule.init(modBus);
        dev.frostbound.cotton.Cotton.init(modBus);
        dev.frostbound.wild.Wild.init(modBus);
        dev.frostbound.raid.RaidModule.init(modBus);
        dev.frostbound.camp.CampModule.init(modBus);
        dev.frostbound.haunt.HauntModule.init(modBus);
        dev.frostbound.prank.Pranks.init(modBus);
        dev.frostbound.isle.IsleModule.init(modBus);
        dev.frostbound.skill.Skills.init(modBus);
        PartyModule.init(modBus);
        SurvivalTests.init(modBus);
        MusicTests.init(modBus);
        dev.frostbound.core.AssetTests.init(modBus);
        dev.frostbound.core.RecipeTests.init(modBus);
        ParishTests.init(modBus);
        NorthStarTargets.setOverworldLocator(OutpostTracker::nearestUnconquered);
        FrostboundServerEvents.install(NeoForge.EVENT_BUS);
        ServerTasks.install(NeoForge.EVENT_BUS);
        BlizzardManager.install(NeoForge.EVENT_BUS);
        MusicCues.install(NeoForge.EVENT_BUS);
        WarmthManager.install(NeoForge.EVENT_BUS);
        SnowSteps.install(NeoForge.EVENT_BUS);
        dev.frostbound.block.Crowns.install(NeoForge.EVENT_BUS);
        TaleEvents.install(NeoForge.EVENT_BUS);
        DevServerHooks.install(NeoForge.EVENT_BUS);
        LOGGER.info("The Frostbound Journey is waking up...");
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
