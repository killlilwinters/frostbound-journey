package dev.frostbound.skill;

import dev.frostbound.Frostbound;
import dev.frostbound.citadel.Advances;
import dev.frostbound.gear.WinterGear;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.registry.ModItems;
import dev.frostbound.survival.WarmthManager;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** What the skills do. Warmth, presents and the fog of a blizzard ask {@link Skills} themselves; everything else is here. */
public final class SkillEffects {
    /** What the sweet tooth is for. */
    static final TagKey<Item> COMFORT_FOOD = TagKey.create(Registries.ITEM, Frostbound.id("comfort_food"));
    private static final TagKey<EntityType<?>> LEGION = TagKey.create(Registries.ENTITY_TYPE, Frostbound.id("frost_legion")), ICY = TagKey.create(Registries.ENTITY_TYPE, Frostbound.id("ice_mobs"));
    private static final Identifier HEARTS = Frostbound.id("stout_heart"), LANDING = Frostbound.id("soft_landing"), LEGS = Frostbound.id("snow_legs");
    /** How near one has to stand to share warmth, and how many of them count. */
    private static final double HUDDLE = 4.0;
    private static final int HUDDLED = 4;
    static final int DAY = 24_000;
    /** Somebody who leaves the snow keeps the pace for so many ticks: a bare patch is not felt. */
    private static final int PACE = 30;

    private static final Map<Player, Trail> TRAILS = new WeakHashMap<>();

    private static final class Trail {
        int run = -1;
        long snow = Long.MIN_VALUE / 2;
    }

    private SkillEffects() {}

    static void install(IEventBus bus) {
        bus.addListener((PlayerEvent.PlayerLoggedInEvent event) -> { if (event.getEntity() instanceof ServerPlayer player) refresh(player); });
        bus.addListener((PlayerEvent.PlayerRespawnEvent event) -> {
            if (!(event.getEntity() instanceof ServerPlayer player)) return;
            refresh(player);
            if (!event.isEndConquered()) player.setHealth(player.getMaxHealth());
        });
        bus.addListener(SkillEffects::tick);
        bus.addListener(SkillEffects::dig);
        bus.addListener(SkillEffects::findStar);
        bus.addListener(SkillEffects::eat);
        bus.addListener(SkillEffects::strike);
        bus.addListener(SkillEffects::candle);
    }

    // ------------------------------------------------------------------------------------------------------ the body
    static void refresh(ServerPlayer player) {
        lasting(player, Attributes.MAX_HEALTH, HEARTS, 2.0 * WinterSkill.STOUT_HEART.worth * Skills.rank(player, WinterSkill.STOUT_HEART));
        lasting(player, Attributes.SAFE_FALL_DISTANCE, LANDING, WinterSkill.SOFT_LANDING.worth * Skills.rank(player, WinterSkill.SOFT_LANDING));
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    /** Saved with the player: hearts above ten would otherwise be cut off at every login. */
    private static void lasting(ServerPlayer player, Holder<Attribute> attribute, Identifier id, double amount) {
        var instance = player.getAttribute(attribute);
        if (instance == null) return;
        if (amount == 0.0) { instance.removeModifier(id); return; }
        var now = instance.getModifier(id);
        if (now == null || now.amount() != amount) instance.addOrReplacePermanentModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
    }

    private static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 5 != 0) return;
        Trail trail = TRAILS.computeIfAbsent(player, p -> new Trail());
        snowLegs(player, trail);
        if (player.tickCount % 20 == 0) secondWind(player);
    }

    private static void snowLegs(ServerPlayer player, Trail trail) {
        int rank = Skills.rank(player, WinterSkill.SNOW_LEGS);
        long now = player.level().getGameTime();
        if (rank > 0 && player.onGround() && (wintry(player.level().getBlockState(player.blockPosition())) || wintry(player.level().getBlockState(player.getBlockPosBelowThatAffectsMyMovement())))) trail.snow = now;
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        double amount = rank > 0 && now - trail.snow <= PACE ? Skills.share(player, WinterSkill.SNOW_LEGS) : 0.0;
        var has = speed.getModifier(LEGS);
        if (amount == 0.0 ? has == null : has != null && has.amount() == amount) return;
        if (amount == 0.0) speed.removeModifier(LEGS);
        else speed.addOrUpdateTransientModifier(new AttributeModifier(LEGS, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    static boolean wintry(BlockState state) {
        return state.is(BlockTags.SNOW) || state.is(BlockTags.ICE) || state.is(WinterGear.SNOWSHOE_SURFACES);
    }

    /** Vanilla has just taken 0.1 for every metre run, and counted the metres. A part of it is given back. */
    static void secondWind(ServerPlayer player) {
        Trail trail = TRAILS.computeIfAbsent(player, p -> new Trail());
        int run = player.getStats().getValue(Stats.CUSTOM.get(Stats.SPRINT_ONE_CM)), metres = trail.run < 0 ? 0 : run - trail.run;
        trail.run = run;
        float share = Skills.share(player, WinterSkill.SECOND_WIND);
        if (share > 0.0F && metres > 0) player.getFoodData().addExhaustion(-0.1F * metres * 0.01F * share);
    }

    // ---------------------------------------------------------------------------------------------------- the cold
    /** What is left of the cold for somebody who does not stand alone: friends, villagers and animals warm each other. */
    public static float huddled(ServerPlayer player) {
        List<LivingEntity> near = player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(HUDDLE),
            e -> e != player && e.isAlive() && (e instanceof AgeableMob || e instanceof Player friend && !friend.isSpectator()));
        if (near.isEmpty()) return 1.0F;
        boolean known = Skills.has(player, WinterSkill.HUDDLE);
        for (LivingEntity one : near) known |= one instanceof Player friend && Skills.has(friend, WinterSkill.HUDDLE);
        return known ? 1.0F - WinterSkill.HUDDLE.worth / 100.0F * Math.min(HUDDLED, near.size()) : 1.0F;
    }

    private static final Map<Player, Long> EMBERS = new WeakHashMap<>();

    /** Whether somebody still carries the fire they stood at. Being at one lights it anew. */
    public static boolean ember(ServerPlayer player, boolean atFire) {
        int rank = Skills.rank(player, WinterSkill.LONG_EMBER);
        if (rank == 0) return false;
        long now = player.level().getGameTime();
        if (atFire) EMBERS.put(player, now + 20L * WinterSkill.LONG_EMBER.value(rank));
        return EMBERS.getOrDefault(player, Long.MIN_VALUE) > now;
    }

    // --------------------------------------------------------------------------------------------------- the hands
    /** Asked on both sides: the client draws the cracks. */
    private static void dig(PlayerEvent.BreakSpeed event) {
        float share = Skills.share(event.getEntity(), WinterSkill.QUICK_HANDS);
        if (share > 0.0F && (wintry(event.getState()) || event.getState().is(BlockTags.ORES))) event.setNewSpeed(event.getNewSpeed() * (1.0F + share));
    }

    private static void findStar(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof ServerPlayer player)) return;
        if (!event.getState().is(ModBlocks.AURORA_STAR_ORE.get()) && !event.getState().is(ModBlocks.DEEPSLATE_AURORA_STAR_ORE.get())) return;
        if (event.getLevel().getRandom().nextFloat() >= Skills.share(player, WinterSkill.STAR_FINDER)) return;
        for (ItemEntity drop : event.getDrops()) {
            if (!drop.getItem().is(ModItems.RAW_AURORA_STAR.get())) continue;
            ItemStack more = drop.getItem().copy();
            more.grow(1);
            drop.setItem(more);
            return;
        }
    }

    private static void eat(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !event.getItem().is(COMFORT_FOOD)) return;
        var food = event.getItem().get(DataComponents.FOOD);
        float more = food == null ? 0.0F : food.nutrition() * Skills.share(player, WinterSkill.SWEET_TOOTH);
        int whole = (int) (more + player.getRandom().nextFloat());      // a small lollipop is worth so little that only some of them give more
        if (whole > 0) player.getFoodData().eat(whole, 0.3F);
    }

    // ------------------------------------------------------------------------------------------------- the courage
    private static void strike(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || event.getEntity() == player) return;
        LivingEntity struck = event.getEntity();
        if (event.getSource().getDirectEntity() instanceof Snowball && struck instanceof Enemy) event.setAmount(event.getAmount() + WinterSkill.SNOWBALL_ARM.value(Skills.rank(player, WinterSkill.SNOWBALL_ARM)));
        if (struck.typeHolder().is(LEGION) || struck.typeHolder().is(ICY)) event.setAmount(event.getAmount() * (1.0F + Skills.share(player, WinterSkill.ICEBREAKER)));
    }

    /** A totem in the hand goes first. The void and the commands do not ask. */
    private static void candle(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        ServerLevel level = player.level();
        if (!Skills.has(player, WinterSkill.LAST_CANDLE) || level.getGameTime() < player.getData(Skills.CANDLE)) return;
        event.setCanceled(true);
        player.setData(Skills.CANDLE, level.getGameTime() + DAY);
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
        player.sendOverlayMessage(Component.translatable("skill.frostbound.last_candle.burned"));
        Advances.grant(List.of(player), "last_candle");
    }
}
