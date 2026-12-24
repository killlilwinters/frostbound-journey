package dev.frostbound.keeper;

import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.core.registries.BuiltInRegistries;
import dev.frostbound.citadel.CitadelSounds;
import dev.frostbound.core.ServerTasks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The dome over the altar and the two chains that hold it. Who breaks the anchor in one tower lets one chain go; when the second goes too, the dome bursts and the keeper gets up. */
public final class Seal {
    /** The dome is a bowl of ice turned over, round a point just above the platform of the altar. */
    private static final double INNER = 3.1, OUTER = 4.0, MIDDLE = 3.2;
    static final int KEEPER_Z = 86;

    private Seal() {}

    /** Every block of the dome, in the building's own measure. */
    public static List<int[]> dome() {
        List<int[]> out = new ArrayList<>();
        for (int x = -4; x <= 4; x++) for (int y = 1; y <= 8; y++) for (int z = Church.ALTAR - 6; z <= Church.ALTAR + 4; z++) {
            double dz = z - Church.ALTAR + 1, d = Math.sqrt(x * x + (y - MIDDLE) * (y - MIDDLE) * 0.72 + dz * dz * 0.68);
            if (d > INNER && d <= OUTER) out.add(new int[] {x, y, z});
        }
        return out;
    }

    /** The three ways into the chapels behind the altar. They stay shut until he has fallen. */
    public static List<int[]> chapels() {
        List<int[]> out = new ArrayList<>();
        for (int x = -11; x <= 11; x++) if (Math.abs(x) <= 2 || Math.abs(x) >= 9) for (int y = 1; y <= 5; y++) out.add(new int[] {x, y, 101});
        return out;
    }

    /** One of the anchors has gone. */
    static void release(ServerLevel level, BlockPos anchor) {
        Church church = Church.of(level).orElse(null);
        if (church == null || !anchor.equals(church.anchor(true)) && !anchor.equals(church.anchor(false))) return;
        CathedralData data = CathedralData.get(level.getServer());
        boolean southern = anchor.equals(church.anchor(true));
        if (!data.holds(southern)) return;
        data.letGo(southern);
        List<ServerPlayer> guests = church.near(level, 160);
        Vec3 c = Vec3.atCenterOf(anchor);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLUE_ICE.defaultBlockState()), c.x, c.y, c.z, 120, 0.8, 0.8, 0.8, 0.2);
        level.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 60, 0.4, 0.4, 0.4, 0.25);
        toll(guests, SoundEvents.BELL_BLOCK, 3.0F, 0.5F);
        toll(guests, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.7F, 0.6F);
        for (ServerPlayer p : guests) p.sendOverlayMessage(Component.translatable(data.chains() == 1 ? "frostbound.seal.one" : "frostbound.seal.none"));
        dev.frostbound.citadel.Advances.grant(guests, data.chains() == 1 ? "first_chain" : "last_lock");
        if (data.chains() == 0) ServerTasks.schedule(50, () -> open(level, church));
    }

    /** Heard by each of them as if it were right above. */
    static void toll(List<ServerPlayer> guests, SoundEvent sound, float volume, float pitch) {
        for (ServerPlayer p : guests) p.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), SoundSource.BLOCKS, p.getX(), p.getY() + 12, p.getZ(), volume, pitch, 0));
    }

    /** The dome falls to pieces. Whoever sleeps beneath it wakes by himself, as soon as nothing covers him any more. */
    static void open(ServerLevel level, Church church) {
        shatter(level, church, dome());
    }

    static void shatter(ServerLevel level, Church church, List<int[]> ice) {
        BlockParticleOption shards = new BlockParticleOption(ParticleTypes.BLOCK, KeeperBlocks.SEAL_ICE.get().defaultBlockState());
        boolean any = false;
        for (int[] c : ice) {
            BlockPos p = church.at(c[0], c[1], c[2]);
            if (!level.getBlockState(p).is(KeeperBlocks.SEAL_ICE.get())) continue;
            any = true;
            level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            level.sendParticles(shards, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.12);
        }
        if (any) level.playSound(null, church.shrine(), CitadelSounds.vanilla("block.glass.break"), SoundSource.BLOCKS, 4.0F, 0.5F);
    }

    /** Looks after what belongs to the altar, now and then: that he is there as long as he has not fallen, and that no dome stands without its chains. */
    static void watch(ServerLevel level, Church church, CathedralData data) {
        if (data.fallen() || level.getGameTime() % 40 != 0) return;
        if (data.chains() == 0 && level.getBlockState(church.at(0, 7, Church.ALTAR - 1)).is(KeeperBlocks.SEAL_ICE.get())) open(level, church);
        if (level.getDifficulty() == Difficulty.PEACEFUL || !level.getEntitiesOfClass(FallenArchDeacon.class, church.hall().inflate(8)).isEmpty()) return;
        FallenArchDeacon keeper = KeeperModule.KEEPER.get().create(level, EntitySpawnReason.TRIGGERED);
        if (keeper == null) return;
        keeper.serve(church);
        level.addFreshEntity(keeper);
    }
}
