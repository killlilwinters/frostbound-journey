package dev.frostbound.wild.waxwood;

import dev.frostbound.citadel.Advances;
import dev.frostbound.tale.TaleItems;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import dev.frostbound.wild.tinsel.Footing;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A mouse of wax with a wick for a tail, and the wick burns. It cannot pass a candle that is out. It turns round, holds its tail to it, burns its own ear, tries again, and then it burns: really, and for whoever comes by after
 * it. It warms its paws. And there is something behind it that is warm as well, and rather close: its own tail, which it has to chase, catch and blow out.
 */
public class WickMouse extends WildAnimal {
    static final Act SNIFF = Act.still("misc.sniff", 44), LIGHT = Act.still("misc.light", 76), WARM = Act.still("misc.warm", 72), NOTICE = Act.still("misc.notice", 48), BLOW = Act.still("misc.blow", 90),
        CONTENT = Act.still("misc.content", 60), OWN = Act.still("misc.own", 64);
    private static final EntityDataAccessor<Boolean> LIT = SynchedEntityData.defineId(WickMouse.class, EntityDataSerializers.BOOLEAN);
    private static final int REACH = 10;
    /** The tick at which its tail is at the wick. */
    private static final int KINDLES = 52;
    /** How far from the middle of a candle it stands, so that its tail gets there; from a campfire a little farther. */
    private static final double CLOSE = 0.9, FARTHER = 1.15;
    /** After so many ticks its tail burns again, or sooner if it comes by a light. */
    private static final int DARK = 3600, SHORTLY = 1200;

    private @Nullable BlockPos candle;
    private int dark;

    public WickMouse(EntityType<? extends WickMouse> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createAnimalAttributes().add(Attributes.MAX_HEALTH, 5).add(Attributes.MOVEMENT_SPEED, 0.27);
    }

    @Override protected Act[] repertoire() { return new Act[] {SNIFF, LIGHT, WARM, NOTICE, BLOW, CONTENT, OWN}; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(LIT, true);
    }

    /** Does its tail burn? */
    public boolean isLit() { return entityData.get(LIT); }

    void setLit(boolean lit) {
        entityData.set(LIT, lit);
        dark = 0;
    }

    @Override public boolean isFood(ItemStack stack) { return stack.is(Items.HONEYCOMB) || stack.is(TaleItems.ENCHANTED_BEESWAX); }

    // ------------------------------------------------------------------------- where to
    private static boolean isOut(BlockState state) {
        return (state.getBlock() instanceof AbstractCandleBlock || state.getBlock() instanceof CampfireBlock) && !state.getValue(BlockStateProperties.LIT) && !state.getValueOrElse(BlockStateProperties.WATERLOGGED, false);
    }

    /** To a candle that is out. If there is none, or no way, or if animals are not to touch anything, there is always its own tail. */
    @Override
    public boolean perform(ServerLevel level) {
        if (!onGround() || !isLit()) return false;
        if (level.getGameRules().get(GameRules.MOB_GRIEFING) && goesToACandle(level)) return true;
        candle = null;
        acts().start(OWN);
        return true;
    }

    private boolean goesToACandle(ServerLevel level) {
        int tried = 0;
        for (BlockPos p : BlockPos.withinBoxByManhattanDistance(blockPosition(), REACH, 2, REACH)) {
            BlockState state = level.getBlockState(p);
            if (!isOut(state)) continue;
            BlockPos it = p.immutable();
            Vec3 middle = Vec3.atBottomCenterOf(it);
            double off = state.getBlock() instanceof CampfireBlock ? FARTHER : CLOSE;
            for (Direction d : Direction.Plane.HORIZONTAL.shuffledCopy(random)) {
                if (!Footing.stands(level, it.relative(d), 1)) continue;
                if (goThen(middle.add(d.getStepX() * off, 0, d.getStepZ() * off), middle, () -> begin(it))) return true;
                if (++tried == 4) return false;
            }
        }
        return false;
    }

    private void begin(BlockPos it) {
        candle = it;
        acts().start(SNIFF);
    }

    /** Somebody has taken it away, or has put it out again. */
    private boolean gone(ServerLevel level, boolean shouldBurn) {
        if (candle == null) return false;
        BlockState state = level.getBlockState(candle);
        return shouldBurn ? !state.getValueOrElse(BlockStateProperties.LIT, false) : !isOut(state);
    }

    // ------------------------------------------------------------------------- the play
    private Vec3 behind(double far, double high) { return position().subtract(Vec3.directionFromRotation(0, yBodyRot).scale(far)).add(0, high, 0); }

    private void puff(ServerLevel level, ParticleOptions what, Vec3 at, int many) { level.sendParticles(what, at.x, at.y, at.z, many, 0.04, 0.04, 0.04, 0.005); }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (candle != null && gone == 0) {
            Vec3 to = Vec3.atBottomCenterOf(candle);
            float yaw = (float) (Mth.atan2(to.z - getZ(), to.x - getX()) * Mth.RAD_TO_DEG) - 90;
            setYRot(yaw);
            yBodyRot = yHeadRot = yaw;
        }
        if (act == SNIFF) {
            if (gone < 14 && candle != null) {
                Vec3 off = position().subtract(Vec3.atBottomCenterOf(candle)).multiply(1, 0, 1);
                double wrong = (level.getBlockState(candle).getBlock() instanceof CampfireBlock ? FARTHER : CLOSE) - off.length();
                move(MoverType.SELF, off.normalize().scale(Math.clamp(wrong, -0.06, 0.06)));
            }
            if (gone == 4 || gone == 16 || gone == 21 || gone == 26) playSound(WaxwoodLife.SNIFF.get(), 0.5F, 1 + gone * 0.01F);
            if (gone(level, false)) acts().stop();
        } else if (act == LIGHT) {
            if (gone == 28) playSound(WaxwoodLife.MISS.get(), 0.6F, 1);
            if (gone == 36) {                                                                                      // it has turned its back, so its ears are on the far side of it
                playSound(WaxwoodLife.SINGE.get(), 0.5F, 1.4F);
                puff(level, ParticleTypes.SMOKE, behind(0.2, 0.62), 3);
            }
            if (gone < KINDLES && gone(level, false)) acts().stop();
            else if (gone == KINDLES) kindle(level);
        } else if (act == WARM) {
            if (gone == 20 || gone == 50) playSound(WaxwoodLife.WARM.get(), 0.35F, 1);
            if (gone(level, true)) acts().stop();
        } else if (act == NOTICE) {
            if (gone == 14 || gone == 19) playSound(WaxwoodLife.SNIFF.get(), 0.6F, 1.2F);
            if (gone == 8 || gone == 14 || gone == 20 || gone == 26) puff(level, ParticleTypes.SMOKE, behind(0.12, 0.72), 1);
            if (gone == 38) playSound(WaxwoodLife.SINGE.get(), 0.5F, 1.4F);
        } else if (act == OWN && gone % 14 == 8) {
            playSound(WaxwoodLife.CHASE.get(), 0.3F, 1);
        } else if (act == BLOW) {
            if (gone < 30 && gone % 6 == 2) playSound(WaxwoodLife.CHASE.get(), 0.3F, 1);
            if (gone == 44 || gone == 54) {
                playSound(WaxwoodLife.PUFF.get(), 0.5F, gone == 44 ? 1.3F : 1.1F);
                puff(level, ParticleTypes.SMOKE, position().add(Vec3.directionFromRotation(0, yBodyRot + 60).scale(0.45)).add(0, 0.35, 0), 2);
            }
            if (gone == 63) playSound(WaxwoodLife.PUFF.get(), 0.8F, 0.9F);
            if (gone == 66) goesOut(level);
        }
    }

    /** Only this: the state that a candle has for it. Nothing here can catch fire from it. */
    private void kindle(ServerLevel level) {
        if (candle == null) return;
        BlockState state = level.getBlockState(candle);
        if (!isOut(state)) return;
        level.setBlock(candle, state.setValue(BlockStateProperties.LIT, true), Block.UPDATE_ALL_IMMEDIATE);
        playSound(WaxwoodLife.LIGHT.get(), 0.8F, 1);
        level.sendParticles(ParticleTypes.SMALL_FLAME, candle.getX() + 0.5, candle.getY() + 0.6, candle.getZ() + 0.5, 6, 0.08, 0.08, 0.08, 0.01);
    }

    private void goesOut(ServerLevel level) {
        setLit(false);
        playSound(WaxwoodLife.OUT.get(), 0.8F, 1);
        puff(level, ParticleTypes.LARGE_SMOKE, position().add(Vec3.directionFromRotation(0, yBodyRot + 60).scale(0.5)).add(0, 0.4, 0), 3);
        if (candle == null) return;
        for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < 16 * 16 && !one.isSpectator()) Advances.grant(List.of(one), "own_tail");
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == SNIFF) acts().start(LIGHT);
        else if (act == LIGHT) acts().start(WARM);
        else if (act == WARM || act == OWN) acts().start(NOTICE);
        else if (act == NOTICE) acts().start(BLOW);
        else if (act == BLOW) acts().start(CONTENT);
        else candle = null;
    }

    // ------------------------------------------------------------------------- its tail
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (isLit() || acts().busy()) return;
        dark++;
        if (dark < DARK && (dark < SHORTLY || dark % 40 != 0 || !aLight(level))) return;
        setLit(true);
        playSound(WaxwoodLife.LIGHT.get(), 0.4F, 1.3F);
        puff(level, ParticleTypes.SMALL_FLAME, behind(0.3, 0.9), 2);
    }

    private boolean aLight(ServerLevel level) {
        for (BlockPos p : BlockPos.betweenClosed(blockPosition().offset(-2, 0, -2), blockPosition().offset(2, 1, 2))) {
            BlockState state = level.getBlockState(p);
            if (state.getLightEmission(level, p) >= 3 && !state.isCollisionShapeFullBlock(level, p)) return true;
        }
        return false;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("lit", isLit());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setLit(input.getBooleanOr("lit", true));
    }
}
