package com.mathmod.client.screen;

import org.jetbrains.annotations.Nullable;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.components.AbstractButton;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.CipherLimits;
import com.mathmod.cipher.Gap;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Spot;
import com.mathmod.errand.NetworkWords;
import com.mathmod.figure.AnchorCircle;
import com.mathmod.item.ChalkItem;
import com.mathmod.item.ChalkPurse;
import com.mathmod.network.FillGapsPayload;
import com.mathmod.place.PlaceValue;
import com.mathmod.place.PlaceValues;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/** Fills the gaps of the Cipher on an Anchor. Each one shows only what goes in, and nothing is typed. */
public final class CipherGapsScreen extends Screen {
    private static final int MOST_WIDTH = 300;
    private static final int EDGE = 4;
    private static final int MARGIN = 7;
    private static final int TOP = 26;
    private static final int LINE = 10;
    private static final int TILE = 20;
    private static final int BUTTON = 20;
    private static final int PICTURE = 28;
    private static final int LEAST_TOLD = 4;

    private final BlockPos anchor;
    private final Cipher before;
    private Cipher cipher;
    private final List<Integer> rows = new ArrayList<>();
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private int toldY;
    private List<FormattedCharSequence> told = List.of();
    private MathButton write;

    private CipherGapsScreen(BlockPos anchor, Cipher cipher) {
        super(CiphersScreen.text("fill.title", cipher.name()));
        this.anchor = anchor;
        this.before = cipher;
        this.cipher = cipher;
    }

    public static void open(BlockPos anchor, Cipher cipher) {
        Minecraft.getInstance().setScreen(new CipherGapsScreen(anchor, cipher));
    }

    /** For the check of the screens. */
    public void fill(int gap, Answer.Symbol answer) {
        List<Answer.Symbol> fills = new ArrayList<>(cipher.fills());
        fills.set(gap, answer);
        cipher = cipher.filled(fills);
        rebuildWidgets();
    }

    private List<String> points() {
        return PlaceValues.around(minecraft.level, anchor).stream().filter(known -> known.value().held() instanceof PlaceValue.Point).map(known -> known.value().name()).toList();
    }

    @Override
    protected void init() {
        panelWidth = Math.min(MOST_WIDTH, width - 2 * EDGE);
        int inside = panelWidth - 2 * MARGIN;
        int across = inside / TILE;
        List<String> points = points();
        List<Answer.Symbol> fills = cipher.fills();
        List<List<Answer.Symbol>> choices = cipher.gaps().stream().map(gap -> gap.choices(cipher.function(), points)).toList();
        int high = 0;
        for (List<Answer.Symbol> one : choices) {
            high += LINE + 2 + Math.max(1, Math.ceilDiv(one.size(), across)) * TILE + 5;
        }
        told = AnchorCircle.told(cipher.reading(false)).stream().flatMap(line -> font.split((FormattedText) line, inside - PICTURE - 6).stream()).toList();
        int lines = Math.max(LEAST_TOLD, told.size());
        panelHeight = Math.min(height - 2 * EDGE, TOP + high + lines * LINE + 6 + BUTTON + MARGIN);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        rows.clear();
        int y = top + TOP;
        for (int i = 0; i < choices.size(); i++) {
            rows.add(y);
            y += LINE + 2;
            for (int j = 0; j < choices.get(i).size(); j++) {
                add(i, choices.get(i).get(j), fills.get(i), left + MARGIN + j % across * TILE, y + j / across * TILE);
            }
            y += Math.max(1, Math.ceilDiv(choices.get(i).size(), across)) * TILE + 5;
        }
        toldY = y;
        int price = CipherLimits.current().chalkFill();
        write = addRenderableWidget(MathButton.action(left + MARGIN, top + panelHeight - MARGIN - BUTTON, inside, CiphersScreen.text("fill.do", price), pressed -> {
            PacketDistributor.sendToServer(new FillGapsPayload(anchor, cipher.fills()));
            onClose();
        }, MathButton.Tone.PRIMARY));
        write.active = !cipher.fills().equals(before.fills())
                && (minecraft.player.hasInfiniteMaterials() || ChalkPurse.count(minecraft.player, ChalkItem.held(minecraft.player).getItem()) >= price);
        write.setTooltip(Tooltip.create(CiphersScreen.text("fill.hint")));
    }

    private void add(int gap, Answer.Symbol answer, Answer.Symbol now, int x, int y) {
        boolean number = cipher.gaps().get(gap).isNumber();
        Mark mark = new Mark(Spot.CENTER, answer.sign(), 0, answer.matter());
        Component name = number ? Component.literal(Integer.toString(answer.dots())) : NetworkWords.matter(mark);
        addRenderableWidget(new Tile(x, y, name, answer.equals(now), number ? null : mark, () -> fill(gap, answer)));
    }

    /** One answer: a number, or a symbol. */
    private final class Tile extends AbstractButton {
        private final boolean chosen;
        @Nullable
        private final Mark mark;
        private final Runnable press;

        private Tile(int x, int y, Component name, boolean chosen, @Nullable Mark mark, Runnable press) {
            super(x, y, TILE - 2, TILE - 2, name);
            this.chosen = chosen;
            this.mark = mark;
            this.press = press;
            setTooltip(Tooltip.create(name));
        }

        @Override
        public void onPress() {
            press.run();
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            graphics.fill(getX(), getY(), getX() + width, getY() + height, chosen || isHoveredOrFocused() ? MathGuiTheme.SURFACE_SELECTED : MathGuiTheme.SURFACE);
            graphics.renderOutline(getX(), getY(), width, height, chosen ? MathGuiTheme.TEAL : isHoveredOrFocused() ? MathGuiTheme.GOLD : MathGuiTheme.BORDER_STRONG);
            if (mark == null) {
                graphics.drawCenteredString(font, getMessage(), getX() + width / 2, getY() + (height - 8) / 2, chosen ? MathGuiTheme.TEAL : MathGuiTheme.IVORY);
            } else {
                FormulaPanel.symbol(graphics, mark, getX() + width / 2, getY() + height / 2, 0);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    @Override
    public void tick() {
        if (!(minecraft.level.getBlockEntity(anchor) instanceof RuneAnchorBlockEntity entity) || !entity.hasCipher() || !ChalkItem.inscribes(ChalkItem.held(minecraft.player))
                || !ChalkItem.reaches(minecraft.player, anchor)) {
            onClose();
        }
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (minecraft.options.keyInventory.matches(key, scanCode)) {
            onClose();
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
        List<Component> names = FunctionWords.gaps(cipher.gaps());
        for (int i = 0; i < rows.size(); i++) {
            graphics.drawString(font, names.get(i), left + MARGIN, rows.get(i), MathGuiTheme.TEAL, false);
        }
        CipherIcons.draw(graphics, cipher, left + MARGIN + PICTURE / 2, toldY + PICTURE / 2, PICTURE);
        int y = toldY;
        for (FormattedCharSequence line : told) {
            if (y + LINE > write.getY()) {
                break;
            }
            graphics.drawString(font, line, left + MARGIN + PICTURE + 6, y, MathGuiTheme.IVORY, false);
            y += LINE;
        }
    }
}
