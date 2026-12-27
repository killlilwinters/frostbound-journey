package dev.frostbound.entity.projectile;

import dev.frostbound.entity.ModEntities;
import java.util.function.BiConsumer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableBallProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A hard-packed snowball: goblins throw it for knockback, festive snow golems for real damage and a moment's slowness. */
public class PackedSnowball extends ThrowableBallProjectile {
    private float damage = 2.0F;
    private float knockback = 0.4F;
    private int slowTicks = 40;
    /** Whoever threw it for fun wants to know where it went, and settles the rest. Such a snowball does no harm of its own. */
    private @Nullable BiConsumer<PackedSnowball, HitResult> landed;

    public PackedSnowball(EntityType<? extends PackedSnowball> type, Level level) {
        super(type, level);
    }

    public PackedSnowball(Level level, LivingEntity owner, ItemStack look) {
        super(ModEntities.PACKED_SNOWBALL.get(), owner, level, look);
    }

    public PackedSnowball strength(float damage, float knockback, int slowTicks) {
        this.damage = damage;
        this.knockback = knockback;
        this.slowTicks = slowTicks;
        return this;
    }

    public PackedSnowball prank(BiConsumer<PackedSnowball, HitResult> landed) {
        this.landed = landed;
        return strength(0, 0, 0);
    }

    /** The game gives a thrown thing more room to hit with every tick. One that stopped a hair's breadth before somebody is inside that room the next time, and would fly right through them. */
    @Override
    public void tick() {
        if (landed != null && !level().isClientSide()) {
            float margin = ProjectileUtil.computeMargin(this);
            for (Player near : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(1.0), p -> canHitEntity(p) && p.getBoundingBox().inflate(margin).contains(position()))) {
                hitTargetOrDeflectSelf(new EntityHitResult(near, position()));
                return;
            }
        }
        super.tick();
    }

    @Override
    protected void onHit(HitResult hit) {
        if (landed != null) landed.accept(this, hit);
        super.onHit(hit);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (!(level() instanceof ServerLevel level) || !(hit.getEntity() instanceof LivingEntity victim) || damage <= 0) return;
        // Friendly snowballs pass their mark without hurting it: a golem never wounds a player or a villager.
        if (getOwner() instanceof LivingEntity thrower && !(thrower instanceof Enemy) && !(victim instanceof Enemy)) return;
        DamageSource source = damageSources().thrown(this, getOwner());
        if (victim.hurtServer(level, source, damage) || victim.isBlocking()) {
            Vec3 push = getDeltaMovement();
            victim.knockback(knockback, -push.x, -push.z, source, damage);
            if (slowTicks > 0) victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, slowTicks, 0), getOwner());
        }
    }

    @Override
    protected int getDamage(EntityHitResult hit) {
        return Math.round(damage);
    }

    @Override
    protected ParticleOptions getParticle() {
        return new ItemParticleOption(ParticleTypes.ITEM, Items.SNOWBALL);
    }

    @Override
    protected SoundEvent getHitSound() {
        return SoundEvents.SNOW.breakSound().orElseThrow().value();
    }

    @Override
    protected Item getDefaultItem() {
        return Items.SNOWBALL;
    }
}
