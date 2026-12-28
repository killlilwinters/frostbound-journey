package dev.frostbound.wild.astral;

import com.geckolib.animation.RawAnimation;
import dev.frostbound.citadel.Advances;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.Errand;
import dev.frostbound.wild.WildAnimal;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Other foxes listen for mice under the snow. This one waits for the sky to drop something. It sees a star fall and follows it with its nose; it goes there, round whatever is in the way; it creeps the last two steps, makes
 * up its mind with its hindquarters, and jumps. Then for a while there is only a tail. Now and then it comes up with a star in its mouth, and brings it to whoever has been watching. Mostly it comes up with snow on its nose.
 */
public class CometFox extends WildAnimal {
    static final Act GLIMPSE = Act.still("misc.glimpse", 60), STALK = Act.still("misc.stalk", 44), WIGGLE = Act.still("misc.wiggle", 28), POUNCE = Act.still("misc.pounce", 14), STUCK = Act.still("misc.stuck", 72),
        OUT = Act.still("misc.out", 26), EMPTY = Act.still("misc.empty", 66), PROUD = Act.still("misc.proud", 60), LAY = Act.still("misc.lay", 36);
    private static final EntityDataAccessor<Boolean> CARRIES = SynchedEntityData.defineId(CometFox.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation CARRYING = RawAnimation.begin().thenLoop("misc.carry");
    /** How far from the star it begins to creep, how far away it jumps, how high, and how often it finds something. */
    private static final double CREEP = 3, JUMP = 2.2, HIGH = 1.1;
    private static final float LUCK = 0.4F;
    /** Ticks of {@link #POUNCE} in which it takes off and is down again. */
    private static final int UP = 2, DOWN = 12;

    private @Nullable FallingStar star;
    private Vec3 goal = Vec3.ZERO, start = Vec3.ZERO;
    /** Only for tests: whether it will be lucky. */
    @Nullable Boolean fate;

    public CometFox(EntityType<? extends CometFox> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createAnimalAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.STEP_HEIGHT, 1).add(Attributes.SAFE_FALL_DISTANCE, 8);
    }

    @Override protected Act[] repertoire() { return new Act[] {GLIMPSE, STALK, WIGGLE, POUNCE, STUCK, OUT, EMPTY, PROUD, LAY}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(CARRIES, false);
    }

    @Override public boolean isFood(ItemStack stack) { return stack.is(Items.SWEET_BERRIES) || stack.is(Items.GLOW_BERRIES) || stack.is(AstralLife.STAR_CRUMB); }

    /** Has it a star in its mouth? */
    public boolean carries() { return entityData.get(CARRIES); }

    @Nullable FallingStar star() { return star; }

    @Override protected RawAnimation loop() { return carries() ? CARRYING : IDLE; }

    // ------------------------------------------------------------------------- where the star comes down
    /** By day nobody would see it. */
    @Override protected boolean inTheMood() { return super.inTheMood() && level().isDarkOutside() && !carries() && star == null; }

    /** There has to be snow under the open sky, a way there, and a free line for the jump. */
    @Override
    public boolean perform(ServerLevel level) {
        if (star != null || carries()) return false;
        int tried = 0;
        for (int go = 0; go < 40 && tried < 5; go++) {
            double a = random.nextDouble() * Math.PI * 2, far = 5.5 + random.nextDouble() * 7;
            Vec3 to = ground(level, getX() + Math.cos(a) * far, getZ() + Math.sin(a) * far);
            if (to == null || !snowy(level, to) || !level.canSeeSky(BlockPos.containing(to).above())) continue;
            Vec3 near = position().subtract(to).multiply(1, 0, 1).normalize();
            for (int turn = 0; turn < 8; turn++) {                                                                  // first from where it stands, then from further and further round
                Vec3 way = near.yRot((turn + 1) / 2 * (turn % 2 == 0 ? 1 : -1) * EIGHTH);
                Vec3 from = ground(level, to.x + way.x * CREEP, to.z + way.z * CREEP);
                if (from == null || Math.abs(from.y - to.y) > 1.1 || !free(level, from, to)) continue;
                tried++;
                if (reaches(from)) {
                    fall(level, to, from);
                    return true;
                }
                break;
            }
        }
        return false;
    }

    private static final float EIGHTH = (float) (Math.PI / 4);

    /** What it would stand on there: not much higher or lower than here, and with room for it. */
    private @Nullable Vec3 ground(ServerLevel level, double x, double z) {
        for (int dy = 3; dy >= -5; dy--) {
            BlockPos p = BlockPos.containing(x, getY() + dy - 0.5, z);
            if (!level.hasChunkAt(p)) return null;
            var shape = level.getBlockState(p).getCollisionShape(level, p);
            if (shape.isEmpty()) continue;
            Vec3 at = new Vec3(x, p.getY() + shape.max(Direction.Axis.Y), z);
            return level.getFluidState(p.above()).isEmpty() && level.noCollision(this, getDimensions(getPose()).makeBoundingBox(at)) ? at : null;
        }
        return null;
    }

    static boolean snowy(ServerLevel level, Vec3 at) {
        BlockPos p = BlockPos.containing(at.add(0, 0.01, 0));
        BlockState under = level.getBlockState(p.below());
        return level.getBlockState(p).getBlock() instanceof SnowLayerBlock || under.is(BlockTags.SNOW) || under.is(ModBlocks.INDIGO_SNOW_BLOCK);
    }

    /** Nothing in the way, on the ground or in the air. */
    private boolean free(ServerLevel level, Vec3 from, Vec3 to) {
        for (int k = 1; k < 10; k++) {
            double t = k / 10.0, jump = Math.max(0, (t - (1 - JUMP / CREEP)) / (JUMP / CREEP));
            Vec3 at = from.lerp(to, t).add(0, 0.05 + Math.max(0, to.y - from.y) * (1 - t) + HIGH * 4 * jump * (1 - jump), 0);
            if (!level.noCollision(this, getDimensions(getPose()).makeBoundingBox(at))) return false;
        }
        return true;
    }

    private boolean reaches(Vec3 spot) {
        if (position().distanceToSqr(spot) < 0.5) return true;
        PathNavigation legs = getNavigation();
        legs.setMaxVisitedNodesMultiplier(2);
        Path way = legs.createPath(BlockPos.containing(spot.add(0, 0.01, 0)), 0, 32);
        legs.resetMaxVisitedNodesMultiplier();
        return way != null && way.canReach();
    }

    private void fall(ServerLevel level, Vec3 to, Vec3 from) {
        star = AstralLife.FALLING_STAR.get().create(level, EntitySpawnReason.TRIGGERED);
        if (star == null) return;
        Vec3 away = to.subtract(position()).multiply(1, 0, 1).normalize().yRot((random.nextFloat() - 0.5F) * 0.7F);
        star.begin(to, to.add(away.x * 34, 44, away.z * 34));                                                      // from beyond, so that the fox sees it coming down in front of it
        level.addFreshEntity(star);
        goal = to;
        start = from;
        getNavigation().stop();
        acts().start(GLIMPSE);
        playSound(AstralLife.STAR.get(), 2.0F, 1);
    }

    private void face(Vec3 to) {
        float yaw = (float) Math.toDegrees(Math.atan2(to.z - getZ(), to.x - getX())) - 90;
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    // ------------------------------------------------------------------------- the scene
    /** The star, until it has it; a free way to it, until it jumps; and snow to put its head into. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        if (!super.goesOn(level, act, gone)) return false;
        if (act == GLIMPSE) return star != null;
        if (act == STALK || act == WIGGLE) return star != null && snowy(level, goal) && free(level, start, goal);
        if (act == POUNCE) return snowy(level, goal);
        return act != STUCK && act != OUT || snowy(level, position()) && position().subtract(goal).horizontalDistanceSqr() < 1;
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == GLIMPSE && gone > 3) Errand.turn(this, goal);                                                    // first the ears, then the nose, then the rest of it
        else if (act == LAY && gone < 9) {
            Player who = level.getNearestPlayer(this, 14);
            if (who != null) Errand.turn(this, who.position());
        } else if (act == STALK && (gone >= 6 && gone < 20 || gone >= 29 && gone < 37)) {                           // four steps, stop, two steps: misc.stalk moves its feet just as far
            Vec3 left = goal.subtract(position()).multiply(1, 0, 1);
            if (left.length() > JUMP) {
                setDeltaMovement(0, getDeltaMovement().y, 0);
                move(MoverType.SELF, left.normalize().scale(Math.min(0.04, left.length() - JUMP)));
                if (gone % 4 == 1) level.getBlockState(getOnPos()).playStepSound(level, getOnPos(), this, 0.08F, 1.3F);
            }
        } else if (act == POUNCE) pounce(level, gone);
        else if (act == STUCK) {
            boolean kicks = gone >= 16 && gone < 30 || gone >= 44 && gone < 60;
            if (kicks && gone % 4 == 0) {
                spray(level, 5, 0.25);
                playSound(AstralLife.DIG.get(), 0.5F, 0.9F + random.nextFloat() * 0.3F);
            }
            if (gone == 34) for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < 20 * 20 && !one.isSpectator()) Advances.grant(List.of(one), "make_a_wish");
        } else if (act == OUT && gone == 5) {
            spray(level, 26, 0.35);
            playSound(AstralLife.DIVE.get(), 0.9F, 1.3F);
        } else if (act == EMPTY && gone == 27) {
            playSound(AstralLife.SNEEZE.get(), 0.8F, 1);
            Vec3 nose = getEyePosition().add(getForward().scale(0.7));
            level.sendParticles(ParticleTypes.SNOWFLAKE, nose.x, nose.y, nose.z, 14, 0.12, 0.08, 0.12, 0.06);
        } else if (act == PROUD && gone == 15) spray(level, 8, 0.4);
        else if (act == LAY && gone == 14) putDown(level);
    }

    private void pounce(ServerLevel level, int gone) {
        if (gone == UP) {
            start = position();
            playSound(AstralLife.LEAP.get(), 0.8F, 1);
        }
        if (gone < UP || gone > DOWN) return;
        double t = (gone - UP + 1.0) / (DOWN - UP + 1);
        Vec3 at = start.lerp(goal, t).add(0, HIGH * 4 * t * (1 - t), 0);
        setDeltaMovement(Vec3.ZERO);                                                                                // what it does in the air is only this
        fallDistance = 0;
        move(MoverType.SELF, at.subtract(position()));
        if (gone != DOWN) return;
        spray(level, 34, 0.3);
        playSound(AstralLife.DIVE.get(), 1.0F, 1);
        if (star != null) star.discard();                                                                           // under the snow with it
        star = null;
    }

    private void spray(ServerLevel level, int count, double wide) {
        BlockState snow = level.getBlockState(getOnPos());
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, snow.isAir() ? ModBlocks.INDIGO_SNOW_BLOCK.get().defaultBlockState() : snow), getX(), getY() + 0.15, getZ(), count, wide, 0.1, wide, 0.1);
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.2, getZ(), count / 3, wide, 0.15, wide, 0.03);
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == GLIMPSE) {
            if (star == null || star.isRemoved() || !errand().begin(start, goal, 0.4, 1.1, 200, () -> acts().start(STALK), this::letItBe)) letItBe();
        } else if (act == STALK) acts().start(WIGGLE);
        else if (act == WIGGLE) {
            face(goal);
            acts().start(POUNCE);
        } else if (act == POUNCE) acts().start(STUCK);
        else if (act == STUCK) acts().start(OUT);
        else if (act == OUT) {
            boolean lucky = fate != null ? fate : random.nextFloat() < LUCK;
            entityData.set(CARRIES, lucky);
            acts().start(lucky ? PROUD : EMPTY);
        } else if (act == PROUD) bring(level);
    }

    /** To whoever is there, and it sits down in front of them. If it cannot get to anybody it lays it down where it is. */
    private void bring(ServerLevel level) {
        Player who = level.getNearestPlayer(this, 14);
        if (who != null && distanceToSqr(who) > 5) {
            Vec3 back = position().subtract(who.position()).multiply(1, 0, 1).normalize();
            Vec3 to = ground(level, who.getX() + back.x * 1.8, who.getZ() + back.z * 1.8);
            if (to != null && goThen(to, who.position(), () -> acts().start(LAY))) return;
        }
        acts().start(LAY);
    }

    private void putDown(ServerLevel level) {
        if (!carries()) return;
        entityData.set(CARRIES, false);
        Vec3 nose = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(0.6)).add(0, 0.15, 0);
        if (!level.noCollision(new net.minecraft.world.phys.AABB(nose, nose).inflate(0.12))) nose = position().add(0, 0.2, 0);
        ItemEntity crumb = new ItemEntity(level, nose.x, nose.y, nose.z, new ItemStack(AstralLife.STAR_CRUMB.get()), 0, 0, 0);
        crumb.setPickUpDelay(20);
        level.addFreshEntity(crumb);
        playSound(AstralLife.LAND_SOFT.get(), 0.5F, 1.4F);
    }

    /** Not this time. The star goes out where it lies. */
    @Override
    protected void letItBe() {
        if (star != null) star.fade();
        star = null;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt) {
            letItBe();
            if (errand().busy()) {
                errand().forget();
                getNavigation().stop();
            }
            if (isAlive()) putDown(level);
        }
        return hurt;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (star != null && (star.isRemoved() || !acts().busy() && !errand().busy())) letItBe();
        if (carries() && !acts().busy() && !errand().busy()) acts().start(LAY);                                     // somebody has called it away, or the world has been away for a while
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean byPlayer) {
        super.dropCustomDeathLoot(level, source, byPlayer);
        putDown(level);
    }

    /** Also when it is only unloaded: remove is not called for that. */
    @Override
    public void onRemoval(RemovalReason reason) {
        if (level() instanceof ServerLevel) letItBe();
        super.onRemoval(reason);
    }

    /** What a comet leaves behind it. Little of it, and only when it runs in the dark. */
    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() || acts().busy() || walkAnimation.speed() < 0.3F || random.nextInt(5) != 0 || !level().isDarkOutside()) return;
        Vec3 end = position().subtract(Vec3.directionFromRotation(0, yBodyRot).scale(1.15 * getScale() * (isBaby() ? 0.55 : 1)));
        level().addParticle(ParticleTypes.END_ROD, end.x + random.nextGaussian() * 0.06, end.y + 0.5 * getScale() * (isBaby() ? 0.55 : 1), end.z + random.nextGaussian() * 0.06, 0, -0.005, 0);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("star", carries());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(CARRIES, input.getBooleanOr("star", false));
    }
}
