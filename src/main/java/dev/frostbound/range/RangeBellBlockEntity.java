package dev.frostbound.range;

import dev.frostbound.citadel.Advances;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

/**
 * Three rounds, each harder than the one before. Bells: ten targets stand, and the sand runs. Rails: one after the other rides along its beam. Coyotes: one shows itself somewhere for two seconds, and then
 * another one somewhere else. Whoever misses too often begins again. The targets are found when somebody rings: whatever stands within reach and can be seen from the counter.
 */
final class RangeBellBlockEntity extends BlockEntity {
    /** How many there are to hit, how many it takes, and how long a figure stands (all of them together in the first round, in the second it is a step along the beam). */
    enum Round {
        BELLS(10, 8, 900), RAILS(10, 6, 7), COYOTES(12, 10, 46);

        final int targets, needed, ticks;

        Round(int targets, int needed, int ticks) {
            this.targets = targets;
            this.needed = needed;
            this.ticks = ticks;
        }

        String key() { return name().toLowerCase(java.util.Locale.ROOT); }
    }

    static final int REACH = 64, AWAY = 9, PAUSE = 80;
    private static final String SLATE = "sign.frostbound.gulch.range_best.1";
    /** Which target takes part in whose round. Only the server's own thread looks in here. */
    private static final Map<ServerLevel, Map<BlockPos, RangeBellBlockEntity>> CLAIMS = new WeakHashMap<>();

    private final List<BlockPos> stands = new ArrayList<>();
    private final List<List<BlockPos>> rails = new ArrayList<>();
    private final Set<BlockPos> up = new HashSet<>();
    private List<BlockPos> path = List.of(), left = List.of();
    private @Nullable UUID shooter;
    private Round round = Round.BELLS;
    private int wait, clock, shown, hits, points;
    private int best;
    private String champion = "";

    RangeBellBlockEntity(BlockPos pos, BlockState state) {
        super(RangeModule.BELL_ENTITY.get(), pos, state);
    }

    // ------------------------------------------------------------------------- the targets and whose they are
    static boolean claimed(ServerLevel level, BlockPos pos) { return CLAIMS.getOrDefault(level, Map.of()).containsKey(pos); }

    static void struck(ServerLevel level, BlockPos pos, Projectile arrow, int ring) {
        RangeBellBlockEntity bell = CLAIMS.getOrDefault(level, Map.of()).get(pos);
        if (bell != null && arrow.getOwner() != null && arrow.getOwner().getUUID().equals(bell.shooter)) bell.hit(level, pos, ring);
    }

    boolean running() { return shooter != null; }

    int stands() { return stands.size(); }

    int rails() { return rails.size(); }

    Set<BlockPos> up() { return up; }

    Round round() { return round; }

    /** Everything that stands within reach and can be seen from the counter: single figures, and rows of five or more on a beam. */
    void survey(ServerLevel level) {
        stands.clear();
        rails.clear();
        Direction out = getBlockState().getValue(HorizontalDirectionalBlock.FACING).getOpposite();
        Vec3 eye = Vec3.atCenterOf(worldPosition).add(out.getStepX() * 0.9, 0.7, out.getStepZ() * 0.9);
        Set<BlockPos> all = new HashSet<>();
        for (int cx = worldPosition.getX() - REACH >> 4; cx <= worldPosition.getX() + REACH >> 4; cx++) for (int cz = worldPosition.getZ() - REACH >> 4; cz <= worldPosition.getZ() + REACH >> 4; cz++) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
            if (chunk == null) continue;
            for (int i = 0; i < chunk.getSectionsCount(); i++) {
                LevelChunkSection section = chunk.getSection(i);
                if (section.hasOnlyAir() || !section.maybeHas(s -> s.getBlock() instanceof RangeTargetBlock)) continue;
                int y0 = chunk.getSectionYFromSectionIndex(i) << 4;
                for (int k = 0; k < 4096; k++) if (section.getBlockState(k & 15, k >> 8, k >> 4 & 15).getBlock() instanceof RangeTargetBlock) {
                    BlockPos q = new BlockPos((cx << 4) + (k & 15), y0 + (k >> 8), (cz << 4) + (k >> 4 & 15));
                    if (q.closerThan(worldPosition, REACH) && seen(level, eye, q)) all.add(q);
                }
            }
        }
        List<BlockPos> sorted = new ArrayList<>(all);
        sorted.sort(Comparator.comparingInt((BlockPos q) -> q.getY()).thenComparingInt(BlockPos::getX).thenComparingInt(BlockPos::getZ));
        for (BlockPos q : sorted) {
            Direction front = level.getBlockState(q).getValue(HorizontalDirectionalBlock.FACING), along = front.getAxis() == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
            if (all.contains(q.relative(along.getOpposite()))) continue;
            List<BlockPos> row = new ArrayList<>();
            for (BlockPos at = q; all.contains(at); at = at.relative(along)) row.add(at);
            if (row.size() >= 5) rails.add(row);
            else stands.addAll(row);
        }
    }

    private static boolean seen(ServerLevel level, Vec3 eye, BlockPos q) {
        Direction front = level.getBlockState(q).getValue(HorizontalDirectionalBlock.FACING);
        Vec3 to = Vec3.atCenterOf(q);
        if ((eye.x - to.x) * front.getStepX() + (eye.z - to.z) * front.getStepZ() < 0.3 * Math.hypot(eye.x - to.x, eye.z - to.z)) return false;
        BlockHitResult hit = level.clip(new ClipContext(eye, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(q);
    }

    // ------------------------------------------------------------------------- a round
    void ring(ServerLevel level, ServerPlayer player) {
        level.playSound(null, worldPosition, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.4F, 1.3F);
        if (running()) {
            if (!player.getUUID().equals(shooter)) player.sendOverlayMessage(Component.translatable("range.frostbound.busy"));
            else if (clock > 40 || wait == 0) stop(level, "range.frostbound.given_up");
            return;
        }
        survey(level);
        if (stands.size() < 4) {
            player.sendOverlayMessage(Component.translatable("range.frostbound.few"));
            return;
        }
        var claims = CLAIMS.computeIfAbsent(level, l -> new HashMap<>());
        for (BlockPos q : targets()) {
            if (claims.containsKey(q)) {                                                              // two counters look at the same cliff
                player.sendOverlayMessage(Component.translatable("range.frostbound.busy"));
                claims.values().removeIf(b -> b == this);
                return;
            }
            claims.put(q, this);
        }
        shooter = player.getUUID();
        points = 0;
        begin(level, player, Round.BELLS);
    }

    private List<BlockPos> targets() {
        List<BlockPos> all = new ArrayList<>(stands);
        rails.forEach(all::addAll);
        return all;
    }

    private void begin(ServerLevel level, ServerPlayer player, Round next) {
        round = next;
        wait = PAUSE;
        clock = shown = hits = 0;
        path = List.of();
        up.clear();
        for (BlockPos q : targets()) RangeTargetBlock.set(level, q, true);
        player.connection.send(new ClientboundSetTitlesAnimationPacket(6, 56, 12));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("range.frostbound." + next.key() + ".rule", next.needed, next.targets).withStyle(ChatFormatting.GRAY)));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("range.frostbound." + next.key()).withStyle(ChatFormatting.GOLD)));
        setChanged();
    }

    void tick(ServerLevel level) {
        if (!left.isEmpty()) {                                                                         // the world was shut in the middle of a round
            for (BlockPos q : left) if (level.isLoaded(q) && !claimed(level, q)) RangeTargetBlock.set(level, q, false);
            left = List.of();
            setChanged();
        }
        if (shooter == null) return;
        if (!(level.getPlayerByUUID(shooter) instanceof ServerPlayer player) || player.position().distanceTo(Vec3.atCenterOf(worldPosition)) > AWAY || !player.isAlive()) {
            stop(level, "range.frostbound.away");
            return;
        }
        if (wait > 0) {
            if (--wait % 20 == 0 && wait < 60) note(level, wait == 0 ? SoundEvents.NOTE_BLOCK_BELL.value() : SoundEvents.NOTE_BLOCK_HAT.value(), wait == 0 ? 1.4F : 1);
            if (wait == 0) start(level);
            return;
        }
        clock++;
        RandomSource random = level.getRandom();
        switch (round) {
            case BELLS -> {
                if (clock >= round.ticks || up.isEmpty()) end(level, player);
            }
            case RAILS -> {
                int step = clock % round.ticks;
                if (step != 0) break;
                int at = path.isEmpty() ? -1 : clock / round.ticks - 1;
                if (at >= 0 && at < path.size()) {
                    if (at > 0 && !up.remove(path.get(at - 1))) at = path.size();                     // it has been hit
                    else if (at > 0) RangeTargetBlock.set(level, path.get(at - 1), true);
                    if (at < path.size()) rise(level, path.get(at));
                }
                if (at == path.size() || path.isEmpty()) {
                    lie(level);
                    if (shown == round.targets) end(level, player);
                    else {
                        path = ride(random);
                        shown++;
                        clock = -14 / round.ticks * round.ticks - 1;                                 // two steps of peace between them
                    }
                }
            }
            case COYOTES -> {
                if (clock < 0 || clock < round.ticks && !up.isEmpty()) break;
                if (!up.isEmpty()) {                                                                  // too late
                    lie(level);
                    clock = -14;
                } else if (shown == round.targets) end(level, player);
                else {
                    BlockPos next, last = path.isEmpty() ? null : path.getFirst();
                    do next = stands.get(random.nextInt(stands.size())); while (next.equals(last));
                    path = List.of(next);
                    shown++;
                    clock = 0;
                    rise(level, next);
                }
            }
        }
        if (running() && level.getGameTime() % 5 == 0) score(player);
    }

    private void start(ServerLevel level) {
        if (round != Round.BELLS) return;
        // near and far ones, evenly
        List<BlockPos> order = new ArrayList<>(stands);
        order.sort(Comparator.comparingDouble(q -> q.distSqr(worldPosition)));
        int n = Math.min(round.targets, order.size());
        for (int k = 0; k < n; k++) rise(level, order.get((int) ((k + 0.5) * order.size() / n)));
        shown = n;
    }

    private void rise(ServerLevel level, BlockPos q) {
        up.add(q);
        RangeTargetBlock.set(level, q, false);
    }

    private void lie(ServerLevel level) {
        for (BlockPos q : up) RangeTargetBlock.set(level, q, true);
        up.clear();
    }

    /** One way or the other along a beam. A range without one lets a figure hop from post to post. */
    private List<BlockPos> ride(RandomSource random) {
        List<BlockPos> way;
        if (!rails.isEmpty()) way = new ArrayList<>(rails.get(random.nextInt(rails.size())));
        else {
            way = new ArrayList<>(stands);
            way.sort(Comparator.comparingDouble(q -> Math.atan2(q.getZ() - worldPosition.getZ(), q.getX() - worldPosition.getX())));
            int n = Math.min(7, way.size()), from = random.nextInt(way.size() - n + 1);
            way = new ArrayList<>(way.subList(from, from + n));
        }
        return random.nextBoolean() ? way : way.reversed();
    }

    private void hit(ServerLevel level, BlockPos pos, int ring) {
        if (wait > 0 || !up.remove(pos)) return;
        hits++;
        points += ring;
        RangeTargetBlock.set(level, pos, true);
        note(level, SoundEvents.NOTE_BLOCK_BELL.value(), ring == 3 ? 1.8F : ring == 2 ? 1.4F : 1.1F);
        level.sendParticles(ring == 3 ? ParticleTypes.WAX_ON : ParticleTypes.CRIT, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 14, 0.3, 0.3, 0.3, 0.1);
        if (level.getPlayerByUUID(shooter) instanceof ServerPlayer player) score(player);
        if (round == Round.COYOTES) clock = -12;                                                       // a breath, and the next one
        setChanged();
    }

    private void end(ServerLevel level, ServerPlayer player) {
        lie(level);
        // a small range has fewer targets than the first round asks for
        int needed = round == Round.BELLS ? Math.max(1, (int) Math.ceil(shown * round.needed / (double) round.targets)) : round.needed;
        if (hits < needed) {
            note(level, SoundEvents.NOTE_BLOCK_BASS.value(), 0.6F);
            player.sendSystemMessage(Component.translatable("range.frostbound.failed", Component.translatable("range.frostbound." + round.key()), hits, shown, needed));
            stop(level, null);
            return;
        }
        level.playSound(null, worldPosition, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.4F, 1.6F);
        switch (round) {
            case BELLS -> give(level, new ItemStack(RangeModule.CANDY_CANE_ARROW.get(), 2));
            case RAILS -> give(level, new ItemStack(RangeModule.CANDY_CANE_ARROW.get(), 4));
            case COYOTES -> {
                if (Advances.has(player, "gulch_marksman")) {
                    give(level, new ItemStack(RangeModule.CANDY_CANE_ARROW.get(), 8));
                    give(level, new ItemStack(Items.EMERALD, 4));
                } else {
                    give(level, new ItemStack(RangeModule.LONGBOW.get()));
                    give(level, new ItemStack(RangeModule.CANDY_CANE_ARROW.get(), 4));
                    Advances.grant(List.of(player), "gulch_marksman");
                }
                level.playSound(null, worldPosition, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 1);
                level.players().stream().filter(p -> p.position().closerThan(player.position(), 48)).forEach(p -> p.sendSystemMessage(Component.translatable("range.frostbound.won", player.getDisplayName(), points)));
                stop(level, null);
                return;
            }
        }
        begin(level, player, Round.values()[round.ordinal() + 1]);
    }

    private void stop(ServerLevel level, @Nullable String why) {
        if (level.getPlayerByUUID(shooter) instanceof ServerPlayer player) {
            if (why != null) player.sendOverlayMessage(Component.translatable(why));
            if (points > best) {
                best = points;
                champion = player.getGameProfile().name();
                slate(level);
            }
        }
        shooter = null;
        up.clear();
        CLAIMS.getOrDefault(level, new HashMap<>()).values().removeIf(b -> b == this);
        for (BlockPos q : targets()) if (level.isLoaded(q)) RangeTargetBlock.set(level, q, false);
        setChanged();
    }

    // ------------------------------------------------------------------------- what the shooter hears and sees of it
    private void score(ServerPlayer player) {
        Component name = Component.translatable("range.frostbound." + round.key());
        player.sendOverlayMessage(round == Round.BELLS ? Component.translatable("range.frostbound.score_time", name, hits, shown, Math.max(0, (round.ticks - clock + 19) / 20))
            : Component.translatable("range.frostbound.score", name, hits, shown, round.targets));
    }

    private void note(ServerLevel level, SoundEvent sound, float pitch) { level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 1.5F, pitch); }

    private void give(ServerLevel level, ItemStack prize) { Block.popResourceFromFace(level, worldPosition, Direction.UP, prize); }

    /** The best score stands on a slate near the bell. */
    private void slate(ServerLevel level) {
        for (BlockPos q : BlockPos.betweenClosed(worldPosition.offset(-4, -1, -4), worldPosition.offset(4, 3, 4))) if (level.getBlockEntity(q) instanceof SignBlockEntity sign
            && sign.getText(SignTextSlot.FRONT).getMessages(false).getFirst().getContents() instanceof TranslatableContents first && first.getKey().equals(SLATE)) {
            sign.updateText(text -> text.asMutable().setLine(1, Component.literal(champion)).setLine(2, Component.translatable("range.frostbound.points", best)).setLine(3, Component.empty()).asImmutable(), SignTextSlot.FRONT);
            level.sendBlockUpdated(q, sign.getBlockState(), sign.getBlockState(), Block.UPDATE_ALL);
            return;
        }
    }

    // ------------------------------------------------------------------------- keeping it
    @Override public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level instanceof ServerLevel server && running()) stop(server, null);
        super.preRemoveSideEffects(pos, state);
    }

    @Override public void setRemoved() {
        if (level instanceof ServerLevel server && CLAIMS.containsKey(server)) CLAIMS.get(server).values().removeIf(b -> b == this);
        shooter = null;
        super.setRemoved();
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("best", best);
        output.putString("champion", champion);
        List<BlockPos> lying = running() ? targets() : left;
        if (!lying.isEmpty()) output.store("lying", BlockPos.CODEC.listOf(), lying);
    }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        best = input.getIntOr("best", 0);
        champion = input.getStringOr("champion", "");
        left = input.read("lying", BlockPos.CODEC.listOf()).orElse(List.of());
    }
}
