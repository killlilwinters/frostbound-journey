package dev.frostbound.skill;

import dev.frostbound.Frostbound;
import dev.frostbound.citadel.Advances;
import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.entity.ModEntities;
import dev.frostbound.gift.GiftTier;
import dev.frostbound.gift.LuckyGifts;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.registry.ModItems;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Learning, paying, dying and what the skills are worth. Those against the cold are in {@code SurvivalTests}. */
final class SkillTests {
    static void init(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, Frostbound.MODID);
        tests.register("winter_skills", () -> SkillTests::learning);
        tests.register("skills_in_a_fight", () -> SkillTests::fighting);
        tests.register("skills_at_work", () -> SkillTests::working);
        SkillPathTests.register(tests);
        tests.register(bus);
    }

    static ServerPlayer pupil(GameTestHelper t) {
        t.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
        ServerPlayer player = CitadelTests.fighter(t, Vec3.atBottomCenterOf(t.absolutePos(new BlockPos(1, 2, 1))));
        player.removeAllEffects();
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());      // until then nothing can hurt them
        return player;
    }

    private static void learning(GameTestHelper t) {
        ServerPlayer player = pupil(t);
        try {
            player.setExperienceLevels(2);
            t.assertFalse(Skills.learn(player, WinterSkill.THICK_SKIN), "Two levels are enough for a skill that costs three");
            player.setExperienceLevels(3);
            t.assertTrue(Skills.learn(player, WinterSkill.THICK_SKIN) && Skills.rank(player, WinterSkill.THICK_SKIN) == 1 && player.experienceLevel == 0, "Three levels are not taken for the first rank: " + player.experienceLevel);
            t.assertTrue(Advances.has(player, "first_skill"), "Nobody has noted the first skill down");
            player.setExperienceLevels(100);
            t.assertFalse(Skills.learn(player, WinterSkill.WARM_BLOOD), "The second skill opens too early");
            t.assertTrue(Skills.learn(player, WinterSkill.THICK_SKIN) && Skills.learn(player, WinterSkill.WARM_BLOOD) && Skills.learn(player, WinterSkill.LONG_EMBER), "The two lanes do not open");
            t.assertTrue(player.experienceLevel == 85, "Three times five make " + (100 - player.experienceLevel));
            t.assertFalse(Skills.learn(player, WinterSkill.WALKING_STOVE), "One rank opens what lies behind the signpost");
            Skills.set(player, WinterSkill.WARM_BLOOD, 2);
            Skills.set(player, WinterSkill.LONG_EMBER, 2);
            t.assertTrue(Skills.open(player, WinterSkill.WALKING_STOVE) && Skills.open(player, WinterSkill.ICE_BATHER), "There is no choice at the signpost");
            t.assertFalse(Skills.learn(player, WinterSkill.HUDDLE) || Skills.turnBack(player, WinterSkill.Path.COLD), "One can jump ahead, or turn back before the signpost");
            t.assertTrue(Skills.learn(player, WinterSkill.WALKING_STOVE), "Nobody gets past the signpost");
            t.assertTrue(Skills.closed(player, WinterSkill.ICE_BATHER) && Skills.closed(player, WinterSkill.SNOW_FOX) && !Skills.learn(player, WinterSkill.ICE_BATHER), "Both lanes can be walked");
            t.assertTrue(Skills.learn(player, WinterSkill.LONG_EMBER), "The first skill of the other lane is closed too");
            t.assertTrue(Skills.learn(player, WinterSkill.HUDDLE) && !Advances.has(player, "end_of_a_path"), "The third skill does not open, or counts as the end");
            t.assertTrue(Skills.learn(player, WinterSkill.FIRE_KEEPER) && Advances.has(player, "end_of_a_path"), "The end of the lane cannot be learned");
            t.assertFalse(Skills.learn(player, WinterSkill.FIRE_KEEPER), "It can be learned twice");
            t.assertTrue(Skills.learn(player, WinterSkill.THICK_SKIN), "The root is closed");

            // half of what 13, 19 and 26 levels are worth from nothing: 247, 493 and 997
            for (int level = 0; level < 60; level++) {
                player.setExperienceLevels(0);
                player.setExperiencePoints(0);
                player.giveExperiencePoints(Skills.experience(level));
                t.assertTrue(Math.abs(player.experienceLevel + player.experienceProgress - level) < 0.01F, Skills.experience(level) + " experience are not level " + level);
            }
            player.setExperienceLevels(0);
            player.setExperiencePoints(0);
            int before = player.totalExperience;
            t.assertTrue(Skills.refund(player, WinterSkill.Path.COLD) == 868 && Skills.turnBack(player, WinterSkill.Path.COLD), "Turning back gives " + Skills.refund(player, WinterSkill.Path.COLD));
            t.assertTrue(player.totalExperience - before == 868, "It gave " + (player.totalExperience - before));
            t.assertTrue(!Skills.has(player, WinterSkill.WALKING_STOVE) && !Skills.has(player, WinterSkill.FIRE_KEEPER) && Skills.rank(player, WinterSkill.LONG_EMBER) == 3 && Skills.rank(player, WinterSkill.THICK_SKIN) == 3, "It forgets too much or too little");
            t.assertTrue(Skills.open(player, WinterSkill.ICE_BATHER) && Skills.open(player, WinterSkill.WALKING_STOVE), "The lanes stay closed");
            t.assertFalse(Skills.turnBack(player, WinterSkill.Path.COLD), "One can turn back twice");
            // somebody from an old world knows the last skill of then and not the new one before it
            Skills.set(player, WinterSkill.HUDDLE, 1);
            t.assertTrue(Skills.closed(player, WinterSkill.ICE_BATHER) && Skills.open(player, WinterSkill.WALKING_STOVE) && Skills.open(player, WinterSkill.FIRE_KEEPER), "An old Huddle does not count as a choice");
            for (WinterSkill skill : WinterSkill.values()) {
                WinterSkill first = skill.before();
                t.assertTrue(first == null ? skill.step() == 0 : first.path == skill.path && first.step() == skill.step() - 1 && (first.step() == 0 || first.lane() == skill.lane()), skill + " comes after " + first);
            }

            for (int k = 0; k < 9; k++) { player.setExperienceLevels(30); Skills.learn(player, WinterSkill.STOUT_HEART); }
            t.assertTrue(Skills.rank(player, WinterSkill.STOUT_HEART) == 5 && player.getMaxHealth() == 30.0F, "Five more hearts make " + player.getMaxHealth());
            ServerPlayer again = player.level().getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
            ServerPlayer old = player;
            player = again;
            t.assertTrue(again != old && Skills.rank(again, WinterSkill.STOUT_HEART) == 5 && Skills.has(again, WinterSkill.HUDDLE), "Death has taken what was learned");
            t.assertTrue(again.getMaxHealth() == 30.0F && again.getHealth() == 30.0F, "After death there are " + again.getHealth() + " of " + again.getMaxHealth());
            Skills.set(again, WinterSkill.STOUT_HEART, 0);
            t.assertTrue(again.getMaxHealth() == 20.0F && again.getHealth() == 20.0F, "Forgotten hearts are still there");
        } finally {
            CitadelTests.leave(player);
        }
        t.succeed();
    }

    /** How much a blow of this strength takes from a new creature of the kind. */
    private static float hurt(ServerLevel level, ServerPlayer by, EntityType<? extends LivingEntity> type, boolean snowball, float amount) {
        LivingEntity victim = type.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        victim.setPos(by.position().add(1.5, 0, 0));
        victim.getAttribute(Attributes.ARMOR).setBaseValue(0);
        float whole = victim.getHealth();
        victim.hurtServer(level, snowball ? level.damageSources().thrown(new Snowball(level, by, new ItemStack(Items.SNOWBALL)), by) : level.damageSources().playerAttack(by), amount);
        victim.discard();
        return whole - victim.getHealth();
    }

    private static void fighting(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        ServerPlayer player = pupil(t);
        try {
            t.assertTrue(hurt(level, player, EntityTypes.ZOMBIE, true, 0) == 0, "Anybody's snowball hurts");
            Skills.set(player, WinterSkill.SNOWBALL_ARM, 3);
            float ball = hurt(level, player, EntityTypes.ZOMBIE, true, 0);
            t.assertTrue(Math.abs(ball - 3) < 0.01F, "A good snowball takes " + ball);
            t.assertTrue(hurt(level, player, EntityTypes.COW, true, 0) == 0, "A good snowball hurts a cow");
            float before = hurt(level, player, ModEntities.ICE_WALKER.get(), false, 4);
            Skills.set(player, WinterSkill.ICEBREAKER, 3);
            float after = hurt(level, player, ModEntities.ICE_WALKER.get(), false, 4);
            t.assertTrue(before > 0 && Math.abs(after / before - 1.3F) < 0.02F, "The Icebreaker makes " + before + " into " + after);
            t.assertTrue(hurt(level, player, EntityTypes.ZOMBIE, false, 4) <= 4.01F, "It breaks zombies too");

            Skills.set(player, WinterSkill.LAST_CANDLE, 1);
            player.hurtServer(level, level.damageSources().generic(), 500);
            t.assertTrue(player.isAlive() && player.getHealth() == 6.0F, "The last candle leaves " + player.getHealth());
            t.assertTrue(Advances.has(player, "last_candle"), "Nobody has noted it down");
            player.setInvulnerableTime(0);
            player.damageCooldownTime = 0;
            player.hurtServer(level, level.damageSources().generic(), 500);
            t.assertFalse(player.isAlive(), "It burns twice a day");
        } finally {
            CitadelTests.leave(player);
        }
        t.succeed();
    }

    private static void working(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        ServerPlayer player = pupil(t);
        BlockPos ore = t.absolutePos(new BlockPos(1, 3, 1));
        AABB around = new AABB(ore).inflate(8);
        try {
            // twenty metres run cost 2.0, of which 1.2 comes back: what is left does not reach the next drumstick
            Skills.set(player, WinterSkill.SECOND_WIND, 3);
            player.getFoodData().setSaturation(5);
            TrailSkills.secondWind(player);
            player.getFoodData().addExhaustion(4.5F);
            player.awardStat(Stats.SPRINT_ONE_CM, 2000);
            TrailSkills.secondWind(player);
            player.getFoodData().tick(player);
            t.assertTrue(player.getFoodData().getSaturationLevel() == 5, "Running costs as much as ever");

            // the ore gives a little experience by itself, and none to silk touch
            ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
            player.setItemInHand(InteractionHand.MAIN_HAND, pick);
            int plain = mine(level, player, ore, around, 40), orbs = orbs(level, around), least = 9, most = 0;
            t.assertTrue(plain == 40, "Forty ores give " + plain + " stars");
            for (int k = 0; k < 200; k++) {
                int worth = ModBlocks.AURORA_STAR_ORE.get().defaultBlockState().getExpDrop(level, ore, null, player, pick);
                least = Math.min(least, worth);
                most = Math.max(most, worth);
            }
            t.assertTrue(orbs > 0 && least == 1 && most == 4, "Forty ores leave " + orbs + " orbs, and one is worth " + least + " to " + most);
            Skills.set(player, WinterSkill.STAR_FINDER, 3);
            int found = mine(level, player, ore, around, 200);
            t.assertTrue(found > 230 && found < 292, "Two hundred ores give a star finder " + found + " stars");
            orbs(level, around);
            pick.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
            t.assertTrue(mine(level, player, ore, around, 20) == 0 && orbs(level, around) == 0, "Silk touch gives stars or experience");

            var snow = Blocks.SNOW_BLOCK.defaultBlockState();
            float slow = player.getDestroySpeed(snow, ore), wood = player.getDestroySpeed(Blocks.OAK_LOG.defaultBlockState(), ore);
            Skills.set(player, WinterSkill.QUICK_HANDS, 3);
            t.assertTrue(Math.abs(player.getDestroySpeed(snow, ore) / slow - 1.45F) < 0.01F && player.getDestroySpeed(Blocks.OAK_LOG.defaultBlockState(), ore) == wood, "Quick hands are not quick, or quick at everything");

            Skills.set(player, WinterSkill.SWEET_TOOTH, 2);
            player.getFoodData().setFoodLevel(4);
            ItemStack cocoa = new ItemStack(ModItems.HOT_COCOA_MUG.get());
            EventHooks.onItemUseFinish(player, cocoa, 0, cocoa.copy());
            t.assertTrue(player.getFoodData().getFoodLevel() == 6, "Half of a cocoa more makes " + player.getFoodData().getFoodLevel());
            EventHooks.onItemUseFinish(player, new ItemStack(Items.BREAD), 0, ItemStack.EMPTY);
            t.assertTrue(player.getFoodData().getFoodLevel() == 6, "Bread counts as a sweet");

            Skills.set(player, WinterSkill.SOFT_LANDING, 3);
            t.assertTrue(player.getAttributeValue(Attributes.SAFE_FALL_DISTANCE) == WinterSkill.SOFT_LANDING.value(3), "One can fall " + player.getAttributeValue(Attributes.SAFE_FALL_DISTANCE) + " blocks");

            int nasty = nasty(player, level);
            Skills.set(player, WinterSkill.BEEN_GOOD, 1);
            int nice = nasty(player, level);
            t.assertTrue(nice < nasty * 0.6 && nice > nasty * 0.4, "Of " + nasty + " nasty surprises " + nice + " are left");
        } finally {
            CitadelTests.leave(player);
        }
        t.succeed();
    }

    private static int nasty(ServerPlayer player, ServerLevel level) {
        int hostile = 0;
        for (int k = 0; k < 8000; k++) if (LuckyGifts.rollKind(player, GiftTier.values()[0], level.getRandom()) == LuckyGifts.Kind.HOSTILE) hostile++;
        return hostile;
    }

    private static int mine(ServerLevel level, ServerPlayer player, BlockPos ore, AABB around, int times) {
        for (int k = 0; k < times; k++) {
            level.setBlock(ore, (k % 2 == 0 ? ModBlocks.AURORA_STAR_ORE : ModBlocks.DEEPSLATE_AURORA_STAR_ORE).get().defaultBlockState(), Block.UPDATE_CLIENTS);
            player.getMainHandItem().setDamageValue(0);
            player.gameMode.destroyBlock(ore);
        }
        int stars = 0;
        for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, around)) {
            if (drop.getItem().is(ModItems.RAW_AURORA_STAR.get())) stars += drop.getItem().getCount();
            drop.discard();
        }
        return stars;
    }

    private static int orbs(ServerLevel level, AABB around) {
        var orbs = level.getEntitiesOfClass(ExperienceOrb.class, around);
        orbs.forEach(Entity::discard);
        return orbs.size();
    }

    private SkillTests() {}
}
