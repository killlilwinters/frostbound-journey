package dev.frostbound.wild.chocolate;

import com.geckolib.animation.RawAnimation;
import dev.frostbound.Frostbound;
import dev.frostbound.entity.projectile.PackedSnowball;
import dev.frostbound.registry.ModTags;
import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.Errand;
import dev.frostbound.wild.WildMonster;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * For every solstice the tasting house casts a watchman of chocolate, as tall as a man, and puts a real lantern in his hand. This one was poured at a quarter to twelve. He needed twenty minutes to set.
 *
 * <p>So he is one or the other. Warm he is soft: blades go through him and do little, and he slaps. Cold he is hard: slow, heavy, and brittle, above all under a pickaxe. Snowballs, powder snow and everything that freezes make him set at
 * once; torches, campfires and fire make him soft again, and too much of it makes him run, and then he can do nothing at all.
 *
 * <p>What he wants is a mold. He loses his shape, runs over the ground as a puddle with a lantern in it, spreads under somebody's feet and sets. Whoever stands in it then stands in it ({@link ChocolateCast}), and he gets up beside them,
 * hard. Out: walk off the puddle, it takes its time. Lead it to a fire. Or throw a snowball into it: it sets where it is, a plate with a lantern on it, and lies there until it gets itself up.
 */
public class TheUnset extends WildMonster {
    static final Act SINK = Act.still("attack.sink", 26), FLOW = Act.looping("misc.flow", 90, false), SPREAD = Act.still("attack.spread", 28), RISE = Act.still("attack.rise", 30), GATHER = Act.still("misc.gather", 28),
        STUCK = Act.still("misc.stuck", 60), PLATE = Act.still("misc.stuck_wide", 60), UNSTICK = Act.still("misc.unstick", 30), THAW = Act.still("misc.thaw", 26), MELT = Act.still("misc.melt", 66),
        SEEP = Act.still("misc.melt_flat", 66), SMASH = Act.still("attack.smash", 32), SLAP = Act.moving("attack.slap", 18);
    /** How far the puddle spreads, and in which tick it sets. */
    static final double WIDE = 1.65;
    static final int SETS = 25;
    /** How long he stays hard. */
    static final int HARD = 190;
    private static final int MOST = 4;
    /** So many ticks it takes him to draw back from whoever stands in it, while he gets up. */
    private static final int BACK = 16;
    private static final RawAnimation COLD_IDLE = RawAnimation.begin().thenLoop("misc.cold");
    private static final EntityDataAccessor<Boolean> COLD = SynchedEntityData.defineId(TheUnset.class, EntityDataSerializers.BOOLEAN);
    private static final AttributeModifier STIFF = new AttributeModifier(Frostbound.id("unset_stiff"), -0.38, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
        RUNS = new AttributeModifier(Frostbound.id("unset_runs"), 0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

    private final List<ChocolateCast> casts = new ArrayList<>();
    private Vec3 aside = Vec3.ZERO;
    private int hard, dry;

    public TheUnset(EntityType<? extends TheUnset> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 26).add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.MOVEMENT_SPEED, 0.23).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
            .add(Attributes.STEP_HEIGHT, 1);
    }

    @Override protected Act[] repertoire() { return new Act[] {SINK, FLOW, SPREAD, RISE, GATHER, STUCK, PLATE, UNSTICK, THAW, MELT, SEEP, SMASH, SLAP}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(COLD, false);
    }

    public boolean isCold() { return entityData.get(COLD); }

    @Override protected RawAnimation loop() { return isCold() ? COLD_IDLE : IDLE; }

    @Override protected int rest() { return 130 + getRandom().nextInt(60); }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1, true) {
            @Override
            protected void checkAndPerformAttack(LivingEntity target) {
                if (acts().busy() || !canPerformAttack(target)) return;
                resetAttackCooldown();
                acts().start(isCold() ? SMASH : SLAP);
                playSound((isCold() ? ChocolateLife.RAISE : ChocolateLife.STEP).get(), 1, 1);
            }
        });
    }

    // ------------------------------------------------------------------------- warm and cold
    /** A fire of any kind nearby. The river does not count, warm as it is: he has come out of that. */
    static boolean warmth(ServerLevel level, Vec3 at, int near) {
        BlockPos p0 = BlockPos.containing(at);
        for (BlockPos p : BlockPos.betweenClosed(p0.offset(-near, -1, -near), p0.offset(near, 2, near))) {
            BlockState state = level.getBlockState(p);
            if (!state.getFluidState().isEmpty() && !state.getFluidState().is(FluidTags.LAVA)) continue;
            if ((state.is(ModTags.Blocks.WARMTH_SOURCES) || state.is(BlockTags.FIRE) || state.is(BlockTags.CAMPFIRES) || state.is(Blocks.TORCH) || state.is(Blocks.WALL_TORCH)) && state.getOptionalValue(BlockStateProperties.LIT).orElse(true))
                return true;
        }
        return false;
    }

    /** Has this one a torch in the hand? */
    static boolean burns(Player player) { return burns(player.getMainHandItem()) || burns(player.getOffhandItem()); }

    private static boolean burns(ItemStack stack) { return stack.is(Items.TORCH) || stack.is(Items.SOUL_TORCH) || stack.is(Items.LAVA_BUCKET); }

    private boolean near(ServerLevel level, double far) { return isOnFire() || warmth(level, position(), (int) Math.round(far)) || !level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(far - 0.4), p -> !p.isSpectator() && burns(p)).isEmpty(); }

    /** A puddle, whatever it looks like at the moment. */
    boolean flat() { return acts().is(FLOW) || acts().is(SPREAD) || stuck(); }

    /** Set where nobody was. A wide plate draws itself together before he can get up out of it. */
    boolean stuck() { return acts().is(STUCK) || acts().is(PLATE); }

    /** He runs, and can do nothing else. */
    boolean melts() { return acts().is(MELT) || acts().is(SEEP); }

    private void cold(boolean cold, int howLong) {
        hard = howLong;
        entityData.set(COLD, cold);
        change(STIFF, cold);
    }

    private void change(AttributeModifier what, boolean on) {
        AttributeInstance legs = getAttribute(Attributes.MOVEMENT_SPEED);
        if (legs == null) return;
        if (on) legs.addOrUpdateTransientModifier(what);
        else legs.removeModifier(what.id());
    }

    /** He sets, in whatever shape he has at the moment. */
    void freeze(ServerLevel level) {
        if (!isAlive()) return;
        if (stuck() || isCold()) {
            hard = Math.max(hard, HARD);
            return;
        }
        playSound(ChocolateLife.SET.get(), 1.2F, 1);
        crumbs(level, ParticleTypes.SNOWFLAKE, 16);
        if (flat() || acts().is(SINK) && acts().gone() > 16) {
            boolean wide = acts().is(SPREAD) && acts().gone() > 8;
            cold(true, HARD);
            acts().start(wide ? PLATE : STUCK);
        } else {
            acts().stop();
            cold(true, HARD);
        }
    }

    /** From hard to soft, and from soft to nothing much. */
    void thaw(ServerLevel level) {
        if (!isAlive() || melts()) return;
        if (isCold() && !stuck()) {
            cold(false, 0);
            acts().start(THAW);
            playSound(ChocolateLife.MELT.get(), 1, 1.1F);
            crumbs(level, ParticleTypes.SMOKE, 8);
            dry = Math.max(dry, 50);                                                                              // one thing after another
        } else if (dry == 0) {
            boolean low = flat();
            cold(false, 0);
            acts().start(low ? SEEP : MELT);
            dry = 200;
            playSound(ChocolateLife.MELT.get(), 1.2F, 0.8F);
        }
    }

    private void crumbs(ServerLevel level, ParticleOptions what, int many) { level.sendParticles(what, getX(), getY() + getBbHeight() * 0.5, getZ(), many, getBbWidth() * 0.4, getBbHeight() * 0.3, getBbWidth() * 0.4, 0.03); }

    static ParticleOptions chocolate() { return new BlockParticleOption(ParticleTypes.BLOCK, SweetBlocks.LIQUID_CHOCOLATE.get().defaultBlockState()); }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (dry > 0) dry--;
        if (tickCount % 10 == 0) {
            if (level.getBlockState(blockPosition()).is(Blocks.POWDER_SNOW)) freeze(level);
            else if (near(level, 2)) thaw(level);
        }
        if (isCold() && (!acts().busy() || acts().is(SMASH))) hard--;                                              // while he strikes as well, or he would stay hard as long as somebody is within reach
        if (isCold() && !acts().busy() && hard <= 0) {                                                             // he never quite sets through
            cold(false, 0);
            acts().start(THAW);
            playSound(ChocolateLife.SINK.get(), 0.7F, 1.4F);
        }
        change(RUNS, acts().is(FLOW));
        if (flat() && !isCold()) caught(level);
    }

    /** A puddle is wider than what of it finds its way: a snowball anywhere in it is a snowball in it. */
    private void caught(ServerLevel level) {
        double more = acts().is(SPREAD) ? WIDE - 0.5 : 0.4;
        AABB pool = getBoundingBox().inflate(more, 0.15, more);
        for (Projectile ball : level.getEntitiesOfClass(Projectile.class, pool.inflate(2), b -> b.isAlive() && (b instanceof Snowball || b instanceof PackedSnowball) && b.getBoundingBox().expandTowards(b.getDeltaMovement()).intersects(pool))) {
            ball.discard();
            freeze(level);
            return;
        }
    }

    // ------------------------------------------------------------------------- the attack
    /** Soft, on the ground, nothing warm about, and somebody on the same floor who can be reached on it. */
    @Override
    protected boolean ready(LivingEntity target) {
        double far = distanceToSqr(target);
        return tickCount % 5 == 0 && !isCold() && dry == 0 && far > 4 && far < 121 && onGround() && !isInWater() && target.onGround() && !target.isPassenger() && Math.abs(target.getY() - getY()) < 2 && hasLineOfSight(target)
            && level() instanceof ServerLevel level && !near(level, 3);
    }

    @Override
    public boolean perform(ServerLevel level) {
        if (isCold() || getTarget() == null) return false;
        acts().start(SINK);
        playSound(ChocolateLife.SINK.get(), 1.3F, 1);
        return true;
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        LivingEntity target = getTarget();
        if (act == SINK) {
            if (target != null && gone < 12) Errand.turn(this, target.position());                                 // one sees whom he means
            if (gone % 4 == 0) crumbs(level, chocolate(), 5);
        } else if (act == FLOW) {
            if (gone % 8 == 0) playSound(ChocolateLife.FLOW.get(), 0.8F, 0.9F + random.nextFloat() * 0.2F);
            if (gone % 3 == 0) level.sendParticles(chocolate(), getX(), getY() + 0.1, getZ(), 2, 0.4, 0.02, 0.4, 0);
            if (target == null || !target.isAlive()) acts().start(GATHER);
            else if (onGround() && Math.abs(target.getY() - getY()) < 0.6 && target.position().subtract(position()).horizontalDistanceSqr() < 0.9) {
                getNavigation().stop();
                acts().start(SPREAD);
                playSound(ChocolateLife.SPREAD.get(), 1.3F, 1);
            }
        } else if (act == SPREAD) {
            if (gone == SETS) set(level);
            else {
                if (gone % 5 == 0) Blows.ring(level, position(), WIDE, chocolate(), 26);
                if (gone % 4 == 0) for (LivingEntity one : standing()) one.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 6, 1, false, false, false), this);
            }
        } else if (act == RISE || act == UNSTICK) {
            if (gone < BACK) move(MoverType.SELF, aside.scale(Mth.smoothstep((gone + 1F) / BACK) - Mth.smoothstep((float) gone / BACK)));
            LivingEntity first = casts.isEmpty() ? null : casts.getFirst().held();
            if (act == RISE && first != null) Errand.turn(this, first.position());
            if (gone % 6 == 2) crumbs(level, chocolate(), 6);
        } else if (act == STUCK || act == PLATE) {
            if (gone == 11 || gone == 27 || gone == 45) playSound(ChocolateLife.CHIP.get(), 1, 0.7F);
        } else if (act == MELT || act == SEEP) {
            if (gone % 7 == 0) {
                crumbs(level, ParticleTypes.SMOKE, 3);
                playSound(ChocolateLife.MELT.get(), 0.5F, 0.8F + random.nextFloat() * 0.3F);
            }
        } else if (act == SMASH && gone < 17) {
            if (target != null) Errand.turn(this, target.position());                                              // until the arm is all the way up; whoever goes round him now is safe
        } else if (act == SMASH && gone == 22) {
            playSound(ChocolateLife.SMASH.get(), 1.2F, 1);
            Vec3 at = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(1.2));
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(BlockPos.containing(at).below())), at.x, getY() + 0.1, at.z, 14, 0.3, 0.05, 0.3, 0.1);
            for (LivingEntity one : Blows.before(this, 2.5, 80)) {
                if (!hasLineOfSight(one)) continue;
                Blows.strike(level, this, one, 1.6, position(), 0.4);
                for (ChocolateCast cast : casts) if (cast.held() == one) cast.crumble(level);                      // he does not care what he has made
            }
        } else if (act == SLAP && gone == 10) {
            playSound(ChocolateLife.SLAP.get(), 0.9F, 1);
            for (LivingEntity one : Blows.before(this, 2.5, 100)) if (hasLineOfSight(one)) Blows.strike(level, this, one, 0.8, position(), 0.5);
        }
    }

    /** Whoever stands in the puddle now, and not above it. */
    private List<LivingEntity> standing() { return Blows.around(this, position(), WIDE - 0.3, 0.7).stream().filter(e -> !e.isPassenger() && e.getY() < getY() + 0.45 && !(e instanceof Player p && p.getAbilities().flying)).toList(); }

    private void set(ServerLevel level) {
        playSound(ChocolateLife.SET.get(), 1.3F, 1);
        cold(true, HARD);
        casts.clear();
        for (LivingEntity one : standing()) {
            if (casts.size() == MOST) break;
            ChocolateCast cast = ChocolateCast.on(level, one, this);
            if (cast == null) continue;
            casts.add(cast);
            Blows.strike(level, this, one, 0.35, position(), 0);
            Blows.chill(one, 3, this);
        }
        if (casts.isEmpty()) {
            acts().start(PLATE);
            return;
        }
        LivingEntity first = casts.getFirst().held();
        if (first != null) aside = beside(level, first);
        acts().start(RISE);
        playSound(ChocolateLife.RISE.get(), 1.2F, 1);
    }

    /** Where he gets up: a good step from whoever stands there, on the same ground. */
    private Vec3 beside(ServerLevel level, LivingEntity who) {
        Vec3 best = Vec3.ZERO;
        double least = Double.MAX_VALUE;
        for (int k = 0; k < 12; k++) {
            Vec3 at = who.position().add(Math.cos(k * Math.PI / 6) * 1.7, 0, Math.sin(k * Math.PI / 6) * 1.7);
            BlockPos under = BlockPos.containing(at.x, at.y - 0.3, at.z);
            if (!level.getBlockState(under).isFaceSturdy(level, under, Direction.UP) || !level.noCollision(this, super.getDefaultDimensions(Pose.STANDING).makeBoundingBox(at).deflate(0.01).move(0, 0.05, 0))) continue;
            double far = at.distanceToSqr(position());
            if (far < least) {
                least = far;
                best = at.subtract(position()).multiply(1, 0, 1);
            }
        }
        return best;
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == SINK) acts().start(FLOW);
        else if (act == FLOW) {
            acts().start(GATHER);
            playSound(ChocolateLife.SINK.get(), 1, 1.3F);
        } else if (act == STUCK || act == PLATE) {
            aside = Vec3.ZERO;
            acts().start(UNSTICK);
            hard = Math.min(hard, 100);
            playSound(ChocolateLife.RISE.get(), 1.1F, 1);
        } else if (act == RISE && !casts.isEmpty() && casts.getFirst().held() != null) setTarget(casts.getFirst().held());
    }

    // ------------------------------------------------------------------------- what hurts him
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean pick = source.getWeaponItem() != null && source.getWeaponItem().is(ItemTags.PICKAXES), fire = source.is(DamageTypeTags.IS_FIRE), frost = source.is(DamageTypeTags.IS_FREEZING);
        boolean ball = source.getDirectEntity() instanceof Snowball || source.getDirectEntity() instanceof PackedSnowball;
        float times = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? 1 : fire ? 1.3F : stuck() ? 2 : melts() ? 1.5F : isCold() ? pick ? 2 : 1.25F : acts().is(FLOW) || acts().is(SPREAD) ? 0.25F : 0.4F;
        boolean hard = isCold(), hurt = super.hurtServer(level, source, amount * times);
        if (!isAlive()) return hurt;
        if (ball || frost) freeze(level);
        else if (fire && hurt) thaw(level);
        else if (hurt && hard) {
            playSound(ChocolateLife.CHIP.get(), 1, pick ? 0.8F : 1.1F);
            crumbs(level, chocolate(), pick ? 18 : 6);
        }
        return hurt;
    }

    // ------------------------------------------------------------------------- the rest
    /** No wider than he is standing: the way was found for that, and a wider one hangs on every corner. */
    private static final EntityDimensions PUDDLE = EntityDimensions.scalable(0.95F, 0.4F).withEyeHeight(0.35F);

    @Override protected EntityDimensions getDefaultDimensions(Pose pose) { return acts() != null && flat() ? PUDDLE : super.getDefaultDimensions(pose); }

    /** Its shape goes with what it does. */
    @Override
    public void tick() {
        boolean low = getBbHeight() < 1;
        super.tick();
        if (flat() != low) refreshDimensions();
    }

    @Override public boolean isPushable() { return !flat() && super.isPushable(); }

    @Override protected void playStepSound(BlockPos pos, BlockState state) { if (!acts().is(FLOW)) playSound((isCold() ? ChocolateLife.CHIP : ChocolateLife.STEP).get(), 0.35F, 0.7F + random.nextFloat() * 0.2F); }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("hard", isCold() ? hard : 0);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        int left = input.getIntOr("hard", 0);
        cold(left > 0, left);
    }
}
