package dev.frostbound.gift;

import static dev.frostbound.gift.LuckyGifts.add;
import static dev.frostbound.gift.Unwrapping.item;
import static dev.frostbound.gift.Unwrapping.table;
import static dev.frostbound.gift.Unwrapping.text;

import dev.frostbound.Frostbound;
import dev.frostbound.castle.LittleBuild;
import dev.frostbound.entity.ModEntities;
import dev.frostbound.gift.LuckyGifts.Kind;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.registry.ModParticles;
import dev.frostbound.survival.WarmthManager;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What one hopes for. */
final class GoodGifts {
    /** How many names there are for animals in {@code gift.frostbound.pet.N}. */
    static final int NAMES = 30;
    private static final String[] RECORDS = {"midnight_aurora", "peppermint_waltz", "clockwork_toybox", "waltz_of_the_clockwork_pines", "symphony_of_cocoa_and_brass", "eight_bells_under_ice", "the_infinite_cold"};
    private static final String[] LOLLIPOPS = {"red", "orange", "yellow", "green", "blue", "purple", "pink"};

    private GoodGifts() {}

    static void load() {
        add("supplies", Kind.GOOD, 24, u -> {
            u.loot(u.tier.lootTable("good"), u.tier == GiftTier.GREEN ? 2 : 1);
            return text("loot." + u.tier.id);
        });
        add("treasure", Kind.GOOD, 24, GoodGifts::treasure);
        add("gear", Kind.GOOD, 9, u -> {
            u.loot(u.tier.lootTable("gear"), 1);
            return text("enchanted");
        });
        add("wisdom", Kind.GOOD, 9, u -> {
            int total = 25 + u.random.nextInt(40) + (u.gold() ? 60 : 0);
            for (int i = 0; i < 6; i++) u.later(1 + i * 3, () -> ExperienceOrb.award(u.level, u.middle().add(0, 0.5, 0), total / 6));
            return text("wisdom");
        });
        add("blessing", Kind.GOOD, 10, GoodGifts::blessing);
        add("house", Kind.GOOD, 9, u -> {
            String house = u.draw("house", "igloo", "hut", "tent", "stall", "fort", "hearth", "lookout", "sauna");
            return Raising.beside(u, LittleBuild.Kind.valueOf(house.toUpperCase(Locale.ROOT))) ? text("house." + house) : null;
        });
        add("tree", Kind.GOOD, 7, u -> Raising.beside(u, LittleBuild.Kind.TREE) ? text("tree") : null);
        add("railway", Kind.GOOD, 4, u -> Raising.beside(u, LittleBuild.Kind.RAILWAY) ? text("railway") : null);
        add("feast", Kind.GOOD, 8, u -> {
            String menu = u.draw("feast", "goose", "breakfast", "sweets", "fish", "soup", "campfire");
            if (!Raising.beside(u, LittleBuild.Kind.TABLE)) return null;
            u.loot(table("gifts/feast_" + menu), 1);
            return text("feast." + menu);
        });
        add("friend", Kind.GOOD, 8, GoodGifts::friend);
        add("hat", Kind.GOOD, 6, u -> {
            String name = u.draw("hat", "red_pom_pom_beanie", "santa_hat", "fur_trapper_hat", "elf_cap", "woolen_ear_flap_hat", "captain_tricorn");
            ItemStack hat = item(name, 1);
            Component what = hat.getHoverName();
            if (u.player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
                u.player.setItemSlot(EquipmentSlot.HEAD, hat);
                u.puff(ParticleTypes.HAPPY_VILLAGER, u.player.getEyePosition().add(0, 0.4, 0), 10, 0.3, 0);
                return text("hat.on", what);
            }
            u.pop(hat);
            return text("hat", what);
        });
        add("record", Kind.GOOD, 6, GoodGifts::record);
        add("map", Kind.GOOD, 5, u -> {
            String to = u.draw("map", "outpost", "light", "camp", "village");
            List<ItemStack> maps = u.roll(table("gifts/map_" + to));
            if (maps.isEmpty()) return null;
            maps.forEach(u::pop);
            return text("map." + to);
        });
        add("star", Kind.GOOD, 5, GoodGifts::star);
        add("harvest", Kind.GOOD, 8, u -> {
            String land = u.level.getBiome(u.pos).unwrapKey().map(k -> k.identifier()).filter(id -> id.getNamespace().equals(Frostbound.MODID)).map(id -> id.getPath()).orElse("elsewhere");
            List<ItemStack> all = new ArrayList<>();
            for (int k = 0; k < (u.gold() ? 3 : 2); k++) all.addAll(u.roll(table("chests/camp/" + land)));
            all.removeIf(ItemStack::isEmpty);
            all.forEach(u::pop);
            return all.isEmpty() ? null : text("harvest");
        });
        add("nutcracker", Kind.GOOD, 3, u -> {
            u.spawn(ModEntities.NUTCRACKER_GOLEM.get(), 1.8, Mob::setPersistenceRequired);
            u.sound(SoundEvents.NOTE_BLOCK_SNARE, 1, 1);
            u.later(4, () -> u.sound(SoundEvents.NOTE_BLOCK_SNARE, 1, 1.2F));
            return text("nutcracker");
        });
        add("mending", Kind.GOOD, 7, u -> {
            int mended = 0;
            for (int k = 0; k < u.player.getInventory().getContainerSize(); k++) {
                ItemStack stack = u.player.getInventory().getItem(k);
                if (!stack.isDamaged()) continue;
                stack.setDamageValue(0);
                mended++;
            }
            if (mended == 0) return null;
            for (int k = 0; k < 4; k++) u.later(1 + k * 5, () -> u.sound(SoundEvents.SMITHING_TABLE_USE, 0.6F, 1.2F));
            return text("mending");
        });
        add("shared", Kind.GOOD, 9, u -> {
            Player friend = u.friend();
            if (friend == null) return null;
            ItemStack one = u.treasure(u.gold() ? "gifts/treasure_rare" : "gifts/treasure");
            if (one.isEmpty()) return null;
            Component what = one.getHoverName();
            for (Player p : List.of(u.player, friend)) {
                ItemEntity item = u.drop(p.position().add(0, 2.2, 0), one.copy(), 0);
                item.setPickUpDelay(10);
                u.puff(ParticleTypes.HEART, p.getEyePosition().add(0, 0.5, 0), 5, 0.3, 0);
            }
            return text("shared", friend.getDisplayName(), what);
        });
        add("sack", Kind.GOOD, 8, u -> {
            BundleContents.Mutable sack = BundleContents.EMPTY.asMutable();
            for (ItemStack stack : u.roll(table("gifts/sack"))) {
                sack.tryInsert(stack);
                if (!stack.isEmpty()) u.pop(stack);                                                                // the sack is full
            }
            ItemStack bundle = item("minecraft:" + u.draw("sack", "red", "green", "yellow", "purple") + "_bundle", 1);
            bundle.set(DataComponents.BUNDLE_CONTENTS, sack.toImmutable());
            bundle.set(DataComponents.ITEM_NAME, text("sack.name"));
            u.pop(bundle);
            return text("sack");
        });
        add("ride", Kind.GOOD, 5, u -> {
            String what = u.draw("ride", "sled", "boat", "cart");
            switch (what) {
                case "sled" -> u.spawn(ModEntities.SLED.get(), 1.5, s -> {});
                case "boat" -> u.spawn(EntityTypes.SPRUCE_CHEST_BOAT, 1.8, b -> {
                    b.setContainerLootTable(u.tier.lootTable("good"));
                    b.setContainerLootTableSeed(u.random.nextLong());
                });
                default -> {
                    u.pop(item("gift_minecart", 1));
                    u.pop(new ItemStack(Items.RAIL, 32));
                    u.pop(new ItemStack(Items.POWERED_RAIL, 6));
                }
            }
            return text("ride." + what);
        });
        add("lanterns", Kind.GOOD, 5, u -> {
            if (!u.open(5)) return null;
            for (int k = 0; k < 9; k++) {
                double a = k * 2.4, r = 1.5 + k * 0.45;
                BlockPos at = BlockPos.containing(u.middle().add(Math.cos(a) * r, 2 + u.random.nextInt(4), Math.sin(a) * r));
                u.later(4 + k * 5, () -> {
                    if (!u.level.getBlockState(at).isAir()) return;
                    u.level.setBlockAndUpdate(at, ModBlocks.STAR_LANTERN.get().defaultBlockState().setValue(LanternBlock.HANGING, false));
                    u.level.playSound(null, at, SoundEvents.AMETHYST_BLOCK_CHIME, net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 0.8F + u.random.nextFloat() * 0.6F);
                });
            }
            return text("lanterns");
        });
        add("garden", Kind.GOOD, 6, GoodGifts::garden);
        add("kit", Kind.GOOD, 14, u -> {
            String kit = u.draw("kit", "miner", "archer", "builder", "angler", "sailor", "baker", "stargazer", "tailor", "party", "gardener", "apothecary", "tinkerer", "traveler", "painter");
            u.loot(table("gifts/kit_" + kit), 1);
            return text("kit." + kit);
        });
        add("lost_parcel", Kind.GOOD, 8, u -> {
            String whose = u.draw("lost", "grandmother", "lighthouse", "sheriff", "organist", "astronomer", "captain", "frost_king", "school");
            u.loot(table("gifts/lost_" + whose), 1);
            u.pop(letter("lost." + whose));
            return text("lost." + whose);
        });
        add("jackpot", Kind.GOOD, 25, EnumSet.of(GiftTier.GOLD), u -> {
            u.loot(u.tier.lootTable("good"), 3);
            u.fireworks(4);
            u.sound(SoundEvents.PLAYER_LEVELUP, 1.0f, 0.8f);
            return text("jackpot");
        });
    }

    /** A sheet of paper with a few lines on it: {@code letter.<key>.name} and {@code letter.<key>.1}, {@code .2} and so on, as many as there are. */
    static ItemStack letter(String key) {
        ItemStack paper = new ItemStack(Items.PAPER);
        paper.set(DataComponents.ITEM_NAME, text("letter." + key + ".name"));
        List<Component> lines = new ArrayList<>();
        for (int k = 1; k <= 4; k++) lines.add(text("letter." + key + "." + k).withStyle(net.minecraft.ChatFormatting.GRAY));
        paper.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(lines));
        return paper;
    }

    private static Component treasure(Unwrapping u) {
        boolean rare = u.gold() || u.tier == GiftTier.BLUE && u.chance(0.4) || u.chance(0.08);
        ItemStack found = u.treasure(rare ? "gifts/treasure_rare" : "gifts/treasure");
        if (found.isEmpty()) return null;
        Component name = found.getHoverName();
        // it rises out of the paper, turns once in the light, and only then falls into one's hands
        ItemEntity item = u.pop(found);
        item.setDeltaMovement(0, 0.34, 0);
        for (int k = 0; k < 14; k++) u.later(2 + k * 2, () -> u.puff(ModParticles.GOLDEN_SPARK.get(), item.position().add(0, 0.3, 0), 2, 0.2, 0.01));
        u.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1, rare ? 0.7F : 1.1F);
        if (rare) u.fireworks(1);
        return text("treasure." + u.draw("treasure_text", 4), name);
    }

    private static Component blessing(Unwrapping u) {
        int long_ = u.gold() ? 480 : 210;
        String kind = u.draw("blessing", "spirit", "cocoa", "frostproof", "sight", "mint", "santa", "hearthfire", "bookworm", "feather");
        for (Player p : u.gold() ? u.witnesses() : List.of(u.player)) {
            switch (kind) {
                case "spirit" -> {
                    u.bless(p, MobEffects.LUCK, long_, 0);
                    u.bless(p, MobEffects.SPEED, long_, 0);
                    u.bless(p, MobEffects.REGENERATION, 10, 0);
                }
                case "cocoa" -> {
                    WarmthManager.set(p, 100);
                    u.bless(p, ModEffects.COZY_REGENERATION, long_, 0);
                }
                case "frostproof" -> {
                    u.bless(p, ModEffects.FROST_RESISTANCE, long_ * 2, 0);
                    u.bless(p, ModEffects.STARLIGHT_STEP, long_ * 2, 0);
                }
                case "sight" -> {
                    u.bless(p, ModEffects.FROST_SIGHT, long_, 0);
                    u.bless(p, MobEffects.NIGHT_VISION, long_, 0);
                }
                case "mint" -> {
                    u.bless(p, ModEffects.CRISP_AIR, long_, 0);
                    u.bless(p, MobEffects.JUMP_BOOST, long_, 0);
                }
                case "santa" -> u.bless(p, ModEffects.SANTAS_BLESSING, long_ * 2, 0);
                case "hearthfire" -> {
                    u.bless(p, ModEffects.HEARTHFIRE, long_, 0);
                    u.bless(p, MobEffects.STRENGTH, long_ / 2, 0);
                }
                case "bookworm" -> {
                    u.bless(p, ModEffects.FOCUSED_MIND, long_ * 2, 0);
                    u.bless(p, MobEffects.HASTE, long_, 0);
                }
                default -> {
                    u.bless(p, MobEffects.SLOW_FALLING, long_, 0);
                    u.bless(p, MobEffects.ABSORPTION, long_, 1);
                }
            }
            u.puff(ParticleTypes.HAPPY_VILLAGER, p.position().add(0, 1, 0), 24, 0.6, 0.1);
        }
        return text("blessing." + kind);
    }

    /** Somebody with a ribbon round the neck, who has made up their mind about whose they are. */
    private static Component friend(Unwrapping u) {
        String what = u.draw("friend", "wolf", "cat", "parrot", "horse", "reindeer", "llama", "snow_golem");
        Component name = text("pet." + u.draw("pet", NAMES));
        DyeColor ribbon = DyeColor.values()[u.random.nextInt(16)];
        EntityType<? extends Mob> type = switch (what) {
            case "wolf" -> EntityTypes.WOLF;
            case "cat" -> EntityTypes.CAT;
            case "parrot" -> EntityTypes.PARROT;
            case "horse" -> EntityTypes.HORSE;
            case "reindeer" -> ModEntities.REINDEER.get();
            case "llama" -> ModEntities.FESTIVE_LLAMA.get();
            default -> ModEntities.FESTIVE_SNOW_GOLEM.get();
        };
        u.spawn(type, 1.4, mob -> {
            mob.setCustomName(name);
            mob.setPersistenceRequired();
            if (mob instanceof TamableAnimal pet) pet.tame(u.player);
            else if (mob instanceof AbstractHorse horse) horse.tameWithName(u.player);
            if (what.equals("wolf")) mob.setComponent(DataComponents.WOLF_COLLAR, ribbon);
            if (what.equals("cat")) mob.setComponent(DataComponents.CAT_COLLAR, ribbon);
            u.puff(ParticleTypes.HEART, mob.position().add(0, 1, 0), 7, 0.4, 0);
        });
        return text("friend." + what, name);
    }

    /** A jukebox in the paper, and it has started already. */
    private static Component record(Unwrapping u) {
        String song = u.draw("record", RECORDS);
        ItemStack disc = item("music_disc_" + song, 1);
        u.later(2, () -> {
            if (u.set(u.pos, Blocks.JUKEBOX.defaultBlockState()) && u.level.getBlockEntity(u.pos) instanceof JukeboxBlockEntity box) box.setTheItem(disc);
            else u.pop(disc);
        });
        return text("record");
    }

    /** Something falls out of the sky, slowly, and leaves a light behind it all the way down. */
    private static Component star(Unwrapping u) {
        if (!u.level.canSeeSky(u.pos.above())) return null;
        Vec3 to = Vec3.atCenterOf(u.pos).add(u.between(-3, 3), 0, u.between(-3, 3)), from = to.add(u.between(-14, 14), 34, u.between(-14, 14));
        int time = 46;
        for (int k = 0; k <= time; k++) {
            Vec3 at = from.lerp(to, k / (double) time);
            int now = k;
            u.later(1 + k, () -> {
                u.level.sendParticles(ParticleTypes.END_ROD, true, true, at.x, at.y, at.z, 3, 0.1, 0.1, 0.1, 0.01);
                u.level.sendParticles(ModParticles.GOLDEN_SPARK.get(), true, true, at.x, at.y, at.z, 2, 0.2, 0.2, 0.2, 0.02);
                if (now % 6 == 0) u.level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_CHIME, net.minecraft.sounds.SoundSource.BLOCKS, 2, 1.6F - now * 0.015F);
            });
        }
        u.later(time + 2, () -> {
            u.puff(net.minecraft.core.particles.ColorParticleOption.create(ParticleTypes.FLASH, 0xFFFFF0D0), to, 1, 0, 0);
            u.puff(ParticleTypes.END_ROD, to, 40, 0.3, 0.15);
            u.level.playSound(null, BlockPos.containing(to), SoundEvents.FIREWORK_ROCKET_TWINKLE, net.minecraft.sounds.SoundSource.BLOCKS, 2, 1);
            u.drop(to, item("raw_aurora_star", u.gold() ? 3 : u.between(1, 2)), 0.1);
            u.drop(to, item("aurora_dust", u.between(3, 6)), 0.2);
            if (u.chance(0.3)) u.drop(to, item("solstice_star", 1), 0.2);
        });
        return text("star");
    }

    /** For a few steps around it is spring, or a sweet shop. */
    private static Component garden(Unwrapping u) {
        String what = u.draw("garden", "lollipops", "bells", "roses", "meadow", "herbs");
        String[] plants = switch (what) {
            case "lollipops" -> java.util.Arrays.stream(LOLLIPOPS).map(c -> "small_" + c + "_lollipop").toArray(String[]::new);
            case "bells" -> new String[] {"snowdrop_cluster", "frost_crocus", "golden_snow_crocus", "frostbell"};
            case "roses" -> new String[] {"crimson_frost_rose", "frost_poinsettia", "holly_bush"};
            case "herbs" -> new String[] {"ember_thyme_bush", "hearth_sage_bush", "minecraft:sweet_berry_bush"};
            default -> new String[] {"minecraft:red_tulip", "minecraft:orange_tulip", "minecraft:pink_tulip", "minecraft:oxeye_daisy", "minecraft:allium", "minecraft:poppy", "minecraft:dandelion", "minecraft:lily_of_the_valley"};
        };
        int grown = 0;
        for (int k = 0; k < 60 && grown < 26; k++) {
            double a = k * 2.4, r = 0.8 + Math.sqrt(k) * 0.62;
            Vec3 floor = u.ground(BlockPos.containing(u.middle().add(Math.cos(a) * r, 0, Math.sin(a) * r)), 2);
            if (floor == null) continue;
            BlockPos at = BlockPos.containing(floor);
            String id = plants[u.random.nextInt(plants.length)];
            BlockState plant = BuiltInRegistries.BLOCK.getOptional(id.indexOf(':') < 0 ? Frostbound.id(id) : net.minecraft.resources.Identifier.parse(id)).orElseThrow().defaultBlockState();
            if (!u.level.getBlockState(at).canBeReplaced() || !plant.canSurvive(u.level, at)) continue;
            grown++;
            u.later(2 + (int) (r * 6), () -> {
                if (!u.set(at, plant)) return;
                u.puff(ParticleTypes.HAPPY_VILLAGER, Vec3.atCenterOf(at), 3, 0.3, 0);
                u.level.playSound(null, at, SoundEvents.BONE_MEAL_USE, net.minecraft.sounds.SoundSource.BLOCKS, 0.5F, 1.2F);
            });
        }
        return grown < 6 ? null : text("garden." + what);
    }
}
