package dev.frostbound.realm;

import dev.frostbound.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

final class Igniter extends Item {
    Igniter(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos base = context.getClickedPos();
        if ((level.dimension() != Level.OVERWORLD && level.dimension() != RealmModule.REALM)
                || context.getClickedFace() != Direction.UP || !level.getBlockState(base).is(ModBlocks.AURORA_STAR_BLOCK.get()))
            return InteractionResult.PASS;
        PortalFrame frame = PortalFrame.find(level, base.above(), Direction.Axis.X, false);
        if (frame == null) frame = PortalFrame.find(level, base.above(), Direction.Axis.Z, false);
        if (frame == null) return InteractionResult.FAIL;
        if (level instanceof ServerLevel server) {
            ignite(server, frame);
            if (context.getPlayer() != null)
                context.getItemInHand().hurtAndBreak(1, context.getPlayer(), context.getHand().asEquipmentSlot());
        }
        return InteractionResult.SUCCESS;
    }

    static void ignite(ServerLevel level, PortalFrame frame) {
        frame.light(level);
        BlockPos center = frame.at(frame.width() / 2, frame.height() / 2);
        level.playSound(null, center, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 2, 0.75F);
        for (int i = 0; i < 40; i++) {
            double angle = i * Math.PI / 20;
            level.sendParticles(i % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.SNOWFLAKE,
                    center.getX() + .5, center.getY() + .5, center.getZ() + .5, 0,
                    Math.cos(angle), Math.sin(angle * 5), Math.sin(angle), .23);
        }
    }
}
