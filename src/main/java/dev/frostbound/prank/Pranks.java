package dev.frostbound.prank;

import com.mojang.serialization.Codec;
import dev.frostbound.Frostbound;
import dev.frostbound.citadel.Advances;
import dev.frostbound.config.FrostboundConfig;
import dev.frostbound.core.FrostboundCommands;
import dev.frostbound.core.FrostboundWorldData;
import dev.frostbound.entity.FrostSpawns;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.entity.mob.LegionMob;
import dev.frostbound.entity.mob.SnowballGoblin;
import dev.frostbound.entity.projectile.PackedSnowball;
import dev.frostbound.haunt.Haunts;
import dev.frostbound.raid.LegionRaids;
import dev.frostbound.survival.Exposure;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jspecify.annotations.Nullable;

/**
 * When a goblin plays somebody a trick, and what comes of it. A joke is only funny as long as it is rare: every player has a clock that runs only while they walk about in goblin country, and it never
 * strikes in a fight, a raid, a blizzard or a village. A goblin that is about anyway is asked first; if there is none, one comes from out of sight, and goes again.
 */
public final class Pranks {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Frostbound.MODID);
    /** Ticks in goblin country until the next prank; below zero for somebody who has never been there. */
    static final Supplier<AttachmentType<Integer>> CLOCK = ATTACHMENTS.register("prank_clock", () -> AttachmentType.builder(() -> -1).serialize(Codec.INT.fieldOf("ticks")).copyOnDeath().build());
    public static final Supplier<AttachmentType<Splat>> SPLAT = ATTACHMENTS.register("snow_splat", () -> AttachmentType.builder(() -> Splat.NONE).sync(Splat.CODEC).build());

    static final TagKey<Biome> COUNTRY = TagKey.create(Registries.BIOME, Frostbound.id("goblin_country"));
    static final ResourceKey<DamageType> SNOWBALL = ResourceKey.create(Registries.DAMAGE_TYPE, Frostbound.id("snowball_to_the_head"));
    static final ResourceKey<LootTable> CAUGHT = ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("gameplay/goblin_caught"));

    private static final int STEP = 20, MINUTE = 1200;
    private static final int AFTER_JOINING = 5 * MINUTE, AFTER_NOTHING = 3 * MINUTE, FRIENDS = 5 * MINUTE, NOBODY_THERE = 30 * STEP;
    private static final double ABOUT = 28, FROM = 15, TO = 24, ALONE = 64, LOST = 52;
    private static final float HURT = 1.0F, NUDGE = 0.22F;

    private Pranks() {}

    public static void init(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        PrankTests.init(modBus);
        NeoForge.EVENT_BUS.addListener(Pranks::tick);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer player && player.getData(CLOCK) >= 0) leaveAlone(player, AFTER_JOINING);
        });
    }

    // ------------------------------------------------------------------------------------------------------------ when
    private static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || (player.tickCount + player.getId()) % STEP != 0) return;
        if (!FrostboundConfig.SERVER.pranksEnabled.get() || !fair(player) || !country(player.level(), player.blockPosition()) || !Exposure.isOutdoors(player.level(), player)) return;
        int left = player.getData(CLOCK);
        if (left < 0) left = pause(player.getRandom(), 0.25, 0.4);                                                       // the first one does not keep anybody waiting
        if (left > 0) {
            player.setData(CLOCK, Math.max(0, left - STEP));
            return;
        }
        if (!Haunts.atEase(player) || troubled(player) || !pranksters(player.level(), player.position()).isEmpty()) return;
        player.setData(CLOCK, start(player, false) ? AFTER_NOTHING : NOBODY_THERE);
    }

    private static int pause(RandomSource random, double least, double most) {
        return (int) (FrostboundConfig.SERVER.prankMinutes.get() * MINUTE * Mth.lerp(random.nextDouble(), least, most));
    }

    /** Whoever cannot be hurt cannot be teased. */
    private static boolean fair(ServerPlayer player) {
        GameType mode = player.gameMode();
        return (mode == GameType.SURVIVAL || mode == GameType.ADVENTURE) && player.isAlive() && player.level().dimension() == Level.OVERWORLD && player.level().getDifficulty() != Difficulty.PEACEFUL;
    }

    static boolean country(ServerLevel level, BlockPos at) { return level.getBiome(at).is(COUNTRY); }

    /** Something is going on that is no joke. */
    private static boolean troubled(ServerPlayer player) {
        ServerLevel level = player.level();
        BlockPos at = player.blockPosition();
        FrostboundWorldData world = FrostboundWorldData.get(level.getServer());
        if (world.isSantaRescued() || world.blizzardActive() || LegionRaids.near(level, at) || level.isCloseToVillage(at, 2)) return true;
        return !level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(48, 24, 48), m -> m.isAlive() && (m.is(Tags.EntityTypes.BOSSES) || m instanceof LegionMob && m.getTarget() instanceof Player)).isEmpty();
    }

    /** Whether a prank that has begun goes on. */
    static boolean stillOn(SnowballGoblin goblin, ServerPlayer mark, boolean asked) {
        if (!mark.isAlive() || mark.isSpectator() || goblin.distanceToSqr(mark) > LOST * LOST) return false;
        return asked || fair(mark) && !troubled(mark);
    }

    private static List<SnowballGoblin> pranksters(ServerLevel level, Vec3 at) {
        return level.getEntitiesOfClass(SnowballGoblin.class, new AABB(at, at).inflate(ALONE), g -> g.isAlive() && g.pranking());
    }

    // ------------------------------------------------------------------------------------------------------------- who
    private static boolean start(ServerPlayer player, boolean asked) {
        ServerLevel level = player.level();
        double reach = asked ? 48 : ABOUT;
        SnowballGoblin goblin = level.getEntitiesOfClass(SnowballGoblin.class, player.getBoundingBox().inflate(reach, 14, reach), g -> g.idle(asked)).stream()
            .min(Comparator.comparingDouble(g -> g.distanceToSqr(player))).orElse(null);
        if (goblin != null) return goblin.prank(player, false, asked);
        goblin = bring(player, asked);
        return goblin != null && goblin.prank(player, true, asked);
    }

    /** One comes walking from where nobody is looking. */
    private static @Nullable SnowballGoblin bring(ServerPlayer player, boolean asked) {
        ServerLevel level = player.level();
        RandomSource random = player.getRandom();
        for (int k = 0; k < 40; k++) {
            double turn = random.nextDouble() * Math.PI * 2, far = Mth.lerp(random.nextDouble(), FROM, TO);
            BlockPos column = BlockPos.containing(player.getX() + Math.cos(turn) * far, player.getY() + 0.5, player.getZ() + Math.sin(turn) * far);
            if (!level.isLoaded(column)) continue;
            BlockPos at = PrankSpots.ground(level, column, 8);
            if (at == null || !asked && (!country(level, at) || !level.canSeeSky(at))) continue;
            Vec3 feet = PrankSpots.feet(level, at);
            if (level.players().stream().anyMatch(p -> !p.isSpectator() && p.distanceToSqr(feet) < 64 * 64 && PrankSpots.facing(p, feet) > -0.2 && !PrankSpots.hidden(level, p, feet))) continue;
            float yaw = (float) Math.toDegrees(Mth.atan2(player.getZ() - feet.z, player.getX() - feet.x)) - 90;
            if (FrostSpawns.spawn(level, "snowball_goblin", at, yaw, EntitySpawnReason.EVENT, false, g -> g.setPos(feet)) instanceof SnowballGoblin goblin) return goblin;
        }
        return null;
    }

    /** For operators, and for whoever has a friend who takes life too seriously. */
    public static Component now(ServerPlayer player) {
        return FrostboundCommands.text(player.level().getDifficulty() != Difficulty.PEACEFUL && start(player, true) ? "prank.start" : "prank.none");
    }

    // ----------------------------------------------------------------------------------------------------- the clocks
    /** No prank on this player for so long, because something else is going on that involves snowballs. */
    public static void leaveAlone(ServerPlayer player, int ticks) { player.setData(CLOCK, Math.max(player.getData(CLOCK), ticks)); }

    /** It came to nothing. That does not count, but it takes a while before the next one dares. */
    static void nextTime(ServerPlayer mark) { mark.setData(CLOCK, Math.max(mark.getData(CLOCK), AFTER_NOTHING)); }

    /** The joke has been made. Their friends, who have seen it, are not next. */
    static void thrown(ServerPlayer mark) {
        mark.setData(CLOCK, pause(mark.getRandom(), 0.6, 1.6));
        for (ServerPlayer friend : mark.level().players()) if (friend != mark && friend.distanceToSqr(mark) < ALONE * ALONE) leaveAlone(friend, FRIENDS);
    }

    // ----------------------------------------------------------------------------------------------------- what comes of it
    /** A snowball has reached somebody. True if it was the head: that costs half a heart, but never the last one. */
    static boolean struck(ServerLevel level, SnowballGoblin goblin, ServerPlayer victim, PackedSnowball ball, Vec3 at) {
        if (at.y < victim.getEyeY() - 0.42 || victim.isBlocking() && PrankSpots.facing(victim, ball.position()) > 0) return false;
        Vec3 way = ball.getDeltaMovement();
        DamageSource source = level.damageSources().source(SNOWBALL, ball, goblin);
        if (victim.getHealth() > HURT) victim.hurtServer(level, source, HURT);
        if (!victim.isPassenger() && safe(level, victim, way)) victim.knockback(NUDGE, -way.x, -way.z, source, HURT);
        double from = Math.toDegrees(Mth.atan2(-way.z, -way.x)) - 90 - victim.getYHeadRot();                            // 0 in the face, 90 on the right ear
        victim.setData(SPLAT, new Splat(level.getGameTime(), Math.floorMod(Math.round((float) from / 90), 4)));
        double y = victim.getEyeY() + 0.1;
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Items.SNOWBALL), victim.getX(), y, victim.getZ(), 18, 0.22, 0.16, 0.22, 0.09);
        level.sendParticles(ParticleTypes.SNOWFLAKE, victim.getX(), y + 0.2, victim.getZ(), 6, 0.25, 0.1, 0.25, 0.02);
        level.playSound(null, victim.getX(), y, victim.getZ(), MobSounds.SNOW_SPLAT.get(), SoundSource.HOSTILE, 1.0F, 0.94F + victim.getRandom().nextFloat() * 0.12F);
        Advances.grant(List.of(victim), "snowball_to_the_head");
        return true;
    }

    /** Nobody is pushed over an edge for a joke. */
    private static boolean safe(ServerLevel level, LivingEntity who, Vec3 way) {
        Vec3 step = way.multiply(1, 0, 1).normalize();
        for (double far = 0.6; far < 2.5; far += 0.6) {
            BlockPos at = BlockPos.containing(who.position().add(step.scale(far)));
            boolean floor = false;
            for (int d = 0; d <= 2 && !floor; d++) floor = !level.getBlockState(at.below(d)).getCollisionShape(level, at.below(d)).isEmpty();
            if (!floor || !level.getFluidState(at).isEmpty() || !level.getFluidState(at.below()).isEmpty()) return false;
        }
        return true;
    }

    /** It pays its way out with what it has in its pockets. */
    static void caught(SnowballGoblin goblin, ServerPlayer by) {
        if (!(goblin.level() instanceof ServerLevel level)) return;
        LootParams with = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, goblin.position()).withParameter(LootContextParams.THIS_ENTITY, goblin).create(LootContextParamSets.GIFT);
        for (ItemStack stack : level.getServer().reloadableRegistries().getLootTable(CAUGHT).getRandomItems(with)) goblin.spawnAtLocation(level, stack);
        Advances.grant(List.of(by), "caught_prankster");
    }

    /** Whether anybody still sees it run. */
    static boolean watched(ServerLevel level, LivingEntity goblin) {
        return level.players().stream().anyMatch(p -> !p.isSpectator() && p.distanceToSqr(goblin) < 64 * 64 && PrankSpots.facing(p, goblin.position()) > 0.2 && p.hasLineOfSight(goblin));
    }
}
