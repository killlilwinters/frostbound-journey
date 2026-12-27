package dev.frostbound.haunt;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.frostbound.citadel.Advances;
import dev.frostbound.survival.WarmthManager;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * One of those whom the Legion has buried on its way. It digs itself out behind somebody, is there for a few breaths, and is dragged down again. It takes warmth and nerve, never a heart; whoever
 * strikes it sends it back at once. Everything it does hangs on its age, and its age on the sound that begins with it: hands on the bells, the body on the blow.
 */
public class BuriedOne extends Mob implements Enemy, GeoEntity {
    /** One of the two sounds, and when in it something happens, in ticks. */
    public enum Way {
        BELLS("rise.ding", new int[] {2, 10, 18}, 26, -1, 76, 104),
        SCREAM("rise.scream", new int[] {2, 6, 10}, 14, 34, 66, 100);

        final RawAnimation animation;
        final int[] knocks;
        /** When the body is out, when it screams (or never), when it is pulled under, and when nothing is left. */
        public final int blow, scream, sinks, gone;

        Way(String animation, int[] knocks, int blow, int scream, int sinks, int gone) {
            this.animation = RawAnimation.begin().thenPlayAndHold(animation);
            this.knocks = knocks;
            this.blow = blow;
            this.scream = scream;
            this.sinks = sinks;
            this.gone = gone;
        }
    }

    private static final EntityDataAccessor<Boolean> SCREAMS = SynchedEntityData.defineId(BuriedOne.class, EntityDataSerializers.BOOLEAN), STRUCK = SynchedEntityData.defineId(BuriedOne.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation FOLD = RawAnimation.begin().thenPlayAndHold("rise.struck");
    private static final int FOLDED = 22;
    private static final double REACH = 6.0;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int struckAt = -1;

    public BuriedOne(EntityType<? extends BuriedOne> type, Level level) {
        super(type, level);
        setNoGravity(true);
        xpReward = 6;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 10.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(SCREAMS, false);
        data.define(STRUCK, false);
    }

    void choose(Way way) { entityData.set(SCREAMS, way == Way.SCREAM); }

    public Way way() { return entityData.get(SCREAMS) ? Way.SCREAM : Way.BELLS; }

    public boolean struck() { return entityData.get(STRUCK); }

    /** It is there for five seconds and never in a saved world: one that came back would begin to rise again, with nobody there it was meant for. */
    @Override public boolean shouldBeSaved() { return false; }

    /** Whether there is more of it to be seen than its hands. */
    public boolean isOut() { return tickCount >= way().blow && tickCount < way().sinks && !struck(); }

    // ------------------------------------------------------------------------- what happens when
    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        yBodyRot = yBodyRotO = yHeadRot = yHeadRotO = getYRot();
        if (level().isClientSide()) {
            if (struck() && struckAt < 0) {
                struckAt = tickCount;
                splinter(26, 1.3);
            }
            crumble();
            breathe();
            // here and not on the server, so that it always falls together with the face, whatever the connection does
            if (tickCount == way().scream && !struck()) level().playLocalSound(getX(), getY() + 1.5, getZ(), HauntModule.SCREAM.get(), SoundSource.HOSTILE, 1.0F, 1.0F, false);
        } else if (level() instanceof ServerLevel level) {
            if (tickCount == way().blow && !struck()) frighten(level, 9.0F, 50);
            if (tickCount == way().scream && !struck()) frighten(level, 5.0F, 40);
            if (struckAt >= 0 ? tickCount >= struckAt + FOLDED : tickCount >= way().gone) discard();
        }
    }

    /** The cold of the grave: warmth, and legs that do not want to for a moment. */
    private void frighten(ServerLevel level, float warmth, int ticks) {
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player.isCreative() || player.distanceToSqr(this) > REACH * REACH) continue;
            WarmthManager.add(player, -Math.min(warmth, Math.max(0.0F, WarmthManager.get(player) - WarmthManager.COLD)));             // a fright is not what kills somebody in the cold
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 1, true, false, false));
        }
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1.2, getZ(), 24, 0.5, 0.8, 0.5, 0.06);
    }

    /** The ground gives way: a little at every bell, all of it at the blow, and once more when it goes under. */
    private void crumble() {
        Way way = way();
        BlockState ground = getBlockStateOn();
        if (ground.getRenderShape() == RenderShape.INVISIBLE) return;
        int age = tickCount, under = struckAt >= 0 ? struckAt + 8 : way.sinks;
        for (int k = 0; k < way.knocks.length; k++) if (age >= way.knocks[k] && age < way.knocks[k] + 3) {
            double side = k == 0 ? -0.5 : k == 1 ? 0.5 : 0;
            Vec3 at = position().add(new Vec3(-side, 0, k == 2 ? 0.2 : 0.35).yRot(-getYRot() * (float) (Math.PI / 180)));
            burst(ground, at, 12, 0.16);
        }
        if (age == way.blow) splinter(18, 0.4);
        if (age >= way.blow && age < way.blow + 3) burst(ground, position(), 46, 0.5);
        else if (age < way.blow && random.nextInt(3) == 0 || age >= under && age < under + 22) burst(ground, position(), 5, 0.42);
    }

    /** It lay in ice, and some of that is still on it. */
    private void splinter(int n, double high) {
        var ice = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState());
        for (int k = 0; k < n; k++) level().addParticle(ice, getX() + random.nextGaussian() * 0.3, getY() + high + random.nextDouble() * 0.7, getZ() + random.nextGaussian() * 0.3,
            random.nextGaussian() * 0.14, 0.1 + 0.2 * random.nextDouble(), random.nextGaussian() * 0.14);
    }

    /** What comes out of its mouth when it screams is colder than the air. */
    private void breathe() {
        Way way = way();
        if (struck() || way.scream < 0 || tickCount < way.scream || tickCount >= way.sinks - 3) return;
        Vec3 ahead = Vec3.directionFromRotation(18, getYRot()), mouth = position().add(0, 1.5, 0).add(ahead.scale(0.7));
        for (int side = -1; side <= 1; side += 2) {                                                             // to both sides and down, so that one still sees what is screaming
            Vec3 flies = ahead.yRot(side * (0.35F + 0.5F * random.nextFloat())).scale(0.14 + 0.16 * random.nextDouble());
            level().addParticle(ParticleTypes.SNOWFLAKE, mouth.x, mouth.y, mouth.z, flies.x, flies.y, flies.z);
        }
    }

    private void burst(BlockState ground, Vec3 at, int n, double wide) {
        var dust = new BlockParticleOption(ParticleTypes.BLOCK, ground);
        for (int k = 0; k < n; k++) {
            double a = random.nextDouble() * Math.PI * 2, r = wide * Math.sqrt(random.nextDouble());
            level().addParticle(dust, at.x + Math.cos(a) * r, at.y + 0.08, at.z + Math.sin(a) * r, Math.cos(a) * 0.12, 0.12 + 0.2 * random.nextDouble(), Math.sin(a) * 0.12);
        }
    }

    // ------------------------------------------------------------------------- one blow
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(level, source, damage);
        if (!(source.getEntity() instanceof ServerPlayer player) || struckAt >= 0 || tickCount < way().knocks[0]) return false;
        struckAt = tickCount;
        entityData.set(STRUCK, true);
        for (ServerPlayer near : level.players()) if (near.distanceToSqr(this) < 32 * 32) for (var sound : List.of(HauntModule.sound(way()), HauntModule.SCREAM.get())) near.connection.send(new ClientboundStopSoundPacket(sound.location(), SoundSource.HOSTILE));
        playSound(HauntModule.STRUCK.get(), 1.0F, 1.0F);
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1.3, getZ(), 30, 0.4, 0.6, 0.4, 0.12);
        ExperienceOrb.award(level, position().add(0, 0.5, 0), xpReward);
        dropFromLootTable(level, source, true);
        Advances.grant(List.of(player), "sent_back");
        return true;
    }

    @Override public boolean isPickable() { return tickCount >= way().knocks[0] && !struck(); }

    @Override public boolean isPushable() { return false; }

    @Override protected void doPush(Entity entity) {}

    @Override public boolean isInvulnerableTo(ServerLevel level, DamageSource source) { return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !(source.getEntity() instanceof ServerPlayer); }

    @Override protected void playHurtSound(DamageSource source) {}

    @Override public void knockback(double power, double x, double z, DamageSource source, float damage) {}

    @Override public boolean canBeLeashed() { return false; }

    // ------------------------------------------------------------------------- GeckoLib
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<BuriedOne>("rise", 0, state -> state.setAndContinue(struck() ? FOLD : way().animation)));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }

    /** The block it stands in the hole of. */
    @Override public BlockState getBlockStateOn() { return level().getBlockState(BlockPos.containing(getX(), getY() - 0.2, getZ())); }
}
