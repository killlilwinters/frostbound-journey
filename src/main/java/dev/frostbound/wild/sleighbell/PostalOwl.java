package dev.frostbound.wild.sleighbell;

import com.geckolib.animation.RawAnimation;
import dev.frostbound.citadel.Advances;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import dev.frostbound.wild.tinsel.Footing;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * It carries the post, and it is honest, except for this: it cannot leave a letter alone. It sits down where it thinks that nobody sees it, looks to the left, to the right and all the way round, opens the letter and
 * reads it, line by line, faster and faster. Then it cannot believe what it has read. It seals the letter again, stamps on it until nobody can tell, and is gone.
 */
public class PostalOwl extends WildAnimal {
    static final Act WATCH = Act.still("misc.watch", 64), OPEN = Act.still("misc.open", 36), READ = Act.still("misc.read", 68), SHOCK = Act.still("misc.shock", 36), SEAL = Act.still("misc.seal", 56);
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("misc.fly");
    /** Somebody this near can read along. Whoever sneaks gets nearer. */
    private static final double NOSY = 2.4, QUIET = 1.4;

    private Vec3 seat = Vec3.ZERO;

    public PostalOwl(EntityType<? extends PostalOwl> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl<>(this, 10, false);
    }

    /** It looks far ahead: a way through the air has many more turnings than one on the ground. */
    static AttributeSupplier.Builder traits() {
        return createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.FLYING_SPEED, 0.5).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FOLLOW_RANGE, 48);
    }

    @Override protected Act[] repertoire() { return new Act[] {WATCH, OPEN, READ, SHOCK, SEAL}; }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.removeAllGoals(goal -> goal instanceof WaterAvoidingRandomStrollGoal);
        goalSelector.addGoal(8, new WaterAvoidingRandomFlyingGoal(this, 1));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation wings = new FlyingPathNavigation(this, level);
        wings.setCanOpenDoors(false);
        wings.setCanFloat(true);
        return wings;
    }

    @Override protected boolean omnidirectionalAirMover() { return true; }

    @Override protected RawAnimation loop() { return onGround() ? IDLE : FLY; }

    @Override public boolean isFood(ItemStack stack) { return stack.is(Items.RABBIT) || stack.is(Items.BREAD); }

    @Override public boolean causeFallDamage(double distance, float by, DamageSource source) { return false; }

    // ------------------------------------------------------------------------- a place where nobody sees it
    /** That is what it thinks. It has to be in full view of whoever is nearest, a little above the ground if there is such a thing, and never on the way to them. */
    @Override
    public boolean perform(ServerLevel level) {
        Player near = level.getNearestPlayer(this, AUDIENCE);
        if (near == null) return false;
        record Seat(BlockPos at, double worth) {}
        List<Seat> seats = new ArrayList<>();
        Vec3 view = near.getViewVector(1).multiply(1, 0, 1).normalize();
        for (int k = 0; k < 48; k++) {
            double a = random.nextDouble() * Math.PI * 2, far = 4.5 + random.nextDouble() * 5;
            BlockPos p = Footing.near(level, BlockPos.containing(near.getX() + Math.cos(a) * far, near.getY() + 1, near.getZ() + Math.sin(a) * far), 3, 4, 2);
            if (p == null || !Footing.clear(level, near.getEyePosition(), Vec3.atBottomCenterOf(p).add(0, 0.5, 0), near)) continue;
            double ahead = view.dot(new Vec3(p.getX() + 0.5 - near.getX(), 0, p.getZ() + 0.5 - near.getZ()).normalize());
            seats.add(new Seat(p, 3 * ahead + Math.min(2, p.getY() - near.getY()) + (Footing.clear(level, getEyePosition(), Vec3.atBottomCenterOf(p).add(0, 0.5, 0), this) ? 1.5 : 0) + random.nextDouble()));
        }
        seats.sort(Comparator.comparingDouble(s -> -s.worth));
        for (int k = 0; k < Math.min(6, seats.size()); k++) {
            Vec3 at = Vec3.atBottomCenterOf(seats.get(k).at), aside = near.position().subtract(at).yRot((random.nextBoolean() ? 1 : -1) * 0.7F);            // so that one sees the letter from the side, and the face
            if (goThen(at, at.add(aside), () -> {
                seat = at;
                acts().start(WATCH);
            })) return true;
        }
        return false;
    }

    private boolean watched(ServerLevel level) {
        for (Player one : level.players()) if (!one.isSpectator() && one.distanceToSqr(this) < (one.isShiftKeyDown() ? QUIET * QUIET : NOSY * NOSY)) return true;
        return false;
    }

    // ------------------------------------------------------------------------- the play
    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == WATCH) {
            if (gone < 8) setDeltaMovement(seat.subtract(position()).scale(0.35));                                 // it alights
        } else if (act == OPEN) {
            if (gone == 22 || gone == 27) playSound(SleighBellLife.OPEN.get(), 0.8F, gone == 22 ? 1 : 1.2F);
        } else if (act == READ) {
            if (gone == 18 || gone == 34 || gone == 46 || gone == 55) playSound(SleighBellLife.LINE.get(), 0.6F, 0.9F + gone * 0.006F);
            if (gone > 8 && watched(level)) acts().start(SHOCK);
        } else if (act == SHOCK) {
            if (gone != 1) return;
            playSound(SleighBellLife.SHOCK.get(), 0.9F, 1);
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Items.FEATHER), getX(), getY() + 0.6, getZ(), 8, 0.25, 0.25, 0.25, 0.04);
            for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < 20 * 20 && !one.isSpectator()) Advances.grant(List.of(one), "secrecy_of_the_post");
        } else if (act == SEAL && (gone == 16 || gone == 21 || gone == 27)) {
            playSound(SleighBellLife.STAMP.get(), 0.6F, 0.9F + (gone - 16) * 0.02F);
            level.sendParticles(ParticleTypes.SNOWFLAKE, getX() + getForward().x * 0.4, getY() + 0.1, getZ() + getForward().z * 0.4, 4, 0.15, 0.05, 0.15, 0.02);
        }
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == WATCH) {
            if (onGround()) acts().start(OPEN);                                                                   // somebody has taken its seat away
        } else if (act == OPEN) acts().start(READ);
        else if (act == READ) acts().start(SHOCK);
        else if (act == SHOCK) acts().start(SEAL);
        else if (act == SEAL) away(level);
    }

    /** Nothing has happened here. */
    private void away(ServerLevel level) {
        Player near = level.getNearestPlayer(this, AUDIENCE);
        Vec3 from = near == null ? getForward() : position().subtract(near.position()).multiply(1, 0, 1).normalize();
        for (int k = 0; k < 10; k++) {
            Vec3 way = from.yRot((random.nextFloat() - 0.5F) * 2.4F).scale(8 + random.nextInt(6));
            BlockPos p = Footing.near(level, BlockPos.containing(position().add(way.x, 3, way.z)), 4, 7, 2);
            if (p != null && errand().begin(Vec3.atBottomCenterOf(p), null, 0.8, 1.4, 160, () -> {}, () -> {})) return;
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        Vec3 way = getDeltaMovement();
        if (!onGround() && way.y < 0) setDeltaMovement(way.multiply(1, 0.6, 1));
        if (!level().isClientSide() && !onGround() && tickCount % 10 == 0) playSound(SleighBellLife.FLAP.get(), 0.25F, 1);
    }
}
