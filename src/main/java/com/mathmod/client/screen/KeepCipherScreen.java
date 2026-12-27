package com.mathmod.client.screen;

import com.mathmod.cipher.Gap;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.CipherBook;
import com.mathmod.cipher.CipherLimits;
import com.mathmod.cipher.CipherPixels;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.PlaceGlyph;
import com.mathmod.figure.AnchorCircle;
import com.mathmod.item.ChalkItem;
import com.mathmod.item.CipherScribe;
import com.mathmod.network.KeepCipherPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import static com.mathmod.client.screen.CiphersScreen.text;

/**
 * Gives a circle that has worked a symbol and a name. The symbol is painted here, pixel by pixel, or it is the circle
 * itself. The name is a label, so it is the only thing that is typed.
 */
public final class KeepCipherScreen extends Screen {
    private static final int MOST_WIDTH = 400;
    private static final int MOST_HEIGHT = 232;
    private static final int EDGE = 4;
    private static final int MARGIN = 7;
    private static final int TOP = 26;
    private static final int GAP = 10;
    private static final int LINE = 10;
    private static final int TAB = 16;
    private static final int BUTTON = 20;
    private static final int MOST_CELL = 20;
    private static final int GAP_ROW = 14;

    @Nullable
    private final BlockPos anchor;
    private final String inscribed;
    /** The one that gets another symbol, or {@code null} for a new one. */
    @Nullable
    private final Cipher known;
    /** What it says, and only the server decides that for a new one. */
    private final Cipher shown;
    private boolean drawn;
    private CipherPixels pixels;
    private String written;
    /** The questions that can stay open, and those that do. */
    private final List<Gap> asks;
    private final List<Gap> open = new ArrayList<>();
    private int doesY;
    private Optional<CipherBook.Problem> problem = Optional.empty();
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private int cell;
    private int rightX;
    private int rightWidth;
    private EditBox name;
    private MathButton save;

    private KeepCipherScreen(@Nullable BlockPos anchor, String inscribed, @Nullable Cipher known, Cipher shown) {
        super(text(known == null ? "keep" : "change.title"));
        this.anchor = anchor;
        this.inscribed = inscribed;
        this.known = known;
        this.shown = shown;
        this.drawn = known == null || known.drawn().isPresent();
        this.pixels = known == null ? CipherPixels.EMPTY : known.drawn().orElse(CipherPixels.EMPTY);
        this.written = known == null ? "" : known.name();
        this.asks = Gap.of(shown.function().plain());
        this.open.addAll(shown.gaps());
    }

    static void open(@Nullable BlockPos anchor, String inscribed, @Nullable Cipher known) {
        Minecraft minecraft = Minecraft.getInstance();
        Cipher shown = known;
        if (known == null && anchor != null && minecraft.level.getBlockEntity(anchor) instanceof RuneAnchorBlockEntity entity) {
            ChalkFunction function = CipherScribe.keepable(entity).orElse(null);
            shown = function == null ? null : new Cipher("new", "", "", Optional.empty(), List.of(), function);
        }
        if (shown != null) {
            minecraft.setScreen(new KeepCipherScreen(anchor, inscribed, known, shown));
        }
    }

    /** For the check of the screens. */
    public void paint(CipherPixels next, String label) {
        pixels = next;
        name.setValue(label);
        look();
    }

    @Override
    protected void init() {
        panelWidth = Math.min(MOST_WIDTH, width - 2 * EDGE);
        panelHeight = Math.min(MOST_HEIGHT, height - 2 * EDGE);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        int inside = panelWidth - 2 * MARGIN;
        cell = Math.min(MOST_CELL, Math.min((inside - GAP) * 45 / 100, panelHeight - TOP - MARGIN - TAB - 4 - 2 * LINE - 2) / CipherPixels.SIZE);
        int board = cell * CipherPixels.SIZE;
        rightX = left + MARGIN + board + GAP;
        rightWidth = left + panelWidth - MARGIN - rightX;
        Component back = text("back");
        int wide = font.width(back) + 14;
        addRenderableWidget(MathButton.iconAction(left + panelWidth - MARGIN - wide, top + 6, wide, TAB, back, back, pressed -> back(), MathButton.Tone.NEUTRAL));
        int half = (board - 2) / 2;
        MathButton paints = MathButton.tab(left + MARGIN, top + TOP, half, TAB, text("tab.pixels"), pressed -> turn(true), () -> drawn);
        paints.setTooltip(Tooltip.create(text("drawn.hint")));
        addRenderableWidget(paints);
        MathButton circle = MathButton.tab(left + MARGIN + board - half, top + TOP, half, TAB, text("tab.circle"), pressed -> turn(false), () -> !drawn);
        circle.setTooltip(Tooltip.create(text("built.hint")));
        addRenderableWidget(circle);
        if (drawn) {
            addRenderableWidget(new Board(left + MARGIN, boardY(), board));
        }
        name = new EditBox(font, rightX, top + TOP + LINE + 2, rightWidth, 16, text("name"));
        name.setMaxLength(PlaceGlyph.MOST_LETTERS);
        name.setValue(written);
        name.setResponder(value -> {
            written = value;
            look();
        });
        addRenderableWidget(name);
        addGaps();
        save = addRenderableWidget(MathButton.action(rightX, bottom() - BUTTON, rightWidth, text(known == null ? "keep.do" : "change.do"), pressed -> send(), MathButton.Tone.PRIMARY));
        look();
    }

    /** One button for each question, as many in a row as fit. */
    private void addGaps() {
        int x = rightX;
        doesY = top + TOP + LINE + 2 + 16 + 4 + 2 * LINE + 4;
        if (asks.isEmpty() || CipherLimits.current().mostGaps() == 0) {
            return;
        }
        doesY += LINE + 1;
        List<Component> names = FunctionWords.gaps(asks);
        for (int i = 0; i < asks.size(); i++) {
            Gap gap = asks.get(i);
            int wide = Math.min(rightWidth, font.width(names.get(i)) + 20);
            if (x > rightX && x + wide > rightX + rightWidth) {
                x = rightX;
                doesY += GAP_ROW + 1;
            }
            MathButton button = addRenderableWidget(MathButton.tab(x, doesY, wide, GAP_ROW, names.get(i), pressed -> {
                if (!open.remove(gap) && open.size() < CipherLimits.current().mostGaps()) {
                    open.add(gap);
                    open.sort(Comparator.comparingInt(asks::indexOf));
                }
            }, () -> open.contains(gap)));
            button.setTooltip(Tooltip.create(text("gap.hint")));
            x += wide + 2;
        }
        doesY += GAP_ROW + 4;
    }

    private int bottom() {
        return top + panelHeight - MARGIN;
    }

    private int boardY() {
        return top + TOP + TAB + 4;
    }

    private void turn(boolean toPixels) {
        drawn = toPixels;
        rebuildWidgets();
    }

    private Optional<CipherPixels> look(boolean inPixels) {
        return inPixels ? Optional.of(pixels) : Optional.empty();
    }

    /** What the server would refuse. */
    private void look() {
        problem = CipherScribe.book(minecraft.player).problem(known == null ? "" : known.id(), PlaceGlyph.clean(written), look(drawn), CipherLimits.current());
        if (save != null) {
            save.active = problem.isEmpty();
        }
    }

    private void send() {
        PacketDistributor.sendToServer(new KeepCipherPayload(anchor == null ? BlockPos.ZERO : anchor, known == null ? "" : known.id(), PlaceGlyph.clean(written), look(drawn).map(CipherPixels::mask), List.copyOf(open)));
        back();
    }

    private void back() {
        CiphersScreen.open(anchor, inscribed, known == null ? "" : known.id());
    }

    @Override
    public void tick() {
        if (anchor != null && (!ChalkItem.inscribes(ChalkItem.held(minecraft.player)) || !ChalkItem.reaches(minecraft.player, anchor))) {
            onClose();
        }
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (!name.isFocused() && minecraft.options.keyInventory.matches(key, scanCode)) {
            onClose();
            return true;
        }
        if (name.isFocused() && save.active && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER)) {
            send();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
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
        int board = cell * CipherPixels.SIZE;
        if (!drawn) {
            graphics.fill(left + MARGIN, boardY(), left + MARGIN + board, boardY() + board, MathGuiTheme.SURFACE);
            CipherIcons.circle(graphics, shown.circle(), left + MARGIN + board / 2, boardY() + board / 2, board - 4);
        }
        lines(graphics, drawn ? text("pixels", pixels.count(), CipherLimits.current().fewestPixels()) : text("built.short"), left + MARGIN, boardY() + board + 4, board, 2, MathGuiTheme.MUTED);
        int y = top + TOP;
        graphics.drawString(font, text("name"), rightX, y, MathGuiTheme.TEAL, false);
        y += LINE + 2 + 16 + 4;
        Component said = problem.<Component>map(what -> Component.translatable(what.refusal().translationKey(), what.other())).orElseGet(() -> text("ready"));
        lines(graphics, said, rightX, y, rightWidth, 2, problem.isEmpty() || problem.get().refusal() == CipherBook.Refusal.NO_NAME ? MathGuiTheme.MUTED : MathGuiTheme.CORAL_SOFT);
        if (!asks.isEmpty() && CipherLimits.current().mostGaps() > 0) {
            graphics.drawString(font, text("gaps", open.size(), CipherLimits.current().mostGaps()), rightX, top + TOP + LINE + 2 + 16 + 4 + 2 * LINE + 4, MathGuiTheme.TEAL, false);
        }
        y = doesY;
        graphics.drawString(font, text("does"), rightX, y, MathGuiTheme.TEAL, false);
        y += LINE + 2;
        for (Component line : AnchorCircle.told(shown.reading(false))) {
            int most = (bottom() - BUTTON - 3 - y) / LINE;
            if (most <= 0) {
                break;
            }
            y = lines(graphics, line, rightX, y, rightWidth, most, MathGuiTheme.IVORY) + 1;
        }
    }

    /** @return where the next line goes */
    private int lines(GuiGraphics graphics, Component words, int x, int y, int room, int most, int color) {
        for (FormattedCharSequence line : font.split((FormattedText) words, room).stream().limit(most).toList()) {
            graphics.drawString(font, line, x, y, color, false);
            y += LINE;
        }
        return y;
    }

    /** The seven rows of pixels. The mouse paints as it is dragged, and the keys go from pixel to pixel. */
    private final class Board extends AbstractWidget {
        /** What a drag does to every pixel that it comes to. */
        private boolean fills;
        private int atX;
        private int atZ = -1;

        private Board(int x, int y, int size) {
            super(x, y, size, size, text("board"));
        }

        private int pixel(double from) {
            return (int) Math.floor(from / cell) - CipherPixels.HALF;
        }

        private void put(int x, int z) {
            if (CipherPixels.inside(x, z)) {
                pixels = pixels.with(x, z, fills);
                look();
            }
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            int x = pixel(mouseX - getX());
            int z = pixel(mouseY - getY());
            fills = !pixels.has(x, z);
            put(x, z);
        }

        @Override
        protected void onDrag(double mouseX, double mouseY, double dragX, double dragY) {
            put(pixel(mouseX - getX()), pixel(mouseY - getY()));
        }

        @Override
        public boolean keyPressed(int key, int scanCode, int modifiers) {
            switch (key) {
                case GLFW.GLFW_KEY_LEFT -> atX = Math.max(-CipherPixels.HALF, atX - 1);
                case GLFW.GLFW_KEY_RIGHT -> atX = Math.min(CipherPixels.HALF, atX + 1);
                case GLFW.GLFW_KEY_UP -> atZ = Math.max(-CipherPixels.HALF, atZ - 1);
                case GLFW.GLFW_KEY_DOWN -> atZ = Math.min(CipherPixels.HALF, atZ + 1);
                case GLFW.GLFW_KEY_SPACE, GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> {
                    fills = !pixels.has(atX, atZ);
                    put(atX, atZ);
                }
                default -> {
                    return false;
                }
            }
            return true;
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            for (int z = -CipherPixels.HALF; z <= CipherPixels.HALF; z++) {
                for (int x = -CipherPixels.HALF; x <= CipherPixels.HALF; x++) {
                    int cellX = getX() + (x + CipherPixels.HALF) * cell;
                    int cellY = getY() + (z + CipherPixels.HALF) * cell;
                    boolean middle = x == 0 && z == 0;
                    graphics.fill(cellX, cellY, cellX + cell - 1, cellY + cell - 1, middle ? MathGuiTheme.GOLD : pixels.has(x, z) ? MathGuiTheme.IVORY : MathGuiTheme.SURFACE);
                    boolean pointed = isHovered() ? x == pixel(mouseX - getX()) && z == pixel(mouseY - getY()) : isFocused() && x == atX && z == atZ;
                    if (pointed && !middle) {
                        graphics.renderOutline(cellX, cellY, cell - 1, cell - 1, MathGuiTheme.TEAL);
                    }
                }
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
