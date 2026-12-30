package com.mathmod.client.screen;

import com.mathmod.drawing.PlaceGlyph;
import com.mathmod.drawing.Sign;
import com.mathmod.item.ChalkItem;
import com.mathmod.item.PlaceScribe;
import com.mathmod.network.ErasePlaceValuePayload;
import com.mathmod.network.WritePlaceValuePayload;
import com.mathmod.language.RuneTypeExpression;
import com.mathmod.place.PlaceTypes;
import com.mathmod.place.PlaceValues;
import com.mathmod.place.PlaceWords;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Optional;

/**
 * What the place around the player knows by a name. On the left a point gets one, and on the right is all that is known,
 * with the types under it. The name is a label, so it is the only thing that is typed.
 */
public final class PlaceValuesScreen extends Screen {
    private static final String KEY = "screen.mathmod.place_values.";
    private static final int MOST_WIDTH = 400;
    private static final int MOST_HEIGHT = 232;
    private static final int EDGE = 4;
    private static final int MARGIN = 7;
    private static final int TOP = 26;
    private static final int GAP = 10;
    private static final int LINE = 10;
    private static final int TITLE = 12;
    private static final int TAB = 16;
    private static final int BUTTON = 20;
    private static final int ROW = 23;
    private static final int TYPES = 40;
    private static final int GLYPH = 4;
    private static final int LOOK_AGAIN_TICKS = 5;

    /** The Anchor whose window this is a part of, or {@code null} for chalk that was used away from any. */
    @Nullable
    private final BlockPos anchor;
    private final String inscribed;
    private boolean looking;
    private String written = "";
    private List<PlaceValues.Known> known = List.of();
    private Optional<BlockPos> point = Optional.empty();
    private Optional<PlaceScribe.Obstacle> obstacle = Optional.empty();
    private int first;
    private int ticks;
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private int columnWidth;
    private int rightX;
    private EditBox name;
    private MathButton write;

    private PlaceValuesScreen(@Nullable BlockPos anchor, String inscribed) {
        super(Component.translatable(KEY + "title"));
        this.anchor = anchor;
        this.inscribed = inscribed;
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new PlaceValuesScreen(null, ""));
    }

    static void open(BlockPos anchor, String inscribed) {
        Minecraft.getInstance().setScreen(new PlaceValuesScreen(anchor, inscribed));
    }

    private static Component text(String name, Object... arguments) {
        return Component.translatable(KEY + name, arguments);
    }

    /** From the Anchor of the window, because its circle asks from there. */
    private BlockPos middle() {
        return anchor != null ? anchor : minecraft.player.blockPosition();
    }

    @Override
    protected void init() {
        panelWidth = Math.min(MOST_WIDTH, width - 2 * EDGE);
        panelHeight = Math.min(MOST_HEIGHT, height - 2 * EDGE);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        columnWidth = (panelWidth - 2 * MARGIN - GAP) / 2;
        rightX = left + MARGIN + columnWidth + GAP;
        look();
        if (anchor != null) {
            Component back = text("function");
            int wide = font.width(back) + 14;
            addRenderableWidget(MathButton.iconAction(left + panelWidth - MARGIN - wide, top + 6, wide, TAB, back, back,
                    pressed -> ChalkFunctionScreen.open(anchor, inscribed), MathButton.Tone.NEUTRAL));
        }
        int x = left + MARGIN;
        int y = top + TOP + TITLE;
        int half = (columnWidth - 2) / 2;
        MathButton here = MathButton.tab(x, y, half, TAB, text("here"), pressed -> turn(false), () -> !looking);
        here.setTooltip(Tooltip.create(text("here.hint")));
        addRenderableWidget(here);
        MathButton view = MathButton.tab(x + columnWidth - half, y, half, TAB, text("look"), pressed -> turn(true), () -> looking);
        view.setTooltip(Tooltip.create(text("look.hint", (int) Ranges.BLINK.now())));
        addRenderableWidget(view);
        int label = font.width(text("name")) + 5;
        name = new EditBox(font, x + label, y + TAB + LINE + 8, columnWidth - label, 16, text("name"));
        name.setMaxLength(PlaceGlyph.MOST_LETTERS);
        name.setValue(written);
        name.setResponder(value -> {
            written = value;
            look();
            settle();
        });
        addRenderableWidget(name);
        write = addRenderableWidget(MathButton.action(x, bottom() - BUTTON, columnWidth, text("write"), pressed -> send(), MathButton.Tone.PRIMARY));
        for (int i = first; i < Math.min(known.size(), first + rows()); i++) {
            BlockPos sigil = known.get(i).sigil();
            boolean near = PlaceScribe.mayErase(minecraft.player, sigil);
            MathButton erase = MathButton.iconAction(rightX + columnWidth - 16 - 4, listY() + (i - first) * ROW + 3, 16, TAB,
                    text("erase", known.get(i).value().name()), Component.literal("x"), pressed -> PacketDistributor.sendToServer(new ErasePlaceValuePayload(sigil)), MathButton.Tone.DANGER);
            erase.active = near;
            erase.setTooltip(Tooltip.create(near ? text("erase", known.get(i).value().name()) : text("erase.far")));
            addRenderableWidget(erase);
        }
        settle();
    }

    /** The name is what the player has to give, so it can be typed at once. */
    @Override
    protected void setInitialFocus() {
        setInitialFocus(name);
    }

    private int bottom() {
        return top + panelHeight - MARGIN;
    }

    private int listY() {
        return top + TOP + TITLE;
    }

    private int rows() {
        return (bottom() - TYPES - listY()) / ROW;
    }

    private void turn(boolean toView) {
        looking = toView;
        look();
        settle();
    }

    /** What the client can see of the place now. */
    private void look() {
        known = PlaceValues.around(minecraft.level, middle());
        first = Math.clamp(first, 0, Math.max(0, known.size() - rows()));
        point = PlaceScribe.place(minecraft.player, looking);
        obstacle = PlaceScribe.obstacle(minecraft.player, looking, PlaceGlyph.clean(written));
    }

    private void settle() {
        if (write != null) {
            write.active = obstacle.isEmpty();
        }
    }

    private void send() {
        PacketDistributor.sendToServer(new WritePlaceValuePayload(looking, PlaceGlyph.clean(written)));
        // The next one needs another name.
        name.setValue("");
    }

    @Override
    public void tick() {
        if (!ChalkItem.inscribes(ChalkItem.held(minecraft.player)) || anchor != null && !ChalkItem.reaches(minecraft.player, anchor)) {
            onClose();
        } else if (++ticks % LOOK_AGAIN_TICKS == 0) {
            List<PlaceValues.Known> before = known;
            look();
            if (known.equals(before)) {
                settle();
            } else {
                rebuildWidgets();
            }
        }
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (!name.isFocused() && minecraft.options.keyInventory.matches(key, scanCode)) {
            onClose();
            return true;
        }
        if (name.isFocused() && write.active && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER)) {
            send();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int next = Math.clamp(first - (int) Math.signum(scrollY), 0, Math.max(0, known.size() - rows()));
        if (mouseX >= rightX && next != first) {
            first = next;
            rebuildWidgets();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        MathGuiTheme.fillChamfered(graphics, left, top, panelWidth, panelHeight, MathGuiTheme.INK);
        MathGuiTheme.outlineChamfered(graphics, left, top, panelWidth, panelHeight, MathGuiTheme.GOLD);
        graphics.drawString(font, getTitle(), left + MARGIN, top + 10, MathGuiTheme.GOLD, false);
        drawPoint(graphics);
        drawKnown(graphics);
        drawTypes(graphics);
    }

    private void drawPoint(GuiGraphics graphics) {
        int x = left + MARGIN;
        int y = top + TOP;
        graphics.drawString(font, text("fix"), x, y + 1, MathGuiTheme.TEAL, false);
        y += TITLE + TAB + 4;
        graphics.drawString(font, point.map(PlaceWords::numbers).orElseGet(() -> text("no_view")), x, y, point.isPresent() ? MathGuiTheme.IVORY : MathGuiTheme.MUTED, false);
        y += LINE + 8;
        graphics.drawString(font, text("name"), x, y, MathGuiTheme.MUTED, false);
        y += TAB + 2;
        String kept = PlaceGlyph.clean(written);
        int size = PlaceGlyph.SIZE * GLYPH;
        graphics.fill(x, y, x + size + 4, y + size + 4, MathGuiTheme.SURFACE);
        if (kept.isEmpty()) {
            graphics.renderOutline(x, y, size + 4, size + 4, MathGuiTheme.BORDER_STRONG);
        } else {
            PlaceGlyphs.draw(graphics, kept, x + 2 + size / 2, y + 2 + size / 2, GLYPH, MathGuiTheme.IVORY);
        }
        Component said = obstacle.<Component>map(what -> Component.translatable(what.translationKey(), kept)).orElseGet(() -> text("price", Prices.BLOCKS_PER_SIGIL.count()));
        int color = obstacle.isEmpty() || obstacle.get() == PlaceScribe.Obstacle.NO_NAME ? MathGuiTheme.MUTED : MathGuiTheme.CORAL_SOFT;
        lines(graphics, said, x + size + 10, y, columnWidth - size - 10, color);
    }

    private void drawKnown(GuiGraphics graphics) {
        graphics.drawString(font, text("known"), rightX, top + TOP + 1, MathGuiTheme.TEAL, false);
        if (known.isEmpty()) {
            lines(graphics, text("none"), rightX, listY() + 2, columnWidth, MathGuiTheme.MUTED);
        }
        int shown = Math.min(known.size() - first, rows());
        for (int i = 0; i < shown; i++) {
            PlaceValues.Known one = known.get(first + i);
            int y = listY() + i * ROW;
            graphics.fill(rightX, y, rightX + columnWidth - 3, y + ROW - 1, MathGuiTheme.SURFACE);
            PlaceGlyphs.draw(graphics, one.value().name(), rightX + 11, y + 11, 2, MathGuiTheme.IVORY);
            graphics.drawString(font, cut(one.value().name(), columnWidth - 22 - 24), rightX + 22, y + 2, MathGuiTheme.IVORY, false);
            graphics.drawString(font, PlaceWords.held(one.value()), rightX + 22, y + 12, MathGuiTheme.MUTED, false);
        }
        if (known.size() > rows()) {
            int high = rows() * ROW - 1;
            int bar = Math.max(8, high * rows() / known.size());
            int y = listY() + (high - bar) * first / (known.size() - rows());
            graphics.fill(rightX + columnWidth - 2, listY(), rightX + columnWidth, listY() + high, MathGuiTheme.SCROLL_TRACK);
            graphics.fill(rightX + columnWidth - 2, y, rightX + columnWidth, y + bar, MathGuiTheme.TEAL);
        }
    }

    /** Only a name of the widest letters is too long. The button beside it says all of it. */
    private String cut(String words, int room) {
        return font.width(words) <= room ? words : font.plainSubstrByWidth(words, room - font.width("...")) + "...";
    }

    /** The outline is the type, and the filled symbols above are values of it. */
    private void drawTypes(GuiGraphics graphics) {
        int y = bottom() - TYPES + 4;
        graphics.drawString(font, text("types"), rightX, y, MathGuiTheme.TEAL, false);
        y += TITLE;
        for (RuneTypeExpression type : PlaceTypes.KNOWN) {
            String key = PlaceTypes.translationKey(type);
            SignPaletteScreen.draw(graphics, Sign.TOWARD, rightX + 9, y + 11);
            graphics.drawString(font, Component.translatable(key), rightX + 22, y + 2, MathGuiTheme.IVORY, false);
            graphics.drawString(font, Component.translatable(key + ".hint"), rightX + 22, y + 12, MathGuiTheme.MUTED, false);
            y += ROW;
        }
    }

    private void lines(GuiGraphics graphics, Component words, int x, int y, int room, int color) {
        for (FormattedCharSequence line : font.split((FormattedText) words, room)) {
            graphics.drawString(font, line, x, y, color, false);
            y += LINE;
        }
    }
}
