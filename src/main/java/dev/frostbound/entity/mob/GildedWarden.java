package dev.frostbound.entity.mob;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** The Gilded Frost Warden: one of the old knights, set to watch a crypt and never relieved. Slower and tougher than those of the labyrinths. It calls nobody, and it never says a word. */
public class GildedWarden extends LabyrinthWarden {
    public GildedWarden(EntityType<? extends GildedWarden> type, Level level) {
        super(type, level);
        xpReward = 90;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return LabyrinthWarden.createAttributes().add(Attributes.MAX_HEALTH, 190.0).add(Attributes.MOVEMENT_SPEED, 0.255).add(Attributes.ATTACK_DAMAGE, 11.0);
    }

    @Override
    protected BossEvent.BossBarColor barColor() {
        return BossEvent.BossBarColor.YELLOW;
    }

    @Override
    protected double rallyRadius() {
        return 0;
    }

    @Override
    public int rally(LivingEntity target, double radius) {
        return 0;
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return tickCount % 3 == 0 ? super.getAmbientSound() : null;
    }
}
