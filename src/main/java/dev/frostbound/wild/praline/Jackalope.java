package dev.frostbound.wild.praline;

import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A hare with antlers, and with everything that comes of having antlers. Two of them cannot meet without settling it. They bow, stand back to back, take ten hops, turn, and stare at each other over the whole distance. Then one of them
 * stamps its foot, and that is all that happens. The other one takes it very badly.
 *
 * <p>What the two of them do together is in {@link Meeting}. Whoever stands by with a carrot may find that it is meant for them; to duck is the right answer.
 */
public class Jackalope extends WildAnimal {
    static final Act BOW = Act.still("misc.bow", 30), BACK = Act.still("misc.back", 28), HOP = Act.still("misc.hop", 9), WHIRL = Act.still("misc.whirl", 16), STARE = Act.still("misc.stare", 40), STAMP = Act.still("misc.stamp", 22),
        FAINT = Act.still("misc.faint", 68), GONE = Act.looping("misc.gone", 600, true), PEEK = Act.still("misc.peek", 44), AGHAST = Act.still("misc.aghast", 32), FAN = Act.still("misc.fan", 64), RISE = Act.still("misc.rise", 44),
        FOLLOW = Act.still("misc.follow", 48), UP = Act.still("misc.up", 10), READY = Act.looping("misc.ready", 600, true);
    /** How far it looks for somebody to be insulted by. */
    private static final double REACH = 14;

    private @Nullable Meeting meeting;

    public Jackalope(EntityType<? extends Jackalope> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.29).add(Attributes.STEP_HEIGHT, 1).add(Attributes.SAFE_FALL_DISTANCE, 6);
    }

    @Override protected Act[] repertoire() { return new Act[] {BOW, BACK, HOP, WHIRL, STARE, STAMP, FAINT, GONE, PEEK, AGHAST, FAN, RISE, FOLLOW, UP, READY}; }

    @Override public boolean isFood(ItemStack stack) { return stack.is(Items.CARROT) || stack.is(Items.GOLDEN_CARROT); }

    @Nullable Meeting meeting() { return meeting; }

    void meets(@Nullable Meeting where) { meeting = where; }

    private boolean free() { return meeting == null && isAlive() && !isBaby() && !isInLove() && !isLeashed() && !isPassenger() && onGround() && !acts().busy() && !errand().busy() && getLastHurtByMob() == null; }

    @Override
    public boolean perform(ServerLevel level) {
        if (!free()) return false;
        List<Jackalope> all = level.getEntitiesOfClass(Jackalope.class, getBoundingBox().inflate(REACH, 4, REACH), one -> one != this && one.free());
        all.sort(Comparator.comparingDouble(this::distanceToSqr));
        return !all.isEmpty() && Meeting.arrange(level, this, all.getFirst());
    }

    @Override protected boolean inTheMood() { return meeting == null && super.inTheMood(); }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (meeting != null) meeting.tick(level);
    }

    @Override public void onAct(ServerLevel level, Act act, int gone) { if (meeting != null) meeting.acts(level, this, act, gone); }

    /** Up on its haunches first; and there it stays, very tall. */
    @Override public void onActEnd(ServerLevel level, Act act) { if (act == UP) acts().start(READY); }

    void face(float yaw) {
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    void face(Vec3 to) { face((float) (Mth.atan2(to.z - getZ(), to.x - getX()) * Mth.RAD_TO_DEG) - 90); }

    /** Room for it at this place, and firm ground right under its feet: neither higher nor lower than here. */
    boolean canStand(ServerLevel level, Vec3 at) {
        AABB there = getDimensions(getPose()).makeBoundingBox(at).deflate(0.02);
        return level.noCollision(this, there.move(0, 0.03, 0)) && !level.noCollision(this, there.move(0, -0.12, 0)) && !level.containsAnyLiquid(there);
    }

    /** Between the hops both stand on the ground. If somebody digs it away under one of them, it is over for both. */
    @Override public boolean goesOn(ServerLevel level, Act act, int gone) { return super.goesOn(level, act, gone) && (meeting == null || act == HOP || onGround()); }

    @Override protected void letItBe() { if (meeting != null) meeting.end(); }

    /** Pain ends it for both of them. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && meeting != null) meeting.end();
        return hurt;
    }
}
