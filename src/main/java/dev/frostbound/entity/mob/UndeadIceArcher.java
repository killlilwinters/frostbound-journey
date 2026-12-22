package dev.frostbound.entity.mob;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/** Crypt skeleton: the labyrinth's ranged guard. Slower to shoot than the Ice Archer, but harder to put down. */
public class UndeadIceArcher extends LegionArcher {
    public UndeadIceArcher(EntityType<? extends UndeadIceArcher> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 24.0)
            .add(Attributes.MOVEMENT_SPEED, 0.23)
            .add(Attributes.ARMOR, 7.0)
            .add(Attributes.FOLLOW_RANGE, 22.0);
    }

    @Override
    protected int shotInterval() {
        return 46;
    }

    @Override
    protected double rallyRadius() {
        return 9.0;
    }
}
