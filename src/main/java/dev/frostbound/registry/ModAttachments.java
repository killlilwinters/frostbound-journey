package dev.frostbound.registry;

import com.mojang.serialization.Codec;
import dev.frostbound.Frostbound;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
        DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Frostbound.MODID);

    /** Body warmth, 0 (frostbitten) to 100 (toasty). Saved with the player, synced only to that player. Resets on death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Float>> WARMTH = ATTACHMENTS.register("warmth",
        () -> AttachmentType.builder(() -> 100.0F)
            .serialize(Codec.FLOAT.fieldOf("warmth"))
            .sync((holder, to) -> holder == to, ByteBufCodecs.FLOAT)
            .build());

    /** Whether Santa has given this player his blessing. It outlives death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> BLESSED = ATTACHMENTS.register("blessed",
        () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL.fieldOf("blessed")).copyOnDeath().build());

    /** What was in the last few presents somebody opened or saw opened. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<dev.frostbound.gift.GiftMemory>> GIFT_MEMORY = ATTACHMENTS.register("gift_memory",
        () -> AttachmentType.builder(() -> dev.frostbound.gift.GiftMemory.NONE).serialize(dev.frostbound.gift.GiftMemory.CODEC).copyOnDeath().build());

    /** Which scenes of the fairy-tale animals somebody has seen, and when. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<dev.frostbound.wild.SceneMemory>> SCENE_MEMORY = ATTACHMENTS.register("scene_memory",
        () -> AttachmentType.builder(() -> dev.frostbound.wild.SceneMemory.NONE).serialize(dev.frostbound.wild.SceneMemory.CODEC).copyOnDeath().build());

    private ModAttachments() {}
}
