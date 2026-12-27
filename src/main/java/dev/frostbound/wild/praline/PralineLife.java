package dev.frostbound.wild.praline;

import dev.frostbound.wild.Wild;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** The creatures of praline_caramel_badlands. */
public final class PralineLife {
    static final String LAND = "praline_caramel_badlands";

    public static final DeferredHolder<EntityType<?>, EntityType<Jackalope>> JACKALOPE = Wild.animal(LAND, "jackalope", Jackalope::new, Jackalope::traits, 2, 4, Wild.anywhere(),
        b -> b.sized(0.6F, 0.9F).eyeHeight(0.8F).clientTrackingRange(8).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<TheStranger>> THE_STRANGER = Wild.monster(LAND, "the_stranger", TheStranger::new, TheStranger::traits, TheStranger::hours,
        b -> b.sized(0.7F, 2.2F).eyeHeight(1.85F).clientTrackingRange(8));
    static final DeferredHolder<EntityType<?>, EntityType<StrangerNoon>> NOON = Wild.thing("stranger_noon", StrangerNoon::new, b -> b.sized(3.2F, 3.3F).clientTrackingRange(8).fireImmune().noSave().noSummon());
    static final DeferredHolder<EntityType<?>, EntityType<CaramelShard>> SHARD = Wild.thing("caramel_shard", CaramelShard::new, b -> b.sized(0.3F, 0.3F).clientTrackingRange(8).updateInterval(1).fireImmune().noSave().noSummon());

    public static final DeferredItem<Item> JACKALOPE_ANTLER = Wild.item("jackalope_antler", PralineItem::new), SECOND_DEED = Wild.item("second_deed", PralineItem::new), STOPPED_WATCH = Wild.item("stopped_watch", p -> new PralineItem(p.stacksTo(1)));

    static final DeferredHolder<SoundEvent, SoundEvent> BOW = hare("bow"), HOP = hare("hop"), WHIRL = hare("whirl"), STAMP = hare("stamp"), GASP = hare("gasp"), THUD = hare("thud"), SIGH = hare("sigh"), AGHAST = hare("aghast"), FAN = hare("fan"), WELL = hare("well");
    static final DeferredHolder<SoundEvent, SoundEvent> CHALLENGE = his("challenge"), RISE = his("rise"), TICK = his("tick"), STUCK = his("stuck"), TWELVE = his("noon"), CRACK = his("crack"), THROW = his("throw"), FOUL = his("foul"), HIT = his("hit"),
        BEATEN = his("beaten"), TIP = his("tip"), SHUT = his("shut"), CUFF = his("cuff"), SETTLED = his("settled");

    private PralineLife() {}

    private static DeferredHolder<SoundEvent, SoundEvent> hare(String what) { return Wild.sound("entity.jackalope." + what); }

    private static DeferredHolder<SoundEvent, SoundEvent> his(String what) { return Wild.sound("entity.the_stranger." + what); }

    /** Everything is registered when this class is loaded, in its static fields. What is left is what the Stranger listens for: a bell, and a string that is let go. */
    public static void load() {
        NeoForge.EVENT_BUS.addListener((PlayLevelSoundEvent.AtPosition event) -> heard(event, event.getPosition()));
        NeoForge.EVENT_BUS.addListener((PlayLevelSoundEvent.AtEntity event) -> heard(event, event.getEntity().position()));
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent event) -> {
            if (!event.getLevel().isClientSide() && !event.loadedFromDisk() && event.getEntity() instanceof Projectile thrown && thrown.getOwner() instanceof Player who) TheStranger.shot(who);
        });
    }

    private static void heard(PlayLevelSoundEvent event, Vec3 at) { if (event.getSound() != null) TheStranger.bell(event.getLevel(), event.getSound().value(), event.getOriginalVolume(), at); }
}
