package dev.frostbound.wild.patchwork;

import dev.frostbound.citadel.Advances;
import dev.frostbound.tale.WoolBlocks;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import dev.frostbound.wild.tinsel.Footing;
import com.geckolib.animation.RawAnimation;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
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
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Sewn from what was left over when the hills were quilted, and never finished off with a knot. Every now and then a thread catches on a fence or in a bush. The lamb walks on and gets smaller with every step, one row of
 * stitches after the other, and behind it lies the thread, all the way back to the fence. Then there is a draft. It winds itself up again, walking backward along its own thread, and is as large as before. One patch
 * is in the wrong place after that, but it is not somebody who would notice.
 *
 * <p>The thread is no block and no item. It is there as long as {@link #ANCHOR} is, and whoever watches draws it along the way the lamb has gone.
 */
public class PatchworkLamb extends WildAnimal {
    static final Act SNAG = Act.still("misc.snag", 24), UNRAVEL = Act.moving("misc.unravel", 100), NOTICE = Act.still("misc.notice", 60), REWIND = Act.still("misc.rewind", 90), WRONG = Act.still("misc.wrong", 60),
        MENDED = Act.still("misc.mended", 40);
    private static final EntityDataAccessor<Optional<BlockPos>> ANCHOR = SynchedEntityData.defineId(PatchworkLamb.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    private static final EntityDataAccessor<Boolean> MISFIT = SynchedEntityData.defineId(PatchworkLamb.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation MISFIT_IDLE = RawAnimation.begin().thenLoop("misc.idle_wrong");
    private static final int REACH = 12;
    /** How far it walks on, and how far at least, or nobody would see what is going on. */
    private static final double FAR = 9, NEAR = 5, PACE = 0.9;
    /** When it begins to wind itself up and when it is done, in ticks of {@link #REWIND}. */
    private static final int FROM = 3, UNTIL = 87;

    /** Where it has been since the thread caught, on the server to walk back there, on the client to draw it. */
    private final List<Vec3> trail = new ArrayList<>();
    private double length;
    private @Nullable Vec3 onward;

    public PatchworkLamb(EntityType<? extends PatchworkLamb> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() { return createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.23); }

    @Override protected Act[] repertoire() { return new Act[] {SNAG, UNRAVEL, NOTICE, REWIND, WRONG, MENDED}; }
    @Override public boolean isFood(ItemStack stack) { return stack.is(ItemTags.SHEEP_FOOD); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(ANCHOR, Optional.empty());
        data.define(MISFIT, false);
    }

    /** What its thread hangs on, or null. */
    public @Nullable BlockPos anchor() { return entityData.get(ANCHOR).orElse(null); }
    /** Is there a patch where it does not belong? */
    public boolean misfit() { return entityData.get(MISFIT); }
    List<Vec3> trail() { return trail; }

    @Override protected RawAnimation loop() { return misfit() ? MISFIT_IDLE : IDLE; }

    // ------------------------------------------------------------------------- where a thread catches
    /** A fence before a bush, and a bush before grass. */
    private static int catches(BlockState state) {
        if (state.is(BlockTags.FENCES)) return 0;
        if (state.is(BlockTags.LEAVES)) return 1;
        return state.getBlock() instanceof VegetationBlock && WoolBlocks.BUTTON_FLOWERS.stream().noneMatch(state::is) ? 2 : -1;
    }

    /** A fence or a bush it can get to, and from there a way on. */
    @Override
    public boolean perform(ServerLevel level) {
        if (!onGround() || isBaby()) return false;
        List<BlockPos> all = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(blockPosition().offset(-REACH, -2, -REACH), blockPosition().offset(REACH, 2, REACH))) if (catches(level.getBlockState(p)) >= 0) all.add(p.immutable());
        all.sort(Comparator.comparingDouble(p -> catches(level.getBlockState(p)) * 64 + p.distSqr(blockPosition())));
        int tries = 0;
        for (BlockPos p : all) for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos foot = p.relative(side);
            if (!Footing.stands(level, foot, 1) || !level.getBlockState(foot).getFluidState().isEmpty()) continue;
            if (++tries > 12) return false;
            Vec3 spot = Vec3.atBottomCenterOf(foot);
            if (goThen(spot, Vec3.atCenterOf(p), () -> snag(level, p))) return true;
        }
        return false;
    }

    /** It is there. Now there has to be a way on as well, or it scratches itself and that is that. */
    private void snag(ServerLevel level, BlockPos p) {
        onward = catches(level.getBlockState(p)) < 0 ? null : wayOn(level, p);
        if (onward == null) return;
        entityData.set(ANCHOR, Optional.of(p));
        trail.clear();
        length = 0;
        acts().start(SNAG);
    }

    private @Nullable Vec3 wayOn(ServerLevel level, BlockPos p) {
        Vec3 away = position().subtract(Vec3.atCenterOf(p)).multiply(1, 0, 1).normalize();
        float yaw = (float) (Mth.atan2(away.z, away.x) * Mth.RAD_TO_DEG) - 90;
        for (int k = 0; k < 14; k++) {
            Vec3 way = Vec3.directionFromRotation(0, yaw + (k % 2 == 0 ? 1 : -1) * (k / 2) * 22 + random.nextInt(16) - 8);
            BlockPos foot = Footing.near(level, BlockPos.containing(position().add(way.scale(FAR - k % 3))), 2, 2, 1);
            if (foot == null) continue;
            var path = getNavigation().createPath(foot, 0);
            if (path != null && path.canReach() && path.getNodeCount() < 2 * FAR) return Vec3.atBottomCenterOf(foot);
        }
        return null;
    }

    // ------------------------------------------------------------------------- the scene
    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        BlockPos hangs = anchor();
        if (hangs != null && act != MENDED && (catches(level.getBlockState(hangs)) < 0 || isPassenger())) {         // somebody has taken away what it hung on
            mend(level);
            return;
        }
        if (act == SNAG && gone == 8) {
            playSound(PatchworkLife.SNAG.get(), 1, 1);
            fluff(level, 4);
        } else if (act == UNRAVEL) {
            remember();
            if (errand().busy()) getNavigation().setSpeedModifier(pace(gone));
            if (gone % 14 == 2) playSound(PatchworkLife.UNRAVEL.get(), 0.7F, 0.9F + gone * 0.005F);
            if (gone % 14 == 9) fluff(level, 2);
        } else if (act == NOTICE && (gone == 14 || gone == 40)) playSound(PatchworkLife.NOTICE.get(), 1, gone == 14 ? 1.3F : 1.6F);
        else if (act == REWIND) back(level, gone);
        else if (act == WRONG) {
            if (gone == 2) playSound(PatchworkLife.SHAKE.get(), 1, 1.2F);
            if (gone == 16) entityData.set(MISFIT, true);
            if (gone == 46) {
                playSound(PatchworkLife.NOTICE.get(), 1, 1);
                seen(level);
            }
        } else if (act == MENDED && gone == 22) {
            playSound(PatchworkLife.MEND.get(), 1, 1.1F);
            fluff(level, 10);
        }
    }

    /** The smaller it is, the smaller are its steps; and the last ones are very small. */
    static double pace(int gone) { return PACE * (1 - 0.3 * gone / UNRAVEL.ticks()) * (gone < 84 ? 1 : 1 - 0.55 * Math.min(1, (gone - 84) / 14.0)); }

    private void remember() {
        if (!trail.isEmpty() && trail.getLast().distanceToSqr(position()) < 0.0025) return;
        if (!trail.isEmpty()) length += trail.getLast().distanceTo(position());
        trail.add(position());
    }

    /** Backward the way it has come, exactly as fast as the rows come back. */
    private void back(ServerLevel level, int gone) {
        if (gone % 5 == 0) playSound(PatchworkLife.WIND.get(), 0.5F, 0.9F + gone * 0.009F);
        if (gone % 10 == 4) fluff(level, 2);
        if (gone < FROM || trail.size() < 2) return;
        double left = length * Math.clamp((UNTIL - gone) / (double) (UNTIL - FROM), 0, 1), sum = 0;
        for (int k = 1; k < trail.size(); k++) {
            Vec3 a = trail.get(k - 1), b = trail.get(k);
            double step = a.distanceTo(b);
            if (sum + step >= left || k == trail.size() - 1) {
                Vec3 to = a.lerp(b, step == 0 ? 0 : Math.clamp((left - sum) / step, 0, 1)), ahead = b.subtract(a);
                if (to.distanceToSqr(position()) > 4) {                                                             // it has been carried off
                    mend(level);
                    return;
                }
                if (ahead.horizontalDistanceSqr() > 1.0E-4) {
                    float yaw = (float) (Mth.atan2(ahead.z, ahead.x) * Mth.RAD_TO_DEG) - 90;
                    setYRot(Mth.rotLerp(0.4F, getYRot(), yaw));
                    yBodyRot = yHeadRot = getYRot();
                }
                if (level.noCollision(this, getBoundingBox().move(to.subtract(position())).deflate(0.05))) setPos(to);
                setDeltaMovement(Vec3.ZERO);
                return;
            }
            sum += step;
        }
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == SNAG) {
            acts().start(UNRAVEL);
            remember();
            if (onward == null || !errand().begin(onward, null, 0.7, PACE, 120, () -> {}, () -> {})) mend(level);
        } else if (act == UNRAVEL) {
            errand().forget();
            getNavigation().stop();
            if (length < NEAR * 0.4) mend(level);                                                                  // it has not got away from there
            else acts().start(NOTICE);
        } else if (act == NOTICE) {
            remember();
            acts().start(REWIND);
        } else if (act == REWIND) {
            entityData.set(ANCHOR, Optional.empty());
            acts().start(WRONG);
        }
    }

    /** It walks on while its thread runs out: that is over too. */
    @Override
    public void brokenOff(ServerLevel level, Act act) {
        super.brokenOff(level, act);
        errand().forget();
        getNavigation().stop();
    }

    /** Everything comes back at once, and to where it belongs. */
    private void mend(ServerLevel level) {
        errand().forget();
        getNavigation().stop();
        entityData.set(ANCHOR, Optional.empty());
        entityData.set(MISFIT, false);
        acts().start(MENDED);
    }

    private void seen(ServerLevel level) {
        for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < 16 * 16 && !one.isSpectator()) Advances.grant(List.of(one), "loose_thread");
    }

    private void fluff(ServerLevel level, int how) {
        Block wool = WoolBlocks.YARN.get(random.nextBoolean() ? 2 : 0).get();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, wool.defaultBlockState()), getX(), getY() + 0.4, getZ(), how, 0.25, 0.2, 0.25, 0.02);
    }

    /** Whoever has a bit of string, or shears to cut the knot with, can spare it the trouble. A patch in the wrong place is a matter of a few stitches too. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        boolean string = held.is(Items.STRING), open = anchor() != null && !acts().is(SNAG);
        if (!string && !held.is(Items.SHEARS) || !open && (!misfit() || acts().busy())) return super.mobInteract(player, hand);
        if (level() instanceof ServerLevel level) {
            if (string) held.consume(1, player);
            else held.hurtAndBreak(1, player, hand.asEquipmentSlot());
            setPersistenceRequired();
            if (open) {
                mend(level);
                seen(level);
            } else {
                entityData.set(MISFIT, false);
                playSound(PatchworkLife.MEND.get(), 1, 1.3F);
                fluff(level, 5);
            }
        }
        return InteractionResult.SUCCESS;
    }

    // ------------------------------------------------------------------------- every tick
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (!acts().busy() && anchor() != null) {                                                                  // frightened, in the middle of it: then it is whole again at once, and no thread is left
            entityData.set(ANCHOR, Optional.empty());
            trail.clear();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) return;
        if (anchor() == null || !acts().busy()) {
            trail.clear();
            return;
        }
        if (acts().is(REWIND)) {
            while (!trail.isEmpty() && trail.getLast().subtract(position()).horizontalDistance() < 0.45) trail.removeLast();
            while (trail.size() > 1 && trail.getLast().distanceToSqr(trail.get(trail.size() - 2)) + 0.01 > position().distanceToSqr(trail.get(trail.size() - 2))) trail.removeLast();
        } else if (trail.isEmpty() || trail.getLast().subtract(position()).horizontalDistanceSqr() > 0.16) trail.add(new Vec3(getX(), top(level(), position()), getZ()));
    }

    /** How high the snow lies here. One sinks into it, but a thread does not. */
    static double top(Level level, Vec3 at) {
        BlockPos p = BlockPos.containing(at.x, at.y + 0.05, at.z);
        BlockState state = level.getBlockState(p);
        double snow = state.getBlock() instanceof SnowLayerBlock ? p.getY() + state.getValue(SnowLayerBlock.LAYERS) / 8.0 : at.y;
        return Math.max(at.y, snow) + 0.03;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("misfit", misfit());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(MISFIT, input.getBooleanOr("misfit", false));
    }
}
