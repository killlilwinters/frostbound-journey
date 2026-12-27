package dev.frostbound.wild.orchard;

import dev.frostbound.citadel.Advances;
import dev.frostbound.cotton.Cotton;
import dev.frostbound.cotton.Flavor;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import dev.frostbound.wild.tinsel.Footing;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * It is not the only one that cannot get past a cotton candy tree without taking some of it along; it is the only one that does so in flight. It climbs up one of the paper stems, looks across, leaps, and glides over to the next
 * one, and on the way its tail winds itself round with what is in the air here, in the color of the tree it came from. It is very proud of that. The others wait until it looks the other way.
 *
 * <p>There have to be two stems it can hold on to and a free line between them, or there is no flight. If nobody else is there it eats its tail itself.
 */
public class SugarGlider extends WildAnimal {
    static final Act CLIMB = Act.looping("misc.climb", 120, true), PEER = Act.still("misc.peer", 32), LEAP = Act.still("misc.leap", 8), GLIDE = Act.still("misc.glide", 60), CATCH = Act.still("misc.catch", 14),
        DESCEND = Act.looping("misc.descend", 120, true), ADMIRE = Act.still("misc.admire", 60), ROBBED = Act.still("misc.robbed", 72), OUTRAGED = Act.still("misc.outraged", 32), NIBBLE = Act.still("misc.nibble", 72),
        INNOCENT = Act.still("misc.innocent", 32), TREAT = Act.still("misc.treat", 60);
    private static final EntityDataAccessor<Integer> FLAVOR = SynchedEntityData.defineId(SugarGlider.class, EntityDataSerializers.INT);
    private static final int REACH = 9;
    /** How far from stem to stem, how far from the bark its middle is, how fast it climbs and flies, and how far it comes down for every block it flies. */
    private static final double NEAREST = 5, FARTHEST = 15, BARK = 0.28, UP = 0.11, DOWN = 0.13, FLIES = 0.3, SINKS = 0.14;
    /** When the thieves bite, in ticks of {@link #ROBBED}. */
    private static final int[] BITES = {14, 30, 46};

    /** One flight: the two stems, on which side of them it hangs, where it lets go and where it holds on again. */
    record Flight(BlockPos from, Direction off, BlockPos to, Direction on, Vec3 leap, Vec3 land) {
        /** It dives a little first, and comes up again before it lands. */
        Vec3 at(double t) { return leap.lerp(land, t).add(0, -0.5 * Math.sin(Math.PI * t) * (1 - t * 0.4), 0); }
        int ticks() { return Math.clamp((int) (leap.distanceTo(land) / FLIES), 28, GLIDE.ticks() - 4); }
    }

    private @Nullable Flight flight;
    private Vec3 leapt = Vec3.ZERO;
    private final List<SugarGlider> thieves = new ArrayList<>();
    /** Whose tail it is after. */
    private @Nullable SugarGlider mark;

    public SugarGlider(EntityType<? extends SugarGlider> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() { return createAnimalAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.MOVEMENT_SPEED, 0.26).add(Attributes.STEP_HEIGHT, 1); }

    @Override protected Act[] repertoire() { return new Act[] {CLIMB, PEER, LEAP, GLIDE, CATCH, DESCEND, ADMIRE, ROBBED, OUTRAGED, NIBBLE, INNOCENT, TREAT}; }
    @Override public boolean isFood(ItemStack stack) { return stack.is(Cotton.TREATS); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(FLAVOR, 0);
    }

    /** What its tail is made of, when it is made of sugar. */
    public Flavor flavor() { return Flavor.values()[Math.floorMod(entityData.get(FLAVOR), Flavor.values().length)]; }
    @Nullable Flight flight() { return flight; }

    // ------------------------------------------------------------------------- two stems and a free line
    private static boolean stem(Level level, BlockPos p) { return level.getBlockState(p).is(Cotton.PAPER_STEM.get()); }

    /** The lowest block of every stem around it. */
    private List<BlockPos> stems(ServerLevel level, BlockPos middle, int reach) {
        List<BlockPos> all = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(middle.offset(-reach, -3, -reach), middle.offset(reach, 3, reach))) if (stem(level, p) && !stem(level, p.below()) && stem(level, p.above(2))) all.add(p.immutable());
        return all;
    }

    /** How many blocks up it can climb on this side: bark behind it, and nothing in front of it. */
    private static int climbs(ServerLevel level, BlockPos foot, Direction side) {
        int k = 0;
        while (k < 9 && stem(level, foot.above(k)) && Footing.open(level, foot.above(k).relative(side))) k++;
        return k;
    }

    private static Vec3 on(BlockPos foot, Direction side, double up) {
        return new Vec3(foot.getX() + 0.5 + side.getStepX() * (0.5 + BARK), foot.getY() + up, foot.getZ() + 0.5 + side.getStepZ() * (0.5 + BARK));
    }

    @Override
    public boolean perform(ServerLevel level) {
        if (!onGround() || isBaby()) return false;
        List<BlockPos> near = stems(level, blockPosition(), REACH);
        near.sort(Comparator.comparingDouble(p -> p.distSqr(blockPosition())));
        List<BlockPos> all = stems(level, blockPosition(), REACH + 6);
        int tries = 0;
        for (BlockPos from : near) for (BlockPos to : all) {
            Flight way = flight(level, from, to);
            if (way == null) continue;
            if (++tries > 4) return false;
            BlockPos foot = from.relative(way.off);
            Vec3 spot = new Vec3(way.leap.x, foot.getY(), way.leap.z);
            if (goThen(spot, Vec3.atBottomCenterOf(from), () -> begin(level, way))) return true;
        }
        return false;
    }

    private @Nullable Flight flight(ServerLevel level, BlockPos from, BlockPos to) {
        double far = Math.sqrt(Mth.square(to.getX() - from.getX()) + Mth.square(to.getZ() - from.getZ()));
        if (from.equals(to) || far < NEAREST || far > FARTHEST) return null;
        Direction off = Direction.getApproximateNearest(to.getX() - from.getX(), 0, to.getZ() - from.getZ()), on = off.getOpposite();
        if (!Footing.stands(level, from.relative(off), 2) || !Footing.stands(level, to.relative(on), 2)) return null;
        int high = climbs(level, from, off), there = climbs(level, to, on);
        if (high < 3 || there < 2) return null;
        Vec3 leap = on(from, off, high - 1.1);
        double y = Math.min(leap.y - far * SINKS, to.getY() + there - 1.1);
        if (y < to.getY() + 0.9) return null;
        Flight way = new Flight(from, off, to, on, leap, on(to, on, y - to.getY()));
        for (int k = 0; k <= 24; k++) if (!level.noCollision(this, box(way.at(k / 24.0)))) return null;
        return way;
    }

    private AABB box(Vec3 at) { return getType().getDimensions().makeBoundingBox(at).deflate(0.02); }

    private void begin(ServerLevel level, Flight way) {
        if (flight(level, way.from, way.to) == null) return;                                                       // somebody has cut it down in the meantime
        flight = way;
        entityData.set(FLAVOR, crown(level, way.from).ordinal());
        look(way.off.getOpposite());
        acts().start(CLIMB);
    }

    private static Flavor crown(ServerLevel level, BlockPos foot) {
        for (int up = 3; up < 12; up++) for (BlockPos p : BlockPos.betweenClosed(foot.offset(-1, up, -1), foot.offset(1, up, 1))) {
            BlockState state = level.getBlockState(p);
            for (Flavor f : Flavor.values()) if (state.is(Cotton.CANDY.get(f).get())) return f;
        }
        return Flavor.PINK;
    }

    private void look(Direction to) { look(to.toYRot()); }

    private void look(float yaw) {
        setYRot(yaw);
        setXRot(0);
        yBodyRot = yHeadRot = yaw;
    }

    private void look(Vec3 to) { look((float) (Mth.atan2(to.z - getZ(), to.x - getX()) * Mth.RAD_TO_DEG) - 90); }

    // ------------------------------------------------------------------------- up, across, and down again
    /** Acts in which it holds on to something or flies. */
    private boolean aloft() { return acts().is(CLIMB) || acts().is(PEER) || acts().is(LEAP) || acts().is(GLIDE) || acts().is(CATCH) || acts().is(DESCEND); }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (aloft()) {
            setNoGravity(true);
            setDeltaMovement(Vec3.ZERO);
            resetFallDistance();
            if (flight == null) {
                acts().stop();
                return;
            }
        }
        if (act == CLIMB) {
            if (!stem(level, flight.from.above(Mth.floor(getY() - flight.from.getY() + 0.3)))) {
                fall();
                return;
            }
            double y = Math.min(flight.leap.y, gone < 3 ? flight.from.getY() + 0.3 * (gone + 1) : getY() + UP);
            setPos(flight.leap.x, y, flight.leap.z);
            if (gone % 5 == 0) playSound(OrchardLife.CLIMB.get(), 0.5F, 1.4F + random.nextFloat() * 0.2F);
            if (y >= flight.leap.y) acts().start(PEER);
        } else if (act == LEAP) {
            if (gone == 0) {
                look(flight.land);
                playSound(OrchardLife.LEAP.get(), 0.8F, 1.5F);
            }
        } else if (act == GLIDE) glide(level, gone);
        else if (act == CATCH && gone == 0) {
            look(flight.on.getOpposite());
            setPos(flight.land);
            playSound(OrchardLife.CATCH.get(), 0.8F, 1.3F);
            level.sendParticles(sugar(), getX(), getY() + 0.3, getZ(), 6, 0.2, 0.2, 0.2, 0.02);
        } else if (act == DESCEND) {
            if (gone == 0) {
                look(flight.on);
                call(level);
            }
            double down = flight.to.getY() + 0.25;
            if (gone % 5 == 0) playSound(OrchardLife.CLIMB.get(), 0.4F, 1.2F + random.nextFloat() * 0.2F);
            setPos(flight.land.x, Math.max(down, getY() - DOWN), flight.land.z);
            if (getY() <= down) {
                setNoGravity(false);
                acts().start(ADMIRE);
            }
        } else if (act == ADMIRE && gone == 14) playSound(OrchardLife.SPIN.get(), 0.6F, 1.6F);
        else if (act == ROBBED || act == TREAT) {
            for (int k = 0; k < BITES.length; k++) if (gone == BITES[k]) {
                playSound(OrchardLife.NIBBLE.get(), 0.9F, 1.3F + 0.1F * k);
                Vec3 tail = tail();
                level.sendParticles(sugar(), tail.x, tail.y, tail.z, 9, 0.15, 0.15, 0.15, 0.04);
            }
        } else if (act == OUTRAGED) {
            if (gone % 7 == 1) playSound(OrchardLife.SCOLD.get(), 1, 1.5F + random.nextFloat() * 0.2F);
        }
        if (act == NIBBLE && mark != null && gone < NIBBLE.ticks() - 6) look(mark.position());
    }

    private void glide(ServerLevel level, int gone) {
        double t = Math.min(1, (gone + 1) / (double) flight.ticks());
        Vec3 to = flight.at(t);
        if (!level.noCollision(this, box(to))) {
            fall();
            return;
        }
        look(to.add(flight.land.subtract(flight.leap).normalize()));
        setPos(to);
        if (gone == 6) playSound(OrchardLife.SPIN.get(), 0.8F, 1.2F);
        if (gone % 2 == 0 && gone < 30) {
            Vec3 tail = to.subtract(flight.land.subtract(flight.leap).normalize().scale(0.7)).add(0, 0.3, 0);
            Flavor f = flavor();
            level.sendParticles(new DustParticleOptions(f.rgb, 0.8F), tail.x, tail.y, tail.z, 2, 0.2, 0.12, 0.2, 0);
        }
        if (t >= 1) {
            if (!stem(level, flight.to.above(Mth.floor(flight.land.y - flight.to.getY() + 0.3)))) fall();
            else acts().start(CATCH);
        }
    }

    /** The tree is gone. It opens its skin and comes down where it is. */
    private void fall() {
        flight = null;
        setNoGravity(false);
        acts().stop();
    }

    private ItemParticleOption sugar() { return new ItemParticleOption(ParticleTypes.ITEM, Cotton.CANDY.get(flavor()).get().asItem()); }

    /** Its tail stands up behind it. */
    private Vec3 tail() { return position().subtract(Vec3.directionFromRotation(0, yBodyRot).scale(0.45)).add(0, 0.55, 0); }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == PEER) acts().start(LEAP);
        else if (act == LEAP) acts().start(GLIDE);
        else if (act == GLIDE || act == CLIMB || act == DESCEND) fall();                                           // that should have been over long ago
        else if (act == CATCH) acts().start(DESCEND);
        else if (act == ADMIRE) {
            thieves.removeIf(one -> !one.isAlive() || one.mark != this || one.acts().busy() || one.errand().busy() || one.distanceToSqr(this) > 6);
            seen(level);
            if (thieves.isEmpty()) acts().start(TREAT);
            else {
                acts().start(ROBBED);
                for (SugarGlider one : thieves) one.acts().start(NIBBLE);
            }
        } else if (act == ROBBED) {
            acts().start(OUTRAGED);
            for (SugarGlider one : thieves) if (one.acts().is(NIBBLE) || !one.acts().busy() && one.mark == this) one.acts().start(INNOCENT);
            thieves.clear();
        } else if (act == INNOCENT) mark = null;
        else if (act == TREAT) heal(1);
    }

    /** It comes down with something sweet on its tail, and word gets round. */
    private void call(ServerLevel level) {
        thieves.clear();
        Vec3 ground = new Vec3(flight.land.x, flight.to.getY(), flight.land.z), look = Vec3.directionFromRotation(0, yBodyRot), side = new Vec3(-look.z, 0, look.x);
        // it comes down with its back to the stem, so they come from both sides
        for (SugarGlider one : level.getEntitiesOfClass(SugarGlider.class, getBoundingBox().inflate(12, 5, 12), o -> o != this && !o.isBaby() && !o.acts().busy() && !o.errand().busy() && o.onGround())) {
            if (thieves.size() >= 2) break;
            Vec3 at = ground.add(side.scale(thieves.isEmpty() ? 0.95 : -0.95)).subtract(look.scale(0.15));
            if (!one.errand().begin(at, ground.subtract(look.scale(0.3)), 0.45, 1.3, 130, () -> {}, () -> one.mark = null)) continue;
            one.mark = this;
            thieves.add(one);
        }
    }

    private void seen(ServerLevel level) {
        for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < 16 * 16 && !one.isSpectator()) Advances.grant(List.of(one), "spun_on_the_way");
    }

    // ------------------------------------------------------------------------- whoever is quick
    /** While it admires itself anybody can help themselves. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!acts().is(ADMIRE) || !player.getItemInHand(hand).isEmpty()) return super.mobInteract(player, hand);
        if (level() instanceof ServerLevel level) {
            ItemStack some = new ItemStack(Cotton.RIPS.get(), 1 + random.nextInt(2));
            if (!player.addItem(some)) spawnAtLocation(level, some);
            seen(level);
            thieves.clear();
            acts().start(ROBBED);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (isNoGravity() && !aloft()) {
            setNoGravity(false);
            flight = null;
        }
        if (mark != null && (!mark.isAlive() || mark.distanceToSqr(this) > 400)) mark = null;
        if (!onGround() && !aloft() && getDeltaMovement().y < -0.12) setDeltaMovement(getDeltaMovement().multiply(1, 0.75, 1));      // it never quite falls
    }

    /** It has not much else to wait for while the others are at it. */
    @Override protected boolean inTheMood() { return mark == null && super.inTheMood(); }
    @Override public boolean causeFallDamage(double distance, float times, DamageSource source) { return false; }
    @Override public boolean isPushable() { return !aloft() && super.isPushable(); }
}
