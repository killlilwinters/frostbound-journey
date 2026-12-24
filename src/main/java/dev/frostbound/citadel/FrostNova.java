package dev.frostbound.citadel;

import dev.frostbound.effect.ChilledEffect;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The Radial Ice Nova: a knee-high ring of ice that runs outward over the floor. Jump over it or take it on a shield. */
public class FrostNova extends Entity {
    static final int LIFE = 42;
    private static final double SPEED = 0.55, KNEE = 0.75, THICK = 0.8;
    private static final float DAMAGE = 12.0F;

    private @Nullable LivingEntity owner;
    private float damage = DAMAGE;
    private final Set<UUID> struck = new HashSet<>();

    public FrostNova(EntityType<? extends FrostNova> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    static void spread(ServerLevel level, LivingEntity king) {
        spread(level, king, DAMAGE);
    }

    public static void spread(ServerLevel level, LivingEntity king, float damage) {
        FrostNova nova = new FrostNova(CitadelModule.FROST_NOVA.get(), level);
        nova.owner = king;
        nova.damage = damage;
        nova.snapTo(king.getX(), king.getY(), king.getZ(), 0.0F, 0.0F);
        level.addFreshEntity(nova);
    }

    /** How far the ring has run, on either side. */
    public double radius(float partialTick) {
        return 1.2 + (tickCount + partialTick) * SPEED;
    }

    /** One while it runs, sinking to nothing over its last half second. */
    public float strength(float partialTick) {
        return Math.clamp((LIFE - tickCount - partialTick) / 10.0F, 0.0F, 1.0F);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (tickCount > LIFE) { discard(); return; }
        double r = radius(0.0F);
        int points = (int) (r * 3);
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * (i + level.getRandom().nextDouble()) / points;
            level.sendParticles(ParticleTypes.SNOWFLAKE, getX() + Math.cos(a) * r, getY() + 0.3, getZ() + Math.sin(a) * r, 1, 0.1, 0.15, 0.1, 0.02);
        }
        if (owner == null) return;
        AABB reach = new AABB(position(), position()).inflate(r + 2.0, 3.0, r + 2.0);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, reach)) {
            if (victim == owner || spares(victim) || struck.contains(victim.getUUID())) continue;
            Vec3 to = victim.position().subtract(position());
            double lift = to.y;
            if (Math.abs(to.horizontalDistance() - r) > THICK || lift > KNEE || lift < -1.5) continue;
            struck.add(victim.getUUID());
            DamageSource source = damageSources().mobAttack(owner);
            if (victim.hurtServer(level, source, damage)) {
                victim.knockback(0.9, getX() - victim.getX(), getZ() - victim.getZ(), source, damage);
                ChilledEffect.apply(victim, 8, 2, owner);
            }
        }
    }

    /** In a player's hands the ring only means the enemy; friends, cattle and pets may stand in it. */
    private boolean spares(LivingEntity victim) {
        return owner.isAlliedTo(victim) || !owner.canAttack(victim) || owner instanceof Player && !(victim instanceof Enemy);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder entityData) {}
    @Override protected void readAdditionalSaveData(ValueInput input) { tickCount = LIFE; }
    @Override protected void addAdditionalSaveData(ValueOutput output) {}
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float damage) { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 96 * 96; }
}
