package dev.frostbound.wild.waxwood;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.frostbound.Frostbound;
import dev.frostbound.tale.CandleBlocks;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jspecify.annotations.Nullable;

/**
 * Every light that {@link TheSnuffer} has put out, and by when it burns again. This is kept with the world and not with him: whatever becomes of him, or of the server, nobody's house stays dark.
 *
 * <p>Candles and campfires are really put out, without anything beside them noticing. The tapers of the wax forest cannot be: they have no such state. They go on burning, and everybody who can see them is told that there is a
 * candle that is out. That is all that happens to them.
 */
final class Snuffed extends SavedData {
    /** For how long a light stays out at most, in ticks. */
    static final int LASTS = 1200;
    /** Neither observers nor anything else that watches its neighbors is to notice. */
    private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private record Kept(ResourceKey<Level> world, BlockPos at, BlockState was, long until) {
        private static final Codec<Kept> CODEC = RecordCodecBuilder.create(i -> i.group(Level.RESOURCE_KEY_CODEC.fieldOf("world").forGetter(Kept::world), BlockPos.CODEC.fieldOf("at").forGetter(Kept::at),
            BlockState.CODEC.fieldOf("was").forGetter(Kept::was), Codec.LONG.fieldOf("until").forGetter(Kept::until)).apply(i, Kept::new));
    }

    private static final class Light {
        final ResourceKey<Level> world;
        final BlockPos at;
        final BlockState was;
        /** It burns, and only looks as if it did not. */
        final boolean feigned;
        final @Nullable UUID by;
        long until;

        Light(ResourceKey<Level> world, BlockPos at, BlockState was, boolean feigned, @Nullable UUID by, long until) {
            this.world = world;
            this.at = at;
            this.was = was;
            this.feigned = feigned;
            this.by = by;
            this.until = until;
        }
    }

    static final Codec<Snuffed> CODEC = Kept.CODEC.listOf().fieldOf("lights").xmap(Snuffed::new, Snuffed::kept).codec();
    private static final SavedDataType<Snuffed> TYPE = new SavedDataType<>(Frostbound.id("snuffed_lights"), Snuffed::new, CODEC);

    private final List<Light> lights = new ArrayList<>();

    Snuffed() {}

    private Snuffed(List<Kept> kept) { for (Kept k : kept) lights.add(new Light(k.world, k.at, k.was, false, null, k.until)); }

    private List<Kept> kept() { return lights.stream().filter(l -> !l.feigned).map(l -> new Kept(l.world, l.at, l.was, l.until)).toList(); }

    static Snuffed get(MinecraftServer server) { return server.getDataStorage().computeIfAbsent(TYPE); }

    static void install(IEventBus bus) {
        bus.addListener((ServerTickEvent.Post event) -> {
            if (event.getServer().getTickCount() % 2 == 0) get(event.getServer()).sweep(event.getServer(), 0);
        });
        bus.addListener(Snuffed::onUse);
        bus.addListener(Snuffed::onPlace);
    }

    // ------------------------------------------------------------------------- out
    /** Is this a light he may put out? One that anybody can simply light again, and that nothing depends on. */
    boolean burns(ServerLevel level, BlockPos p) {
        BlockState state = level.getBlockState(p);
        if (state.getBlock() instanceof AbstractCandleBlock) return state.getValue(AbstractCandleBlock.LIT);
        if (state.is(CandleBlocks.TAPER_CANDLE_SAPLING.get())) return find(level, p) == null;
        if (!(state.getBlock() instanceof CampfireBlock) || !state.getValue(CampfireBlock.LIT)) return false;
        for (int k = 1; k <= 5; k++) if (level.getBlockState(p.above(k)).is(BlockTags.BEEHIVES)) return false;     // the bees would come out
        return true;
    }

    private @Nullable Light find(Level level, BlockPos p) {
        for (Light l : lights) if (l.at.equals(p) && l.world == level.dimension()) return l;
        return null;
    }

    boolean isOut(Level level, BlockPos p) { return find(level, p) != null; }

    boolean snuff(ServerLevel level, BlockPos p, UUID by) {
        if (!burns(level, p) || find(level, p) != null) return false;
        BlockState was = level.getBlockState(p);
        boolean feigned = !(was.getBlock() instanceof AbstractCandleBlock) && !(was.getBlock() instanceof CampfireBlock);
        Light light = new Light(level.dimension(), p.immutable(), was, feigned, by, level.getGameTime() + LASTS);
        lights.add(light);
        if (feigned) tell(level, light, true);
        else {
            level.setBlock(p, was.setValue(BlockStateProperties.LIT, false), QUIETLY);
            setDirty();
        }
        return true;
    }

    /** To everybody who can see it: this is what stands there. */
    private static void tell(ServerLevel level, Light light, boolean out) {
        BlockState state = out ? Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3) : level.getBlockState(light.at);
        var word = new ClientboundBlockUpdatePacket(light.at, state);
        for (ServerPlayer one : level.getChunkSource().chunkMap.getPlayers(ChunkPos.containing(light.at), false)) one.connection.send(word);
    }

    // ------------------------------------------------------------------------- and on again
    /** He is gone, or has given up. They come back one after the other. */
    void release(ServerLevel level, UUID by) {
        List<Light> his = lights.stream().filter(l -> by.equals(l.by)).sorted(Comparator.comparingLong(l -> l.until)).toList();
        long now = level.getGameTime();
        for (int k = 0; k < his.size(); k++) his.get(k).until = Math.min(his.get(k).until, now + 4L * k);
        if (!his.isEmpty()) setDirty();
    }

    /** @param ahead how much later than now it is taken to be: for the tests */
    void sweep(MinecraftServer server, int ahead) {
        if (lights.isEmpty()) return;
        for (Light light : List.copyOf(lights)) {
            ServerLevel level = server.getLevel(light.world);
            if (level != null && !level.isLoaded(light.at)) continue;
            BlockState now = level == null ? Blocks.AIR.defaultBlockState() : level.getBlockState(light.at);
            if (!now.is(light.was.getBlock())) close(level, light, false, null);                                    // somebody has taken it away: then it is theirs
            else if (!light.feigned && now.getValue(BlockStateProperties.LIT)) {
                glad(level, light.at);
                close(level, light, true, level.getNearestPlayer(light.at.getX() + 0.5, light.at.getY() + 0.5, light.at.getZ() + 0.5, 8, false));
            } else if (level.getGameTime() + ahead >= light.until) kindle(level, light, now);
            else if (light.feigned && server.getTickCount() % 20 == 0) tell(level, light, true);
        }
    }

    private void kindle(ServerLevel level, Light light, BlockState now) {
        if (light.feigned) tell(level, light, false);
        else if (!now.getValueOrElse(BlockStateProperties.WATERLOGGED, false)) level.setBlock(light.at, now.setValue(BlockStateProperties.LIT, true), QUIETLY);
        glad(level, light.at);
        close(level, light, false, null);
    }

    private static void glad(ServerLevel level, BlockPos p) {
        level.sendParticles(ParticleTypes.FLAME, p.getX() + 0.5, p.getY() + 0.6, p.getZ() + 0.5, 6, 0.12, 0.12, 0.12, 0.02);
        level.playSound(null, p, WaxwoodLife.RELIGHT.get(), SoundSource.BLOCKS, 0.7F, 1);
    }

    /** @param defied somebody has lit it against his will */
    private void close(@Nullable ServerLevel level, Light light, boolean defied, @Nullable Player who) {
        lights.remove(light);
        setDirty();
        if (level != null && light.by != null && level.getEntity(light.by) instanceof TheSnuffer snuffer && snuffer.isAlive()) snuffer.lost(light.at, defied, who);
    }

    // ------------------------------------------------------------------------- what people do about it
    private static boolean kindles(ItemStack held) {
        return held.is(Items.FLINT_AND_STEEL) || held.is(Items.FIRE_CHARGE) || held.is(Items.TORCH) || held.is(Items.SOUL_TORCH) || held.is(ItemTags.CANDLES) || held.is(CandleBlocks.TAPER_CANDLE_SAPLING.asItem());
    }

    /** One of the tapers that only look as if they were out. Whatever burns will do. */
    private static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !kindles(event.getItemStack())) return;
        Snuffed all = get(level.getServer());
        Light light = all.find(level, event.getPos());
        if (light == null || !light.feigned) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS_SERVER);
        if (event.getItemStack().is(Items.FLINT_AND_STEEL)) event.getItemStack().hurtAndBreak(1, event.getEntity(), event.getHand().asEquipmentSlot());
        else if (event.getItemStack().is(Items.FIRE_CHARGE)) event.getItemStack().consume(1, event.getEntity());
        tell(level, light, false);
        glad(level, light.at);
        all.close(level, light, true, event.getEntity());
    }

    /** A torch is as good as a candle. */
    private static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Player who)) return;
        BlockPos p = event.getPos();
        if (event.getPlacedBlock().getLightEmission(level, p) < 10 || event.getBlockSnapshot().getState().getLightEmission(level, p) >= 10) return;
        for (TheSnuffer one : level.getEntitiesOfClass(TheSnuffer.class, new net.minecraft.world.phys.AABB(p).inflate(TheSnuffer.DAZZLED))) one.lost(p, true, who);
    }
}
