package dev.frostbound.wild.crystal;

import dev.frostbound.citadel.Advances;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.registry.ModItems;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * From outside it is a stone with moss on it. It goes to the mirror ice when it thinks it is alone, looks at itself for a while, makes sure that nobody is coming, and opens its shell like a jewel box: from the left, from
 * the right, yes. Then the lid gets too heavy. It slams shut, the tortoise is frightened out of its wits and draws everything in, and on ice that has consequences. When it looks out again it is somewhere else.
 */
public class GeodeTortoise extends WildAnimal {
    static final Act GAZE = Act.still("misc.gaze", 44), OPEN = Act.still("misc.open", 48), POSE = Act.still("misc.pose", 60), CLAP = Act.still("misc.clap", 12), SLIDE = Act.still("misc.slide", 44), PEEK = Act.still("misc.peek", 68);
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(GeodeTortoise.class, EntityDataSerializers.INT);
    private static final int REACH = 12;
    /** How many ticks it gives itself to get there. It is slower than the others, and it knows. */
    private static final int PATIENCE = 320;
    /** Blocks per tick at the start, and what is left of it after each tick. */
    private static final double PUSH = 0.17, FADES = 0.945;
    /** How many ticks it takes until it is that fast: it is heavy, and it slips before it slides. */
    private static final int SLIPS = 6;

    private Vec3 sliding = Vec3.ZERO;
    private float spin;
    private boolean robbed;

    public GeodeTortoise(EntityType<? extends GeodeTortoise> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createAnimalAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.ARMOR, 8).add(Attributes.KNOCKBACK_RESISTANCE, 0.5).add(Attributes.MOVEMENT_SPEED, 0.17).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override protected Act[] repertoire() { return new Act[] {GAZE, OPEN, POSE, CLAP, SLIDE, PEEK}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(KIND, 0);
    }

    public Kind kind() { return Kind.of(entityData.get(KIND)); }

    public void kind(Kind kind) { entityData.set(KIND, kind.ordinal()); }

    @Override public boolean isFood(ItemStack stack) { return stack.is(ModBlocks.AURORA_MOSS_CARPET.asItem()) || stack.is(ModItems.CRYSTAL_BERRIES); }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        kind(Kind.of(random.nextInt(Kind.values().length)));
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        AgeableMob young = super.getBreedOffspring(level, other);
        if (young instanceof GeodeTortoise one) one.kind(other instanceof GeodeTortoise second && random.nextBoolean() ? second.kind() : kind());
        return young;
    }

    // ------------------------------------------------------------------------- the scene
    static boolean mirror(BlockState state) { return state.is(ModBlocks.MIRROR_ICE) || state.is(BlockTags.ICE); }

    /** Is there ice here one can see oneself in, and room to open a lid? */
    private static boolean stage(BlockGetter level, BlockPos p) {
        if (!mirror(level.getBlockState(p)) || !level.getBlockState(p.above()).isAir() || !level.getBlockState(p.above(2)).isAir()) return false;
        int ice = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) if (mirror(level.getBlockState(p.relative(d))) && level.getBlockState(p.relative(d).above()).isAir()) ice++;
        return ice >= 3;
    }

    @Override
    public boolean perform(ServerLevel level) {
        int tried = 0;
        for (BlockPos p : BlockPos.withinBoxByManhattanDistance(blockPosition(), REACH, 4, REACH)) {
            if (!stage(level, p)) continue;
            Vec3 there = Vec3.atBottomCenterOf(p.above());
            if (errand().begin(there, there.add(Vec3.atLowerCornerOf(widest(level, p.above()).getUnitVec3i())), 0.7, 1.1, PATIENCE, () -> acts().start(GAZE), this::letItBe)) return true;
            if (++tried == 4) return false;
        }
        return false;
    }

    /** Where there is most ice before it. */
    private static Direction widest(BlockGetter level, BlockPos p) {
        Direction best = Direction.NORTH;
        int most = -1;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int far = free(level, p, d);
            if (far <= most) continue;
            most = far;
            best = d;
        }
        return best;
    }

    /** How many blocks of ice there are this way with nothing on them. */
    private static int free(BlockGetter level, BlockPos p, Direction d) {
        for (int k = 1; k <= 7; k++) if (!mirror(level.getBlockState(p.relative(d, k).below())) || !level.getBlockState(p.relative(d, k)).isAir()) return k - 1;
        return 7;
    }

    /** As long as it looks at itself and shows itself there has to be ice to do it in. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        if (!super.goesOn(level, act, gone)) return false;
        if (act != GAZE && act != OPEN && act != POSE) return true;
        BlockPos under = BlockPos.containing(getX(), getY() - 0.5, getZ());
        for (BlockPos p : BlockPos.betweenClosed(under.offset(-1, 0, -1), under.offset(1, 0, 1))) if (stage(level, p)) return true;
        return false;
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == OPEN) {
            if (gone == 29) playSound(CrystalLife.CREAK.get(), 0.9F, 1);
            if (gone > 34 && gone % 3 == 0) glitter(level, 2);
            if (gone == 40) playSound(CrystalLife.GLITTER.get(), 1.0F, 1);
        } else if (act == POSE) {
            if (gone % 3 == 0) glitter(level, 3);
            if (gone % 15 == 4) playSound(CrystalLife.GLITTER.get(), 0.6F, 0.9F + gone * 0.008F);
            if (gone == 40) for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < 16 * 16 && !one.isSpectator()) Advances.grant(List.of(one), "inner_values");
        } else if (act == CLAP && gone == 3) {
            playSound(CrystalLife.CLAP.get(), 1.0F, 1);
            glitter(level, 12);
        } else if (act == SLIDE) slide(level, gone);
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == GAZE) {
            robbed = false;
            acts().start(OPEN);
        } else if (act == OPEN) acts().start(POSE);
        else if (act == POSE) acts().start(CLAP);
        else if (act == CLAP) acts().start(SLIDE);
        else if (act == SLIDE) acts().start(PEEK);
    }

    private void glitter(ServerLevel level, int count) { level.sendParticles(new DustParticleOptions(kind().light, 0.7F), getX(), getY() + 0.95, getZ(), count, 0.28, 0.2, 0.28, 0); }

    /** Off it goes, to where there is most ice, turning as it goes. A wall sends it back; at the edge of a drop it thinks better of it. */
    private void slide(ServerLevel level, int gone) {
        if (gone == 0) {
            Direction way = widest(level, blockPosition());
            sliding = mirror(level.getBlockState(getOnPos())) ? Vec3.atLowerCornerOf(way.getUnitVec3i()).add((random.nextDouble() - 0.5) * 0.4, 0, (random.nextDouble() - 0.5) * 0.4).normalize().scale(PUSH) : Vec3.ZERO;
            spin = sliding == Vec3.ZERO ? 0 : random.nextBoolean() ? 34 : -34;
        }
        double grip = Math.min(1, (gone + 1.0) / SLIPS);
        Vec3 step = sliding.scale(grip * grip);
        if (gone % 5 == 0 && step.lengthSqr() > 0.001) {
            playSound(CrystalLife.SLIDE.get(), (float) step.length() * 4, 1.2F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(getOnPos())), getX(), getY() + 0.05, getZ(), 4, 0.3, 0, 0.3, 0.03);
        }
        if (!level.noCollision(this, getBoundingBox().move(step.scale(1.2)).deflate(0.01))) {
            if (sliding.lengthSqr() > 0.002) playSound(CrystalLife.CLAP.get(), 0.3F, 1.6F);
            sliding = sliding.scale(-0.6);
            step = step.scale(-0.6);
            spin = -spin;
        }
        BlockPos ahead = BlockPos.containing(position().add(sliding.lengthSqr() < 1e-6 ? Vec3.ZERO : sliding.normalize().scale(0.6)));
        if (level.getBlockState(ahead.below()).getCollisionShape(level, ahead.below()).isEmpty()) sliding = step = Vec3.ZERO;
        setDeltaMovement(step.x, getDeltaMovement().y, step.z);
        setYRot(getYRot() + spin * (float) (grip * grip));
        yBodyRot = yHeadRot = getYRot();
        if (grip < 1) return;
        sliding = sliding.scale(FADES);
        spin *= 0.93F;
    }

    /** While it stands there with its lid open one can reach in, once. It notices. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || robbed || isFood(player.getItemInHand(hand)) || !(acts().is(POSE) || acts().is(OPEN) && acts().gone() > 40)) return super.mobInteract(player, hand);
        if (level() instanceof ServerLevel level) {
            robbed = true;
            ItemStack shard = new ItemStack(kind().shard());
            if (!player.addItem(shard)) spawnAtLocation(level, shard, 0.8F);
            playSound(CrystalLife.GLITTER.get(), 1.0F, 1.5F);
            acts().start(CLAP);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean byPlayer) {
        super.dropCustomDeathLoot(level, source, byPlayer);
        spawnAtLocation(level, new ItemStack(kind().shard(), 1 + random.nextInt(2)));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("crystals", entityData.get(KIND));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        kind(Kind.of(input.getIntOr("crystals", 0)));
    }
}
