package dev.frostbound.wild;

import dev.frostbound.Frostbound;
import dev.frostbound.core.FrostboundCommands;
import dev.frostbound.core.FrostboundWorldData;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jspecify.annotations.Nullable;

/**
 * Brings the fairy-tale animals. As long as the winter is cursed one meets them now and then, a single one or the few that belong together; when Santa is free they are everywhere. They come where a player is and go
 * again when nobody is near, so a world that is already explored fills up as well.
 */
public final class WildSpawns {
    /** How often it is thought about, and how likely it is each time: one group in about six minutes under the curse, one in half a minute afterwards. */
    private static final int EVERY = 200;
    private static final float CURSED = 0.028F, FREE = 0.33F;
    private static final int FEW = 2, MANY = 8;

    private WildSpawns() {}

    static void install(IEventBus gameBus) { gameBus.addListener(WildSpawns::tick); }

    private static void tick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % EVERY != 37) return;
        boolean free = FrostboundWorldData.get(event.getServer()).isSantaRescued();
        for (ServerPlayer player : List.copyOf(event.getServer().getPlayerList().getPlayers())) {
            if (!player.isSpectator() && player.isAlive() && player.getRandom().nextFloat() < (free ? FREE : CURSED)) visit(player.level(), player, free);
        }
    }

    /** Whoever lives in the land around this player comes by, if there are not enough of them already. Returns how many came. */
    static int visit(ServerLevel level, ServerPlayer player, boolean free) {
        String land = level.getBiome(player.blockPosition()).unwrapKey().map(ResourceKey::identifier).filter(id -> id.getNamespace().equals(Frostbound.MODID)).map(Identifier::getPath).orElse("");
        List<Wild.Creature<?>> here = Wild.all().stream().filter(c -> c.tale() && c.land().equals(land)).toList();
        if (here.isEmpty()) return 0;
        Wild.Creature<?> one = here.get(level.getRandom().nextInt(here.size()));
        int already = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(72, 40, 72), m -> here.stream().anyMatch(c -> m.is(c.type().get()))).size();
        return already >= (free ? MANY : FEW) ? 0 : bring(level, player, one, free ? one.least() + level.getRandom().nextInt(one.most() - one.least() + 1) : one.least());
    }

    private static <T extends Mob> int bring(ServerLevel level, ServerPlayer player, Wild.Creature<T> kind, int count) {
        RandomSource random = level.getRandom();
        BlockPos first = null;
        for (int go = 0; go < 40 && first == null; go++) {
            BlockPos at = spot(level, player.blockPosition(), 26, 48, random);
            if (at == null || !kind.where().test(kind.type().get(), level, EntitySpawnReason.NATURAL, at, random)) continue;
            Vec3 to = Vec3.atBottomCenterOf(at).subtract(player.position());
            if (go < 25 && to.normalize().dot(player.getLookAngle()) > 0.6) continue;                                                       // better from where nobody is looking
            first = at;
        }
        int came = 0;
        for (int k = 0; k < count && first != null; k++) {
            BlockPos at = k == 0 ? first : spot(level, first, 1, 4, random);
            if (at != null && kind.type().get().spawn(level, at, EntitySpawnReason.NATURAL) != null) came++;
        }
        return came;
    }

    /** Firm ground with room above it: on the surface where there is a sky, else on the floor of the cave the player is in. */
    static @Nullable BlockPos spot(ServerLevel level, BlockPos center, int least, int most, RandomSource random) {
        double a = random.nextDouble() * Math.PI * 2, far = least + random.nextDouble() * (most - least);
        BlockPos p = center.offset((int) Math.round(Math.cos(a) * far), 0, (int) Math.round(Math.sin(a) * far));
        if (!level.hasChunkAt(p)) return null;
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ());
        if (Math.abs(top - center.getY()) <= 20 && standable(level, p.atY(top))) return p.atY(top);
        for (int k = 0; k <= 10; k++) for (int y : new int[]{center.getY() - k, center.getY() + k}) if (standable(level, p.atY(y))) return p.atY(y);
        return null;
    }

    private static boolean standable(ServerLevel level, BlockPos p) {
        return level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP) && level.getBlockState(p).getCollisionShape(level, p).isEmpty()
            && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty() && level.getFluidState(p).isEmpty();
    }

    /** {@code /frostbound scene}: the nearest one does what it is known for. */
    public static Component scene(ServerLevel level, Vec3 near) {
        var one = level.getEntitiesOfClass(Mob.class, AABB.ofSize(near, 64, 32, 64), m -> m instanceof Performer p && !p.acts().busy()).stream().min(Comparator.comparingDouble(m -> m.distanceToSqr(near)));
        if (one.isEmpty()) return FrostboundCommands.text("scene.none");
        return FrostboundCommands.text(((Performer) one.get()).perform(level) ? "scene.start" : "scene.lacks", one.get().getDisplayName());
    }
}
