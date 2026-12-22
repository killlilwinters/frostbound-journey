package dev.frostbound.citadel;

import dev.frostbound.core.FrostboundServerEvents;
import dev.frostbound.core.FrostboundWorldData;
import dev.frostbound.registry.ModAttachments;
import dev.frostbound.registry.ModEffects;
import dev.frostbound.survival.BlizzardManager;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The world after the curse (spec section 16). The news breaks when the first hero comes home to the Overworld; from then
 * on the villages light up the sky for three nights, and their people sell to the heroes of the New Year at a discount.
 */
public final class Aftermath {
    /** What villagers take off the first price for a Hero of the New Year. */
    private static final double DISCOUNT = 0.2;
    private static final int[][] COLOURS = {{0xB3312C, 0xF0F0F0}, {0x3B7A3B, 0xF0F0F0}, {0xE0B040, 0xB3312C}, {0x5C8FC4, 0xF0F0F0}, {0x6FC7A4, 0x9A86C9}};

    static void init(IEventBus gameBus) {
        gameBus.addListener(Aftermath::onTravel);
        gameBus.addListener(Aftermath::onLogin);
        gameBus.addListener(Aftermath::onServerTick);
        gameBus.addListener(Aftermath::onPlayerTick);
        gameBus.addListener(Aftermath::onTrade);
    }

    // ----------------------------------------------------------------------------------------------------- the news
    private static void onTravel(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getTo() == Level.OVERWORLD) spread(event.getEntity().level().getServer());
    }

    /** Tells every player on the server, once, that the winter's curse is broken. */
    static void spread(MinecraftServer server) {
        FrostboundWorldData data = FrostboundWorldData.get(server);
        if (!data.isSantaRescued() || data.newsSpread()) return;
        data.setNewsSpread();
        List<ServerPlayer> everyone = server.getPlayerList().getPlayers();
        Advances.grant(everyone, "curse_broken");
        for (ServerPlayer player : everyone) {
            player.sendSystemMessage(Component.translatable("frostbound.liberation.news"));
            player.level().playSound(null, player.blockPosition(), CitadelSounds.CHIMES.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && FrostboundWorldData.get(player.level().getServer()).newsSpread()) {
            Advances.grant(List.of(player), "curse_broken");
        }
    }

    // ------------------------------------------------------------------------------------------------- the blessing
    static void bless(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(ModEffects.SANTAS_BLESSING, MobEffectInstance.INFINITE_DURATION, 0, true, false, true));
    }

    /** Milk and death take effects away; Santa's word stands. */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 60 == 0 && player.isAlive()
            && player.getData(ModAttachments.BLESSED) && !player.hasEffect(ModEffects.SANTAS_BLESSING)) bless(player);
    }

    // ------------------------------------------------------------------------------------------------- the villages
    private static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 0) return;
        FrostboundWorldData data = FrostboundWorldData.get(server);
        if (!data.newsSpread() || data.celebrationNightsLeft() <= 0) return;
        long time = BlizzardManager.timeOfDay(server);
        boolean night = time >= 13_000L && time < 23_000L;
        long today = FrostboundServerEvents.currentDay(server);
        if (night) {
            data.setLastCelebration(today);
            // Salvos of twelve seconds with a breath in between.
            if (server.getTickCount() / 20 % 20 < 12) celebrate(server.overworld());
        } else if (data.lastCelebration() > 0 && (today > data.lastCelebration() || time >= 23_000L)) {
            data.setLastCelebration(0);
            data.setCelebrationNightsLeft(data.celebrationNightsLeft() - 1);
        }
    }

    /** A volley over every village someone is close enough to see. Returns how many rockets went up. */
    static int celebrate(ServerLevel level) {
        Set<BlockPos> bells = new HashSet<>();
        PoiManager places = level.getPoiManager();
        for (ServerPlayer player : level.players()) {
            // Round the bell, or over the houses where nobody has hung one.
            places.findClosest(p -> p.is(PoiTypes.MEETING), player.blockPosition(), 96, PoiManager.Occupancy.ANY)
                .or(() -> places.findClosest(p -> p.is(PoiTypes.HOME), player.blockPosition(), 96, PoiManager.Occupancy.IS_OCCUPIED))
                .ifPresent(bells::add);
        }
        int up = 0;
        RandomSource random = level.getRandom();
        for (BlockPos bell : bells) {
            for (int i = 0; i < 5; i++) {
                double a = random.nextDouble() * Math.PI * 2, far = 8 + random.nextDouble() * 20;
                int x = bell.getX() + (int) (Math.cos(a) * far), z = bell.getZ() + (int) (Math.sin(a) * far);
                if (!level.hasChunk(x >> 4, z >> 4)) continue;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                level.addFreshEntity(new FireworkRocketEntity(level, x + 0.5, y + 0.2, z + 0.5, rocket(random)));
                up++;
            }
        }
        return up;
    }

    public static ItemStack rocket(RandomSource random) {
        List<FireworkExplosion> stars = new ArrayList<>();
        for (int i = 0; i < 1 + random.nextInt(2); i++) {
            int[] pair = COLOURS[random.nextInt(COLOURS.length)];
            var shape = random.nextInt(4) == 0 ? FireworkExplosion.Shape.STAR : random.nextBoolean() ? FireworkExplosion.Shape.LARGE_BALL : FireworkExplosion.Shape.SMALL_BALL;
            stars.add(new FireworkExplosion(shape, IntList.of(pair[0]), IntList.of(pair[1]), random.nextBoolean(), random.nextInt(3) == 0));
        }
        ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
        rocket.set(DataComponents.FIREWORKS, new Fireworks(2 + random.nextInt(2), stars));
        return rocket;
    }

    /** The menu opens after the villager has worked out his prices and before the player sees them. */
    private static void onTrade(PlayerContainerEvent.Open event) {
        if (!(event.getContainer() instanceof MerchantMenu) || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (!FrostboundWorldData.get(player.level().getServer()).isSantaRescued()) return;
        for (Villager villager : player.level().getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(12.0), v -> v.getTradingPlayer() == player)) {
            for (var offer : villager.getOffers()) {
                offer.addToSpecialPriceDiff(-Math.max(1, (int) Math.floor(offer.getBaseCostA().getCount() * DISCOUNT)));
            }
            player.sendOverlayMessage(Component.translatable("frostbound.liberation.hero"));
        }
    }

    private Aftermath() {}
}
