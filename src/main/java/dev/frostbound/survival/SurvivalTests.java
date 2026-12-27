package dev.frostbound.survival;

import dev.frostbound.Frostbound;
import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.gear.WinterGear;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.registry.ModSounds;
import dev.frostbound.skill.Skills;
import dev.frostbound.skill.WinterSkill;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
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
        tests.register("skills_against_the_cold", () -> SurvivalTests::hardened);
        tests.register("brewing", () -> SurvivalTests::brewing);
        tests.register("records", () -> SurvivalTests::records);
        tests.register("lollipops", () -> SurvivalTests::lollipops);
        tests.register("string_lights", () -> SurvivalTests::stringLights);
        tests.register("solid_blocks", () -> SurvivalTests::solidBlocks);
        tests.register("sight_in_a_blizzard", () -> SurvivalTests::sightInABlizzard);
        tests.register(bus);
    }

    /** In the thick of a storm one sees what is close and nothing far away, whoever has changed the fog before us. */
    private static void sightInABlizzard(GameTestHelper t) {
        float edge = 192.0F;
        float[][] skies = {{0.0F, 1024.0F}, {-160.0F, 768.0F}, {4.206942E14F, 4.206942E19F}, {Float.MAX_VALUE, Float.MAX_VALUE}};       // clear, rain, Distant Horizons, anything worse
        for (float[] sky : skies) {
            String name = " under a sky of " + sky[0] + ".." + sky[1];
            StormFog full = StormFog.of(1.0F, sky[0], sky[1], 32.0F, edge);
            t.assertTrue(full.over(5.0F) == 0.0F, "A blizzard hides what is right in front of you" + name);
            t.assertTrue(full.over(20.0F) > 0.3F && full.over(20.0F) < 0.7F, "Twenty blocks away is not half gone" + name);
            t.assertTrue(full.over(33.0F) == 1.0F, "One sees through a blizzard" + name);
            float before = -1.0F;
            for (int i = 0; i <= 100; i++) {
                StormFog fog = StormFog.of(i / 100.0F, sky[0], sky[1], 32.0F, edge);
                t.assertTrue(Float.isFinite(fog.start()) && fog.end() > fog.start(), "Broken fog at strength " + i + name);
                t.assertTrue(fog.over(edge) >= before - 0.001F, "The storm gets thinner while it grows, at strength " + i + name);
                before = fog.over(edge);
            }
            t.assertTrue(before == 1.0F, "The far hills shine through" + name);
        }
        t.succeed();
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

    private static void hardened(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos here = t.absolutePos(new BlockPos(1, 2, 1));
        FillBiomeCommand.fill(level, here.offset(-6, -6, -6), here.offset(6, 6, 6), level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.SNOWY_PLAINS));
        t.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
        ServerPlayer player = CitadelTests.fighter(t, Vec3.atBottomCenterOf(here));
        try {
            float bare = WarmthManager.perSecondDelta(player);
            Skills.set(player, WinterSkill.THICK_SKIN, 5);
            float thick = WarmthManager.perSecondDelta(player);
            t.assertTrue(bare < 0.0F && Math.abs(thick / bare - 0.6F) < 0.01F, "Of a cold of " + bare + " a thick skin leaves " + thick);
            var cow = t.spawn(EntityTypes.COW, new BlockPos(2, 2, 1));
            t.assertTrue(WarmthManager.perSecondDelta(player) == thick, "A cow warms somebody who does not know how to huddle");
            Skills.set(player, WinterSkill.HUDDLE, 1);
            float huddled = WarmthManager.perSecondDelta(player);
            t.assertTrue(Math.abs(huddled / thick - 0.9F) < 0.01F, "Beside a cow " + thick + " becomes " + huddled);
            cow.discard();
            // a friend who has never heard of it is warmed as well, and stops being warmed when the one who knows it leaves
            ServerPlayer friend = CitadelTests.fighter(t, Vec3.atBottomCenterOf(here).add(0.8, 0, 0));
            try {
                float together = WarmthManager.perSecondDelta(friend);
                t.assertTrue(Math.abs(WarmthManager.perSecondDelta(player) / thick - 0.9F) < 0.01F, "A friend does not count");
                Skills.set(player, WinterSkill.HUDDLE, 0);
                float apart = WarmthManager.perSecondDelta(friend);
                t.assertTrue(Math.abs(together / apart - 0.9F) < 0.01F, "A friend feels " + together + " with the skill beside them and " + apart + " without");
            } finally {
                CitadelTests.leave(friend);
            }

            Skills.set(player, WinterSkill.LONG_EMBER, 1);
            t.assertTrue(WarmthManager.perSecondDelta(player) < 0.0F, "There is an ember without a fire");
            t.setBlock(new BlockPos(2, 2, 1), Blocks.CAMPFIRE);
            float fire = WarmthManager.perSecondDelta(player);
            Skills.set(player, WinterSkill.WARM_BLOOD, 3);
            t.assertTrue(fire > 1.0F && Math.abs(WarmthManager.perSecondDelta(player) / fire - 1.6F) < 0.01F, "Warm blood makes " + fire + " into " + WarmthManager.perSecondDelta(player));
            t.setBlock(new BlockPos(2, 2, 1), Blocks.AIR);
            t.assertTrue(WarmthManager.perSecondDelta(player) == 0.0F, "The ember goes out with the fire");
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

    /** Snow, trees, teleports and suffocation go by a tag, not by a block's shape. Ours have to be in it (tools/assets/tags/solid.json). */
    private static void solidBlocks(GameTestHelper t) {
        List<String> missing = new ArrayList<>(), wrong = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);
            if (!id.getNamespace().equals(Frostbound.MODID)) continue;
            boolean solid = block.defaultBlockState().isSolid(), listed = block.defaultBlockState().is(BlockTags.BLOCKS_MOTION);
            if (solid && !listed) missing.add(id.getPath());
            if (!solid && listed) wrong.add(id.getPath());
        }
        t.assertTrue(missing.isEmpty() && wrong.isEmpty(), "Not in #minecraft:blocks_motion: " + missing + ", wrongly in it: " + wrong);
        t.succeed();
    }

    private static void stringLights(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos eave = t.absolutePos(new BlockPos(1, 4, 1)), under = eave.below();
        t.setBlock(new BlockPos(1, 4, 1), Blocks.SPRUCE_PLANKS);
        ServerPlayer player = CitadelTests.fighter(t, Vec3.atBottomCenterOf(under.below(2)).add(0.0, 0.0, -2.0));
        try {
            player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
            player.setYRot(0.0F);                               // looks south, so the string belongs on the north edge
            ItemStack lights = new ItemStack(ModBlocks.STRING_LIGHTS.get(), 3);
            player.setItemInHand(InteractionHand.MAIN_HAND, lights);
            BlockHitResult underside = new BlockHitResult(Vec3.atCenterOf(eave).add(0.0, -0.5, 0.0), Direction.DOWN, eave, false);
            player.gameMode.useItemOn(player, level, lights, InteractionHand.MAIN_HAND, underside);
            BlockState one = level.getBlockState(under);
            t.assertTrue(one.is(ModBlocks.STRING_LIGHTS.get()) && one.getValue(PipeBlock.NORTH) && !one.getValue(PipeBlock.SOUTH), "The first string hangs like " + one);
            player.setYRot(90.0F);
            player.gameMode.useItemOn(player, level, lights, InteractionHand.MAIN_HAND, underside);
            BlockState two = level.getBlockState(under);
            t.assertTrue(two.getValue(PipeBlock.NORTH) && two.getValue(PipeBlock.EAST) && lights.getCount() == 1, "The second one makes it " + two);
            t.assertTrue(two.rotate(Rotation.CLOCKWISE_90).getValue(PipeBlock.SOUTH), "A turned house leaves its lights behind");
            // a wall for one of them: when the eave goes, the other falls down and is not lost
            t.setBlock(new BlockPos(2, 3, 1), Blocks.SPRUCE_PLANKS);
            level.destroyBlock(eave, false);
            t.assertTrue(level.getBlockState(under).is(ModBlocks.STRING_LIGHTS.get()) && !level.getBlockState(under).getValue(PipeBlock.NORTH), "The one on the wall is " + level.getBlockState(under));
            t.assertItemEntityCountIs(ModBlocks.STRING_LIGHTS.get().asItem(), new BlockPos(1, 3, 1), 2.5, 1);
            t.setBlock(new BlockPos(2, 3, 1), Blocks.AIR);
            t.assertTrue(level.getBlockState(under).isAir(), "Nothing holds them, and still they hang");
            t.assertItemEntityCountIs(ModBlocks.STRING_LIGHTS.get().asItem(), new BlockPos(1, 3, 1), 2.5, 2);
        } finally {
            CitadelTests.leave(player);
        }
        t.succeed();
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
            t.assertTrue(player.getFoodData().getFoodLevel() == 7 && player.getFoodData().getSaturationLevel() < 1.0F,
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
            // A picked candy cane is a snack as well, and it can be planted again
            t.setBlock(new BlockPos(1, 2, 1), ModBlocks.CANDY_CANE_SPROUT.get());
            level.destroyBlock(stem, true, player);
            t.assertItemEntityCountIs(ModBlocks.CANDY_CANE_SPROUT.asItem(), new BlockPos(1, 2, 1), 2.0, 1);
            ItemStack cane = new ItemStack(ModBlocks.CANDY_CANE_SPROUT.get(), 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, cane);
            t.assertFalse(player.gameMode.useItemOn(player, level, cane, InteractionHand.MAIN_HAND, onGround).consumesAction(), "A plain click plants the candy cane");
            player.gameMode.useItem(player, level, cane, InteractionHand.MAIN_HAND);
            t.assertTrue(player.isUsingItem(), "A candy cane cannot be eaten");
            int hungry = player.getFoodData().getFoodLevel();
            cane.finishUsingItem(level, player);
            player.stopUsingItem();
            t.assertTrue(player.getFoodData().getFoodLevel() == hungry + 1 && cane.getCount() == 1, "A candy cane fills " + (player.getFoodData().getFoodLevel() - hungry));
            player.setShiftKeyDown(true);
            player.gameMode.useItemOn(player, level, cane, InteractionHand.MAIN_HAND, onGround);
            t.assertTrue(level.getBlockState(stem).is(ModBlocks.CANDY_CANE_SPROUT.get()), "Sneaking does not plant the candy cane");
            player.setShiftKeyDown(false);
            level.destroyBlock(stem, false, player);
            // A giant one shatters into a bite or two; silk touch keeps the block whole, and that makes nine.
            ItemStack silk = new ItemStack(Items.IRON_PICKAXE);
            silk.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
            for (int i = 0; i < ModBlocks.LOLLIPOP_SWIRLS.size(); i++) {
                Block swirl = ModBlocks.LOLLIPOP_SWIRLS.get(i).get(), small = ModBlocks.SMALL_LOLLIPOPS.get(i).get();
                var bites = Block.getDrops(swirl.defaultBlockState(), level, stem, null, player, new ItemStack(Items.IRON_PICKAXE));
                t.assertTrue(bites.size() == 1 && bites.getFirst().is(small.asItem()) && bites.getFirst().getCount() <= 2, "Broken it gives " + bites);
                var whole = Block.getDrops(swirl.defaultBlockState(), level, stem, null, player, silk);
                t.assertTrue(whole.size() == 1 && whole.getFirst().is(swirl.asItem()), "Silk touch gives " + whole);
                CraftingInput grid = CraftingInput.of(1, 1, whole);
                ItemStack made = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, grid, level).map(r -> r.value().assemble(grid)).orElse(ItemStack.EMPTY);
                t.assertTrue(made.is(small.asItem()) && made.getCount() == 9, "It crafts into " + made);
            }
        } finally {
            CitadelTests.leave(player);
        }
        t.succeed();
    }

    /** Seconds in the recording itself: where the last page of the ogg file says it ends, over its sample rate. */
    private static float recorded(String song) {
        try (var in = SurvivalTests.class.getResourceAsStream("/assets/frostbound/sounds/records/" + song + ".ogg")) {
            var data = java.nio.ByteBuffer.wrap(in.readAllBytes()).order(java.nio.ByteOrder.LITTLE_ENDIAN);
            int last = data.capacity() - 27;
            while (data.getInt(last) != 0x5367674F) last--;                                              // "OggS"
            return data.getLong(last + 6) / (float) data.getInt(40);                                       // the rate stands at the same place in every Vorbis header
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static void records(GameTestHelper t) {
        String[] songs = dev.frostbound.party.PartyModule.SONGS.toArray(String[]::new);
        for (int i = 0; i < songs.length; i++) {
            BlockPos at = new BlockPos(i, 1, 0);
            t.setBlock(at, Blocks.JUKEBOX);
            JukeboxBlockEntity jukebox = t.getBlockEntity(at, JukeboxBlockEntity.class);
            jukebox.setTheItem(new ItemStack(BuiltInRegistries.ITEM.getValue(Frostbound.id("music_disc_" + songs[i]))));
            t.assertTrue(jukebox.getSongPlayer().isPlaying(), songs[i] + " does not play");
            float told = jukebox.getSongPlayer().getSong().lengthInSeconds(), real = recorded(songs[i]);
            t.assertTrue(told >= real && told < real + 1.01F, songs[i] + " is said to last " + told + " s, but the recording lasts " + real);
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
