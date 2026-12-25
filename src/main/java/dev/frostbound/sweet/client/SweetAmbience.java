package dev.frostbound.sweet.client;

import dev.frostbound.client.ClientFrostState;
import dev.frostbound.registry.ModParticles;
import dev.frostbound.registry.ModSounds;
import dev.frostbound.sweet.GlassPipeBlock;
import dev.frostbound.sweet.PipeContents;
import dev.frostbound.sweet.SweetBlocks;
import dev.frostbound.sweet.SweetFluids;
import dev.frostbound.tale.StrandBlock;
import dev.frostbound.worldgen.FrostboundBiomes;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * What can be heard in the sweet lands. Every sound comes from something that is really there: the pumps thrum in their copper, the pipes gurgle, a chain creaks where a lantern hangs. A voice
 * keeps the block it has found for as long as somebody is near, so that a pump beats time from one place.
 */
final class SweetAmbience {
    private static final class Voice {
        final ResourceKey<Biome> land;
        final Predicate<BlockState> source;
        final Supplier<SoundEvent> sound;
        final int beat, reach;
        final float chance, volume, low, high;
        BlockPos at;

        Voice(ResourceKey<Biome> land, Predicate<BlockState> source, Supplier<SoundEvent> sound, int beat, float chance, int reach, float volume, float low, float high) {
            this.land = land;
            this.source = source;
            this.sound = sound;
            this.beat = beat;
            this.chance = chance;
            this.reach = reach;
            this.volume = volume;
            this.low = low;
            this.high = high;
        }
    }

    private static final List<Voice> VOICES = List.of(
        new Voice(FrostboundBiomes.CHOCOLATE_RIVER_VALLEY, s -> s.getFluidState().is(SweetFluids.CHOCOLATE.get()), ModSounds.PIPE_GURGLE, 44, 0.7F, 12, 0.55F, 0.62F, 0.8F),
        new Voice(FrostboundBiomes.CHOCOLATE_RIVER_VALLEY, s -> s.is(Blocks.LANTERN), () -> SoundEvents.CHAIN.stepSound().orElseThrow().value(), 150, 0.4F, 12, 0.3F, 0.5F, 0.7F),
        new Voice(FrostboundBiomes.MARSHMALLOW_SNOWDRIFTS, s -> s.getFluidState().is(SweetFluids.CHOCOLATE.get()), ModSounds.PIPE_GURGLE, 60, 0.6F, 12, 0.45F, 0.5F, 0.68F),
        new Voice(FrostboundBiomes.MARSHMALLOW_SNOWDRIFTS, s -> s.is(Blocks.LANTERN), () -> SoundEvents.CHAIN.stepSound().orElseThrow().value(), 160, 0.4F, 12, 0.28F, 0.55F, 0.75F),
        new Voice(FrostboundBiomes.GLASS_PIPE_CARAMEL_GORGE, s -> s.is(SweetBlocks.COPPER_PIPE_JOINT), ModSounds.PIPE_THRUM, 48, 0.9F, 22, 1.7F, 0.94F, 1.0F),
        new Voice(FrostboundBiomes.GLASS_PIPE_CARAMEL_GORGE, s -> s.is(SweetBlocks.GLASS_FLUID_PIPE) && s.getValue(GlassPipeBlock.CONTENTS) != PipeContents.EMPTY, ModSounds.PIPE_GURGLE, 76, 0.6F, 12, 0.8F, 0.85F, 1.15F),
        new Voice(FrostboundBiomes.GLASS_PIPE_CARAMEL_GORGE, s -> s.is(SweetBlocks.STEAM_EXHAUST_VENT), ModSounds.STEAM_HISS, 130, 0.5F, 22, 1.4F, 0.6F, 0.85F),
        new Voice(FrostboundBiomes.GLASS_PIPE_CARAMEL_GORGE, s -> s.is(Blocks.RAIL), () -> SoundEvents.CHAIN.stepSound().orElseThrow().value(), 170, 0.35F, 14, 0.5F, 0.9F, 1.3F),
        new Voice(FrostboundBiomes.TOY_TRAIN_ALPINE_PASS, s -> s.is(SweetBlocks.TRESTLE_SPRUCE_BEAM), ModSounds.TRESTLE_CREAK, 110, 0.45F, 18, 0.9F, 0.75F, 1.05F),
        new Voice(FrostboundBiomes.TOY_TRAIN_ALPINE_PASS, s -> s.is(Blocks.LANTERN), () -> SoundEvents.CHAIN.stepSound().orElseThrow().value(), 140, 0.4F, 12, 0.3F, 0.5F, 0.72F),
        new Voice(FrostboundBiomes.TOY_TRAIN_ALPINE_PASS, s -> s.is(Blocks.RAIL) || s.is(Blocks.POWERED_RAIL), () -> SoundEvents.CHAIN.stepSound().orElseThrow().value(), 190, 0.3F, 14, 0.4F, 1.1F, 1.5F),
        new Voice(FrostboundBiomes.PRALINE_CARAMEL_BADLANDS, SweetAmbience::pours, ModSounds.PIPE_GURGLE, 30, 0.85F, 20, 1.3F, 0.42F, 0.56F),
        new Voice(FrostboundBiomes.PRALINE_CARAMEL_BADLANDS, s -> s.getFluidState().is(SweetFluids.CARAMEL.get()), ModSounds.PIPE_GURGLE, 70, 0.55F, 12, 0.45F, 0.5F, 0.66F),
        new Voice(FrostboundBiomes.PRALINE_CARAMEL_BADLANDS, SweetAmbience::pours, ModSounds.STEAM_HISS, 160, 0.4F, 18, 0.7F, 0.5F, 0.7F),
        new Voice(FrostboundBiomes.PRALINE_CARAMEL_BADLANDS, s -> s.is(Blocks.IRON_CHAIN), ModSounds.TRESTLE_CREAK, 90, 0.55F, 20, 0.8F, 1.0F, 1.35F),
        new Voice(FrostboundBiomes.PRALINE_CARAMEL_BADLANDS, s -> s.is(Blocks.LANTERN), () -> SoundEvents.CHAIN.stepSound().orElseThrow().value(), 150, 0.4F, 12, 0.3F, 0.5F, 0.72F),
        new Voice(FrostboundBiomes.PEPPERMINT_GEYSER_SPRINGS, s -> s.is(SweetBlocks.GEYSER_VENT_BLOCK), () -> SoundEvents.CAMPFIRE_CRACKLE, 34, 0.7F, 22, 1.5F, 0.3F, 0.42F),
        new Voice(FrostboundBiomes.PEPPERMINT_GEYSER_SPRINGS, s -> s.getFluidState().is(SweetFluids.PEPPERMINT.get()), ModSounds.PIPE_GURGLE, 36, 0.7F, 12, 0.5F, 0.9F, 1.3F),
        new Voice(FrostboundBiomes.PEPPERMINT_GEYSER_SPRINGS, s -> s.getFluidState().is(SweetFluids.PEPPERMINT.get()), ModSounds.STEAM_HISS, 120, 0.4F, 14, 0.4F, 0.8F, 1.1F),
        new Voice(FrostboundBiomes.PEPPERMINT_GEYSER_SPRINGS, s -> SweetBlocks.ROCK_CANDY.values().stream().anyMatch(s::is), () -> SoundEvents.AMETHYST_BLOCK_CHIME, 85, 0.5F, 16, 0.6F, 1.1F, 1.7F),
        new Voice(FrostboundBiomes.PEPPERMINT_GEYSER_SPRINGS, s -> s.is(Blocks.LANTERN), () -> SoundEvents.CHAIN.stepSound().orElseThrow().value(), 150, 0.4F, 12, 0.3F, 0.5F, 0.72F),
        new Voice(FrostboundBiomes.COTTON_CANDY_ORCHARD, s -> s.getFluidState().is(SweetFluids.LEMONADE.get()), ModSounds.PIPE_GURGLE, 40, 0.7F, 12, 0.45F, 1.0F, 1.35F),
        new Voice(FrostboundBiomes.COTTON_CANDY_ORCHARD, s -> s.getBlock() instanceof StrandBlock, () -> SoundEvents.WOOL.stepSound().orElseThrow().value(), 52, 0.5F, 12, 0.30F, 0.5F, 0.75F),
        new Voice(FrostboundBiomes.COTTON_CANDY_ORCHARD, s -> s.is(Blocks.COPPER_GRATE.waxed().unaffected()), ModSounds.TRESTLE_CREAK, 95, 0.6F, 24, 0.9F, 0.45F, 0.6F),
        new Voice(FrostboundBiomes.COTTON_CANDY_ORCHARD, s -> s.is(Blocks.LANTERN), () -> SoundEvents.CHAIN.stepSound().orElseThrow().value(), 150, 0.4F, 12, 0.3F, 0.5F, 0.72F),
        new Voice(FrostboundBiomes.HEAVEN_TOUCHED_SOLSTICE_GLADE, s -> s.is(SweetBlocks.CELESTIAL_LIGHT_BEAM), () -> SoundEvents.BEACON_AMBIENT, 80, 1.0F, 24, 0.5F, 1.5F, 1.6F),
        new Voice(FrostboundBiomes.HEAVEN_TOUCHED_SOLSTICE_GLADE, s -> s.is(SweetBlocks.STAR_BLOSSOM_LEAVES), () -> SoundEvents.AMETHYST_BLOCK_CHIME, 70, 0.55F, 18, 0.6F, 1.3F, 2.0F),
        new Voice(FrostboundBiomes.HEAVEN_TOUCHED_SOLSTICE_GLADE, s -> s.is(SweetBlocks.GOLDEN_RIBBON_BLOCK), ModSounds.SLEIGH_BELL, 210, 0.4F, 20, 0.35F, 1.2F, 1.5F),
        new Voice(FrostboundBiomes.HEAVEN_TOUCHED_SOLSTICE_GLADE, s -> s.is(Blocks.LANTERN), () -> SoundEvents.CHAIN.stepSound().orElseThrow().value(), 150, 0.4F, 12, 0.3F, 0.5F, 0.72F),
        new Voice(FrostboundBiomes.SPUN_SUGAR_CLOUD_REEFS, s -> s.is(SweetBlocks.HANGING_STAR_BELL), () -> SoundEvents.AMETHYST_BLOCK_CHIME, 64, 0.6F, 28, 0.9F, 1.4F, 2.0F),
        new Voice(FrostboundBiomes.SPUN_SUGAR_CLOUD_REEFS, s -> s.is(SweetBlocks.HANGING_STAR_BELL), ModSounds.NOTE_CHIME, 230, 0.4F, 28, 0.5F, 1.2F, 1.8F),
        new Voice(FrostboundBiomes.SPUN_SUGAR_CLOUD_REEFS, s -> s.is(SweetBlocks.GLASS_FLUID_PIPE) && s.getValue(GlassPipeBlock.CONTENTS) != PipeContents.EMPTY, ModSounds.PIPE_GURGLE, 70, 0.6F, 16, 0.6F, 1.0F, 1.35F),
        new Voice(FrostboundBiomes.SPUN_SUGAR_CLOUD_REEFS, s -> s.is(SweetBlocks.COPPER_PIPE_JOINT), ModSounds.PIPE_THRUM, 60, 0.7F, 20, 0.7F, 1.05F, 1.15F),
        new Voice(FrostboundBiomes.SPUN_SUGAR_CLOUD_REEFS, s -> s.is(SweetBlocks.TRESTLE_SPRUCE_BEAM), ModSounds.TRESTLE_CREAK, 120, 0.45F, 18, 0.7F, 0.8F, 1.1F),
        new Voice(FrostboundBiomes.SPUN_SUGAR_CLOUD_REEFS, BlockState::isAir, ModSounds.BLIZZARD_GUST, 210, 0.6F, 14, 0.10F, 1.3F, 1.6F));

    private SweetAmbience() {}

    /** Caramel on its way down. */
    private static boolean pours(BlockState s) {
        FluidState f = s.getFluidState();
        return f.is(SweetFluids.CARAMEL.get()) && f.isFalling();
    }

    static void tick(ClientTickEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        ClientLevel level = game.level;
        if (level == null || game.player == null || game.isPaused()) return;
        RandomSource random = level.getRandom();
        long time = level.getGameTime();
        if (ClientFrostState.state().liberated()) mist(level, BlockPos.containing(game.player.getEyePosition()), random);
        for (Voice v : VOICES) {
            int beat = ClientFrostState.state().liberated() ? v.beat * 2 / 3 : v.beat;                 // everything runs faster once the heavens are open again
            if (time % beat != 0 || random.nextFloat() > v.chance || !level.getBiome(game.player.blockPosition()).is(v.land)) continue;
            Vec3 ear = game.player.getEyePosition();
            if (v.at == null || !v.at.closerToCenterThan(ear, v.reach * 1.4) || !v.source.test(level.getBlockState(v.at)) || random.nextInt(12) == 0) v.at = find(level, v, BlockPos.containing(ear), random);
            if (v.at != null) level.playLocalSound(v.at, v.sound.get(), SoundSource.AMBIENT, v.volume, Mth.lerp(random.nextFloat(), v.low, v.high), false);
        }
    }

    /** Free of the winter, the chocolate river steams richly, and a golden mist climbs from it and drifts over the valley. */
    private static void mist(ClientLevel level, BlockPos round, RandomSource random) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int t = 0; t < 26; t++) {
            p.set(round.getX() + Mth.nextInt(random, -30, 30), 62, round.getZ() + Mth.nextInt(random, -30, 30));
            if (!level.getFluidState(p).is(SweetFluids.CHOCOLATE.get()) || !level.getBlockState(p.above()).isAir() || !level.getBiome(p).is(FrostboundBiomes.CHOCOLATE_RIVER_VALLEY)) continue;
            double x = p.getX() + random.nextDouble(), z = p.getZ() + random.nextDouble(), wind = level.getGameTime() * 0.0006;
            if (random.nextInt(3) == 0) level.addParticle(ModParticles.STEAM.get(), x, 63, z, Math.cos(wind) * 0.012, 0.035 + random.nextDouble() * 0.03, Math.sin(wind) * 0.012);
            else level.addAlwaysVisibleParticle(ModParticles.HEAVEN_DUST.get(), x, 63 + random.nextDouble() * 3, z, Math.cos(wind) * 0.03, 0.012 + random.nextDouble() * 0.03, Math.sin(wind) * 0.03);
        }
    }

    private static BlockPos find(ClientLevel level, Voice v, BlockPos round, RandomSource random) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int t = 0; t < 260; t++) {
            p.set(round.getX() + Mth.nextInt(random, -v.reach, v.reach), round.getY() + Mth.nextInt(random, -v.reach / 2, v.reach * 2 / 3), round.getZ() + Mth.nextInt(random, -v.reach, v.reach));
            if (v.source.test(level.getBlockState(p))) return p.immutable();
        }
        return null;
    }
}
