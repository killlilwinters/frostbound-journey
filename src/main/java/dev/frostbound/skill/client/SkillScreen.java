package dev.frostbound.skill.client;

import dev.frostbound.Frostbound;
import dev.frostbound.skill.LearnSkillPayload;
import dev.frostbound.skill.Skills;
import dev.frostbound.skill.WinterSkill;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** The second page of the survival inventory: four paths of winter skills, drawn like advancements and paid for like enchantments. */
public final class SkillScreen extends Screen {
    static final Component TITLE = Component.translatable("container.frostbound.winter_skills");
    private static final Identifier WINDOW = Frostbound.id("textures/gui/winter_skills.png");
    private static final Identifier BAR = Identifier.withDefaultNamespace("hud/experience_bar_background"), PROGRESS = Identifier.withDefaultNamespace("hud/experience_bar_progress");
    private static final int WIDTH = 176, HEIGHT = 166, FRAME = 26, COLUMN = 41, ROW = 30, BAR_WIDTH = 160, SPRITE_WIDTH = 182;
    private static final int GREY = 0xFF404040, LEVEL = 0xFF80FF20, LOCKED = 0xFF8C8C8C;
    /** In the order of {@link WinterSkill}. */
    private static final String[] ICONS = {
        "frostbound:fur_lined_parka", "frostbound:hot_cocoa_mug", "minecraft:campfire", "frostbound:festive_scarf",
        "frostbound:snowshoes", "minecraft:feather", "frostbound:gingerbread_cookie", "minecraft:spyglass",
        "minecraft:iron_pickaxe", "frostbound:raw_aurora_star", "frostbound:caramel_apple", "minecraft:paper",
        "minecraft:golden_apple", "minecraft:snowball", "minecraft:iron_axe", "minecraft:red_candle"};

    private final List<SkillButton> buttons = new ArrayList<>();
    private int left, top, seen;

    SkillScreen() { super(TITLE); }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        buttons.clear();
        InventoryTabs.add(this::addRenderableWidget, () -> left, () -> top, true);
        for (WinterSkill skill : WinterSkill.values()) buttons.add(addRenderableWidget(new SkillButton(skill, left + 13 + skill.step() * COLUMN, top + 20 + skill.path.ordinal() * ROW)));
        seen = 0;
        tick();
    }

    @Override
    public void tick() {
        Player player = minecraft.player;
        if (player == null || player.isRemoved() || !player.isAlive()) { onClose(); return; }
        long wait = Math.max(0, player.getData(Skills.CANDLE) - player.level().getGameTime());
        int now = Objects.hash(player.getData(Skills.KNOWN), player.experienceLevel, player.hasInfiniteMaterials(), wait / 1200) | 1;
        if (now == seen) return;
        seen = now;
        for (SkillButton button : buttons) button.read(player);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (super.keyPressed(event)) return true;
        if (!minecraft.options.keyInventory.matches(event)) return false;
        onClose();
        return true;
    }

    @Override public boolean isPauseScreen() { return false; }

    /** The world behind it darkens as behind the inventory, instead of blurring as behind a menu. */
    @Override public boolean isInGameUi() { return true; }

    // --------------------------------------------------------------------------------------------------- drawing
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        graphics.blit(GuiPipeline.TEXTURED, WINDOW, left, top, 0.0F, 0.0F, WIDTH, HEIGHT, 256, 256);
        graphics.text(font, title, left + 8, top + 6, GREY, false);
        for (SkillButton button : buttons) {
            if (button.skill.step() == 0) continue;
            int x1 = button.getX() + 1, x0 = button.getX() - COLUMN + FRAME - 2, y = button.getY() + FRAME / 2;
            graphics.fill(x0, y - 1, x1, y + 2, 0xFF000000);
            graphics.fill(x0, y, x1, y + 1, button.open ? 0xFFFFFFFF : 0xFF6E7488);
        }
        experience(graphics, left + 8, top + 152);
    }

    private void experience(GuiGraphicsExtractor graphics, int x, int y) {
        Player player = minecraft.player;
        if (player == null) return;
        int half = BAR_WIDTH / 2, done = (int) (player.experienceProgress * (BAR_WIDTH + 1));
        // the bar of the HUD, a little shorter: its middle is left out
        graphics.blitSprite(GuiPipeline.TEXTURED, BAR, SPRITE_WIDTH, 5, 0, 0, x, y, half, 5);
        graphics.blitSprite(GuiPipeline.TEXTURED, BAR, SPRITE_WIDTH, 5, SPRITE_WIDTH - half, 0, x + half, y, half, 5);
        if (done > 0) graphics.blitSprite(GuiPipeline.TEXTURED, PROGRESS, SPRITE_WIDTH, 5, 0, 0, x, y, Math.min(done, half), 5);
        if (done > half) graphics.blitSprite(GuiPipeline.TEXTURED, PROGRESS, SPRITE_WIDTH, 5, SPRITE_WIDTH - half, 0, x + half, y, Math.min(done, BAR_WIDTH) - half, 5);
        String level = Integer.toString(player.experienceLevel);
        int at = x + (BAR_WIDTH - font.width(level)) / 2, up = y - 8;
        for (int[] off : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) graphics.text(font, level, at + off[0], up + off[1], 0xFF000000, false);
        graphics.text(font, level, at, up, LEVEL, false);
    }

    // --------------------------------------------------------------------------------------------------- one skill
    private static final class SkillButton extends Button {
        private final WinterSkill skill;
        private final ItemStack icon;
        private final Identifier plain, earned;
        private boolean open;
        private int rank;

        SkillButton(WinterSkill skill, int x, int y) {
            super(x, y, FRAME, FRAME, Component.translatable(skill.key()), b -> ClientPacketDistributor.sendToServer(new LearnSkillPayload(skill)), DEFAULT_NARRATION);
            this.skill = skill;
            this.icon = InventoryTabs.icon(ICONS[skill.ordinal()]);
            String frame = "advancements/" + (skill.crowns() ? "challenge" : "task") + "_frame_";
            plain = Identifier.withDefaultNamespace(frame + "unobtained");
            earned = Identifier.withDefaultNamespace(frame + "obtained");
        }

        void read(Player player) {
            open = Skills.open(player, skill);
            rank = Skills.rank(player, skill);
            active = open && Skills.canPay(player, skill);
            setTooltip(Tooltip.create(describe(player)));
        }

        private Component describe(Player player) {
            boolean whole = rank == skill.ranks();
            MutableComponent text = Component.translatable(skill.key()).withStyle(skill.crowns() ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.WHITE);
            if (rank > 0 && !skill.crowns()) text.append(CommonComponents.SPACE).append(numeral(rank));
            List<Component> lines = new ArrayList<>(List.of(text));
            lines.add(Component.translatable(skill.path.key()).withStyle(ChatFormatting.DARK_GRAY));
            Object worth = rank == 0 ? skill.value(1) : whole ? skill.value(rank) : Component.translatable("skill.frostbound.from_to", skill.value(rank), skill.value(rank + 1));
            lines.add(Component.translatable(skill.key() + ".about", worth).withStyle(ChatFormatting.GRAY));
            if (skill == WinterSkill.LAST_CANDLE && rank > 0) {
                long wait = player.getData(Skills.CANDLE) - player.level().getGameTime();
                if (wait > 0) lines.add(Component.translatable("skill.frostbound.last_candle.wait", (wait + 1199) / 1200).withStyle(ChatFormatting.BLUE));
            }
            if (!whole) {
                lines.add(CommonComponents.EMPTY);
                WinterSkill before = skill.before();
                if (!open && before != null) lines.add(Component.translatable("skill.frostbound.needs", Component.translatable(before.key()), numeral(WinterSkill.OPENS_NEXT)).withStyle(ChatFormatting.RED));
                else if (!player.hasInfiniteMaterials()) {
                    int price = skill.price(rank + 1);
                    lines.add(Component.translatable(price == 1 ? "skill.frostbound.price.one" : "skill.frostbound.price", price).withStyle(active ? ChatFormatting.GREEN : ChatFormatting.RED));
                }
            }
            return CommonComponents.joinLines(lines);
        }

        private static Component numeral(int rank) { return Component.translatable("enchantment.level." + rank); }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            int x = getX(), y = getY();
            graphics.blitSprite(GuiPipeline.TEXTURED, rank > 0 ? earned : plain, x, y, FRAME, FRAME, open ? 0xFFFFFFFF : LOCKED);
            graphics.fakeItem(icon, x + 5, y + 5);
            if (!open) graphics.fill(x + 4, y + 4, x + 22, y + 22, 0xA0585858);
            else if (isHighlighted() && active) graphics.fill(x + 4, y + 4, x + 22, y + 22, 0x50FFFFFF);
            if (rank == 0 || skill.crowns()) return;
            var font = net.minecraft.client.Minecraft.getInstance().font;
            Component numeral = numeral(rank);
            graphics.text(font, numeral, x + 23 - font.width(numeral), y + 15, rank == skill.ranks() ? LEVEL : 0xFFFFFFFF, true);
        }
    }
}
