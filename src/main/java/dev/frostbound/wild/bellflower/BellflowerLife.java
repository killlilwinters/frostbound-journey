package dev.frostbound.wild.bellflower;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/** The creatures of bellflower_ice_meadow. */
public final class BellflowerLife {
    static final String LAND = "bellflower_ice_meadow";

    public static final DeferredHolder<EntityType<?>, EntityType<MuffBee>> MUFF_BEE = Wild.animal(LAND, "muff_bee", MuffBee::new, MuffBee::traits, 1, 2, Wild.anywhere(),
        b -> b.sized(0.7F, 0.75F).eyeHeight(0.4F).clientTrackingRange(8).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<FrostbellStalk>> FROSTBELL_STALK = Wild.thing("frostbell_stalk", FrostbellStalk::new,
        b -> b.sized(0.8F, 0.8F).clientTrackingRange(8).updateInterval(1).noSave());
    public static final DeferredHolder<EntityType<?>, EntityType<LastDance>> LAST_DANCE = Wild.monster(LAND, "last_dance", LastDance::new, LastDance::traits, Wild.atNight(),
        b -> b.sized(0.6F, 2.3F).eyeHeight(1.9F).clientTrackingRange(8).updateInterval(1));

    static final DeferredHolder<SoundEvent, SoundEvent> BUZZ = Wild.sound("entity.muff_bee.buzz"), PUFF = Wild.sound("entity.muff_bee.puff"), SIP = Wild.sound("entity.muff_bee.sip"),
        CONTENT = Wild.sound("entity.muff_bee.content"),
        CREAK = Wild.sound("entity.muff_bee.creak"), RING = Wild.sound("entity.muff_bee.ring");
    static final DeferredHolder<SoundEvent, SoundEvent> STEP = Wild.sound("entity.last_dance.beat"), BASS = Wild.sound("entity.last_dance.bass"), WALTZ = Wild.sound("entity.last_dance.waltz"),
        GLIDE = Wild.sound("entity.last_dance.glide"),
        CLUTCH = Wild.sound("entity.last_dance.clutch"), SLIP = Wild.sound("entity.last_dance.slip");

    private BellflowerLife() {}

    /** Everything is registered when this class is loaded, in its static fields. What is left are those whom the last guest leads round. */
    public static void load() {
        NeoForge.EVENT_BUS.addListener((EntityMountEvent event) -> {
            if (event.isDismounting() && !event.getLevel().isClientSide() && event.getEntityBeingMounted() instanceof LastDance dance && dance.holds(event.getEntityMounting())) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {                               // nobody takes it home with them: the game saves whatever one rides on
            if (event.getEntity().getVehicle() instanceof LastDance dance) dance.letGo(false);
        });
    }
}
