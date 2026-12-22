package dev.frostbound.entity.ai;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Area blows shared by the big melee fighters (brute, warden, nutcracker): a sweeping arc and a ground slam. */
public final class HeavyAttacks {
    private HeavyAttacks() {}

    /** The target and everyone on the target's side near the mob. Sheep, pets and allies are never caught in the blow. */
    private static List<LivingEntity> victims(Mob mob, double reach) {
        return mob.level().getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(reach, 1.5, reach),
            e -> e != mob && e.isAlive() && !e.isAlliedTo(mob) && mob.canAttack(e) && (e == mob.getTarget() || opposes(mob, e)));
    }

    private static boolean opposes(Mob mob, LivingEntity other) {
        return mob instanceof Enemy ? other instanceof Player : other instanceof Enemy;
    }

    /** Hit everyone in front of the mob within {@code reach} blocks of its edge and {@code arc} degrees. */
    public static int sweep(ServerLevel level, Mob mob, double reach, float arc, float damage, double knockback, Consumer<LivingEntity> onHit) {
        DamageSource source = level.damageSources().mobAttack(mob);
        Vec3 facing = Vec3.directionFromRotation(0.0F, mob.yBodyRot);
        double limit = Math.cos(Math.toRadians(arc / 2.0F));
        int hits = 0;
        for (LivingEntity victim : victims(mob, reach)) {
            Vec3 to = victim.position().subtract(mob.position()).multiply(1, 0, 1);
            double gap = to.length() - (mob.getBbWidth() + victim.getBbWidth()) / 2.0;
            if (gap > reach || to.lengthSqr() > 0.01 && to.normalize().dot(facing) < limit) continue;
            if (victim.hurtServer(level, source, damage)) {
                victim.knockback(knockback, mob.getX() - victim.getX(), mob.getZ() - victim.getZ(), source, damage);
                onHit.accept(victim);
                hits++;
            }
        }
        return hits;
    }

    /** Break shields, then hit and launch everyone standing within {@code radius} of the impact. */
    public static int slam(ServerLevel level, Mob mob, Vec3 impact, double radius, float damage, double launch, float shieldSeconds,
                           Consumer<LivingEntity> onHit) {
        DamageSource source = level.damageSources().mobAttack(mob);
        int hits = 0;
        for (LivingEntity victim : victims(mob, radius + 3.0)) {
            double dist = victim.position().subtract(impact).horizontalDistance() - victim.getBbWidth() / 2.0;
            if (dist > radius || Math.abs(victim.getY() - impact.y) > 2.5) continue;
            disableShield(level, victim, shieldSeconds);
            float falloff = 1.0F - 0.5F * (float) Math.clamp(dist / radius, 0.0, 1.0);
            if (victim.hurtServer(level, source, damage * falloff)) {
                victim.knockback(0.9 * falloff, impact.x - victim.getX(), impact.z - victim.getZ(), source, damage);
                victim.addDeltaMovement(new Vec3(0.0, launch * falloff, 0.0));
                victim.needsSync = true;
                onHit.accept(victim);
                hits++;
            }
        }
        crackGround(level, impact, radius);
        return hits;
    }

    /** Knock a raised shield aside for a while. */
    public static void disableShield(ServerLevel level, LivingEntity victim, float seconds) {
        ItemStack shield = victim.getItemBlockingWith();
        if (shield == null || seconds <= 0.0F) return;
        BlocksAttacks blocks = shield.get(DataComponents.BLOCKS_ATTACKS);
        if (blocks != null) blocks.disable(level, victim, seconds, shield);
    }

    /** Rings of flying ground debris and snow. */
    public static void crackGround(ServerLevel level, Vec3 centre, double radius) {
        for (int ring = 1; ring <= Mth.ceil(radius); ring++) {
            int points = 8 * ring;
            for (int i = 0; i < points; i++) {
                double a = Math.PI * 2 * i / points;
                double x = centre.x + Math.cos(a) * ring;
                double z = centre.z + Math.sin(a) * ring;
                BlockState state = level.getBlockState(BlockPos.containing(x, centre.y - 0.2, z));
                if (state.isAir()) continue;
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), x, centre.y + 0.1, z, 3, 0.2, 0.1, 0.2, 0.15);
            }
        }
        level.sendParticles(ParticleTypes.SNOWFLAKE, centre.x, centre.y + 0.3, centre.z, 40, radius / 2, 0.2, radius / 2, 0.08);
        level.sendParticles(ParticleTypes.POOF, centre.x, centre.y + 0.2, centre.z, 14, radius / 3, 0.1, radius / 3, 0.05);
    }

    /** The point a two-handed slam lands on, {@code ahead} blocks in front of the mob. */
    public static Vec3 inFrontOf(Mob mob, double ahead) {
        return mob.position().add(Vec3.directionFromRotation(0.0F, mob.yBodyRot).scale(ahead));
    }
}
