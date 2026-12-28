package dev.frostbound.wild.reefs;

import com.geckolib.animation.RawAnimation;
import dev.frostbound.citadel.Advances;
import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * "Gray: that one was a sheep", says the board of the shearers. It eats of the ground it stands on, and the ground is a cloud. So it gets rounder, and darker, and then it goes up a little; and up there it does what clouds do. What
 * comes down again is small and white, and nobody is to say a word about it.
 *
 * <p>It goes straight up and straight down, well away from every edge, and never so high that whoever stands below could not reach it. If somebody digs the cloud away below it, it floats back to where it last stood: it weighs next to nothing.
 */
public class CloudSheep extends WildAnimal implements Shearable {
    static final Act GRAZE = Act.still("misc.graze", 68), SWELL = Act.still("misc.swell", 48), RISE = Act.still("misc.rise", 52), RAIN = Act.still("misc.rain", 88), LANDED = Act.still("misc.landed", 52);
    private static final RawAnimation SMALL = RawAnimation.begin().thenLoop("misc.idle_small");
    private static final EntityDataAccessor<Boolean> THIN = SynchedEntityData.defineId(CloudSheep.class, EntityDataSerializers.BOOLEAN);
    /** How high it goes, and from which tick of the rain on it sinks; it is down again at its end. */
    static final double HIGH = 2.2;
    private static final int SINKS = 56;
    /** So far from every edge its scene is played. */
    private static final int EDGE = 3;
    /** How long it takes until there is as much of it again, in ticks; and how fast it falls. */
    private static final int REGROWS = 4800;
    private static final double SLOW = -0.09;

    private int growsIn;
    /** Where its feet are on the ground, as long as it is in the air. */
    private double ground;
    private @Nullable Vec3 straight;
    /** Where it last stood on something. */
    private @Nullable BlockPos stood;

    public CloudSheep(EntityType<? extends CloudSheep> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() { return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.22); }

    @Override protected Act[] repertoire() { return new Act[] {GRAZE, SWELL, RISE, RAIN, LANDED}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(THIN, false);
    }

    /** Has it been shorn, or has it rained? Then there is not much left of it. */
    public boolean thin() { return entityData.get(THIN); }

    @Override protected RawAnimation loop() { return thin() ? SMALL : IDLE; }

    @Override public boolean isFood(ItemStack stack) { return stack.is(Items.SUGAR) || stack.is(ItemTags.SHEEP_FOOD); }

    // ------------------------------------------------------------------------- there is enough of it everywhere
    /** It needs cloud under it, room above it, and firm ground all round. */
    @Override
    public boolean perform(ServerLevel level) {
        if (thin() || isBaby() || !onGround() || isPassenger() || isLeashed()) return false;
        List<BlockPos> places = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(blockPosition().offset(-8, -2, -8), blockPosition().offset(8, 2, 8))) if (good(level, p)) places.add(p.immutable());
        Collections.shuffle(places, new java.util.Random(random.nextLong()));
        if (good(level, blockPosition())) places.addFirst(blockPosition());
        for (int k = 0; k < Math.min(5, places.size()); k++) {
            BlockPos p = places.get(k);
            if (goThen(Vec3.atBottomCenterOf(p), null, () -> { if (good(level, blockPosition())) acts().start(GRAZE); })) return true;
        }
        return false;
    }

    private static boolean good(ServerLevel level, BlockPos p) {
        if (!Cloud.isCloud(level.getBlockState(p.below())) || !level.noCollision(new AABB(p).inflate(0.6, 0, 0.6).expandTowards(0, HIGH + 1.6, 0).move(0, 0.02, 0))) return false;
        for (int x = -EDGE; x <= EDGE; x++) for (int z = -EDGE; z <= EDGE; z++) if (x * x + z * z <= EDGE * EDGE + 1 && !under(level, p.offset(x, 0, z))) return false;
        return true;
    }

    private static boolean under(Level level, BlockPos p) {
        for (int k = 1; k <= 3; k++) if (level.getBlockState(p.below(k)).isFaceSturdy(level, p.below(k), Direction.UP)) return true;
        return false;
    }

    /** Cloud between its teeth, and later ground to come down on. In the air it is on purpose. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        if (act == RISE || act == RAIN) return straight != null && under(level, BlockPos.containing(straight.x, ground + 0.2, straight.z));
        return super.goesOn(level, act, gone) && (act == LANDED || Cloud.isCloud(level.getBlockState(blockPosition().below())));
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == GRAZE) {
            if (gone % 20 != 10) return;
            playSound(ReefsLife.GRAZE.get(), 0.8F, 0.8F + random.nextFloat() * 0.3F);
            Vec3 mouth = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(0.8));
            level.sendParticles(ParticleTypes.CLOUD, mouth.x, getY() + 0.15, mouth.z, 3, 0.1, 0.05, 0.1, 0.01);
        } else if (act == SWELL) {
            if (gone == 10 || gone == 34) playSound(ReefsLife.RUMBLE.get(), 0.7F, gone == 10 ? 1.7F : 1.4F);
        } else if (act == RISE) {
            if (gone == 6) playSound(ReefsLife.RISE.get(), 0.8F, 1.2F);
            hover(gone < 6 ? 0 : HIGH * ease((gone - 6) / 40.0));
        } else if (act == RAIN) {
            hover(gone < SINKS ? HIGH : HIGH * (1 - ease((gone - SINKS) / (double) (RAIN.ticks() - 4 - SINKS))));
            if (gone < 4 || gone > 78) return;
            if (gone % 10 == 4) playSound(ReefsLife.RAIN.get(), 0.5F, 1.3F);
            level.sendParticles(ParticleTypes.FALLING_WATER, getX(), getY() + 0.25, getZ(), gone < 64 ? 8 : 4, 0.32, 0.05, 0.32, 0);           // out of its belly, and hardest at first
            if (gone % 5 == 0) for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, new AABB(getX() - 0.9, ground - 0.5, getZ() - 0.9, getX() + 0.9, getY(), getZ() + 0.9), e -> e != this)) one.clearFire();
            if (gone == 60) sweeten(level);
        }
    }

    private static double ease(double t) {
        t = Math.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** A cloud of sugar rains sugar water. For a while something grows there, and then it is as it was. */
    private void sweeten(ServerLevel level) {
        if (!level.getGameRules().get(GameRules.MOB_GRIEFING)) return;
        BlockPos middle = BlockPos.containing(getX(), ground + 0.2, getZ());
        BlockState tuft = SweetBlocks.MINT_TUFT.get().defaultBlockState(), berries = SweetBlocks.SUGAR_BERRY_TUFT.get().defaultBlockState();
        for (Direction d : Direction.Plane.HORIZONTAL) if (random.nextInt(3) > 0) Cloud.grow(level, middle.relative(d), random.nextInt(4) == 0 ? berries : tuft, level.getGameTime() + 2400 + random.nextInt(600));
        spawnAtLocation(level, new ItemStack(Items.SUGAR, 1 + random.nextInt(2)));
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == GRAZE) acts().start(SWELL);
        else if (act == SWELL) {
            ground = getY();
            straight = position();
            acts().start(RISE);
        } else if (act == RISE) acts().start(RAIN);
        else if (act == RAIN) {
            shrink();
            straight = null;
            acts().start(LANDED);
            playSound(ReefsLife.LANDED.get(), 0.8F, 1.3F);
            for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < AUDIENCE * AUDIENCE && one.hasLineOfSight(this)) Advances.grant(List.of(one), "that_one_was_a_sheep");
        }
    }

    private void shrink() {
        entityData.set(THIN, true);
        growsIn = REGROWS;
    }

    // ------------------------------------------------------------------------- it weighs next to nothing
    /** To this height above where it stood, and nowhere else. */
    private void hover(double high) {
        if (straight == null) return;
        setDeltaMovement(Math.clamp((straight.x - getX()) * 0.3, -0.1, 0.1), Math.clamp(ground + high - getY(), -0.12, 0.12), Math.clamp((straight.z - getZ()) * 0.3, -0.1, 0.1));
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (thin() && !acts().busy() && --growsIn <= 0) entityData.set(THIN, false);
        if (acts().is(RISE) || acts().is(RAIN)) return;
        straight = null;
        if (onGround()) {
            if (tickCount % 10 == 0 && firm(level, blockPosition())) stood = blockPosition();
            return;
        }
        if (isInWater() || isPassenger()) return;
        Vec3 goes = getDeltaMovement();
        if (goes.y < SLOW) setDeltaMovement(goes.x, SLOW, goes.z);
        if (below(level)) return;
        if (tickCount % 20 == 0 && (stood == null || !firm(level, stood))) stood = nearest(level);                      // that is gone as well: then where there still is something
        if (stood == null) return;
        Vec3 home = Vec3.atBottomCenterOf(stood).add(0, 0.6, 0).subtract(position());                               // there is nothing down there. Then not down there
        if (home.length() > 0.3) setDeltaMovement(home.normalize().scale(Math.min(0.22, home.length())));
    }

    private static boolean firm(Level level, BlockPos feet) { return level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP); }

    private @Nullable BlockPos nearest(ServerLevel level) {
        BlockPos best = null;
        double least = 99;
        for (BlockPos p : BlockPos.betweenClosed(blockPosition().offset(-8, -6, -8), blockPosition().offset(8, 2, 8))) {
            double far = p.distToCenterSqr(position());
            if (far >= least || !firm(level, p) || !level.noCollision(new AABB(p).deflate(0.02))) continue;
            best = p.immutable();
            least = far;
        }
        return best;
    }

    private boolean below(ServerLevel level) {
        BlockPos.MutableBlockPos p = blockPosition().mutable();
        for (int k = 0; k < 12; k++, p.move(0, -1, 0)) if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) return true;
        return false;
    }

    @Override public boolean causeFallDamage(double distance, float times, DamageSource source) { return false; }

    @Override public boolean isPushable() { return onGround() && super.isPushable(); }

    // ------------------------------------------------------------------------- to the shearers it is all the same
    @Override public boolean readyForShearing() { return isAlive() && !isBaby() && !thin() && !acts().busy(); }

    @Override
    public void shear(ServerLevel level, SoundSource source, ItemStack tool) {
        errand().forget();
        level.playSound(null, this, SoundEvents.SHEEP_SHEAR, source, 1, 1.2F);
        level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.8, getZ(), 12, 0.4, 0.3, 0.4, 0.02);
        spawnAtLocation(level, new ItemStack(wool(), 1 + random.nextInt(2)), 0.8F);
        shrink();
    }

    static net.minecraft.world.item.Item wool() { return net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(dev.frostbound.Frostbound.id("cloud_wool")); }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(Items.SHEARS) || !readyForShearing()) return super.mobInteract(player, hand);
        if (level() instanceof ServerLevel level) {
            shear(level, SoundSource.PLAYERS, held);
            gameEvent(GameEvent.SHEAR, player);
            held.hurtAndBreak(1, player, hand.asEquipmentSlot());
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("grows_in", thin() ? Math.max(1, growsIn) : 0);
        output.storeNullable("stood", BlockPos.CODEC, stood);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        growsIn = input.getIntOr("grows_in", 0);
        entityData.set(THIN, growsIn > 0);
        stood = input.read("stood", BlockPos.CODEC).orElse(null);
    }
}
