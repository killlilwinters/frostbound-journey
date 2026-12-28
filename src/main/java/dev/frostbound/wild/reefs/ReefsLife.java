package dev.frostbound.wild.reefs;

import dev.frostbound.entity.LegionSpawns;
import dev.frostbound.wild.Wild;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;

/** The creatures of spun_sugar_cloud_reefs. */
public final class ReefsLife {
    static final String LAND = "spun_sugar_cloud_reefs";

    public static final DeferredHolder<EntityType<?>, EntityType<CloudSheep>> CLOUD_SHEEP = Wild.animal(LAND, "cloud_sheep", CloudSheep::new, CloudSheep::traits, 1, 3, ReefsLife::onCloud,
        b -> b.sized(0.9F, 1.1F).eyeHeight(0.9F).clientTrackingRange(8).updateInterval(1));
    static final DeferredHolder<SoundEvent, SoundEvent> GRAZE = Wild.sound("entity.cloud_sheep.graze"), RUMBLE = Wild.sound("entity.cloud_sheep.rumble"), RISE = Wild.sound("entity.cloud_sheep.rise"),
        RAIN = Wild.sound("entity.cloud_sheep.rain"), LANDED = Wild.sound("entity.cloud_sheep.landed");

    public static final DeferredHolder<EntityType<?>, EntityType<Thunderray>> THUNDERRAY = Wild.monster(LAND, "thunderray", Thunderray::new, Thunderray::traits, ReefsLife::below,
        b -> b.sized(2.4F, 0.7F).eyeHeight(0.35F).passengerAttachments(new Vec3(0, 0.68, -0.25)).clientTrackingRange(10).updateInterval(1));
    static final DeferredHolder<SoundEvent, SoundEvent> THUNDER = Wild.sound("entity.thunderray.thunder"), POUR = Wild.sound("entity.thunderray.pour"), CATCH = Wild.sound("entity.thunderray.catch"),
        SHOCK = Wild.sound("entity.thunderray.shock"), LASH = Wild.sound("entity.thunderray.lash"), FLINCH = Wild.sound("entity.thunderray.flinch"), STRANDED = Wild.sound("entity.thunderray.stranded"),
        BREACH = Wild.sound("entity.thunderray.breach"), FARE = Wild.sound("entity.thunderray.fare"), REGROW = Wild.sound("entity.thunderray.regrow");

    private ReefsLife() {}

    /** Everything is registered when this class is loaded, in its static fields. What is left: what is missing from a cloud, and whoever sits on a ray. */
    public static void load() {
        Cloud.install(ModLoadingContext.get().getActiveContainer().getEventBus(), NeoForge.EVENT_BUS);
        Thunderray.install(NeoForge.EVENT_BUS);
    }

    private static boolean onCloud(EntityType<CloudSheep> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) { return Cloud.isCloud(level.getBlockState(pos.below())); }

    /** Until Santa is free, one below an island, where nobody sleeps. It comes from below: what it needs above it is cloud. */
    private static boolean below(EntityType<Thunderray> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        if (!Mob.checkMobSpawnRules(type, level, reason, pos, random)) return false;
        if (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION) return true;
        ServerLevel world = level.getLevel();
        if (!LegionSpawns.marching(world.getServer()) || !Cloud.isCloud(level.getBlockState(pos.below())) || !level.canSeeSky(pos)) return false;
        if (world.getPoiManager().getCountInRange(kind -> kind.is(PoiTypes.HOME), pos, 32, PoiManager.Occupancy.ANY) > 0) return false;
        List<Thunderray> others = world.getEntitiesOfClass(Thunderray.class, new AABB(pos).inflate(72));
        return others.isEmpty();
    }
}
