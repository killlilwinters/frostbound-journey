package dev.frostbound.wild.fjord;

import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * They keep the breathing holes in the fjord open, and they keep whatever comes up in them: a bosun's pipe from a ship, and the glass floats of the nets. One of them can balance a float on its nose. It pipes all hands on
 * deck for that, and they come, and they sit down in a half circle ({@link Show}). They know how it ends.
 *
 * <p>Give one of them a glass float and it begins at once. What you have given it comes back to you, if it is still whole.
 */
public class BosunSeal extends WildAnimal {
    static final Act WATCH = Act.looping("misc.watch", 1200, true), PIPE = Act.still("misc.pipe", 34), FETCH = Act.still("misc.fetch", 60), BALANCE = Act.still("misc.balance", 44), TOSS = Act.still("misc.toss", 44),
        FUMBLE = Act.still("misc.fumble", 52), SILENCE = Act.looping("misc.silence", 50, true), SHAME = Act.still("misc.shame", 56), CLAP = Act.still("misc.clap", 40), CLAP_ONCE = Act.still("misc.clap_once", 20),
        BOW = Act.still("misc.bow", 48), GIVE = Act.still("misc.give", 48);
    static final double MEET = 16;

    @Nullable Show show;
    /** Somebody has lent it a float, and it has not given it back yet. */
    private boolean owes;

    public BosunSeal(EntityType<? extends BosunSeal> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createAnimalAttributes().add(Attributes.MAX_HEALTH, 12).add(Attributes.MOVEMENT_SPEED, 0.17).add(Attributes.STEP_HEIGHT, 1).add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1);
    }

    @Override protected Act[] repertoire() { return new Act[] {WATCH, PIPE, FETCH, BALANCE, TOSS, FUMBLE, SILENCE, SHAME, CLAP, CLAP_ONCE, BOW, GIVE}; }

    @Override public boolean isFood(ItemStack stack) { return stack.is(Items.COD) || stack.is(Items.SALMON); }

    /** Three minutes under water are nothing to it. */
    @Override public int getMaxAirSupply() { return 3600; }

    @Override public boolean isPushable() { return show == null && super.isPushable(); }

    /** The float goes up a good way. */
    @Override public int getMaxHeadXRot() { return 60; }

    // ------------------------------------------------------------------------- the show
    @Override protected boolean inTheMood() { return show == null && super.inTheMood(); }

    boolean free() { return show == null && isAlive() && !isBaby() && !acts().busy() && !errand().busy() && !isLeashed() && !isInLove() && !isPassenger() && getLastHurtByMob() == null && onGround(); }

    /** Somebody has to watch, and there has to be a place where everybody can sit and see. */
    @Override
    public boolean perform(ServerLevel level) {
        if (!free()) return false;
        List<BosunSeal> crowd = new ArrayList<>(level.getEntitiesOfClass(BosunSeal.class, getBoundingBox().inflate(MEET, 5, MEET), s -> s != this && s.free()));
        crowd.sort(Comparator.comparingDouble(this::distanceToSqr));
        return !crowd.isEmpty() && Show.begin(level, this, crowd.subList(0, Math.min(crowd.size(), Show.SEATS)));
    }

    /** Everybody needs the ice under them. */
    @Override public boolean goesOn(ServerLevel level, Act act, int gone) { return super.goesOn(level, act, gone) && (show == null || show.holds(level, this)); }

    @Override protected void letItBe() { if (show != null) show.end(); }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(FjordLife.GLASS_FLOAT) || isBaby()) return super.mobInteract(player, hand);
        if (!(level() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        if (show != null || owes || !perform(level)) {                                                            // nobody there, or no room: it says so, and you keep it
            playAmbientSound();
            return InteractionResult.CONSUME;
        }
        stack.consume(1, player);
        owes = true;
        setPersistenceRequired();
        return InteractionResult.SUCCESS;
    }

    boolean owes() { return owes; }

    /** It is in a thousand pieces. That settles it. */
    void broken() { owes = false; }

    void giveBack(ServerLevel level) {
        owes = false;
        spawnAtLocation(level, new ItemStack(FjordLife.GLASS_FLOAT.get()));
    }

    /** It has rolled there, and there it lies. */
    void giveBack(ServerLevel level, Vec3 at) {
        owes = false;
        level.addFreshEntity(new ItemEntity(level, at.x, at.y, at.z, new ItemStack(FjordLife.GLASS_FLOAT.get()), 0, 0, 0));
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && show != null) show.end();
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        if (owes && level() instanceof ServerLevel level) giveBack(level);
        super.die(source);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (show != null) show.tick(level, this);
        else if (owes) giveBack(level);                                                                           // it has been disturbed, or the world was shut in the middle of it
    }

    void turn(float yaw, float most) {
        float to = net.minecraft.util.Mth.approachDegrees(yBodyRot, yaw, most);
        setYRot(to);
        yBodyRot = to;
    }

    float voice() { return 0.9F + (getId() % 5) * 0.05F; }

    // ------------------------------------------------------------------------- the rest of it
    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(FjordLife.GALUMPH.get(), 0.4F, voice()); }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("owes_a_float", owes);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        owes = input.getBooleanOr("owes_a_float", false);
    }
}
