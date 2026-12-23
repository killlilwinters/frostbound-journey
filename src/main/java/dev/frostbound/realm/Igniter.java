package dev.frostbound.realm;

import dev.frostbound.registry.ModBlocks;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The Solstice Spark: the one thing that lights the way to the realm above the clouds. */
public final class Igniter extends Item {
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
        if (level instanceof ServerLevel server) ignite(server, frame);
        return InteractionResult.SUCCESS;
    }

    // ------------------------------------------------------------------------- lying on the ground
    /** It neither burns nor fades nor falls out of the world. */
    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return false;
        if (!entity.isPermanentlyInvulnerable()) {
            entity.setPermanentlyInvulnerable(true);
            entity.setUnlimitedLifetime();
            entity.setGlowingTag(true);
        }
        if (entity.getY() < level.getMinY() + 2) {
            Player next = level.getNearestPlayer(entity.getX(), entity.getY(), entity.getZ(), -1, p -> p.isAlive() && !p.isSpectator() && p.getY() > level.getMinY());
            entity.setDeltaMovement(Vec3.ZERO);
            entity.setNoGravity(next == null);                                                              // it waits, hovering, until somebody comes
            if (next == null) entity.setPos(entity.getX(), level.getMinY() + 4, entity.getZ());
            else entity.setPos(next.getX(), next.getY() + 1, next.getZ());
        }
        if (entity.tickCount % 12 == 0) level.sendParticles(ParticleTypes.END_ROD, entity.getX(), entity.getY() + 0.4, entity.getZ(), 1, 0.15, 0.15, 0.15, 0.01);
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GOLD));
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
