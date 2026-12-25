package dev.frostbound.raid;

import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.entity.ai.HeavyAttacks;
import dev.frostbound.entity.mob.LegionMob;
import dev.frostbound.effect.ChilledEffect;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import org.jspecify.annotations.Nullable;

/**
 * One arm of it has turned into a glacier. It breaks pieces off that arm and throws them: at whoever it sees, and, when it sees nobody, at the houses. A lump breaks the one block it hits, if that is wood,
 * a fence, a pane or a lamp. Standing right before a wall it uses the arm itself.
 */
public class Lobber extends LegionMob {
    private static final int WINDUP = 17, LENGTH = 30;
    /** What pulls a lump down in every tick, and how much of its speed the air leaves it. */
    static final double GRAVITY = 0.05, DRAG = 0.99;

    public Lobber(EntityType<? extends Lobber> type, Level level) {
        super(type, level);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 34.0)
            .add(Attributes.MOVEMENT_SPEED, 0.22)
            .add(Attributes.ARMOR, 4.0)
            .add(Attributes.ATTACK_DAMAGE, 7.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
            .add(Attributes.FOLLOW_RANGE, 34.0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new LobGoal());
        goalSelector.addGoal(4, new SiegeGoal());
    }

    // ------------------------------------------------------------------------------------------------------ the throw
    /** Sends a lump on its way so that it comes down on {@code aim}, however far that is. */
    void lob(ServerLevel level, Vec3 aim, double astray) {
        LobbedIce lump = new LobbedIce(level, this);
        Vec3 from = position().add(0, 2.3, 0);
        lump.setPos(from.x, from.y, from.z);
        Vec3 to = aim.subtract(from);
        double flat = to.horizontalDistance();
        int ticks = flight(flat);
        double reach = 0, fall = 0, pace = 1, down = 0;
        for (int k = 0; k < ticks; k++) {                                                                       // the way a thrown thing goes, once for speed one and once for none at all
            reach += pace;
            fall += down;
            pace *= DRAG;
            down = down * DRAG - GRAVITY;
        }
        RandomSource r = getRandom();
        lump.setDeltaMovement((to.x + r.nextGaussian() * astray) / reach, (to.y - fall) / reach, (to.z + r.nextGaussian() * astray) / reach);
        level.addFreshEntity(lump);
        playSound(MobSounds.HEAVY_SWING.get(), 1.1F, 0.8F + r.nextFloat() * 0.15F);
    }

    static int flight(double flat) { return Math.clamp((int) (flat / 0.72), 14, 42); }

    /** Something breakable in the direction of the village that can be seen from here. */
    private @Nullable Vec3 wall(BlockPos village) {
        Vec3 eye = getEyePosition(), to = Vec3.atCenterOf(village).subtract(eye);
        double yaw = Math.atan2(to.z, to.x);
        for (int k = 0; k < 14; k++) {
            double a = yaw + (getRandom().nextDouble() - 0.5) * 1.9, up = getRandom().nextDouble() * 0.45 - 0.08;
            BlockHitResult hit = level().clip(new ClipContext(eye, eye.add(Math.cos(a) * 26, up * 26, Math.sin(a) * 26), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (hit.getType() == HitResult.Type.BLOCK && hit.getLocation().distanceToSqr(eye) > 36 && level().getBlockState(hit.getBlockPos()).is(RaidModule.FRAGILE)) return hit.getLocation();
        }
        return null;
    }

    /** Whatever breakable stands right in its way: that is too near for a throw. */
    private @Nullable BlockPos ahead(BlockPos village) {
        Vec3 to = Vec3.atCenterOf(village).subtract(position()).multiply(1, 0, 1).normalize();
        for (double far = 0.9; far < 2.2; far += 0.6) for (int up = 1; up >= 0; up--) {
            BlockPos at = BlockPos.containing(getX() + to.x * far, getY() + up + 0.1, getZ() + to.z * far);
            var state = level().getBlockState(at);
            if (state.is(RaidModule.FRAGILE) && !state.getCollisionShape(level(), at).isEmpty()) return at;
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------------------ at somebody
    private class LobGoal extends Goal {
        private int timer = -1, club = -1, readyAt, repath;

        LobGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(target);
        }

        @Override
        public boolean canContinueToUse() { return timer >= 0 || club >= 0 || canUse(); }

        @Override
        public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void stop() {
            timer = club = -1;
            getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (!(level() instanceof ServerLevel level)) return;
            if (target != null) getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (timer >= 0) {
                if (++timer == WINDUP && target != null) {
                    Vec3 lead = target.getDeltaMovement().multiply(1, 0, 1).scale(flight(distanceTo(target)) * 0.5);
                    if (lead.length() > 5) lead = lead.normalize().scale(5);
                    lob(level, target.position().add(lead).add(0, target.getBbHeight() * 0.4, 0), 0.6 + distanceTo(target) * 0.03);
                }
                if (timer >= LENGTH) timer = -1;
                return;
            }
            if (club >= 0) {
                if (++club == 9) {
                    playSound(MobSounds.HEAVY_SWING.get(), 1.0F, 1.0F);
                    HeavyAttacks.sweep(level, Lobber.this, 2.0, 130.0F, 7.0F, 1.3, v -> ChilledEffect.apply(v, 4, 0, Lobber.this));
                }
                if (club >= 18) club = -1;
                return;
            }
            if (target == null) return;
            double far = distanceTo(target);
            boolean sees = getSensing().hasLineOfSight(target);
            if (far < 2.6 && sees) {
                club = 0;
                getNavigation().stop();
                triggerAnim("action", "club");
                return;
            }
            if (sees && far > 4 && far < 27 && tickCount >= readyAt) {
                timer = 0;
                readyAt = tickCount + (level.getDifficulty() == Difficulty.HARD ? 65 : 85);
                getNavigation().stop();
                triggerAnim("action", "lob");
                return;
            }
            if (--repath > 0) return;
            repath = 8;
            if (far > 19 || !sees) getNavigation().moveTo(target, 1.0);
            else if (far < 7) getNavigation().moveTo(getX() * 2 - target.getX(), getY(), getZ() * 2 - target.getZ(), 1.1);
            else getNavigation().stop();
        }
    }

    // ------------------------------------------------------------------------------------------------------ at a house
    private class SiegeGoal extends Goal {
        private @Nullable Vec3 aim;
        private @Nullable BlockPos door;
        private int timer, readyAt;

        SiegeGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override
        public boolean canUse() {
            BlockPos village = orders();
            if (village == null || getTarget() != null || tickCount < readyAt || getRandom().nextInt(reducedTickDelay(30)) != 0 || !(level() instanceof ServerLevel level)
                || !EventHooks.canEntityGrief(level, Lobber.this)) return false;
            door = ahead(village);
            aim = door == null ? wall(village) : Vec3.atCenterOf(door);
            return aim != null;
        }

        @Override
        public boolean canContinueToUse() { return timer < (door == null ? LENGTH : 18); }

        @Override
        public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void start() {
            timer = 0;
            readyAt = tickCount + (door == null ? 130 : 50);
            getNavigation().stop();
            triggerAnim("action", door == null ? "lob" : "club");
        }

        @Override
        public void tick() {
            if (aim != null) getLookControl().setLookAt(aim.x, aim.y, aim.z, 40.0F, 40.0F);
            if (!(level() instanceof ServerLevel level) || aim == null) return;
            timer++;
            if (door == null) {
                if (timer == WINDUP) lob(level, aim, 0.35);
            } else if (timer == 9) {
                playSound(MobSounds.HEAVY_SWING.get(), 1.0F, 1.0F);
                if (level.getBlockState(door).is(RaidModule.FRAGILE)) level.destroyBlock(door, true, Lobber.this);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------------ looks
    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide() && getRandom().nextInt(6) == 0) {                                                // the arm smokes with cold
            double a = Math.toRadians(yBodyRot) , x = getX() - Math.cos(a) * 0.65, z = getZ() - Math.sin(a) * 0.65;
            level().addParticle(ParticleTypes.SNOWFLAKE, x, getY() + 0.3 + getRandom().nextDouble(), z, 0, -0.02, 0);
        }
    }

    @Override
    protected void playStepSound(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) { playSound(SoundEvents.ZOMBIE_STEP, 0.25F, 0.6F); }

    @Override
    public boolean armsBusy() { return true; }

    @Override
    protected void addActions(AnimationController<LegionMob> action) {
        action.triggerableAnim("lob", RawAnimation.begin().thenPlay("attack.lob").thenPlay("misc.regrow")).triggerableAnim("club", once("attack.club"));
    }
}
