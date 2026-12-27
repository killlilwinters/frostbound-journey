package dev.frostbound.entity.mob;

import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import dev.frostbound.entity.projectile.PackedSnowball;
import dev.frostbound.prank.PrankGoal;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Snowball Goblin: a cackling imp in a stolen red hat. It pelts players with packed snowballs, grabs items off the
 * ground and runs for it. Whatever it stole goes in the sack, and drops when you catch it. Now and then it would
 * rather have a laugh than a fight; how that goes is written in {@link PrankGoal}.
 */
public class SnowballGoblin extends LegionMob implements RangedAttackMob {
    /** What it is doing in a prank, for whoever has to draw it. */
    public enum Act {
        NONE(null), SNEAK("sneak"), PEEK("peek"), SCOOP("scoop"), THROW("throw"), LAUGH("laugh"), RUN("run"), STARTLED("startled");

        private final @Nullable RawAnimation pose;

        Act(@Nullable String name) {
            boolean goesOn = name != null && (name.equals("sneak") || name.equals("peek") || name.equals("run"));
            pose = name == null ? null : goesOn ? looping("prank." + name) : RawAnimation.begin().thenPlayAndHold("prank." + name);
        }

        /** It takes care that nobody hears it. */
        boolean quiet() { return this == SNEAK || this == PEEK || this == SCOOP || this == THROW; }
    }

    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(SnowballGoblin.class, EntityDataSerializers.INT);
    /** After a prank it has had its fun: for so long it thinks of no other, and for so long it does not go for whoever it was played on. */
    private static final int RESTS = 12000, TRUCE = 2400;

    /** Set in {@link #registerGoals}, which runs before anything written here would. */
    private PrankGoal prank;
    private boolean visiting;
    private long nextPrank, truceUntil;
    private @Nullable UUID truce;

    public SnowballGoblin(EntityType<? extends SnowballGoblin> type, Level level) {
        super(type, level);
        xpReward = 3;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 12.0)
            .add(Attributes.MOVEMENT_SPEED, 0.33)
            .add(Attributes.ATTACK_DAMAGE, 1.0)
            .add(Attributes.FOLLOW_RANGE, 22.0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        prank = new PrankGoal(this);
        goalSelector.addGoal(0, prank);
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class, me -> hasLoot(), 18.0F, 1.1, 1.35, p -> !p.isSpectator()));
        goalSelector.addGoal(2, new StealGoal());
        goalSelector.addGoal(3, new RangedAttackGoal(this, 1.1, () -> 22, () -> 38, 11.0F));
    }

    @Override
    protected double rallyRadius() {
        return 10.0;
    }

    // ---------------------------------------------------------------------------------------------------------- pranks
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(ACT, 0);
    }

    public Act act() { return Act.values()[Math.floorMod(entityData.get(ACT), Act.values().length)]; }

    public void act(Act what) { entityData.set(ACT, what.ordinal()); }

    public boolean pranking() { return act() != Act.NONE; }

    /** Whether it has nothing better to do than a prank. Foremen never have time, and neither has anybody with orders, a home or a sack full of loot. */
    public boolean idle(boolean asked) {
        return getClass() == SnowballGoblin.class && isAlive() && !pranking() && getTarget() == null && !hasLoot() && orders() == null && !hasHome() && !isLeashed() && !isPassenger()
            && !isNoAi() && (asked || !isPersistenceRequired() && level().getGameTime() >= nextPrank);
    }

    /** Off it goes. {@code visiting}: it came for this alone, and is not there any more when the world is loaded again. */
    public boolean prank(ServerPlayer mark, boolean visiting, boolean asked) {
        if (!prank.begin(mark, visiting, asked)) return false;
        this.visiting = visiting;
        return true;
    }

    /** It has had its laugh. */
    public void rest(@Nullable ServerPlayer mark) {
        visiting = false;
        nextPrank = level().getGameTime() + RESTS;
        truce = mark == null ? null : mark.getUUID();
        truceUntil = level().getGameTime() + TRUCE;
    }

    @Override
    public boolean shouldBeSaved() { return !visiting && super.shouldBeSaved(); }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putLong("NextPrank", nextPrank);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        nextPrank = input.getLongOr("NextPrank", 0L);
    }

    @Override
    protected boolean notices(LivingEntity target) {
        return !pranking() && !(target.getUUID().equals(truce) && level().getGameTime() < truceUntil) && super.notices(target);
    }

    /** In the middle of a prank it does not let itself be called to arms. */
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target == null || !pranking()) super.setTarget(target);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt) prank.disturb(source.getEntity());
        return hurt;
    }

    /** Whoever gets close enough may take it by the collar. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!pranking()) return super.mobInteract(player, hand);
        if (hand == InteractionHand.MAIN_HAND && !level().isClientSide()) prank.disturb(player);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected RawAnimation loop() {
        RawAnimation pose = act().pose;
        return pose == null ? super.loop() : pose;
    }

    @Override
    public boolean armsBusy() { return pranking() || super.armsBusy(); }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (!act().quiet()) super.playStepSound(pos, state);
    }

    // -------------------------------------------------------------------------------------------------------- thieving
    /** Whether it runs off with what lies about. */
    protected boolean thieves() {
        return true;
    }

    public boolean hasLoot() {
        return !getItemBySlot(EquipmentSlot.OFFHAND).isEmpty();
    }

    private void steal(ServerLevel level, ItemEntity item) {
        ItemStack stack = item.getItem().copy();
        take(item, stack.getCount());
        item.discard();
        setItemSlot(EquipmentSlot.OFFHAND, stack);
        setGuaranteedDrop(EquipmentSlot.OFFHAND);
        setPersistenceRequired(); // never despawn with somebody's diamonds
        setTarget(null);
        triggerAnim("action", "cackle");
        playSound(SoundEvents.ITEM_PICKUP, 0.6F, 1.6F);
        playAmbientSound();
        level.sendParticles(ParticleTypes.POOF, getX(), getY(0.5), getZ(), 6, 0.2, 0.2, 0.2, 0.02);
    }

    // ------------------------------------------------------------------------------------------------------- snowballs
    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        if (!(level() instanceof ServerLevel level) || hasLoot()) return;
        triggerAnim("action", "throw");
        pelt(level, target, 7.0F);
    }

    protected final void pelt(ServerLevel level, LivingEntity target, float spread) {
        PackedSnowball ball = new PackedSnowball(level, this, new ItemStack(Items.SNOWBALL)).strength(1.0F, 1.1F, 0);
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        double arc = Math.sqrt(dx * dx + dz * dz) * 0.2;
        Projectile.spawnProjectileUsingShoot(ball, level, ItemStack.EMPTY, dx, target.getEyeY() - 0.6 - ball.getY() + arc, dz, 1.5F, spread);
        playSound(SoundEvents.SNOW_GOLEM_SHOOT, 0.9F, 1.3F + getRandom().nextFloat() * 0.4F);
    }

    @Override
    public void playAmbientSound() {
        if (pranking()) return;                                                                 // the prank has its own noises
        super.playAmbientSound();
        if (!level().isClientSide() && getRandom().nextInt(3) == 0) triggerAnim("action", "cackle");
    }

    @Override
    protected void addActions(AnimationController<LegionMob> action) {
        action.triggerableAnim("throw", once("attack.throw")).triggerableAnim("cackle", once("misc.cackle"));
    }

    /** Scurry to the nearest dropped item and pocket it. */
    private class StealGoal extends Goal {
        private @Nullable ItemEntity prize;
        private int giveUp;

        StealGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!thieves() || hasLoot() || getRandom().nextInt(reducedTickDelay(10)) != 0) return false;
            prize = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(12.0, 4.0, 12.0),
                    i -> i.isAlive() && !i.getItem().isEmpty() && !i.hasPickUpDelay() && getSensing().hasLineOfSight(i)).stream()
                .min(Comparator.comparingDouble(SnowballGoblin.this::distanceToSqr)).orElse(null);
            return prize != null && getNavigation().moveTo(prize, 1.35);
        }

        @Override
        public boolean canContinueToUse() {
            return prize != null && prize.isAlive() && !hasLoot() && giveUp > 0;
        }

        @Override
        public void start() {
            giveUp = 120;
        }

        @Override
        public void stop() {
            prize = null;
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            giveUp--;
            if (prize == null) return;
            getLookControl().setLookAt(prize);
            if (giveUp % 8 == 0) getNavigation().moveTo(prize, 1.35);
            if (distanceToSqr(prize) < 1.7 && level() instanceof ServerLevel level) steal(level, prize);
        }
    }
}
