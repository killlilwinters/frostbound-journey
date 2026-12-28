package dev.frostbound.wild.geyser;

import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.WildMonster;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * It grew rock candy on strings: one hangs a seed in warm sugar water and waits. It was standing in the water when the warmth went out. Since then it has been growing, and it still sows.
 *
 * <p>Whomever it hits has rock candy on their back afterward ({@link Crust}). It whirls its string and throws the seeds as well: a wedge in front of it, for everybody who stands in it. Whoever bursts beside it takes most of what it has
 * grown with them.
 */
public class Encruster extends WildMonster {
    static final Act WIND = Act.still("seed.wind", 26), CAST = Act.still("seed.cast", 20), SWING = Act.moving("attack.swing", 18), CRACKED = Act.still("misc.cracked", 50);
    /** Tick of {@link #WIND} from which on it no longer turns, and tick of {@link #CAST} in which they begin to fly, and in which the last of them are down. */
    static final int SETTLED = 12, FLY = 4, DOWN = FLY + 3;
    static final double REACH = 7, WEDGE = 50;
    private static final double SEEDS = 0.67;

    public Encruster(EntityType<? extends Encruster> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 32).add(Attributes.ARMOR, 4).add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.KNOCKBACK_RESISTANCE, 0.4)
            .add(Attributes.STEP_HEIGHT, 1);
    }

    @Override protected Act[] repertoire() { return new Act[] {WIND, CAST, SWING, CRACKED}; }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.05, true) {
            @Override
            protected void checkAndPerformAttack(LivingEntity target) {
                if (!canPerformAttack(target) || acts().busy()) return;
                resetAttackCooldown();
                acts().start(SWING);
            }
        });
    }

    @Override
    protected boolean ready(LivingEntity target) {
        double far = distanceToSqr(target);
        return far > 6 && far < 42 && Math.abs(target.getY() - getY()) < 2.5 && hasLineOfSight(target);
    }

    @Override
    public boolean perform(ServerLevel level) {
        if (getTarget() == null || !onGround()) return false;
        face(getTarget().position());
        acts().start(WIND);
        return true;
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        LivingEntity target = getTarget();
        if (act == WIND) {
            if (gone < SETTLED && target != null && target.isAlive()) face(target.position());
            if (gone % 6 == 1) playSound(GeyserLife.WIND.get(), 0.9F, 0.8F + gone * 0.02F);
            if (gone % 4 == 0) wedge(level);
        } else if (act == CAST && gone >= FLY && gone <= DOWN) {                                                        // they need a moment to get there: a fourth of the way in every tick
            if (gone == FLY) playSound(GeyserLife.CAST.get(), 1.2F, 1);
            double from = REACH * (gone - FLY) / 4, to = REACH * (gone - FLY + 1) / 4;
            seeds(level, from, to);
            for (LivingEntity one : Blows.before(this, REACH, WEDGE)) {
                double far = one.position().subtract(position()).horizontalDistance();
                if (far > to && gone < DOWN || far <= from && gone > FLY || !hasLineOfSight(one) || Crust.inWarmWater(one)) continue;                                  // sugar in warm water is only sweet water
                Blows.strike(level, this, one, SEEDS, position(), 0);
                Crust.grow(level, one, 2);
            }
        } else if (act == SWING && gone == 8) {
            for (LivingEntity one : Blows.before(this, 2.7, 90)) if (hasLineOfSight(one) && Blows.strike(level, this, one, 1, position(), 0.4)) Crust.grow(level, one, 1);
        } else if (act == CRACKED && (gone == 1 || gone == 5 || gone == 10)) {                                         // it goes in three places, one after the other
            playSound(GeyserLife.OFF.get(), 1, 0.9F - gone * 0.03F);
            Vec3 hump = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(-0.35)).add(0, 1.7 - gone * 0.05, 0);
            for (String tone : new String[] {"mint", "white"})
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, SweetBlocks.ROCK_CANDY.get(tone).get().defaultBlockState()), hump.x, hump.y, hump.z, 14, 0.25, 0.25, 0.25, 0.15);
        }
    }

    @Override public void onActEnd(ServerLevel level, Act act) { if (act == WIND) acts().start(CAST); }

    /** The edges of where they will fall. */
    private void wedge(ServerLevel level) {
        for (int k = -2; k <= 2; k++) {
            Vec3 way = Vec3.directionFromRotation(0, yBodyRot + (float) (k * WEDGE / 4));
            if (Math.abs(k) == 2) Blows.line(level, position().add(way).add(0, 0.15, 0), position().add(way.scale(REACH)).add(0, 0.15, 0), ParticleTypes.SNOWFLAKE, 0.5);
            else level.sendParticles(ParticleTypes.SNOWFLAKE, getX() + way.x * REACH, getY() + 0.15, getZ() + way.z * REACH, 2, 0.3, 0.02, 0.3, 0);
        }
    }

    private void seeds(ServerLevel level, double from, double to) {
        BlockParticleOption mint = new BlockParticleOption(ParticleTypes.BLOCK, SweetBlocks.ROCK_CANDY.get("mint").get().defaultBlockState()), white = new BlockParticleOption(ParticleTypes.BLOCK, SweetBlocks.ROCK_CANDY.get("white").get().defaultBlockState());
        for (double far = Math.max(1, from); far < to; far += 0.6) for (int k = -2; k <= 2; k++) {
            Vec3 at = position().add(Vec3.directionFromRotation(0, yBodyRot + (float) (k * WEDGE / 5)).scale(far)).add(0, 1.1 - far * 0.09, 0);
            level.sendParticles((k & 1) == 0 ? mint : white, at.x, at.y, at.z, 2, 0.15, 0.15, 0.15, 0.05);
        }
    }

    /** Somebody has burst beside it. That goes through everything it has grown. */
    void cracked(ServerLevel level, LivingEntity by, float much) {
        hurtServer(level, level.damageSources().indirectMagic(by, by), much);
        if (isAlive()) acts().start(CRACKED);
    }

    private void face(Vec3 to) {
        float yaw = (float) (Mth.atan2(to.z - getZ(), to.x - getX()) * Mth.RAD_TO_DEG) - 90;
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(GeyserLife.STEP.get(), 0.4F, 0.9F); }
}
