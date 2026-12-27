package dev.frostbound.skill;

import dev.frostbound.Frostbound;
import dev.frostbound.citadel.Advances;
import dev.frostbound.entity.projectile.FrostArrow;
import dev.frostbound.entity.projectile.FrostBolt;
import dev.frostbound.survival.WarmthManager;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Courage: snowballs, arrows, a shield and a good jump. */
final class CourageSkills {
    private static final TagKey<EntityType<?>> LEGION = TagKey.create(Registries.ENTITY_TYPE, Frostbound.id("frost_legion")), ICY = TagKey.create(Registries.ENTITY_TYPE, Frostbound.id("ice_mobs"));
    private static final Identifier STAND = Frostbound.id("over_here");
    static final int DAY = 24_000;
    /** After it has wiped its face a monster is careful for so long. */
    private static final int CAREFUL = 100;
    static final double FAR = 15.0;
    private static final int PINNED = 40, PIN_REST = 160;
    private static final double CANDLE_REACH = 6.0;
    /** The height of a jump that counts, how far around it hurts, and what every block of it is worth. */
    static final double HIGH = 3.0, AROUND = 3.0, EACH_BLOCK = 2.0;

    private static final Map<Entity, Long> PINS = new WeakHashMap<>();

    private CourageSkills() {}

    static void install(IEventBus bus) {
        bus.addListener(CourageSkills::strike);
        bus.addListener(CourageSkills::candle);
        bus.addListener(CourageSkills::light);
        bus.addListener(CourageSkills::land);
        bus.addListener((PlayerTickEvent.Post event) -> { if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 5 == 0) stand(player); });
    }

    private static void strike(LivingIncomingDamageEvent event) {
        LivingEntity struck = event.getEntity();
        Entity by = event.getSource().getEntity(), thing = event.getSource().getDirectEntity();
        if (by != null) Tricks.struck(struck);            // the cold or the sun is no reason to leave a sweet
        if (by instanceof LivingEntity golem && CraftSkills.woundUp(golem)) {
            // a snow golem's snowball is worth nothing to begin with
            event.setAmount((golem instanceof SnowGolem && struck instanceof Enemy ? Math.max(2.0F, event.getAmount()) : event.getAmount()) * (1.0F + WinterSkill.TOYMAKER.worth / 100.0F));
        }
        if (!(by instanceof ServerPlayer player) || struck == player) return;
        if (thing instanceof Snowball && struck instanceof Enemy) {
            event.setAmount(event.getAmount() + WinterSkill.SNOWBALL_ARM.value(Skills.rank(player, WinterSkill.SNOWBALL_ARM)));
            if (Skills.has(player, WinterSkill.FACE_FULL_OF_SNOW) && Tricks.falls(struck)) blind((Mob) struck);
        }
        if (struck.typeHolder().is(LEGION) || struck.typeHolder().is(ICY)) event.setAmount(event.getAmount() * (1.0F + Skills.share(player, WinterSkill.ICEBREAKER)));
        if (thing instanceof AbstractArrow arrow && !arrow.isNoGravity() && struck instanceof Enemy && Skills.has(player, WinterSkill.LONG_SHOT) && struck.distanceToSqr(player) >= FAR * FAR) {
            event.setAmount(event.getAmount() * (1.0F + WinterSkill.LONG_SHOT.worth / 100.0F));
            pin(player.level(), struck);
        }
    }

    // --------------------------------------------------------------------------------------------- snow and arrows
    private static void blind(Mob mob) {
        Tricks.play(mob, 20 * WinterSkill.FACE_FULL_OF_SNOW.worth, CAREFUL, false);
        ServerLevel level = (ServerLevel) mob.level();
        for (int k = 0; k < 3 * WinterSkill.FACE_FULL_OF_SNOW.worth; k++) dev.frostbound.core.ServerTasks.schedule(1 + k * 7, () -> {
            if (mob.isAlive() && Tricks.busy(mob)) level.sendParticles(SkillEffects.SNOW, mob.getX(), mob.getEyeY(), mob.getZ(), 5, mob.getBbWidth() / 3, 0.15, mob.getBbWidth() / 3, 0.02);
        });
        level.playSound(null, mob.blockPosition(), SoundEvents.SNOW.breakSound().orElseThrow().value(), SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    /** As with Flame on the bow. Arrows of frost do not burn, and the bolts of a ballista, which fly straight, are no arrows of theirs. */
    private static void light(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getEntity() instanceof AbstractArrow arrow) || arrow.isNoGravity() || arrow instanceof ThrownTrident || arrow instanceof FrostArrow || arrow instanceof FrostBolt) return;
        if (arrow.getOwner() instanceof ServerPlayer player && Skills.has(player, WinterSkill.FIRE_ARROWS) && WarmthManager.atFire(player)) arrow.igniteForSeconds(100.0F);
    }

    private static void pin(ServerLevel level, LivingEntity struck) {
        long now = level.getGameTime();
        if (Tricks.grand(struck) || PINS.getOrDefault(struck, Long.MIN_VALUE) > now) return;
        PINS.put(struck, now + PINNED + PIN_REST);
        struck.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, PINNED, 6, false, false, false));
        level.playSound(null, struck.blockPosition(), SoundEvents.ARROW_HIT, SoundSource.PLAYERS, 1.2F, 0.6F);
    }

    // -------------------------------------------------------------------------------------------------- over here!
    /** Every five ticks: whoever crouches behind a shield stands like a rock, and what is after a friend comes for them. */
    static void stand(ServerPlayer player) {
        boolean firm = player.isShiftKeyDown() && player.isBlocking() && Skills.has(player, WinterSkill.OVER_HERE);
        SkillEffects.passing(player, Attributes.KNOCKBACK_RESISTANCE, STAND, firm ? 1.0 : 0.0, AttributeModifier.Operation.ADD_VALUE);
        if (!firm || player.isCreative()) return;
        double reach = WinterSkill.OVER_HERE.worth;
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(reach), m -> m instanceof Enemy && m.isAlive() && !Tricks.grand(m) && m.distanceToSqr(player) <= reach * reach))
            if (mob.getTarget() != null && mob.getTarget() != player && mob.canAttack(player)) mob.setTarget(player);
    }

    // ------------------------------------------------------------------------------------------------- last candle
    /** Their own first, then that of a friend beside them. A totem in the hand goes before both. The void and the commands do not ask. */
    private static void candle(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        ServerLevel level = player.level();
        ServerPlayer giver = burns(player) ? player : null;
        if (giver == null) for (ServerPlayer friend : level.players())
            if (friend != player && friend.isAlive() && !friend.isSpectator() && friend.distanceToSqr(player) <= CANDLE_REACH * CANDLE_REACH && burns(friend)) { giver = friend; break; }
        if (giver == null) return;
        event.setCanceled(true);
        giver.setData(Skills.CANDLE, level.getGameTime() + DAY);
        player.setHealth(2.0F * WinterSkill.LAST_CANDLE.worth);
        player.clearFire();
        player.setInvulnerableTime(40);
        WarmthManager.set(player, Math.max(WarmthManager.get(player), WarmthManager.CHILLY));
        for (LivingEntity foe : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(4.0), e -> e instanceof Enemy && e.isAlive()))
            foe.knockback(1.1, player.getX() - foe.getX(), player.getZ() - foe.getZ(), level.damageSources().playerAttack(player), 0.0F);
        BlockPos at = player.blockPosition();
        level.playSound(null, at, SoundEvents.CANDLE_EXTINGUISH, SoundSource.PLAYERS, 2.0F, 0.7F);
        level.playSound(null, at, SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.7F, 1.5F);
        level.sendParticles(ParticleTypes.SMALL_FLAME, player.getX(), player.getY(0.6), player.getZ(), 60, 0.4, 0.6, 0.4, 0.09);
        level.sendParticles(ParticleTypes.SMOKE, player.getX(), player.getY(1.0), player.getZ(), 20, 0.3, 0.3, 0.3, 0.02);
        giver.sendOverlayMessage(Component.translatable("skill.frostbound.last_candle.burned"));
        if (giver != player) player.sendOverlayMessage(Component.translatable("skill.frostbound.last_candle.shared", giver.getDisplayName()));
        Advances.grant(List.of(giver), "last_candle");
    }

    private static boolean burns(ServerPlayer player) { return Skills.has(player, WinterSkill.LAST_CANDLE) && player.level().getGameTime() >= player.getData(Skills.CANDLE); }

    // --------------------------------------------------------------------------------------------------- avalanche
    private static void land(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getDistance() < HIGH || !Skills.has(player, WinterSkill.AVALANCHE)) return;
        ServerLevel level = player.level();
        List<LivingEntity> below = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(AROUND, 1.0, AROUND), e -> e instanceof Enemy && e.isAlive());
        if (below.isEmpty()) return;
        event.setCanceled(true);
        float hurt = (float) Math.min(WinterSkill.AVALANCHE.worth, event.getDistance() * EACH_BLOCK);
        var blow = level.damageSources().playerAttack(player);
        for (LivingEntity foe : below) {
            foe.hurtServer(level, blow, hurt);
            if (!Tricks.grand(foe)) foe.knockback(0.9, player.getX() - foe.getX(), player.getZ() - foe.getZ(), blow, hurt);
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.SNOW_BLOCK.defaultBlockState()), player.getX(), player.getY() + 0.1, player.getZ(), 70, 1.6, 0.1, 1.6, 0.1);
        level.playSound(null, player.blockPosition(), SoundEvents.MACE_SMASH_GROUND, SoundSource.PLAYERS, 0.8F, 0.8F);
        level.playSound(null, player.blockPosition(), SoundEvents.SNOW.breakSound().orElseThrow().value(), SoundSource.PLAYERS, 1.4F, 0.6F);
    }
}
