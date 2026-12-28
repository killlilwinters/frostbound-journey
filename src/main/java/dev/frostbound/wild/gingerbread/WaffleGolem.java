package dev.frostbound.wild.gingerbread;

import dev.frostbound.citadel.Advances;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.wild.Act;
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
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A waffle, about one block high, with butter on it. There is nothing it likes better than itself with cocoa. It breaks off a corner and dips it into a hot spring, with great care and always for too long:
 * the soaked half falls in. It looks after it for a while. Then it takes the other corner and is quick about it. Whatever a warm waffle has lost grows back.
 *
 * <p>With shears one may cut a corner off as well. It does not mind, but it does look at one.
 */
public class WaffleGolem extends WildAnimal implements Shearable {
    static final Act SNIFF = Act.still("misc.sniff", 34), SNAP = Act.still("misc.snap", 36), DIP = Act.still("misc.dip", 64), STARE = Act.still("misc.stare", 42), AGAIN = Act.still("misc.again", 38),
        EAT = Act.still("misc.eat", 46), GROW = Act.still("misc.grow", 32), MEND = Act.still("misc.mend", 12);
    static final int RIGHT = 1, LEFT = 2;
    private static final EntityDataAccessor<Integer> MISSING = SynchedEntityData.defineId(WaffleGolem.class, EntityDataSerializers.INT);
    private static final int REACH = 12, SHUFFLE = 10;
    /** How far from the edge it stands, in blocks: near enough for an arm and a corner. */
    private static final double BRIM = 0.28;

    private @Nullable BlockPos pool;
    private Vec3 brim = Vec3.ZERO;
    /** Ticks until what is off grows back. */
    int growsIn;

    public WaffleGolem(EntityType<? extends WaffleGolem> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createAnimalAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.MOVEMENT_SPEED, 0.22).add(Attributes.STEP_HEIGHT, 1).add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
    }

    @Override protected Act[] repertoire() { return new Act[] {SNIFF, SNAP, DIP, STARE, AGAIN, EAT, GROW, MEND}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(MISSING, 0);
    }

    /** Which corners are off: {@link #RIGHT}, {@link #LEFT} or both. */
    public int missing() { return entityData.get(MISSING); }

    @Override public boolean isFood(ItemStack stack) { return stack.is(Items.COCOA_BEANS) || stack.is(Items.SUGAR); }

    // ------------------------------------------------------------------------- the scene
    @Override protected boolean inTheMood() { return super.inTheMood() && missing() == 0; }

    /** A spring with an edge it can stand on, and nothing over it. */
    @Override
    public boolean perform(ServerLevel level) {
        if (missing() != 0) return false;
        int tried = 0;
        for (BlockPos p : BlockPos.withinBoxByManhattanDistance(blockPosition(), REACH, 3, REACH)) {
            if (!cocoa(level, p)) continue;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos bank = p.relative(side);
                if (!level.getBlockState(bank).isFaceSturdy(level, bank, Direction.UP) || !level.getBlockState(bank.above()).isAir() || !level.getBlockState(bank.above(2)).isAir()) continue;
                Vec3 spot = Vec3.atBottomCenterOf(bank.above()).subtract(Vec3.atLowerCornerOf(side.getUnitVec3i()).scale(0.5 - BRIM));
                BlockPos at = p.immutable();
                if (goThen(spot, Vec3.atCenterOf(at), () -> begin(at, spot, side.getOpposite()))) return true;
                if (++tried == 4) return false;
            }
        }
        return false;
    }

    private static boolean cocoa(ServerLevel level, BlockPos p) {
        return level.getBlockState(p).is(ModBlocks.HOT_COCOA) && level.getFluidState(p).isSource() && level.getBlockState(p.above()).isAir();
    }

    private void begin(BlockPos at, Vec3 spot, Direction toward) {
        pool = at;
        brim = spot;
        setYRot(toward.toYRot());
        yBodyRot = yHeadRot = getYRot();
        acts().start(SNIFF);
    }

    /** As long as it has to do with the spring it stands at the brim of it. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        BlockPos bank = BlockPos.containing(brim).below();
        return super.goesOn(level, act, gone) && (act == EAT || act == GROW || act == MEND || level.getBlockState(bank).isFaceSturdy(level, bank, Direction.UP));
    }

    /** After a blow what is off takes its time to grow back. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt) growsIn = Math.max(growsIn, 200);
        return hurt;
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == EAT) eat(level, gone);
        else if (act == GROW || act == MEND) {
            if (act == MEND ? gone == 4 : gone == 10 || gone == 19) {
                playSound(GingerbreadLife.GROW.get(), 0.9F, act == GROW && gone == 19 ? 1.35F : 1.1F);
                for (int corner = RIGHT; corner <= LEFT; corner++) if (act == MEND ? (missing() & corner) != 0 : corner == (gone == 10 ? RIGHT : LEFT)) crumbs(level, 4, 0.9, beside(corner, 0.3));
            }
        } else {
            if (pool == null || !cocoa(level, pool)) {                                                             // somebody has taken it away in a bucket
                acts().stop();
                return;
            }
            Vec3 over = Vec3.atCenterOf(pool).subtract(position()).multiply(1, 0, 1).normalize().scale(0.7).add(beside(act == AGAIN ? LEFT : RIGHT, 0.47)).add(getX(), pool.getY() + 0.9, getZ());
            if (act == SNIFF) {
                Vec3 off = brim.subtract(position()).multiply(1, 0, 1);
                if (gone < SHUFFLE && off.lengthSqr() > 1.0E-4) move(MoverType.SELF, off.scale(1.0 / (SHUFFLE - gone)));   // walking is not exact enough for this
                if (gone == 9 || gone == 15) playSound(GingerbreadLife.SNIFF.get(), 0.7F, gone == 9 ? 1.2F : 1.35F);
            } else if (act == SNAP) {
                if (gone == 12 || gone == 18) playSound(GingerbreadLife.CREAK.get(), 0.6F, 1.1F + gone * 0.01F);
                if (gone == 23) snap(level, RIGHT);
            } else if (act == DIP) {
                if (gone == 11 || gone == 23 || gone == 33) wet(level, over, 4, GingerbreadLife.DIP.get(), 1.0F + gone * 0.01F);
                if (gone != 56) return;
                wet(level, over, 16, GingerbreadLife.PLOP.get(), 0.8F);
                for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < 16 * 16 && !one.isSpectator()) Advances.grant(List.of(one), "a_moment_too_long");
            } else if (act == STARE) {
                if (gone == 26) playSound(GingerbreadLife.SIGH.get(), 0.8F, 0.8F);
            } else if (act == AGAIN) {
                if (gone == 8) snap(level, LEFT);
                if (gone == 19) wet(level, over, 6, GingerbreadLife.DIP.get(), 1.5F);
            }
        }
    }

    private void eat(ServerLevel level, int gone) {
        if (gone == 7 || gone == 15 || gone == 23) {
            playSound(GingerbreadLife.MUNCH.get(), 0.8F, 1.0F + gone * 0.01F);
            crumbs(level, 5, 0.45, Vec3.ZERO);
            heal(1);
        }
        if (gone == 27) playSound(GingerbreadLife.HUM.get(), 0.9F, 1.3F);
    }

    private void snap(ServerLevel level, int corner) {
        entityData.set(MISSING, missing() | corner);
        growsIn = 200;                                                                                            // in case something comes between
        playSound(GingerbreadLife.SNAP.get(), 1.0F, 1.2F);
        crumbs(level, 10, 0.9, beside(corner, 0.3));
    }

    /** So far to the side on which it has this corner. */
    private Vec3 beside(int corner, double far) { return Vec3.directionFromRotation(0, yBodyRot + (corner == RIGHT ? 90 : -90)).scale(far); }

    private void crumbs(ServerLevel level, int count, double high, Vec3 aside) {
        Vec3 front = Vec3.directionFromRotation(0, yBodyRot).scale(0.2).add(aside);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ModBlocks.WAFER_BLOCK.get().defaultBlockState()), getX() + front.x, getY() + high, getZ() + front.z, count, 0.12, 0.08, 0.12, 0.03);
    }

    private void wet(ServerLevel level, Vec3 at, int count, SoundEvent sound, float pitch) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ModBlocks.CHOCOLATE_BRICKS.get().defaultBlockState()), at.x, at.y + 0.05, at.z, count, 0.12, 0.02, 0.12, 0.08);
        playSound(sound, 0.8F, pitch);
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == GROW || act == MEND) entityData.set(MISSING, 0);                                                   // until then the pictures show them growing
        Act next = act == SNIFF ? SNAP : act == SNAP ? DIP : act == DIP ? STARE : act == STARE ? AGAIN : act == AGAIN ? EAT : act == EAT ? GROW : null;
        if (next != null) acts().start(next);
    }

    // ------------------------------------------------------------------------- what is off grows back
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (missing() != 0 && !acts().busy() && !errand().busy() && --growsIn <= 0) acts().start(MEND);
    }

    @Override public boolean readyForShearing() { return isAlive() && !isBaby() && missing() != (RIGHT | LEFT) && !acts().busy(); }

    @Override
    public void shear(ServerLevel level, SoundSource source, ItemStack tool) {
        int corner = (missing() & RIGHT) == 0 ? RIGHT : LEFT;
        entityData.set(MISSING, missing() | corner);
        growsIn = 4800;
        level.playSound(null, this, SoundEvents.SHEEP_SHEAR, source, 1.0F, 1.0F);
        crumbs(level, 10, 0.9, beside(corner, 0.3));
        spawnAtLocation(level, new ItemStack(GingerbreadLife.WAFFLE.get()), 0.8F);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(Items.SHEARS) || !readyForShearing()) return super.mobInteract(player, hand);
        if (level() instanceof ServerLevel level) {
            errand().forget();
            shear(level, SoundSource.PLAYERS, held);
            gameEvent(GameEvent.SHEAR, player);
            held.hurtAndBreak(1, player, hand.asEquipmentSlot());
            getLookControl().setLookAt(player, 60, 60);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("missing", missing());
        output.putInt("grows_in", growsIn);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(MISSING, input.getIntOr("missing", 0));
        growsIn = input.getIntOr("grows_in", 0);
    }
}
