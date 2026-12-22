package dev.frostbound.citadel;

import dev.frostbound.entity.MobTags;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A small star from the Scepter of the Solstice. It flies in an arc, leans toward monsters and bursts in aurora light. */
public class SolsticeStar extends ThrowableItemProjectile {
    private static final float DAMAGE = 9.0F;
    private static final double BURST = 2.2, SIGHT = 9.0;

    public SolsticeStar(EntityType<? extends SolsticeStar> type, Level level) {
        super(type, level);
    }

    public SolsticeStar(Level level, LivingEntity owner) {
        super(CitadelModule.SOLSTICE_STAR.get(), owner, level, new ItemStack(CitadelModule.STAR.get()));
    }

    @Override protected double getDefaultGravity() { return 0.035; }
    @Override protected Item getDefaultItem() { return CitadelModule.STAR.get(); }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && !(getOwner() != null && getOwner().isAlliedTo(target)) && !(target instanceof WorkshopFolk);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            level().addParticle(Liberation.aurora(getRandom()), getX(), getY() + 0.1, getZ(), 0.0, 0.0, 0.0);
            if (tickCount % 2 == 0) level().addParticle(ParticleTypes.END_ROD, getX(), getY() + 0.1, getZ(), 0.0, 0.0, 0.0);
            return;
        }
        if (tickCount > 100) discard();
        if (tickCount < 3 || tickCount % 2 != 0) return;
        Vec3 way = getDeltaMovement();
        LivingEntity prey = null;
        double best = SIGHT * SIGHT;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SIGHT), e -> e instanceof Enemy && e.isAlive() && canHitEntity(e))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(position());
            if (to.lengthSqr() < best && to.normalize().dot(way.normalize()) > 0.6) { best = to.lengthSqr(); prey = e; }
        }
        if (prey == null) return;
        Vec3 to = prey.getBoundingBox().getCenter().subtract(position()).normalize();
        setDeltaMovement(way.normalize().scale(0.75).add(to.scale(0.25)).normalize().scale(way.length()));
        needsSync = true;
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel level)) return;
        DamageSource source = damageSources().thrown(this, getOwner());
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(BURST), this::canHitEntity)) {
            if (victim == getOwner() || victim.distanceTo(this) > BURST + victim.getBbWidth()) continue;
            victim.hurtServer(level, source, victim.is(MobTags.FROST_LEGION) ? DAMAGE * 1.5F : DAMAGE);
        }
        for (int i = 0; i < 26; i++) level.sendParticles(Liberation.aurora(getRandom()), getX(), getY() + 0.1, getZ(), 1, 0.8, 0.8, 0.8, 0.0);
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY(), getZ(), 14, 0.1, 0.1, 0.1, 0.12);
        playSound(CitadelSounds.STAR_BURST.get(), 1.0F, 0.9F + getRandom().nextFloat() * 0.3F);
        discard();
    }
}
