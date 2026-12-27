package dev.frostbound.skill;

import dev.frostbound.registry.ModDataMaps;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.survival.WarmthManager;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** The Cold: keeping warm, and keeping others warm. {@link WarmthManager} asks here every second. */
public final class ColdSkills {
    /** How near one has to stand to share warmth, and how many of them count. */
    private static final double BESIDE = 4.0;
    private static final int HUDDLED = 4;
    /** Only a proper hot meal heats the stove, and it gives as much as a fire a few steps away. */
    private static final float HOT = 10.0F, STOVE = 1.0F;
    static final float STAMP = 0.4F;
    /** Between two stamps, so that a low ceiling is no stove. */
    private static final int STAMP_REST = 8;

    private static final Map<Player, Long> EMBERS = new WeakHashMap<>(), STOVES = new WeakHashMap<>(), STAMPS = new WeakHashMap<>();

    private ColdSkills() {}

    static void install(IEventBus bus) {
        bus.addListener(ColdSkills::hotMeal);
        bus.addListener(ColdSkills::stamp);
        bus.addListener(ColdSkills::hide);
        bus.addListener((PlayerTickEvent.Post event) -> {
            if (!(event.getEntity() instanceof ServerPlayer player)) return;
            if (player.tickCount % 50 == 0) keepFire(player);
            if (player.tickCount % 20 == 0 && burning(player)) player.level().sendParticles(ParticleTypes.WHITE_SMOKE, player.getX(), player.getY(0.7), player.getZ(), 2, 0.25, 0.2, 0.25, 0.01);
        });
    }

    private static boolean until(Map<Player, Long> times, Player player) { return times.getOrDefault(player, Long.MIN_VALUE) > player.level().getGameTime(); }

    /** What is left of the cold for somebody who does not stand alone: friends, villagers and animals warm each other. */
    public static float huddled(ServerPlayer player) {
        List<LivingEntity> near = player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(BESIDE),
            e -> e != player && e.isAlive() && (e instanceof AgeableMob || e instanceof Player friend && !friend.isSpectator()));
        if (near.isEmpty()) return 1.0F;
        boolean known = Skills.has(player, WinterSkill.HUDDLE);
        for (LivingEntity one : near) known |= one instanceof Player friend && Skills.has(friend, WinterSkill.HUDDLE);
        return known ? 1.0F - WinterSkill.HUDDLE.worth / 100.0F * Math.min(HUDDLED, near.size()) : 1.0F;
    }

    /** Whether somebody still carries the fire they stood at. Being at one lights it anew. */
    public static boolean ember(ServerPlayer player, boolean atFire) {
        int rank = Skills.rank(player, WinterSkill.LONG_EMBER);
        if (rank == 0) return false;
        if (atFire) EMBERS.put(player, player.level().getGameTime() + 20L * WinterSkill.LONG_EMBER.value(rank));
        return until(EMBERS, player);
    }

    // ----------------------------------------------------------------------------------------------- walking stove
    private static void hotMeal(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !Skills.has(player, WinterSkill.WALKING_STOVE)) return;
        Float warmth = event.getItem().typeHolder().getData(ModDataMaps.WARMING_FOOD);
        if (warmth == null || warmth < HOT) return;
        STOVES.put(player, player.level().getGameTime() + 20L * WinterSkill.WALKING_STOVE.worth);
        player.level().playSound(null, player.blockPosition(), SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.PLAYERS, 0.8F, 1.1F);
    }

    private static boolean burning(Player player) { return Skills.has(player, WinterSkill.WALKING_STOVE) && until(STOVES, player); }

    /** The heat of whoever near this player has just had something hot. Two of them do not make two stoves. */
    public static float stove(ServerPlayer player) {
        for (Player one : player.level().players()) if (one.isAlive() && !one.isSpectator() && one.distanceToSqr(player) <= BESIDE * BESIDE && burning(one)) return STOVE;
        return 0.0F;
    }

    // ------------------------------------------------------------------------------------------------- fire keeper
    /** Cozy Regeneration takes the cold away and heals every fiftieth tick of what is left of it, so it is given anew exactly then. */
    static void keepFire(ServerPlayer player) {
        if (!player.isShiftKeyDown() || player.isSpectator() || !Skills.has(player, WinterSkill.FIRE_KEEPER) || !WarmthManager.atFire(player)) return;
        double reach = WinterSkill.FIRE_KEEPER.worth;
        for (Player one : player.level().players())
            if (one.isAlive() && !one.isSpectator() && one.distanceToSqr(player) <= reach * reach) one.addEffect(new MobEffectInstance(ModEffects.COZY_REGENERATION, 100, 0, true, false, true));
        player.level().sendParticles(ParticleTypes.SMALL_FLAME, player.getX(), player.getY(0.5), player.getZ(), 4, 0.4, 0.2, 0.4, 0.01);
    }

    // --------------------------------------------------------------------------------------------- stamp your feet
    private static void stamp(LivingEvent.LivingJumpEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !Skills.has(player, WinterSkill.STAMP_YOUR_FEET) || until(STAMPS, player)) return;
        STAMPS.put(player, player.level().getGameTime() + STAMP_REST);
        WarmthManager.add(player, STAMP);
        int off = 20 * WinterSkill.STAMP_YOUR_FEET.worth;
        player.setTicksFrozen(Math.max(0, player.getTicksFrozen() - off));
        if (shorten(player, ModEffects.CHILLED, off) | shorten(player, ModEffects.FLASH_FREEZE, off)) player.level().playSound(null, player.blockPosition(), SoundEvents.SNOW.breakSound().orElseThrow().value(), SoundSource.PLAYERS, 0.8F, 1.2F);
    }

    private static boolean shorten(ServerPlayer player, Holder<MobEffect> what, int ticks) {
        MobEffectInstance now = player.getEffect(what);
        if (now == null) return false;
        player.removeEffect(what);
        if (now.getDuration() > ticks) player.addEffect(new MobEffectInstance(what, now.getDuration() - ticks, now.getAmplifier(), now.isAmbient(), now.isVisible(), now.showIcon()));
        return true;
    }

    // ---------------------------------------------------------------------------------------------------- snow fox
    public static boolean hidden(Player player) { return player.isShiftKeyDown() && Skills.has(player, WinterSkill.SNOW_FOX) && SkillEffects.onSnow(player); }

    private static void hide(LivingEvent.LivingVisibilityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && hidden(player)) event.modifyVisibility(1.0 - WinterSkill.SNOW_FOX.worth / 100.0);
    }
}
