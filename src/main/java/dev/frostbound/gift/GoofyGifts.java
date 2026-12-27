package dev.frostbound.gift;

import static dev.frostbound.gift.LuckyGifts.add;
import static dev.frostbound.gift.Unwrapping.item;
import static dev.frostbound.gift.Unwrapping.text;

import dev.frostbound.Frostbound;
import dev.frostbound.block.GiftBlock;
import dev.frostbound.castle.LittleBuild;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.entity.ModEntities;
import dev.frostbound.gift.LuckyGifts.Kind;
import dev.frostbound.prank.Pranks;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.registry.ModParticles;
import dev.frostbound.survival.BlizzardManager;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What makes a friend laugh. */
final class GoofyGifts {
    /** How many jokes, fortunes, letters and toys there are in the language file and in {@link #TOYS}. */
    static final int JOKES = 24, FORTUNES = 36, LETTERS = 14;
    private static final String[] TOYS = {"party_popper", "sparkler", "reindeer_plushie", "snowman_plushie", "toy_block_a", "clockwork_scrap", "brass_sleigh_bell", "snowball_grenade", "minecraft:name_tag", "minecraft:spyglass",
            "minecraft:goat_horn", "festive_fair_token", "gingerbread_cookie", "flare", "minecraft:compass", "minecraft:slime_ball"};
    private static final String[] SMALL_HATS = {"elf_cap", "santa_hat", "red_pom_pom_beanie", "woolen_ear_flap_hat"};
    private static final Identifier SIZE = Frostbound.id("gift_size");
    /** Presents that came out of presents: how deep one is in there, and until when that counts. Whoever leaves one lying for so long finds an ordinary one. */
    private static final Map<GlobalPos, Layer> NESTED = new ConcurrentHashMap<>();
    private static final int PATIENCE = 20 * 60 * 10;

    private record Layer(int deep, long until) {
        /** The second half is for another world that was opened after this one. */
        boolean counts(long now) { return until > now && until - now <= PATIENCE; }
    }
    /** Until when somebody is small or tall. A second present of this kind counts from its own beginning. */
    private static final Map<UUID, Long> SIZED = new ConcurrentHashMap<>();
    private static final int SIZED_FOR = 20 * 110;

    private GoofyGifts() {}

    static void load() {
        add("tune", Kind.GOOFY, 13, u -> {
            Carol carol = Carol.valueOf(u.draw("tune", java.util.Arrays.stream(Carol.values()).map(Enum::name).toArray(String[]::new)));
            carol.play(u.level, u::middle, Carol.INSTRUMENTS.get(u.random.nextInt(Carol.INSTRUMENTS.size())), 1.2F);
            u.confetti();
            return text("tune." + carol.name().toLowerCase(Locale.ROOT));
        });
        add("rain", Kind.GOOFY, 12, GoofyGifts::rain);
        add("flock", Kind.GOOFY, 12, GoofyGifts::flock);
        add("air", Kind.GOOFY, 8, GoofyGifts::air);
        add("size", Kind.GOOFY, 7, u -> {
            boolean small = u.draw("size", "small", "big").equals("small");
            if (!small && !u.open(4)) return null;
            for (Player p : u.gold() ? u.witnesses() : List.of(u.player)) resize(u, p, small ? -0.55 : 0.7);
            return text(small ? "size.small" : "size.big");
        });
        add("cracker", Kind.GOOFY, 11, u -> {
            u.level.sendParticles(ModParticles.CONFETTI.get(), u.pos.getX() + 0.5, u.pos.getY() + 0.8, u.pos.getZ() + 0.5, 90, 0.2, 0.2, 0.2, 0.35);
            u.sound(dev.frostbound.party.PartyModule.POP.get(), 1, 1);
            u.pop(item(u.draw("toy", TOYS), 1));
            ItemStack crown = new ItemStack(Items.LEATHER_HELMET);
            crown.set(DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(Unwrapping.COLORS[u.random.nextInt(Unwrapping.COLORS.length)]));
            crown.set(DataComponents.ITEM_NAME, text("cracker.crown"));
            if (u.player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) u.player.setItemSlot(EquipmentSlot.HEAD, crown);
            else u.pop(crown);
            int joke = u.draw("joke", JOKES);
            u.later(16, () -> tell(u, text("joke." + joke + ".ask")));
            u.later(96, () -> tell(u, text("joke." + joke + ".answer")));
            return text("cracker");
        });
        add("snowman", Kind.GOOFY, 7, u -> Raising.beside(u, LittleBuild.Kind.SNOWMAN) ? text("snowman") : null);
        add("parcels", Kind.GOOFY, 7, GoofyGifts::parcels);
        add("hats", Kind.GOOFY, 6, u -> {
            int n = 0;
            for (LivingEntity who : u.level.getEntitiesOfClass(LivingEntity.class, u.player.getBoundingBox().inflate(14, 6, 14))) {
                if (!who.getItemBySlot(EquipmentSlot.HEAD).isEmpty() || !(who instanceof Player) && !(who instanceof Mob mob && mob.canUseSlot(EquipmentSlot.HEAD))) continue;
                ItemStack hat = u.chance(0.25) ? new ItemStack(ModBlocks.RED_GIFT_BLOCK.get()) : u.chance(0.3) ? new ItemStack(Items.CARVED_PUMPKIN) : item(SMALL_HATS[u.random.nextInt(4)], 1);
                who.setItemSlot(EquipmentSlot.HEAD, hat);
                if (who instanceof Mob mob) mob.setGuaranteedDrop(EquipmentSlot.HEAD);
                u.puff(ParticleTypes.POOF, who.getEyePosition().add(0, 0.4, 0), 8, 0.2, 0.02);
                n++;
            }
            return n == 0 ? null : text("hats");
        });
        add("swap", Kind.GOOFY, 6, u -> {
            LivingEntity other = u.level.getEntitiesOfClass(LivingEntity.class, u.player.getBoundingBox().inflate(24, 8, 24), e -> e != u.player && e.isAlive() && !e.isPassenger() && !e.isVehicle() && !e.isSpectator()
                    && (e instanceof Player || e instanceof Mob) && Unwrapping.playful(e) && e.distanceToSqr(u.player) > 16).stream().min(java.util.Comparator.comparingDouble(e -> (e instanceof Player ? 0 : 1000) + e.distanceTo(u.player))).orElse(null);
            if (other == null) return null;
            Vec3 mine = u.player.position(), theirs = other.position();
            Component name = other.getDisplayName();
            u.player.teleportTo(theirs.x, theirs.y, theirs.z);
            other.teleportTo(mine.x, mine.y, mine.z);
            for (Vec3 at : List.of(mine, theirs)) {
                u.puff(ParticleTypes.PORTAL, at.add(0, 1, 0), 40, 0.4, 0.4);
                u.level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1, 1);
            }
            return text("swap", name);
        });
        add("letter", Kind.GOOFY, 8, u -> {
            u.pop(GoodGifts.letter("post." + u.draw("letter", LETTERS)));
            u.pop(item(u.chance(0.5) ? "gingerbread_cookie" : "peppermint_bark", u.between(1, 3)));
            return text("letter");
        });
        add("fortune", Kind.GOOFY, 8, u -> {
            Component words = text("fortune." + u.draw("fortune", FORTUNES));
            ItemStack cookie = item("gingerbread_cookie", 1);
            cookie.set(DataComponents.ITEM_NAME, text("fortune.cookie"));
            cookie.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(List.of(words)));
            u.pop(cookie);
            u.later(20, () -> tell(u, text("fortune", words)));
            return text("fortune.cookie");
        });
        add("duel", Kind.GOOFY, 7, GoofyGifts::duel);
        add("nested", Kind.GOOFY, 9, GoofyGifts::nested);
        add("coal", Kind.GOOFY, 6, u -> {
            if (u.draw("coal", "lumps", "heap").equals("heap") && Raising.beside(u, LittleBuild.Kind.COAL_HEAP)) return text("coal.heap");
            u.pop(new ItemStack(Items.COAL, 3));
            u.sound(SoundEvents.VILLAGER_NO, 1.0f, 1.0f);
            return text("coal");
        });
        add("blink", Kind.GOOFY, 10, EnumSet.of(GiftTier.BLUE), u -> {
            for (int attempt = 0; attempt < 16; attempt++) {
                double x = u.player.getX() + (u.random.nextDouble() - 0.5) * 24, z = u.player.getZ() + (u.random.nextDouble() - 0.5) * 24, y = Math.min(u.player.getY() + 8, u.level.getMaxY() - 1);
                if (u.player.randomTeleport(x, y, z, true, state -> false)) return text("teleport");
            }
            return null;
        });
        add("dance", Kind.GOOFY, 7, GoofyGifts::dance);
        add("fireworks", Kind.GOOFY, 7, u -> {
            if (!u.open(8)) return null;
            for (int k = 0; k < 14; k++) {
                double a = k * Math.PI / 7;
                u.later(6 + k * 7, () -> u.firework(u.middle().add(Math.cos(a) * 4, 0.5, Math.sin(a) * 4), 1 + u.random.nextInt(2)));
            }
            return text("fireworks");
        });
        add("globe", Kind.GOOFY, 6, u -> {
            if (!Raising.around(u, LittleBuild.Kind.GLOBE, u.player.blockPosition(), 700)) return null;
            for (int k = 0; k < 130; k++) u.later(20 + k * 5, () -> u.level.sendParticles(ParticleTypes.SNOWFLAKE, u.player.getX(), u.player.getY() + 2.4, u.player.getZ(), 6, 1.6, 0.5, 1.6, 0.02));
            Carol.values()[u.random.nextInt(Carol.values().length)].play(u.level, () -> u.player.getEyePosition(), SoundEvents.NOTE_BLOCK_CHIME, 0.7F);   // over the head, not through the eyes
            return text("globe");
        });
        add("cookies", Kind.GOOFY, 9, u -> {
            String snack = u.draw("snack", "cookies", "cocoa", "smores", "apples", "cider");
            switch (snack) {
                case "cookies" -> {
                    u.pop(new ItemStack(Items.COOKIE, u.between(8, 16)));
                    u.pop(new ItemStack(Items.MILK_BUCKET));
                }
                case "cocoa" -> {
                    for (int k = 0; k < 1 + u.witnesses().size(); k++) u.pop(item("hot_cocoa_mug", 1));
                    u.pop(item("marshmallow", u.between(4, 9)));
                }
                case "smores" -> {
                    u.pop(item("marshmallow_skewer", u.between(2, 5)));
                    u.pop(item("graham_wafer", u.between(4, 8)));
                    u.pop(new ItemStack(Items.CAMPFIRE));
                }
                case "apples" -> u.pop(item("caramel_apple", u.between(2, 4)));
                default -> {
                    for (int k = 0; k < 1 + u.witnesses().size(); k++) u.pop(item("mulled_cider", 1));
                    u.pop(item("roast_goose", 1));
                }
            }
            return text("snack." + snack);
        });
        add("weather", Kind.GOOFY, 4, u -> {
            var server = u.level.getServer();
            if (BlizzardManager.isActive(server) || u.level != server.overworld()) return null;
            boolean snow = !u.level.isRaining();
            server.setWeatherParameters(snow ? 0 : 6000, snow ? 4800 : 0, snow, false);
            u.sound(SoundEvents.ENDER_CHEST_OPEN, 1, 0.7F);
            return text(snow ? "weather.snow" : "weather.clear");
        });
        add("sleigh", Kind.GOOFY, 7, GoofyGifts::sleigh);
        add("portrait", Kind.GOOFY, 5, u -> {
            Player who = u.friend() == null ? u.player : u.friend();
            u.pop(Raising.head(who));
            return who == u.player ? text("portrait.self") : text("portrait", who.getDisplayName());
        });
        add("runaway", Kind.GOOFY, 9, u -> {
            RunawayParcel parcel = u.spawn(GiftModule.RUNAWAY_PARCEL.get(), Vec3.atBottomCenterOf(u.pos), p -> p.wrap(u.tier));
            if (parcel == null) return null;
            parcel.playSound(SoundEvents.WOOL.stepSound().map(net.minecraft.core.Holder::value).orElse(SoundEvents.CHICKEN_EGG), 1, 1.4F);
            return text("runaway");
        });
    }

    /** Everybody near enough reads it. */
    private static void tell(Unwrapping u, Component words) { for (Player p : u.witnesses()) p.sendSystemMessage(words); }

    // ---------------------------------------------------------------------------------------------------- from above
    private static Component rain(Unwrapping u) {
        if (!u.open(5)) return null;
        String what = u.draw("rain", "snowballs", "cookies", "sweets", "feathers", "carrots", "fish", "flowers", "nuggets", "socks");
        int top = 5;
        while (top < 11 && u.isFree(u.pos.above(top + 1))) top++;
        int high = top;
        for (int i = 0; i < 40; i++) u.later(1 + i * 3, () -> {
            Vec3 from = u.player.position().add((u.random.nextDouble() - 0.5) * 9, high - 0.5, (u.random.nextDouble() - 0.5) * 9);
            if (!u.isFree(BlockPos.containing(from))) return;
            if (what.equals("snowballs")) {
                Snowball ball = new Snowball(EntityTypes.SNOWBALL, u.level);
                ball.snapTo(from.x, from.y, from.z);
                ball.setDeltaMovement(0, -0.4, 0);
                u.level.addFreshEntity(ball);
                return;
            }
            ItemStack drop = switch (what) {
                case "cookies" -> u.chance(0.6) ? new ItemStack(Items.COOKIE) : item("gingerbread_cookie", 1);
                case "sweets" -> item(List.of("peppermint_bark", "small_red_lollipop", "small_blue_lollipop", "small_yellow_lollipop", "small_green_lollipop", "marshmallow", "small_pink_lollipop").get(u.random.nextInt(7)), 1);
                case "feathers" -> new ItemStack(Items.FEATHER);
                case "carrots" -> new ItemStack(u.chance(0.6) ? Items.CARROT : u.chance(0.8) ? Items.COAL : Items.CARVED_PUMPKIN);
                case "fish" -> new ItemStack(u.chance(0.6) ? Items.COD : u.chance(0.8) ? Items.SALMON : Items.TROPICAL_FISH);
                case "flowers" -> new ItemStack(List.of(Items.POPPY, Items.DANDELION, Items.CORNFLOWER, Items.OXEYE_DAISY, Items.LILY_OF_THE_VALLEY, Items.ALLIUM).get(u.random.nextInt(6)));
                case "nuggets" -> new ItemStack(u.chance(0.3) ? Items.GOLD_NUGGET : Items.IRON_NUGGET);
                default -> item(u.chance(0.5) ? "red_stocking" : "green_stocking", 1);
            };
            if (what.equals("socks") && !u.chance(0.3)) drop = new ItemStack(u.chance(0.5) ? Items.STRING : Items.RABBIT_HIDE);
            ItemEntity falling = u.drop(from, drop, 0);
            if (what.equals("feathers")) falling.setDeltaMovement((u.random.nextDouble() - 0.5) * 0.1, 0.05, (u.random.nextDouble() - 0.5) * 0.1);
        });
        return text("rain." + what);
    }

    /** Four of them come down. Only one has something in it. */
    private static Component parcels(Unwrapping u) {
        if (!u.open(9)) return null;
        int n = 4, real = u.random.nextInt(n);
        List<Block> papers = List.of(ModBlocks.RED_GIFT_BLOCK.get(), ModBlocks.GREEN_GIFT_BLOCK.get(), ModBlocks.BLUE_GIFT_BLOCK.get(), ModBlocks.GOLD_GIFT_BLOCK.get());
        for (int k = 0; k < n; k++) {
            double a = k * Math.PI / 2 + 0.6;
            BlockPos from = BlockPos.containing(u.middle().add(Math.cos(a) * 3, 9, Math.sin(a) * 3));
            BlockState parcel = papers.get(u.random.nextInt(3)).defaultBlockState().setValue(GiftBlock.FILLED, k == real);
            u.later(6 + k * 9, () -> {
                if (!u.level.getBlockState(from).isAir()) return;
                FallingBlockEntity falling = FallingBlockEntity.fall(u.level, from, parcel);
                falling.dropItem = false;
                u.level.playSound(null, from, MobSounds.SLEIGH_BELLS.get(), SoundSource.BLOCKS, 1, 1.2F);
            });
        }
        return text("parcels");
    }

    /** Bells in the air, a light that goes over, and something falls off it. */
    private static Component sleigh(Unwrapping u) {
        if (!u.level.canSeeSky(u.pos.above())) return null;
        double a = u.random.nextDouble() * Math.PI * 2;
        Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a)), over = u.middle().add(0, 17, 0);
        int time = 110;
        for (int k = 0; k <= time; k++) {
            double d = (k - time / 2.0) * 0.85;
            Vec3 at = over.add(way.scale(d)).add(0, d * d * 0.004, 0);
            int now = k;
            u.later(1 + k, () -> {
                for (int pair = 0; pair < 5; pair++) {
                    Vec3 p = at.subtract(way.scale(pair * 1.5));
                    u.level.sendParticles(pair == 0 ? new DustParticleOptions(0xD8434B, 1.6F) : ModParticles.GOLDEN_SPARK.get(), true, true, p.x, p.y + Math.sin((now + pair * 3) * 0.35) * 0.25, p.z, 2, 0.15, 0.1, 0.15, 0);
                }
                if (now % 9 == 0) u.level.playSound(null, at.x, at.y, at.z, MobSounds.SLEIGH_BELLS.get(), SoundSource.NEUTRAL, 3, 1);
            });
        }
        u.later(time / 2, () -> {
            ItemEntity item = u.drop(over, item(u.draw("dropped", "red_gift_block", "green_gift_block", "red_stocking", "santa_hat", "sled"), 1), 0.1);
            item.setUnlimitedLifetime();
        });
        return text("sleigh");
    }

    // ---------------------------------------------------------------------------------------------------- with people
    private static Component air(Unwrapping u) {
        String how = u.draw("air", "lift", "bounce", "float");
        if (!u.open(how.equals("bounce") ? 6 : 8)) return null;
        switch (how) {
            case "lift" -> {
                up(u.player, 1.6);
                u.bless(u.player, MobEffects.SLOW_FALLING, 10, 0);
                for (int i = 0; i < 6; i++) {
                    float pitch = 0.9f + i * 0.1f;
                    u.later(1 + i * 4, () -> u.level.playSound(null, u.player.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8f, pitch));
                }
            }
            case "bounce" -> {
                for (Player p : u.witnesses()) u.bless(p, MobEffects.SLOW_FALLING, 7, 0);
                for (int k = 0; k < 5; k++) u.later(1 + k * 24, () -> {
                    for (Player p : u.witnesses()) if (!p.isPassenger()) up(p, 0.75);
                    u.sound(SoundEvents.SLIME_JUMP, 1, 1);
                });
            }
            default -> {
                for (LivingEntity who : u.level.getEntitiesOfClass(LivingEntity.class, u.player.getBoundingBox().inflate(9, 4, 9))) {
                    if (who != u.player && !Unwrapping.playful(who)) continue;
                    u.bless(who, MobEffects.LEVITATION, 4, 1);
                    who.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 16));
                }
                u.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.6F);
            }
        }
        return text("air." + how);
    }

    private static void up(LivingEntity who, double speed) {
        who.setDeltaMovement(who.getDeltaMovement().x, speed, who.getDeltaMovement().z);
        who.needsSync = true;
    }

    private static void resize(Unwrapping u, Player p, double by) {
        AttributeInstance scale = p.getAttribute(Attributes.SCALE);
        if (scale == null) return;
        scale.addOrUpdateTransientModifier(new AttributeModifier(SIZE, by, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        u.level.playSound(null, p.blockPosition(), by < 0 ? SoundEvents.PUFFER_FISH_BLOW_OUT : SoundEvents.PUFFER_FISH_BLOW_UP, SoundSource.PLAYERS, 1, 1);
        u.puff(ParticleTypes.POOF, p.position().add(0, 1, 0), 16, 0.4, 0.05);
        long until = u.level.getGameTime() + SIZED_FOR;
        SIZED.put(p.getUUID(), until);
        u.later(SIZED_FOR, () -> {
            if (!SIZED.remove(p.getUUID(), until)) return;
            // a new body after death has no such modifier, and one that has logged out took it along
            AttributeInstance then = p.getAttribute(Attributes.SCALE);
            if (then != null && then.removeModifier(SIZE)) u.puff(ParticleTypes.POOF, p.position().add(0, 1, 0), 16, 0.4, 0.05);
        });
    }

    /** Three, two, one, and enough snow for everybody. Whoever is alone with it gets two snowmen to throw at. */
    private static Component duel(Unwrapping u) {
        List<Player> all = u.witnesses();
        for (Player p : all) {
            if (!p.getInventory().add(new ItemStack(Items.SNOWBALL, 16))) u.drop(p.position().add(0, 1, 0), new ItemStack(Items.SNOWBALL, 16), 0.1);
            p.sendSystemMessage(text(all.size() > 1 ? "duel.rules" : "duel.alone"));
            if (p instanceof ServerPlayer player) Pranks.leaveAlone(player, 3600);                                       // no goblins, please
        }
        if (all.size() == 1) for (int k = 0; k < 2; k++) u.spawn(EntityTypes.SNOW_GOLEM, 6, golem -> golem.setTarget(null));
        for (int k = 0; k < 4; k++) {
            int left = 3 - k;
            u.later(10 + k * 20, () -> {
                u.sound(SoundEvents.NOTE_BLOCK_PLING, 1, left == 0 ? 1.6F : 0.8F);
                for (Player p : u.witnesses()) p.sendOverlayMessage(left == 0 ? text("duel.go") : Component.literal(Integer.toString(left)));
            });
        }
        return text("duel");
    }

    /** Whoever is near and has legs. */
    private static Component dance(Unwrapping u) {
        List<Mob> dancers = u.level.getEntitiesOfClass(Mob.class, u.player.getBoundingBox().inflate(16, 6, 16), m -> Unwrapping.playful(m) && (!(m instanceof Enemy) || u.random.nextBoolean()));
        if (dancers.size() < 2) {
            for (int k = 0; k < 2; k++) dancers.add(u.spawn(EntityTypes.SHEEP, 2.5, m -> {}));
            dancers.add(u.spawn(EntityTypes.RABBIT, 2.5, m -> {}));
            dancers.removeIf(java.util.Objects::isNull);
        }
        Carol carol = Carol.values()[u.random.nextInt(Carol.values().length)];
        carol.play(u.level, u::middle, SoundEvents.NOTE_BLOCK_BANJO, 1.2F);
        for (int k = 0; k < carol.length / 9; k++) {
            int beat = k;
            u.later(1 + k * 9, () -> {
                for (Mob m : dancers) {
                    if (!m.isAlive()) continue;
                    m.getNavigation().stop();
                    if (m.onGround() && !(m instanceof AbstractGolem)) up(m, 0.28);
                    m.setYRot(m.getYRot() + ((beat & 2) == 0 ? 55 : -55));
                    m.setYHeadRot(m.getYRot());
                    m.setYBodyRot(m.getYRot());
                }
                double a = beat * 0.8;
                u.puff(new DustParticleOptions(Unwrapping.COLORS[beat % Unwrapping.COLORS.length], 1.4F), u.middle().add(Math.cos(a) * 2.6, 0.2, Math.sin(a) * 2.6), 8, 0.2, 0);
            });
        }
        return text("dance");
    }

    private static Component flock(Unwrapping u) {
        String what = u.draw("flock", "sheep", "chickens", "cats", "rabbits", "goats", "pig", "parrots", "foxes", "snow_golems");
        int n = switch (what) {
            case "pig" -> 1;
            case "goats", "snow_golems" -> 2;
            case "foxes" -> 3;
            default -> u.between(4, 6);
        };
        for (int i = 0; i < n; i++) {
            boolean first = i == 0;
            switch (what) {
                case "sheep" -> u.spawn(EntityTypes.SHEEP, 2.5, sheep -> {
                    sheep.setColor(DyeColor.values()[u.random.nextInt(16)]);
                    if (first) sheep.setCustomName(Component.literal("jeb_"));
                });
                case "chickens" -> u.spawn(EntityTypes.CHICKEN, 2, chicken -> chicken.setCustomName(text("party_chicken")));
                case "cats" -> u.spawn(EntityTypes.CAT, 2.5, cat -> {});
                case "rabbits" -> u.spawn(EntityTypes.RABBIT, 2, rabbit -> rabbit.setComponent(DataComponents.RABBIT_VARIANT, net.minecraft.world.entity.animal.rabbit.Rabbit.Variant.WHITE));
                case "goats" -> u.spawn(EntityTypes.GOAT, 3, goat -> goat.setScreamingGoat(true));
                case "parrots" -> u.spawn(EntityTypes.PARROT, 2, parrot -> {});
                case "foxes" -> u.spawn(EntityTypes.FOX, 3, fox -> {
                    fox.setComponent(DataComponents.FOX_VARIANT, net.minecraft.world.entity.animal.fox.Fox.Variant.SNOW);
                    fox.setItemSlot(EquipmentSlot.MAINHAND, item(first ? "raw_aurora_star" : u.chance(0.5) ? "gingerbread_cookie" : "minecraft:emerald", 1));
                    fox.setGuaranteedDrop(EquipmentSlot.MAINHAND);
                });
                case "snow_golems" -> u.spawn(ModEntities.FESTIVE_SNOW_GOLEM.get(), 2.5, Mob::setPersistenceRequired);
                default -> u.spawn(EntityTypes.PIG, 1.5, pig -> {
                    pig.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
                    pig.setGuaranteedDrop(EquipmentSlot.SADDLE);
                    pig.setCustomName(text("flock.pig.name"));
                    u.pop(new ItemStack(Items.CARROT_ON_A_STICK));
                });
            }
        }
        u.confetti();
        return text("flock." + what);
    }

    /** A present in a present in a present. The third one is golden. */
    private static Component nested(Unwrapping u) {
        GlobalPos here = GlobalPos.of(u.level.dimension(), u.pos);
        long now = u.level.getGameTime();
        int deep = isNested(u.level, u.pos) ? NESTED.get(here).deep + 1 : 1;
        NESTED.remove(here);
        NESTED.values().removeIf(l -> !l.counts(now));
        Block next = deep >= 2 ? ModBlocks.GOLD_GIFT_BLOCK.get() : List.of(ModBlocks.RED_GIFT_BLOCK.get(), ModBlocks.GREEN_GIFT_BLOCK.get(), ModBlocks.BLUE_GIFT_BLOCK.get()).get(u.random.nextInt(3));
        u.later(2, () -> {
            if (!u.set(u.pos, next.defaultBlockState())) return;
            if (deep < 2) NESTED.put(here, new Layer(deep, now + PATIENCE));
        });
        return text(deep >= 2 ? "nested.gold" : "nested");
    }

    /** Whether the present here came out of another one, and has to have one in it as well. */
    static boolean isNested(ServerLevel level, BlockPos pos) {
        Layer layer = NESTED.get(GlobalPos.of(level.dimension(), pos));
        return layer != null && layer.counts(level.getGameTime());
    }
}
