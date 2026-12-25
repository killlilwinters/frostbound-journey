package dev.frostbound.sweet;

import dev.frostbound.registry.ModEffects;
import dev.frostbound.registry.ModItems;
import dev.frostbound.registry.ModParticles;
import dev.frostbound.survival.WarmthManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

/** The liquids of the sweet lands. Four of them are warm and take the frost out of whoever wades in; each has a manner of its own besides. */
public class SweetLiquidBlock extends LiquidBlock {
    public enum Manner {
        /** Heats quickly, is slow to drown in, and thaws the ice it touches. */ CHOCOLATE(2.0F),
        /** Holds monsters fast. */ CARAMEL(1.2F),
        SYRUP(0.6F),
        /** Hot spring: heats at once. */ MINT(4.0F),
        /** Cold, and it prickles. Whatever is made of sugar goes to pieces in it as it does in water. */ LEMONADE(0);

        final float warmth;
        Manner(float warmth) { this.warmth = warmth; }

        FlowingFluid liquid() {
            return switch (this) {
                case CHOCOLATE -> SweetFluids.CHOCOLATE.get();
                case CARAMEL -> SweetFluids.CARAMEL.get();
                case SYRUP -> SweetFluids.SYRUP.get();
                case MINT -> SweetFluids.PEPPERMINT.get();
                case LEMONADE -> SweetFluids.LEMONADE.get();
            };
        }
    }

    private final Manner manner;

    /** Whether it is mostly water. */
    public boolean washes() { return manner == Manner.LEMONADE || manner == Manner.MINT || manner == Manner.CHOCOLATE; }

    public SweetLiquidBlock(FlowingFluid fluid, Manner manner, Properties properties) {
        super(fluid, properties);
        this.manner = manner;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean isPrecise) {
        super.entityInside(state, level, pos, entity, effects, isPrecise);
        if (this.manner == Manner.CARAMEL && entity instanceof Enemy) entity.makeStuckInBlock(state, new Vec3(0.35, 0.25, 0.35));
        if (!level.isClientSide() && entity.blockPosition().equals(pos)) warm(this.manner, level, entity);                         // once a tick, however many blocks it stands in
    }

    static void warm(Manner manner, Level level, Entity entity) {
        if (manner == Manner.LEMONADE || !(entity instanceof LivingEntity living)) return;
        living.removeEffect(ModEffects.CHILLED);
        living.setTicksFrozen(Math.max(0, living.getTicksFrozen() - 4));
        if (manner == Manner.MINT) living.removeEffect(ModEffects.FLASH_FREEZE);
        if (living instanceof Player player) {
            if (WarmthManager.get(player) < WarmthManager.MAX) WarmthManager.add(player, manner.warmth);
            // Chocolate is so rich that a breath lasts three times as long in it.
            if (manner == Manner.CHOCOLATE && player.isUnderWater() && level.getGameTime() % 3 != 0) player.setAirSupply(Math.min(player.getMaxAirSupply(), player.getAirSupply() + 1));
        }
        if (manner == Manner.CARAMEL && living instanceof Enemy) living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 2, false, true));
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (this.manner == Manner.CHOCOLATE && state.getFluidState().isSource() && !level.isClientSide()) {
            for (Direction side : Direction.values()) {
                BlockPos ice = pos.relative(side);
                if (level.getBlockState(ice).is(BlockTags.ICE) && level.getBlockState(ice).is(Blocks.ICE)) {
                    level.setBlockAndUpdate(ice, Blocks.WATER.defaultBlockState());
                    level.playSound(null, ice, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.3F, 1.6F);
                }
            }
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        super.animateTick(state, level, pos, random);
        steam(this.manner, level, pos, random);
    }

    /** An empty mug comes out of chocolate full of hot cocoa. */
    static InteractionResult dip(ItemStack mug, Level level, BlockPos pos, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            player.setItemInHand(hand, ItemUtils.createFilledResult(mug, player, new ItemStack(ModItems.HOT_COCOA_MUG.get())));
            level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 0.9F, 0.8F);
        }
        return InteractionResult.SUCCESS;
    }

    /** Where a fall comes down it steams, and golden drops jump out of the pool. */
    private static void spray(Level level, BlockPos pos, RandomSource random) {
        for (Direction d : Direction.Plane.HORIZONTAL) for (int far = 1; far <= 2; far++) {
            FluidState above = level.getFluidState(pos.relative(d, far).above());
            if (above.isEmpty() || !above.isFalling()) continue;
            for (int k = 0; k < 2; k++) level.addParticle(ModParticles.STEAM.get(), pos.getX() + random.nextDouble(), pos.getY() + 1 + random.nextDouble() * 0.6, pos.getZ() + random.nextDouble(), -d.getStepX() * 0.015, 0.05 + random.nextDouble() * 0.05, -d.getStepZ() * 0.015);
            level.addParticle(ModParticles.GOLDEN_SPARK.get(), pos.getX() + random.nextDouble(), pos.getY() + 1.05, pos.getZ() + random.nextDouble(), (random.nextDouble() - 0.5) * 0.06, 0.08 + random.nextDouble() * 0.06, (random.nextDouble() - 0.5) * 0.06);
            return;
        }
    }

    static void steam(Manner manner, Level level, BlockPos pos, RandomSource random) {
        if (manner == Manner.LEMONADE) {                                       // it does not steam, it fizzes
            if (random.nextInt(14) == 0 && level.getBlockState(pos.above()).isAir()) level.addParticle(new net.minecraft.core.particles.DustParticleOptions(0xFFE6EC, 0.45F), pos.getX() + random.nextDouble(), pos.getY() + 0.92, pos.getZ() + random.nextDouble(), 0, 0.01, 0);
            return;
        }
        if (random.nextInt(manner == Manner.SYRUP ? 24 : 9) == 0 && level.getBlockState(pos.above()).isAir()) {
            level.addParticle(ModParticles.STEAM.get(), pos.getX() + random.nextDouble(), pos.getY() + 0.95, pos.getZ() + random.nextDouble(), 0.0, 0.02 + random.nextDouble() * 0.03, 0.0);
        }
        if (manner == Manner.CARAMEL && random.nextInt(3) == 0 && level.getBlockState(pos.above()).isAir()) spray(level, pos, random);
    }
}
