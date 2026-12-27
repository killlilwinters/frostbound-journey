package dev.frostbound.skill;

import dev.frostbound.Frostbound;
import dev.frostbound.entity.vehicle.Sled;
import dev.frostbound.keeper.BellRopeBlock;
import dev.frostbound.registry.ModSounds;
import dev.frostbound.tale.SleighBellBlock;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.InstrumentItem;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jspecify.annotations.Nullable;

/** The Trail: walking, riding, and knowing what waits ahead. */
public final class TrailSkills {
    private static final Identifier LEGS = Frostbound.id("snow_legs"), STEP = Frostbound.id("trail_breaker"), HARNESS = Frostbound.id("sleigh_driver");
    /** Somebody who leaves the snow keeps the pace for so many ticks: a bare patch is not felt. */
    private static final int PACE = 30;
    /** From 0.6 to a whole block. */
    private static final double WHOLE_STEP = 0.4;
    /** So long one has to hold still before one hears anything, in ticks. */
    private static final int LISTEN = 40;
    /** Animals nearer than this walk; the others come out of the snow close by. */
    private static final double WALKS = 16.0;
    private static final int BELL_REST = 100;
    /** Blocks a tick. A trot is enough, a walk is not. */
    private static final double RAM_SPEED = 0.3;
    private static final float RAM = 6.0F;

    private static final Map<Player, Trail> TRAILS = new WeakHashMap<>();

    private static final class Trail {
        int run = -1, still;
        long snow = Long.MIN_VALUE / 2, bell = Long.MIN_VALUE / 2;
        Vec3 at = Vec3.ZERO, mountAt = Vec3.ZERO;
        @Nullable Entity mount;
    }

    private TrailSkills() {}

    static void install(IEventBus bus) {
        bus.addListener(TrailSkills::tick);
        bus.addListener((PlayerInteractEvent.RightClickBlock event) -> {
            Block block = event.getLevel().getBlockState(event.getPos()).getBlock();
            if (event.getEntity() instanceof ServerPlayer player && (block instanceof BellBlock || block instanceof SleighBellBlock || block instanceof BellRopeBlock)) call(player);
        });
        bus.addListener((PlayerInteractEvent.RightClickItem event) -> {
            if (event.getEntity() instanceof ServerPlayer player && event.getItemStack().getItem() instanceof InstrumentItem && !player.getCooldowns().isOnCooldown(event.getItemStack())) call(player);
        });
    }

    private static Trail trail(Player player) { return TRAILS.computeIfAbsent(player, p -> new Trail()); }

    private static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        drive(player);
        if (player.tickCount % 5 != 0) return;
        walk(player);
        listen(player);
        if (player.tickCount % 20 == 0) secondWind(player);
        if (player.tickCount % 40 == 0 && saddled(player) && player.getVehicle() instanceof Animal animal && animal.getHealth() < animal.getMaxHealth()) {
            animal.heal(1.0F);
            player.level().sendParticles(ParticleTypes.HEART, animal.getX(), animal.getY(1.0), animal.getZ(), 1, 0.4, 0.2, 0.4, 0.0);
        }
    }

    // ------------------------------------------------------------------------------------------------------ on foot
    /** Pace and storm sight of the best guide in reach count for everybody near them, and their own for the guide. */
    static void walk(ServerPlayer player) {
        Trail trail = trail(player);
        long now = player.level().getGameTime();
        if (SkillEffects.onSnow(player)) trail.snow = now;
        boolean snow = now - trail.snow <= PACE, guided = false;
        float pace = Skills.share(player, WinterSkill.SNOW_LEGS);
        double reach = WinterSkill.TRAIL_BREAKER.worth;
        for (Player guide : player.level().players()) {
            if (guide == player || !guide.isAlive() || guide.isSpectator() || guide.distanceToSqr(player) > reach * reach || !Skills.has(guide, WinterSkill.TRAIL_BREAKER)) continue;
            pace = Math.max(pace, Skills.share(guide, WinterSkill.SNOW_LEGS));
            guided |= Skills.has(guide, WinterSkill.STORM_EYES);
        }
        SkillEffects.passing(player, Attributes.MOVEMENT_SPEED, LEGS, snow ? pace : 0.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        SkillEffects.passing(player, Attributes.STEP_HEIGHT, STEP, snow && Skills.has(player, WinterSkill.TRAIL_BREAKER) ? WHOLE_STEP : 0.0, AttributeModifier.Operation.ADD_VALUE);
        if (player.getData(Skills.GUIDED) != guided) player.setData(Skills.GUIDED, guided);
    }

    /** Vanilla has just taken 0.1 for every meter run, and counted the meters. A part of it is given back. */
    static void secondWind(ServerPlayer player) {
        Trail trail = trail(player);
        int run = player.getStats().getValue(Stats.CUSTOM.get(Stats.SPRINT_ONE_CM)), meters = trail.run < 0 ? 0 : run - trail.run;
        trail.run = run;
        float share = Skills.share(player, WinterSkill.SECOND_WIND);
        if (share > 0.0F && meters > 0) player.getFoodData().addExhaustion(-0.1F * meters * 0.01F * share);
    }

    /** Called every five ticks. */
    static void listen(ServerPlayer player) {
        Trail trail = trail(player);
        boolean still = player.isShiftKeyDown() && !player.isPassenger() && player.position().distanceToSqr(trail.at) < 1.0E-4 && Skills.has(player, WinterSkill.KEEN_EARS);
        trail.at = player.position();
        trail.still = still ? trail.still + 5 : 0;
        if (trail.still < LISTEN || trail.still % 20 != 0) return;
        double reach = WinterSkill.KEEN_EARS.worth;
        for (LivingEntity one : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(reach), e -> e instanceof Enemy && e.isAlive() && e.distanceToSqr(player) <= reach * reach))
            one.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, true, false, false));
    }

    // -------------------------------------------------------------------------------------------------- on an animal
    public static boolean saddled(Player player) { return player.getVehicle() instanceof Animal && Skills.has(player, WinterSkill.WARM_SADDLE); }

    /** Every tick: the animal in front runs faster for a sleigh driver, and what stands in the way is knocked aside. Sleds ask for their own pace. */
    static void drive(ServerPlayer player) {
        Trail trail = trail(player);
        Entity mount = player.getVehicle();
        if (mount != null && (mount.getControllingPassenger() != player || !Skills.has(player, WinterSkill.SLEIGH_DRIVER))) mount = null;
        if (mount != trail.mount) {
            if (trail.mount instanceof LivingEntity old) SkillEffects.passing(old, Attributes.MOVEMENT_SPEED, HARNESS, 0.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            trail.mount = mount;
            if (mount == null) return;
            trail.mountAt = mount.position();
            if (mount instanceof LivingEntity animal) SkillEffects.passing(animal, Attributes.MOVEMENT_SPEED, HARNESS, WinterSkill.SLEIGH_DRIVER.worth / 100.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        }
        if (mount == null) return;
        Vec3 way = mount.position().subtract(trail.mountAt).multiply(1, 0, 1);
        trail.mountAt = mount.position();
        if ((mount instanceof LivingEntity || mount instanceof Sled) && way.lengthSqr() >= RAM_SPEED * RAM_SPEED && way.lengthSqr() < 9.0) ram(player, mount, way.normalize());
    }

    static void ram(ServerPlayer player, Entity mount, Vec3 way) {
        ServerLevel level = player.level();
        for (LivingEntity foe : level.getEntitiesOfClass(LivingEntity.class, mount.getBoundingBox().inflate(0.4, 0.1, 0.4).expandTowards(way), e -> e instanceof Enemy && e.isAlive())) {
            var blow = level.damageSources().playerAttack(player);
            if (!foe.hurtServer(level, blow, RAM) || Tricks.grand(foe)) continue;
            // to the side it stands on, so that nobody pushes a monster along in front of the sled
            Vec3 off = foe.position().subtract(mount.position()).multiply(1, 0, 1);
            double side = way.x * off.z - way.z * off.x < 0 ? -1 : 1;
            foe.knockback(1.2, -way.x + way.z * side, -way.z - way.x * side, blow, RAM);
            level.sendParticles(SkillEffects.SNOW, foe.getX(), foe.getY(0.4), foe.getZ(), 10, 0.3, 0.3, 0.3, 0.1);
        }
    }

    /** Asked on the driver's own side, where sleds are moved: how much of the speed is lost in a tick, less for a sleigh driver. */
    public static float glide(Sled sled, float friction) {
        return sled.getControllingPassenger() instanceof Player driver && Skills.has(driver, WinterSkill.SLEIGH_DRIVER) ? 1.0F - (1.0F - friction) / (1.0F + WinterSkill.SLEIGH_DRIVER.worth / 100.0F) : friction;
    }

    // ------------------------------------------------------------------------------------------------- sleigh bells
    /** Every animal of theirs that stands free and within earshot comes. Returns how many. */
    static int call(ServerPlayer player) {
        ServerLevel level = player.level();
        Trail trail = trail(player);
        if (!Skills.has(player, WinterSkill.SLEIGH_BELLS) || level.getGameTime() - trail.bell < BELL_REST) return 0;
        trail.bell = level.getGameTime();
        int came = 0;
        for (Animal animal : level.getEntitiesOfClass(Animal.class, player.getBoundingBox().inflate(WinterSkill.SLEIGH_BELLS.worth), a -> comes(player, a))) {
            if (animal.distanceToSqr(player) <= WALKS * WALKS && animal.getNavigation().moveTo(player, 1.5)) { came++; continue; }
            Vec3 spot = spot(level, player, animal);
            if (spot == null) continue;
            animal.getNavigation().stop();
            animal.teleportTo(spot.x, spot.y, spot.z);
            level.sendParticles(ParticleTypes.SNOWFLAKE, spot.x, spot.y + 0.6, spot.z, 20, 0.5, 0.5, 0.5, 0.05);
            level.playSound(null, spot.x, spot.y, spot.z, ModSounds.SLEIGH_BELL.get(), SoundSource.NEUTRAL, 0.7F, 0.9F + level.getRandom().nextFloat() * 0.3F);
            animal.getNavigation().moveTo(player, 1.2);
            came++;
        }
        return came;
    }

    private static boolean comes(ServerPlayer player, Animal animal) {
        return animal.isAlive() && animal instanceof OwnableEntity owned && owned.getOwnerReference() != null && owned.getOwnerReference().getUUID().equals(player.getUUID())
            && !animal.isLeashed() && !animal.isPassenger() && !animal.isVehicle() && !(animal instanceof TamableAnimal pet && pet.isOrderedToSit());
    }

    private static @Nullable Vec3 spot(ServerLevel level, ServerPlayer player, Animal animal) {
        RandomSource random = level.getRandom();
        for (int attempt = 0; attempt < 24; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2, far = 3.0 + random.nextDouble() * 4.0;
            BlockPos at = BlockPos.containing(player.getX() + Math.cos(angle) * far, player.getY(), player.getZ() + Math.sin(angle) * far);
            for (int up = 2; up >= -3; up--) {
                BlockPos pos = at.above(up);
                Vec3 feet = Vec3.atBottomCenterOf(pos);
                if (level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP) && level.getFluidState(pos).isEmpty()
                    && level.noCollision(animal, animal.getDimensions(animal.getPose()).makeBoundingBox(feet))) return feet;
            }
        }
        return null;
    }
}
