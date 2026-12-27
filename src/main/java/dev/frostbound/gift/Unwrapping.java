package dev.frostbound.gift;

import dev.frostbound.Frostbound;
import dev.frostbound.citadel.PermafrostPylon;
import dev.frostbound.citadel.WorkshopFolk;
import dev.frostbound.core.ServerTasks;
import dev.frostbound.entity.mob.LegionMob;
import dev.frostbound.keeper.IceBound;
import dev.frostbound.registry.ModAttachments;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import org.jspecify.annotations.Nullable;

/** One present in the moment it is opened: where, by whom, in which paper, and everything a surprise needs to happen. */
class Unwrapping {
    /** Whoever stands so near has seen what was in it. */
    static final double WITNESS = 24;
    /** The colors of paper and stars. White never stands between the blue and the red. */
    static final int[] COLORS = {0xD8434B, 0x4FA868, 0xE8BE48, 0x5C8FC8, 0xB07CC6, 0xE8915A};

    final ServerLevel level;
    final BlockPos pos;
    final Player player;
    final GiftTier tier;
    final RandomSource random;
    private final List<String> shown = new ArrayList<>();
    /** The variation an operator has asked for. */
    @Nullable String wanted;

    Unwrapping(ServerLevel level, BlockPos pos, Player player, GiftTier tier) {
        this.level = level;
        this.pos = pos.immutable();
        this.player = player;
        this.tier = tier;
        random = level.getRandom();
    }

    boolean gold() { return tier == GiftTier.GOLD; }

    Vec3 middle() { return Vec3.atCenterOf(pos); }

    static MutableComponent text(String key, Object... with) { return Component.translatable("gift.frostbound." + key, with); }

    void later(int ticks, Runnable what) { ServerTasks.schedule(ticks, what); }

    boolean chance(double p) { return random.nextDouble() < p; }

    int between(int least, int most) { return least + random.nextInt(most - least + 1); }

    // ---------------------------------------------------------------------------------------------------- people
    /** The one who opens it, and everybody near enough to see. */
    List<Player> witnesses() {
        List<Player> all = new ArrayList<>(List.of(player));
        for (Player other : level.players()) if (other != player && !other.isSpectator() && other.distanceToSqr(middle()) < WITNESS * WITNESS) all.add(other);
        return all;
    }

    /** The nearest of the others, or null for somebody who is alone with it. */
    @Nullable Player friend() {
        return witnesses().stream().filter(p -> p != player && p.isAlive()).min(java.util.Comparator.comparingDouble(p -> p.distanceToSqr(player))).orElse(null);
    }

    /** From the present to the one who stands before it. */
    Direction toward() {
        Direction d = Direction.getApproximateNearest(player.getX() - pos.getX() - 0.5, 0, player.getZ() - pos.getZ() - 0.5);
        return d.getAxis().isVertical() ? player.getDirection().getOpposite() : d;
    }

    // ---------------------------------------------------------------------------------------------------- memory
    List<String> shown() { return List.copyOf(shown); }

    void forget() { shown.clear(); }

    boolean known(String thing) { return player.getData(ModAttachments.GIFT_MEMORY).since(thing) != Integer.MAX_VALUE || shown.contains(thing); }

    /** One of several, and one that did not turn up lately if there is any. */
    String draw(String what, String... options) {
        if (wanted != null && List.of(options).contains(wanted)) return wanted;
        GiftMemory memory = player.getData(ModAttachments.GIFT_MEMORY);
        List<String> fresh = new ArrayList<>();
        String oldest = options[0];
        for (String o : options) {
            if (!known(what + "/" + o)) fresh.add(o);
            if (memory.since(what + "/" + o) > memory.since(what + "/" + oldest)) oldest = o;
        }
        String one = fresh.isEmpty() ? oldest : fresh.get(random.nextInt(fresh.size()));
        shown.add(what + "/" + one);
        return one;
    }

    /** The same with numbers from 1 to {@code n}. */
    int draw(String what, int n) {
        String[] numbers = new String[n];
        for (int k = 0; k < n; k++) numbers[k] = Integer.toString(k + 1);
        return Integer.parseInt(draw(what, numbers));
    }

    // ---------------------------------------------------------------------------------------------------- things
    static ItemStack item(String id, int count) {
        Identifier name = id.indexOf(':') < 0 ? Frostbound.id(id) : Identifier.parse(id);
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(name).orElseThrow(() -> new IllegalStateException("There is no item " + name)), count);
    }

    /** It jumps out of the paper. */
    ItemEntity pop(ItemStack stack) { return drop(middle().add(0, 0.1, 0), stack, 0.25); }

    ItemEntity drop(Vec3 at, ItemStack stack, double spread) {
        ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, stack);
        item.setDeltaMovement((random.nextDouble() - 0.5) * spread, spread == 0 ? 0 : 0.3 + random.nextDouble() * 0.2, (random.nextDouble() - 0.5) * spread);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
        return item;
    }

    static ResourceKey<LootTable> table(String path) { return ResourceKey.create(Registries.LOOT_TABLE, Frostbound.id(path)); }

    List<ItemStack> roll(ResourceKey<LootTable> key) {
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, middle()).withParameter(LootContextParams.THIS_ENTITY, player).withLuck(player.getLuck()).create(LootContextParamSets.CHEST);
        return level.getServer().reloadableRegistries().getLootTable(key).getRandomItems(params);
    }

    void loot(ResourceKey<LootTable> key, int rolls) {
        for (int i = 0; i < rolls; i++) for (ItemStack stack : roll(key)) if (!stack.isEmpty()) pop(stack);
    }

    /** One thing out of a table, and not one that turned up lately. If there are more of it than one can hold in a hand, the others jump out of the paper. */
    ItemStack treasure(String path) {
        ItemStack found = ItemStack.EMPTY;
        List<ItemStack> more = List.of();
        for (int t = 0; t < 14; t++) {
            List<ItemStack> all = roll(table(path));
            if (all.isEmpty() || all.getFirst().isEmpty()) continue;
            found = all.getFirst();
            more = all.subList(1, all.size());
            if (!known(BuiltInRegistries.ITEM.getKey(found.getItem()).toString())) break;
        }
        for (ItemStack stack : more) if (!stack.isEmpty()) pop(stack);
        if (!found.isEmpty()) shown.add(BuiltInRegistries.ITEM.getKey(found.getItem()).toString());
        return found;
    }

    void bless(LivingEntity who, Holder<MobEffect> effect, int seconds, int strength) { who.addEffect(new MobEffectInstance(effect, seconds * 20, strength)); }

    // ---------------------------------------------------------------------------------------------------- places
    boolean isFree(BlockPos at) { return level.getBlockState(at).getCollisionShape(level, at).isEmpty() && level.getFluidState(at).isEmpty(); }

    /** A place to stand near the present, in sight of it, at most so far away and preferably just that far. */
    Vec3 stand(double radius) {
        for (int t = 0; t < 26; t++) {
            double a = random.nextDouble() * Math.PI * 2, r = radius * (t < 14 ? 1 : 1 - (t - 13) / 14.0);
            BlockPos column = BlockPos.containing(pos.getX() + 0.5 + Math.cos(a) * r, pos.getY(), pos.getZ() + 0.5 + Math.sin(a) * r);
            Vec3 at = ground(column, 3);
            if (at != null && level.clip(new ClipContext(middle().add(0, 0.6, 0), at.add(0, 1.2, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS) return at;
        }
        return Vec3.atBottomCenterOf(pos);
    }

    /** The floor in this column, no more than so many blocks above or below, with room for somebody to stand on it. */
    @Nullable Vec3 ground(BlockPos column, int reach) {
        for (int k = 0; k <= 2 * reach; k++) {
            BlockPos at = column.above((k & 1) == 0 ? -k / 2 : k / 2 + 1);
            if (isFree(at) && isFree(at.above()) && !level.getBlockState(at.below()).getCollisionShape(level, at.below()).isEmpty()) return Vec3.atBottomCenterOf(at);
        }
        return null;
    }

    /** True when nothing hangs over the present up to this height. */
    boolean open(int height) {
        for (int k = 1; k <= height; k++) if (!isFree(pos.above(k))) return false;
        return true;
    }

    /** Puts a block where only air, snow or grass is. */
    boolean set(BlockPos at, BlockState state) {
        if (!level.getBlockState(at).canBeReplaced() || !state.canSurvive(level, at)) return false;
        return level.setBlockAndUpdate(at, state);
    }

    /** The same for a while only. */
    boolean lend(BlockPos at, BlockState state, int ticks) {
        BlockState was = level.getBlockState(at);
        if (!set(at, state)) return false;
        Fleeting.put(level, at, state, was, ticks + random.nextInt(1 + ticks / 4));
        return true;
    }

    /** Whether somebody is out for a joke. Those who hold a place, the people of the workshop, a pylon and whoever lies in the ice are not to be moved. */
    static boolean playful(LivingEntity who) {
        return !(who instanceof LegionMob || who instanceof WorkshopFolk || who instanceof PermafrostPylon) && !IceBound.holds(who) && !who.is(Tags.EntityTypes.BOSSES) && !who.is(Tags.EntityTypes.TELEPORTING_NOT_SUPPORTED);
    }

    // ---------------------------------------------------------------------------------------------------- company
    <T extends Entity> @Nullable T spawn(EntityType<T> type, double radius, Consumer<T> dress) { return spawn(type, stand(radius), dress); }

    <T extends Entity> @Nullable T spawn(EntityType<T> type, Vec3 at, Consumer<T> dress) {
        T entity = type.create(level, EntitySpawnReason.EVENT);
        if (entity == null) return null;
        float yaw = (float) Math.toDegrees(Math.atan2(at.x - player.getX(), player.getZ() - at.z));
        entity.snapTo(at.x, at.y, at.z, yaw, 0);
        if (entity instanceof Mob mob) {
            mob.setYHeadRot(yaw);
            mob.setYBodyRot(yaw);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), EntitySpawnReason.EVENT, null);
        }
        dress.accept(entity);
        level.addFreshEntityWithPassengers(entity);
        level.sendParticles(ParticleTypes.POOF, at.x, at.y + 0.5, at.z, 6, 0.2, 0.3, 0.2, 0.02);
        return entity;
    }

    /** Somebody hostile, who has seen the one with the paper in their hands. */
    <T extends Mob> @Nullable T foe(EntityType<T> type, double radius, Consumer<T> dress) {
        return spawn(type, radius, mob -> {
            dress.accept(mob);
            if (!player.isCreative() && !player.isSpectator()) mob.setTarget(player);
        });
    }

    <T extends Mob> @Nullable T foe(EntityType<T> type, Vec3 at) {
        return spawn(type, at, mob -> { if (!player.isCreative() && !player.isSpectator()) mob.setTarget(player); });
    }

    // ---------------------------------------------------------------------------------------------------- noise and glitter
    void sound(SoundEvent sound, float volume, float pitch) { level.playSound(null, pos, sound, SoundSource.BLOCKS, volume, pitch); }

    void sound(Holder<SoundEvent> sound, float volume, float pitch) { sound(sound.value(), volume, pitch); }

    /** The sound of a block being put down. */
    void laid(net.minecraft.world.level.block.Block block, float pitch) {
        block.defaultBlockState().getSoundsAsHolder(level).flatMap(s -> s.value().placeSound()).ifPresent(s -> sound(s, 1, pitch));
    }

    void puff(ParticleOptions what, Vec3 at, int count, double spread, double speed) { level.sendParticles(what, at.x, at.y, at.z, count, spread, spread, spread, speed); }

    /** The paper tears. */
    void paper() {
        Vec3 c = middle();
        puff(new DustParticleOptions(tier.rgb, 1.2F), c, 40, 0.4, 0.05);
        puff(new DustParticleOptions(0xFFF6E0, 1.0F), c, 16, 0.4, 0.05);
        puff(ParticleTypes.FIREWORK, c.add(0, 0.3, 0), 12, 0.2, 0.12);
        SoundEvents.WOOL.breakSound().ifPresent(h -> sound(h, 1.0f, 1.3f));
        sound(SoundEvents.NOTE_BLOCK_CHIME, 0.7f, 1.2f + random.nextFloat() * 0.4f);
    }

    void confetti() { confetti(middle().add(0, 1, 0)); }

    void confetti(Vec3 at) { for (int color : COLORS) level.sendParticles(new DustParticleOptions(color, 1.0F), at.x, at.y, at.z, 13, 1.2, 0.8, 1.2, 0.1); }

    void fireworks(int count) {
        for (int i = 0; i < count; i++) later(1 + i * 6, () -> firework(middle().add((random.nextDouble() - 0.5) * 3, 0.5, (random.nextDouble() - 0.5) * 3), 1));
    }

    void firework(Vec3 at, int flight) {
        ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
        FireworkExplosion.Shape[] shapes = FireworkExplosion.Shape.values();
        int one = COLORS[random.nextInt(COLORS.length)], two = COLORS[random.nextInt(COLORS.length)];
        rocket.set(DataComponents.FIREWORKS, new Fireworks(flight, List.of(new FireworkExplosion(shapes[random.nextInt(shapes.length)], IntList.of(one, two), IntList.of(0xFFF6E0), random.nextBoolean(), true))));
        level.addFreshEntity(new FireworkRocketEntity(level, at.x, at.y, at.z, rocket));
    }
}
