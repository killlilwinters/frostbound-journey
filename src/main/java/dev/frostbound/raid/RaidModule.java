package dev.frostbound.raid;

import dev.frostbound.Frostbound;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** The marches of the Frost Legion on the villages. Its two creatures are registered with all the others. */
public final class RaidModule {
    /** What a lump of ice knocks out of a house: wood, fences, panes, lamps, one at a time. */
    public static final TagKey<Block> FRAGILE = TagKey.create(Registries.BLOCK, Frostbound.id("raid_fragile"));
    /** What the Rimehorn walks through. */
    public static final TagKey<Block> TRAMPLED = TagKey.create(Registries.BLOCK, Frostbound.id("rimehorn_tramples"));

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Frostbound.MODID);
    /** Told to the player's own client: the storm draws back a little, so that one can see who is coming. */
    public static final Supplier<AttachmentType<Boolean>> UNDER_RAID = ATTACHMENTS.register("under_raid", () -> AttachmentType.builder(() -> false).sync(ByteBufCodecs.BOOL).build());

    public static void init(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        NeoForge.EVENT_BUS.addListener(LegionRaids::tick);
        NeoForge.EVENT_BUS.addListener(LegionRaids::wake);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> LegionRaids.back(event));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent event) -> LegionRaids.back(event));
        RaidTests.init(modBus);
    }

    private RaidModule() {}
}
