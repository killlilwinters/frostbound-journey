package dev.frostbound.wild.marshmallow;

import dev.frostbound.citadel.Advances;
import dev.frostbound.sweet.SweetItems;
import dev.frostbound.survival.WarmthManager;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A bear like a heap of snow somebody has held too close to a fire. It has watched how it is done: it looks for a campfire that burns, sits down before it, puts a marshmallow on a stick and turns it very slowly. White,
 * cream, gold. Then it looks away, only for a moment. It eats the black thing all the same.
 *
 * <p>For somebody who brings it a marshmallow it does not look away. Theirs comes out golden. And whoever sits down beside it is a little warmer.
 */
public class MallowBear extends WildAnimal {
    static final Act SIT = Act.still("misc.sit", 30), READY = Act.still("misc.ready", 36), TOAST = Act.still("misc.toast", 80), ALIGHT = Act.still("misc.alight", 40), BLOW = Act.still("misc.blow", 40),
        REGARD = Act.still("misc.regard", 30), EAT = Act.still("misc.eat", 48), UP = Act.still("misc.up", 24), TEND = Act.still("misc.tend", 80), OFFER = Act.still("misc.offer", 48);
    /** How far from the middle of the fire it sits; its stick is as long as that. */
    static final int AWAY = 2;
    private static final int REACH = 14, HIGH = 4;

    private @Nullable BlockPos fire;
    private Vec3 seat = Vec3.ZERO;
    /** Whose marshmallow it is, if it is not its own. It gives it back whatever happens. */
    private @Nullable UUID guest;
    private boolean owes;

    public MallowBear(EntityType<? extends MallowBear> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createAnimalAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.21).add(Attributes.STEP_HEIGHT, 1).add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    @Override protected Act[] repertoire() { return new Act[] {SIT, READY, TOAST, ALIGHT, BLOW, REGARD, EAT, UP, TEND, OFFER}; }

    @Override public boolean isFood(ItemStack stack) { return stack.is(SweetItems.MARSHMALLOW) || stack.is(Items.SWEET_BERRIES); }

    boolean hasGuest() { return owes; }

    // ------------------------------------------------------------------------- where to
    @Override
    public boolean perform(ServerLevel level) {
        if (owes || acts().busy() || errand().busy() || !onGround()) return false;
        for (BlockPos one : fires(level)) for (Direction d : sides(one)) {
            Vec3 place = seat(level, one, d);
            if (place == null || !errand().begin(place, Vec3.atBottomCenterOf(one), 0.3, 1.1, 200, () -> sit(one, place), this::letItBe)) continue;       // nearer than others go: once it sits it cannot take another step
            return true;
        }
        return false;
    }

    private void sit(BlockPos at, Vec3 place) {
        fire = at;
        seat = place;
        acts().start(SIT);
    }

    static boolean burns(Level level, BlockPos at) { return CampfireBlock.isLitCampfire(level.getBlockState(at)); }

    /** The fires that burn, nearest first; no more than three, because looking for ways is work. */
    private List<BlockPos> fires(ServerLevel level) {
        List<BlockPos> all = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(blockPosition().offset(-REACH, -HIGH, -REACH), blockPosition().offset(REACH, HIGH, REACH))) if (burns(level, p) && level.getBlockState(p.above()).isAir()) all.add(p.immutable());
        all.sort(Comparator.comparingDouble(p -> p.distSqr(blockPosition())));
        return all.subList(0, Math.min(3, all.size()));
    }

    private List<Direction> sides(BlockPos one) {
        return Direction.Plane.HORIZONTAL.stream().sorted(Comparator.comparingDouble(d -> distanceToSqr(Vec3.atBottomCenterOf(one.relative(d, AWAY))))).toList();
    }

    /** A place to sit on that side: firm, as high as the fire is, with nothing in between, and nobody there yet. */
    private @Nullable Vec3 seat(ServerLevel level, BlockPos one, Direction d) {
        BlockPos p = one.relative(d, AWAY), between = one.relative(d);
        BlockState low = level.getBlockState(p), front = level.getBlockState(between);
        double high = low.getCollisionShape(level, p).isEmpty() ? 0 : low.getCollisionShape(level, p).max(Direction.Axis.Y);
        if (high > 0.2 || !level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP) || !level.getFluidState(p).isEmpty()) return null;
        if (!front.getCollisionShape(level, between).isEmpty() && front.getCollisionShape(level, between).max(Direction.Axis.Y) > 0.2 || !level.getBlockState(between.above()).getCollisionShape(level, between.above()).isEmpty()) return null;
        Vec3 place = Vec3.atBottomCenterOf(p).add(0, high, 0);
        AABB body = getDimensions(getPose()).makeBoundingBox(place).deflate(0.05, 0, 0.05).move(0, 0.05, 0);
        return level.noBlockCollision(this, body) && level.getEntitiesOfClass(MallowBear.class, body, e -> e != this).isEmpty() ? place : null;
    }

    // ------------------------------------------------------------------------- for somebody else
    /** Give it a marshmallow by a fire, and it knows what it is for. Without a fire it is something to eat. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(SweetItems.MARSHMALLOW) && !isBaby() && !acts().busy() && !owes && level() instanceof ServerLevel level && !player.isSecondaryUseActive()) {
            errand().forget();
            if (perform(level)) {
                usePlayerItem(player, hand, stack);
                guest = player.getUUID();
                owes = true;
                return InteractionResult.SUCCESS_SERVER;
            }
        }
        return super.mobInteract(player, hand);
    }

    /** It could not do it: here it is back. */
    private void giveBack(ServerLevel level) {
        owes = false;
        guest = null;
        spawnAtLocation(level, new ItemStack(SweetItems.MARSHMALLOW.get()));
    }

    private void offer(ServerLevel level) {
        Player to = guest == null ? null : level.getPlayerByUUID(guest);
        Vec3 side = Vec3.directionFromRotation(0, yBodyRot + 90), ahead = Vec3.directionFromRotation(0, yBodyRot), from = position().add(side.scale(1.5)).add(ahead).add(0, 0.95, 0);
        Vec3 way = to == null || distanceToSqr(to) > 256 ? side.scale(0.1) : to.position().add(0, 0.8, 0).subtract(from);
        ItemEntity one = new ItemEntity(level, from.x, from.y, from.z, new ItemStack(SweetItems.TOASTED_MARSHMALLOW_SKEWER.get()));
        one.setDeltaMovement(way.scale(0.09).add(0, 0.16, 0));
        one.setPickUpDelay(8);
        level.addFreshEntity(one);
        level.sendParticles(ParticleTypes.HEART, getX(), getY() + 1.9, getZ(), 2, 0.3, 0.1, 0.3, 0);
        if (to instanceof ServerPlayer p) Advances.grant(List.of(p), "golden_brown");
        owes = false;
        guest = null;
    }

    // ------------------------------------------------------------------------- how it is done
    /** Where the marshmallow is: over the fire, or before its nose. */
    private Vec3 tip(double far, double high) { return position().add(Vec3.directionFromRotation(0, yBodyRot).scale(far)).add(0, high, 0); }

    private void puff(ServerLevel level, ParticleOptions what, Vec3 at, int how, double wide, double fast) { level.sendParticles(what, at.x, at.y, at.z, how, wide, wide, wide, fast); }

    private void say(java.util.function.Supplier<SoundEvent> what, float volume, float pitch) { playSound(what.get(), volume, pitch * (0.95F + random.nextFloat() * 0.1F)); }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (fire == null || position().distanceToSqr(seat) > 2.2) {                                                 // somebody has pushed it away
            acts().stop();
            return;
        }
        if (act == UP) return;
        keep();
        if (gone % 20 == 10) for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(2, 1, 2))) WarmthManager.add(p, 1.5F);
        if (act == SIT && gone == 17) {
            say(MarshmallowLife.SIT_DOWN, 0.8F, 1);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState()), getX(), getY() + 0.1, getZ(), 18, 0.6, 0.05, 0.6, 0.05);
        } else if (act == READY && (gone == 9 || gone == 26)) say(gone == 9 ? MarshmallowLife.STICK : MarshmallowLife.SQUISH, 0.7F, 1);
        else if (act == TOAST || act == TEND) {
            if (gone % 24 == 6) say(MarshmallowLife.SIZZLE, 0.35F, 1.2F);
            if (gone > 20 && gone % 12 == 0) puff(level, ParticleTypes.WHITE_SMOKE, tip(AWAY, 1.1), 1, 0.05, 0.005);
            if (act == TOAST && gone == 64) say(MarshmallowLife.CATCH, 0.8F, 1.1F);
            if (act == TOAST && gone > 64 && gone % 3 == 0) puff(level, ParticleTypes.SMALL_FLAME, tip(AWAY, 1.1), 1, 0.08, 0.01);
        } else if (act == ALIGHT) {
            if (gone == 2) say(MarshmallowLife.CATCH, 0.9F, 0.9F);
            if (gone % 3 == 0) puff(level, ParticleTypes.SMALL_FLAME, tip(AWAY, 1.15), 1, 0.08, 0.01);
            if (gone % 6 == 0) puff(level, ParticleTypes.SMOKE, tip(AWAY, 1.4), 2, 0.05, 0.02);
        } else if (act == BLOW) {
            if (gone == 7) {
                say(MarshmallowLife.BLOW, 0.5F, 1.3F);
                puff(level, ParticleTypes.FLAME, tip(1.15, 1.35), 6, 0.08, 0.03);
            } else if (gone == 25) {
                say(MarshmallowLife.BLOW, 1, 0.9F);
                for (int k = 0; k < 6; k++) breath(level);
            } else if (gone == 29) {
                say(MarshmallowLife.OUT, 0.6F, 1.2F);
                puff(level, ParticleTypes.LARGE_SMOKE, tip(1.3, 1.25), 6, 0.1, 0.03);
            } else if (gone > 29 && gone % 3 == 0) puff(level, ParticleTypes.SMOKE, tip(1.2, 1.3), 1, 0.04, 0.02);
        } else if (act == REGARD) {
            if (gone % 6 == 0) puff(level, ParticleTypes.SMOKE, tip(1.15, 1.35), 1, 0.04, 0.02);
        } else if (act == EAT && gone >= 10 && gone < 40 && (gone - 10) % 4 == 0) {
            say(MarshmallowLife.CHEW, 0.6F, 0.9F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COAL_BLOCK.defaultBlockState()), tip(0.6, 1.22).x, tip(0.6, 1.22).y, tip(0.6, 1.22).z, 3, 0.08, 0.04, 0.08, 0.02);
        } else if (act == OFFER && gone == 26) {
            say(MarshmallowLife.OFFER_SOUND, 0.7F, 1);
            offer(level);
        }
    }

    /** The fire burns, and it still sits as high as it has sat down. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) { return super.goesOn(level, act, gone) && (act == UP || fire == null || burns(level, fire) && Math.abs(getY() - seat.y) < 0.6); }

    /** It gets up; if it was only just sitting down it need not. */
    @Override
    public void brokenOff(ServerLevel level, Act act) {
        super.brokenOff(level, act);
        if (act != SIT && act != UP && onGround()) acts().start(UP);
    }

    private void breath(ServerLevel level) {
        Vec3 from = tip(0.8, 1.3), way = Vec3.directionFromRotation(4, yBodyRot);
        level.sendParticles(ParticleTypes.WHITE_SMOKE, from.x, from.y, from.z, 0, way.x + random.nextGaussian() * 0.1, way.y + random.nextGaussian() * 0.06, way.z + random.nextGaussian() * 0.1, 0.16);
    }

    /** On the spot, and with the nose to the fire: the stick is exactly as long as it has to be. */
    private void keep() {
        Vec3 to = Vec3.atBottomCenterOf(fire).subtract(seat), step = seat.subtract(position()).multiply(1, 0, 1);
        if (step.lengthSqr() > 1.0E-4) setPos(position().add(step.scale(0.12)));
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90;
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
        setXRot(0);
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == SIT) acts().start(READY);
        else if (act == READY) acts().start(owes ? TEND : TOAST);
        else if (act == TOAST) acts().start(ALIGHT);
        else if (act == ALIGHT) acts().start(BLOW);
        else if (act == BLOW) acts().start(REGARD);
        else if (act == REGARD) acts().start(EAT);
        else if (act == TEND) acts().start(OFFER);
        else if (act == EAT) {
            Advances.grant(level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(16)), "black_otis");
            heal(4);
            acts().start(UP);
        } else if (act == OFFER) acts().start(UP);
        else if (act == UP) fire = null;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (owes && !acts().busy() && !errand().busy()) giveBack(level);
    }

    @Override
    public void die(DamageSource source) {
        if (owes && level() instanceof ServerLevel level) giveBack(level);
        super.die(source);
    }

    @Override public int getMaxHeadYRot() { return 50; }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (owes) output.putBoolean("Owes", true);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        owes = input.getBooleanOr("Owes", false);
    }
}
