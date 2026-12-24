package dev.frostbound.sweet;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.frostbound.registry.ModParticles;
import dev.frostbound.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A little steam engine for ordinary rails. It burns what a furnace minecart burns, pulls up to eight carts of any kind that are chained to it, waits at a powered rail without power, and turns
 * back at the end of its line. The trains of the pass are the same engine with a timetable instead of a boiler: they come out of one tunnel and are gone in the next.
 */
public class FestiveLocomotive extends AbstractMinecart implements GeoEntity {
    static final int MOST_CARS = 8, FUEL = 3600, MOST_FUEL = 32000;
    /** From the middle of the engine to the middle of the first car, and from each car to the next. */
    static final double FIRST_CAR = 2.12, CAR = 1.32;
    static final double CRUISE = 0.27, EXPRESS = 0.24;
    /** Marks everything that belongs to a train of the timetable. */
    static final String TIMETABLE = "frostbound.timetable";
    private static final EntityDataAccessor<Float> SPEED = SynchedEntityData.defineId(FestiveLocomotive.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> STEAM = SynchedEntityData.defineId(FestiveLocomotive.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SPARKS = SynchedEntityData.defineId(FestiveLocomotive.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation ROLL = RawAnimation.begin().thenLoop("move.roll"), IDLE = RawAnimation.begin().thenLoop("misc.idle"), BELL = RawAnimation.begin().thenPlay("misc.bell");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final List<UUID> cars = new ArrayList<>();
    private final List<AbstractMinecart> found = new ArrayList<>();
    private @Nullable RailLine line;
    private double at, speed;
    /** 1 when it runs nose first, -1 when it backs up. */
    private int sense = 1;
    private int fuel, pause, lost, stuck;
    private boolean express;
    /** The Sky-Rail's own engine: it needs no coal, runs to and fro and is never written down. */
    private boolean sky;

    public FestiveLocomotive(EntityType<? extends FestiveLocomotive> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(SPEED, 0.0F);
        data.define(STEAM, false);
        data.define(SPARKS, false);
    }

    @Override protected Item getDropItem() { return SweetItems.FESTIVE_LOCOMOTIVE.get(); }

    @Override public ItemStack getPickResult() { return new ItemStack(SweetItems.FESTIVE_LOCOMOTIVE.get()); }

    @Override public boolean canBeCollidedWith(@Nullable Entity other) { return isAlive(); }

    /** On its line nothing pushes it. */
    @Override
    public void push(Entity entity) {
        if (line == null) super.push(entity);
    }

    boolean express() { return express; }

    boolean sky() { return sky; }

    void stoke(int ticks) { fuel += ticks; }

    /** Whether there is a fire in the box. */
    public boolean lit() { return entityData.get(STEAM); }

    boolean moving() { return entityData.get(SPEED) > 0.01F; }

    List<AbstractMinecart> cars() { return found; }

    // ------------------------------------------------------------------------- the timetable
    /** Sets a train on its way out of a tunnel. It must have been added to the world with all its cars. */
    void depart(RailLine from, List<AbstractMinecart> train, boolean newYear) {
        line = from;
        express = true;
        at = from.entrance() - 1.6;
        speed = EXPRESS;
        for (AbstractMinecart car : train) {
            cars.add(car.getUUID());
            found.add(car);
            car.addTag(TIMETABLE);
            car.setPermanentlyInvulnerable(true);
            Trains.COUPLED.add(car);
        }
        addTag(TIMETABLE);
        setPermanentlyInvulnerable(true);
        entityData.set(SPARKS, newYear);
        place();
    }

    /** Puts the Sky-Rail's train on its line, nose to {@code heading}. Without fire it only stands there. False where there is no rail. */
    boolean stand(ServerLevel level, BlockPos rail, Direction heading, List<AbstractMinecart> train, boolean fired) {
        line = RailLine.at(level, rail, heading);
        if (line == null) return false;
        sky = true;
        at = (line.first() + line.last()) / 2;
        fire(fired);
        pause = 60;
        for (AbstractMinecart car : train) {
            cars.add(car.getUUID());
            found.add(car);
            car.addTag(TIMETABLE);
            car.setPermanentlyInvulnerable(true);
            Trains.COUPLED.add(car);
        }
        addTag(TIMETABLE);
        setPermanentlyInvulnerable(true);
        place();
        return true;
    }

    /** It is on its way already, nose first or backing up. */
    void come(boolean backwards) {
        sense = backwards ? -1 : 1;
        pause = 0;
        speed = CRUISE;
    }

    void fire(boolean on) { fuel = on ? Integer.MAX_VALUE : 0; }

    // ------------------------------------------------------------------------- running
    @Override
    public void tick() {
        if (level() instanceof ServerLevel level) run(level);
        else {
            super.tick();
            breathe();
        }
    }

    private void run(ServerLevel level) {
        if (getHurtTime() > 0) setHurtTime(getHurtTime() - 1);
        if (getDamage() > 0) setDamage(getDamage() - 1);
        checkBelowWorld();
        if (line == null && !settle(level)) {
            float lean = getXRot();
            super.tick();
            if (getDeltaMovement().horizontalDistanceSqr() < 1.0E-4) setXRot(lean);                    // one that lies in the snow stays as it lies
            entityData.set(SPEED, 0.0F);
            return;
        }
        gather(level);
        if (express) exit(level);
        if (isRemoved()) return;
        RailLine.Piece under = line.piece(at);
        if (under == null || under.dark() == 0 && level.isLoaded(under.rail()) && !(level.getBlockState(under.rail()).getBlock() instanceof BaseRailBlock)) {
            derail(level);
            return;
        }
        drive(level);
        place();
        shove(level);
        entityData.set(SPEED, (float) speed);
        entityData.set(STEAM, express || fuel > 0);
        firstTick = false;
    }

    /** Finds the rail under the wheels. The nose looks where the player who has put it down looks. */
    private boolean settle(ServerLevel level) {
        BlockPos rail = getCurrentBlockPosOrRailBelow();
        Player near = firstTick ? level.getNearestPlayer(this, 8) : null;
        Direction heading = near != null ? near.getDirection() : Direction.fromYRot(getYRot());
        line = RailLine.at(level, rail, heading);
        if (line == null) return false;
        at = (line.first() + line.last()) / 2;
        speed = 0;
        return true;
    }

    /** Cars are remembered by name. Any that has not been loaded yet is waited for; one that is gone for good takes those behind it off the train. */
    private void gather(ServerLevel level) {
        if (found.size() == cars.size() && found.stream().allMatch(c -> c.isAlive() && c.level() == level)) return;
        if (express || sky) {                                                                          // the ones that have left through the tunnel are not missed
            found.removeIf(c -> !c.isAlive());
            cars.removeIf(id -> found.stream().noneMatch(c -> c.getUUID().equals(id)));
            return;
        }
        found.forEach(Trains.COUPLED::remove);
        found.clear();
        for (UUID id : cars) {
            if (!(level.getEntity(id) instanceof AbstractMinecart car) || !car.isAlive()) break;
            found.add(car);
        }
        if (found.size() < cars.size()) {
            BlockPos there = BlockPos.containing(line.at(at - FIRST_CAR - CAR * found.size()));
            if (level.areEntitiesLoaded(ChunkPos.containing(there).pack())) lost++;
        } else lost = 0;
        if (lost > 100) {
            cars.subList(found.size(), cars.size()).clear();
            lost = 0;
        }
        Trains.COUPLED.addAll(found);
    }

    private double tail() { return at - (found.isEmpty() ? 1.35 : FIRST_CAR + CAR * (found.size() - 1) + 0.7); }

    private void drive(ServerLevel level) {
        boolean steam = express || fuel > 0;
        if (pause > 0) pause--;
        double cruise = express ? EXPRESS : CRUISE;
        boolean go = steam && pause == 0 && found.size() == cars.size() && !halted(level) && !blocked(level);
        if (express) stuck = speed < 0.02 ? stuck + 1 : 0;
        if (stuck == 40) whistle(0.9F);
        if (stuck > 200) {
            vanish(level);
            return;
        }
        if (express && tickCount % 110 == 60) ring();
        speed = go ? Math.min(cruise, speed + 0.006) : Math.max(0, speed - 0.012);
        if (go && fuel > 0 && !sky) fuel--;
        if (sky && steam && pause == 40) whistle(1);
        if (speed <= 0) return;
        // rails for the next few blocks, so that it can slow down before the last one
        double reach = 1.0 + speed * speed / 0.024;
        double room;
        if (sense > 0) {
            while (line.last() - at < 1.5 + reach && line.ahead(level, express)) { }
            room = line.pieces().getLast().dark() > 0 ? 99 : line.last() - at - 1.45;
        } else {
            while (tail() - line.first() < reach && line.behind(level)) { }
            room = tail() - line.first() - 0.05;
        }
        if (room < speed * speed / 0.024 + 0.05) speed = Math.max(room < 0.03 ? 0 : 0.02, speed - 0.014);
        speed = Math.min(speed, Math.max(0, room));
        at += speed * sense;
        line.keep(tail() - 4, at + 6);
        if (speed == 0 && pause == 0 && room < 0.05 && !line.unseen(level, sense > 0)) {
            if (!express) {                                                                            // the end of the line: it waits a moment and comes back
                sense = -sense;
                pause = sky ? 400 : 100;
                if (sky) ring();
            }
        }
        if (go && tickCount % Math.max(4, (int) Math.round(1.9 / Math.max(speed, 0.08))) == 0) playSound(ModSounds.TRAIN_CHUG.get(), 0.9F, 0.92F + random.nextFloat() * 0.12F + (float) speed * 0.4F);
    }

    /** A powered rail without power holds a train, as it holds any cart: that is what a station is made of. */
    private boolean halted(ServerLevel level) {
        if (express) return false;
        RailLine.Piece here = line.piece(at);
        if (here == null || here.dark() > 0) return false;
        BlockState s = level.getBlockState(here.rail());
        return s.getBlock() instanceof PoweredRailBlock rail && !rail.isActivatorRail() && !s.getValue(PoweredRailBlock.POWERED);
    }

    /** Another train right ahead: it waits behind that. */
    private boolean blocked(ServerLevel level) {
        Vec3 p = line.at(sense > 0 ? at + 2.8 : tail() - 1.0);
        return !level.getEntitiesOfClass(AbstractMinecart.class, new AABB(p, p).inflate(0.7), c -> c != this && !found.contains(c) && (c instanceof FestiveLocomotive || Trains.COUPLED.contains(c))).isEmpty();
    }

    /** The rail under the engine is gone. It comes to rest where it is, and the cars are carts like any others again. */
    private void derail(ServerLevel level) {
        if (express || sky) {
            vanish(level);
            return;
        }
        if (!cars.isEmpty()) spawnAtLocation(level, new ItemStack(Items.IRON_CHAIN, cars.size()));
        release();
        line = null;
        speed = 0;
        entityData.set(SPEED, 0.0F);
        playSound(ModSounds.STEAM_HISS.get(), 1, 0.7F);
    }

    private void place() {
        Vec3 here = line.at(at), along = line.at(at + 0.7).subtract(line.at(at - 0.7));
        stand(this, here, (float) (Mth.atan2(-along.x, along.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(along.y, along.horizontalDistance()) * Mth.RAD_TO_DEG));
        for (int k = 0; k < found.size(); k++) {
            double s = at - FIRST_CAR - CAR * k;
            while (s - 0.7 < line.first() && line.behind(level())) { }
            Vec3 there = line.at(s), way = line.at(s + 0.4).subtract(line.at(s - 0.4));
            stand(found.get(k), there, (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG), 0);
        }
    }

    private static void stand(Entity e, Vec3 at, float yaw, float pitch) {
        e.xo = e.getX();
        e.yo = e.getY();
        e.zo = e.getZ();
        e.yRotO = e.getYRot();
        e.xRotO = e.getXRot();
        e.setPos(at);
        e.setYRot(e.yRotO + Mth.wrapDegrees(yaw - e.yRotO));
        e.setXRot(pitch);
        e.setDeltaMovement(Vec3.ZERO);
        e.resetFallDistance();
    }

    /** Whoever stands on the line is put beside it, and a loose cart is pushed along. The frozen ones do not get up from that so easily. */
    private void shove(ServerLevel level) {
        if (speed < 0.04) return;
        double front = sense > 0 ? at + 1.6 : tail() - 0.2;
        if (front > line.exit() || front < line.entrance()) return;
        Vec3 p = line.at(front), way = line.at(front + 0.5).subtract(line.at(front - 0.5)).normalize().scale(sense);
        for (Entity e : level.getEntities(this, new AABB(p, p).inflate(0.55, 0.1, 0.55).expandTowards(0, 1.4, 0), e -> e.isAlive() && !e.isPassenger() && !found.contains(e) && !Trains.COUPLED.contains(e) && !(e instanceof FestiveLocomotive) && e.isPushable())) {
            if (e instanceof AbstractMinecart) {
                e.setDeltaMovement(way.scale(0.42));
                continue;
            }
            Vec3 off = e.position().subtract(p);
            double side = way.x * off.z - way.z * off.x >= 0 ? 1 : -1;
            e.setDeltaMovement(-way.z * side * 0.38 + way.x * 0.15, 0.22, way.x * side * 0.38 + way.z * 0.15);
            e.syncVelocity = true;
            if (e instanceof Enemy && e instanceof LivingEntity) e.hurtServer(level, level.damageSources().flyIntoWall(), 6.0F);
        }
    }

    // ------------------------------------------------------------------------- into the tunnel
    private void exit(ServerLevel level) {
        double out = line.exit();
        if (at > line.entrance() + 1.5 && at - speed <= line.entrance() + 1.5) whistle(1);
        if (entityData.get(SPARKS) && at > line.entrance() + 5 && at - speed <= line.entrance() + 5) whistle(1.12F);
        for (int k = 0; k < found.size(); k++) {
            AbstractMinecart car = found.get(k);
            if (at - FIRST_CAR - CAR * k > out - 1.2) car.ejectPassengers();                           // whoever rides along gets off in the last light
        }
        if (tail() > out + 1) vanish(level);
    }

    /** The whole train leaves the world: in the rock behind a portal, or, when somebody has taken the rails away, in a cloud of its own steam. */
    private void vanish(ServerLevel level) {
        boolean seen = !(tail() > line.exit());
        for (Entity e : trainWithEngine()) {
            if (seen) level.sendParticles(ModParticles.STEAM.get(), e.getX(), e.getY() + 0.7, e.getZ(), 14, 0.5, 0.4, 0.5, 0.02);
            e.ejectPassengers();
            Trains.COUPLED.remove(e);
            e.discard();
        }
    }

    private List<Entity> trainWithEngine() {
        List<Entity> all = new ArrayList<>(found);
        all.add(this);
        return all;
    }

    // ------------------------------------------------------------------------- the driver
    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        ItemStack held = player.getItemInHand(hand);
        if (!(level() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        if (!express && !sky) {
            if (held.is(ItemTags.FURNACE_MINECART_FUEL) && fuel + FUEL <= MOST_FUEL) {
                fuel += FUEL;
                held.consume(1, player);
                playSound(ModSounds.STEAM_HISS.get(), 0.7F, 1.2F);
                return InteractionResult.SUCCESS;
            }
            if (held.is(Items.IRON_CHAIN)) {
                boolean done = couple(level);
                if (done) held.consume(1, player);
                player.sendOverlayMessage(Component.translatable(done ? "message.frostbound.train.coupled" : cars.size() >= MOST_CARS ? "message.frostbound.train.full" : "message.frostbound.train.no_cart", cars.size()));
                return InteractionResult.SUCCESS;
            }
            if (held.is(Items.SHEARS) && !cars.isEmpty()) {
                spawnAtLocation(level, new ItemStack(Items.IRON_CHAIN, cars.size()));
                release();
                playSound(net.minecraft.sounds.SoundEvents.CHAIN.breakSound().orElseThrow().value(), 1, 1);
                return InteractionResult.SUCCESS;
            }
            if (player.isSecondaryUseActive() && line != null && speed < 0.05) {
                sense = -sense;
                pause = 20;
            }
        }
        whistle(1);
        return InteractionResult.SUCCESS;
    }

    void whistle(float pitch) {
        playSound(ModSounds.TRAIN_WHISTLE.get(), 2.6F, pitch);
        ring();
        level().broadcastEntityEvent(this, (byte) 40);
    }

    private void ring() {
        playSound(ModSounds.TRAIN_BELL.get(), 1.4F, 1);
        triggerAnim("bell", "ring");
    }

    /** Chains on the nearest free cart that stands behind the last one, on the same line. */
    boolean couple(ServerLevel level) {
        if (line == null || cars.size() >= MOST_CARS || found.size() != cars.size()) return false;
        double wanted = at - FIRST_CAR - CAR * cars.size();
        while (line.first() > wanted - 2 && line.behind(level)) { }
        Vec3 end = line.at(Math.max(line.first(), wanted));
        AbstractMinecart best = null;
        for (AbstractMinecart c : level.getEntitiesOfClass(AbstractMinecart.class, new AABB(end, end).inflate(2.6, 1.6, 2.6), c -> c != this && c.isAlive() && !(c instanceof FestiveLocomotive) && !Trains.COUPLED.contains(c))) {
            if (best == null || c.distanceToSqr(end) < best.distanceToSqr(end)) best = c;
        }
        if (best == null) return false;
        cars.add(best.getUUID());
        found.add(best);
        Trains.COUPLED.add(best);
        playSound(net.minecraft.sounds.SoundEvents.CHAIN.placeSound().orElseThrow().value(), 1, 0.8F);
        return true;
    }

    private void release() {
        found.forEach(Trains.COUPLED::remove);
        found.clear();
        cars.clear();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide()) {
            if (reason == RemovalReason.KILLED && !cars.isEmpty() && level() instanceof ServerLevel level) spawnAtLocation(level, new ItemStack(Items.IRON_CHAIN, cars.size()));
            if (express || sky) List.copyOf(found).forEach(Entity::discard);
            if (reason.shouldDestroy()) release();
            else found.forEach(Trains.COUPLED::remove);
        }
        super.remove(reason);
    }

    // ------------------------------------------------------------------------- smoke
    @Override
    public void handleEntityEvent(byte id) {
        if (id != 40) {
            super.handleEntityEvent(id);
            return;
        }
        Vec3 up = funnel();
        for (int k = 0; k < 14; k++) level().addParticle(ModParticles.STEAM.get(), up.x + random.nextGaussian() * 0.1, up.y, up.z + random.nextGaussian() * 0.1, random.nextGaussian() * 0.03, 0.12 + random.nextDouble() * 0.1, random.nextGaussian() * 0.03);
    }

    private Vec3 funnel() {
        Vec3 nose = Vec3.directionFromRotation(getXRot(), getYRot());
        return position().add(nose.x * 0.69, 1.7 + nose.y * 0.69, nose.z * 0.69);
    }

    private void breathe() {
        float fast = entityData.get(SPEED);
        if (!entityData.get(STEAM)) return;
        Vec3 up = funnel();
        if (random.nextFloat() < 0.12F + fast * 3) level().addAlwaysVisibleParticle(random.nextInt(4) == 0 ? ParticleTypes.CAMPFIRE_COSY_SMOKE : ModParticles.STEAM.get(), up.x, up.y, up.z, random.nextGaussian() * 0.005, 0.05 + random.nextDouble() * 0.03, random.nextGaussian() * 0.005);
        if (fast > 0.05F && random.nextInt(3) == 0) {                                                  // steam from the cylinders, close to the rails
            Vec3 nose = Vec3.directionFromRotation(0, getYRot());
            int side = random.nextBoolean() ? 1 : -1;
            if (entityData.get(SPARKS)) sparkle(nose);
            level().addParticle(ParticleTypes.CLOUD, getX() + nose.x * 0.8 - nose.z * 0.6 * side, getY() + 0.3, getZ() + nose.z * 0.8 + nose.x * 0.6 * side, -nose.z * 0.04 * side, 0.01, nose.x * 0.04 * side);
        }
    }

    /** After the rescue the trains of the pass trail sparks of every colour over the bridge. */
    private void sparkle(Vec3 nose) {
        int[] colours = {0xE8C35A, 0xD0574E, 0x6FBF73, 0xE89ABF, 0xF2EEDC};
        for (int k = 0; k < 6; k++) {
            double back = random.nextDouble() * 9;
            level().addAlwaysVisibleParticle(new DustParticleOptions(colours[random.nextInt(colours.length)], 0.9F), getX() - nose.x * back + random.nextGaussian() * 0.5, getY() + 1 + random.nextDouble() * 1.2, getZ() - nose.z * back + random.nextGaussian() * 0.5, 0, 0.04, 0);
        }
        level().addParticle(ModParticles.GOLDEN_SPARK.get(), getX() - nose.x * 3 + random.nextGaussian(), getY() + 1.6, getZ() - nose.z * 3 + random.nextGaussian(), 0, 0.03, 0);
    }

    // ------------------------------------------------------------------------- memory
    @Override
    public boolean shouldBeSaved() { return !express && !sky && super.shouldBeSaved(); }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("Fuel", fuel);
        out.putInt("Sense", sense);
        out.store("Cars", UUIDUtil.CODEC.listOf(), cars);
        if (line == null) return;
        out.store("Line", RailLine.Piece.CODEC.listOf(), line.pieces());
        out.putDouble("LineStart", line.first());
        out.putDouble("At", at);
        out.putDouble("Speed", speed);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        fuel = in.getIntOr("Fuel", 0);
        sense = in.getIntOr("Sense", 1) < 0 ? -1 : 1;
        cars.clear();
        in.read("Cars", UUIDUtil.CODEC.listOf()).ifPresent(cars::addAll);
        in.read("Line", RailLine.Piece.CODEC.listOf()).filter(l -> !l.isEmpty()).ifPresent(l -> line = new RailLine(in.getDoubleOr("LineStart", 0), l));
        at = in.getDoubleOr("At", 0);
        speed = in.getDoubleOr("Speed", 0);
    }

    // ------------------------------------------------------------------------- the model
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<FestiveLocomotive>("wheels", 0, test -> {
            FestiveLocomotive loco = test.animatable();
            test.setControllerSpeed(loco.moving() ? Math.max(0.15F, loco.entityData.get(SPEED) * 20 / 1.57F) * loco.sense() : 1);
            return test.setAndContinue(loco.moving() ? ROLL : IDLE);
        }));
        controllers.add(new AnimationController<FestiveLocomotive>("bell", 2, test -> com.geckolib.animation.object.PlayState.STOP).triggerableAnim("ring", BELL));
    }

    /** Which way the wheels turn, as seen from outside. */
    private int sense() {
        double dx = getX() - xo, dz = getZ() - zo;
        Vec3 nose = Vec3.directionFromRotation(0, getYRot());
        return dx * nose.x + dz * nose.z < -1.0E-4 ? -1 : 1;
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
