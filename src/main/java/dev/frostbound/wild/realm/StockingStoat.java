package dev.frostbound.wild.realm;

import com.geckolib.animation.RawAnimation;
import dev.frostbound.block.StockingBlock;
import dev.frostbound.citadel.Advances;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * There is something in every stocking, one only has to go far enough in. It goes too far. Then a stocking with a tail hops about the room until it bumps into something, and somebody comes out of the toe who had gone in at the
 * top. It has found something, though.
 *
 * <p>The stocking on the wall is never touched, not for a moment: whoever is there to see it is told that the hook is empty as long as the scene lasts, and that is all. What hops about is part of the stoat.
 */
public class StockingStoat extends WildAnimal {
    static final Act SNIFF = Act.still("misc.sniff", 32), BUMP = Act.still("misc.bump", 26), LOST = Act.still("misc.lost", 56), WRONG_END = Act.still("misc.wrong_end", 56), WRIGGLE = Act.still("misc.wriggle", 54),
        ADMIRE = Act.still("misc.admire", 52), GIVE = Act.still("misc.give", 36);
    static final List<Act> LEAP = List.of(Act.still("misc.leap_0", 30), Act.still("misc.leap_1", 30), Act.still("misc.leap_2", 30)),
        HANG = List.of(Act.still("misc.hang_0", 24), Act.still("misc.hang_1", 24), Act.still("misc.hang_2", 24));
    private static final RawAnimation SOCK_IDLE = RawAnimation.begin().thenLoop("misc.sock_idle"), SOCK_HOP = RawAnimation.begin().thenLoop("misc.sock_hop"), DRAG = RawAnimation.begin().thenLoop("misc.drag"),
        CARRY = RawAnimation.begin().thenLoop("misc.carry");
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(StockingStoat.class, EntityDataSerializers.INT), PRIZE = SynchedEntityData.defineId(StockingStoat.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> GREEN = SynchedEntityData.defineId(StockingStoat.class, EntityDataSerializers.BOOLEAN);
    /** Nothing, in a stocking, a stocking in its teeth, something for somebody in its teeth. */
    static final int PLAIN = 0, INSIDE = 1, DRAGGING = 2, CARRYING = 3;
    /** The tick of the leap in which it is in, and that of the other leap in which the stocking hangs again. */
    static final int IN = 14, UP = 10;
    /** In these ticks of the wriggle it goes over from where the stocking lies to where it stands itself: half a block. */
    private static final int STEPS_OUT = 14, IS_OUT = 34;
    /** A stocking cannot run, and with one between its teeth it is a little slower. */
    private static final double IN_IT = 0.62, WITH_IT = 0.78;
    /** How far it smells, how far it hops, and how often it gives something away: it keeps most of what it finds, and nobody gets rich by it. */
    private static final int SMELLS = 14, HOPS = 6;
    private static final int GENEROUS = 3, NOT_BEFORE = 12000;

    /** On whose hook there seems to be nothing, and where one stands below it. */
    private @Nullable BlockPos hook;
    private @Nullable Vec3 under;
    /** Before what it is about to bump into, if there is anything. */
    private @Nullable Vec3 before;
    private int high;
    private @Nullable UUID laughed;
    /** To whom it is bringing something. */
    private @Nullable UUID friend;
    private long gaveAt = Long.MIN_VALUE / 2;

    public StockingStoat(EntityType<? extends StockingStoat> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override protected Act[] repertoire() {
        return new Act[] {SNIFF, LEAP.get(0), LEAP.get(1), LEAP.get(2), BUMP, LOST, WRONG_END, WRIGGLE, HANG.get(0), HANG.get(1), HANG.get(2), ADMIRE, GIVE};
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(STAGE, PLAIN);
        data.define(PRIZE, 0);
        data.define(GREEN, false);
    }

    public int stage() { return entityData.get(STAGE); }

    /** 0 a candy, 1 a coin, 2 a walnut. */
    public int prize() { return entityData.get(PRIZE); }

    public boolean green() { return entityData.get(GREEN); }

    @Nullable BlockPos hook() { return hook; }

    @Override public boolean isFood(ItemStack stack) { return stack.is(Items.CHICKEN) || stack.is(Items.RABBIT) || stack.is(Items.EGG); }

    @Override
    protected RawAnimation loop() {
        return switch (stage()) {
            case INSIDE -> walkAnimation.isMoving() ? SOCK_HOP : SOCK_IDLE;
            case DRAGGING -> DRAG;
            case CARRYING -> CARRY;
            default -> IDLE;
        };
    }

    // ------------------------------------------------------------------------- it smells something
    /** It takes a stocking on a wall that it can get to, no higher than two blocks above the floor. */
    @Override
    public boolean perform(ServerLevel level) {
        if (stage() != PLAIN || !onGround() || isBaby()) return false;
        List<BlockPos> all = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(blockPosition().offset(-SMELLS, -2, -SMELLS), blockPosition().offset(SMELLS, 4, SMELLS))) if (level.getBlockState(p).getBlock() instanceof StockingBlock) all.add(p.immutable());
        all.sort(Comparator.comparingDouble(p -> p.distToCenterSqr(position())));
        int tried = 0;
        for (BlockPos p : all) {
            if (taken(level, p)) continue;
            for (int h = 0; h <= 2; h++) {
                BlockPos feet = p.below(h);
                if (h > 0 && !level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()) break;
                if (!firm(level, feet)) continue;
                Direction out = level.getBlockState(p).getValue(StockingBlock.FACING);
                Vec3 spot = Vec3.atBottomCenterOf(feet).add(out.getStepX() * 0.1, 0, out.getStepZ() * 0.1), wall = spot.subtract(out.getStepX(), 0, out.getStepZ());
                int how = h;
                if (goThen(spot, wall, () -> arrived(level, p, spot, how, out))) return true;
                if (++tried >= 4) return false;
                break;
            }
        }
        return false;
    }

    private boolean taken(ServerLevel level, BlockPos p) { return !level.getEntitiesOfClass(StockingStoat.class, getBoundingBox().inflate(32), s -> s != this && p.equals(s.hook)).isEmpty(); }

    private static boolean firm(Level level, BlockPos feet) {
        return level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP) && level.getFluidState(feet).isEmpty();
    }

    private void arrived(ServerLevel level, BlockPos p, Vec3 spot, int h, Direction out) {
        if (!hangs(level, p) || taken(level, p)) return;                                                            // it was there a moment ago
        hook = p;
        under = spot;
        high = h;
        laughed = null;
        entityData.set(GREEN, level.getBlockState(p).is(ModBlocks.GREEN_STOCKING.get()));
        face(out.getOpposite().toYRot());
        acts().start(SNIFF);
    }

    private static boolean hangs(ServerLevel level, BlockPos p) { return level.isLoaded(p) && level.getBlockState(p).getBlock() instanceof StockingBlock; }

    /** Everything it does with a stocking it does with one that hangs there; and nothing is laid before somebody who has gone. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        if (!super.goesOn(level, act, gone)) return false;
        if (act == GIVE) return gone > UP || waits(level, 5);
        return act == ADMIRE || hook != null && hangs(level, hook);
    }

    @Override public void brokenOff(ServerLevel level, Act act) { plain(); }

    /** Is the one it is bringing something still there, no farther away than this? */
    private boolean waits(ServerLevel level, double far) {
        Player one = friend == null ? null : level.getPlayerByUUID(friend);
        return one != null && one.isAlive() && !one.isSpectator() && one.distanceToSqr(this) < far * far;
    }

    // ------------------------------------------------------------------------- and goes to look for it
    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == SNIFF) {
            if (under != null) nudge(under.subtract(position()).multiply(1, 0, 1));
            if (gone % 9 == 2) playSound(RealmLife.SNIFF.get(), 0.7F, 1.3F + random.nextFloat() * 0.3F);
        } else if (LEAP.contains(act)) {
            if (gone == 7) playSound(RealmLife.LEAP.get(), 0.7F, 1.2F);
            if (gone != IN) return;
            entityData.set(STAGE, INSIDE);
            tell(level, true);
            playSound(RealmLife.LOST.get(), 0.9F, 1.1F);
        } else if (act == BUMP) {
            if (gone < 5 && before != null) nudgeAll(before.subtract(position()).multiply(1, 0, 1).scale(1.0 / (5 - gone)));     // the last little bit
            if (gone != 5) return;
            before = null;
            playSound(RealmLife.BUMP.get(), 0.8F, 1.2F);
            Vec3 nose = position().add(getLookAngle().multiply(1, 0, 1).normalize().scale(0.4));
            level.sendParticles(ParticleTypes.CRIT, nose.x, getY() + 0.6, nose.z, 6, 0.1, 0.1, 0.1, 0.1);
        } else if (act == LOST) {
            face(getYRot() + 180F / LOST.ticks());                                                                    // so that it has room before it when it comes out
            if (gone % 14 == 6) playSound(RealmLife.LOST.get(), 0.7F, 0.9F + random.nextFloat() * 0.4F);
            notice(level);
        } else if (act == WRONG_END) {
            if (gone == 0) entityData.set(PRIZE, random.nextInt(3));
            if (gone == 22) playSound(RealmLife.OUT.get(), 0.8F, 1.3F);
            notice(level);
        } else if (act == WRIGGLE) {
            if (gone == 12) playSound(RealmLife.OUT.get(), 0.8F, 1.1F);
            Vec3 ahead = Vec3.directionFromRotation(0, getYRot());
            if (gone >= STEPS_OUT && gone < IS_OUT && firm(level, BlockPos.containing(position().add(ahead.scale(0.3))))) nudgeAll(ahead.scale(0.5 / (IS_OUT - STEPS_OUT)));
            notice(level);
        } else if (HANG.contains(act)) {
            if (gone < 7 && under != null) nudgeAll(under.subtract(position()).multiply(1, 0, 1).scale(1.0 / (7 - gone)));      // it hung exactly here
            if (gone != UP) return;
            entityData.set(STAGE, PLAIN);
            tell(level, false);
            playSound(RealmLife.LEAP.get(), 0.7F, 0.9F);
        } else if (act == ADMIRE) notice(level);
        else if (act == GIVE && gone == UP) lay(level);
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == SNIFF && hook != null) acts().start(LEAP.get(high));
        else if (LEAP.contains(act)) about(level);
        else if (act == BUMP) acts().start(LOST);
        else if (act == LOST) acts().start(WRONG_END);
        else if (act == WRONG_END) {
            acts().start(WRIGGLE);
            for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < AUDIENCE * AUDIENCE && one.hasLineOfSight(this)) Advances.grant(List.of(one), "wrong_end");
        } else if (act == WRIGGLE) back();
        else if (HANG.contains(act)) {
            hook = null;
            acts().start(ADMIRE);
        } else if (act == ADMIRE) offer(level);
        else if (act == GIVE) entityData.set(STAGE, PLAIN);
    }

    /** A stocking does not see where it is going. So it goes until there is something. */
    private void about(ServerLevel level) {
        record Way(Vec3 at, Vec3 into) {}
        List<Way> ways = new ArrayList<>();
        BlockPos here = blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(here.offset(-HOPS, -1, -HOPS), here.offset(HOPS, 1, HOPS))) {
            double far = p.distToCenterSqr(position());
            if (far < 6 || far > HOPS * HOPS || !firm(level, p) || !level.getBlockState(p).getCollisionShape(level, p).isEmpty()) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (!level.getBlockState(p.relative(d)).isCollisionShapeFullBlock(level, p.relative(d))) continue;
                Vec3 at = Vec3.atBottomCenterOf(p);
                ways.add(new Way(at, at.add(d.getStepX(), 0, d.getStepZ())));
            }
        }
        Collections.shuffle(ways, new java.util.Random(random.nextLong()));
        before = null;
        for (int k = 0; k < Math.min(6, ways.size()); k++) {
            Way way = ways.get(k);
            if (errand().begin(way.at, way.into, 0.7, IN_IT, 260, () -> {
                BlockPos wall = BlockPos.containing(way.into);
                if (!level.getBlockState(wall).isCollisionShapeFullBlock(level, wall)) {                              // somebody has taken it away. Then on to the next one
                    about(level);
                    return;
                }
                before = way.at;
                face((float) (Mth.atan2(way.into.z - way.at.z, way.into.x - way.at.x) * Mth.RAD_TO_DEG) - 90);
                acts().start(BUMP);
            }, this::letItBe)) return;
        }
        acts().start(BUMP);                                                                                           // not even that. Then into itself
    }

    /** The one place where one cannot find anything in a stocking is where it hangs. */
    private void back() {
        entityData.set(STAGE, DRAGGING);
        if (hook == null || under == null || !(level() instanceof ServerLevel level) || !hangs(level, hook)) {
            plain();
            return;
        }
        BlockPos p = hook;
        Direction out = level.getBlockState(p).getValue(StockingBlock.FACING);
        if (!errand().begin(under, under.subtract(out.getStepX(), 0, out.getStepZ()), 0.7, WITH_IT, 260, () -> { if (hook != null) acts().start(HANG.get(high)); }, this::letItBe)) plain();
    }

    /** It gives up, or somebody has frightened it. A stocking always hangs where it hung. */
    @Override
    protected void letItBe() {
        if (stage() == INSIDE && hook != null && getLastHurtByMob() == null && isAlive()) acts().start(BUMP);
        else plain();
    }

    private void plain() {
        if (level() instanceof ServerLevel level) tell(level, false);
        hook = null;
        entityData.set(STAGE, PLAIN);
    }

    /** To everybody who can see the wall: this is what hangs there. */
    private void tell(ServerLevel level, boolean empty) {
        if (hook == null || !level.isLoaded(hook)) return;
        BlockState state = empty ? Blocks.AIR.defaultBlockState() : level.getBlockState(hook);
        var word = new ClientboundBlockUpdatePacket(hook, state);
        for (ServerPlayer one : level.getChunkSource().chunkMap.getPlayers(ChunkPos.containing(hook), false)) one.connection.send(word);
    }

    // ------------------------------------------------------------------------- somebody has laughed
    /** Bent down to it, that is: to an animal of this size it is the same thing. */
    private void notice(ServerLevel level) {
        for (ServerPlayer one : level.players()) if (one.isShiftKeyDown() && !one.isSpectator() && one.distanceToSqr(this) < 49 && one.hasLineOfSight(this)) laughed = one.getUUID();
    }

    private void offer(ServerLevel level) {
        Player one = laughed == null ? null : level.getPlayerByUUID(laughed);
        laughed = null;
        if (one != null && level.getGameTime() - gaveAt > NOT_BEFORE && random.nextInt(GENEROUS) == 0) bring(one);
    }

    /** Sets out with what it has found. False if there is no way to them. */
    boolean bring(Player one) {
        Vec3 away = position().subtract(one.position()).multiply(1, 0, 1), spot = one.position().add(away.lengthSqr() < 0.01 ? Vec3.ZERO : away.normalize());
        if (!firm(level(), BlockPos.containing(spot))) spot = one.position();
        if (!goThen(spot, one.position(), () -> {
            if (level() instanceof ServerLevel level && waits(level, 5)) acts().start(GIVE);
            else plain();                                                                                             // then it keeps it
        })) return false;
        friend = one.getUUID();
        entityData.set(STAGE, CARRYING);
        return true;
    }

    private void lay(ServerLevel level) {
        Vec3 nose = position().add(Vec3.directionFromRotation(0, getYRot()).scale(0.55));
        ItemEntity thing = new ItemEntity(level, nose.x, getY() + 0.15, nose.z, new ItemStack(found()), 0, 0, 0);
        thing.setPickUpDelay(20);
        level.addFreshEntity(thing);
        gaveAt = level.getGameTime();
        entityData.set(STAGE, PLAIN);
        playSound(RealmLife.GIVE.get(), 0.8F, 1.4F);
        level.sendParticles(ParticleTypes.HEART, getX(), getY() + 0.7, getZ(), 1, 0, 0, 0, 0);
    }

    private Item found() {
        return switch (prize()) {
            case 0 -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(dev.frostbound.Frostbound.id("candy_stick"));
            case 1 -> Items.GOLD_NUGGET;
            default -> RealmLife.WALNUT.get();
        };
    }

    // ------------------------------------------------------------------------- whatever happens
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (stage() == PLAIN) return;
        if (stage() == CARRYING) {
            if (errand().busy() && !waits(level, 2 * AUDIENCE)) errand().forget();
            if (!errand().busy() && !acts().busy()) entityData.set(STAGE, PLAIN);
            return;
        }
        if (hook == null || !hangs(level, hook)) {                                                                    // somebody has taken it down. Then nobody is in it
            errand().forget();
            acts().stop();
            plain();
            return;
        }
        if (stage() == INSIDE && errand().busy() && tickCount % 12 == 0) playSound(RealmLife.HOP.get(), 0.7F, 1);
        if (tickCount % 20 == 0) tell(level, true);                                                                   // for those who have come in only now
        if (!errand().busy() && !acts().busy()) plain();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt) {
            errand().forget();
            plain();
        }
        return hurt;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel level) tell(level, false);
        hook = null;
        super.remove(reason);
    }

    private void nudge(Vec3 way) {
        double far = way.length();
        if (far > 0.02) nudgeAll(way.scale(Math.min(1, 0.05 / far)));
    }

    /** A little downward as well: who is moved sideways only does not stand on the ground any more, and who does not stand finds no way. */
    private void nudgeAll(Vec3 way) { move(MoverType.SELF, way.add(0, -0.05, 0)); }

    private void face(float yaw) {
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putLong("gave_at", gaveAt);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        gaveAt = input.getLongOr("gave_at", Long.MIN_VALUE / 2);
    }
}
