package com.mathmod.client.screen;

import com.mathmod.network.InscribeCipherPayload;
import com.mathmod.item.CipherTalisman;
import com.mathmod.screen.RuneProgrammerMenu;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.CipherBook;
import com.mathmod.cipher.CipherLimits;
import com.mathmod.figure.AnchorCircle;
import com.mathmod.item.ChalkItem;
import com.mathmod.item.CipherScribe;
import com.mathmod.item.CipherSheets;
import com.mathmod.network.ForgetCipherPayload;
import com.mathmod.network.WriteCipherPayload;
import com.mathmod.network.WriteSheetPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** The Ciphers that a player knows. From the window of an Anchor they can be written there, and its circle can be kept. */
public final class CiphersScreen extends Screen {
    static final String KEY = "screen.mathmod.ciphers.";
    private static final int MOST_WIDTH = 400;
    private static final int MOST_HEIGHT = 232;
    private static final int EDGE = 4;
    private static final int MARGIN = 7;
    private static final int TOP = 26;
    private static final int GAP = 10;
    private static final int LINE = 10;
    private static final int TAB = 16;
    private static final int BUTTON = 20;
    private static final int ROW = 23;
    private static final int PICTURE = 49;
    private static final int LOOK_AGAIN_TICKS = 5;

    /** The Anchor whose window this is a part of, or {@code null} for the Field Ledger. */
    @Nullable
    private final BlockPos anchor;
    private final String inscribed;
    /** The Proof Desk whose talisman gets one, or {@code null}. */
    @Nullable
    private final RuneProgrammerMenu desk;
    /** The hand with the blank sheet that takes one, or {@code null}. */
    @Nullable
    private final InteractionHand hand;
    /** What the sheet is for. Each use of a sheet that works has a tab here. */
    private SheetUse use = SheetUse.CIPHER;
    private CipherBook book = CipherBook.NONE;
    private String chosen;
    /** A second press forgets for good. */
    private boolean sure;
    /** Quarters of a turn, clockwise, that a large one gets on the floor. */
    private int turn;
    private int first;
    private int ticks;
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private int listWidth;
    private int rightX;
    private int rightWidth;
    private MathButton keep;
    private MathButton small;
    private MathButton large;

    private enum SheetUse {
        CIPHER, PHRASE;

        private Component text(String part) {
            return CiphersScreen.text("sheet." + name().toLowerCase(Locale.ROOT) + part);
        }
    }

    private CiphersScreen(@Nullable BlockPos anchor, String inscribed, String chosen, @Nullable RuneProgrammerMenu desk, @Nullable InteractionHand hand) {
        super(Component.translatable(KEY + (hand == null ? "title" : "sheet.title")));
        this.hand = hand;
        this.anchor = anchor;
        this.inscribed = inscribed;
        this.chosen = chosen;
        this.desk = desk;
    }

    /** What the player knows, away from any Anchor. */
    public static void open() {
        open(null, "", "");
    }

    static void open(@Nullable BlockPos anchor, String inscribed, String chosen) {
        Minecraft.getInstance().setScreen(new CiphersScreen(anchor, inscribed, chosen, null, null));
    }

    /** From the Proof Desk, which stays open on the server. */
    static void open(RuneProgrammerMenu desk) {
        Minecraft.getInstance().setScreen(new CiphersScreen(null, "", "", desk, null));
    }

    /** For the blank sheet in that hand. */
    public static void open(InteractionHand hand) {
        Minecraft.getInstance().setScreen(new CiphersScreen(null, "", "", null, hand));
    }

    static Component text(String name, Object... arguments) {
        return Component.translatable(KEY + name, arguments);
    }

    private Optional<RuneAnchorBlockEntity> entity() {
        return anchor != null && minecraft.level.getBlockEntity(anchor) instanceof RuneAnchorBlockEntity entity ? Optional.of(entity) : Optional.empty();
    }

    private Optional<Cipher> cipher() {
        return book.byId(chosen);
    }

    @Override
    protected void init() {
        panelWidth = Math.min(MOST_WIDTH, width - 2 * EDGE);
        panelHeight = Math.min(MOST_HEIGHT, height - 2 * EDGE);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        listWidth = (panelWidth - 2 * MARGIN - GAP) * 42 / 100;
        rightX = left + MARGIN + listWidth + GAP;
        rightWidth = left + panelWidth - MARGIN - rightX;
        book = CipherScribe.book(minecraft.player);
        List<Cipher> known = book.ciphers();
        if (cipher().isEmpty()) {
            chosen = known.isEmpty() ? "" : known.getFirst().id();
        }
        first = Math.clamp(first, 0, Math.max(0, known.size() - rows()));
        if (anchor != null) {
            Component back = text("function");
            int wide = font.width(back) + 14;
            addRenderableWidget(MathButton.iconAction(left + panelWidth - MARGIN - wide, top + 6, wide, TAB, back, back,
                    pressed -> ChalkFunctionScreen.open(anchor, inscribed), MathButton.Tone.NEUTRAL));
            keep = addRenderableWidget(MathButton.action(left + MARGIN, bottom() - BUTTON, listWidth, text("keep"), pressed -> KeepCipherScreen.open(anchor, inscribed, null), MathButton.Tone.PRIMARY));
        }
        if (desk != null) {
            Component back = text("desk");
            int wide = font.width(back) + 14;
            addRenderableWidget(MathButton.iconAction(left + panelWidth - MARGIN - wide, top + 6, wide, TAB, back, back, pressed -> onClose(), MathButton.Tone.NEUTRAL));
        }
        if (hand != null) {
            int x = left + panelWidth - MARGIN;
            for (SheetUse one : List.of(SheetUse.PHRASE, SheetUse.CIPHER)) {
                Component name = one.text("");
                int wide = font.width(name) + 14;
                x -= wide;
                addRenderableWidget(MathButton.tab(x, top + 6, wide, TAB, name, pressed -> {
                    use = one;
                    rebuildWidgets();
                }, () -> use == one));
                x -= 3;
            }
            if (use != SheetUse.CIPHER) {
                return;
            }
        }
        for (int i = first; i < Math.min(known.size(), first + rows()); i++) {
            Cipher one = known.get(i);
            addRenderableWidget(new CipherRow(left + MARGIN, listY() + (i - first) * ROW, listWidth - 3, ROW - 1, one, one.id().equals(chosen), () -> {
                chosen = one.id();
                sure = false;
                turn = 0;
                rebuildWidgets();
            }));
        }
        cipher().ifPresent(this::addActions);
        settle();
    }

    private void addActions(Cipher cipher) {
        int half = (rightWidth - 3) / 2;
        int y = bottom() - BUTTON;
        if (desk != null) {
            MathButton carry = addRenderableWidget(MathButton.action(rightX, y, rightWidth, text("carry"), pressed -> {
                PacketDistributor.sendToServer(new InscribeCipherPayload(cipher.id()));
                minecraft.setScreen(desk().awaiting(CipherTalisman.graph(cipher)));
            }, MathButton.Tone.PRIMARY));
            Component refusal = refusal(cipher);
            carry.active = refusal == null;
            carry.setTooltip(Tooltip.create(refusal == null ? text("carry.hint") : refusal));
            return;
        }
        if (hand != null) {
            MathButton write = addRenderableWidget(MathButton.action(rightX, y, rightWidth, text("sheet.write"), pressed -> {
                PacketDistributor.sendToServer(new WriteSheetPayload(hand == InteractionHand.OFF_HAND, cipher.id()));
                onClose();
            }, MathButton.Tone.PRIMARY));
            write.setTooltip(Tooltip.create(text("sheet.write.hint")));
            return;
        }
        if (anchor != null) {
            small = addRenderableWidget(MathButton.action(rightX, y, half, text("write.small"), pressed -> write(false), MathButton.Tone.PRIMARY));
            large = addRenderableWidget(MathButton.action(rightX + rightWidth - half, y, half, text("write.large"), pressed -> write(true), MathButton.Tone.PRIMARY));
            y -= BUTTON + 3;
            if (cipher.drawn().isPresent()) {
                Component ahead = Component.translatable("block.mathmod.rune_anchor.circle.wind." + turn * 2);
                Component said = text("turn", ahead);
                addRenderableWidget(MathButton.iconAction(rightX + PICTURE + 10, listY() + PICTURE + 4 - TAB, Math.min(rightWidth - PICTURE - 10, font.width(said) + 14), TAB, text("turn.hint"), said, pressed -> {
                    turn = (turn + 1) % 4;
                    rebuildWidgets();
                }, MathButton.Tone.NEUTRAL));
            }
        }
        addRenderableWidget(MathButton.action(rightX, y, half, text("change"), pressed -> KeepCipherScreen.open(anchor, inscribed, cipher), MathButton.Tone.NEUTRAL));
        MathButton forget = addRenderableWidget(MathButton.action(rightX + rightWidth - half, y, half, text(sure ? "forget.sure" : "forget"), pressed -> {
            if (sure) {
                PacketDistributor.sendToServer(new ForgetCipherPayload(cipher.id()));
            }
            sure = !sure;
            rebuildWidgets();
        }, MathButton.Tone.DANGER));
        forget.setTooltip(Tooltip.create(text("forget.hint")));
    }

    /** What the server would say no to, or {@code null}. */
    @Nullable
    private Component refusal(Cipher cipher) {
        return CipherTalisman.refusal(minecraft.player, cipher).orElseGet(() -> desk.canInscribe(CipherTalisman.graph(cipher)) ? null : desk.refusal(CipherTalisman.graph(cipher)));
    }

    private ProofDeskScreen desk() {
        return new ProofDeskScreen(desk, minecraft.player.getInventory(), Component.translatable("screen.mathmod.rune_programmer"));
    }

    /** Back to the desk, which would close with its screen. */
    @Override
    public void onClose() {
        if (desk != null) {
            minecraft.setScreen(desk());
        } else {
            super.onClose();
        }
    }

    private void write(boolean inLarge) {
        PacketDistributor.sendToServer(new WriteCipherPayload(anchor, chosen, inLarge, turn));
        onClose();
    }

    private int bottom() {
        return top + panelHeight - MARGIN;
    }

    private int listY() {
        return top + TOP;
    }

    private int rows() {
        return (bottom() - (anchor == null ? 0 : BUTTON + 4) - listY()) / ROW;
    }

    /** What the floor allows now. */
    private void settle() {
        entity().ifPresent(entity -> {
            boolean ready = CipherScribe.keepable(entity).isPresent();
            keep.active = ready;
            keep.setTooltip(Tooltip.create(text(ready ? "keep.hint" : entity.isProved() ? "keep.unreadable" : "keep.unproved")));
            cipher().ifPresent(cipher -> {
                settle(small, entity, cipher, false);
                settle(large, entity, cipher.turned(turn), true);
            });
        });
    }

    private void settle(MathButton button, RuneAnchorBlockEntity entity, Cipher cipher, boolean inLarge) {
        CipherScribe.Obstacle obstacle = CipherScribe.obstacle(minecraft.player, entity, cipher, inLarge).orElse(null);
        int price = CipherScribe.price(minecraft.player, entity, cipher, inLarge);
        button.active = obstacle == null || obstacle == CipherScribe.Obstacle.AS_CIRCLE;
        button.setTooltip(Tooltip.create(button.active ? text(inLarge ? obstacle == null ? "write.large.hint" : "write.large.circle" : "write.small.hint", price)
                : Component.translatable(obstacle.translationKey(), price)));
    }

    @Override
    public void tick() {
        if (anchor != null && (entity().isEmpty() || !ChalkItem.inscribes(ChalkItem.held(minecraft.player)) || !ChalkItem.reaches(minecraft.player, anchor))) {
            onClose();
        } else if (hand != null && !CipherSheets.isBlank(minecraft.player.getItemInHand(hand))) {
            onClose();
        } else if (++ticks % LOOK_AGAIN_TICKS == 0) {
            if (book.equals(CipherScribe.book(minecraft.player))) {
                settle();
            } else {
                rebuildWidgets();
            }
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
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int next = Math.clamp(first - (int) Math.signum(scrollY), 0, Math.max(0, book.ciphers().size() - rows()));
        if (mouseX < rightX && next != first) {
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
        if (use != SheetUse.CIPHER) {
            lines(graphics, use.text(".how"), left + MARGIN, listY() + 6, panelWidth - 2 * MARGIN, 16, MathGuiTheme.IVORY);
            return;
        }
        int known = book.ciphers().size();
        if (known == 0) {
            lines(graphics, text("none"), left + MARGIN, listY() + 2, listWidth, 9, MathGuiTheme.MUTED);
            lines(graphics, text("how"), rightX, listY() + 2, rightWidth, 14, MathGuiTheme.MUTED);
        } else if (hand == null) {
            Component count = text("count", known, CipherLimits.current().most());
            graphics.drawString(font, count, left + MARGIN + font.width(getTitle()) + 8, top + 10, MathGuiTheme.MUTED, false);
        }
        if (known > rows()) {
            int high = rows() * ROW - 1;
            int bar = Math.max(8, high * rows() / known);
            int y = listY() + (high - bar) * first / (known - rows());
            int x = left + MARGIN + listWidth;
            graphics.fill(x - 2, listY(), x, listY() + high, MathGuiTheme.SCROLL_TRACK);
            graphics.fill(x - 2, y, x, y + bar, MathGuiTheme.TEAL);
        }
        cipher().ifPresent(cipher -> drawChosen(graphics, cipher));
    }

    private void drawChosen(GuiGraphics graphics, Cipher cipher) {
        int y = listY();
        graphics.fill(rightX, y, rightX + PICTURE + 4, y + PICTURE + 4, MathGuiTheme.SURFACE);
        CipherIcons.draw(graphics, cipher.turned(turn), rightX + 2 + PICTURE / 2, y + 2 + PICTURE / 2, PICTURE);
        int x = rightX + PICTURE + 10;
        int room = rightWidth - PICTURE - 10;
        int after = lines(graphics, Component.literal(cipher.name()), x, y + 1, room, 2, MathGuiTheme.IVORY);
        after = lines(graphics, text(cipher.drawn().isPresent() ? "drawn" : "built"), x, after + 1, room, 1, MathGuiTheme.TEAL);
        if (!cipher.author().isEmpty()) {
            lines(graphics, text("by", cipher.author()), x, after + 1, room, 2, MathGuiTheme.MUTED);
        }
        y += PICTURE + 9;
        int end = bottom() - (anchor == null ? 1 : 2) * (BUTTON + 3);
        List<Component> told = new ArrayList<>(AnchorCircle.told(cipher.reading(false)));
        if (!cipher.gaps().isEmpty()) {
            told.addFirst(text("asks", String.join(", ", FunctionWords.gaps(cipher.gaps()).stream().map(Component::getString).toList())));
        }
        Component refusal = desk == null ? null : refusal(cipher);
        if (refusal != null) {
            y = lines(graphics, refusal, rightX, y, rightWidth, 3, MathGuiTheme.CORAL_SOFT) + 1;
        }
        for (Component line : told) {
            int left = (end - y) / LINE;
            if (left <= 0) {
                break;
            }
            y = lines(graphics, line, rightX, y, rightWidth, left, MathGuiTheme.IVORY) + 1;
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
}
