package dev.frostbound.wild.chocolate;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.frostbound.Frostbound;
import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.wild.Rooted;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What somebody stands in up to the knees when the {@link TheUnset} has set round their feet. They cannot walk and cannot jump, and can do everything else. Three blows open it, theirs or a friend's; one with a pickaxe; a torch in the
 * hand, or any fire. After {@link #HOLDS} ticks it falls apart by itself. All that is changed about whoever stands in it is changed by it and taken back by it, whatever becomes of it.
 */
public class ChocolateCast extends Entity implements GeoEntity {
    static final int HOLDS = 90;
    private static final int BLOWS = 3, WARMS = 16;
    private static final Identifier HELD = Frostbound.id("chocolate_cast");
    private static final EntityDataAccessor<Boolean> CRACKED = SynchedEntityData.defineId(ChocolateCast.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation WHOLE = RawAnimation.begin().thenPlay("misc.form").thenLoop("misc.idle"), BROKEN = RawAnimation.begin().thenLoop("misc.cracked");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private @Nullable LivingEntity held;
    private @Nullable TheUnset by;
    private int blows, warm;

    public ChocolateCast(EntityType<? extends ChocolateCast> type, Level level) { super(type, level); }

    /** Sets round somebody's feet. Null if they already stand in one. */
    static @Nullable ChocolateCast on(ServerLevel level, LivingEntity who, TheUnset by) {
        if (holds(who)) return null;
        ChocolateCast one = new ChocolateCast(ChocolateLife.CHOCOLATE_CAST.get(), level);
        one.held = who;
        one.by = by;
        one.setPos(who.position());
        one.setYRot(level.getRandom().nextInt(4) * 90);
        if (!level.addFreshEntity(one)) return null;
        bind(who, Attributes.MOVEMENT_SPEED);
        bind(who, Attributes.JUMP_STRENGTH);
        Rooted.by(who, HELD, one);
        who.setDeltaMovement(0, Math.min(0, who.getDeltaMovement().y), 0);
        who.needsSync = true;
        return one;
    }

    static boolean holds(LivingEntity who) {
        AttributeInstance legs = who.getAttribute(Attributes.MOVEMENT_SPEED);
        return legs != null && legs.hasModifier(HELD);
    }

    private static void bind(LivingEntity who, Holder<Attribute> what) {
        AttributeInstance one = who.getAttribute(what);
        if (one != null) one.addOrUpdateTransientModifier(new AttributeModifier(HELD, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private void free() {
        if (held == null) return;
        for (Holder<Attribute> what : List.of(Attributes.MOVEMENT_SPEED, Attributes.JUMP_STRENGTH)) {
            AttributeInstance one = held.getAttribute(what);
            if (one != null) one.removeModifier(HELD);
        }
        held = null;
    }

    @Nullable LivingEntity held() { return held; }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(CRACKED, false); }

    // ------------------------------------------------------------------------- how long
    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (held == null) {
            discard();
            return;
        }
        boolean gone = !held.isAlive() || held.isRemoved() || held.level() != level || held.isPassenger() || held.position().distanceToSqr(position()) > 1.3 * 1.3;      // knocked out of it is out of it too
        if (gone || tickCount > HOLDS || by == null || !by.isAlive() || by.isRemoved()) {
            crumble(level);
            return;
        }
        if (tickCount == HOLDS - 24) crack();
        if (tickCount % 4 != 0) return;
        boolean fire = held.isOnFire() || !level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(1.6), p -> !p.isSpectator() && TheUnset.burns(p)).isEmpty() || TheUnset.warmth(level, position(), 1);
        warm = fire ? warm + 4 : 0;
        if (warm > 0) level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 0.5, getZ(), 2, 0.3, 0.1, 0.3, 0.01);
        if (warm < WARMS) return;
        playSound(ChocolateLife.MELT.get(), 1, 1);
        discard();
    }

    private void crack() {
        entityData.set(CRACKED, true);
        playSound(ChocolateLife.CHIP.get(), 1, 0.9F);
    }

    void crumble(ServerLevel level) {
        if (isRemoved()) return;
        playSound(ChocolateLife.CRUMBLE.get(), 1, 1);
        crumbs(level, 26);
        discard();
    }

    private void crumbs(ServerLevel level, int many) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, SweetBlocks.LIQUID_CHOCOLATE.get().defaultBlockState()), getX(), getY() + 0.3, getZ(), many, 0.3, 0.2, 0.3, 0.05);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide()) free();
        super.remove(reason);
    }

    // ------------------------------------------------------------------------- how one gets out
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (isRemoved() || source.getEntity() instanceof TheUnset) return false;
        boolean pick = source.getWeaponItem() != null && source.getWeaponItem().is(ItemTags.PICKAXES);
        if (pick || source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_EXPLOSION) || ++blows >= BLOWS) crumble(level);
        else {
            crack();
            crumbs(level, 8);
        }
        return true;
    }

    /** With the bare hand and a torch in it: that helps faster than standing beside it. */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 where) {
        if (!TheUnset.burns(player)) return InteractionResult.PASS;
        if (level() instanceof ServerLevel) warm = WARMS;
        return InteractionResult.SUCCESS;
    }

    @Override public boolean isPickable() { return true; }
    @Override protected void readAdditionalSaveData(ValueInput input) {}
    @Override protected void addAdditionalSaveData(ValueOutput output) {}

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { controllers.add(new AnimationController<ChocolateCast>("cast", 0, test -> test.setAndContinue(entityData.get(CRACKED) ? BROKEN : WHOLE))); }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}
