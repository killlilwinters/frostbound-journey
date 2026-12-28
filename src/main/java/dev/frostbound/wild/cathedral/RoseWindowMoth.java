package dev.frostbound.wild.cathedral;

import com.geckolib.animation.RawAnimation;
import dev.frostbound.tale.CathedralBlocks;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import dev.frostbound.wild.tinsel.Footing;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * When the great window broke, the panes did not want to lie in the snow. Each of them is a quarter of a rose. When there are four of them, they put it together again ({@link RoseWindow}), and the last one always has it the
 * wrong way round. One that has nobody to do it with opens its wings to the light by itself, and turns until something colored falls on the snow.
 */
public class RoseWindowMoth extends WildAnimal {
    static final Act WAIT = Act.looping("misc.wait", 400, true), WRONG = Act.still("window.wrong", 80), SPREAD = Act.still("solo.spread", 100), FLAKE = Act.still("solo.flake", 60);
    static final Act[] ENTER = each(3, k -> Act.still("window.enter_" + k, 20)), HOLD = each(4, k -> Act.looping("window.hold_" + k, 400, true)), STARE = each(3, k -> Act.still("window.stare_" + k, 80)),
        SHINE = each(4, k -> Act.still("window.shine_" + k, 140)), LEAVE = each(4, k -> Act.still("window.leave_" + k, 16));
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("misc.fly");
    /** From so far away they come together. */
    private static final double TOGETHER = 16;

    @Nullable RoseWindow window;
    @Nullable StainedLight light() { return light; }

    /** By the clock of the world: until then it has had enough. */
    long tired;
    private @Nullable StainedLight light;

    public RoseWindowMoth(EntityType<? extends RoseWindowMoth> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl<>(this, 12, false);
    }

    private static Act[] each(int many, java.util.function.IntFunction<Act> how) { return java.util.stream.IntStream.range(0, many).mapToObj(how).toArray(Act[]::new); }

    static AttributeSupplier.Builder traits() {
        return createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.FLYING_SPEED, 0.5).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FOLLOW_RANGE, 48);
    }

    @Override protected Act[] repertoire() { return Stream.of(new Act[] {WAIT, WRONG, SPREAD, FLAKE}, ENTER, HOLD, STARE, SHINE, LEAVE).flatMap(Stream::of).toArray(Act[]::new); }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.removeAllGoals(goal -> goal instanceof WaterAvoidingRandomStrollGoal);
        goalSelector.addGoal(8, new WaterAvoidingRandomFlyingGoal(this, 1));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation wings = new Wings(this, level);
        wings.setCanOpenDoors(false);
        wings.setCanFloat(true);
        return wings;
    }

    /** The game looks along a thread whether a corner may be cut, and then the wings stick to the wall. This one flies all the way round. */
    private static final class Wings extends FlyingPathNavigation {
        private Wings(RoseWindowMoth moth, Level level) { super(moth, level); }
        @Override protected boolean canMoveDirectly(Vec3 from, Vec3 to) { return false; }
        /** The game counts detours it has only thought about as if they had been flown: with a wall in between, a place five blocks away was too far for 32. */
        @Override public @Nullable Path createPath(BlockPos to, int near, int longest) { return super.createPath(to, near, Math.max(longest, 64)); }
        @Override public float getMaxVerticalDistanceToWaypoint() { return 0.5F; }
    }

    @Override protected boolean omnidirectionalAirMover() { return true; }
    @Override public boolean isFood(ItemStack stack) { return stack.is(CathedralBlocks.CRIMSON_FROST_ROSE.asItem()) || stack.is(CathedralBlocks.TALL_CRIMSON_FROST_ROSE.asItem()); }
    @Override public boolean causeFallDamage(double distance, float by, DamageSource source) { return false; }

    /** Is it in the window, or before its place there? Then it hangs in the air as if somebody had hung it up. */
    public boolean hangs() {
        Act now = acts() == null ? null : acts().now();
        return now != null && now != SPREAD && now != FLAKE;
    }

    /** Both sides can tell from the act, so that nothing has to be given back afterward. */
    @Override public boolean isNoGravity() { return hangs() || super.isNoGravity(); }

    /** Three that hang there already would push the fourth away for ever. */
    @Override public boolean isPushable() { return window == null && !hangs() && super.isPushable(); }

    @Override protected RawAnimation loop() { return onGround() ? IDLE : FLY; }

    // ------------------------------------------------------------------------- the scene
    @Override protected boolean inTheMood() { return free(level().getGameTime()) && super.inTheMood(); }

    boolean free(long now) { return window == null && now >= tired && isAlive() && !isBaby() && !acts().busy() && !errand().busy() && !isPassenger() && !isLeashed() && !isInLove(); }

    @Override
    public boolean perform(ServerLevel level) {
        long now = level.getGameTime();
        if (!free(now)) return false;
        List<RoseWindowMoth> near = level.getEntitiesOfClass(RoseWindowMoth.class, getBoundingBox().inflate(TOGETHER), one -> one.free(now));
        near.sort(Comparator.comparingDouble(this::distanceToSqr));
        Player sees = level.getNearestPlayer(this, AUDIENCE);
        return near.size() >= 4 ? RoseWindow.begin(level, near.subList(0, 4), sees) : alone(level, sees);
    }

    /** Somewhere in the snow in front of whoever is there. */
    private boolean alone(ServerLevel level, @Nullable Player sees) {
        for (int far = 2; far <= 6; far++) for (int k = 0; k < 8; k++) {
            double a = Math.PI / 4 * k + getId();
            BlockPos p = Footing.near(level, BlockPos.containing(getX() + Math.cos(a) * far, getY(), getZ() + Math.sin(a) * far), 2, 6, 2);
            if (p == null) continue;
            Vec3 at = Vec3.atBottomCenterOf(p);
            if (sees != null && (sees.distanceToSqr(at) < 2.5 * 2.5 || !Footing.clear(level, sees.getEyePosition(), at.add(0, 0.4, 0), sees))) continue;
            if (goThen(at, sees == null ? at.add(getForward()) : sees.position(), () -> acts().start(SPREAD))) return true;
        }
        return false;
    }

    /** For the window there has to be room as long as it hangs there. Whoever is alone needs the ground, and the snow its light lies on. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        if (window != null) return window.fits(level);
        return super.goesOn(level, act, gone) && !level.noBlockCollision(this, getBoundingBox().move(0, -1, 0)) && (light == null || light.lies(level));
    }

    /** One of them has something better to do, or is afraid: there is no window with a hole in it. */
    @Override protected void letItBe() { if (window != null) window.end(false); }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && window != null) window.end(false);
        if (hurt) dark();
        return hurt;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (window != null) window.tick(level, this);
        if (light != null && !acts().is(SPREAD) && !acts().is(FLAKE)) dark();
    }

    /** The last bit of the way to where it belongs, slower and slower, and it turns while it still glides; and then not a hair away from there. */
    void settle(Vec3 seat, float yaw) {
        setDeltaMovement(Vec3.ZERO);
        Vec3 off = seat.subtract(position());
        double far = off.length();
        if (far > 1.0E-3) move(MoverType.SELF, far < 0.012 ? off : off.scale(Math.min(0.15, far * 0.2) / far));
        float round = net.minecraft.util.Mth.wrapDegrees(yaw - getYRot());
        setYRot(Math.abs(round) < 1 ? yaw : getYRot() + Math.clamp(round * 0.22F, -12, 12));
        setXRot(0);
        yBodyRot = yHeadRot = getYRot();
    }

    /** It is over. They do not all drop out of the air: each of them flies off its own way and sits down somewhere in the snow. */
    void scatter(ServerLevel level, Vec3 way) {
        double a = Math.atan2(way.z, way.x);
        for (int k = 0; k < 8; k++) {
            double b = a + (k % 2 == 0 ? 0.45 : -0.45) * ((k + 1) / 2), far = 3 + random.nextDouble();
            BlockPos p = Footing.near(level, BlockPos.containing(getX() + Math.cos(b) * far, getY() - 1, getZ() + Math.sin(b) * far), 2, 6, 2);
            if (p != null && errand().begin(Vec3.atBottomCenterOf(p), null, 0.7, 0.9, 140, () -> {}, () -> {})) return;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && hangs()) yBodyRot = yHeadRot = getYRot();                                    // the game would let the body follow in its own time
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == SPREAD) {
            if (gone == 18) playSound(CathedralLife.FLAP.get(), 0.6F, 0.7F);
            if (gone != 82) return;
            BlockPos on = BlockPos.containing(position().add(getForward().multiply(1, 0, 1).normalize().scale(1.2)));
            light = new StainedLight(Vec3.atBottomCenterOf(on), 0.6);
            light.show(level, 0, 9);
            playSound(CathedralLife.CHORD.get(), 0.6F, 1.2F);
        } else if (act == FLAKE) {
            if (gone < 28 && gone % 2 == 0) level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 1.9 - gone * 0.045, getZ(), 1, 0, 0, 0, 0);
            if (gone == 30) playSound(CathedralLife.SHIVER.get(), 0.8F, 1);
        }
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (window != null) acts().start(HOLD[window.moths.indexOf(this)]);
        else if (act == SPREAD) acts().start(FLAKE);
        else if (act == FLAKE) {
            dark();
            tired = level.getGameTime() + 1200;
        }
    }

    private void dark() {
        if (light != null && level() instanceof ServerLevel level) light.gone(level);
        light = null;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (window != null) window.end(false);
        dark();
        super.remove(reason);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        Vec3 way = getDeltaMovement();
        if (!onGround() && way.y < 0) setDeltaMovement(way.multiply(1, 0.6, 1));
        if (!level().isClientSide() && !onGround() && !hangs() && tickCount % 9 == 0) playSound(CathedralLife.FLAP.get(), 0.15F, 1.1F);
    }
}
