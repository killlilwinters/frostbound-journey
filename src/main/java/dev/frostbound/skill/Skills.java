package dev.frostbound.skill;

import com.mojang.serialization.Codec;
import dev.frostbound.Frostbound;
import dev.frostbound.citadel.Advances;
import dev.frostbound.config.FrostboundConfig;
import dev.frostbound.registry.ModParticles;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** What every player has learned. It outlives death, which takes the experience only. */
public final class Skills {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Frostbound.MODID);
    private static final Codec<Map<WinterSkill, Integer>> CODEC = Codec.unboundedMap(WinterSkill.CODEC, Codec.intRange(1, WinterSkill.MOST_RANKS));

    /** Never changed in place: a new map for every new rank. */
    public static final Supplier<AttachmentType<Map<WinterSkill, Integer>>> KNOWN = ATTACHMENTS.register("winter_skills", () -> AttachmentType.<Map<WinterSkill, Integer>>builder(() -> Map.of())
        .serialize(CODEC.fieldOf("ranks")).copyOnDeath()
        .sync((holder, to) -> holder == to, ByteBufCodecs.<io.netty.buffer.ByteBuf, WinterSkill, Integer, Map<WinterSkill, Integer>>map(HashMap::new, WinterSkill.STREAM_CODEC, ByteBufCodecs.VAR_INT)).build());

    /** When the last candle can burn again, in game time. */
    public static final Supplier<AttachmentType<Long>> CANDLE = ATTACHMENTS.register("last_candle", () -> AttachmentType.builder(() -> 0L)
        .serialize(Codec.LONG.fieldOf("again")).copyOnDeath().sync((holder, to) -> holder == to, ByteBufCodecs.VAR_LONG).build());

    private Skills() {}

    public static void init(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        SkillEffects.install(NeoForge.EVENT_BUS);
        SkillTests.init(modBus);
    }

    public static boolean enabled() { return FrostboundConfig.SERVER.skillsEnabled.get(); }

    /** 0 for whoever has not learned it. */
    public static int rank(Player player, WinterSkill skill) {
        return enabled() ? Math.min(skill.ranks(), player.getData(KNOWN).getOrDefault(skill, 0)) : 0;
    }

    public static boolean has(Player player, WinterSkill skill) { return rank(player, skill) > 0; }

    /** The share that a percentage skill is worth to this player. */
    public static float share(Player player, WinterSkill skill) { return skill.worth * rank(player, skill) / 100.0F; }

    /** Whether the one before it is known well enough. */
    public static boolean open(Player player, WinterSkill skill) {
        WinterSkill before = skill.before();
        return before == null || rank(player, before) >= WinterSkill.OPENS_NEXT;
    }

    public static boolean canPay(Player player, WinterSkill skill) {
        int next = rank(player, skill) + 1;
        return next <= skill.ranks() && (player.hasInfiniteMaterials() || player.experienceLevel >= skill.price(next));
    }

    /** The next rank, for its price in levels. Nothing happens if the player may not or cannot pay. */
    public static boolean learn(ServerPlayer player, WinterSkill skill) {
        if (!enabled() || player.isSpectator() || !player.isAlive() || !open(player, skill) || !canPay(player, skill)) return false;
        int next = rank(player, skill) + 1;
        if (!player.hasInfiniteMaterials()) player.giveExperienceLevels(-skill.price(next));
        set(player, skill, next);

        var level = player.level();
        level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8F, 0.85F + 0.1F * next);
        if (next == skill.ranks()) level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.0F);
        level.sendParticles(ModParticles.AURORA_GLINT.get(), player.getX(), player.getY(1.0), player.getZ(), 14, 0.5, 0.4, 0.5, 0.02);
        Advances.grant(List.of(player), "first_skill");
        if (skill.crowns()) Advances.grant(List.of(player), "end_of_a_path");
        return true;
    }

    /** Rank 0 forgets it. */
    public static void set(ServerPlayer player, WinterSkill skill, int rank) {
        Map<WinterSkill, Integer> known = new EnumMap<>(WinterSkill.class);
        known.putAll(player.getData(KNOWN));
        if (rank <= 0) known.remove(skill);
        else known.put(skill, Math.min(rank, skill.ranks()));
        player.setData(KNOWN, known);
        SkillEffects.refresh(player);
    }
}
