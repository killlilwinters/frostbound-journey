package dev.frostbound.wild.chocolate;

import dev.frostbound.citadel.Advances;
import dev.frostbound.registry.ModTags;
import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * It smells a truffle under the snow of the bank, and digs it up. Such a day calls for a bath, and the river is right there. It gets up out of it all in chocolate and stands very straight, for it knows how it looks. And by then the
 * chocolate has set, and the truffle lies in front of its nose. It is to be seen what a pig can do with its tail alone.
 *
 * <p>Whoever wants to can take the truffle from it now. That works once a day with each pig: it remembers, and digs up nothing more until tomorrow. The ground is not changed by any of this.
 */
public class TrufflePig extends WildAnimal {
    static final Act DIG = Act.still("misc.dig", 68), ROLL = Act.still("misc.roll", 80), SET = Act.still("misc.set", 84), CRACK = Act.still("misc.crack", 48), EAT = Act.still("misc.eat", 44), ROBBED = Act.still("misc.robbed", 60);
    private static final EntityDataAccessor<Boolean> TAKEN = SynchedEntityData.defineId(TrufflePig.class, EntityDataSerializers.BOOLEAN);
    /** How far it follows its nose, and how long a day is. */
    private static final int SMELLS = 12, DAY = 24000;
    /** In this tick of the digging the truffle flies out, and in this one of the meal it is gone. */
    private static final int FOUND = 56, BITE = 11;

    /** Where it digs, and with the nose to which side. */
    private BlockPos bank = BlockPos.ZERO;
    private Direction ahead = Direction.NORTH;
    /** Until when it digs up nothing because somebody has robbed it, in the time of the world. */
    private long offended;

    public TrufflePig(EntityType<? extends TrufflePig> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() { return createAnimalAttributes().add(Attributes.MAX_HEALTH, 12).add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.STEP_HEIGHT, 1); }

    @Override protected Act[] repertoire() { return new Act[] {DIG, ROLL, SET, CRACK, EAT, ROBBED}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(TAKEN, false);
    }

    /** Has somebody taken the truffle that lay there? */
    public boolean isRobbed() { return entityData.get(TAKEN); }

    @Override public boolean isFood(ItemStack stack) { return stack.is(ChocolateLife.SNOW_TRUFFLE) || stack.is(Items.BROWN_MUSHROOM) || stack.is(Items.COCOA_BEANS); }

    // ------------------------------------------------------------------------- where
    /** On the bank: the river on its right, firm ground on its left to get out on, and something to dig in before its nose. */
    @Override
    public boolean perform(ServerLevel level) {
        if (!onGround() || isBaby() || level.getGameTime() < offended) return false;
        int looked = 0, tried = 0;
        for (BlockPos p : BlockPos.withinBoxByManhattanDistance(blockPosition(), SMELLS, 4, SMELLS)) {
            if (++looked > 6000) return false;
            if (!level.getFluidState(p).isSource() || !level.getBlockState(p).is(SweetBlocks.LIQUID_CHOCOLATE)) continue;
            for (Direction right : Direction.Plane.HORIZONTAL) {
                BlockPos at = p.relative(right.getOpposite()).above();
                Direction ahead = right.getCounterClockWise();
                if (!bank(level, at, ahead, right)) continue;
                Vec3 spot = Vec3.atBottomCenterOf(at);
                if (goThen(spot, spot.add(Vec3.atLowerCornerOf(ahead.getUnitVec3i())), () -> begin(ahead))) return true;
                if (++tried == 3) return false;                                                                    // looking for ways is work
                break;
            }
        }
        return false;
    }

    static boolean bank(ServerLevel level, BlockPos at, Direction ahead, Direction right) {
        return stands(level, at) && stands(level, at.relative(right.getOpposite())) && stands(level, at.relative(ahead)) && digs(level.getBlockState(at.relative(ahead).below())) && free(level, at.relative(right))
            && free(level, at.relative(right).above());
    }

    private static boolean stands(ServerLevel level, BlockPos p) { return level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP) && free(level, p) && free(level, p.above()); }

    /** The thin frost on the river is nothing to a pig. */
    private static boolean free(ServerLevel level, BlockPos p) {
        BlockState state = level.getBlockState(p);
        return level.getFluidState(p).isEmpty() && (state.getCollisionShape(level, p).isEmpty() || state.is(SweetBlocks.RIVER_FROST));
    }

    /** What a nose gets through. */
    static boolean digs(BlockState ground) { return ground.is(ModTags.Blocks.SUPPORTS_FROST_PLANTS) || ground.is(BlockTags.DIRT) || ground.is(BlockTags.SNOW) || ground.is(BlockTags.SAND); }

    private void begin(Direction ahead) {
        if (!(level() instanceof ServerLevel level) || !bank(level, blockPosition(), ahead, ahead.getClockWise())) return;    // something has been built here in the meantime
        bank = blockPosition();
        this.ahead = ahead;
        entityData.set(TAKEN, false);
        acts().start(DIG);
    }

    /** Something to dig in as long as it digs, and the river until it has bathed. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        Direction right = ahead.getClockWise();
        BlockPos river = bank.relative(right).below();
        if ((act == DIG || act == ROLL) && !(level.getFluidState(river).isSource() && level.getBlockState(river).is(SweetBlocks.LIQUID_CHOCOLATE))) return false;
        return super.goesOn(level, act, gone) && (act != DIG || bank(level, bank, ahead, right));
    }

    // ------------------------------------------------------------------------- the scene
    private Vec3 nose() { return position().add(Vec3.directionFromRotation(0, yBodyRot).scale(1.09)); }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        Vec3 nose = nose(), river = position().add(Vec3.directionFromRotation(0, yBodyRot + 90).scale(0.8));
        if (act == DIG) {
            if (gone == 4 || gone == 14 || gone == 22) playSound(ChocolateLife.SNIFF.get(), 0.8F, 1 + gone * 0.01F);
            if (gone >= 28 && gone < FOUND && gone % 4 == 0) {
                playSound(ChocolateLife.DIG.get(), 0.7F, 0.9F + random.nextFloat() * 0.2F);
                dust(level, level.getBlockState(BlockPos.containing(nose).below()), nose, 7, 0.1);
            }
            if (gone == FOUND) {
                playSound(ChocolateLife.FIND.get(), 1, 1);
                dust(level, level.getBlockState(BlockPos.containing(nose).below()), nose, 18, 0.2);
            }
        } else if (act == ROLL) {
            if (gone == 20 || gone == 34 || gone == 44 || gone == 54) {
                playSound(ChocolateLife.ROLL.get(), 1, 0.8F + gone * 0.005F);
                dust(level, SweetBlocks.LIQUID_CHOCOLATE.get().defaultBlockState(), river, gone == 20 ? 30 : 14, 0.3);
            }
        } else if (act == SET) {
            if (gone == 36 || gone == 62) playSound(ChocolateLife.GRUNT.get(), 0.8F, 1);
            if (gone == 48 || gone == 62 || gone == 75) {
                playSound(ChocolateLife.STRAIN.get(), 0.7F, 0.8F + gone * 0.004F);
                dust(level, SweetBlocks.LIQUID_CHOCOLATE.get().defaultBlockState(), position().add(0, 0.7, 0), 3, 0.3);
            }
        } else if (act == CRACK) {
            if (gone == 6) {
                playSound(ChocolateLife.CRACK.get(), 1, 1);
                dust(level, SweetBlocks.LIQUID_CHOCOLATE.get().defaultBlockState(), position().add(0, 0.7, 0), 40, 0.45);
                for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < 16 * 16 && !one.isSpectator()) Advances.grant(List.of(one), "well_set");
            }
        } else if (act == EAT) {
            if (gone >= BITE && gone < 38 && gone % 5 == 1) {
                playSound(ChocolateLife.EAT.get(), 0.7F, 0.9F + random.nextFloat() * 0.2F);
                level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, ChocolateLife.SNOW_TRUFFLE.get()), nose.x, getY() + 0.7, nose.z, 4, 0.1, 0.1, 0.1, 0.04);
            }
        } else if (act == ROBBED && gone == 14) playSound(ChocolateLife.ROBBED.get(), 0.9F, 1);
    }

    private static void dust(ServerLevel level, BlockState of, Vec3 at, int many, double wide) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, of), at.x, at.y + 0.15, at.z, many, wide, 0.12, wide, 0.05);
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == DIG) acts().start(ROLL);
        else if (act == ROLL) acts().start(SET);
        else if (act == SET) acts().start(CRACK);
        else if (act == CRACK) acts().start(isRobbed() ? ROBBED : EAT);
        else if (act == EAT) heal(4);
    }

    /** From when the truffle lies there until it is eaten. */
    boolean lies() { return !isRobbed() && (acts().is(DIG) && acts().gone() > FOUND + 6 || acts().is(ROLL) || acts().is(SET) || acts().is(CRACK) || acts().is(EAT) && acts().gone() < BITE - 3); }

    /** It cannot do anything about it. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!lies()) return super.mobInteract(player, hand);
        if (!(level() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        entityData.set(TAKEN, true);
        offended = level.getGameTime() + DAY;
        ItemStack truffle = new ItemStack(ChocolateLife.SNOW_TRUFFLE.get());
        if (!player.getInventory().add(truffle)) player.drop(truffle, false, Prediction.SERVER_ONLY);
        playSound(ChocolateLife.FIND.get(), 0.8F, 1.3F);
        if (player instanceof ServerPlayer one) Advances.grant(List.of(one), "finders_keepers");
        return InteractionResult.SUCCESS_SERVER;
    }

    // ------------------------------------------------------------------------- the rest
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putLong("offended", offended);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        offended = input.getLongOr("offended", 0);
    }

    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(net.minecraft.sounds.SoundEvents.PIG_STEP, 0.15F, 1); }
}
