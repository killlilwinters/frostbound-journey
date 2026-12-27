package dev.frostbound.skill;

import dev.frostbound.citadel.CitadelTests;
import dev.frostbound.entity.ModEntities;
import dev.frostbound.entity.vehicle.Sled;
import dev.frostbound.registry.ModItems;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.survival.WarmthManager;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.registries.DeferredRegister;

/** What every skill behind the signposts does. Each path has a stage of snow for itself, high above the others, and the time of day to itself. */
final class SkillPathTests {
    static void register(DeferredRegister<Consumer<GameTestHelper>> tests) {
        tests.register("skills_of_cold", () -> SkillPathTests::cold);
        tests.register("skills_of_trail", () -> SkillPathTests::trail);
        tests.register("skills_of_craft", () -> SkillPathTests::craft);
        tests.register("skills_of_courage", () -> SkillPathTests::courage);
    }

    /** Snow to stand on, two players who know nothing, and everything that has to be cleared away. */
    private static final class Stage {
        final GameTestHelper t;
        final ServerLevel level;
        final BlockPos floor;
        final ServerPlayer player, friend;
        final List<Entity> guests = new ArrayList<>();
        /** A test only wakes the chunks under its own arena. The stage reaches over their edges, and some animals stand so far away from it. */
        static final int FAR = 26;
        final List<ChunkPos> woken = new ArrayList<>();

        Stage(GameTestHelper t) {
            this.t = t;
            level = t.getLevel();
            floor = t.absolutePos(new BlockPos(1, 40, 1));
            for (int cx = floor.getX() - FAR >> 4; cx <= floor.getX() + FAR >> 4; cx++) for (int cz = floor.getZ() - FAR >> 4; cz <= floor.getZ() + FAR >> 4; cz++)
                if (level.setChunkForced(cx, cz, true)) woken.add(new ChunkPos(cx, cz));
            // a chunk only wakes when the two around it are there, and ticks go by here faster than a slow disk brings them
            for (int cx = (floor.getX() - FAR >> 4) - 2; cx <= (floor.getX() + FAR >> 4) + 2; cx++) for (int cz = (floor.getZ() - FAR >> 4) - 2; cz <= (floor.getZ() + FAR >> 4) + 2; cz++) level.getChunk(cx, cz);
            for (BlockPos p : BlockPos.betweenClosed(floor.offset(-9, 0, -9), floor.offset(9, 0, 9))) level.setBlock(p, Blocks.SNOW_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
            FillBiomeCommand.fill(level, floor.offset(-10, -4, -10), floor.offset(10, 6, 10), level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.SNOWY_PLAINS));
            player = SkillTests.pupil(t);
            friend = SkillTests.pupil(t);
            put(player, 0, 0);
            put(friend, 2, 0);
        }

        Vec3 at(double x, double z) { return Vec3.atBottomCenterOf(floor.above()).add(x, 0, z); }

        void put(Entity one, double x, double z) {
            Vec3 to = at(x, z);
            one.teleportTo(to.x, to.y, to.z);
            one.setOnGround(true);
        }

        <T extends Mob> T guest(EntityType<T> type, double x, double z, boolean thinks) {
            T mob = type.create(level, EntitySpawnReason.COMMAND);
            mob.setPersistenceRequired();
            mob.setNoAi(!thinks);
            Vec3 to = at(x, z);
            mob.snapTo(to.x, to.y, to.z, 0, 0);
            level.addFreshEntity(mob);
            mob.setOnGround(true);
            guests.add(mob);
            return mob;
        }

        void awake() {
            for (int x = -FAR; x <= FAR; x += FAR) for (int z = -FAR; z <= FAR; z += FAR) t.assertTrue(level.isPositionEntityTicking(floor.offset(x, 1, z)), "The stage sleeps");
        }

        void clear() {
            guests.forEach(Entity::discard);
            woken.forEach(c -> level.setChunkForced(c.x(), c.z(), false));
            woken.clear();
            CitadelTests.leave(player);
            CitadelTests.leave(friend);
            for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(floor).inflate(12))) item.discard();
            for (BlockPos p : BlockPos.betweenClosed(floor.offset(-9, 0, -9), floor.offset(9, 6, 9))) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }

        /** Runs a step, and clears the stage if it fails. */
        Runnable step(Runnable what) {
            return () -> {
                try { what.run(); }
                catch (RuntimeException | Error e) { clear(); throw e; }
            };
        }
    }

    private static boolean near(double a, double b) { return Math.abs(a - b) < 0.02; }

    /** The next blow counts in full. */
    private static float hit(LivingEntity victim, net.minecraft.world.damagesource.DamageSource by, float amount) {
        victim.damageCooldownTime = 0;
        float before = victim.getHealth();
        victim.hurtServer((ServerLevel) victim.level(), by, amount);
        return before - victim.getHealth();
    }

    private static LivingEntity soft(LivingEntity mob, double health) {
        mob.getAttribute(Attributes.ARMOR).setBaseValue(0);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        mob.setHealth((float) health);
        return mob;
    }

    // -------------------------------------------------------------------------------------------------------- cold
    private static void cold(GameTestHelper t) {
        Stage s = new Stage(t);
        ServerPlayer player = s.player, friend = s.friend;
        t.startSequence().thenWaitUntil(s::awake).thenIdle(2).thenExecute(s.step(() -> {
            float alone = WarmthManager.perSecondDelta(player), other = WarmthManager.perSecondDelta(friend);
            t.assertTrue(alone < 0 && other < 0, "It is not cold up here: " + alone);
            Skills.set(player, WinterSkill.WALKING_STOVE, 1);
            eat(player, new ItemStack(ModItems.GINGERBREAD_COOKIE.get()));
            t.assertTrue(near(WarmthManager.perSecondDelta(player), alone), "A cookie heats the stove");
            eat(player, new ItemStack(ModItems.HOT_COCOA_MUG.get()));
            t.assertTrue(near(WarmthManager.perSecondDelta(player), alone + 1) && near(WarmthManager.perSecondDelta(friend), other + 1), "Cocoa makes " + alone + " into " + WarmthManager.perSecondDelta(player) + " and for the friend " + WarmthManager.perSecondDelta(friend));
            s.put(friend, 7, 0);
            t.assertTrue(near(WarmthManager.perSecondDelta(friend), other), "The stove warms the whole hill");
            Skills.set(player, WinterSkill.WALKING_STOVE, 0);

            Skills.set(player, WinterSkill.SNOW_FOX, 1);
            Zombie zombie = s.guest(EntityTypes.ZOMBIE, -8, 0, false);
            double seen = player.getVisibilityPercent(s.level, zombie);
            t.assertTrue(WarmthManager.perSecondDelta(player) < 0, "The fox is warm while it stands");
            player.setShiftKeyDown(true);
            t.assertTrue(WarmthManager.perSecondDelta(player) == 0, "The snow takes " + WarmthManager.perSecondDelta(player) + " from a fox");
            t.assertTrue(player.getVisibilityPercent(s.level, zombie) < seen * 0.25, "A fox is seen as well as anybody: " + player.getVisibilityPercent(s.level, zombie));
            Skills.set(player, WinterSkill.SNOW_FOX, 0);

            // beside a fire, crouching: the friend seven blocks away is looked after, and not without the skill
            s.level.setBlockAndUpdate(s.floor.above().south(), Blocks.CAMPFIRE.defaultBlockState());
            ColdSkills.keepFire(player);
            t.assertFalse(friend.hasEffect(ModEffects.COZY_REGENERATION), "Anybody keeps a fire");
            Skills.set(player, WinterSkill.FIRE_KEEPER, 1);
            ColdSkills.keepFire(player);
            t.assertTrue(friend.hasEffect(ModEffects.COZY_REGENERATION) && player.hasEffect(ModEffects.COZY_REGENERATION) && WarmthManager.perSecondDelta(friend) > 0, "Nobody is warm at the keeper's fire");
            friend.removeAllEffects();
            player.setShiftKeyDown(false);
            ColdSkills.keepFire(player);
            t.assertFalse(friend.hasEffect(ModEffects.COZY_REGENERATION), "The keeper keeps the fire standing");
            player.removeAllEffects();
            s.level.setBlockAndUpdate(s.floor.above().south(), Blocks.AIR.defaultBlockState());

            chill(player, 100);
            WarmthManager.set(player, 50);
            player.jumpFromGround();
            t.assertTrue(player.getEffect(ModEffects.CHILLED).getDuration() == 100, "Anybody shakes it off");
            Skills.set(player, WinterSkill.STAMP_YOUR_FEET, 1);
            player.jumpFromGround();
            t.assertTrue(player.getEffect(ModEffects.CHILLED).getDuration() == 60 && near(WarmthManager.get(player), 50 + ColdSkills.STAMP), "A stamp leaves " + player.getEffect(ModEffects.CHILLED).getDuration() + " ticks and a warmth of " + WarmthManager.get(player));
            player.jumpFromGround();
            t.assertTrue(player.getEffect(ModEffects.CHILLED).getDuration() == 60, "Two stamps in one tick count");
            player.removeAllEffects();
            chill(player, 30);
        })).thenIdle(10).thenExecute(s.step(() -> {
            player.jumpFromGround();
            t.assertFalse(player.hasEffect(ModEffects.CHILLED), "The last of the frost stays");
            s.put(player, 0, 0);
            float dry = WarmthManager.perSecondDelta(player);
            for (int up = 1; up <= 2; up++) s.level.setBlockAndUpdate(s.floor.above(up), Blocks.WATER.defaultBlockState());
            player.baseTick();
            float wet = WarmthManager.perSecondDelta(player);
            Skills.set(player, WinterSkill.ICE_BATHER, 1);
            t.assertTrue(player.isInWater() && wet < dry - 0.5F && near(WarmthManager.perSecondDelta(player), dry), "Dry " + dry + ", in the water " + wet + ", as an ice bather " + WarmthManager.perSecondDelta(player));
            t.assertTrue(player.getAttributeValue(Attributes.OXYGEN_BONUS) == 1.0, "The breath is as short as ever");
            s.clear();
        })).thenSucceed();
    }

    private static void eat(ServerPlayer player, ItemStack what) { EventHooks.onItemUseFinish(player, what, 0, what.copy()); }

    private static void chill(ServerPlayer player, int ticks) { player.addEffect(new MobEffectInstance(ModEffects.CHILLED, ticks, 0)); }

    // ------------------------------------------------------------------------------------------------------- trail
    private static void trail(GameTestHelper t) {
        Stage s = new Stage(t);
        ServerPlayer player = s.player, friend = s.friend;
        t.startSequence().thenWaitUntil(s::awake).thenIdle(2).thenExecute(s.step(() -> {
            Zombie zombie = s.guest(EntityTypes.ZOMBIE, 8, 0, false);
            player.setShiftKeyDown(true);
            for (int k = 0; k < 12; k++) TrailSkills.listen(player);
            t.assertFalse(zombie.hasEffect(MobEffects.GLOWING), "Anybody hears a zombie");
            Skills.set(player, WinterSkill.KEEN_EARS, 1);
            for (int k = 0; k < 6; k++) TrailSkills.listen(player);
            t.assertFalse(zombie.hasEffect(MobEffects.GLOWING), "One hears it at once");
            for (int k = 0; k < 6; k++) TrailSkills.listen(player);
            t.assertTrue(zombie.hasEffect(MobEffects.GLOWING), "One does not hear it at all");
            player.setShiftKeyDown(false);

            Skills.set(player, WinterSkill.SNOW_LEGS, 3);
            Skills.set(player, WinterSkill.STORM_EYES, 1);
            double step = player.getAttributeValue(Attributes.STEP_HEIGHT), pace = friend.getAttributeValue(Attributes.MOVEMENT_SPEED);
            TrailSkills.walk(player);
            TrailSkills.walk(friend);
            t.assertTrue(player.getAttributeValue(Attributes.STEP_HEIGHT) == step && friend.getAttributeValue(Attributes.MOVEMENT_SPEED) == pace && !Skills.stormEyes(friend), "Somebody leads without having learned it");
            Skills.set(player, WinterSkill.TRAIL_BREAKER, 1);
            TrailSkills.walk(player);
            TrailSkills.walk(friend);
            t.assertTrue(near(player.getAttributeValue(Attributes.STEP_HEIGHT), 1.0), "A trail breaker steps " + player.getAttributeValue(Attributes.STEP_HEIGHT));
            t.assertTrue(near(friend.getAttributeValue(Attributes.MOVEMENT_SPEED) / pace, 1.15) && Skills.stormEyes(friend), "A friend behind walks at " + friend.getAttributeValue(Attributes.MOVEMENT_SPEED) / pace);
            friend.teleportTo(player.getX() + 20, player.getY(), player.getZ());
            TrailSkills.walk(friend);
            t.assertFalse(Skills.stormEyes(friend), "The trail is broken for everybody in the land");
            s.put(friend, 2, 0);

            var horse = s.guest(EntityTypes.HORSE, 0, 2, false);
            horse.setTamed(true);
            horse.setOwner(player);
            float foot = WarmthManager.perSecondDelta(player);
            t.assertTrue(player.startRiding(horse, true, true), "The horse is not to be ridden");
            Skills.set(player, WinterSkill.WARM_SADDLE, 1);
            t.assertTrue(near(WarmthManager.perSecondDelta(player), foot / 2), "On the horse " + foot + " becomes " + WarmthManager.perSecondDelta(player));

            horse.setItemSlot(net.minecraft.world.entity.EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
            double trot = horse.getAttributeValue(Attributes.MOVEMENT_SPEED);
            zombie.teleportTo(horse.getX() + 1.6, horse.getY(), horse.getZ());
            soft(zombie, 40);
            TrailSkills.drive(player);
            horse.setPos(horse.position().add(0.45, 0, 0));
            TrailSkills.drive(player);
            t.assertTrue(zombie.getHealth() == 40 && horse.getAttributeValue(Attributes.MOVEMENT_SPEED) == trot, "Every rider is a sleigh driver");
            Skills.set(player, WinterSkill.SLEIGH_DRIVER, 1);
            TrailSkills.drive(player);
            t.assertTrue(near(horse.getAttributeValue(Attributes.MOVEMENT_SPEED) / trot, 1.25), "The horse is no faster");
            horse.setPos(horse.position().add(0.1, 0, 0));
            TrailSkills.drive(player);
            t.assertTrue(zombie.getHealth() == 40, "A horse at a walk knocks people over");
            horse.setPos(horse.position().add(0.45, 0, 0));
            TrailSkills.drive(player);
            t.assertTrue(zombie.getHealth() == 34, "The zombie in the way has " + zombie.getHealth() + " left");
            player.stopRiding();
            TrailSkills.drive(player);
            t.assertTrue(near(horse.getAttributeValue(Attributes.MOVEMENT_SPEED), trot), "The horse stays fast");
            zombie.discard();

            Sled sled = ModEntities.SLED.get().create(s.level, EntitySpawnReason.COMMAND);
            Vec3 there = s.at(-4, -4);
            sled.setPos(there.x, there.y, there.z);
            s.level.addFreshEntity(sled);
            s.guests.add(sled);
            float slow = TrailSkills.glide(sled, 0.932F);
            player.startRiding(sled, true, true);
            float fast = TrailSkills.glide(sled, 0.932F);
            // the speed at which the push of a tick and its loss are even
            t.assertTrue(slow == 0.932F && near(fast / (1 - fast) / (slow / (1 - slow)), 1.27), "The sled glides " + slow + " and " + fast);
            player.stopRiding();
            s.put(player, 0, 0);

            // a horse at the edge, a wolf far off and a cat that was told to sit
            s.put(horse, 0, 8);
            var wolf = s.guest(EntityTypes.WOLF, 0, 0, false);
            wolf.tame(player);
            wolf.teleportTo(player.getX() + 24, player.getY(), player.getZ());
            var cat = s.guest(EntityTypes.CAT, -8, -8, false);
            cat.tame(player);
            cat.setOrderedToSit(true);
            cat.teleportTo(player.getX() - 24, player.getY(), player.getZ());
            var stranger = s.guest(EntityTypes.WOLF, 0, 0, false);
            stranger.tame(friend);
            stranger.teleportTo(player.getX() - 26, player.getY(), player.getZ());
            t.assertTrue(TrailSkills.call(player) == 0, "Animals come to anybody's bell");
            Skills.set(player, WinterSkill.SLEIGH_BELLS, 1);
            BlockPos bell = s.floor.above().north();
            s.level.setBlockAndUpdate(bell, Blocks.BELL.defaultBlockState());
            player.gameMode.useItemOn(player, s.level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(bell), Direction.SOUTH, bell, false));
            t.assertTrue(wolf.distanceTo(player) < 9, "The wolf stands " + wolf.distanceTo(player) + " blocks away");
            t.assertTrue(cat.distanceTo(player) > 20 && stranger.distanceTo(player) > 20, "Animals come that should stay");
            wolf.teleportTo(player.getX() + 24, player.getY(), player.getZ());
            t.assertTrue(TrailSkills.call(player) == 0, "One can ring without end");
            s.clear();
        })).thenSucceed();
    }

    // ------------------------------------------------------------------------------------------------------- craft
    private static int drops(Stage s, BlockPos at, net.minecraft.world.level.ItemLike what) {
        int n = 0;
        for (ItemEntity item : s.level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(3))) {
            if (item.getItem().is(what.asItem())) n += item.getItem().getCount();
            item.discard();
        }
        return n;
    }

    private static void craft(GameTestHelper t) {
        Stage s = new Stage(t);
        ServerPlayer player = s.player;
        BlockPos at = s.floor.above().north(3), pillar = s.floor.offset(-3, 1, -3);
        Block crystal = BuiltInRegistries.BLOCK.getValue(dev.frostbound.Frostbound.id("ruby_solstice_crystal_block"));
        Zombie[] zombie = new Zombie[1];
        t.startSequence().thenWaitUntil(s::awake).thenIdle(2).thenExecute(s.step(() -> {
            s.level.setBlockAndUpdate(at, Blocks.GLASS.defaultBlockState());
            player.gameMode.destroyBlock(at);
            t.assertTrue(drops(s, at, Items.GLASS) == 0, "Anybody's hand is steady");
            Skills.set(player, WinterSkill.STEADY_HAND, 1);
            for (Block block : List.of(Blocks.GLASS, Blocks.GLASS_PANE, Blocks.BLUE_ICE, crystal)) {
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(block == crystal ? Items.IRON_PICKAXE : Items.AIR));
                s.level.setBlockAndUpdate(at, block.defaultBlockState());
                player.gameMode.destroyBlock(at);
                int n = drops(s, at, block);
                t.assertTrue(n == 1, block + " leaves " + n + " of itself");
            }
            // no block in the tag may be one that comes off in another shape
            for (var holder : BuiltInRegistries.BLOCK.getTagOrEmpty(CraftSkills.BREAKS_WHOLE)) {
                if (holder.value() == Blocks.FROSTED_ICE) continue;            // nobody gets that, with whatever tool
                ItemStack silk = new ItemStack(Items.NETHERITE_PICKAXE);
                silk.enchant(s.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH), 1);
                List<ItemStack> whole = Block.getDrops(holder.value().defaultBlockState(), s.level, at, null, player, silk);
                t.assertTrue(whole.size() == 1 && whole.getFirst().is(holder.value().asItem()), holder.value() + " comes off as " + whole);
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            s.level.setBlockAndUpdate(at.below(), Blocks.STONE.defaultBlockState());
            s.level.setBlockAndUpdate(at, Blocks.ICE.defaultBlockState());
            player.gameMode.destroyBlock(at);
            t.assertTrue(drops(s, at, Items.ICE) == 1, "Ice does not come off whole");

            Skills.set(player, WinterSkill.SNOW_MASON, 1);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SNOW_BLOCK, 8));
            place(player, s.level, pillar.below());
            player.setShiftKeyDown(true);
            place(player, s.level, pillar.below().east(2));
        })).thenIdle(12).thenExecute(s.step(() -> {
            t.assertTrue(s.level.getBlockState(at).isAir(), "Ice leaves " + s.level.getBlockState(at));
            t.assertTrue(s.level.getBlockState(pillar).is(Blocks.SNOW_BLOCK) && s.level.getBlockState(pillar.above()).isAir(), "It builds a pillar without crouching");
            for (int up = 0; up < 3; up++) t.assertTrue(s.level.getBlockState(pillar.east(2).above(up)).is(Blocks.SNOW_BLOCK), "The pillar ends at " + up);
            t.assertTrue(s.level.getBlockState(pillar.east(2).above(3)).isAir() && player.getMainHandItem().getCount() == 4, "Of eight blocks " + player.getMainHandItem().getCount() + " are left");
            player.setShiftKeyDown(false);

            Skills.set(player, WinterSkill.TOYMAKER, 1);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CLOCKWORK_SCRAP.get(), 5));
            List<IronGolem> golems = new ArrayList<>();
            for (int k = 0; k < 4; k++) golems.add(s.guest(EntityTypes.IRON_GOLEM, -6 + 4 * k, 6, false));
            IronGolem first = golems.getFirst();
            LivingEntity husk = soft(s.guest(EntityTypes.ZOMBIE, 7, 7, false), 100);
            float plain = hit(husk, s.level.damageSources().mobAttack(first), 10);
            first.setHealth(20);
            player.interactOn(first, InteractionHand.MAIN_HAND, Vec3.ZERO);
            float wound = hit(husk, s.level.damageSources().mobAttack(first), 10);
            t.assertTrue(first.getHealth() == 45 && near(wound / plain, 1.5) && player.getMainHandItem().getCount() == 4, "Wound up it has " + first.getHealth() + " and hits for " + wound + " instead of " + plain);
            for (int k = 1; k < 4; k++) player.interactOn(golems.get(k), InteractionHand.MAIN_HAND, Vec3.ZERO);
            t.assertTrue(CraftSkills.toys(player).size() == 3, "A toymaker leads " + CraftSkills.toys(player).size());
            s.guests.removeAll(golems);
            golems.forEach(Entity::discard);
            husk.discard();

            zombie[0] = s.guest(EntityTypes.ZOMBIE, 5, 5, true);
            zombie[0].setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            zombie[0].setTarget(player);
            Skills.set(player, WinterSkill.SWEET_BRIBE, 1);
            player.drop(new ItemStack(Items.BREAD), true, Prediction.SERVER_ONLY);
        })).thenIdle(8).thenExecute(s.step(() -> {
            t.assertTrue(zombie[0].getTarget() instanceof ServerPlayer, "It stops for bread");
            player.drop(new ItemStack(Items.COOKIE), true, Prediction.SERVER_ONLY);
        })).thenIdle(10).thenExecute(s.step(() -> t.assertTrue(Tricks.busy(zombie[0]), "It smells nothing")))
          .thenIdle(90).thenExecute(s.step(() -> t.assertTrue(s.level.getEntitiesOfClass(ItemEntity.class, new AABB(s.floor).inflate(12), i -> i.getItem().is(Items.COOKIE)).isEmpty(), "The cookie is still there, the zombie at " + zombie[0].position().subtract(s.at(0, 0)))))
          .thenExecute(s.step(() -> {
            zombie[0].setTarget(player);
            t.assertTrue(zombie[0].getTarget() == null && !Tricks.falls(zombie[0]), "It is after somebody with its mouth full");
            hit(zombie[0], s.level.damageSources().playerAttack(player), 1);
            zombie[0].setTarget(player);
            t.assertTrue(zombie[0].getTarget() == player, "It goes on eating while it is hit");
            s.clear();
        })).thenSucceed();
    }

    private static void place(ServerPlayer player, ServerLevel level, BlockPos on) {
        player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(on).add(0, 0.5, 0), Direction.UP, on, false));
    }

    // ----------------------------------------------------------------------------------------------------- courage
    private static void courage(GameTestHelper t) {
        Stage s = new Stage(t);
        ServerPlayer player = s.player, friend = s.friend;
        ServerLevel level = s.level;
        Zombie[] zombie = new Zombie[1];
        t.startSequence().thenWaitUntil(s::awake).thenIdle(2).thenExecute(s.step(() -> {
            zombie[0] = s.guest(EntityTypes.ZOMBIE, 5, 0, false);
            soft(zombie[0], 100);
            var ball = level.damageSources().thrown(new Snowball(level, player, new ItemStack(Items.SNOWBALL)), player);
            zombie[0].setTarget(player);
            hit(zombie[0], ball, 0);
            t.assertTrue(zombie[0].getTarget() == player, "Anybody's snowball blinds");
            Skills.set(player, WinterSkill.FACE_FULL_OF_SNOW, 1);
            hit(zombie[0], ball, 0);
            t.assertTrue(zombie[0].getTarget() == null, "It still sees somebody");
            zombie[0].setTarget(friend);
            t.assertTrue(zombie[0].getTarget() == null, "It sees the friend");
            LivingEntity foreman = s.guest(ModEntities.GOBLIN_FOREMAN.get(), -6, 0, false);
            ((Mob) foreman).setTarget(player);
            hit(foreman, ball, 0);
            t.assertTrue(((Mob) foreman).getTarget() == player, "A foreman falls for it");
            foreman.discard();

            Skills.set(player, WinterSkill.FIRE_ARROWS, 1);
            t.assertFalse(arrow(s, false).isOnFire(), "Arrows burn without a fire");
            level.setBlockAndUpdate(s.floor.above().south(), Blocks.CAMPFIRE.defaultBlockState());
            t.assertTrue(arrow(s, false).isOnFire(), "Arrows do not burn beside a fire");
            t.assertFalse(arrow(s, true).isOnFire(), "The bolt of a ballista burns");
            Skills.set(player, WinterSkill.FIRE_ARROWS, 0);
            t.assertFalse(arrow(s, false).isOnFire(), "Everybody's arrows burn");
            level.setBlockAndUpdate(s.floor.above().south(), Blocks.AIR.defaultBlockState());

            var shot = level.damageSources().arrow(new Arrow(level, player, new ItemStack(Items.ARROW), null), player);
            Skills.set(player, WinterSkill.LONG_SHOT, 1);
            float close = hit(zombie[0], shot, 10);
            t.assertFalse(zombie[0].hasEffect(MobEffects.SLOWNESS), "It is pinned down from five blocks away");
            s.put(player, -8, -8);
            zombie[0].teleportTo(player.getX() + 16, player.getY(), player.getZ());
            float far = hit(zombie[0], shot, 10);
            t.assertTrue(near(far / close, 1.4) && zombie[0].hasEffect(MobEffects.SLOWNESS), "From afar " + close + " becomes " + far);
            zombie[0].removeAllEffects();
            hit(zombie[0], shot, 10);
            t.assertFalse(zombie[0].hasEffect(MobEffects.SLOWNESS), "It can be pinned down for good");
            s.put(player, 0, 0);
            zombie[0].teleportTo(player.getX() + 5, player.getY(), player.getZ());

            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
            player.startUsingItem(InteractionHand.OFF_HAND);
            player.setShiftKeyDown(true);
        })).thenIdle(70).thenExecute(s.step(() -> {
            t.assertFalse(Tricks.busy(zombie[0]), "It is blind for good");
            zombie[0].setTarget(friend);
            t.assertTrue(zombie[0].getTarget() == friend, "It does not see again");
            if (!player.isUsingItem()) player.startUsingItem(InteractionHand.OFF_HAND);
            for (int k = 0; k < 10; k++) player.doTick();
            t.assertTrue(player.isBlocking(), "The shield is not up");
            CourageSkills.stand(player);
            t.assertTrue(zombie[0].getTarget() == friend, "Anybody calls it away");
            Skills.set(player, WinterSkill.OVER_HERE, 1);
            CourageSkills.stand(player);
            t.assertTrue(zombie[0].getTarget() == player && player.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) == 1.0, "It stays with the friend");
            player.setShiftKeyDown(false);
            CourageSkills.stand(player);
            t.assertTrue(player.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) == 0.0, "The rock does not move again");
            player.stopUsingItem();

            zombie[0].teleportTo(player.getX() + 1.5, player.getY(), player.getZ());
            zombie[0].damageCooldownTime = 0;
            soft(zombie[0], 100);
            float whole = player.getHealth();
            Skills.set(player, WinterSkill.AVALANCHE, 1);
            player.causeFallDamage(2.5, 1, level.damageSources().fall());
            t.assertTrue(zombie[0].getHealth() == 100, "A hop is an avalanche");
            player.causeFallDamage(5, 1, level.damageSources().fall());
            t.assertTrue(zombie[0].getHealth() == 90 && player.getHealth() == whole, "Five blocks take " + (100 - zombie[0].getHealth()) + " from it and " + (whole - player.getHealth()) + " from the one who jumps");
            zombie[0].damageCooldownTime = 0;
            player.causeFallDamage(30, 1, level.damageSources().fall());
            t.assertTrue(zombie[0].getHealth() == 78, "The greatest avalanche leaves " + zombie[0].getHealth());
            zombie[0].discard();
            player.damageCooldownTime = 0;
            player.causeFallDamage(8, 1, level.damageSources().fall());
            t.assertTrue(player.getHealth() < whole, "One falls softly on nobody");

            // the candle of the one saves the other, once
            Skills.set(player, WinterSkill.LAST_CANDLE, 1);
            friend.hurtServer(level, level.damageSources().generic(), 500);
            t.assertTrue(friend.isAlive() && friend.getHealth() == 6, "The friend is left with " + friend.getHealth());
            t.assertTrue(player.getData(Skills.CANDLE) > level.getGameTime() && friend.getData(Skills.CANDLE) == 0, "The wrong candle has burned down");
            friend.setInvulnerableTime(0);
            friend.damageCooldownTime = 0;
            friend.hurtServer(level, level.damageSources().generic(), 500);
            t.assertFalse(friend.isAlive(), "It burns for every friend");
            s.clear();
        })).thenSucceed();
    }

    private static Arrow arrow(Stage s, boolean straight) {
        Arrow arrow = new Arrow(s.level, s.player, new ItemStack(Items.ARROW), null);
        arrow.setNoGravity(straight);
        s.level.addFreshEntity(arrow);
        arrow.discard();
        return arrow;
    }

    private SkillPathTests() {}
}
