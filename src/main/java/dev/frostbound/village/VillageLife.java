package dev.frostbound.village;

import dev.frostbound.Frostbound;
import dev.frostbound.citadel.Advances;
import dev.frostbound.core.FrostboundCommands;
import dev.frostbound.core.ServerTasks;
import dev.frostbound.gift.Carol;
import dev.frostbound.survival.BlizzardManager;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;

/**
 * What villagers do when nobody trades with them. Children come after a lollipop and never forget who gave it to them, on some evenings a few people stand under the tree and hum, and whoever is well
 * liked gets something small thrown at them. Nothing of it is announced.
 */
public final class VillageLife {
    /** What a child will follow anybody for. */
    public static final TagKey<Item> SWEETS = TagKey.create(Registries.ITEM, Frostbound.id("villager_child_treats"));
    private static final TagKey<net.minecraft.world.level.block.Block> DRESSED = TagKey.create(Registries.BLOCK, Frostbound.id("festive_leaves"));
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Frostbound.MODID);
    private static final DeferredHolder<SoundEvent, SoundEvent> HUM_LOW = hum("low"), HUM_HIGH = hum("high");
    /** The notes the two recordings were hummed at. */
    private static final int LOW = 50, HIGH = 60;
    private static final int DAY = 24000;

    private static final String FRIEND = "frostbound:friend", THANKS = "frostbound:thanks_at", TREAT = "frostbound:last_treat", LICKS = "frostbound:licks_until", PRESENT = "frostbound:last_present";
    private static final Map<Villager, Concert> SINGERS = new WeakHashMap<>();
    private static final Map<Villager, Player> GIVERS = new WeakHashMap<>();
    private static final Map<BlockPos, Long> SUNG = new HashMap<>();

    private static DeferredHolder<SoundEvent, SoundEvent> hum(String voice) { return SOUNDS.register("entity.villager.hum_" + voice, () -> SoundEvent.createVariableRangeEvent(Frostbound.id("entity.villager.hum_" + voice))); }

    static void init(IEventBus modBus) {
        SOUNDS.register(modBus);
        VillageLifeTests.init(modBus);
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent event) -> {
            if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Villager villager)) return;
            villager.goalSelector.addGoal(1, new Thank(villager));
            villager.goalSelector.addGoal(2, new Follow(villager));
            villager.goalSelector.addGoal(1, new Sing(villager));
            villager.goalSelector.addGoal(1, new Give(villager));
        });
        NeoForge.EVENT_BUS.addListener(VillageLife::onTreat);
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level && level.getGameTime() % 100 == 0) evening(level);
        });
    }

    private static ResourceKey<LootTable> table(String name) { return ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id("gameplay/" + name)); }

    private static boolean free(Villager v) { return v.isAlive() && !v.isSleeping() && !v.isTrading() && !v.getBrain().isActive(Activity.PANIC) && !v.getBrain().isActive(Activity.HIDE) && !v.getBrain().isActive(Activity.RAID); }

    private static boolean likes(Player player) { return player.getMainHandItem().is(SWEETS) || player.getOffhandItem().is(SWEETS); }

    // ---------------------------------------------------------------------------------------------------- children
    /** One lollipop a day. Whoever gives it is a friend, and friends are given something, a little later. */
    private static void onTreat(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getEntity().getItemInHand(event.getHand());
        if (!(event.getTarget() instanceof Villager child) || !child.isBaby() || child.isSleeping() || !stack.is(SWEETS)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!(child.level() instanceof ServerLevel level)) return;
        treat(level, child, event.getEntity(), stack);
    }

    static boolean treat(ServerLevel level, Villager child, Player from, ItemStack stack) {
        var data = child.getPersistentData();
        long now = level.getGameTime();
        if (now < data.getLongOr(TREAT, -DAY) + DAY) {                                                // had one today, and is honest about it
            child.setUnhappyCounter(40);
            child.playSound(SoundEvents.VILLAGER_NO, 1, child.getVoicePitch());
            return false;
        }
        ItemStack one = stack.copyWithCount(1);
        stack.consume(1, from);
        child.setItemSlot(EquipmentSlot.OFFHAND, one);                                                // drawn by LollipopLayer
        child.setDropChance(EquipmentSlot.OFFHAND, 0);
        data.putLong(TREAT, now);
        data.putLong(LICKS, now + 700);
        data.putString(FRIEND, from.getUUID().toString());
        data.putLong(THANKS, now + 900 + child.getRandom().nextInt(1500));
        child.getGossips().add(from.getUUID(), GossipType.MINOR_POSITIVE, 5);
        child.playSound(SoundEvents.VILLAGER_YES, 1, child.getVoicePitch());
        child.getJumpControl().jump();
        if (from instanceof ServerPlayer friend) Advances.grant(List.of(friend), "sweet_talk");
        level.broadcastEntityEvent(child, (byte) 12);
        return true;
    }

    /** As a cow comes after wheat. */
    private static final class Follow extends Goal {
        private final Villager child;
        private @Nullable Player leader;

        Follow(Villager child) { this.child = child; }

        @Override
        public boolean canUse() {
            if (child.getOffhandItem().is(SWEETS) && child.level().getGameTime() > child.getPersistentData().getLongOr(LICKS, 0)) {
                child.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
                child.playSound(SoundEvents.GENERIC_EAT.value(), 0.6F, 1.4F);
            }
            if (!child.isBaby() || !free(child)) return false;
            leader = child.level().getNearestPlayer(child.getX(), child.getY(), child.getZ(), 10, p -> p instanceof Player player && !player.isSpectator() && likes(player));
            return leader != null;
        }

        @Override public boolean canContinueToUse() { return leader != null && leader.isAlive() && likes(leader) && child.distanceToSqr(leader) < 144 && free(child); }

        @Override public void tick() { if (leader != null) BehaviorUtils.setWalkAndLookTargetMemories(child, leader, 0.7F, 2); }

        @Override public void stop() { leader = null; }
    }

    /** A drawing, a flower, a very good stick. */
    private static final class Thank extends Goal {
        private final Villager child;
        private @Nullable Player friend;

        Thank(Villager child) { this.child = child; }

        @Override
        public boolean canUse() {
            var data = child.getPersistentData();
            long due = data.getLongOr(THANKS, 0);
            if (due == 0 || child.level().getGameTime() < due || !free(child)) return false;
            friend = child.level().getPlayerByUUID(UUID.fromString(data.getStringOr(FRIEND, new UUID(0, 0).toString())));
            return friend != null && !friend.isSpectator() && child.distanceToSqr(friend) < 256;
        }

        @Override public boolean canContinueToUse() { return friend != null && friend.isAlive() && child.distanceToSqr(friend) < 400 && free(child) && child.getPersistentData().getLongOr(THANKS, 0) != 0; }

        @Override
        public void tick() {
            if (friend == null || !(child.level() instanceof ServerLevel level)) return;
            BehaviorUtils.setWalkAndLookTargetMemories(child, friend, 0.7F, 2);
            if (child.distanceToSqr(friend) > 9 || !child.hasLineOfSight(friend)) return;
            Player to = friend;
            child.dropFromGiftLootTable(level, table("childs_thanks"), (l, stack) -> BehaviorUtils.throwItem(child, stack, to.position()));
            child.playSound(SoundEvents.VILLAGER_CELEBRATE, 1, child.getVoicePitch());
            level.broadcastEntityEvent(child, (byte) 14);
            child.getPersistentData().remove(THANKS);
            child.getPersistentData().remove(FRIEND);
        }

        @Override public void stop() { friend = null; }
    }

    // ---------------------------------------------------------------------------------------------------- evenings
    private static void evening(ServerLevel level) {
        long time = BlizzardManager.timeOfDay(level.getServer()), day = level.getGameTime() / DAY;
        boolean carols = time >= 12100 && time < 13000, presents = time >= 9500 && time < 12000;
        if (!carols && !presents || BlizzardManager.isActive(level.getServer()) || level.dimensionType().hasCeiling()) return;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) continue;
            if (presents && fair(level.getSeed() ^ player.getUUID().getLeastSignificantBits(), day, 3) && player.getPersistentData().getLongOr(PRESENT, -1) != day) present(level, player, day);
            if (!carols) continue;
            BlockPos bell = level.getPoiManager().findClosest(kind -> kind.is(PoiTypes.MEETING), player.blockPosition(), 48, PoiManager.Occupancy.ANY).orElse(null);
            if (bell == null || SUNG.getOrDefault(bell, -1L) == day || !fair(level.getSeed() ^ bell.asLong(), day, 2)) continue;
            SUNG.keySet().removeIf(b -> SUNG.get(b) < day);
            if (gather(level, bell, player) != null) SUNG.put(bell, day);
        }
    }

    /** For operators who do not want to wait for the evening. */
    public static Component now(ServerPlayer player, boolean carols) {
        ServerLevel level = player.level();
        if (!carols) return FrostboundCommands.text(present(level, player, -2) ? "present.start" : "present.none");
        BlockPos bell = level.getPoiManager().findClosest(kind -> kind.is(PoiTypes.MEETING), player.blockPosition(), 48, PoiManager.Occupancy.ANY).orElse(null);
        if (bell == null) return FrostboundCommands.text("carols.none");
        return FrostboundCommands.text(gather(level, bell, player) != null ? "carols.start" : "carols.few");
    }

    /** One day in so many, and always the same ones. */
    private static boolean fair(long who, long day, int of) { return RandomSource.create(who * 31 + day * 0x9E3779B97F4A7C15L).nextInt(of) == 0; }

    /** Somebody who thinks well of them has something in their pocket. */
    static boolean present(ServerLevel level, ServerPlayer player, long day) {
        for (Villager villager : level.getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(12, 5, 12), v -> !v.isBaby() && free(v) && !GIVERS.containsKey(v) && !SINGERS.containsKey(v))) {
            if (villager.getPlayerReputation(player) < 10 || !villager.hasLineOfSight(player)) continue;
            GIVERS.put(villager, player);
            player.getPersistentData().putLong(PRESENT, day);
            return true;
        }
        return false;
    }

    private static final class Give extends Goal {
        private final Villager villager;
        private int patience;

        Give(Villager villager) { this.villager = villager; }

        @Override public boolean canUse() { return GIVERS.containsKey(villager); }

        @Override public void start() { patience = 400; }

        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void tick() {
            Player to = GIVERS.get(villager);
            if (to == null || !to.isAlive() || to.level() != villager.level() || !free(villager) || --patience < 0) {
                GIVERS.remove(villager);
                return;
            }
            BehaviorUtils.setWalkAndLookTargetMemories(villager, to, 0.6F, 3);
            if (villager.distanceToSqr(to) > 20 || patience > 370 || !(villager.level() instanceof ServerLevel level)) return;
            villager.dropFromGiftLootTable(level, table("village_present"), (l, stack) -> BehaviorUtils.throwItem(villager, stack, to.position()));
            villager.playSound(SoundEvents.VILLAGER_YES, 1, villager.getVoicePitch());
            level.broadcastEntityEvent(villager, (byte) 14);
            GIVERS.remove(villager);
        }
    }

    // ---------------------------------------------------------------------------------------------------- carols
    /** A few people, a place for each of them, and a tune. */
    static final class Concert {
        final List<Villager> singers;
        final List<BlockPos> places;
        final Vec3 heart;
        long over;
        boolean begun;

        Concert(List<Villager> singers, List<BlockPos> places, Vec3 heart, long over) {
            this.singers = singers;
            this.places = places;
            this.heart = heart;
            this.over = over;
        }

        private boolean there(Villager v) { return v.isAlive() && SINGERS.get(v) == this && v.blockPosition().closerThan(places.get(singers.indexOf(v)), 2.6); }

        long arrived() { return singers.stream().filter(this::there).count(); }

        /** They begin when everybody is there, or when nobody wants to wait any longer. */
        void wait(ServerLevel level, int left) {
            long here = arrived();
            if (here == singers.size() || left <= 0 && here >= 2) begin(level);
            else if (left <= 0) singers.forEach(SINGERS::remove);
            else ServerTasks.schedule(20, () -> wait(level, left - 1));
        }

        private void begin(ServerLevel level) {
            begun = true;
            Carol carol = Carol.values()[level.getRandom().nextInt(Carol.values().length)];
            over = level.getGameTime() + carol.length + 40;
            for (Carol.Note note : carol.notes) ServerTasks.schedule(20 + note.tick(), () -> {
                int tone = note.pitch() - 12;
                boolean low = tone < 55;
                float speed = (float) Math.pow(2, (tone - (low ? LOW : HIGH)) / 12.0);
                for (Villager singer : singers) if (there(singer)) {
                    // nobody is exactly in tune, and nobody minds
                    float own = 1 + ((singer.getId() & 7) - 3.5F) * 0.0012F;
                    level.playSound(null, singer.getX(), singer.getEyeY(), singer.getZ(), (low ? HUM_LOW : HUM_HIGH).get(), SoundSource.NEUTRAL, 0.7F, speed * own);
                }
                Villager one = singers.get(Math.floorMod(note.tick(), singers.size()));
                if (there(one)) level.sendParticles(ParticleTypes.NOTE, one.getX(), one.getEyeY() + 0.7, one.getZ(), 0, Math.clamp((note.pitch() - 54) / 24.0, 0.0, 1.0), 0, 0, 1);
            });
            ServerTasks.schedule(20 + carol.length + 30, () -> singers.forEach(SINGERS::remove));
        }
    }

    private static final class Sing extends Goal {
        private final Villager villager;

        Sing(Villager villager) {
            this.villager = villager;
            setFlags(EnumSet.noneOf(Flag.class));
        }

        @Override public boolean canUse() { return SINGERS.containsKey(villager); }

        @Override
        public void tick() {
            Concert concert = SINGERS.get(villager);
            if (concert == null) return;
            if (!free(villager) || villager.level().getGameTime() > concert.over) {
                SINGERS.remove(villager);
                return;
            }
            var brain = villager.getBrain();
            brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(concert.places.get(concert.singers.indexOf(villager)), 0.6F, 0));
            Player listener = villager.level().getNearestPlayer(villager, 12);
            if (listener != null) BehaviorUtils.lookAtEntity(villager, listener);
            else brain.setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(concert.heart.add(villager.position().subtract(concert.heart).scale(3))));
        }
    }

    /** Up to five who are still up, in half a circle with their backs to the tree, on the side where somebody listens. */
    static @Nullable Concert gather(ServerLevel level, BlockPos bell, Player listener) {
        List<Villager> folk = new ArrayList<>(level.getEntitiesOfClass(Villager.class, new AABB(bell).inflate(44, 12, 44), v -> !v.isBaby() && free(v) && !SINGERS.containsKey(v) && !GIVERS.containsKey(v)));
        if (folk.size() < 3) return null;
        BlockPos tree = tree(level, bell);
        Vec3 heart = Vec3.atBottomCenterOf(tree == null ? bell : tree);
        folk.sort(java.util.Comparator.comparingDouble(v -> v.distanceToSqr(heart)));
        double toward = Math.atan2(listener.getZ() - heart.z, listener.getX() - heart.x);
        // houses and the crowns of other trees stand round every square: what lies low is the ground
        int[] heights = java.util.stream.IntStream.range(0, 24).map(k -> ground(level, heart, k * Math.PI / 12, k % 2 == 0 ? 8 : 11).getY()).sorted().toArray();
        int floor = heights[6];
        List<BlockPos> places = null;
        for (int many = Math.min(5, folk.size()); many > 2 && places == null; many--) for (double turn = 0; turn < 2.5 && places == null; turn += 0.25) for (double far = tree == null ? 3 : 4.5; far < 12 && places == null; far += 0.5) {
            places = row(level, heart, floor, toward + turn, far, many);
            if (places == null) places = row(level, heart, floor, toward - turn, far, many);
        }
        if (places == null) return null;
        List<Villager> singers = List.copyOf(folk.subList(0, places.size()));
        Concert concert = new Concert(singers, places, heart, level.getGameTime() + 1200);
        singers.forEach(v -> SINGERS.put(v, concert));
        concert.wait(level, 35);
        return concert;
    }

    private static BlockPos ground(ServerLevel level, Vec3 heart, double angle, double far) {
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, BlockPos.containing(heart.x + Math.cos(angle) * far, 0, heart.z + Math.sin(angle) * far));
    }

    /** Room for so many in one bow, all on the same ground: not on a hedge, not on a roof, not under the lowest branches. */
    private static @Nullable List<BlockPos> row(ServerLevel level, Vec3 heart, int floor, double toward, double far, int many) {
        List<BlockPos> places = new ArrayList<>();
        for (int k = 0; k < many; k++) {
            BlockPos p = ground(level, heart, toward + (k - (many - 1) / 2.0) * 1.7 / far, far);
            var under = level.getBlockState(p.below());
            if (Math.abs(p.getY() - floor) > 1 || under.is(BlockTags.LEAVES) || under.is(BlockTags.FENCES) || !under.getFluidState().isEmpty() || places.contains(p)) return null;
            places.add(p);
        }
        return places;
    }

    /** The tree with the lights and the ornaments on it, wherever in the village it stands. Where there is none, the highest one close to the bell: its leaves reach at least six blocks up. */
    private static @Nullable BlockPos tree(ServerLevel level, BlockPos bell) {
        BlockPos dressed = null, plain = null;
        for (int dx = -40; dx <= 40; dx++) for (int dz = -40; dz <= 40; dz++) {
            BlockPos at = bell.offset(dx, 0, dz);
            if (!level.isLoaded(at)) continue;
            BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, at).below();
            if (top.getY() < bell.getY() + 6) continue;
            boolean near = Math.max(Math.abs(dx), Math.abs(dz)) <= 28;
            for (int down = 0; down < 5; down++) {
                var state = level.getBlockState(top.below(down));
                if (state.is(DRESSED)) {
                    if (dressed == null || top.getY() > dressed.getY()) dressed = top;
                } else if (near && down < 3 && state.is(BlockTags.LEAVES) && (plain == null || top.getY() > plain.getY())) plain = top;
            }
        }
        BlockPos best = dressed != null ? dressed : plain;
        return best == null ? null : best.atY(bell.getY());
    }

    private VillageLife() {}
}
