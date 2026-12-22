package dev.frostbound.party.client;

import dev.frostbound.Frostbound;
import dev.frostbound.party.ClockSettingsPayload;
import dev.frostbound.party.CountdownClockEntity;
import dev.frostbound.party.CountdownClockEntity.Mode;
import java.time.ZoneId;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** Sets the countdown clock: a time by hand or the real midnight, and the year that comes with it. */
final class CountdownClockScreen extends Screen {
    private static final Identifier PANEL = Frostbound.id("textures/gui/countdown_clock.png");
    private static final int WIDTH = 196, HEIGHT = 156;
    private static final int[] STEPS = {-600, -60, -10, 10, 60, 600};
    private final CountdownClockEntity clock;
    private final Button[] steps = new Button[STEPS.length];
    private Button start, midnight, stop, year, yearBack, yearOn;
    private int seconds, chosenYear, left, top;

    CountdownClockScreen(CountdownClockEntity clock) {
        super(Component.translatable("block.frostbound.countdown_clock"));
        this.clock = clock;
        seconds = clock.length();
        chosenYear = clock.chosenYear();
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        for (int i = 0; i < STEPS.length; i++) {
            int step = STEPS[i];
            String label = (step < 0 ? "-" : "+") + (Math.abs(step) >= 60 ? Math.abs(step) / 60 + "m" : Math.abs(step) + "s");
            steps[i] = addRenderableWidget(Button.builder(Component.literal(label), b -> seconds = Math.clamp(step > 0 && seconds < step ? step : seconds + step, CountdownClockEntity.SHORTEST, CountdownClockEntity.LONGEST))
                .bounds(left + 8 + i * 30, top + 60, 30, 16).build());
        }
        yearBack = addRenderableWidget(Button.builder(Component.literal("-"), b -> turnYear(-1)).bounds(left + 8, top + 81, 20, 18).build());
        year = addRenderableWidget(Button.builder(Component.empty(), b -> chosenYear = chosenYear == CountdownClockEntity.CALENDAR ? CountdownClockEntity.NO_YEAR : CountdownClockEntity.CALENDAR)
            .bounds(left + 30, top + 81, 136, 18).tooltip(Tooltip.create(Component.translatable("frostbound.clock.year.tooltip"))).build());
        yearOn = addRenderableWidget(Button.builder(Component.literal("+"), b -> turnYear(1)).bounds(left + 168, top + 81, 20, 18).build());
        start = addRenderableWidget(Button.builder(Component.translatable("frostbound.clock.start"), b -> send(Mode.TIMER)).bounds(left + 8, top + 104, 88, 20).build());
        stop = addRenderableWidget(Button.builder(Component.translatable("frostbound.clock.stop"), b -> send(Mode.IDLE)).bounds(left + 100, top + 104, 88, 20).build());
        midnight = addRenderableWidget(Button.builder(Component.translatable("frostbound.clock.wait"), b -> send(Mode.MIDNIGHT)).bounds(left + 8, top + 128, 180, 20)
            .tooltip(Tooltip.create(Component.translatable("frostbound.clock.wait.tooltip"))).build());
        tick();
    }

    private void send(Mode mode) { ClientPacketDistributor.sendToServer(new ClockSettingsPayload(clock.getBlockPos(), mode, seconds, chosenYear, ZoneId.systemDefault().getId())); }

    /** One year at a time, or ten with shift. The first press starts from what the calendar says. */
    private void turnYear(int by) {
        int from = chosenYear > 0 ? chosenYear : comingYear();
        chosenYear = Math.clamp(from + by * (minecraft.hasShiftDown() ? 10 : 1), 1, CountdownClockEntity.LAST_YEAR);
    }

    private static int comingYear() { return CountdownClockEntity.comingYear(System.currentTimeMillis(), ZoneId.systemDefault()); }

    @Override
    public void tick() {
        if (clock.isRemoved() || minecraft.player == null || !minecraft.player.isWithinBlockInteractionRange(clock.getBlockPos(), 4.0)) { onClose(); return; }
        boolean idle = clock.mode() == Mode.IDLE;
        for (Button step : steps) step.active = idle;
        for (Button button : new Button[]{year, yearBack, yearOn}) button.active = idle;
        year.setMessage(chosenYear == CountdownClockEntity.NO_YEAR ? Component.translatable("frostbound.clock.year.none")
            : Component.translatable(chosenYear > 0 ? "frostbound.clock.year.chosen" : "frostbound.clock.year.calendar", Integer.toString(chosenYear > 0 ? chosenYear : comingYear())));
        start.active = idle;
        stop.active = !idle;
        midnight.active = clock.mode() != Mode.MIDNIGHT;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        graphics.blit(GuiPipeline.TEXTURED, PANEL, left, top, 0.0F, 0.0F, WIDTH, HEIGHT, 256, 256);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        graphics.text(font, title, left + 8, top + 7, 0xFF404040, false);
        boolean idle = clock.mode() == Mode.IDLE;
        int shown = idle ? seconds : clock.secondsLeft(0.0F);
        String digits = shown >= 3600 ? String.format("%02d%02d%02d", shown / 3600, shown / 60 % 60, shown % 60) : String.format("%02d%02d", shown / 60, shown % 60);
        int size = 4, pairs = digits.length() / 2, wide = pairs * 11 * size + (pairs - 1) * 3 * size;
        int x = left + WIDTH / 2 - wide / 2, y = top + 27, colour = idle ? 0xFFB98A4C : shown <= 10 ? 0xFFF0644A : 0xFFFFC66B;
        for (int i = 0; i < digits.length(); i++) {
            digit(graphics, digits.charAt(i) - '0', x, y, size, colour);
            x += 6 * size;
            if (i % 2 == 1 && i < digits.length() - 1) {
                for (int dot : new int[]{1, 3}) graphics.fill(x, y + dot * size, x + size, y + (dot + 1) * size, colour);
                x += 2 * size;
            }
        }
    }

    private static void digit(GuiGraphicsExtractor graphics, int digit, int x, int y, int size, int colour) {
        for (int row = 0; row < DigitFont.SIZE; row++) for (int column = 0; column < DigitFont.SIZE; column++)
            if (DigitFont.on(digit, column, row)) graphics.fill(x + column * size, y + row * size, x + (column + 1) * size, y + (row + 1) * size, colour);
    }

    @Override public boolean isPauseScreen() { return false; }
}
