package dev.frostbound.fair;

import dev.frostbound.Frostbound;
import dev.frostbound.config.FrostboundConfig;
import dev.frostbound.core.ServerTasks;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

public final class AuroraSlotMachineBlockEntity extends BlockEntity {
    private static final int START_SPIN = 1;
    private static final int BEAT = 4;
    private final Map<BlockPos, Boolean> lamps = new HashMap<>();
    private SlotLine line = SlotLine.IDLE;
    private long started = -1;
    private String winner = "";

    AuroraSlotMachineBlockEntity(BlockPos pos, BlockState state) {
        super(HolidayFair.SLOT_ENTITY.get(), pos, state);
    }

    public static int lockTick(int reel) {
        return 36 + 12 * reel;
    }

    public SlotLine line() {
        return line;
    }

    public float elapsed(float partialTicks) {
        if (level == null || !busy()) return lockTick(2);
        return Math.clamp(level.getGameTime() - started, 0, lockTick(2)) + partialTicks;
    }

    boolean busy() {
        return started >= 0;
    }

    void spin(ServerLevel server, String name, boolean diamond) {
        line = SlotLine.roll(server.getRandom(), diamond);
        winner = name;
        started = server.getGameTime();
        collectLamps(server);
        sync(server);
        server.blockEvent(worldPosition, getBlockState().getBlock(), START_SPIN, line.encode());
        beat(server, 0);
    }

    @Override
    public boolean triggerEvent(int id, int data) {
        if (id != START_SPIN) return false;
        // Start immediately if the event arrives before the authoritative timestamp packet.
        if (level != null && level.isClientSide() && !busy()) {
            started = level.getGameTime();
            line = SlotLine.decode(data);
        }
        return true;
    }

    private void sync(ServerLevel server) {
        setChanged();
        server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    void tick(ServerLevel server) {
        if (!busy()) return;
        long age = server.getGameTime() - started;
        if (age <= 0) return;
        if (age < lockTick(2) && age % BEAT == 0) beat(server, (int) age);

        Direction front = getBlockState().getValue(FairBlock.FACING);
        for (int reel = 0; reel < 3; reel++) {
            if (age != lockTick(reel)) continue;
            Vec3 center = Vec3.atCenterOf(worldPosition).relative(front, 0.58)
                    .relative(front.getCounterClockWise(), (reel - 1) * 0.25);
            server.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 12, 0.08, 0.1, 0.06, 0.035);
            note(server, SoundEvents.NOTE_BLOCK_BELL.value(), 1 + reel * 0.35F);
        }
        if (age < lockTick(2)) return;

        started = -1;
        restoreLamps(server);
        sync(server);
        SlotLine.Prize prize = line.prize();
        ResourceKey<LootTable> key = ResourceKey.create(Registries.LOOT_TABLE,
                Frostbound.id("fair/slots_" + prize.name().toLowerCase(Locale.ROOT)));
        LootParams params = new LootParams.Builder(server).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(worldPosition))
                .create(LootContextParamSets.CHEST);
        server.getServer().reloadableRegistries().getLootTable(key).getRandomItems(params)
                .forEach(stack -> Block.popResourceFromFace(server, worldPosition, front, stack));
        switch (prize) {
            case BUST -> riff(server, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), BEAT, 1, 0.89F, 0.75F, 0.5F);
            case SMALL -> riff(server, SoundEvents.NOTE_BLOCK_CHIME.value(), BEAT, 1, 1.5F);
            case MEDIUM -> riff(server, SoundEvents.NOTE_BLOCK_CHIME.value(), BEAT, 1, 1.26F, 1.5F);
            case BIG -> riff(server, SoundEvents.NOTE_BLOCK_CHIME.value(), BEAT, 1, 1.26F, 1.5F, 2);
            case JACKPOT -> jackpot(server, front);
        }
        if (prize != SlotLine.Prize.BUST) {
            Vec3 tray = Vec3.atCenterOf(worldPosition).relative(front, 0.6);
            server.sendParticles(ParticleTypes.HAPPY_VILLAGER, tray.x, tray.y, tray.z, 8 + 8 * prize.ordinal(), 0.35, 0.35, 0.35, 0);
        }
    }

    private void beat(ServerLevel server, int age) {
        note(server, SoundEvents.NOTE_BLOCK_BIT.value(), 0.55F + age * 0.023F);
        boolean lit = age / BEAT % 2 == 0;
        lamps.keySet().forEach(pos -> setLamp(server, pos, lit));
    }

    private void collectLamps(ServerLevel server) {
        for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-3, -3, -3), worldPosition.offset(3, 3, 3))) {
            if (!server.hasChunkAt(pos)) continue;
            BlockState state = server.getBlockState(pos);
            if (state.is(Blocks.REDSTONE_LAMP)) lamps.put(pos.immutable(), state.getValue(BlockStateProperties.LIT));
        }
        // A neighbouring spinner may already be flashing our lamps. Inherit the pre-spin values.
        if (lamps.isEmpty()) return;
        for (int x = (worldPosition.getX() - 6) >> 4; x <= (worldPosition.getX() + 6) >> 4; x++) {
            for (int z = (worldPosition.getZ() - 6) >> 4; z <= (worldPosition.getZ() + 6) >> 4; z++) {
                var chunk = server.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (BlockEntity entity : chunk.getBlockEntities().values()) {
                    if (entity != this && entity instanceof AuroraSlotMachineBlockEntity other && other.busy()) {
                        lamps.replaceAll((pos, lit) -> other.lamps.getOrDefault(pos, lit));
                    }
                }
            }
        }
    }

    private static void setLamp(ServerLevel server, BlockPos pos, boolean lit) {
        BlockState state = server.getBlockState(pos);
        if (state.is(Blocks.REDSTONE_LAMP) && state.getValue(BlockStateProperties.LIT) != lit) {
            server.setBlock(pos, state.setValue(BlockStateProperties.LIT, lit), Block.UPDATE_CLIENTS);
        }
    }

    private void restoreLamps(ServerLevel server) {
        lamps.forEach((pos, lit) -> setLamp(server, pos, lit));
        lamps.clear();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level instanceof ServerLevel server) restoreLamps(server);
        super.preRemoveSideEffects(pos, state);
    }

    private void jackpot(ServerLevel server, Direction front) {
        if (FrostboundConfig.SERVER.broadcastJackpots.get()) {
            server.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("fair.frostbound.jackpot", winner), false);
        }
        // A fanfare for a small band: the tune on chimes, a harp a third and a sixth below, and a drum that hurries it home.
        riff(server, SoundEvents.NOTE_BLOCK_CHIME.value(), BEAT, 0.75F, 1, 1.26F, 1.5F, 1.26F, 1.5F, 2);
        riff(server, SoundEvents.NOTE_BLOCK_HARP.value(), BEAT, 0.63F, 0.75F, 1, 1.26F, 1, 1.26F, 1.5F);
        riff(server, SoundEvents.NOTE_BLOCK_BASS.value(), 2 * BEAT, 1, 1, 1.5F, 1);
        riff(server, SoundEvents.NOTE_BLOCK_SNARE.value(), BEAT / 2, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1);
        FireworkExplosion burst = new FireworkExplosion(FireworkExplosion.Shape.STAR,
                IntList.of(0x59FFD6, 0x9A69FF, 0xFFD54F), IntList.of(0xFFFFFF), true, true);
        for (int i = -1; i <= 1; i++) {
            ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
            rocket.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(burst)));
            BlockPos launch = worldPosition.relative(front.getClockWise(), i).above(2);
            server.addFreshEntity(new FireworkRocketEntity(server, launch.getX() + 0.5, launch.getY(), launch.getZ() + 0.5, rocket));
        }
    }

    private void riff(ServerLevel server, SoundEvent instrument, int gap, float... pitches) {
        for (int i = 0; i < pitches.length; i++) {
            float pitch = pitches[i];
            ServerTasks.schedule(1 + i * gap, () -> note(server, instrument, pitch));
        }
    }

    private void note(ServerLevel server, SoundEvent instrument, float pitch) {
        server.playSound(null, worldPosition, instrument, SoundSource.BLOCKS, 0.85F, pitch);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putLong("started", started);
        tag.putInt("line", line.encode());
        return tag;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("started", started);
        output.putInt("line", line.encode());
        if (busy()) {
            output.putString("winner", winner);
            var entries = output.childrenList("lamps");
            lamps.forEach((pos, lit) -> {
                ValueOutput entry = entries.addChild();
                entry.store("offset", BlockPos.CODEC, pos.subtract(worldPosition));
                entry.putBoolean("lit", lit);
            });
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        started = input.getLongOr("started", -1);
        line = SlotLine.decode(input.getIntOr("line", SlotLine.IDLE.encode()));
        winner = input.getStringOr("winner", "");
        lamps.clear();
        for (ValueInput entry : input.childrenListOrEmpty("lamps")) {
            entry.read("offset", BlockPos.CODEC).filter(offset -> offset.distManhattan(BlockPos.ZERO) <= 9)
                    .ifPresent(offset -> lamps.put(worldPosition.offset(offset), entry.getBooleanOr("lit", false)));
        }
    }
}
