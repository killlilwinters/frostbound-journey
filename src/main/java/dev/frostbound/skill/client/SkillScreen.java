package dev.frostbound.skill.client;

import dev.frostbound.Frostbound;
import dev.frostbound.skill.LearnSkillPayload;
import dev.frostbound.skill.Skills;
import dev.frostbound.skill.TurnBackPayload;
import dev.frostbound.skill.WinterSkill;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

/**
 * The second page of the survival inventory: four paths of winter skills that part at a signpost, drawn like advancements and paid for like enchantments.
 * Where the window is narrower than the picture, the picture can be dragged.
 */
public final class SkillScreen extends Screen {
    static final Component TITLE = Component.translatable("container.frostbound.winter_skills");
    private static final Identifier WINDOW = Frostbound.id("textures/gui/winter_skills.png"), SIGNPOST = Frostbound.id("textures/gui/skill/signpost.png");
    private static final Identifier BAR = Identifier.withDefaultNamespace("hud/experience_bar_background"), PROGRESS = Identifier.withDefaultNamespace("hud/experience_bar_progress");
    /** The panel and the picture in it, as tools/skills/gen_skills.py paints them; the inventory, whose place it takes; the bar of the HUD. */
    private static final int WIDTH = 378, HEIGHT = 196, INSET = 8, HEAD = 18, PICTURE = 362, DEPTH = 154, INVENTORY_WIDTH = 176, INVENTORY_HEIGHT = 166, BAR_WIDTH = 182, MARGIN = 4;
    /** Where the four paths lie in the picture, and in each of them the five columns and the two lanes. */
    private static final int[] PATH_X = {2, 190, 2, 190}, PATH_Y = {14, 14, 88, 88}, COLUMN = {0, 32, 78, 111, 144};
    private static final int FRAME = 26, LANE = 30, POST_X = 60, POST_Y = 17, POST_WIDTH = 16, POST_HEIGHT = 22;
    private static final int GRAY = 0xFF404040, LEVEL = 0xFF80FF20, NAME = 0xFFD6DCEA, LINE = 0xFFFFFFFF, FAINT_LINE = 0xFF6E7488;
    /** The same frame, the farther away from being learned the darker. */
    private static final int LOCKED = 0xFF8C8C8C, CLOSED = 0xFF4C4C4C, LOCKED_VEIL = 0xA0585858, CLOSED_VEIL = 0xD0282C3A;
    /** In the order of {@link WinterSkill}. What begins with a dash is one of our small pictures. */
    private static final String[] ICONS = {
        "frostbound:fur_lined_parka",
        "frostbound:hot_cocoa_mug", "-walking_stove", "frostbound:festive_scarf", "-fire_keeper",
        "minecraft:campfire", "minecraft:water_bucket", "frostbound:fur_lined_boots", "-snow_fox",
        "frostbound:snowshoes",
        "frostbound:gingerbread_cookie", "-keen_ears", "minecraft:spyglass", "minecraft:compass",
        "minecraft:feather", "minecraft:saddle", "frostbound:brass_sleigh_bell", "frostbound:sled",
        "minecraft:iron_pickaxe",
        "frostbound:raw_aurora_star", "-steady_hand", "minecraft:snow_block", "frostbound:clockwork_heart",
        "frostbound:caramel_apple", "minecraft:paper", "minecraft:cookie", "frostbound:elf_cap",
        "minecraft:golden_apple",
        "minecraft:snowball", "-face_full_of_snow", "-fire_arrows", "frostbound:gulch_longbow",
        "minecraft:iron_axe", "minecraft:shield", "minecraft:red_candle", "-avalanche"};

    private final List<SkillButton> skills = new ArrayList<>();
    private final List<Signpost> posts = new ArrayList<>();
    private int left, top, panel, seen;
    private double pan;

    SkillScreen() { super(TITLE); }

    @Override
    protected void init() {
        panel = Math.min(WIDTH, width - 2 * MARGIN);
        left = (width - panel) / 2;
        top = (height - INVENTORY_HEIGHT) / 2;
        skills.clear();
        posts.clear();
        InventoryTabs.add(this::addRenderableWidget, () -> (width - INVENTORY_WIDTH) / 2, () -> top, true);
        // these are only heard here; they are drawn inside the picture
        for (WinterSkill.Path path : WinterSkill.Path.values()) {
            for (int place = 0; place < WinterSkill.PLACES; place++) skills.add(addWidget(new SkillButton(path.skill(place))));
            posts.add(addWidget(new Signpost(path)));
        }
        pan(0);
        seen = 0;
        tick();
    }

    @Override
    public void tick() {
        Player player = minecraft.player;
        if (player == null || player.isRemoved() || !player.isAlive()) { onClose(); return; }
        for (Signpost post : posts) post.calm();
        long wait = Math.max(0, player.getData(Skills.CANDLE) - player.level().getGameTime());
        int now = Objects.hash(player.getData(Skills.KNOWN), player.experienceLevel, player.hasInfiniteMaterials(), wait / 1200) | 1;
        if (now == seen) return;
        seen = now;
        for (SkillButton button : skills) button.read(player);
        for (Signpost post : posts) post.read(player);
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

    // ---------------------------------------------------------------------------------------------------- dragging
    private int view() { return panel - 2 * INSET; }

    private void pan(double by) {
        pan = Math.clamp(pan + by, 0.0, PICTURE - view());
        for (SkillButton button : skills) button.setPosition(pictureX() + button.inX, pictureY() + button.inY);
        for (Signpost post : posts) post.setPosition(pictureX() + PATH_X[post.path.ordinal()] + POST_X, pictureY() + PATH_Y[post.path.ordinal()] + POST_Y);
    }

    private int pictureX() { return left + INSET - (int) Math.round(pan); }

    private int pictureY() { return top + HEAD; }

    private boolean inView(double x, double y) { return x >= left + INSET && x < left + INSET + view() && y >= pictureY() && y < pictureY() + DEPTH; }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!event.isLeftMouse() || view() >= PICTURE) return super.mouseDragged(event, dx, dy);
        pan(-dx);
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (view() >= PICTURE) return super.mouseScrolled(x, y, scrollX, scrollY);
        pan(-16 * (scrollX + scrollY));
        return true;
    }

    /** Whoever walks through the skills with the keys sees where they are. */
    @Override
    public void setFocused(@Nullable GuiEventListener listener) {
        super.setFocused(listener);
        if (!(listener instanceof SkillButton button)) return;
        int over = button.getX() + FRAME + MARGIN - (left + INSET + view()), under = left + INSET + MARGIN - button.getX();
        if (over > 0) pan(over);
        else if (under > 0) pan(-under);
    }

    // ----------------------------------------------------------------------------------------------------- drawing
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        int half = panel / 2, rest = panel - half;
        graphics.blit(GuiPipeline.TEXTURED, WINDOW, left, top, 0.0F, 0.0F, half, HEIGHT, 512, 256);
        graphics.blit(GuiPipeline.TEXTURED, WINDOW, left + half, top, WIDTH - rest, 0.0F, rest, HEIGHT, 512, 256);
        graphics.text(font, title, left + INSET, top + 6, GRAY, false);
        experience(graphics, (width - BAR_WIDTH) / 2, top + 182);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        graphics.enableScissor(left + INSET, pictureY(), left + INSET + view(), pictureY() + DEPTH);
        graphics.blit(GuiPipeline.TEXTURED, WINDOW, pictureX(), pictureY(), INSET, HEAD, PICTURE, DEPTH, 512, 256);
        for (WinterSkill.Path path : WinterSkill.Path.values()) graphics.text(font, Component.translatable(path.key()), pictureX() + PATH_X[path.ordinal()], pictureY() + PATH_Y[path.ordinal()] - 11, NAME, true);
        // the bright lines last, so that no faint one crosses them
        for (SkillButton button : skills) if (!button.open && !button.closed) connect(graphics, button);
        for (SkillButton button : skills) if (button.open && !button.closed) connect(graphics, button);
        SkillButton pointed = skills.stream().filter(SkillButton::isHighlighted).findFirst().orElse(null);
        for (SkillButton button : skills) {
            button.threatened = pointed != null && pointed.closes(button);
            button.extractRenderState(graphics);
        }
        for (Signpost post : posts) post.extractRenderState(graphics);
        graphics.disableScissor();
        super.extractRenderState(graphics);
    }

    /** From the skill before it: straight along the lane, or round a corner from the root. */
    private void connect(GuiGraphicsExtractor graphics, SkillButton to) {
        WinterSkill before = to.skill.before();
        if (before == null) return;
        SkillButton from = skills.get(before.ordinal());
        int x0 = from.getX() + FRAME - 1, y0 = from.getY() + FRAME / 2, x1 = to.getX() + 1, y1 = to.getY() + FRAME / 2, corner = to.getX() - 4, color = to.open ? LINE : FAINT_LINE;
        for (int wide = 1; wide >= 0; wide--) {
            int c = wide == 1 ? 0xFF000000 : color;
            if (y0 == y1) { graphics.fill(x0, y0 - wide, x1, y0 + wide + 1, c); continue; }
            graphics.fill(x0, y0 - wide, corner + wide + 1, y0 + wide + 1, c);
            graphics.fill(corner - wide, Math.min(y0, y1) - wide, corner + wide + 1, Math.max(y0, y1) + wide + 1, c);
            graphics.fill(corner - wide, y1 - wide, x1, y1 + wide + 1, c);
        }
    }

    private void experience(GuiGraphicsExtractor graphics, int x, int y) {
        Player player = minecraft.player;
        if (player == null) return;
        int done = (int) (player.experienceProgress * (BAR_WIDTH + 1));
        graphics.blitSprite(GuiPipeline.TEXTURED, BAR, x, y, BAR_WIDTH, 5);
        if (done > 0) graphics.blitSprite(GuiPipeline.TEXTURED, PROGRESS, BAR_WIDTH, 5, 0, 0, x, y, Math.min(done, BAR_WIDTH), 5);
        String level = Integer.toString(player.experienceLevel);
        int at = x + (BAR_WIDTH - font.width(level)) / 2, up = y - 8;
        for (int[] off : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) graphics.text(font, level, at + off[0], up + off[1], 0xFF000000, false);
        graphics.text(font, level, at, up, LEVEL, false);
    }

    /** The names of some skills in one line. */
    private static Component names(List<WinterSkill> some) {
        MutableComponent text = Component.empty();
        for (WinterSkill skill : some) text.append(text.getSiblings().isEmpty() ? CommonComponents.EMPTY : Component.literal(", ")).append(Component.translatable(skill.key()));
        return text;
    }

    /** What lies behind the signpost in one lane. */
    private static List<WinterSkill> behind(WinterSkill.Path path, int lane) {
        List<WinterSkill> all = new ArrayList<>();
        for (int step = WinterSkill.FORK; step <= WinterSkill.LANE; step++) all.add(path.skill(lane * WinterSkill.LANE + step));
        return all;
    }

    // -------------------------------------------------------------------------------------------------- the signpost
    /** Where a path parts. Once a lane has been chosen, it is the way back, and has to be clicked twice. */
    private final class Signpost extends Button {
        private static final int PATIENCE = 80;
        private final WinterSkill.Path path;
        private int asked;

        Signpost(WinterSkill.Path path) {
            super(0, 0, POST_WIDTH, POST_HEIGHT, Component.translatable("skill.frostbound.signpost"), b -> {}, DEFAULT_NARRATION);
            this.path = path;
        }

        @Override
        public void onPress(net.minecraft.client.input.InputWithModifiers input) {
            if (asked > 0) ClientPacketDistributor.sendToServer(new TurnBackPayload(path));
            asked = asked > 0 ? 0 : PATIENCE;
            seen = 0;
        }

        /** After a while the first click is forgotten. */
        void calm() { if (asked > 0 && --asked == 0) seen = 0; }

        void read(Player player) {
            List<WinterSkill> known = new ArrayList<>();
            for (int lane = 0; lane < 2; lane++) for (WinterSkill skill : behind(path, lane)) if (Skills.has(player, skill)) known.add(skill);
            active = !known.isEmpty();
            if (!active) asked = 0;
            List<Component> lines = new ArrayList<>();
            if (!active) {
                lines.add(getMessage());
                lines.add(Component.translatable("skill.frostbound.signpost.about").withStyle(ChatFormatting.GRAY));
            } else {
                lines.add(Component.translatable("skill.frostbound.turn_back"));
                lines.add(Component.translatable("skill.frostbound.turn_back.about", names(known)).withStyle(ChatFormatting.GRAY));
                if (!player.hasInfiniteMaterials()) lines.add(Component.translatable("skill.frostbound.turn_back.refund", Skills.refund(player, path)).withStyle(ChatFormatting.GREEN));
                if (asked > 0) lines.add(Component.translatable("skill.frostbound.turn_back.sure").withStyle(ChatFormatting.RED));
            }
            setTooltip(Tooltip.create(CommonComponents.joinLines(lines)));
        }

        @Override public boolean isMouseOver(double x, double y) { return super.isMouseOver(x, y) && inView(x, y); }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            graphics.blit(GuiPipeline.TEXTURED, SIGNPOST, getX(), getY(), 0.0F, 0.0F, POST_WIDTH, POST_HEIGHT, POST_WIDTH, POST_HEIGHT, asked > 0 ? 0xFFE8A08C : isHighlighted() && active ? 0xFFFFFFFF : 0xFFD8D8D8);
        }
    }

    // --------------------------------------------------------------------------------------------------- one skill
    private final class SkillButton extends Button {
        private final WinterSkill skill;
        private final int inX, inY;
        private final @Nullable ItemStack icon;
        private final @Nullable Identifier picture;
        private final Identifier plain, earned;
        private boolean open, closed, undecided, threatened;
        private int rank;

        SkillButton(WinterSkill skill) {
            super(0, 0, FRAME, FRAME, Component.translatable(skill.key()), b -> ClientPacketDistributor.sendToServer(new LearnSkillPayload(skill)), DEFAULT_NARRATION);
            this.skill = skill;
            inX = PATH_X[skill.path.ordinal()] + COLUMN[skill.step()];
            inY = PATH_Y[skill.path.ordinal()] + (skill.step() == 0 ? LANE / 2 : skill.lane() * LANE);
            String what = ICONS[skill.ordinal()];
            boolean own = what.startsWith("-");
            icon = own ? null : InventoryTabs.icon(what);
            picture = own ? Frostbound.id("textures/gui/skill/" + what.substring(1) + ".png") : null;
            String frame = "advancements/" + (skill.crowns() ? "challenge" : "task") + "_frame_";
            plain = Identifier.withDefaultNamespace(frame + "unobtained");
            earned = Identifier.withDefaultNamespace(frame + "obtained");
        }

        void read(Player player) {
            closed = Skills.closed(player, skill);
            open = Skills.open(player, skill);
            rank = Skills.rank(player, skill);
            undecided = skill.chosen() && !Skills.chose(player, skill.path, 0) && !Skills.chose(player, skill.path, 1);
            active = open && Skills.canPay(player, skill);
            setTooltip(Tooltip.create(describe(player)));
        }

        /** Whether learning this one would close the other one. */
        boolean closes(SkillButton other) { return undecided && other.skill.chosen() && other.skill.path == skill.path && other.skill.lane() != skill.lane(); }

        private Component describe(Player player) {
            boolean whole = rank == skill.ranks();
            MutableComponent text = Component.translatable(skill.key()).withStyle(skill.crowns() ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.WHITE);
            if (rank > 0 && skill.ranks() > 1) text.append(CommonComponents.SPACE).append(numeral(rank));
            List<Component> lines = new ArrayList<>(List.of(text));
            lines.add(Component.translatable(skill.path.key()).withStyle(ChatFormatting.DARK_GRAY));
            Object worth = rank == 0 ? skill.value(1) : whole ? skill.value(rank) : Component.translatable("skill.frostbound.from_to", skill.value(rank), skill.value(rank + 1));
            lines.add(Component.translatable(skill.key() + ".about", worth).withStyle(ChatFormatting.GRAY));
            if (skill == WinterSkill.LAST_CANDLE && rank > 0) {
                long wait = player.getData(Skills.CANDLE) - player.level().getGameTime();
                if (wait > 0) lines.add(Component.translatable("skill.frostbound.last_candle.wait", (wait + 1199) / 1200).withStyle(ChatFormatting.BLUE));
            }
            if (whole) return CommonComponents.joinLines(lines);
            lines.add(CommonComponents.EMPTY);
            WinterSkill before = skill.before();
            if (closed) {
                WinterSkill instead = behind(skill.path, 1 - skill.lane()).stream().filter(s -> Skills.has(player, s)).findFirst().orElse(skill);
                lines.add(Component.translatable("skill.frostbound.closed", Component.translatable(instead.key())).withStyle(ChatFormatting.RED));
            } else if (!open && before != null) {
                Component name = Component.translatable(before.key());
                lines.add((before.ranks() == 1 ? Component.translatable("skill.frostbound.needs.one", name) : Component.translatable("skill.frostbound.needs", name, numeral(WinterSkill.OPENS_NEXT))).withStyle(ChatFormatting.RED));
            } else if (!player.hasInfiniteMaterials()) {
                int price = skill.price(rank + 1);
                lines.add(Component.translatable(price == 1 ? "skill.frostbound.price.one" : "skill.frostbound.price", price).withStyle(active ? ChatFormatting.GREEN : ChatFormatting.RED));
            }
            if (undecided) lines.add(Component.translatable("skill.frostbound.closes", names(behind(skill.path, 1 - skill.lane()))).withStyle(ChatFormatting.GOLD));
            return CommonComponents.joinLines(lines);
        }

        private static Component numeral(int rank) { return Component.translatable("enchantment.level." + rank); }

        @Override public boolean isMouseOver(double x, double y) { return super.isMouseOver(x, y) && inView(x, y); }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            int x = getX(), y = getY();
            boolean shut = closed || threatened;
            graphics.blitSprite(GuiPipeline.TEXTURED, rank > 0 ? earned : plain, x, y, FRAME, FRAME, rank > 0 || open && !shut ? 0xFFFFFFFF : shut ? CLOSED : LOCKED);
            if (icon != null) graphics.fakeItem(icon, x + 5, y + 5);
            else if (picture != null) graphics.blit(GuiPipeline.TEXTURED, picture, x + 5, y + 5, 0.0F, 0.0F, 16, 16, 16, 16);
            if (rank == 0 && (shut || !open)) graphics.fill(x + 4, y + 4, x + 22, y + 22, shut ? CLOSED_VEIL : LOCKED_VEIL);
            else if (isHighlighted() && active) graphics.fill(x + 4, y + 4, x + 22, y + 22, 0x50FFFFFF);
            if (rank == 0 || skill.ranks() == 1) return;
            var font = Minecraft.getInstance().font;
            Component numeral = numeral(rank);
            graphics.text(font, numeral, x + 23 - font.width(numeral), y + 15, rank == skill.ranks() ? LEVEL : 0xFFFFFFFF, true);
        }
    }
}
