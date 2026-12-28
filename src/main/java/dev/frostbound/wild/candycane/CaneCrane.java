package dev.frostbound.wild.candycane;

import dev.frostbound.citadel.Advances;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.wild.Act;
import dev.frostbound.wild.WildAnimal;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Its legs are candy canes, and so is its beak. It likes to stand on one leg on the frozen syrup, and every time it stands there a little too long. The foot freezes on; it pulls, three times, each time harder; it comes
 * off, and the crane sits down. Then it looks round whether anybody has seen that.
 */
public class CaneCrane extends WildAnimal {
    static final Act STAND = Act.still("misc.stand", 40), TUG = Act.still("misc.tug", 84), PLOP = Act.still("misc.plop", 20), LOOK = Act.still("misc.look", 64);
    private static final int REACH = 14, SHUFFLE = 7;
    /** Ticks of the tug at which it pulls: a little, with its wings, with everything it has. */
    private static final int PULL_1 = 8, PULL_2 = 30, PULL_3 = 54;

    private Vec3 spot = Vec3.ZERO;

    public CaneCrane(EntityType<? extends CaneCrane> type, Level level) { super(type, level); }

    static AttributeSupplier.Builder traits() {
        return createAnimalAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.STEP_HEIGHT, 1).add(Attributes.SAFE_FALL_DISTANCE, 12);
    }

    @Override protected Act[] repertoire() { return new Act[] {STAND, TUG, PLOP, LOOK}; }

    @Override public boolean isFood(ItemStack stack) { return stack.is(Items.SWEET_BERRIES) || stack.is(Items.GLOW_BERRIES); }

    /** There has to be syrup it can walk to. */
    @Override
    public boolean perform(ServerLevel level) {
        int tried = 0;
        for (BlockPos p : BlockPos.withinBoxByManhattanDistance(blockPosition(), REACH, 5, REACH)) {
            if (!level.getBlockState(p).is(ModBlocks.CHERRY_SYRUP_ICE) || !level.getBlockState(p.above()).isAir() || !level.getBlockState(p.above(2)).isAir()) continue;
            Vec3 middle = Vec3.atBottomCenterOf(p.above());
            if (goThen(middle, null, () -> begin(middle))) return true;
            if (++tried == 4) return false;                                                                        // looking for ways is work
        }
        return false;
    }

    private void begin(Vec3 middle) {
        spot = middle;
        acts().start(STAND);
    }

    /** The syrup its foot is frozen to. Once it has come off it does not need it any more. */
    @Override
    public boolean goesOn(ServerLevel level, Act act, int gone) {
        return super.goesOn(level, act, gone) && (act != STAND && act != TUG || level.getBlockState(BlockPos.containing(spot).below()).is(ModBlocks.CHERRY_SYRUP_ICE) && position().distanceToSqr(spot) < 1.5);
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == STAND && gone < SHUFFLE) {                                                                     // walking ends somewhere near the syrup: the last step onto it
            setDeltaMovement(0, getDeltaMovement().y, 0);                                                         // syrup is ice: it would slide on
            Vec3 off = spot.subtract(position()).multiply(1, 0, 1);
            if (off.lengthSqr() > 1.0E-4) move(MoverType.SELF, off.scale(1.0 / (SHUFFLE - gone)));
        }
        if (act == TUG) {
            if (gone == PULL_1 || gone == PULL_2 || gone == PULL_3) playSound(CandyCaneLife.TUG.get(), 0.7F, 0.9F + gone * 0.005F);
            if (gone == PULL_1 + 3 || gone == PULL_2 + 3 || gone > PULL_3 && gone % 6 == 0) drops(level, gone < PULL_2 ? 3 : 5);
        }
        if (act == PLOP && gone == 8) {                                                                           // and that was its tail
            SoundEvents.GLASS.fallSound().ifPresent(fall -> playSound(fall.value(), 0.8F, 0.8F));
            drops(level, 10);
        }
        if (act != PLOP || gone != 2) return;
        playSound(CandyCaneLife.PLOP.get(), 1.0F, 1.0F);
        drops(level, 14);
        for (ServerPlayer one : level.players()) if (one.distanceToSqr(this) < 16 * 16 && !one.isSpectator()) Advances.grant(List.of(one), "one_leg");
    }

    private void drops(ServerLevel level, int count) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ModBlocks.CHERRY_SYRUP_ICE.get().defaultBlockState()), getX(), getY() + 0.1, getZ(), count, 0.2, 0.05, 0.2, 0.05);
    }

    @Override
    public void onActEnd(ServerLevel level, Act act) {
        if (act == STAND) acts().start(TUG);
        else if (act == TUG) acts().start(PLOP);
        else if (act == PLOP) acts().start(LOOK);
    }
}
