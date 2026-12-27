package dev.frostbound.wild.solstice;

import com.mojang.serialization.Codec;
import dev.frostbound.registry.ModAttachments;
import dev.frostbound.sweet.SweetModule;
import dev.frostbound.wild.Wild;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import org.jspecify.annotations.Nullable;

/** The creatures of heaven_touched_solstice_glade. */
public final class SolsticeLife {
    static final String LAND = "heaven_touched_solstice_glade";
    /** The Unanswered keep out of the light: so far away from it do they begin. */
    static final double DARK = 24;

    public static final DeferredHolder<EntityType<?>, EntityType<WishHart>> WISH_HART = Wild.animal(LAND, "wish_hart", WishHart::new, WishHart::traits, 1, 1, Wild.anywhere(),
        b -> b.sized(1.0F, 2.1F).eyeHeight(1.9F).clientTrackingRange(10).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<TheUnanswered>> THE_UNANSWERED = Wild.monster(LAND, "the_unanswered", TheUnanswered::new, TheUnanswered::traits,
        (type, level, reason, pos, random) -> Wild.<TheUnanswered>atNight().test(type, level, reason, pos, random) && light(level.getLevel(), pos, DARK) == null, b -> b.sized(0.9F, 1.7F).eyeHeight(1.3F).clientTrackingRange(8));
    static final DeferredHolder<EntityType<?>, EntityType<LightTread>> LIGHT_TREAD = Wild.thing("light_tread", LightTread::new, b -> b.sized(0.7F, 0.1F).clientTrackingRange(8).updateInterval(20).fireImmune().noSave().noSummon());
    static final DeferredHolder<EntityType<?>, EntityType<RisenLetter>> RISEN_LETTER = Wild.thing("risen_letter", RisenLetter::new, b -> b.sized(0.5F, 0.4F).clientTrackingRange(10).updateInterval(1).fireImmune().noSave().noSummon());

    public static final DeferredItem<UnansweredLetter> UNANSWERED_LETTER = Wild.item("unanswered_letter", p -> new UnansweredLetter(p.stacksTo(16)));

    /** What the Unanswered has taken from this player. It is saved with them and outlives their death: see {@link Keepsake}. */
    static final DeferredHolder<AttachmentType<?>, AttachmentType<Keepsake>> KEEPSAKE = ModAttachments.ATTACHMENTS.register("keepsake", () -> AttachmentType.builder(() -> Keepsake.NONE).serialize(Keepsake.CODEC).copyOnDeath().build());
    /** Who carries it about just now. Never saved and never copied, on purpose: whoever comes back has nobody here, and so gets their thing back. */
    static final DeferredHolder<AttachmentType<?>, AttachmentType<Keepsake.Carrier>> CARRIER = ModAttachments.ATTACHMENTS.register("keepsake_carrier", () -> AttachmentType.builder(Keepsake.Carrier::new).build());
    /** When a Wish Hart last carried something up for this player. */
    static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> WISHED = ModAttachments.ATTACHMENTS.register("wished", () -> AttachmentType.builder(() -> Long.MIN_VALUE / 2).serialize(Codec.LONG.fieldOf("wished")).copyOnDeath().build());

    static final DeferredHolder<SoundEvent, SoundEvent> PICK = hart("pick"), TAKE = hart("take"), REFUSE = hart("refuse"), TREAD = hart("tread"), OFFER = hart("offer"), HEARD = hart("heard"), RECEIVE = hart("receive"), LAY = hart("lay"), DIM = hart("dim"),
        KINDLE = hart("kindle");
    static final DeferredHolder<SoundEvent, SoundEvent> GATHER = swirl("gather"), RUSH = swirl("rush"), SNATCH = swirl("snatch"), CUT = swirl("cut"), OPEN = swirl("open"), GIVE = swirl("give"), READ = swirl("read"), LISTEN = swirl("listen"), GO = swirl("go"),
        ANSWERED = swirl("answered");

    private SolsticeLife() {}

    private static DeferredHolder<SoundEvent, SoundEvent> hart(String what) { return Wild.sound("entity.wish_hart." + what); }

    private static DeferredHolder<SoundEvent, SoundEvent> swirl(String what) { return Wild.sound("entity.the_unanswered." + what); }

    public static void load() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> { if (event.getEntity() instanceof ServerPlayer player) Keepsake.look(player); });
    }

    /** The nearest light from above within so many blocks, or null. Only chunks that are there anyway are looked at. */
    static @Nullable BlockPos light(ServerLevel level, BlockPos at, double far) {
        int r = (int) Math.ceil(far);
        BlockPos best = null;
        for (int x = SectionPos.blockToSectionCoord(at.getX() - r); x <= SectionPos.blockToSectionCoord(at.getX() + r); x++) for (int z = SectionPos.blockToSectionCoord(at.getZ() - r); z <= SectionPos.blockToSectionCoord(at.getZ() + r); z++) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
            if (chunk == null) continue;
            for (BlockEntity one : chunk.getBlockEntities().values()) {
                BlockPos p = one.getBlockPos();
                if (one.getType() != SweetModule.BEAM.get() || Math.abs(p.getY() - at.getY()) > 16) continue;
                double d = flat(p, at);
                if (d <= far * far && (best == null || d < flat(best, at))) best = p;
            }
        }
        return best;
    }

    private static double flat(BlockPos a, BlockPos b) {
        double x = a.getX() - b.getX(), z = a.getZ() - b.getZ();
        return x * x + z * z;
    }
}
