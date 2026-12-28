package dev.frostbound.wild.snowglobe;

import dev.frostbound.citadel.Advances;
import dev.frostbound.tale.TaleBlocks;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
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
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * It bathes in the springs of the terraces, on the ledge below the rim, with a folded towel on its head and its eyes shut. That is all it wants. But a towel like that is seen by others: a second one comes up behind it, takes
 * the towel, gets in beside it and looks the other way. Now and then the first one gets the towel back. Otherwise there is a snowball.
 *
 * <p>While they sit in the water the server holds them where they are ({@link #travel}). Nothing about it is saved: whoever comes back from a save stands in a warm pool and walks out.
 */
public class SnowMacaque extends WildAnimal {
    static final Act TOWEL_ON = Act.still("bath.towel", 36), DIP = Act.still("bath.dip", 46), ENTER = Act.still("bath.enter", 36), SOAK = Act.looping("bath.soak", 80, true), INNOCENT = Act.looping("bath.innocent", 80, true),
        SLIP = Act.still("bath.slip", 92), FEEL = Act.still("bath.feel", 62), LOOK = Act.still("bath.look", 56), RETAKE = Act.still("bath.retake", 50), THROW = Act.still("bath.throw", 52), STEAL = Act.still("thief.steal", 56),
        ROBBED = Act.still("thief.robbed", 50), SNOWED = Act.still("thief.snowed", 66), OUT = Act.still("bath.out", 36), SHAKE = Act.still("bath.shake", 34);
    private static final EntityDataAccessor<Boolean> TOWEL = SynchedEntityData.defineId(SnowMacaque.class, EntityDataSerializers.BOOLEAN);
    private static final int FAR = 14, OTHERS = 14;

    /**
     * A place to sit: a block of the rim, the water in front of it, and which way one looks from there.
     *
     * @param rim where it stands before and after
     * @param seat where its feet are while it sits: on the floor of the pool, its back to the rim
     */
    record Bath(BlockPos water, Direction ahead) {
        Vec3 rim() { return Vec3.atBottomCenterOf(water.relative(ahead.getOpposite()).above()).add(ahead.getStepX() * 0.12, 0, ahead.getStepZ() * 0.12); }
        Vec3 seat() { return Vec3.atBottomCenterOf(water).add(ahead.getStepX() * -0.16, 0, ahead.getStepZ() * -0.16); }
        Vec3 view() { return rim().add(ahead.getStepX() * 10, 0, ahead.getStepZ() * 10); }
        /** The one at its left hand. */
        Bath beside() { return new Bath(water.relative(ahead.getCounterClockWise()), ahead); }

        boolean fits(BlockGetter level) {
            BlockPos edge = water.relative(ahead.getOpposite()), before = water.relative(ahead);
            return isBath(level, water) && open(level, water.above()) && level.getBlockState(water.below()).isFaceSturdy(level, water.below(), Direction.UP)
                && level.getBlockState(edge).isFaceSturdy(level, edge, Direction.UP) && open(level, edge.above()) && open(level, edge.above(2)) && level.getBlockState(before).getCollisionShape(level, before).isEmpty() && open(level, before.above());
        }

        private static boolean open(BlockGetter level, BlockPos pos) {
            BlockState state = level.getBlockState(pos);
            return state.getCollisionShape(level, pos).isEmpty() && state.getFluidState().isEmpty();
        }
    }

    private @Nullable Bath bath;
    private @Nullable SnowMacaque other;
    private boolean thief;
    /** It is in the water, or on its way in or out. */
    private @Nullable Vec3 held;
    private int soaked;
    /** The towel is on nobody's head: this one has taken it off one, and has not put it on the other yet. */
    private boolean inPaws;
    /** Something has frightened it in the water, and it wants to get out: to there. */
    private @Nullable Vec3 ashore;

    public SnowMacaque(EntityType<? extends SnowMacaque> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() { return createAnimalAttributes().add(Attributes.MAX_HEALTH, 12).add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.STEP_HEIGHT, 1).add(Attributes.SAFE_FALL_DISTANCE, 6); }

    @Override protected Act[] repertoire() { return new Act[] {TOWEL_ON, DIP, ENTER, SOAK, INNOCENT, SLIP, FEEL, LOOK, RETAKE, THROW, STEAL, ROBBED, SNOWED, OUT, SHAKE}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(TOWEL, false);
    }

    @Override public boolean isFood(ItemStack stack) { return stack.is(Items.APPLE) || stack.is(Items.SWEET_BERRIES); }

    public boolean hasTowel() { return entityData.get(TOWEL); }
    void setTowel(boolean on) { entityData.set(TOWEL, on); }
    @Nullable Bath bath() { return bath; }
    @Nullable SnowMacaque other() { return other; }
    boolean inWater() { return held != null; }

    /** Acts that move a towel about: then the animation says where it is. */
    boolean towelMoves() { return acts().is(TOWEL_ON) || acts().is(STEAL) || acts().is(RETAKE) || acts().is(ROBBED); }

    // ------------------------------------------------------------------------- the water
    static boolean isBath(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(TaleBlocks.THERMAL_SPRING_WATER) && state.getFluidState().isSource();
    }

    /** Warm water within so many blocks, in the open. Every second column is looked at: the pools are bigger than that. */
    static List<BlockPos> water(LevelReader level, BlockPos around, int far, int most) {
        List<BlockPos> found = new ArrayList<>();
        for (int dx = -far; dx <= far; dx += 2) for (int dz = -far; dz <= far; dz += 2) {
            int x = around.getX() + dx, z = around.getZ() + dz;
            if (found.size() >= most || !level.hasChunk(x >> 4, z >> 4)) continue;
            BlockPos top = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1, z);
            if (Math.abs(top.getY() - around.getY()) <= 7 && isBath(level, top)) found.add(top);
        }
        return found;
    }

    private List<Bath> baths(ServerLevel level) {
        List<Bath> found = new ArrayList<>();
        for (BlockPos one : water(level, blockPosition(), FAR, 60)) {
            for (BlockPos cell : BlockPos.betweenClosed(one.offset(-1, 0, -1), one.offset(1, 0, 1))) for (Direction ahead : Direction.Plane.HORIZONTAL) {
                Bath bath = new Bath(cell.immutable(), ahead);
                if (!found.contains(bath) && bath.fits(level)) found.add(bath);
            }
        }
        Collections.shuffle(found);
        found.sort(Comparator.comparingDouble(b -> Math.floor(b.rim().distanceTo(position()) / 5) - (b.beside().fits(level) ? 1 : 0)));                    // near, and with room for two
        return found;
    }

    // ------------------------------------------------------------------------- the bath
    @Override
    public boolean perform(ServerLevel level) {
        if (bath != null || held != null || other != null) return false;
        int tried = 0;
        for (Bath one : baths(level)) {
            if (taken(level, one)) continue;
            if (goThen(one.rim(), one.view(), () -> acts().start(hasTowel() ? DIP : TOWEL_ON))) {
                bath = one;
                thief = false;
                soaked = 0;
                return true;
            }
            if (++tried >= 4) break;
        }
        return false;
    }

    private boolean taken(ServerLevel level, Bath one) {
        return !level.getEntitiesOfClass(SnowMacaque.class, getBoundingBox().inflate(FAR + 4, 8, FAR + 4), m -> m != this && m.bath != null && (m.bath.water().distManhattan(one.water()) < 2 || m.bath.water().equals(one.beside().water()))).isEmpty();
    }

    /** Somebody who has seen that towel. */
    private boolean tempt(ServerLevel level) {
        if (bath == null || !hasTowel() || !bath.beside().fits(level)) return false;
        List<SnowMacaque> all = level.getEntitiesOfClass(SnowMacaque.class, getBoundingBox().inflate(OTHERS, 6, OTHERS),
            m -> m != this && !m.hasTowel() && !m.isBaby() && m.bath == null && m.other == null && !m.acts().busy() && !m.errand().busy() && m.getLastHurtByMob() == null && !m.isLeashed() && !m.isPassenger());
        all.sort(Comparator.comparingDouble(this::distanceToSqr));
        for (SnowMacaque one : all.subList(0, Math.min(3, all.size()))) {
            if (!one.goThen(bath.rim(), bath.view(), () -> one.acts().start(STEAL))) continue;
            one.bath = bath.beside();
            one.thief = true;
            one.other = this;
            other = one;
            return true;
        }
        return false;
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == TOWEL_ON) {
            if (gone == 14) playSound(SnowglobeLife.FOLD.get(), 0.8F, 1);
            if (gone == 28) setTowel(true);
        } else if (act == DIP) {
            if (gone == 16 || gone == 28) {
                playSound(SnowglobeLife.DIP.get(), 0.7F, 1.1F);
                drops(level, 0.5, 5);
            }
        } else if (act == ENTER && bath != null) {
            slide(bath.rim(), bath.seat(), gone / 28F);
            if (gone == 18) {
                playSound(SnowglobeLife.IN.get(), 0.8F, 1);
                drops(level, 0.2, 16);
            }
        } else if (act == SOAK || act == INNOCENT) {
            if (gone == 30 && act == SOAK) playSound(SnowglobeLife.SIGH.get(), 0.7F, 0.9F + random.nextFloat() * 0.2F);
            if (gone % 12 == 0) level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1, getZ(), 1, 0.3, 0.05, 0.3, 0.005);
        } else if (act == SLIP) {
            if (gone == 55) {
                playSound(SnowglobeLife.IN.get(), 0.9F, 0.8F);
                drops(level, 0.1, 24);
            }
            if (gone == 60) playSound(SnowglobeLife.HUH.get(), 0.9F, 1.2F);
        } else if (act == STEAL) {
            if (bath != null && other != null && other.bath != null) slide(position(), other.bath.rim(), Math.min(1, gone / 8F));
            if (gone == 21) {
                if (other == null || !other.hasTowel()) {
                    acts().stop();
                    end(false);
                    return;
                }
                other.setTowel(false);
                inPaws = true;
                playSound(SnowglobeLife.STEAL.get(), 0.6F, 1);
            }
            if (gone == 41) putOn();
        } else if (act == FEEL && gone == 22) playSound(SnowglobeLife.HUH.get(), 0.8F, 1);
        else if (act == LOOK && gone == 34) playSound(SnowglobeLife.HUH.get(), 0.9F, 0.8F);
        else if (act == RETAKE) {
            if (gone == 13 && other != null && other.hasTowel()) {
                other.setTowel(false);
                inPaws = true;
                playSound(SnowglobeLife.STEAL.get(), 0.8F, 0.9F);
            }
            if (gone == 26 && inPaws) putOn();
        } else if (act == THROW && gone == 27 && other != null) {
            playSound(SnowglobeLife.THROW_BALL.get(), 0.8F, 1);
            other.acts().start(SNOWED);
        } else if (act == SNOWED && gone == 2) {
            playSound(SnowglobeLife.SMACK.get(), 1, 1);
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Items.SNOWBALL), getX(), getY() + 1.4, getZ(), 18, 0.2, 0.15, 0.2, 0.06);
        } else if (act == OUT && bath != null) {
            slide(bath.seat(), bath.rim(), gone / 24F);
            if (gone == 8) drops(level, 0.2, 12);
        } else if (act == SHAKE && gone >= 4 && gone < 26) {
            if (gone == 5) playSound(SnowglobeLife.SHAKE.get(), 0.8F, 1);
            if (gone % 2 == 0) drops(level, 0.7, 6);
        }
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (bath == null) {
            held = null;
            return;
        }
        if (act == TOWEL_ON) acts().start(DIP);
        else if (act == DIP) acts().start(ENTER);
        else if (act == ENTER) {
            if (thief && other != null) {
                acts().start(INNOCENT);
                other.acts().start(FEEL);
            } else acts().start(SOAK);
        } else if (act == SOAK || act == INNOCENT) soak(level);
        else if (act == SLIP) {
            applause(level);
            soaked = 9;
            acts().start(SOAK);
        } else if (act == FEEL) acts().start(LOOK);
        else if (act == LOOK) {
            applause(level);
            if (other == null || !other.hasTowel()) acts().start(OUT);
            else if (random.nextBoolean()) {
                acts().start(RETAKE);
                other.acts().start(ROBBED);
            } else acts().start(THROW);
        } else if (act == RETAKE || act == THROW || act == ROBBED || act == SNOWED) {
            soaked = 9;
            acts().start(SOAK);
        } else if (act == STEAL) {                                                                              // and in beside it, as if it had always sat there
            Bath mine = bath;
            held = null;
            if (!goThen(mine.rim(), mine.view(), () -> acts().start(ENTER))) letItBe();
        } else if (act == OUT) {
            held = null;
            acts().start(SHAKE);
            if (other != null && other.thief && other.soaked >= 9 && other.acts().is(SOAK)) other.acts().start(OUT);        // and the thief after it: one at a time
        } else if (act == SHAKE) end(false);
    }

    private void soak(ServerLevel level) {
        soaked++;
        if (soaked >= 9) {                                                                                      // it has had its story
            if (soaked >= 10 && !(thief && other != null && other.inWater())) acts().start(OUT);
            else acts().start(SOAK);
        } else if (thief) acts().start(INNOCENT);                                                              // the other one is still looking for it
        else if (other != null || soaked <= 2 && tempt(level)) acts().start(soaked < 8 ? SOAK : OUT);
        else acts().start(soaked < 2 ? SOAK : SLIP);
    }

    private void applause(ServerLevel level) {
        for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < 20 * 20 && !one.isSpectator()) Advances.grant(List.of(one), "the_good_towel");
    }

    private void drops(ServerLevel level, double ahead, int how) {
        Vec3 at = position().add(Vec3.directionFromRotation(0, yBodyRot).scale(ahead));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()), at.x, bath == null || acts().is(SHAKE) ? getY() + 0.7 : bath.water().getY() + 0.95, at.z, how, 0.25, 0.1, 0.25, 0.08);
    }

    /** From one place to another, first ahead and then down, or first up and then ahead. */
    private void slide(Vec3 from, Vec3 to, float t) {
        t = Math.clamp(t, 0F, 1F);
        float over = Mth.smoothstep(Math.clamp(from.y > to.y ? t * 1.7F : t * 1.7F - 0.7F, 0F, 1F)), down = Mth.smoothstep(Math.clamp(from.y > to.y ? t * 1.7F - 0.7F : t * 1.7F, 0F, 1F));
        held = new Vec3(Mth.lerp(over, from.x, to.x), Mth.lerp(down, from.y, to.y), Mth.lerp(over, from.z, to.z));
        setPos(held);
    }

    // ------------------------------------------------------------------------- and when something comes in between
    /** The rim, the warm water, and room above both. Once it is out and shakes itself it needs nothing any more. */
    @Override public boolean goesOn(ServerLevel level, Act act, int gone) { return super.goesOn(level, act, gone) && (bath == null || act == SHAKE || bath.fits(level)); }

    @Override public void brokenOff(ServerLevel level, Act act) { end(true); }

    private void putOn() {
        inPaws = false;
        setTowel(true);
    }

    /** There is one towel, before and after. What a thief has only just taken goes back to where it was, if there is still somebody there; everything else is its own. */
    private void settle() {
        if (!inPaws) return;
        if (thief && other != null && other.isAlive() && !other.isRemoved()) {
            inPaws = false;
            other.setTowel(true);
        } else putOn();
    }

    /**
     * The end of it, whichever.
     *
     * @param scared somebody was hurt, or something it takes is gone: then it is over for the other one as well, and whoever sits in the water gets out
     */
    private void end(boolean scared) {
        settle();
        SnowMacaque was = other;
        if (scared && held != null && bath != null) ashore = bath.rim();
        bath = null;
        other = null;
        held = null;
        thief = false;
        if (was != null && was.other == this) was.leftAlone(scared);
    }

    /** The other one is gone. If it sits in the water it sits there for a little longer; if it was still on its way it has forgotten what it wanted. */
    private void leftAlone(boolean scared) {
        settle();
        other = null;
        if (!scared && held != null && !acts().is(STEAL)) {
            if (soaked < 9 && !acts().is(OUT) && !acts().is(ENTER)) {
                soaked = 9;
                acts().start(SOAK);
            }
            return;
        }
        errand().forget();
        if (acts().busy() && (scared || !acts().is(SHAKE))) acts().stop();
        end(scared);
    }

    @Override protected void letItBe() { end(false); }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (tickCount % 200 == 7 && !hasHome()) water(level, blockPosition(), FAR, 1).stream().findFirst().ifPresent(w -> setHomeTo(w, 16));                // it stays with its spring
        if (ashore != null) {                                                                                  // on its own feet, the way it came
            if (!isInLiquid()) {
                ashore = null;
                if (bath == null) errand().forget();
            } else if (!errand().busy() && !goThen(ashore, null, () -> {})) ashore = null;
        }
        if (bath == null) return;
        if (other != null && (!other.isAlive() || other.isRemoved() || other.other != this)) leftAlone(true);
        else if (held != null && !acts().busy()) end(false);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (!hurt) return false;
        errand().forget();                                                                                     // on its way there, or to somebody's towel: at once, and not when it arrives
        end(true);
        return true;
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (!level().isClientSide()) {
            if (inPaws && reason.shouldSave()) putOn();                                                        // it has been saved with it
            end(true);
        }
        super.remove(reason);
    }

    /** In the water it is held where it sits; there is nothing else to it. */
    @Override
    public void travel(Vec3 input) {
        if (held == null) {
            super.travel(input);
            return;
        }
        setDeltaMovement(Vec3.ZERO);
        setPos(held);
        resetFallDistance();
    }

    @Override public boolean isPushable() { return held == null && super.isPushable(); }
    /** It has been doing this for longer than there have been stairs. */
    @SuppressWarnings("deprecation") @Override public boolean canBreatheUnderwater() { return true; }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
        super.dropCustomDeathLoot(level, source, killedByPlayer);
        if (hasTowel() || inPaws) spawnAtLocation(level, SnowglobeLife.BATH_TOWEL.get());
        inPaws = false;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("towel", hasTowel() || inPaws);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setTowel(input.getBooleanOr("towel", false));
    }
}
