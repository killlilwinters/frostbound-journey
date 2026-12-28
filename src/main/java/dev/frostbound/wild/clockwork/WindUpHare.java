package dev.frostbound.wild.clockwork;

import dev.frostbound.citadel.Advances;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Somebody made it for the great clock works, and it has kept going ever since, because there were always two of them. In the middle of a hop its spring runs out, and it stands there on the toes of one foot. Another one
 * comes, sits up beside it and turns the key. That costs whoever does it exactly what it gives: now the other one has run down, with both paws up. The first looks round, goes back, and returns the
 * favor. A player can turn the key as well, and then it does not know what to do with so much spring.
 */
public class WindUpHare extends WildAnimal {
    static final Act RUNDOWN = Act.still("misc.rundown", 60), STUCK = Act.looping("misc.stuck", 400, true), WOUND = Act.still("misc.wound", 48), WIND = Act.still("misc.wind", 48),
        SPENT = Act.looping("misc.spent", 500, true), REWOUND = Act.still("misc.rewound", 48), SPRING = Act.still("misc.spring", 28), BOUND = Act.still("misc.bound", 30), CHEER = Act.still("misc.cheer", 38), LOOK = Act.still("misc.look", 40);
    /** So long each of them makes sure that the other is still there; at the very end one of the two is always done first. */
    private static final int TOGETHER = 44;
    /** From one to the other when a paw is to reach the key, and how far one goes to help. */
    private static final double ARM = 0.74, REACH = 14;

    /** The one it helps, or the one that helps it. */
    private @Nullable WindUpHare other;
    private boolean byHand, owes;
    private int giddy;

    public WindUpHare(EntityType<? extends WindUpHare> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createAnimalAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.STEP_HEIGHT, 1).add(Attributes.SAFE_FALL_DISTANCE, 8);
    }

    @Override protected Act[] repertoire() { return new Act[] {RUNDOWN, STUCK, WOUND, WIND, SPENT, REWOUND, SPRING, BOUND, CHEER, LOOK}; }

    @Override public boolean isFood(ItemStack stack) { return stack.is(Items.CARROT) || stack.is(Items.GOLDEN_CARROT); }

    /** It takes two blocks of level ground ahead for the three hops, and air above for the one afterward. */
    @Override
    public boolean perform(ServerLevel level) {
        if (!onGround()) return false;
        int first = random.nextInt(8);
        for (int k = 0; k < 8; k++) {
            float yaw = (first + k) * 45F;
            if (!clear(level, yaw, 0.8, 0) || !clear(level, yaw, 1.6, 0) || !clear(level, yaw, 3, 0) || !clear(level, yaw, 1.6, 1)) continue;
            turn(yaw);
            other = null;
            byHand = owes = false;
            acts().start(RUNDOWN);
            return true;
        }
        return false;
    }

    private void turn(float yaw) {
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    /** Can it stand that far ahead, and is there ground? */
    private boolean clear(ServerLevel level, float yaw, double far, double up) {
        Vec3 way = Vec3.directionFromRotation(0, yaw).scale(far);
        AABB there = getBoundingBox().move(way.x, up, way.z).deflate(0.02);
        return level.noCollision(this, there) && (up > 0 || !level.noCollision(this, there.move(0, -0.6, 0)));
    }

    /** A real hop: what it does with its legs is in the clip, but it is the game that lifts it off the ground and sets it down again. If there is no room ahead it goes straight up. */
    private void hop(ServerLevel level, double ahead, double up) {
        Vec3 way = Vec3.directionFromRotation(0, getYRot()).scale(clear(level, getYRot(), ahead * 4.5, 0) ? ahead : 0);
        setDeltaMovement(way.x, up, way.z);
        needsSync = true;
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == RUNDOWN) {
            if (gone == 2) hop(level, 0.19, 0.22);
            else if (gone == 16) hop(level, 0.155, 0.16);                                                      // the third one never gets off the ground
            if (gone == 2 || gone == 16) playSound(ClockworkLife.HOP.get(), 0.7F, gone == 2 ? 1.0F : 0.85F);
            if (gone == 56) playSound(ClockworkLife.STOP.get(), 0.8F, 1.0F);
        } else if (act == STUCK) {
            if (gone % 20 == 19 && (other == null || !other.isAlive() || !other.errand().busy())) call(level);
        } else if (act == WOUND || act == REWOUND) {
            if (!byHand && gone < TOGETHER && (other == null || !other.isAlive() || !other.acts().is(WIND))) {
                acts().start(act == WOUND ? STUCK : SPENT);                                                    // whoever turned the key has run away
                return;
            }
            if (gone == 8 || gone == 18 || gone == 28 || gone == 38) {
                playSound(ClockworkLife.WIND.get(), 0.8F, 0.85F + gone * 0.008F);
                Vec3 back = Vec3.directionFromRotation(0, getYRot()).scale(-0.4);
                level.sendParticles(ParticleTypes.WAX_ON, getX() + back.x, getY() + 0.9, getZ() + back.z, 2, 0.12, 0.12, 0.12, 0);
            }
        } else if (act == WIND) {
            if (gone < TOGETHER && (other == null || !other.isAlive() || !(other.acts().is(WOUND) || other.acts().is(REWOUND)))) acts().stop();
            else if (gone < 8 && other != null) glide(level, beside(other, this), key(other));
        } else if (act == SPRING || act == BOUND || act == CHEER) {
            int off = act == SPRING ? 3 : act == BOUND ? 6 : 13;
            if (gone == off) {
                playSound(ClockworkLife.SPRING.get(), 0.9F, act == CHEER ? 1.15F : 1.0F);
                hop(level, act == SPRING ? 0.37 : act == BOUND ? 0.2 : 0, act == SPRING ? 0.36 : act == BOUND ? 0.32 : 0.28);
            }
            if (gone == off + (act == SPRING ? 10 : 9)) playSound(ClockworkLife.HOP.get(), 0.9F, 0.8F);
        } else if (act == SPENT && gone == 0) playSound(ClockworkLife.STOP.get(), 0.8F, 1.1F);
    }

    /** The last bit is not walked but shuffled: where a path ends is not exact enough for two paws and a key. */
    private void glide(ServerLevel level, Vec3 to, Vec3 look) {
        Vec3 way = to.subtract(position()).multiply(0.35, 0, 0.35);
        turn((float) Math.toDegrees(Math.atan2(look.z - to.z, look.x - to.x)) - 90);
        if (level.noCollision(this, getBoundingBox().move(way).deflate(0.02))) setDeltaMovement(way.x, getDeltaMovement().y, way.z);
    }

    /** Where the key of a hare is. When it sits up, the back leans over and takes the key along. */
    private static Vec3 key(WindUpHare one) {
        double back = one.acts().is(SPENT) || one.acts().is(REWOUND) ? 0.66 : 0.5;
        return one.position().subtract(Vec3.directionFromRotation(0, one.getYRot()).scale(back));
    }

    /** One turns a key from the side, not from behind: from whichever side is nearer and free. */
    private static Vec3 beside(WindUpHare one, WindUpHare who) {
        Vec3 key = key(one), side = Vec3.directionFromRotation(0, one.getYRot() + 90).scale(ARM);
        Vec3 near = key.add(side), far = key.subtract(side);
        if (who.distanceToSqr(far) < who.distanceToSqr(near)) {
            Vec3 swap = near;
            near = far;
            far = swap;
        }
        return who.fits(near) || !who.fits(far) ? near : far;
    }

    private boolean fits(Vec3 spot) { return level().noCollision(this, getBoundingBox().move(spot.subtract(position())).deflate(0.02)); }

    /** The nearest one that has time and can get there. */
    private void call(ServerLevel level) {
        other = null;
        List<WindUpHare> all = level.getEntitiesOfClass(WindUpHare.class, getBoundingBox().inflate(REACH, 5, REACH),
                h -> h != this && h.isAlive() && !h.isBaby() && !h.acts().busy() && !h.errand().busy() && h.getLastHurtByMob() == null);
        all.stream().sorted(Comparator.comparingDouble(this::distanceToSqr)).limit(3).filter(h -> h.help(this, WOUND)).findFirst().ifPresent(h -> other = h);
    }

    /** Goes there; only when it is there do both of them begin. */
    private boolean help(WindUpHare whom, Act wakes) {
        Vec3 spot = beside(whom, this);
        return fits(spot) && errand().begin(spot, key(whom), 0.3, 1.1, 200, () -> {
            Act now = whom.acts().now();
            if (!whom.isAlive() || now != (wakes == WOUND ? STUCK : SPENT) || distanceToSqr(whom) > 4) return;
            other = whom;
            whom.other = this;
            whom.byHand = false;
            acts().start(WIND);
            whom.acts().start(wakes);
        }, this::letItBe);
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == RUNDOWN) acts().start(STUCK);
        else if (act == STUCK || act == SPENT) acts().start(act == STUCK ? SPRING : BOUND);                                             // nobody came. There is always a quarter of a turn left somewhere
        else if (act == WOUND) {
            owes = !byHand;
            acts().start(SPRING);
            for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < 16 * 16 && !one.isSpectator()) Advances.grant(List.of(one), "one_more_turn");
        } else if (act == REWOUND) acts().start(BOUND);
        else if (act == WIND) {
            if (owes) {
                owes = false;                                                                                    // it has just been wound up itself: there is enough for both
                acts().start(CHEER);
            } else acts().start(SPENT);
        } else if ((act == SPRING || act == BOUND) && byHand) {
            byHand = false;
            giddy = 120;
        } else if (act == SPRING && owes) acts().start(LOOK);
        else if (act == LOOK && other != null && other.isAlive() && other.acts().is(SPENT)) {
            if (!help(other, REWOUND)) owes = false;
        } else if (act == LOOK) owes = false;
    }

    @Override protected void letItBe() { byHand = owes = false; }

    /** A blow leaves nothing owing. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt) letItBe();
        return hurt;
    }

    /** Anybody with a hand can turn a key. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        boolean stuck = acts().is(STUCK), spent = acts().is(SPENT);
        if (!stuck && !spent) return super.mobInteract(player, hand);
        if (level() instanceof ServerLevel) {
            byHand = true;
            owes = false;
            other = null;
            acts().start(stuck ? WOUND : REWOUND);
        }
        return InteractionResult.SUCCESS;
    }

    /** A hand turns the key farther than a paw does. */
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (giddy <= 0 || acts().busy()) return;
        giddy--;
        if (giddy % 8 == 0) level.sendParticles(ParticleTypes.WAX_ON, getX(), getY() + 0.6, getZ(), 1, 0.2, 0.2, 0.2, 0);
        if (!getNavigation().isDone()) return;
        BlockPos to = blockPosition().offset(random.nextInt(11) - 5, 0, random.nextInt(11) - 5);
        getNavigation().moveTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 2.0);
    }
}
