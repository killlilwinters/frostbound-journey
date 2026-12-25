package dev.frostbound.gift;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** A suit of armor with nobody in it. It stands on its pedestal like any other, until somebody opens the barrel it was put there to watch. */
public class TinSentry extends Zombie {
    static final String TAG = "frostbound.sentry";
    private static final EquipmentSlot[] WORN = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};

    public TinSentry(EntityType<? extends TinSentry> type, Level level) {
        super(type, level);
        setInvisible(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Zombie.createAttributes().add(Attributes.MAX_HEALTH, 18.0).add(Attributes.ATTACK_DAMAGE, 2.0).add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.ARMOR, 0).add(Attributes.SPAWN_REINFORCEMENTS_CHANCE, 0);
    }

    // ---------------------------------------------------------------------------------------------------- on the pedestal
    static void stand(WorldGenLevel level, BlockPos at, Direction look) {
        ArmorStand suit = EntityTypes.ARMOR_STAND.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
        if (suit == null) return;
        suit.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, look.toYRot(), 0);
        suit.setNoBasePlate(true);
        suit.setShowArms(true);
        dress(suit);
        suit.addTag(TAG);
        level.addFreshEntity(suit);
    }

    private static void dress(LivingEntity who) {
        ItemStack[] kit = {new ItemStack(Items.IRON_HELMET), new ItemStack(Items.IRON_CHESTPLATE), new ItemStack(Items.IRON_LEGGINGS), new ItemStack(Items.IRON_BOOTS), new ItemStack(Items.IRON_SWORD)};
        for (int k = 0; k < WORN.length; k++) who.setItemSlot(WORN[k], kit[k]);
    }

    /** Somebody lays a hand on a barrel. All the suits near it that were set to watch it step down. Returns how many. */
    static int rouse(ServerLevel level, BlockPos barrel, Player thief) {
        BlockState state = level.getBlockState(barrel);
        if (!(state.getBlock() instanceof BarrelBlock)) return 0;
        List<ArmorStand> watch = level.getEntitiesOfClass(ArmorStand.class, new AABB(barrel).inflate(7), s -> s.entityTags().contains(TAG));
        for (ArmorStand suit : watch) {
            TinSentry sentry = GiftModule.TIN_SENTRY.get().create(level, EntitySpawnReason.EVENT);
            if (sentry == null) continue;
            sentry.snapTo(suit.getX(), suit.getY(), suit.getZ(), suit.getYRot(), 0);
            sentry.setYHeadRot(suit.getYRot());
            sentry.setYBodyRot(suit.getYRot());
            for (EquipmentSlot slot : WORN) {
                sentry.setItemSlot(slot, suit.getItemBySlot(slot).copy());
                sentry.setDropChance(slot, 0.12F);
            }
            sentry.setPersistenceRequired();
            suit.discard();
            level.addFreshEntity(sentry);
            if (!thief.isCreative() && !thief.isSpectator()) sentry.setTarget(thief);
            level.sendParticles(ParticleTypes.POOF, suit.getX(), suit.getY() + 1, suit.getZ(), 8, 0.3, 0.6, 0.3, 0.01);
        }
        if (!watch.isEmpty()) level.playSound(null, barrel, SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.HOSTILE, 2, 0.6F);
        return watch.size();
    }

    // ---------------------------------------------------------------------------------------------------- off it
    /** Without it there would be nobody there at all. */
    @Override protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) { dress(this); }

    /** There is nothing to be seen but the armor. */
    @Override protected void updateInvisibilityStatus() { setInvisible(true); }

    @Override public boolean isBaby() { return false; }

    @Override protected boolean isSunSensitive() { return false; }

    @Override protected boolean convertsInWater() { return false; }

    @Override protected boolean convertsWhenFreezing() { return false; }

    @Override public boolean canFreeze() { return false; }

    @Override protected @Nullable SoundEvent getAmbientSound() { return random.nextInt(3) == 0 ? SoundEvents.ARMOR_EQUIP_CHAIN.value() : null; }

    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ARMOR_STAND_HIT; }

    @Override protected SoundEvent getDeathSound() { return SoundEvents.ARMOR_STAND_BREAK; }

    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(SoundEvents.ARMOR_EQUIP_IRON.value(), 0.25F, 1.3F); }
}
