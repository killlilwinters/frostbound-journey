package dev.frostbound.wild.realm;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.frostbound.citadel.Advances;
import dev.frostbound.realm.RealmModule;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Who has stood in that ice. He looks at his hands. There is still a nut between his teeth, and now he can crack it; whoever he was cracking it for has long gone to bed, so half of it is for whoever stands there. He salutes. Then he
 * goes home, and that is the last one sees of him: he has been gone for a long time.
 */
public class ThawedGuard extends Entity implements GeoEntity {
    private static final RawAnimation THANKS = RawAnimation.begin().thenPlayAndHold("misc.thanks"), MARCH = RawAnimation.begin().thenLoop("misc.march");
    private static final EntityDataAccessor<Boolean> OFF = SynchedEntityData.defineId(ThawedGuard.class, EntityDataSerializers.BOOLEAN), BAREHEADED = SynchedEntityData.defineId(ThawedGuard.class, EntityDataSerializers.BOOLEAN);
    /** The ticks of his thanks: the nut, the half that he gives away, the cap, the end. And how long he goes. */
    static final int NUT = 74, HALF = 126, CAP = 138, DONE = 188, GOES = 110;
    /** How often he gives his cap away as well: one time in so many. */
    static final int CAPS = 7;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private @Nullable UUID friend;
    private int age;
    /** Where his post is, seen from here. */
    private float homeward;

    public ThawedGuard(EntityType<? extends ThawedGuard> type, Level level) { super(type, level); }

    void freedBy(@Nullable Player who) { friend = who == null ? null : who.getUUID(); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(OFF, false);
        data.define(BAREHEADED, false);
    }

    boolean isBareheaded() { return entityData.get(BAREHEADED); }

    boolean isOff() { return entityData.get(OFF); }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        age++;
        setDeltaMovement(0, onGround() ? -0.04 : Math.max(-1.5, getDeltaMovement().y - 0.08), 0);
        if (isOff()) {
            go(level);
            return;
        }
        move(MoverType.SELF, getDeltaMovement());
        Player one = friend == null ? null : level.getPlayerByUUID(friend);
        if (one != null && age < DONE && one.distanceToSqr(this) < 400) setYRot(Mth.approachDegrees(getYRot(), towards(one.position()), 5));
        if (age == NUT) level.playSound(null, this, RealmLife.CRACK.get(), getSoundSource(), 1, 1.5F);
        else if (age == HALF) give(level, new ItemStack(RealmLife.WALNUT_HALVES.get()));
        else if (age == CAP && one != null && random.nextInt(CAPS) == 0) {
            entityData.set(BAREHEADED, true);
            give(level, new ItemStack(RealmLife.THANKFUL_CAP.get()));
        } else if (age == CAP + 6 && one instanceof ServerPlayer player) Advances.grant(List.of(player), "at_ease");
        else if (age >= DONE) {
            entityData.set(OFF, true);
            homeward = level.dimension() == RealmModule.REALM ? towards(new Vec3(0.5, 0, 24.5)) : one != null ? towards(one.position()) + 180 : getYRot();       // his post is up there
        }
    }

    private float towards(Vec3 at) { return (float) (Mth.atan2(at.z - getZ(), at.x - getX()) * Mth.RAD_TO_DEG) - 90; }

    private void give(ServerLevel level, ItemStack what) {
        Vec3 way = Vec3.directionFromRotation(0, getYRot());
        ItemEntity thing = new ItemEntity(level, getX() + way.x * 0.7, getY() + 1.0, getZ() + way.z * 0.7, what, way.x * 0.08, 0.12, way.z * 0.08);
        thing.setPickUpDelay(10);
        level.addFreshEntity(thing);
    }

    /** As far as the ground goes, or until something is in his way. */
    private void go(ServerLevel level) {
        if ((age - DONE) % 8 == 0) level.playSound(null, this, RealmLife.MARCH.get(), getSoundSource(), 0.6F, 1);
        if (Mth.degreesDifferenceAbs(getYRot(), homeward) > 1) {                                                      // about turn, on the spot
            setYRot(Mth.approachDegrees(getYRot(), homeward, 12));
            move(MoverType.SELF, getDeltaMovement());
            return;
        }
        Vec3 way = Vec3.directionFromRotation(0, getYRot());
        BlockPos ahead = BlockPos.containing(position().add(way.scale(0.8)));
        boolean ground = false;
        for (int k = 0; k <= 2; k++) ground |= level.getBlockState(ahead.below(k)).isFaceSturdy(level, ahead.below(k), Direction.UP);
        Vec3 before = position();
        if (ground) move(MoverType.SELF, way.scale(0.11).add(0, getDeltaMovement().y, 0));
        if (age > DONE + GOES - 40) level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1.3, getZ(), 3, 0.3, 0.7, 0.3, 0.02);
        if (ground && position().subtract(before).horizontalDistanceSqr() > 0.001 && age < DONE + GOES) return;
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1.3, getZ(), 50, 0.3, 0.8, 0.3, 0.03);
        discard();
    }

    @Override public float maxUpStep() { return 1; }
    /** Nobody hurts him any more. */
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<ThawedGuard>("acts", 3, test -> test.setAndContinue(isOff() ? MARCH : THANKS)));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}
