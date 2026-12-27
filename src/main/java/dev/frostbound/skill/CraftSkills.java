package dev.frostbound.skill;

import dev.frostbound.Frostbound;
import dev.frostbound.core.ServerTasks;
import dev.frostbound.entity.MobSounds;
import dev.frostbound.keeper.IceBound;
import dev.frostbound.registry.ModBlocks;
import dev.frostbound.registry.ModItems;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jspecify.annotations.Nullable;

/** Handcraft: breaking, building, sweets and clockwork. Presents ask {@link Skills} themselves. */
public final class CraftSkills {
    /** What the sweet tooth is for, and what a monster stops for. */
    static final TagKey<Item> COMFORT_FOOD = TagKey.create(Registries.ITEM, Frostbound.id("comfort_food")), SWEETS = TagKey.create(Registries.ITEM, Frostbound.id("sweets"));
    /** What a steady hand takes off in one piece. */
    static final TagKey<Block> BREAKS_WHOLE = TagKey.create(Registries.BLOCK, Frostbound.id("breaks_whole"));
    private static final double SMELLS = 8.0, BITES = 1.6;
    private static final int SWEET_LASTS = 240, BRIBE_REST = 1000;
    static final int WOUND_UP = 5 * 60 * 20, TOYS = 3;

    private record Wind(UUID by, long until) {}

    private static final Map<AbstractGolem, Wind> WOUND = new WeakHashMap<>();

    private CraftSkills() {}

    static void install(IEventBus bus) {
        bus.addListener(CraftSkills::dig);
        bus.addListener(CraftSkills::findStar);
        bus.addListener(CraftSkills::wholePieces);
        bus.addListener(CraftSkills::eat);
        bus.addListener(CraftSkills::build);
        bus.addListener(CraftSkills::onGolem);
        bus.addListener((ItemTossEvent event) -> {
            if (event.getPlayer() instanceof ServerPlayer player && event.getEntity().getItem().is(SWEETS) && Skills.has(player, WinterSkill.SWEET_BRIBE)) tempt(player.level(), event.getEntity(), null, SWEET_LASTS);
        });
        bus.addListener((PlayerTickEvent.Post event) -> { if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 10 == 0) lead(player); });
    }

    // ---------------------------------------------------------------------------------------------------- breaking
    /** Asked on both sides: the client draws the cracks. */
    private static void dig(PlayerEvent.BreakSpeed event) {
        float share = Skills.share(event.getEntity(), WinterSkill.QUICK_HANDS);
        if (share > 0.0F && (SkillEffects.wintry(event.getState()) || event.getState().is(BlockTags.ORES))) event.setNewSpeed(event.getNewSpeed() * (1.0F + share));
    }

    private static void findStar(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof ServerPlayer player)) return;
        if (!event.getState().is(ModBlocks.AURORA_STAR_ORE.get()) && !event.getState().is(ModBlocks.DEEPSLATE_AURORA_STAR_ORE.get())) return;
        if (event.getLevel().getRandom().nextFloat() >= Skills.share(player, WinterSkill.STAR_FINDER)) return;
        for (ItemEntity drop : event.getDrops()) {
            if (!drop.getItem().is(ModItems.RAW_AURORA_STAR.get())) continue;
            ItemStack more = drop.getItem().copy();
            more.grow(1);
            drop.setItem(more);
            return;
        }
    }

    /** What the tool would have left with Silk Touch on it. Ice leaves no water behind either. */
    private static void wholePieces(BlockDropsEvent event) {
        BlockState state = event.getState();
        if (!(event.getBreaker() instanceof ServerPlayer player) || !state.is(BREAKS_WHOLE) || !Skills.has(player, WinterSkill.STEADY_HAND)) return;
        ServerLevel level = event.getLevel();
        BlockPos pos = event.getPos().immutable();
        ItemStack silk = event.getTool().isEmpty() ? new ItemStack(Items.IRON_PICKAXE) : event.getTool().copy();
        silk.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        List<ItemStack> whole = Block.getDrops(state, level, pos, event.getBlockEntity(), player, silk);
        if (whole.isEmpty()) return;
        event.getDrops().clear();
        event.setDroppedExperience(0);
        for (ItemStack stack : whole) {
            ItemEntity drop = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, stack);
            drop.setDefaultPickUpDelay();
            event.getDrops().add(drop);
        }
        if (state.is(BlockTags.ICE)) ServerTasks.schedule(1, () -> { if (level.getBlockState(pos).is(Blocks.WATER) && level.getFluidState(pos).isSource()) level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()); });
    }

    // ---------------------------------------------------------------------------------------------------- building
    private static void build(BlockEvent.EntityPlaceEvent event) {
        BlockState placed = event.getPlacedBlock();
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isShiftKeyDown() || !SkillEffects.wintry(placed) || !Skills.has(player, WinterSkill.SNOW_MASON)) return;
        if (!placed.isCollisionShapeFullBlock(player.level(), event.getPos())) return;
        raise(player, placed, event.getPos().immutable(), WinterSkill.SNOW_MASON.worth);
    }

    /** One after the other, as long as there is room above and another block in the hand. */
    private static void raise(ServerPlayer player, BlockState state, BlockPos below, int left) {
        ServerLevel level = player.level();
        ServerTasks.schedule(3, () -> {
            BlockPos pos = below.above();
            if (!player.isAlive() || player.level() != level || !level.getBlockState(below).is(state.getBlock()) || !level.isInWorldBounds(pos) || !level.mayInteract(player, pos)) return;
            if (!level.getBlockState(pos).canBeReplaced() || !level.isUnobstructed(state, pos, CollisionContext.empty())) return;
            ItemStack held = ItemStack.EMPTY;
            for (InteractionHand hand : InteractionHand.values()) if (held.isEmpty() && player.getItemInHand(hand).is(state.getBlock().asItem())) held = player.getItemInHand(hand);
            if (held.isEmpty()) return;
            held.consume(1, player);
            level.setBlockAndUpdate(pos, state);
            state.getSoundsAsHolder(level).flatMap(s -> s.value().placeSound()).ifPresent(s -> level.playSound(null, pos, s.value(), SoundSource.BLOCKS, 0.9F, 0.9F + 0.1F * left));
            if (left > 1) raise(player, state, pos, left - 1);
        });
    }

    // ------------------------------------------------------------------------------------------------------ sweets
    private static void eat(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !event.getItem().is(COMFORT_FOOD)) return;
        var food = event.getItem().get(DataComponents.FOOD);
        float more = food == null ? 0.0F : food.nutrition() * Skills.share(player, WinterSkill.SWEET_TOOTH);
        int whole = (int) (more + player.getRandom().nextFloat());      // a small lollipop is worth so little that only some of them give more
        if (whole > 0) player.getFoodData().eat(whole, 0.3F);
    }

    /** The nearest monster that smells it leaves everything and eats it. One sweet, one monster. */
    private static void tempt(ServerLevel level, ItemEntity sweet, @Nullable Mob guest, int left) {
        ServerTasks.schedule(5, () -> {
            if (left <= 0 || !sweet.isAlive() || sweet.level() != level) return;
            Mob now = guest != null && guest.isAlive() && Tricks.busy(guest) ? guest : null;
            if (now == null && guest == null) {
                now = level.getEntitiesOfClass(Mob.class, sweet.getBoundingBox().inflate(SMELLS), Tricks::falls).stream().min(Comparator.comparingDouble(m -> m.distanceToSqr(sweet))).orElse(null);
                if (now != null) Tricks.play(now, Math.min(left, 100), BRIBE_REST, true);
            } else if (now == null) return;                              // somebody has hit it on the way
            if (now != null) {
                double reach = BITES + now.getBbWidth() / 2;
                if (now.distanceToSqr(sweet) <= reach * reach) { devour(level, now, sweet); return; }
                now.getNavigation().moveTo(sweet, 1.15);
            }
            tempt(level, sweet, now, left - 5);
        });
    }

    private static void devour(ServerLevel level, Mob guest, ItemEntity sweet) {
        ItemStack rest = sweet.getItem().copy(), bite = rest.split(1);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(bite)), guest.getX(), guest.getEyeY() - 0.2, guest.getZ(), 12, 0.2, 0.2, 0.2, 0.05);
        level.playSound(null, guest.blockPosition(), SoundEvents.GENERIC_EAT.value(), guest.getSoundSource(), 1.0F, 0.8F);
        if (rest.isEmpty()) sweet.discard();
        else sweet.setItem(rest);
        Tricks.play(guest, 20 * WinterSkill.SWEET_BRIBE.worth, BRIBE_REST, true);
    }

    // --------------------------------------------------------------------------------------------------- clockwork
    /** Answered on both sides, so that the hand moves at once. */
    private static void onGolem(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof AbstractGolem golem) || golem instanceof Enemy || !golem.isAlive() || IceBound.holds(golem)) return;
        if (!event.getItemStack().is(ModItems.CLOCKWORK_SCRAP.get()) || event.getEntity().isSpectator() || !Skills.has(event.getEntity(), WinterSkill.TOYMAKER)) return;
        if (event.getEntity() instanceof ServerPlayer player) wind(player, golem, event.getItemStack());
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    private static void wind(ServerPlayer player, AbstractGolem golem, ItemStack scrap) {
        ServerLevel level = player.level();
        long now = level.getGameTime();
        scrap.consume(1, player);
        golem.heal(golem.getMaxHealth() / 4.0F);
        WOUND.put(golem, new Wind(player.getUUID(), now + WOUND_UP));
        // the one that was wound up first stands still when there are too many
        while (toys(player).size() > TOYS) WOUND.remove(toys(player).stream().min(Comparator.comparingLong(g -> WOUND.get(g).until)).orElseThrow());
        level.sendParticles(ParticleTypes.WAX_ON, golem.getX(), golem.getY(0.6), golem.getZ(), 10, golem.getBbWidth() / 2, golem.getBbHeight() / 4, golem.getBbWidth() / 2, 0.0);
        level.playSound(null, golem.blockPosition(), MobSounds.CLOCKWORK_WIND.get(), SoundSource.NEUTRAL, 1.0F, 1.2F);
    }

    static List<AbstractGolem> toys(Player player) {
        long now = player.level().getGameTime();
        WOUND.entrySet().removeIf(e -> !e.getKey().isAlive() || e.getValue().until <= now && !runDown(e.getKey()));
        return WOUND.entrySet().stream().filter(e -> e.getValue().by.equals(player.getUUID()) && e.getKey().level() == player.level()).map(Map.Entry::getKey).toList();
    }

    /** Always false: it is not wound up any more. */
    private static boolean runDown(AbstractGolem golem) {
        golem.level().playSound(null, golem.blockPosition(), MobSounds.CLOCKWORK_WIND.get(), SoundSource.NEUTRAL, 0.7F, 0.6F);
        return false;
    }

    static boolean woundUp(LivingEntity golem) {
        Wind wind = golem instanceof AbstractGolem ? WOUND.get(golem) : null;
        return wind != null && golem.level().getGameTime() < wind.until;
    }

    private static void lead(ServerPlayer player) {
        if (WOUND.isEmpty()) return;
        for (AbstractGolem golem : toys(player)) {
            LivingEntity foe = foe(player.getLastHurtMob()) ? player.getLastHurtMob() : foe(player.getLastHurtByMob()) ? player.getLastHurtByMob() : null;
            if (golem.getTarget() == null && foe != null && foe.distanceToSqr(golem) < 24 * 24) golem.setTarget(foe);
            if (golem.getTarget() == null && golem.distanceToSqr(player) > 5 * 5) golem.getNavigation().moveTo(player, 1.25);
        }
    }

    private static boolean foe(@Nullable LivingEntity one) { return one instanceof Enemy && one.isAlive(); }
}
