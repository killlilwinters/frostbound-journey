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
import net.minecraft.world.entity.EntityType;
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
    static final Act STAND = Act.still("misc.stand", 40), TUG = Act.still("misc.tug", 60), PLOP = Act.still("misc.plop", 20), LOOK = Act.still("misc.look", 50);
    private static final int REACH = 14;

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
            if (goThen(Vec3.atBottomCenterOf(p.above()), null, () -> acts().start(STAND))) return true;
            if (++tried == 4) return false;                                                                        // looking for ways is work
        }
        return false;
    }

    @Override
    public void onAct(ServerLevel level, Act act, int gone) {
        if (act == TUG && (gone == 8 || gone == 24 || gone == 40)) {
            playSound(CandyCaneLife.TUG.get(), 0.7F, 0.9F + gone * 0.006F);
            drops(level, 3);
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
