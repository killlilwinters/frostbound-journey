package dev.frostbound.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Every tunable gameplay number from the spec lives here. SERVER is registered as a SYNCED config (host -> clients),
 * which is what a co-op host wants; CLIENT holds purely visual preferences.
 */
public final class FrostboundConfig {
    public static final ModConfigSpec SERVER_SPEC;
    public static final Server SERVER;
    public static final ModConfigSpec CLIENT_SPEC;
    public static final Client CLIENT;

    static {
        ModConfigSpec.Builder s = new ModConfigSpec.Builder();
        SERVER = new Server(s);
        SERVER_SPEC = s.build();
        ModConfigSpec.Builder c = new ModConfigSpec.Builder();
        CLIENT = new Client(c);
        CLIENT_SPEC = c.build();
    }

    private FrostboundConfig() {}

    public static final class Server {
        public final ModConfigSpec.IntValue ballistaRange;
        public final ModConfigSpec.IntValue trapCooldown;
        public final ModConfigSpec.DoubleValue iceWeaponBonus;
        // Blizzards (spec §7)
        public final ModConfigSpec.IntValue graceDays;
        public final ModConfigSpec.DoubleValue cursedBlizzardNightChance;
        public final ModConfigSpec.DoubleValue liberatedBlizzardNightChance;
        public final ModConfigSpec.IntValue blizzardSpawnMaxLight;
        public final ModConfigSpec.BooleanValue daytimePatrolsAfterGrace;
        public final ModConfigSpec.BooleanValue villageRaids;
        public final ModConfigSpec.DoubleValue villageRaidChance;
        public final ModConfigSpec.DoubleValue villageRaidStayDays;
        public final ModConfigSpec.IntValue villageRaidGapDays;
        // Warmth (spec §7)
        public final ModConfigSpec.BooleanValue warmthEnabled;
        public final ModConfigSpec.DoubleValue warmthDrainMultiplier;
        public final ModConfigSpec.IntValue cozyRegenerationSeconds;
        // Winter skills
        public final ModConfigSpec.BooleanValue skillsEnabled;
        public final ModConfigSpec.DoubleValue skillPriceMultiplier;
        // The Buried
        public final ModConfigSpec.BooleanValue buriedEnabled;
        public final ModConfigSpec.DoubleValue buriedMinutes;
        // Snowballs to the head
        public final ModConfigSpec.BooleanValue pranksEnabled;
        public final ModConfigSpec.DoubleValue prankMinutes;
        // Lucky gifts (spec §5.8)
        public final ModConfigSpec.IntValue giftGoodWeight;
        public final ModConfigSpec.IntValue giftGoofyWeight;
        public final ModConfigSpec.IntValue giftHostileWeight;
        // Aurora Slots (spec §6)
        public final ModConfigSpec.DoubleValue slotsBust;
        public final ModConfigSpec.DoubleValue slotsSmall;
        public final ModConfigSpec.DoubleValue slotsMedium;
        public final ModConfigSpec.DoubleValue slotsBig;
        public final ModConfigSpec.DoubleValue slotsJackpotDiamond;
        public final ModConfigSpec.DoubleValue slotsJackpotEmerald;
        public final ModConfigSpec.BooleanValue broadcastJackpots;
        // Frost King (spec §15)
        public final ModConfigSpec.IntValue frostKingBaseHealth;
        public final ModConfigSpec.IntValue frostKingHealthPerExtraPlayer;
        public final ModConfigSpec.IntValue frostKingScalingRadius;
        public final ModConfigSpec.DoubleValue frostKingShieldReduction;
        // Santa's Cloud Realm (spec §13)
        public final ModConfigSpec.IntValue voidUpdraftY;
        public final ModConfigSpec.IntValue voidUpdraftDamageHearts;
        public final ModConfigSpec.DoubleValue cloudFallDamageReduction;
        // Frozen Nether (spec §11)
        public final ModConfigSpec.BooleanValue freezeSurfaceLavaSeas;
        public final ModConfigSpec.DoubleValue netherCold;
        public final ModConfigSpec.DoubleValue flashFreezeSeconds;
        // Liberation (spec §16)
        public final ModConfigSpec.IntValue celebrationNights;

        Server(ModConfigSpec.Builder b) {
            b.comment("Nighttime blizzard engine").push("blizzard");
            graceDays = b.comment("Days of calm 'grace & wonder' before the escalation begins.")
                .defineInRange("graceDays", 3, 0, 100);
            cursedBlizzardNightChance = b.comment("Chance that a night becomes a blizzard while the world is CURSED_WINTER (after the grace days).")
                .defineInRange("cursedBlizzardNightChance", 0.72, 0.0, 1.0);
            liberatedBlizzardNightChance = b.comment("Chance of a (scenic, harmless) blizzard night after the Frost King falls.")
                .defineInRange("liberatedBlizzardNightChance", 0.065, 0.0, 1.0);
            blizzardSpawnMaxLight = b.comment("Ice Legion can spawn during blizzards up to this block light level (vanilla monsters: 0).")
                .defineInRange("blizzardSpawnMaxLight", 11, 0, 15);
            daytimePatrolsAfterGrace = b.comment("Ice Legion patrols roam overcast days after the grace period.")
                .define("daytimePatrolsAfterGrace", true);
            villageRaids = b.comment("In some stormy nights the Legion marches on a village somebody has lived in for a while.")
                .define("villageRaids", true);
            villageRaidChance = b.comment("Chance of such a raid per stormy night, once a village is due for one.")
                .defineInRange("villageRaidChance", 0.2, 0.0, 1.0);
            villageRaidStayDays = b.comment("How many days somebody has to have spent in a village before it can be raided.")
                .defineInRange("villageRaidStayDays", 1.0, 0.0, 100.0);
            villageRaidGapDays = b.comment("Days between two raids on the same village.")
                .defineInRange("villageRaidGapDays", 5, 0, 1000);
            b.pop();

            b.comment("Warmth & frostbite").push("warmth");
            warmthEnabled = b.define("enabled", true);
            warmthDrainMultiplier = b.comment("Multiplier applied to all warmth loss.")
                .defineInRange("drainMultiplier", 1.0, 0.0, 10.0);
            cozyRegenerationSeconds = b.comment("Duration of Cozy Regeneration from Hot Cocoa Springs.")
                .defineInRange("cozyRegenerationSeconds", 60, 0, 3600);
            b.pop();

            b.comment("Winter skills, learned for experience levels in the inventory").push("skills");
            skillsEnabled = b.define("enabled", true);
            skillPriceMultiplier = b.comment("Multiplier applied to the price of every skill, which is counted in levels.")
                .defineInRange("priceMultiplier", 1.0, 0.0, 10.0);
            b.pop();

            b.comment("The Buried, who dig themselves out behind people's backs in camps, labyrinths, crypts and the frozen Nether").push("buried");
            buriedEnabled = b.define("enabled", true);
            buriedMinutes = b.comment("Minutes a player spends in such places, on average, between two visits.")
                .defineInRange("minutesBetweenVisits", 8.0, 0.1, 1000.0);
            b.pop();

            b.comment("Goblins who sneak up on players for a laugh").push("pranks");
            pranksEnabled = b.define("enabled", true);
            prankMinutes = b.comment("Minutes a player spends outdoors in goblin country, on average, between two snowballs to the head.")
                .defineInRange("minutesBetweenPranks", 20.0, 0.1, 1000.0);
            b.pop();

            b.comment("Lucky Gift outcome weights").push("gifts");
            giftGoodWeight = b.defineInRange("goodWeight", 55, 0, 1000);
            giftGoofyWeight = b.defineInRange("goofyWeight", 25, 0, 1000);
            giftHostileWeight = b.defineInRange("hostileWeight", 20, 0, 1000);
            b.pop();

            b.comment("Aurora Slots payout table (percent). Bust/Small/Medium/Big are shared; the jackpot depends on the wager.").push("slots");
            slotsBust = b.defineInRange("bust", 35.0, 0.0, 100.0);
            slotsSmall = b.defineInRange("small", 35.0, 0.0, 100.0);
            slotsMedium = b.defineInRange("medium", 20.0, 0.0, 100.0);
            slotsBig = b.defineInRange("big", 8.5, 0.0, 100.0);
            slotsJackpotDiamond = b.defineInRange("megaJackpotDiamondSpin", 1.5, 0.0, 100.0);
            slotsJackpotEmerald = b.defineInRange("megaJackpotEmeraldSpin", 0.3, 0.0, 100.0);
            broadcastJackpots = b.define("broadcastJackpots", true);
            b.pop();

            b.push("outposts");
            ballistaRange = b.defineInRange("ballistaRange", 44, 8, 80);
            trapCooldown = b.defineInRange("trapCooldownTicks", 60, 12, 1200);
            iceWeaponBonus = b.defineInRange("iceWeaponBonus", 4.0, 0.0, 30.0);
            b.pop();

            b.comment("The Frost King").push("frostKing");
            frostKingBaseHealth = b.defineInRange("baseHealth", 500, 1, 100000);
            frostKingHealthPerExtraPlayer = b.defineInRange("healthPerExtraPlayer", 225, 0, 100000);
            frostKingScalingRadius = b.comment("Players within this many blocks count toward health scaling.")
                .defineInRange("scalingRadius", 64, 8, 512);
            frostKingShieldReduction = b.comment("Phase 2 Permafrost Aegis damage reduction while any pylon stands.")
                .defineInRange("shieldReduction", 0.90, 0.0, 1.0);
            b.pop();

            b.comment("Santa's Cloud Realm").push("cloudRealm");
            voidUpdraftY = b.comment("Falling below this Y triggers the co-op safety updraft.")
                .defineInRange("voidUpdraftY", 10, -64, 128);
            voidUpdraftDamageHearts = b.defineInRange("voidUpdraftDamageHearts", 3, 0, 20);
            cloudFallDamageReduction = b.defineInRange("cloudFallDamageReduction", 0.75, 0.0, 1.0);
            b.pop();

            b.comment("Frozen Nether").push("nether");
            freezeSurfaceLavaSeas = b.comment("Crust the wide lava seas (Y = 31) with cracked obsidian and packed ice in newly generated chunks. Underground pockets stay molten.")
                .define("freezeSurfaceLavaSeas", false);
            netherCold = b.comment("Warmth lost per second in the Frozen Nether, before clothing.")
                .defineInRange("coldPerSecond", 0.2, 0.0, 10.0);
            flashFreezeSeconds = b.comment("How long an Ice Blaze's hit freezes a player without winter clothing.")
                .defineInRange("flashFreezeSeconds", 5.5, 0.5, 30.0);
            b.pop();

            b.comment("Liberation celebration").push("liberation");
            celebrationNights = b.defineInRange("celebrationNights", 3, 0, 30);
            b.pop();
        }
    }

    public static final class Client {
        public final ModConfigSpec.DoubleValue blizzardFogIntensity;
        public final ModConfigSpec.BooleanValue frostVignette;
        public final ModConfigSpec.BooleanValue showWarmthMeter;

        Client(ModConfigSpec.Builder b) {
            blizzardFogIntensity = b.comment("Scales blizzard whiteout fog (1.0 = as designed).")
                .defineInRange("blizzardFogIntensity", 1.0, 0.1, 1.5);
            frostVignette = b.define("frostVignette", true);
            showWarmthMeter = b.define("showWarmthMeter", true);
        }
    }
}
