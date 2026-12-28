package dev.frostbound.wild.realm;

import dev.frostbound.Frostbound;
import dev.frostbound.entity.LegionSpawns;
import dev.frostbound.entity.MobItems;
import dev.frostbound.entity.golem.NutcrackerGolem;
import dev.frostbound.realm.RealmModule;
import dev.frostbound.wild.Wild;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** The creatures of santas_realm. */
public final class RealmLife {
    static final String LAND = "santas_realm";

    public static final DeferredHolder<EntityType<?>, EntityType<StockingStoat>> STOCKING_STOAT = Wild.animal(LAND, "stocking_stoat", StockingStoat::new, StockingStoat::traits, 1, 2, Wild.anywhere(),
        b -> b.sized(0.5F, 0.5F).eyeHeight(0.35F).clientTrackingRange(8).updateInterval(2));
    static final DeferredHolder<SoundEvent, SoundEvent> SNIFF = Wild.sound("entity.stocking_stoat.sniff"), LEAP = Wild.sound("entity.stocking_stoat.leap"), HOP = Wild.sound("entity.stocking_stoat.hop"),
        BUMP = Wild.sound("entity.stocking_stoat.bump"), LOST = Wild.sound("entity.stocking_stoat.lost"), OUT = Wild.sound("entity.stocking_stoat.out"), GIVE = Wild.sound("entity.stocking_stoat.give");

    public static final DeferredHolder<EntityType<?>, EntityType<Rimecracker>> RIMECRACKER = Wild.monster(LAND, "rimecracker", Rimecracker::new, Rimecracker::traits, RealmLife::forgotten,
        b -> b.sized(0.8F, 2.7F).eyeHeight(1.95F).clientTrackingRange(8));
    static final DeferredHolder<EntityType<?>, EntityType<ThawedGuard>> THAWED_GUARD = Wild.thing("thawed_guard", ThawedGuard::new, b -> b.sized(0.8F, 2.7F).clientTrackingRange(8).updateInterval(2).noSave().noSummon());
    static final DeferredHolder<SoundEvent, SoundEvent> CREAK = Wild.sound("entity.rimecracker.creak"), SNAP = Wild.sound("entity.rimecracker.snap"), SEIZE = Wild.sound("entity.rimecracker.seize"),
        CRACK = Wild.sound("entity.rimecracker.crack"), GRIND = Wild.sound("entity.rimecracker.grind"), SPIT = Wild.sound("entity.rimecracker.spit"), LEVER = Wild.sound("entity.rimecracker.lever"),
        CHOP = Wild.sound("entity.rimecracker.chop"), THAW = Wild.sound("entity.rimecracker.thaw"), MARCH = Wild.sound("entity.rimecracker.march");

    public static final DeferredItem<Item> WALNUT = Wild.item("walnut", p -> new MobItems.HintItem(p, ChatFormatting.GRAY));
    public static final DeferredItem<Item> WALNUT_HALVES = Wild.item("walnut_halves", p -> new Item(p.food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.6F).build())));
    public static final DeferredItem<Item> THANKFUL_CAP = Wild.item("thankful_nutcrackers_cap", ThankfulCap::new);
    /** What a jaw of wood does not get through. */
    static final TagKey<Item> HARD = TagKey.create(Registries.ITEM, Frostbound.id("hard_to_crack"));

    private RealmLife() {}

    /** Everything is registered when this class is loaded, in its static fields. What is left: nobody strikes with a blade that somebody else has between his teeth, and a sound nutcracker cracks nuts. */
    public static void load() {
        Bitten.install(NeoForge.EVENT_BUS);
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteract event) -> {
            if (!(event.getTarget() instanceof NutcrackerGolem) || !event.getItemStack().is(WALNUT.get())) return;
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            if (event.getLevel() instanceof ServerLevel level) crack(level, (LivingEntity) event.getTarget(), event.getEntity(), event.getItemStack());
        });
    }

    static void crack(ServerLevel level, LivingEntity who, Player asks, ItemStack nut) {
        nut.consume(1, asks);
        level.playSound(null, who, SoundEvents.TURTLE_EGG_CRACK, SoundSource.NEUTRAL, 1, 0.8F);
        ItemStack halves = new ItemStack(WALNUT_HALVES.get());
        asks.getInventory().placeItemBackInInventory(halves, net.minecraft.util.Prediction.SERVER_ONLY);
    }

    // ------------------------------------------------------------------------- where the frost may stand in Santa's realm
    /** The road from the portal to the Citadel with the village beside it, and round the Citadel: nothing of the kind has ever got there. */
    private static final int ROAD = 118, ROAD_FROM = -480, ROAD_TO = 230, CITADEL_Z = 24, CITADEL = 230;

    /**
     * Santa's realm is the friendliest place there is, and it stays that way. He stands only on the outer islands, out of sight of the road that everybody comes by and of everything anybody lives in; only under the open sky,
     * never in a house; only until Santa is free; and there is never more than one.
     */
    private static boolean forgotten(EntityType<Rimecracker> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        if (!Mob.checkMobSpawnRules(type, level, reason, pos, random)) return false;
        if (reason != EntitySpawnReason.NATURAL && reason != EntitySpawnReason.CHUNK_GENERATION) return true;
        ServerLevel world = level.getLevel();
        return LegionSpawns.marching(world.getServer()) && world.dimension() == RealmModule.REALM && remote(pos.getX(), pos.getZ()) && level.canSeeSky(pos) && quiet(world, pos);
    }

    static boolean remote(int x, int z) {
        if (Math.abs(x) < ROAD && z > ROAD_FROM && z < ROAD_TO) return false;
        return Math.hypot(x, z - CITADEL_Z) > CITADEL;
    }

    /** Nobody's bed, nobody who lives here, and none of his own kind. */
    static boolean quiet(ServerLevel level, BlockPos pos) {
        if (level.getPoiManager().getCountInRange(kind -> kind.is(PoiTypes.HOME), pos, 40, PoiManager.Occupancy.ANY) > 0) return false;
        List<Mob> near = level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(64), m -> m instanceof Rimecracker || m.distanceToSqr(pos.getX(), pos.getY(), pos.getZ()) < 32 * 32 && neighbor(m));
        return near.isEmpty();
    }

    private static boolean neighbor(Mob m) { return m instanceof net.minecraft.world.entity.npc.Npc || m instanceof dev.frostbound.citadel.WorkshopElf || m instanceof NutcrackerGolem; }
}
