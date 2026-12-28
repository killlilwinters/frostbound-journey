package dev.frostbound.wild.glacier;

import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * They know that one has to get down the slope somehow, and they know how. It is only a question of who goes first. So they stand in line at the top and leave it to one another, until the last one has had enough and
 * pushes. Whoever pushes is then alone up there ({@link Party}).
 *
 * <p>They walk in single file, and they return a bow: crouch before one.
 */
public class TobogganPenguin extends WildAnimal {
    static final Act WAIT = Act.looping("misc.wait", 1200, true), TAP = Act.looping("misc.tap", 1200, true), PEER = Act.still("misc.peer", 44), AFTER_YOU = Act.still("misc.after_you", 56), BOW = Act.still("misc.bow", 36),
        SHOVE = Act.still("misc.shove", 24), DUST = Act.still("misc.dust", 44), JOLT = Act.still("misc.jolt", 12), TEETER = Act.looping("misc.teeter", 400, true), FLOP = Act.still("misc.flop", 16), SLIDE = Act.looping("misc.slide", 400, true), RISE = Act.still("misc.rise", 34),
        SLIP = Act.still("misc.slip", 26), SLIDE_BACK = Act.looping("misc.slide_back", 400, true), RISE_BACK = Act.still("misc.rise_back", 64), BOWLED = Act.still("misc.bowled", 74), COMPOSE = Act.still("misc.compose", 56);
    static final double MEET = 16;

    @Nullable Party party;
    private int bowed = -200;

    public TobogganPenguin(EntityType<? extends TobogganPenguin> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.STEP_HEIGHT, 1).add(Attributes.SAFE_FALL_DISTANCE, 8);
    }

    @Override protected Act[] repertoire() { return new Act[] {WAIT, TAP, PEER, AFTER_YOU, BOW, SHOVE, DUST, JOLT, TEETER, FLOP, SLIDE, RISE, SLIP, SLIDE_BACK, RISE_BACK, BOWLED, COMPOSE}; }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(7, new SingleFile());
    }

    @Override public boolean isFood(ItemStack stack) { return stack.is(Items.COD) || stack.is(Items.SALMON); }

    @Override public boolean isPushable() { return party == null && super.isPushable(); }

    // ------------------------------------------------------------------------- the scene
    @Override protected boolean inTheMood() { return party == null && super.inTheMood(); }

    boolean free() { return party == null && isAlive() && !isBaby() && !acts().busy() && !errand().busy() && !isLeashed() && !isInLove() && !isPassenger() && getLastHurtByMob() == null; }

    /** It takes two of them at least, and a real slope with room at the top to stand in line and room at the bottom to come to rest. */
    @Override
    public boolean perform(ServerLevel level) {
        if (!free() || !onGround()) return false;
        List<TobogganPenguin> all = new ArrayList<>(List.of(this));
        level.getEntitiesOfClass(TobogganPenguin.class, getBoundingBox().inflate(MEET, 8, MEET), p -> p != this && p.free() && p.onGround()).stream().sorted(Comparator.comparingDouble(this::distanceToSqr)).limit(Party.MOST - 1)
            .forEach(all::add);
        if (all.size() < 2) return false;
        Slope slope = Slope.find(level, this, all.size());
        return slope != null && new Party(slope, all).begin(level);
    }

    @Override protected void letItBe() { if (party != null) party.end(null); }

    @Override public boolean goesOn(ServerLevel level, Act act, int gone) { return super.goesOn(level, act, gone) && (party == null || party.holds(level)); }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (party != null && lies()) setDeltaMovement(0, getDeltaMovement().y, 0);                                  // the blow alone says where it goes now, and not the slope
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && party != null) party.end(this);
        return hurt;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (party != null) party.tick(level, this);
        else if (tickCount % 10 == 0 && tickCount - bowed > 100 && !acts().busy() && !errand().busy() && !isBaby()) answerBow(level);
    }

    /** Somebody bows to it. That it can do as well. */
    private void answerBow(ServerLevel level) {
        Player polite = level.getNearestPlayer(this, 4);
        if (polite == null || !polite.isShiftKeyDown() || polite.isSpectator() || !hasLineOfSight(polite) || polite.getLookAngle().dot(position().subtract(polite.position()).normalize()) < 0.6) return;
        bowed = tickCount;
        turn((float) (Mth.atan2(polite.getZ() - getZ(), polite.getX() - getX()) * Mth.RAD_TO_DEG) - 90, 360);
        acts().start(BOW);
        playSound(GlacierLife.BOW.get(), 0.7F, voice());
    }

    float voice() { return 0.9F + (getId() % 5) * 0.06F; }

    void turn(float yaw, float most) {
        float to = Mth.approachDegrees(yBodyRot, yaw, most);
        setYRot(to);
        yBodyRot = yHeadRot = to;
    }

    // ------------------------------------------------------------------------- the rest of it
    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(GlacierLife.WADDLE.get(), 0.25F, 1.1F); }

    /** What it eats, it swallows whole. */
    @Override protected void playEatingSound() { playSound(SoundEvents.GENERIC_EAT.value(), 0.6F, 1.4F); }

    /** One behind the other, always in the same order. */
    private final class SingleFile extends Goal {
        private @Nullable TobogganPenguin before;

        SingleFile() { setFlags(EnumSet.of(Flag.MOVE)); }

        /** Its steps are counted in the penguin's own ticks: without this every other penguin would never look for its way again. */
        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public boolean canUse() {
            if (isBaby() || party != null || random.nextInt(reducedTickDelay(12)) != 0) return false;
            before = level().getEntitiesOfClass(TobogganPenguin.class, getBoundingBox().inflate(12, 5, 12), p -> p.getId() < getId() && !p.isBaby() && p.isAlive()).stream().max(Comparator.comparingInt(TobogganPenguin::getId))
                .orElse(null);
            return before != null && distanceToSqr(before) > 2.4 * 2.4;
        }

        @Override public boolean canContinueToUse() { return before != null && before.isAlive() && party == null && distanceToSqr(before) > 1.5 * 1.5 && distanceToSqr(before) < 16 * 16; }
        @Override public void tick() { if (before != null && tickCount % 8 == 0) getNavigation().moveTo(before, 1.05); }
        @Override public void start() { if (before != null) getNavigation().moveTo(before, 1.05); }

        @Override
        public void stop() {
            before = null;
            getNavigation().stop();
        }
    }

    // ------------------------------------------------------------------------- for the one who draws it
    /** How far it gets on its back while it turns round once, in blocks. */
    private static final float ROUND = 3.3F;

    private float tilt, tiltBefore, lag, lagBefore, spin, spinBefore;
    private boolean steep;

    /** How steep it goes downhill, in radians, while it slides. Seen from what it does, not from what it wants. */
    float tilt(float partial) { return Mth.lerp(partial, tiltBefore, tilt); }

    /** How far behind its box its belly lies, in blocks: {@link Slope} says why. */
    float lag(float partial) { return Mth.lerp(partial, lagBefore, lag); }

    /** On its back it turns round as far as it slides, in degrees, and when it lies there it only finishes that round. */
    float spin(float partial) { return Mth.lerp(partial, spinBefore, spin); }

    /** Not on its feet, so they do not walk. */
    boolean lies() { return acts().is(FLOP) || acts().is(SLIDE) || acts().is(RISE) || acts().is(SLIP) || acts().is(SLIDE_BACK) || acts().is(RISE_BACK) || acts().is(BOWLED); }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) return;
        tiltBefore = tilt;
        double flat = Math.sqrt(Mth.square(getX() - xo) + Mth.square(getZ() - zo));
        boolean slides = acts().is(SLIDE) || acts().is(SLIDE_BACK) || acts().is(FLOP);
        float to = slides && flat > 0.02 ? (float) Math.clamp(Mth.atan2(yo - getY(), flat), -0.2, 0.95) : 0;
        tilt += (to - tilt) * 0.45F;
        boolean onBelly = slides || acts().is(SLIP);
        steep = onBelly && (steep || tilt > 0.3F);
        lagBefore = lag;
        lag = Mth.approach(lag, onBelly && (!steep || tilt > 0.1F) ? (float) Slope.WIDTH : 0, 0.03F);
        spinBefore = spin;
        if (acts().is(SLIDE_BACK)) spin += (float) flat / ROUND * 360;
        else if (spin > 0) {
            float left = 360 - spin % 360;
            if (left > 359) spin = spinBefore = 0;
            else spin += Math.min(left, 2 + left * 0.12F);
        }
    }
}
