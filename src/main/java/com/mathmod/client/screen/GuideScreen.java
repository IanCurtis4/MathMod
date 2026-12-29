package com.mathmod.client.screen;

import com.mathmod.client.GuideModel;
import com.mathmod.guide.Lesson;
import com.mathmod.guide.Lessons;
import com.mathmod.guide.Playback;
import com.mathmod.guide.Step;
import com.mathmod.tables.RitualSwitch;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;
import javax.annotation.Nullable;

/**
 * A lesson that plays: a model where a drawing is made one step at a time, and beside it what each step is for. A click on a
 * step plays from there. The other side can also list every lesson. A narrow window shows one side at a time, and the words
 * of the step under the model.
 */
public final class GuideScreen extends Screen {
    private static final String KEY = "guide.mathmod.screen.";
    private static final int MOST_WIDTH = 480;
    private static final int MOST_HEIGHT = 300;
    private static final int EDGE = 8;
    private static final int MARGIN = 8;
    private static final int TOP = 24;
    /** Below this width there is no room for both sides. */
    private static final int BOTH_SIDES = 400;
    private static final int TOOLS = 46;
    private static final int BUTTON_HEIGHT = 16;
    private static final int LINE = 10;
    private static final int PAGE = 6;
    /** From the edge of a page to its words, where the number of a step stands. */
    private static final int INDENT = 17;
    private static final int GAP = 6;
    private static final int TOPIC = 12;
    private static final int NARROW_TAB = 60;
    /** Lines of a step under the model of a narrow window. */
    private static final int UNDER = 3;
    /** How long a step stays, so that everybody can read it. */
    private static final double REST = 24.0D;
    private static final double REST_PER_LETTER = 1.1D;
    private static final float LEAST_PITCH = 12.0F;
    private static final float LEAST_ZOOM = 0.6F;
    private static final float MOST_ZOOM = 5.0F;
    private static final float ZOOM_STEP = 1.25F;

    private enum Held { NOTHING, MODEL, TIME, PAGE }

    private enum Side { MODEL, STEPS, TOPICS }

    /** Something on a page, from its top. The one without words of a step or a lesson is the name of a group. */
    private record Row(int y, int height, List<FormattedCharSequence> lines, int step, @Nullable Lesson lesson) {
    }

    @Nullable
    private final Screen before;
    private Lesson lesson;
    private GuideModel model;
    private Playback playback;
    private double time;
    private boolean plays = true;
    private float yaw = 24.0F;
    private float pitch = 42.0F;
    private float zoom = 1.25F;
    private boolean narrow;
    private Side side;
    private Held held = Held.NOTHING;
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private int tabsX;
    private int modelWidth;
    private int pageX;
    private int pageWidth;
    private List<Row> rows = List.of();
    private int scroll;
    private int grabbed;
    /** The step that the page was moved to. */
    private int followed;
    @Nullable
    private MathButton play;
    /** Set when white chalk was used on an Anchor before its window opens for the player. */
    @Nullable
    private First first;

    /** The Anchor, with the ready theorem that it has or nothing. */
    private record First(BlockPos anchor, String theorem) {
    }

    private GuideScreen(Lesson lesson, @Nullable Screen before) {
        super(Component.translatable(lesson.titleKey()));
        this.before = before;
        turnTo(lesson);
    }

    /** Over the screen that is open, which comes back after the lesson. */
    public static void open(Lesson lesson) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            minecraft.setScreen(new GuideScreen(lesson, minecraft.screen));
        }
    }

    /** In the place of the window of the chalk, for somebody who has not made any circle work. What the window leads to stays within reach. */
    static void openFirst(Lesson lesson, BlockPos anchor, String theorem) {
        Minecraft minecraft = Minecraft.getInstance();
        GuideScreen guide = new GuideScreen(lesson, null);
        guide.first = new First(anchor, theorem);
        guide.side = Side.STEPS;
        minecraft.setScreen(guide);
    }

    private void turnTo(Lesson next) {
        lesson = next;
        model = new GuideModel(Minecraft.getInstance().level, next);
        playback = new Playback(next.steps().stream().map(Step::ticks).toList(),
                IntStream.range(0, next.steps().size()).mapToObj(step -> REST + REST_PER_LETTER * words(step).getString().length()).toList());
        time = 0.0D;
        plays = true;
        followed = 0;
    }

    private Component words(int step) {
        return Component.translatable(lesson.textKey(step));
    }

    private static Component text(String name, Object... arguments) {
        return Component.translatable(KEY + name, arguments);
    }

    @Override
    protected void init() {
        panelWidth = Math.min(MOST_WIDTH, width - 2 * EDGE);
        panelHeight = Math.min(MOST_HEIGHT, height - 2 * EDGE);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        narrow = panelWidth < BOTH_SIDES;
        if (side == null || !narrow && side == Side.MODEL) {
            side = narrow ? Side.MODEL : Side.STEPS;
        }
        int inside = panelWidth - 2 * MARGIN;
        modelWidth = narrow ? inside : inside * 58 / 100;
        pageX = narrow ? left + MARGIN : left + MARGIN + modelWidth + MARGIN;
        pageWidth = narrow ? inside : inside - modelWidth - MARGIN;
        int tabWidth = narrow ? NARROW_TAB : (pageWidth - 2) / 2;
        tabsX = left + panelWidth - MARGIN;
        for (Side tab : List.of(Side.TOPICS, Side.STEPS, Side.MODEL)) {
            if (narrow || tab != Side.MODEL) {
                tabsX -= tabWidth;
                addRenderableWidget(MathButton.tab(tabsX, top + 4, tabWidth, BUTTON_HEIGHT, text(tab.name().toLowerCase(Locale.ROOT)),
                        button -> turnTo(tab), () -> tab == side));
                tabsX -= 2;
            }
        }
        play = null;
        if (modelShows()) {
            int y = top + panelHeight - MARGIN - BUTTON_HEIGHT;
            int x = left + MARGIN;
            tool(x, y, "back", "<", () -> step(-1));
            play = addRenderableWidget(MathButton.iconAction(x + 20, y, 62, BUTTON_HEIGHT, text("play"), text("play"), button -> play(), MathButton.Tone.PRIMARY));
            tool(x + 84, y, "next", ">", () -> step(1));
            tool(x + modelWidth - 38, y, Component.translatable("screen.mathmod.ritual_scene.farther"), "-", () -> zoom(-1));
            tool(x + modelWidth - 18, y, Component.translatable("screen.mathmod.ritual_scene.nearer"), "+", () -> zoom(1));
            label();
        }
        if (first != null) {
            int end = left + MARGIN + modelWidth - 42;
            int y = top + panelHeight - MARGIN - BUTTON_HEIGHT;
            for (boolean theorems : new boolean[]{true, false}) {
                Component name = FunctionWords.text(theorems ? "theorems" : "signs");
                int wide = font.width(name) + 8;
                end -= wide;
                MathButton button = MathButton.iconAction(end, y, wide, BUTTON_HEIGHT, name, name, pressed -> SignPaletteScreen.open(first.anchor(), first.theorem(), theorems), MathButton.Tone.NEUTRAL);
                button.setTooltip(Tooltip.create(FunctionWords.text((theorems ? "theorems" : "signs") + ".hint")));
                addRenderableWidget(button);
                end -= 2;
            }
        }
        fill();
    }

    private void tool(int x, int y, String name, String icon, Runnable action) {
        tool(x, y, text(name), icon, action);
    }

    private void tool(int x, int y, Component name, String icon, Runnable action) {
        MathButton button = MathButton.iconAction(x, y, 18, BUTTON_HEIGHT, name, Component.literal(icon), pressed -> action.run(), MathButton.Tone.NEUTRAL);
        button.setTooltip(Tooltip.create(name));
        addRenderableWidget(button);
    }

    private void turnTo(Side next) {
        side = next;
        rebuildWidgets();
    }

    /** Writes the page that shows, and moves it to where the lesson is. */
    private void fill() {
        List<Row> next = new ArrayList<>();
        int y = 0;
        int room = pageWidth - 2 * PAGE - 4;
        if (side == Side.TOPICS) {
            for (Lesson.Group group : Lesson.Group.values()) {
                y += next.isEmpty() ? 0 : GAP;
                next.add(new Row(y, TOPIC, List.of(Component.translatable("guide.mathmod.group." + group.name().toLowerCase(Locale.ROOT)).getVisualOrderText()), -1, null));
                y += TOPIC;
                for (Lesson one : Lessons.ALL) {
                    if (one.group() == group) {
                        List<FormattedCharSequence> lines = font.split(Component.translatable(one.titleKey()), room - INDENT);
                        next.add(new Row(y, 2 + LINE * lines.size(), lines, -1, one));
                        y += 2 + LINE * lines.size();
                    }
                }
            }
        } else {
            for (String note : Stream.of(isTurnedOff(lesson) ? "turned_off" : "", first == null ? "" : "first").filter(name -> !name.isEmpty()).toList()) {
                List<FormattedCharSequence> lines = font.split(text(note), room);
                next.add(new Row(y, LINE * lines.size() + GAP, lines, -1, null));
                y += LINE * lines.size() + GAP;
            }
            for (int step = 0; step < playback.steps(); step++) {
                List<FormattedCharSequence> lines = font.split(words(step), room - INDENT);
                next.add(new Row(y, LINE * lines.size() + GAP, lines, step, null));
                y += LINE * lines.size() + GAP;
            }
        }
        rows = next;
        scroll = 0;
        rows.stream().filter(row -> side == Side.TOPICS ? row.lesson == lesson : row.step == playback.at(time).step()).findFirst().ifPresent(this::reveal);
    }

    /** True for the lesson of a ritual that this server does not have. */
    private static boolean isTurnedOff(Lesson lesson) {
        List<String> titles = Lessons.rituals(lesson);
        return RitualSwitch.off().stream().anyMatch(ritual -> titles.contains(ritual.titleKey()));
    }

    /** Moves the page as little as it needs to show a row. */
    private void reveal(Row row) {
        int room = pageHeight() - 2 * PAGE;
        scroll = Math.clamp(scroll, Math.max(0, row.y + row.height - room), Math.max(0, row.y));
        scroll = Math.clamp(scroll, 0, mostScroll());
    }

    private boolean modelShows() {
        return !narrow || side == Side.MODEL;
    }

    private boolean pageShows() {
        return side != Side.MODEL;
    }

    // ---- the time

    private void play() {
        if (!plays && time >= playback.ticks()) {
            time = 0.0D;
        }
        plays = !plays;
        label();
    }

    /** To the next step, or to the start of this one, or of the one before. */
    private void step(int way) {
        int now = playback.at(time).step();
        boolean inside = time - playback.start(now) > 10.0D;
        playFrom(Math.clamp(way > 0 ? now + 1 : inside ? now : now - 1, 0, playback.steps() - 1));
    }

    private void playFrom(int step) {
        time = playback.start(step);
        plays = true;
        label();
    }

    private void zoom(int way) {
        zoom = Mth.clamp(way > 0 ? zoom * ZOOM_STEP : zoom / ZOOM_STEP, LEAST_ZOOM, MOST_ZOOM);
    }

    private void label() {
        if (play != null) {
            Component name = text(plays ? "pause" : "play");
            play.setMessage(name);
            play.setFixedDisplayMessage(name);
        }
    }

    /** Stops at a share of what a step does, for pictures of the screen. */
    public void showStep(int step, double share) {
        plays = false;
        time = playback.start(step) + playback.works().get(step) * share;
        label();
    }

    /** Turns to the list of the lessons, for pictures of the screen. */
    public void list() {
        turnTo(Side.TOPICS);
    }

    public Lesson lesson() {
        return lesson;
    }

    private Component caption(int index) {
        Step step = lesson.steps().get(index);
        Component tool = text("tool." + step.tool().name().toLowerCase(Locale.ROOT));
        return step.chalk() == 0 ? text("step", index + 1, playback.steps(), tool) : text("step_chalk", index + 1, playback.steps(), tool, step.chalk());
    }

    @Override
    public void tick() {
        if (plays && ++time >= playback.ticks()) {
            time = playback.ticks();
            plays = false;
            label();
        }
        int now = playback.at(time).step();
        if (now != followed) {
            followed = now;
            if (side == Side.STEPS && held != Held.PAGE) {
                rows.stream().filter(row -> row.step == now).findFirst().ifPresent(this::reveal);
            }
        }
    }

    // ---- input

    private int modelHeight() {
        return panelHeight - TOP - MARGIN - TOOLS - (narrow ? UNDER * LINE + 2 : 0);
    }

    private boolean overModel(double x, double y) {
        return modelShows() && x >= left + MARGIN && x < left + MARGIN + modelWidth && y >= top + TOP && y < top + TOP + modelHeight();
    }

    private TimeBar timeBar() {
        return new TimeBar(left + MARGIN, top + panelHeight - MARGIN - BUTTON_HEIGHT - 11, modelWidth);
    }

    private void moveTime(double x) {
        plays = false;
        time = playback.ticks() * timeBar().share(x);
        label();
    }

    private int pageHeight() {
        // In a narrow window the page makes room for the buttons under it.
        return panelHeight - TOP - MARGIN - (narrow && first != null ? BUTTON_HEIGHT + 4 : 0);
    }

    private boolean overPage(double x, double y) {
        return pageShows() && x >= pageX && x < pageX + pageWidth && y >= top + TOP + 2 && y < top + TOP + pageHeight() - 2;
    }

    /** What a click at a point of the screen would choose. */
    @Nullable
    private Row rowAt(double x, double y) {
        if (!overPage(x, y) || bar().scrollable() && bar().contains(x, y)) {
            return null;
        }
        double inside = y - top - TOP - PAGE + scroll;
        return rows.stream().filter(row -> (row.step >= 0 || row.lesson != null) && inside >= row.y && inside < row.y + row.height).findFirst().orElse(null);
    }

    private int mostScroll() {
        return rows.isEmpty() ? 0 : Math.max(0, rows.getLast().y + rows.getLast().height - pageHeight() + 2 * PAGE);
    }

    private ScrollbarLayout.Geometry bar() {
        int height = pageHeight() - 8;
        return ScrollbarLayout.geometry(pageX + pageWidth - 6, top + TOP + 4, height, height, height + mostScroll(), scroll, mostScroll());
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        setFocused(null);
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        Row row = rowAt(mouseX, mouseY);
        if (modelShows() && timeBar().contains(mouseX, mouseY)) {
            held = Held.TIME;
            moveTime(mouseX);
        } else if (overModel(mouseX, mouseY)) {
            held = Held.MODEL;
        } else if (row != null) {
            choose(row);
            return true;
        } else if (pageShows() && bar().scrollable() && bar().contains(mouseX, mouseY)) {
            held = Held.PAGE;
            grabbed = bar().dragOffset(mouseY);
            scroll = bar().scrollAt(mouseY, grabbed);
        }
        return held != Held.NOTHING;
    }

    private void choose(Row row) {
        if (row.lesson != null) {
            turnTo(row.lesson);
        } else {
            playFrom(row.step);
        }
        if (row.lesson != null || narrow) {
            turnTo(narrow ? Side.MODEL : Side.STEPS);
        }
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        switch (held) {
            case MODEL -> {
                yaw = Mth.wrapDegrees(yaw + (float) dragX * 0.7F);
                pitch = Mth.clamp(pitch + (float) dragY * 0.7F, LEAST_PITCH, 90.0F);
            }
            case TIME -> moveTime(mouseX);
            case PAGE -> scroll = bar().scrollAt(mouseY, grabbed);
            case NOTHING -> {
                return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
            }
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        held = Held.NOTHING;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (overModel(mouseX, mouseY)) {
            zoom(scrollY > 0.0D ? 1 : -1);
            return true;
        }
        if (overPage(mouseX, mouseY)) {
            scroll = Math.clamp(scroll - (long) (scrollY * 2 * LINE), 0, mostScroll());
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        switch (key) {
            // A button that has the focus takes the space for itself.
            case GLFW.GLFW_KEY_SPACE -> {
                if (getFocused() != null) {
                    return super.keyPressed(key, scanCode, modifiers);
                }
                play();
            }
            case GLFW.GLFW_KEY_LEFT -> step(-1);
            case GLFW.GLFW_KEY_RIGHT -> step(1);
            default -> {
                if (minecraft.options.keyInventory.matches(key, scanCode)) {
                    onClose();
                    return true;
                }
                return super.keyPressed(key, scanCode, modifiers);
            }
        }
        return true;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(before);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---- drawing

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        MathGuiTheme.fillChamfered(graphics, left, top, panelWidth, panelHeight, MathGuiTheme.INK);
        MathGuiTheme.outlineChamfered(graphics, left, top, panelWidth, panelHeight, MathGuiTheme.TEAL);
        String name = Component.translatable(lesson.titleKey()).getString();
        int room = tabsX - left - 2 * MARGIN;
        boolean cut = font.width(name) > room;
        graphics.drawString(font, cut ? font.plainSubstrByWidth(name, room - font.width("...")).stripTrailing() + "..." : name, left + MARGIN, top + 8, MathGuiTheme.IVORY, false);
        if (cut && mouseX >= left + MARGIN && mouseX < left + MARGIN + room && mouseY >= top + 6 && mouseY < top + 18) {
            setTooltipForNextRenderPass(Component.literal(name));
        }
        double now = plays ? Math.min(playback.ticks(), time + partialTick) : time;
        if (modelShows()) {
            model(graphics, mouseX, mouseY, now, partialTick);
        }
        if (pageShows()) {
            page(graphics, mouseX, mouseY, playback.at(now).step());
        }
    }

    private void model(GuiGraphics graphics, int mouseX, int mouseY, double now, float partialTick) {
        int x = left + MARGIN;
        int y = top + TOP;
        Playback.Moment moment = playback.at(now);
        MathGuiTheme.panel(graphics, x, y, modelWidth, modelHeight());
        model.render(graphics, x + 1, y + 1, modelWidth - 2, modelHeight() - 2, yaw, pitch, zoom, moment, partialTick);
        if (narrow) {
            List<FormattedCharSequence> lines = font.split(words(moment.step()), modelWidth);
            for (int i = 0; i < Math.min(UNDER, lines.size()); i++) {
                graphics.drawString(font, lines.get(i), x, y + modelHeight() + 4 + i * LINE, MathGuiTheme.IVORY, false);
            }
        }
        Component caption = caption(moment.step());
        if (timeBar().render(graphics, font, mouseX, mouseY, caption, now / playback.ticks(),
                IntStream.range(0, playback.steps()).mapToObj(step -> playback.start(step) / playback.ticks()).toList())) {
            setTooltipForNextRenderPass(caption);
        }
        if (held == Held.NOTHING && overModel(mouseX, mouseY)) {
            model.markAt(mouseX, mouseY).map(FormulaPanel::name).ifPresent(this::setTooltipForNextRenderPass);
        }
    }

    private void page(GuiGraphics graphics, int mouseX, int mouseY, int now) {
        int y = top + TOP;
        MathGuiTheme.panel(graphics, pageX, y, pageWidth, pageHeight());
        graphics.enableScissor(pageX + 1, y + 2, pageX + pageWidth - 1, y + pageHeight() - 2);
        Row over = held == Held.NOTHING ? rowAt(mouseX, mouseY) : null;
        for (Row row : rows) {
            int at = y + PAGE - scroll + row.y;
            boolean title = row.step < 0 && row.lesson == null;
            boolean chosen = !title && (row.step >= 0 ? row.step == now : row.lesson == lesson);
            if (chosen) {
                graphics.fill(pageX + 2, at - 2, pageX + pageWidth - 8, at + row.lines.size() * LINE + 1, MathGuiTheme.SURFACE_SELECTED);
                graphics.fill(pageX + 2, at - 2, pageX + 4, at + row.lines.size() * LINE + 1, MathGuiTheme.TEAL);
            }
            int color = title ? MathGuiTheme.TEAL : row == over ? MathGuiTheme.GOLD : chosen || row.step < 0 ? MathGuiTheme.IVORY : MathGuiTheme.MUTED;
            if (row.step >= 0) {
                graphics.drawString(font, String.valueOf(row.step + 1), pageX + PAGE + 1, at, MathGuiTheme.TEAL, false);
            }
            for (int i = 0; i < row.lines.size(); i++) {
                graphics.drawString(font, row.lines.get(i), pageX + PAGE + (title ? 1 : INDENT), at + i * LINE, color, false);
            }
        }
        graphics.disableScissor();
        ScrollbarLayout.Geometry bar = bar();
        if (bar.scrollable()) {
            graphics.fill(bar.trackX(), bar.trackY(), bar.trackX() + ScrollbarLayout.VISUAL_WIDTH, bar.trackY() + bar.trackHeight(), MathGuiTheme.SCROLL_TRACK);
            graphics.fill(bar.trackX(), bar.thumbY(), bar.trackX() + ScrollbarLayout.VISUAL_WIDTH, bar.thumbY() + bar.thumbHeight(), MathGuiTheme.TEAL);
        }
    }
}
