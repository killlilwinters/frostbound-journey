package dev.frostbound.wild.geyser;

import dev.frostbound.citadel.Advances;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * It sits down on a vent and waits. The geyser does the rest: what carries it up is the same eruption that carries everybody else. On the way down it lies on its back in the air and drums on its pebble, and it nearly always comes
 * down in a pool. Then it goes and does it again.
 *
 * <p>In the air and in the water the server says where it goes ({@link #travel}); that is over as soon as its act is, whatever has ended it. No fall hurts it.
 */
public class GeyserOtter extends WildAnimal {
    static final Act PEER = Act.still("ride.peer", 62), WAIT = Act.looping("ride.wait", 60, true), BRACE = Act.still("ride.brace", 38), RISE = Act.looping("ride.rise", 12, true), TURN = Act.still("ride.turn", 16), SURF = Act.looping("ride.surf", 40, true),
        FLOAT = Act.looping("ride.float", 40, true), SPLASH = Act.still("ride.splash", 34), BOB = Act.looping("ride.bob", 40, true), LAND = Act.still("ride.land", 50), SHAKE = Act.still("ride.shake", 30);
    private static final int FAR = 11, POOL = 12;
    /** Blocks per tick: how fast it comes down, how fast it gets across at most, and how fast it swings from side to side meanwhile, once in two seconds as it rolls. */
    private static final double DOWN = 0.24, ACROSS = 0.2, SWAY = 0.045;
    /** From the top of the water down to its feet while it lies in it on its back. */
    private static final double DRAUGHT = 0.18, SURFACE = 0.89;

    private @Nullable BlockPos vent;
    private @Nullable Vec3 landing;
    /** Where the server takes it in this tick instead of its legs. */
    private @Nullable Vec3 carried;
    private boolean pool, wet;
    private int rides, waited, bobbed, aloft;
    private double top;

    public GeyserOtter(EntityType<? extends GeyserOtter> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() { return createAnimalAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.26).add(Attributes.STEP_HEIGHT, 1); }

    @Override protected Act[] repertoire() { return new Act[] {PEER, WAIT, BRACE, RISE, TURN, SURF, FLOAT, SPLASH, BOB, LAND, SHAKE}; }

    @Override public boolean isFood(ItemStack stack) { return stack.is(Items.COD) || stack.is(Items.SALMON); }

    @Nullable BlockPos vent() { return vent; }
    boolean inFlight() { return acts().is(RISE) || acts().is(TURN) || acts().is(SURF) || acts().is(FLOAT); }

    // ------------------------------------------------------------------------- up
    @Override
    public boolean perform(ServerLevel level) {
        if (vent != null || !onGround()) return false;
        for (BlockPos one : Vents.near(level, blockPosition(), FAR, 3)) {
            if (!level.getEntitiesOfClass(GeyserOtter.class, new net.minecraft.world.phys.AABB(one).inflate(1, 24, 1), o -> o != this && one.equals(o.vent)).isEmpty() || !go(one)) continue;             // one at a time
            rides = 2 + random.nextInt(2);
            return true;
        }
        return false;
    }

    private boolean go(BlockPos to) {
        Vec3 on = Vec3.atBottomCenterOf(to.above());
        if (!goThen(on, on.add(on.subtract(position()).multiply(1, 0, 1).scale(4)), () -> acts().start(PEER))) return false;
        vent = to;
        waited = 0;
        return true;
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        carried = null;
        if (vent == null) {
            acts().stop();
            return;
        }
        Vec3 hole = Vec3.atBottomCenterOf(vent.above());
        int phase = Vents.phase(level, vent);
        if (act == PEER || act == WAIT || act == BRACE) {
            Vec3 aside = hole.subtract(position()).multiply(0.25, 0, 0.25);
            setDeltaMovement(aside.x, getDeltaMovement().y, aside.z);                                          // exactly over it
            if (act == PEER && gone == 12) playSound(GeyserLife.SNIFF.get(), 0.8F, 1);
            if (act == PEER && gone == 23) level.sendParticles(ParticleTypes.CLOUD, hole.x, hole.y, hole.z, 3, 0.05, 0.02, 0.05, 0.03);
            if (act == WAIT && phase < 12) acts().start(BRACE);                                                // it needs half a second to get down on its belly
            else if (act == WAIT && gone % 15 == 6) playSound(GeyserLife.TAP.get(), 0.4F, 0.9F + random.nextFloat() * 0.2F);
        } else if (act == RISE) {
            Vec3 now = getDeltaMovement();
            setDeltaMovement((hole.x - getX()) * 0.2, now.y, (hole.z - getZ()) * 0.2);                         // it stays in the jet
            resetFallDistance();
            aloft++;
            if (now.y < 0.12 || verticalCollision) {
                top = getY();
                aloft = 0;
                if (verticalCollision || getY() < hole.y + 4) choose(level);
                else acts().start(TURN);
            }
        } else if (act == TURN || act == SURF) {
            carried = new Vec3((hole.x - getX()) * 0.2, (top + Math.sin(aloft * 0.3) * 0.35 - getY()) * 0.3, (hole.z - getZ()) * 0.2);
            aloft++;
            if (gone % 3 == 0) level.sendParticles(ParticleTypes.CLOUD, getX(), getY() - 0.1, getZ(), 2, 0.35, 0.05, 0.35, 0.04);
            if (act == TURN) return;                                                                            // first over onto its back, then we shall see
            if (phase >= Vents.RUMBLE + Vents.BLAST - 4 || phase < Vents.RUMBLE) choose(level);               // the geyser has had enough
        } else if (act == FLOAT) down(level, gone);
        else if (act == SPLASH || act == BOB) {
            if (landing == null || !Vents.isPool(level, BlockPos.containing(landing))) {
                acts().stop();
                over();
                return;
            }
            if (act == SPLASH && gone == 1) {
                playSound(GeyserLife.SPLASH.get(), 0.9F, 1);
                water(level, 40, 0.35);
            }
            if (act == SPLASH && gone == 20) water(level, 14, 0.2);
            if (act == BOB && (gone == 6 || gone == 11 || gone == 16 || gone == 21)) playSound(GeyserLife.TAP.get(), 0.5F, 1);
            carried = new Vec3((landing.x - getX()) * 0.2, (Math.floor(landing.y) + SURFACE - DRAUGHT - getY()) * 0.4, (landing.z - getZ()) * 0.2);
        } else if (act == LAND && gone == 1) {
            playSound(GeyserLife.THUMP.get(), 1, 1);
            BlockState on = getBlockStateOn();
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, on.isAir() ? Blocks.SNOW_BLOCK.defaultBlockState() : on), getX(), getY() + 0.1, getZ(), 40, 0.4, 0.1, 0.4, 0.12);
        } else if (act == SHAKE && gone >= 5 && gone < 24) {
            if (gone == 5) playSound(GeyserLife.SHAKEN.get(), 0.7F, 1);
            if (gone % 2 == 0) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, (pool ? Blocks.ICE : Blocks.SNOW_BLOCK).defaultBlockState()), getX(), getY() + 0.4, getZ(), 6, 0.3, 0.15, 0.3, 0.1);
        }
    }

    /** Until it is on its way down everything it does takes the vent. If that is gone, so is the jet, and it falls; which does not hurt it. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        boolean jet = act == PEER || act == WAIT || act == BRACE || act == RISE || act == TURN || act == SURF;
        return super.goesOn(level, act, gone) && (!jet || vent == null || Vents.isVent(level, vent));
    }

    private void water(ServerLevel level, int how, double wide) { level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + DRAUGHT + 0.1, getZ(), how, wide, 0.1, wide, 0.08); }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        carried = null;
        if (vent == null) return;
        if (act == PEER) acts().start(WAIT);
        else if (act == WAIT) {
            waited++;
            if (waited > 6) over();                                                                             // twice as long as any of them has ever taken
            else acts().start(WAIT);
        } else if (act == BRACE) acts().start(WAIT);                                                            // nothing came of it
        else if (act == TURN) acts().start(SURF);
        else if (act == RISE || act == SURF || act == FLOAT) acts().start(act);
        else if (act == SPLASH) {
            bobbed = 0;
            applause(level);
            acts().start(BOB);
        } else if (act == BOB) {
            if (++bobbed < 3) acts().start(BOB);
            else wet = true;                                                                                    // ashore, on its own feet
        } else if (act == LAND) {
            applause(level);
            acts().start(SHAKE);
        } else if (act == SHAKE) again();
    }

    /** That was good. */
    private void again() {
        BlockPos was = vent;
        over();
        if (was != null && --rides > 0 && Vents.isVent(level(), was)) go(was);
    }

    private void applause(ServerLevel level) {
        for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < 32 * 32 && !one.isSpectator()) Advances.grant(List.of(one), "right_on_time");
    }

    // ------------------------------------------------------------------------- and down
    /** Looks for a place while it is still up there: a pool, or else somewhere soft that is not the vent. */
    private void choose(ServerLevel level) {
        BlockPos here = vent == null ? blockPosition() : vent;
        double best = Double.MAX_VALUE;
        landing = null;
        for (int dx = -POOL; dx <= POOL; dx++) for (int dz = -POOL; dz <= POOL; dz++) {
            double far = dx * dx + dz * dz;
            if (far < 4 || far > POOL * POOL || far >= best || !level.hasChunk(here.getX() + dx >> 4, here.getZ() + dz >> 4)) continue;
            BlockPos at = Vents.top(level, here.getX() + dx, here.getZ() + dz);
            if (at.getY() > here.getY() + 6 || at.getY() < here.getY() - 12 || !Vents.isOpenPool(level, at)) continue;
            best = far;
            landing = Vec3.atBottomCenterOf(at).add(0, 0.5, 0);
        }
        pool = landing != null;
        for (int go = 0; go < 24 && landing == null; go++) {
            double a = random.nextDouble() * Math.PI * 2, r = 3 + random.nextDouble() * 3;
            BlockPos at = Vents.top(level, Mth.floor(here.getX() + 0.5 + Math.cos(a) * r), Mth.floor(here.getZ() + 0.5 + Math.sin(a) * r));
            if (Math.abs(at.getY() - here.getY()) < 6 && !Vents.isVent(level, at) && level.getBlockState(at).isFaceSturdy(level, at, Direction.UP)) landing = Vec3.atBottomCenterOf(at.above());
        }
        if (landing == null) landing = Vec3.atBottomCenterOf(here.above());
        aloft = 0;
        acts().start(FLOAT);
    }

    private void down(ServerLevel level, int gone) {
        if (landing == null) {
            choose(level);
            return;
        }
        aloft++;
        if (gone == 6 || gone == 11 || gone == 16 || gone == 21) playSound(GeyserLife.TAP.get(), 0.7F, 1);
        double left = Math.max(1, (getY() - landing.y) / DOWN);
        Vec3 way = landing.subtract(position()).multiply(1, 0, 1);
        double fast = Math.min(ACROSS, way.length() / Math.max(1, left * 0.8));
        way = way.lengthSqr() < 1.0E-4 ? Vec3.ZERO : way.normalize().scale(fast);
        double begins = Mth.smoothstep(Math.min(1, aloft / 14F)), swings = Math.sin(aloft * Math.PI / 20) * SWAY * begins * Math.clamp((getY() - landing.y) / 4, 0, 1);      // like a leaf, and straight at the end
        Vec3 side = Vec3.directionFromRotation(0, yBodyRot + 90).scale(swings);
        carried = new Vec3(way.x * begins + side.x, -DOWN * begins * (1 + 0.2 * Math.sin(aloft * Math.PI / 10)), way.z * begins + side.z);
        resetFallDistance();
        if (pool && Vents.isPool(level, blockPosition()) && getY() < blockPosition().getY() + SURFACE) {
            landing = new Vec3(getX(), blockPosition().getY() + 0.5, getZ());
            acts().start(SPLASH);
        } else if (onGround() && aloft > 3) {
            pool = false;
            acts().start(LAND);
        } else if (aloft > 300) {
            acts().stop();
            over();
        }
    }

    // ------------------------------------------------------------------------- what else can happen
    /** The end of it, whichever. */
    private void over() {
        vent = null;
        landing = null;
        carried = null;
        wet = false;
    }

    @Override protected void letItBe() { over(); }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        carried = null;
        super.customServerAiStep(level);
        if (vent != null && getDeltaMovement().y > 1 && !inFlight() && position().subtract(Vec3.atBottomCenterOf(vent)).horizontalDistance() < 1.2) {          // it has begun
            errand().forget();
            aloft = 0;
            playSound(GeyserLife.WHEE.get(), 1, 1);
            acts().start(RISE);
        }
        if (vent != null && !acts().busy() && !errand().busy()) {
            if (!wet || getLastHurtByMob() != null) over();
            else if (onGround() && !isInLiquid()) {
                wet = false;
                acts().start(SHAKE);
            } else if (tickCount % 30 == 0 && getNavigation().isDone()) ashore(level);
        }
        if (carried == null && isInLiquid()) {                                                                 // it swims: in the springs of this land nobody else does
            Vec3 now = getDeltaMovement();
            boolean out = horizontalCollision && level.noCollision(this, getBoundingBox().move(now.x * 2, 1.05, now.z * 2));
            setDeltaMovement(now.x, out ? 0.32 : Math.min(0.12, now.y + 0.05), now.z);
        }
    }

    /** The nearest dry place it can get to. */
    private void ashore(ServerLevel level) {
        for (int go = 0; go < 20; go++) {
            BlockPos at = Vents.top(level, getBlockX() + random.nextInt(17) - 8, getBlockZ() + random.nextInt(17) - 8);
            if (Math.abs(at.getY() - getBlockY()) < 4 && !Vents.isPool(level, at) && !Vents.isVent(level, at) && level.getBlockState(at).isFaceSturdy(level, at, Direction.UP) && getNavigation().moveTo(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 1.1)) return;
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt) over();
        return hurt;
    }

    @Override
    public void travel(Vec3 input) {
        if (carried == null) {
            super.travel(input);
            return;
        }
        setDeltaMovement(carried);
        move(MoverType.SELF, carried);
        resetFallDistance();
    }

    /** The geyser only takes who can be pushed; but in the pool nobody pushes it. */
    @Override public boolean isPushable() { return !acts().is(SPLASH) && !acts().is(BOB) && super.isPushable(); }
    @Override public boolean causeFallDamage(double distance, float times, DamageSource source) { return false; }
    @SuppressWarnings("deprecation") @Override public boolean canBreatheUnderwater() { return true; }
}
