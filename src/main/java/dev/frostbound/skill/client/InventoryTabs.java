package dev.frostbound.skill.client;

import dev.frostbound.Frostbound;
import dev.frostbound.skill.Skills;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** Two tabs above the survival inventory, in the places and with the pictures of the creative one's: what one carries, and what one has learned. */
public final class InventoryTabs {
    private static final int WIDTH = 26, HEIGHT = 32, OVERLAP = 4;

    private InventoryTabs() {}

    public static void install(IEventBus bus) {
        bus.addListener((ScreenEvent.Init.Post event) -> {
            if (event.getScreen() instanceof InventoryScreen screen && Skills.enabled()) add(event::addListener, screen::getLeftPos, screen::getTopPos, false);
        });
    }

    /** The recipe book pushes the inventory aside, so a tab asks where the panel is. */
    static void add(Consumer<Button> screen, IntSupplier left, IntSupplier top, boolean skills) {
        Minecraft minecraft = Minecraft.getInstance();
        int shift = skills ? 2 : 1;               // the first tab has the corner of the panel in it, and the page of skills is wider than its tabs
        screen.accept(new Tab(0, shift, !skills, "minecraft:chest", Component.translatable("itemGroup.inventory"), left, top, b -> minecraft.gui.setScreen(new InventoryScreen(minecraft.player))));
        screen.accept(new Tab(1, shift, skills, "frostbound:solstice_star", SkillScreen.TITLE, left, top, b -> {
            // What hangs on the cursor goes back into the bag, as when the inventory is closed. The mouse stays where it is.
            minecraft.player.connection.send(new ServerboundContainerClosePacket(minecraft.player.containerMenu.containerId));
            minecraft.gui.setScreen(new SkillScreen());
        }));
    }

    static ItemStack icon(String id) { return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id))); }

    private static final class Tab extends Button {
        private final Identifier sprite;
        private final boolean selected;
        private final ItemStack icon;
        private final IntSupplier left, top;
        private final int column;

        Tab(int column, int shift, boolean selected, String icon, Component name, IntSupplier left, IntSupplier top, OnPress press) {
            super(left.getAsInt() + column * (WIDTH + 1), top.getAsInt() - HEIGHT + OVERLAP, WIDTH, HEIGHT, name, press, DEFAULT_NARRATION);
            this.sprite = Identifier.withDefaultNamespace("container/creative_inventory/tab_top_" + (selected ? "selected_" : "unselected_") + (column + shift));
            this.selected = selected;
            this.icon = icon(icon);
            this.left = left;
            this.top = top;
            this.column = column;
            active = !selected;
            setTooltip(Tooltip.create(name));
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            setPosition(left.getAsInt() + column * (WIDTH + 1), top.getAsInt() - HEIGHT + OVERLAP);
            int x = getX(), y = getY();
            // the open tab lies on the panel, the other one behind it
            if (!selected) graphics.enableScissor(x, y, x + WIDTH, y + HEIGHT - OVERLAP);
            graphics.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, WIDTH, HEIGHT);
            if (!selected) graphics.disableScissor();
            graphics.fakeItem(icon, x + 5, y + 9);
        }

        @Override public boolean isMouseOver(double x, double y) { return super.isMouseOver(x, y) && y < getY() + HEIGHT - OVERLAP; }
    }
}
