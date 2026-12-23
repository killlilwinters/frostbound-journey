package dev.frostbound.survival;

import dev.frostbound.Frostbound;
import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.gear.WinterGear;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.registry.ModSounds;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.registries.DeferredRegister;

/** What the winter does to the players, and what they can do about it. */
public final class SurvivalTests {
    private SurvivalTests() {}

    public static void init(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("snow_steps", () -> SurvivalTests::snowSteps);
        tests.register("staying_warm", () -> SurvivalTests::stayingWarm);
        tests.register("brewing", () -> SurvivalTests::brewing);
        tests.register("records", () -> SurvivalTests::records);
        tests.register("lollipops", () -> SurvivalTests::lollipops);
        tests.register(bus);
    }

    private static void snowSteps(GameTestHelper t) {
        for (int x = 0; x < 3; x++) t.setBlock(new BlockPos(x, 1, 0), Blocks.STONE);
        t.setBlock(new BlockPos(0, 2, 0), Blocks.SNOW);
        t.setBlock(new BlockPos(1, 2, 0), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 5));
        t.setBlock(new BlockPos(2, 2, 0), Blocks.SNOW_BLOCK);
        String vanilla = "minecraft:block.snow.step", ours = ModSounds.DEEP_SNOW_STEP.getId().toString();
        t.assertTrue(step(t, 0.5, 2.0, "block.snow.step").equals(vanilla), "A dusting crunches");
        t.assertTrue(step(t, 1.5, 2.5, "block.snow.step").equals(ours), "Five layers do not crunch");
        t.assertTrue(step(t, 2.5, 3.0, "block.snow.step").equals(ours), "A block of snow does not crunch");
        t.assertTrue(step(t, 2.5, 3.0, "block.snow.fall").equals(ours), "Nor does it when somebody lands on it");
        t.assertTrue(step(t, 2.5, 3.0, "block.stone.step").equals("minecraft:block.stone.step"), "A stone step turned into snow");
        t.succeed();
    }

    private static void stayingWarm(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos here = t.absolutePos(new BlockPos(1, 2, 1));
        FillBiomeCommand.fill(level, here.offset(-6, -6, -6), here.offset(6, 6, 6), level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.SNOWY_PLAINS));
        t.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
        ServerPlayer player = CitadelTests.fighter(t, Vec3.atBottomCenterOf(here));
        try {
            float bare = WarmthManager.perSecondDelta(player);
            t.assertTrue(bare < 0.0F, "The snow does not cool a player down: " + bare);
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(WinterGear.FUR_LINED_PARKA.get()));
            float parka = WarmthManager.perSecondDelta(player);
            t.assertTrue(parka > bare, "A parka does not help: " + parka);
            player.getInventory().add(new ItemStack(WinterGear.WINTER_CHARM.get()));
            t.assertTrue(WarmthManager.perSecondDelta(player) > parka, "The charm does not help");
            player.addEffect(new MobEffectInstance(ModEffects.FROST_RESISTANCE, 200));
            t.assertTrue(WarmthManager.perSecondDelta(player) >= 0.5F, "Frost Resistance does not thaw its drinker");
            player.removeEffect(ModEffects.FROST_RESISTANCE);
            t.setBlock(new BlockPos(2, 2, 1), Blocks.CAMPFIRE);
            t.assertTrue(WarmthManager.perSecondDelta(player) > 1.0F, "A campfire does not warm");
        } finally {
            CitadelTests.leave(player);
        }
        t.succeed();
    }

    private static void brewing(GameTestHelper t) {
        BlockPos stand = new BlockPos(1, 1, 1);
        t.setBlock(stand, Blocks.BREWING_STAND);
        BrewingStandBlockEntity brewer = t.getBlockEntity(stand, BrewingStandBlockEntity.class);
        brewer.setItem(0, PotionContents.createItemStack(Items.POTION, Potions.AWKWARD));
        brewer.setItem(1, PotionContents.createItemStack(Items.SPLASH_POTION, Potions.AWKWARD));
        brewer.setItem(3, new ItemStack(BuiltInRegistries.ITEM.getValue(Frostbound.id("crystal_berries"))));
        brewer.setItem(4, new ItemStack(Items.BLAZE_POWDER));
        t.succeedWhen(() -> {
            for (int slot = 0; slot < 2; slot++) {
                PotionContents brewed = brewer.getItem(slot).get(DataComponents.POTION_CONTENTS);
                t.assertTrue(brewed != null && brewed.potion().filter(p -> p.is(Frostbound.id("frost_resistance"))).isPresent(), "No Frost Resistance in bottle " + slot);
            }
        });
    }

    private static void lollipops(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos ground = t.absolutePos(new BlockPos(1, 1, 1)), stem = ground.above();
        t.setBlock(new BlockPos(1, 1, 1), Blocks.SNOW_BLOCK);
        ServerPlayer player = CitadelTests.fighter(t, Vec3.atBottomCenterOf(stem).add(1.5, 0.0, 0.0));
        try {
            player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
            player.getFoodData().setFoodLevel(6);
            player.getFoodData().setSaturation(0.0F);
            ItemStack candy = new ItemStack(ModBlocks.SMALL_LOLLIPOPS.getFirst().get(), 3);
            player.setItemInHand(InteractionHand.MAIN_HAND, candy);
            BlockHitResult onGround = new BlockHitResult(Vec3.atCenterOf(ground).add(0.0, 0.5, 0.0), Direction.UP, ground, false);
            t.assertFalse(player.gameMode.useItemOn(player, level, candy, InteractionHand.MAIN_HAND, onGround).consumesAction(), "A plain click plants the snack");
            player.gameMode.useItem(player, level, candy, InteractionHand.MAIN_HAND);
            t.assertTrue(player.isUsingItem(), "It cannot be eaten");
            candy.finishUsingItem(level, player);
            player.stopUsingItem();
            t.assertTrue(player.getFoodData().getFoodLevel() == 10 && player.getFoodData().getSaturationLevel() < 1.0F,
                "A lollipop fills " + player.getFoodData().getFoodLevel() + " and lasts " + player.getFoodData().getSaturationLevel());
            player.setShiftKeyDown(true);
            player.gameMode.useItemOn(player, level, candy, InteractionHand.MAIN_HAND, onGround);
            t.assertTrue(level.getBlockState(stem).is(ModBlocks.SMALL_LOLLIPOPS.getFirst().get()) && candy.getCount() == 1, "Sneaking does not plant it");
            player.setShiftKeyDown(false);
            ItemStack dust = new ItemStack(Items.GLOWSTONE_DUST, 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, dust);
            player.gameMode.useItemOn(player, level, dust, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(stem), Direction.EAST, stem, false));
            t.assertTrue(level.getBlockState(stem).getLightEmission() == 9 && dust.getCount() == 1, "Glowstone dust does not light it");
            level.destroyBlock(stem, true, player);
            t.assertItemEntityCountIs(ModBlocks.SMALL_LOLLIPOPS.getFirst().get().asItem(), new BlockPos(1, 2, 1), 2.0, 1);
        } finally {
            CitadelTests.leave(player);
        }
        t.succeed();
    }

    private static void records(GameTestHelper t) {
        String[] songs = {"midnight_aurora", "peppermint_waltz", "clockwork_toybox"};
        for (int i = 0; i < songs.length; i++) {
            BlockPos at = new BlockPos(i, 1, 0);
            t.setBlock(at, Blocks.JUKEBOX);
            JukeboxBlockEntity jukebox = t.getBlockEntity(at, JukeboxBlockEntity.class);
            jukebox.setTheItem(new ItemStack(BuiltInRegistries.ITEM.getValue(Frostbound.id("music_disc_" + songs[i]))));
            t.assertTrue(jukebox.getSongPlayer().isPlaying(), songs[i] + " does not play");
            t.assertTrue(jukebox.getSongPlayer().getSong().lengthInSeconds() > 100.0F, songs[i] + " has not been given its length");
            t.assertTrue(jukebox.getComparatorOutput() > 0, songs[i] + " gives no signal");
        }
        t.succeed();
    }

    private static String step(GameTestHelper t, double x, double y, String name) {
        SoundEvent sound = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.withDefaultNamespace(name));
        Vec3 at = t.absoluteVec(new Vec3(x, y, 0.5));
        return EventHooks.onPlaySoundAtPosition(t.getLevel(), at.x, at.y, at.z, BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), SoundSource.PLAYERS, 0.15F, 1.0F)
            .getSound().value().location().toString();
    }
}
