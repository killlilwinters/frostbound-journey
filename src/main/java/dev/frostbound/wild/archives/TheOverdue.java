package dev.frostbound.wild.archives;

import dev.frostbound.Frostbound;
import dev.frostbound.survival.WarmthManager;
import dev.frostbound.tale.ArchiveBlocks;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.Blows;
import dev.frostbound.wild.Errand;
import dev.frostbound.wild.Rooted;
import dev.frostbound.wild.WildMonster;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Room three: books not returned. The harbor has a cookbook of his, and he was not going home before it was back. Then the cold came up through the floor, and now he goes round with his desk frozen to him and asks everybody.
 *
 * <p>He writes over his head what he wants done: KNEEL, STILL or RUN, each in a color, with a sound and with a sign of the hand of its own. Everybody who could read it is judged for themselves, and has two seconds and a half. Whoever
 * has not done it by then, and has not got away from him or behind something either, is fined: a little health, a little warmth, and a debt that makes one's legs heavy until it is paid, by doing as one is told, or by a minute going by. Nobody's pockets are touched.
 *
 * <p>Friends strike a letter out of the word, and it is void for everybody. Whoever hits him hard while he writes makes him blot. And whoever gives him a book has paid for all; after the third one he closes the ledger, and that is
 * the end of his day, at last. It is easy to find out: when he sees a book in somebody's hand he forgets everything else, stands still and holds out both his own. For five seconds. Then he has been made a fool of once more.
 */
public class TheOverdue extends WildMonster {
    static final Act RAP = Act.still("attack.rap", 14), WRITE = Act.still("attack.write", 40), KNEEL = Act.still("attack.kneel", 52), STILL = Act.still("attack.still", 52), RUN = Act.still("attack.run", 52),
        STAMP = Act.still("attack.stamp", 24), NOTHING = Act.still("misc.nothing", 32), BLOT = Act.still("misc.blot", 56), HOPES = Act.looping("misc.hopes", 100, true),
        RETURNED = Act.still("misc.returned", 60), CLOSED = Act.still("misc.closed", 88);

    enum Demand {
        KNEEL(TheOverdue.KNEEL, "kneel", 0xE9AE52, () -> ArchivesLife.KNEEL.get()), STILL(TheOverdue.STILL, "still", 0xA3DCCB, () -> ArchivesLife.STILL.get()), RUN(TheOverdue.RUN, "run", 0xE08A98, () -> ArchivesLife.RUN.get());

        final Act act;
        final String key;
        final int color;
        final Supplier<SoundEvent> sound;

        Demand(Act act, String key, int color, Supplier<SoundEvent> sound) {
            this.act = act;
            this.key = "wild.frostbound.overdue." + key;
            this.color = color;
            this.sound = sound;
        }
    }

    /** Somebody who has been asked. */
    private static final class Asked {
        final LivingEntity who;
        final List<Vec3> way = new ArrayList<>();
        int streak;
        boolean done;

        Asked(LivingEntity who) { this.who = who; }
    }

    private static final class Debt {
        int unpaid;
        long until;
    }

    /** How far his writing can be read, and for how long a debt is remembered. */
    static final double READ = 14;
    static final int REMEMBERED = 1200, MOST = 4, BOOKS = 3;
    /** From and until when it counts. Everything is generous: between a player and the server there may be half a second. */
    private static final int FIRST = 8, LAST = 51;
    private static final int KNELT = 4, STOOD = 14, RAN_TICKS = 20;
    private static final double RAN = 2.2, MOVED = 0.05;
    private static final float ENOUGH = 5;
    /** From how far away he sees that somebody holds a book, and how long he believes in nothing after it was not for him. */
    private static final double SEES = 6;
    private static final int BITTER = 240;

    private final Map<LivingEntity, Debt> debts = new IdentityHashMap<>();
    private final List<Asked> asked = new ArrayList<>();
    private @Nullable WrittenWord word;
    private Demand demand = Demand.KNEEL;
    private int pleased, books, bitter;
    private float suffered;
    private @Nullable Player last;

    public TheOverdue(EntityType<? extends TheOverdue> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 32).add(Attributes.ATTACK_DAMAGE, 3.2).add(Attributes.MOVEMENT_SPEED, 0.21).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.STEP_HEIGHT, 1)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.7);
    }

    @Override protected Act[] repertoire() { return new Act[] {RAP, WRITE, KNEEL, STILL, RUN, STAMP, NOTHING, BLOT, HOPES, RETURNED, CLOSED}; }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, false) {
            @Override
            protected void checkAndPerformAttack(LivingEntity target) {
                if (acts().busy() || !canPerformAttack(target)) return;
                resetAttackCooldown();
                acts().start(RAP);
            }
        });
    }

    private void face(Vec3 to) {
        float yaw = (float) (Mth.atan2(to.z - getZ(), to.x - getX()) * Mth.RAD_TO_DEG) - 90;
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    @Nullable WrittenWord word() { return word; }
    Demand demand() { return demand; }
    int unpaid(LivingEntity one) { return debts.containsKey(one) ? debts.get(one).unpaid : 0; }

    // ------------------------------------------------------------------------- what he wants
    @Override
    protected boolean ready(LivingEntity target) {
        double far = distanceToSqr(target);
        return far > 9 && far < 12 * 12 && hasLineOfSight(target);
    }

    @Override public boolean perform(ServerLevel level) { return writes(level, Demand.values()[random.nextInt(3)]); }

    /** Over his head, and under a low ceiling right before his face. */
    boolean writes(ServerLevel level, Demand what) {
        LivingEntity target = getTarget();
        if (target == null || !onGround()) return false;
        Vec3 head = position().add(0, 1.5, 0);
        var up = level.clip(new ClipContext(head, head.add(0, 2.6, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        double high = up.getType() == HitResult.Type.MISS ? 2.75 : up.getLocation().y - getY() - 1.1;
        face(target.position());
        demand = what;
        suffered = 0;
        asked.clear();
        Vec3 before = high > 2.4 ? Vec3.ZERO : Vec3.directionFromRotation(0, yBodyRot).scale(1.2);
        if (word != null) word.go(WrittenWord.FADES);
        word = new WrittenWord(level, this, what.key, what.color, 1, 0, position().add(before).add(0, Math.max(1.2, high), 0));
        level.addFreshEntity(word);
        acts().start(WRITE);
        return true;
    }

    /** Everybody who can read it now. Whoever sits in a boat or lies in a bed is let be. */
    private void ask(ServerLevel level) {
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(READ, 6, READ), e -> Blows.victim(this, e)))
            if (!one.isPassenger() && !one.isSleeping() && reads(one)) asked.add(new Asked(one));
    }

    /** Near enough, and nothing in between. Whoever has got away before he stamps it owes him nothing. */
    private boolean reads(LivingEntity one) { return distanceToSqr(one) < READ * READ && hasLineOfSight(one); }

    private void judge(ServerLevel level, int gone) {
        for (Asked a : asked) {
            LivingEntity one = a.who;
            if (a.done || !here(level, one)) continue;
            a.way.add(one.position());
            int k = a.way.size() - 1;
            if (gone < FIRST || gone > LAST) continue;
            boolean now = switch (demand) {
                case KNEEL -> one.isCrouching() || one.isShiftKeyDown() || one instanceof ServerPlayer p && p.getLastClientInput().shift();
                case STILL -> k > 0 && a.way.get(k).subtract(a.way.get(k - 1)).horizontalDistance() < MOVED;
                case RUN -> k >= 1 && a.way.get(k).subtract(a.way.get(Math.max(0, k - RAN_TICKS))).horizontalDistance() > RAN;
            };
            a.streak = now ? a.streak + 1 : 0;
            if (a.streak < switch (demand) { case KNEEL -> KNELT; case STILL -> STOOD; case RUN -> 1; }) continue;
            a.done = true;
            level.playSound(null, one.blockPosition(), ArchivesLife.OBEYED.get(), SoundSource.HOSTILE, 0.7F, 1);
            level.sendParticles(ParticleTypes.WAX_ON, one.getX(), one.getY(1.1), one.getZ(), 5, 0.3, 0.15, 0.3, 0);
            Debt debt = debts.get(one);
            if (debt == null) continue;
            debt.unpaid--;
            say(one, "paid", debt.unpaid);
            weigh(one, debt.unpaid);
            if (debt.unpaid <= 0) debts.remove(one);
        }
    }

    private static boolean here(ServerLevel level, LivingEntity one) { return one.isAlive() && !one.isRemoved() && one.level() == level; }

    boolean hasObeyed(LivingEntity one) { return asked.stream().anyMatch(a -> a.who == one && a.done); }

    // ------------------------------------------------------------------------- what it costs
    private void fine(ServerLevel level) {
        Vec3 stamp = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(0.55)).add(0, 1.15, 0);
        for (Asked a : asked) {
            LivingEntity one = a.who;
            if (a.done || !here(level, one) || one.isPassenger() || !reads(one) || !Blows.victim(this, one)) continue;
            Debt debt = debts.computeIfAbsent(one, k -> new Debt());
            Blows.strike(level, this, one, 0.7 + 0.28 * debt.unpaid, position(), 0);
            level.playSound(null, one.blockPosition(), ArchivesLife.FINED.get(), SoundSource.HOSTILE, 1, 1);
            Blows.line(level, stamp, one.getBoundingBox().getCenter(), ParticleTypes.SQUID_INK, 0.45);               // it goes from the stamp to whoever has to pay
            level.sendParticles(ParticleTypes.SQUID_INK, one.getX(), one.getY(0.7), one.getZ(), 6, 0.25, 0.3, 0.25, 0.02);
            if (!one.isAlive()) {
                debts.remove(one);
                continue;
            }
            Blows.chill(one, 2, this);
            if (one instanceof Player p) WarmthManager.add(p, -8);
            debt.unpaid = Math.min(MOST, debt.unpaid + 1);
            debt.until = level.getGameTime() + REMEMBERED;
            weigh(one, debt.unpaid);
            say(one, "fined", debt.unpaid);
        }
    }

    private static void say(LivingEntity one, String what, int unpaid) {
        if (one instanceof ServerPlayer p) p.sendOverlayMessage(Component.translatable("wild.frostbound.overdue." + what, unpaid));
    }

    private Identifier weight() { return Frostbound.id("overdue_" + getId()); }

    /** It is in the legs. Never saved, and gone with the debt. */
    private void weigh(LivingEntity one, int unpaid) {
        AttributeInstance legs = one.getAttribute(Attributes.MOVEMENT_SPEED);
        if (legs == null) return;
        legs.removeModifier(weight());
        if (unpaid <= 0) return;
        legs.addTransientModifier(new AttributeModifier(weight(), -0.08 * unpaid, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        Rooted.by(one, weight(), this);
    }

    private void settle() {
        debts.keySet().forEach(one -> weigh(one, 0));
        debts.clear();
    }

    // ------------------------------------------------------------------------- how it can go wrong
    /** Somebody has struck a letter out of it. What is left means nothing. */
    void struck() {
        if (!acts().is(WRITE) && !acts().is(demand.act)) return;
        blot();
    }

    private void blot() {
        asked.clear();
        if (word != null) word.go(WrittenWord.RUNS);
        word = null;
        playSound(ArchivesLife.BLOT.get(), 1, 1);
        acts().start(BLOT);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, acts().is(BLOT) ? amount * 1.5F : amount);
        if (!hurt || !isAlive()) return hurt;
        pleased = 0;
        if (acts().is(HOPES)) {                                                                                  // a book in one hand, and a sword in the other
            acts().stop();
            bitter = BITTER;
        }
        if (acts().is(WRITE) && (suffered += amount) >= ENOUGH) blot();
        return true;
    }

    // ------------------------------------------------------------------------- a book comes back
    private @Nullable Player lender() {
        Player near = null;
        for (Player one : level().players()) {
            if (one.isSpectator() || !one.isAlive() || distanceToSqr(one) > SEES * SEES || !isABook(one.getMainHandItem()) && !isABook(one.getOffhandItem()) || !hasLineOfSight(one)) continue;
            if (near == null || distanceToSqr(one) < distanceToSqr(near)) near = one;
        }
        return near;
    }

    private void hope() {
        if (bitter > 0) bitter--;
        else if (!acts().busy() && pleased <= 0 && tickCount % 5 == 0 && lender() != null) {
            getNavigation().stop();
            playSound(ArchivesLife.HOPES.get(), 0.8F, 1);
            acts().start(HOPES);
        }
    }

    private static boolean isABook(ItemStack held) { return held.is(Items.BOOK) || held.is(ArchiveBlocks.STACKED_TOMES.asItem()); }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!isABook(held) || acts().is(CLOSED) || acts().is(RETURNED)) return super.mobInteract(player, hand);
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        held.consume(1, player);
        last = player;
        for (LivingEntity one : debts.keySet()) if (one instanceof ServerPlayer p) p.sendOverlayMessage(Component.translatable("wild.frostbound.overdue.settled"));
        settle();
        asked.clear();
        if (word != null) word.go(WrittenWord.FADES);
        word = null;
        pleased = 300;
        setTarget(null);
        playSound(ArchivesLife.RETURNED.get(), 1, 1);
        acts().start(++books >= BOOKS ? CLOSED : RETURNED);
        return InteractionResult.SUCCESS;
    }

    @Override public boolean canAttack(LivingEntity target) { return pleased <= 0 && super.canAttack(target); }

    /** That was the last one he was waiting for. */
    private void close(ServerLevel level) {
        if (last != null) setLastHurtByPlayer(last, 100);
        dropAllDeathLoot(level, damageSources().generic());
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY(0.5), getZ(), 60, 0.4, 0.8, 0.4, 0.03);
        discard();
    }

    // ------------------------------------------------------------------------- every tick
    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == RAP) {
            if (gone == 7) for (LivingEntity one : Blows.before(this, 2.4, 80)) if (hasLineOfSight(one)) Blows.strike(level, this, one, 0.8, position(), 0.4);
        } else if (act == WRITE) {
            if (gone == 3) playSound(ArchivesLife.DIP.get(), 0.8F, 1);
            if (gone >= 13 && gone <= 36) {
                if (gone % 4 == 2) playSound(ArchivesLife.SCRATCH.get(), 0.8F, 0.9F + random.nextFloat() * 0.3F);
                if (word != null) word.write((gone - 12) * 100 / 24);
            }
        } else if (act == demand.act) {
            if (gone == 0) {
                ask(level);
                if (word != null) word.go(WrittenWord.STANDS);
            }
            sign(gone);
            judge(level, gone);
            if (word != null) word.left(100 - gone * 100 / LAST);
            if (gone >= 32 && gone % 5 == 2) playSound(ArchivesLife.TICK.get(), 0.7F, 0.8F + (gone - 32) * 0.02F);
        } else if (act == STAMP && gone == 9) {
            playSound(ArchivesLife.STAMP.get(), 1.2F, 1);
            fine(level);
            if (word != null) word.go(WrittenWord.FADES);
            word = null;
        } else if (act == HOPES) {
            Player one = lender();
            if (one == null) {
                acts().stop();                                                                                   // it has been put away again
                bitter = BITTER / 4;
            } else Errand.turn(this, one.position());
        } else if (act == RETURNED) {
            if (gone < 12 && last != null) Errand.turn(this, last.position());
            if (gone == 25) playSound(ArchivesLife.STAMP.get(), 0.5F, 1.2F);
            if (gone == 47) playSound(ArchivesLife.THUD.get(), 0.5F, 1.2F);
        } else if (act == CLOSED) {
            if (gone < 12 && last != null) Errand.turn(this, last.position());
            if (gone == 15) playSound(ArchivesLife.STAMP.get(), 0.6F, 0.8F);
            if (gone == 36) playSound(ArchivesLife.CLOSED.get(), 1, 1);
            for (int k = 0; k < 7; k++) if (gone == Math.round(20 * (2.5 + 0.13 * (6 - k) + 0.022 * k))) playSound(ArchivesLife.THUD.get(), 0.7F, 0.8F + 0.07F * k);
            if (gone > 64 && gone % 2 == 0) level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY(0.35), getZ(), 3 + (gone - 64) / 3, 0.45, 0.4, 0.45, 0.02);
        }
    }

    /** What it sounds like: three notes down, one long one, three notes up. Twice, for those who have missed it. */
    private void sign(int gone) {
        int k = gone % 26;
        float tone = switch (demand) {
            case KNEEL -> k == 0 ? 1.2F : k == 4 ? 0.9F : k == 8 ? 0.6F : 0;
            case STILL -> k == 0 ? 0.75F : 0;
            case RUN -> k == 0 ? 0.9F : k == 3 ? 1.2F : k == 6 ? 1.6F : 0;
        };
        if (tone > 0) playSound(demand.sound.get(), 1.3F, tone);
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == WRITE) acts().start(demand.act);
        else if (act == demand.act) {
            boolean all = asked.stream().allMatch(a -> a.done || !here(level, a.who) || !reads(a.who));
            acts().start(all ? NOTHING : STAMP);
            if (!all) return;
            if (word != null) word.go(WrittenWord.FADES);
            word = null;
        } else if (act == HOPES) bitter = BITTER;
        else if (act == CLOSED) close(level);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (pleased > 0) {
            pleased--;
            if (getTarget() != null) setTarget(null);
        }
        super.customServerAiStep(level);
        hope();
        if (word != null && !acts().is(WRITE) && !acts().is(demand.act) && !acts().is(STAMP)) {
            word.go(WrittenWord.FADES);
            word = null;
        }
        if (tickCount % 10 != 0) return;
        debts.entrySet().removeIf(e -> {
            boolean over = !here(level, e.getKey()) || level.getGameTime() > e.getValue().until;
            if (over) weigh(e.getKey(), 0);
            return over;
        });
    }

    /** With him everything ends: the word, and what one owes. */
    @Override
    public void remove(Entity.RemovalReason reason) {
        if (!level().isClientSide()) {
            settle();
            if (word != null) word.discard();
        }
        super.remove(reason);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level().isClientSide()) return;
        settle();
        if (word != null) word.go(WrittenWord.RUNS);
        word = null;
    }

    /** He does not walk, he is pushed, by himself. */
    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(ArchivesLife.SLIDE.get(), 0.35F, 0.8F + random.nextFloat() * 0.2F); }
}
