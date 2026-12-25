package com.mathmod.client.screen;

import com.mathmod.client.MatterIcons;
import com.mathmod.drawing.Mark;
import com.mathmod.errand.ErrandReport;
import com.mathmod.errand.ItemStock;
import com.mathmod.errand.ItemStore;
import com.mathmod.errand.NetworkWords;
import com.mathmod.network.NetworkBoardPayload;
import com.mathmod.network.NetworkBoardRequestPayload;
import com.mathmod.screen.NetworkBoardMenu;
import com.mathmod.screen.NetworkBoardMenu.Request;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** What a network has, and how each of its errands goes. New errands are still drawn with chalk. */
public final class NetworkBoardScreen extends AbstractContainerScreen<NetworkBoardMenu> {
    private static final String KEY = "screen.mathmod.network_board.";
    private static final int WIDTH = 302;
    private static final int HEIGHT = 228;
    private static final int MARGIN = 10;
    private static final int TOOLS_Y = 19;
    private static final int TAB_WIDTH = 64;
    private static final int SEARCH_X = MARGIN + 2 * (TAB_WIDTH + 4) + 2;
    private static final int LIST_Y = 44;
    private static final int CELL = 18;
    private static final int COLUMNS = 15;
    private static final int ROWS = 5;
    private static final int LINE = 35;
    private static final int LINES = 5;
    private static final int BAR_X = WIDTH - MARGIN - 4;
    private static final int LIST_RIGHT = BAR_X - 6;
    /** The buttons at the right end of an errand. */
    private static final int STEP_WIDTH = 16;
    private static final int SWITCH_WIDTH = 50;
    private static final int ORDER_WIDTH = 40;
    private static final int BUTTON_HEIGHT = 14;
    private static final int COUNT_WIDTH = 17;
    /** Three letters at full size would touch the count of the next item. */
    private static final float LONG_COUNT = 0.75F;

    private enum View { ITEMS, ERRANDS }

    /** The buttons of one line on the screen. */
    private record LineButtons(MathButton less, MathButton more, MathButton turn, MathButton order) {
        private void hide() {
            less.visible = false;
            more.visible = false;
            turn.visible = false;
            order.visible = false;
        }
    }

    private final StockList stock = new StockList();
    private final List<LineButtons> buttons = new ArrayList<>();
    private NetworkBoardPayload.State state;
    private List<ItemStock.Kind> items = List.of();
    /** They come before the items, because there are only a few of them. */
    private List<ItemStore.Tanked> tanked = List.of();
    private List<NetworkBoardPayload.Line> lines = List.of();
    private View view = View.ITEMS;
    private EditBox search;
    private String query = "";
    /** Whole rows above the first one that shows. */
    private int scroll;
    /** Where the thumb of the scrollbar is held, or -1. */
    private int held = -1;

    public NetworkBoardScreen(NetworkBoardMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = WIDTH;
        imageHeight = HEIGHT;
        titleLabelX = MARGIN;
        titleLabelY = 7;
    }

    /** News from the server, for the board that is open, or that waits behind the drawing of one of its lines. */
    public static void update(NetworkBoardPayload payload) {
        Screen shown = Minecraft.getInstance().screen instanceof RitualSceneScreen scene ? scene.before() : Minecraft.getInstance().screen;
        if (shown instanceof NetworkBoardScreen screen && screen.menu.containerId == payload.containerId()) {
            screen.state = payload.state();
            screen.stock.apply(payload.changes());
            screen.find();
        }
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(MathButton.tab(leftPos + MARGIN, topPos + TOOLS_Y, TAB_WIDTH, text("items"), button -> show(View.ITEMS), () -> view == View.ITEMS));
        addRenderableWidget(MathButton.tab(leftPos + MARGIN + TAB_WIDTH + 4, topPos + TOOLS_Y, TAB_WIDTH, text("errands"),
                button -> show(View.ERRANDS), () -> view == View.ERRANDS));
        search = addRenderableWidget(new EditBox(font, leftPos + SEARCH_X + 5, topPos + TOOLS_Y + 6, WIDTH - MARGIN - SEARCH_X - 10, 10, text("search")));
        search.setMaxLength(48);
        search.setBordered(false);
        search.setTextColor(MathGuiTheme.IVORY);
        search.setHint(MathGuiTheme.tooltipSecondary(text("search")));
        search.setValue(query);
        search.setResponder(written -> {
            query = written;
            scroll = 0;
            find();
        });
        buttons.clear();
        for (int row = 0; row < LINES; row++) {
            buttons.add(lineButtons(row));
        }
        show(view);
    }

    private LineButtons lineButtons(int row) {
        int y = topPos + LIST_Y + row * LINE + 2;
        int turnX = leftPos + LIST_RIGHT - SWITCH_WIDTH - 3;
        return new LineButtons(
                addRenderableWidget(step(turnX, y + BUTTON_HEIGHT + 2, "less", "-", row, Request.LESS)),
                addRenderableWidget(step(turnX + SWITCH_WIDTH - STEP_WIDTH, y + BUTTON_HEIGHT + 2, "more", "+", row, Request.MORE)),
                addRenderableWidget(MathButton.iconAction(turnX, y, SWITCH_WIDTH, BUTTON_HEIGHT, text("turn_off"), text("turn_off"),
                        button -> askLine(row, Request.SWITCH), MathButton.Tone.NEUTRAL)),
                addRenderableWidget(order(turnX - ORDER_WIDTH - 3, y + BUTTON_HEIGHT + 2, row)));
    }

    private MathButton order(int x, int y, int row) {
        MathButton button = MathButton.iconAction(x, y, ORDER_WIDTH, BUTTON_HEIGHT, text("order"), text("order"),
                pressed -> askLine(row, hasControlDown() ? Request.CANCEL : hasShiftDown() ? Request.ORDER_STACK : Request.ORDER), MathButton.Tone.NEUTRAL);
        button.setTooltip(Tooltip.create(text("order.tooltip")));
        return button;
    }

    private MathButton step(int x, int y, String name, String sign, int row, Request request) {
        MathButton button = MathButton.iconAction(x, y, STEP_WIDTH, BUTTON_HEIGHT, text(name), Component.literal(sign),
                pressed -> askLine(row, request), MathButton.Tone.NEUTRAL);
        button.setTooltip(Tooltip.create(text(name)));
        return button;
    }

    private void show(View next) {
        if (view != next) {
            scroll = 0;
        }
        view = next;
        menu.showSlots(view == View.ITEMS);
        find();
    }

    /** Opens the list of errands, for pictures of the screen. */
    public void showErrands() {
        show(View.ERRANDS);
    }

    /** Looks again for what the search asks, and puts the right buttons on the lines that show. */
    private void find() {
        items = stock.found(query);
        tanked = state == null ? List.of() : StockList.found(state.tanked(), query);
        lines = state == null ? List.of() : state.lines().stream()
                .filter(line -> PaletteSearch.matches(query, line.words().getString(), line.report().line().getString())).toList();
        scroll = Math.clamp(scroll, 0, mostScroll());
        for (int row = 0; row < buttons.size(); row++) {
            LineButtons at = buttons.get(row);
            if (view == View.ITEMS || scroll + row >= lines.size()) {
                at.hide();
                continue;
            }
            NetworkBoardPayload.Line line = lines.get(scroll + row);
            at.less.visible = line.dots() > 0;
            at.more.visible = line.dots() > 0;
            at.less.active = line.dots() > 1;
            at.more.active = line.dots() < Mark.MOST_DOTS;
            at.turn.visible = true;
            at.order.visible = line.ordered() >= 0;
            Component name = text(line.off() ? "turn_on" : "turn_off");
            at.turn.setMessage(name);
            at.turn.setFixedDisplayMessage(name);
        }
    }

    private int rows() {
        return view == View.ITEMS ? (tanked.size() + items.size() + COLUMNS - 1) / COLUMNS : lines.size();
    }

    private int rowsShown() {
        return view == View.ITEMS ? ROWS : LINES;
    }

    private int rowHeight() {
        return view == View.ITEMS ? CELL : LINE;
    }

    private int mostScroll() {
        return Math.max(0, rows() - rowsShown());
    }

    private ScrollbarLayout.Geometry bar() {
        int height = rowsShown() * rowHeight();
        return ScrollbarLayout.geometry(leftPos + BAR_X, topPos + LIST_Y, height, height, rows() * rowHeight(), scroll, mostScroll());
    }

    private void scrollTo(int row) {
        scroll = row;
        find();
    }

    private void ask(Request request, ItemStack kind, BlockPos of, int index) {
        PacketDistributor.sendToServer(new NetworkBoardRequestPayload(menu.containerId, request, kind, of, index));
    }

    private void askLine(int row, Request request) {
        if (scroll + row < lines.size()) {
            NetworkBoardPayload.Line line = lines.get(scroll + row);
            ask(request, ItemStack.EMPTY, line.pos(), line.index());
        }
    }

    // ---- input

    private boolean overItems(double mouseX, double mouseY) {
        return view == View.ITEMS && isHovering(MARGIN, LIST_Y, COLUMNS * CELL, ROWS * CELL, mouseX, mouseY);
    }

    /** The item under the mouse, or null. */
    private ItemStock.Kind itemAt(double mouseX, double mouseY) {
        int index = cellAt(mouseX, mouseY) - tanked.size();
        return index >= 0 && index < items.size() ? items.get(index) : null;
    }

    /** The number of the cell under the mouse, or -1. */
    private int cellAt(double mouseX, double mouseY) {
        if (!overItems(mouseX, mouseY)) {
            return -1;
        }
        int column = (int) (mouseX - leftPos - MARGIN) / CELL;
        int row = (int) (mouseY - topPos - LIST_Y) / CELL;
        return column >= 0 && column < COLUMNS && row >= 0 ? (scroll + row) * COLUMNS + column : -1;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        ScrollbarLayout.Geometry bar = bar();
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && bar.contains(mouseX, mouseY)) {
            held = bar.dragOffset(mouseY);
            scrollTo(bar.scrollAt(mouseY, held));
            return true;
        }
        boolean left = button == GLFW.GLFW_MOUSE_BUTTON_LEFT;
        if (overItems(mouseX, mouseY) && (left || button == GLFW.GLFW_MOUSE_BUTTON_RIGHT)) {
            setFocused(null);
            search.setFocused(false);
            ItemStock.Kind kind = itemAt(mouseX, mouseY);
            if (!menu.getCarried().isEmpty()) {
                ask(left ? Request.PUT : Request.PUT_ONE, ItemStack.EMPTY, BlockPos.ZERO, 0);
            } else if (kind != null) {
                ask(hasShiftDown() ? Request.TAKE_AWAY : left ? Request.TAKE : Request.TAKE_HALF, kind.item(), BlockPos.ZERO, 0);
            }
            return true;
        }
        // The buttons of a line lie on top of it.
        if (left && view == View.ERRANDS && getChildAt(mouseX, mouseY).isEmpty()
                && isHovering(MARGIN, LIST_Y, LIST_RIGHT - MARGIN, LINES * LINE, mouseX, mouseY)) {
            int row = scroll + (int) (mouseY - topPos - LIST_Y) / LINE;
            if (row < lines.size()) {
                RitualSceneScreen.ask(lines.get(row).pos());
                return true;
            }
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT && search.isMouseOver(mouseX, mouseY)) {
            search.setValue("");
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (held >= 0) {
            scrollTo(bar().scrollAt(mouseY, held));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        held = -1;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (isHovering(0, LIST_Y, WIDTH, rowsShown() * rowHeight(), mouseX, mouseY)) {
            scrollTo(scroll - (int) Math.signum(scrollY));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    /** Letters go to the search, also those that would close the screen. */
    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (search.isFocused() && key != GLFW.GLFW_KEY_ESCAPE && key != GLFW.GLFW_KEY_TAB) {
            search.keyPressed(key, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    /** A click on the list is not a click outside. */
    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        return mouseX < left || mouseY < top || mouseX >= left + imageWidth || mouseY >= top + imageHeight;
    }

    // ---- drawing

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        MathGuiTheme.fillChamfered(graphics, leftPos, topPos, imageWidth, imageHeight, MathGuiTheme.INK);
        MathGuiTheme.outlineChamfered(graphics, leftPos, topPos, imageWidth, imageHeight, MathGuiTheme.TEAL);
        int searchWidth = WIDTH - MARGIN - SEARCH_X;
        MathGuiTheme.fillChamfered(graphics, leftPos + SEARCH_X, topPos + TOOLS_Y, searchWidth, 20, MathGuiTheme.SURFACE);
        MathGuiTheme.outlineChamfered(graphics, leftPos + SEARCH_X, topPos + TOOLS_Y, searchWidth, 20,
                MathGuiTheme.textFieldOutline(search.isFocused(), search.isMouseOver(mouseX, mouseY)));
        if (view == View.ITEMS) {
            for (int row = 0; row < ROWS; row++) {
                for (int column = 0; column < COLUMNS; column++) {
                    cell(graphics, leftPos + MARGIN + column * CELL, topPos + LIST_Y + row * CELL);
                }
            }
            for (Slot slot : menu.slots) {
                cell(graphics, leftPos + slot.x - 1, topPos + slot.y - 1);
            }
        }
        ScrollbarLayout.Geometry bar = bar();
        if (bar.scrollable()) {
            graphics.fill(bar.trackX(), bar.trackY(), bar.trackX() + ScrollbarLayout.VISUAL_WIDTH, bar.trackY() + bar.trackHeight(), MathGuiTheme.SCROLL_TRACK);
            graphics.fill(bar.trackX(), bar.thumbY(), bar.trackX() + ScrollbarLayout.VISUAL_WIDTH, bar.thumbY() + bar.thumbHeight(), MathGuiTheme.TEAL);
        }
        if (view == View.ERRANDS) {
            for (int row = 0; row < LINES && scroll + row < lines.size(); row++) {
                errand(graphics, lines.get(scroll + row), leftPos + MARGIN, topPos + LIST_Y + row * LINE);
            }
        }
    }

    private static void cell(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + CELL, y + CELL, MathGuiTheme.GRID);
        graphics.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, MathGuiTheme.SURFACE);
    }

    /** One line: its item, what it says, how it goes. */
    private void errand(GuiGraphics graphics, NetworkBoardPayload.Line line, int x, int y) {
        int right = leftPos + LIST_RIGHT;
        MathGuiTheme.fillChamfered(graphics, x, y, right - x, LINE - 2, MathGuiTheme.SURFACE_ROW);
        int color = color(line.report());
        graphics.fill(x + 3, y + 4, x + 5, y + LINE - 6, color);
        if (!MatterIcons.draw(graphics, line.what(), x + 9, y + 8) && line.what().sign().texture().isPresent()) {
            SignPaletteScreen.draw(graphics, line.what().sign(), x + 17, y + 16);
        }
        int textX = x + 30;
        int textWidth = right - SWITCH_WIDTH - 8 - textX;
        // The reason why an errand stopped may need a second line.
        List<FormattedCharSequence> report = font.split(line.report().line(), textWidth - (line.ordered() >= 0 ? ORDER_WIDTH : 0));
        int top = report.size() > 1 ? y + 2 : y + 6;
        graphics.drawString(font, fit(line.ordered() > 0 ? text("ordered", line.brief(), line.ordered()) : line.brief(), textWidth), textX, top, line.off() ? MathGuiTheme.MUTED : MathGuiTheme.IVORY, false);
        for (int i = 0; i < Math.min(2, report.size()); i++) {
            graphics.drawString(font, report.get(i), textX, top + (report.size() > 1 ? 10 : 13) + i * 10, color, false);
        }
        if (line.dots() > 0) {
            String dots = Integer.toString(line.dots());
            graphics.drawString(font, dots, right - 3 - SWITCH_WIDTH / 2 - font.width(dots) / 2, y + BUTTON_HEIGHT + 7, MathGuiTheme.GOLD, false);
        }
    }

    private static int color(ErrandReport report) {
        return switch (report.state().mood()) {
            case WORKS -> MathGuiTheme.GREEN;
            case WAITS -> MathGuiTheme.GOLD;
            case STOPPED -> MathGuiTheme.CORAL;
        };
    }

    private String fit(Component text, int width) {
        String whole = text.getString();
        return font.width(whole) <= width ? whole : font.plainSubstrByWidth(whole, width - font.width("...")) + "...";
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, MathGuiTheme.IVORY, false);
        if (state == null) {
            return;
        }
        Component summary = view == View.ITEMS ? text("room", state.used(), state.slots()) : text("working",
                state.lines().stream().filter(line -> line.report().state().mood() == ErrandReport.Mood.WORKS).count(), state.lines().size());
        graphics.drawString(font, summary, WIDTH - MARGIN - font.width(summary), titleLabelY, MathGuiTheme.MUTED, false);
        if (view == View.ITEMS) {
            for (int index = scroll * COLUMNS; index < Math.min(tanked.size() + items.size(), (scroll + ROWS) * COLUMNS); index++) {
                int place = index - scroll * COLUMNS;
                int x = MARGIN + place % COLUMNS * CELL + 1;
                int y = LIST_Y + place / COLUMNS * CELL + 1;
                if (index < tanked.size()) {
                    tank(graphics, tanked.get(index), x, y);
                } else {
                    item(graphics, items.get(index - tanked.size()), x, y);
                }
            }
            if (overItems(mouseX, mouseY)) {
                int x = MARGIN + (mouseX - leftPos - MARGIN) / CELL * CELL + 1;
                int y = LIST_Y + (mouseY - topPos - LIST_Y) / CELL * CELL + 1;
                if (x < MARGIN + COLUMNS * CELL && y < LIST_Y + ROWS * CELL) {
                    renderSlotHighlight(graphics, x, y, 0);
                }
            }
        }
        Component empty = empty();
        if (empty != null) {
            int y = LIST_Y + rowsShown() * rowHeight() / 2 - 8;
            for (var part : font.split(empty, WIDTH - 60)) {
                graphics.drawString(font, part, (WIDTH - font.width(part)) / 2, y, MathGuiTheme.MUTED, true);
                y += 11;
            }
        }
    }

    /** What to say when the list has nothing, or null. */
    private Component empty() {
        if (!state.lit()) {
            return text("out");
        }
        if (rows() > 0) {
            return null;
        }
        if (!query.isBlank()) {
            return text("nothing_found");
        }
        return view == View.ERRANDS ? text("no_errands") : text(state.places() == 0 ? "no_store" : "no_items");
    }

    private void item(GuiGraphics graphics, ItemStock.Kind kind, int x, int y) {
        graphics.renderItem(kind.item(), x, y);
        graphics.renderItemDecorations(font, kind.item(), x, y, "");
        count(graphics, kind.count(), x, y);
    }

    /** A liquid shows itself, and the others their symbols. */
    private void tank(GuiGraphics graphics, ItemStore.Tanked tank, int x, int y) {
        if (!MatterIcons.draw(graphics, tank.what(), x, y)) {
            SignPaletteScreen.draw(graphics, tank.what().sign(), x + 8, y + 8);
        }
        count(graphics, tank.amount(), x, y);
    }

    private void count(GuiGraphics graphics, long number, int x, int y) {
        String count = StockList.shortCount(number);
        float scale = count.length() < 3 ? 1.0F : Math.min(LONG_COUNT, COUNT_WIDTH / (float) font.width(count));
        graphics.pose().pushPose();
        graphics.pose().translate(x + COUNT_WIDTH, y + 17, 200.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, count, -font.width(count), -font.lineHeight + 1, MathGuiTheme.ITEM_COUNT, true);
        graphics.pose().popPose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        ItemStock.Kind kind = itemAt(mouseX, mouseY);
        if (kind != null && menu.getCarried().isEmpty()) {
            List<Component> about = new ArrayList<>(getTooltipFromContainerItem(kind.item()));
            about.add(1, MathGuiTheme.tooltip(text("count", kind.count()), MathGuiTheme.GOLD));
            graphics.renderTooltip(font, about, kind.item().getTooltipImage(), kind.item(), mouseX, mouseY);
        }
        int cell = cellAt(mouseX, mouseY);
        if (cell >= 0 && cell < tanked.size() && menu.getCarried().isEmpty()) {
            ItemStore.Tanked tank = tanked.get(cell);
            MathTooltipRenderer.render(graphics, font, List.of(
                    MathGuiTheme.tooltipPrimary(NetworkWords.matter(tank.what()).copy()),
                    MathGuiTheme.tooltip(text("tanked", NetworkWords.quantity(tank.what(), tank.amount()), NetworkWords.quantity(tank.what(), tank.room())), MathGuiTheme.GOLD),
                    MathGuiTheme.tooltipSecondary(text("tanked.hint"))), mouseX, mouseY);
        }
        if (view == View.ERRANDS && isHovering(MARGIN, LIST_Y, LIST_RIGHT - MARGIN - SWITCH_WIDTH - 6, LINES * LINE, mouseX, mouseY)) {
            int index = scroll + (mouseY - topPos - LIST_Y) / LINE;
            if (index < lines.size()) {
                NetworkBoardPayload.Line line = lines.get(index);
                MathTooltipRenderer.render(graphics, font, List.of(
                        MathGuiTheme.tooltipPrimary(line.words().copy()),
                        MathGuiTheme.tooltip(line.report().line().copy(), color(line.report())),
                        MathGuiTheme.tooltipSecondary(text(line.sheet() ? "on_sheet" : "on_floor",
                                line.pos().getX(), line.pos().getY(), line.pos().getZ()))), mouseX, mouseY);
            }
        }
    }

    private static MutableComponent text(String key, Object... arguments) {
        return Component.translatable(KEY + key, arguments);
    }
}
