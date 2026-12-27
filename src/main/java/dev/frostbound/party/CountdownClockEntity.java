package dev.frostbound.party;

import com.mojang.serialization.Codec;
import dev.frostbound.citadel.Aftermath;
import dev.frostbound.registry.ModParticles;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.function.LongSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** What the clock counts, and what happens when it strikes. The server decides; clients only work out the same number to show. */
public final class CountdownClockEntity extends BlockEntity {
    public enum Mode implements StringRepresentable {
        IDLE("idle"), TIMER("timer"), MIDNIGHT("midnight");

        public static final Codec<Mode> CODEC = StringRepresentable.fromEnum(Mode::values);
        private final String id;

        Mode(String id) { this.id = id; }
        @Override public String getSerializedName() { return id; }
    }

    public static final int SHORTEST = 10, LONGEST = 3600;
    /** How long the clock shows off after it has struck, in ticks. */
    public static final int AFTERGLOW = 300;
    /** Which year it brings in: the one the calendar says comes next, none at all, or a number someone chose. */
    public static final int CALENDAR = 0, NO_YEAR = -1, LAST_YEAR = 9999;
    private static final int VOLLEYS = 12, REACH = 24, HEARD = 128;
    /** Real time, as the computer that runs the world has it. Tests put their own hands on it. */
    static LongSupplier wall = System::currentTimeMillis;

    private Mode mode = Mode.IDLE;
    private int length = 60;
    /** When it strikes: a game tick for the timer, a moment in real time for midnight. */
    private long end;
    private long struck = Long.MIN_VALUE;
    /** The year that begins when it strikes, or 0 on any other night. */
    private int year;
    private int chosenYear = CALENDAR;
    /** Where the person lives who set the clock: a rented server may well stand in another time zone. */
    private ZoneId zone = ZoneId.systemDefault();
    private int shown = -1;
    private int volleys;
    private final List<BlockPos> show = new ArrayList<>();
    /** Whether a show was under way when the world was saved. */
    private boolean resumes;
    /** Client only: how far the host's clock is ahead of this computer's. */
    private long skew;

    CountdownClockEntity(BlockPos pos, BlockState state) { super(PartyModule.CLOCK_ENTITY.get(), pos, state); }

    public Mode mode() { return mode; }
    public int length() { return length; }
    public int year() { return year; }
    public int chosenYear() { return chosenYear; }

    /** The New Year nearest ahead, or the one being celebrated all through January. */
    public static int comingYear(long moment, ZoneId zone) {
        LocalDate day = date(moment, zone);
        return day.getMonthValue() == 1 ? day.getYear() : day.getYear() + 1;
    }

    private long now() { return level != null && level.isClientSide() ? System.currentTimeMillis() + skew : wall.getAsLong(); }

    /** Milliseconds until it strikes. */
    public long left(float partialTick) {
        return switch (mode) {
            case IDLE -> length * 1000L;
            case TIMER -> level == null ? 0 : (long) ((end - level.getGameTime() - partialTick) * 50.0F);
            case MIDNIGHT -> end - now();
        };
    }

    public int secondsLeft(float partialTick) { return (int) Math.max(0, Math.ceilDiv(left(partialTick), 1000L)); }

    /** Ticks since it struck, or -1 when that is long past. */
    public float afterglow(float partialTick) {
        if (level == null || struck == Long.MIN_VALUE) return -1.0F;
        float since = level.getGameTime() - struck + partialTick;
        return since >= 0.0F && since < AFTERGLOW ? since : -1.0F;
    }

    int comparator() {
        return mode == Mode.IDLE ? 0 : Math.clamp(15 - secondsLeft(0.0F), 0, 15);
    }

    // ------------------------------------------------------------------------------------------------------- settings
    void set(ServerLevel level, Mode mode, int seconds, int chosenYear, ZoneId zone) {
        this.mode = mode;
        this.chosenYear = Math.clamp(chosenYear, NO_YEAR, LAST_YEAR);
        this.zone = zone;
        length = Math.clamp(seconds, SHORTEST, LONGEST);
        shown = -1;
        struck = Long.MIN_VALUE;
        if (mode == Mode.TIMER) end = level.getGameTime() + length * 20L;
        if (mode == Mode.MIDNIGHT) end = nextMidnight();
        level.playSound(null, worldPosition, PartyModule.TICK.get(), SoundSource.BLOCKS, 1.0F, mode == Mode.IDLE ? 0.7F : 1.2F);
        sync(level);
    }

    private static LocalDate date(long moment, ZoneId zone) { return Instant.ofEpochMilli(moment).atZone(zone).toLocalDate(); }

    private long nextMidnight() { return date(wall.getAsLong(), zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(); }

    /** The year to bring in now, or 0 for none. */
    private int newYear() {
        if (chosenYear != CALENDAR) return Math.max(0, chosenYear);
        if (mode == Mode.TIMER) return comingYear(wall.getAsLong(), zone);       // whoever counts down by hand means the New Year
        LocalDate day = date(end, zone);
        return day.getDayOfYear() == 1 ? day.getYear() : 0;
    }

    /** A zone by its name, or the host's own if there is no such place. */
    static ZoneId zone(String name) {
        try {
            return name.isEmpty() ? ZoneId.systemDefault() : ZoneId.of(name);
        } catch (DateTimeException e) {
            return ZoneId.systemDefault();
        }
    }

    private void sync(ServerLevel level) {
        setChanged();
        BlockState state = getBlockState().setValue(CountdownClockBlock.LIT, mode != Mode.IDLE);
        level.setBlock(worldPosition, state, Block.UPDATE_ALL);
        level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
    }

    // ------------------------------------------------------------------------------------------------------- the count
    void tick(ServerLevel level) {
        if (resumes) {
            resumes = false;
            if (level.getGameTime() - struck > VOLLEYS * 20 + 20) volleys = 0;                                            // it slept through the rest of it
            else collect(level);
        }
        if (volleys > 0 && (level.getGameTime() - struck) % 20 == 0) volley(level);
        if (mode == Mode.IDLE) return;
        int left = secondsLeft(0.0F);
        if (left == shown) return;
        int before = shown;
        shown = left;
        if (left <= 15) level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        if (left == 0) {
            // A clock that slept through the moment in an unloaded chunk does not wake the village for it.
            if (before > 0) strike(level);
            mode = mode == Mode.MIDNIGHT ? Mode.MIDNIGHT : Mode.IDLE;
            if (mode == Mode.MIDNIGHT) {
                end = nextMidnight();
                if (chosenYear > 0) chosenYear = CALENDAR;                       // a year begins only once
            }
            shown = -1;
            sync(level);
        } else if (left <= 10) {
            level.playSound(null, worldPosition, PartyModule.TOLL.get(), SoundSource.RECORDS, 4.0F, 1.0F);
        } else if (left <= 60) {
            level.playSound(null, worldPosition, PartyModule.TICK.get(), SoundSource.BLOCKS, 0.7F, left % 2 == 0 ? 1.0F : 0.9F);
        }
    }

    private void strike(ServerLevel level) {
        year = newYear();
        struck = level.getGameTime();
        volleys = VOLLEYS;
        collect(level);
        level.playSound(null, worldPosition, PartyModule.PEAL.get(), SoundSource.RECORDS, 5.0F, 1.0F);
        CountdownClockBlock.power(level, worldPosition, true);
        level.sendParticles(ModParticles.CONFETTI.get(), worldPosition.getX() + 0.5, worldPosition.getY() + 1.6, worldPosition.getZ() + 0.5, 220, 1.6, 0.8, 1.6, 0.35);
        Component title = Component.translatable("frostbound.clock." + (year > 0 ? "new_year" : mode == Mode.MIDNIGHT ? "midnight" : "done"));
        for (ServerPlayer player : level.players()) {
            if (!player.blockPosition().closerThan(worldPosition, HEARD)) continue;
            player.connection.send(new ClientboundSetTitlesAnimationPacket(5, 90, 30));
            player.connection.send(new ClientboundSetSubtitleTextPacket(year > 0 ? Component.literal(Integer.toString(year)) : Component.empty()));
            player.connection.send(new ClientboundSetTitleTextPacket(title));
        }
        volley(level);
    }

    // -------------------------------------------------------------------------------------------------------- the show
    /** Racks near the clock, and dispensers near it that hold a rocket. */
    private void collect(ServerLevel level) {
        show.clear();
        for (int cx = SectionPos.blockToSectionCoord(worldPosition.getX() - REACH); cx <= SectionPos.blockToSectionCoord(worldPosition.getX() + REACH); cx++) {
            for (int cz = SectionPos.blockToSectionCoord(worldPosition.getZ() - REACH); cz <= SectionPos.blockToSectionCoord(worldPosition.getZ() + REACH); cz++) {
                if (!level.hasChunk(cx, cz)) continue;
                for (BlockEntity other : level.getChunk(cx, cz).getBlockEntities().values()) {
                    if (other instanceof DispenserBlockEntity rack && other.getBlockPos().closerThan(worldPosition, REACH) && rack.hasAnyMatching(s -> s.is(Items.FIREWORK_ROCKET)))
                        show.add(other.getBlockPos());
                }
            }
        }
    }

    int linked() { return show.size(); }

    /** Everything goes up together once a second. The clock adds a few of its own, from the top of whatever is above it. */
    private void volley(ServerLevel level) {
        volleys--;
        for (BlockPos pos : show) {
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof DispenserBlockEntity) level.scheduleTick(pos, level.getBlockState(pos).getBlock(), 1);
        }
        RandomSource random = level.getRandom();
        for (int i = 0; i < 2; i++) {
            int x = worldPosition.getX() + random.nextInt(9) - 4, z = worldPosition.getZ() + random.nextInt(9) - 4;
            if (!level.isLoaded(new BlockPos(x, worldPosition.getY(), z))) continue;
            int y = Math.max(worldPosition.getY() + 1, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z));
            level.addFreshEntity(new FireworkRocketEntity(level, x + 0.5, y + 0.2, z + 0.5, Aftermath.rocket(random)));
        }
    }

    // ------------------------------------------------------------------------------------------------- saving, sending
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("Mode", Mode.CODEC, mode);
        output.putInt("Length", length);
        output.putLong("End", end);
        output.putLong("Struck", struck);
        output.putInt("Year", year);
        output.putInt("Volleys", volleys);
        output.putInt("ChosenYear", chosenYear);
        output.putString("Zone", zone.getId());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        mode = input.read("Mode", Mode.CODEC).orElse(Mode.IDLE);
        length = Math.clamp(input.getIntOr("Length", 60), SHORTEST, LONGEST);
        end = input.getLongOr("End", 0L);
        struck = input.getLongOr("Struck", Long.MIN_VALUE);
        year = input.getIntOr("Year", 0);
        volleys = Math.clamp(input.getIntOr("Volleys", 0), 0, VOLLEYS);
        resumes = volleys > 0;
        chosenYear = Math.clamp(input.getIntOr("ChosenYear", CALENDAR), NO_YEAR, LAST_YEAR);
        zone = zone(input.getStringOr("Zone", ""));
        long host = input.getLongOr("Now", 0L);
        if (host != 0L) skew = host - System.currentTimeMillis();
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        CompoundTag tag = saveCustomOnly(registries);
        tag.putLong("Now", wall.getAsLong());
        return tag;
    }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
