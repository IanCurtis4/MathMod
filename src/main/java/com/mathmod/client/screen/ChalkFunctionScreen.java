package com.mathmod.client.screen;

import com.mathmod.MathMod;
import com.mathmod.item.CipherScribe;
import com.mathmod.cipher.Cipher;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.ChalkFunction.Ask;
import com.mathmod.drawing.ChalkFunction.Choice;
import com.mathmod.drawing.ChalkFunction.Slot;
import com.mathmod.drawing.ChalkPlan;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.FallLine;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.figure.AnchorCircle;
import com.mathmod.guide.Lessons;
import com.mathmod.item.ChalkItem;
import com.mathmod.item.ChalkPieces;
import com.mathmod.item.ChalkPurse;
import com.mathmod.item.ChalkScribe;
import com.mathmod.item.Matters;
import com.mathmod.network.RitualSceneRequestPayload;
import com.mathmod.network.WriteFunctionPayload;
import com.mathmod.place.PlaceValue;
import com.mathmod.place.PlaceValues;
import com.mathmod.scene.Above;
import com.mathmod.scene.RitualScene;
import java.util.Objects;
import net.minecraft.util.FastColor;
import java.util.stream.Stream;
import java.util.Comparator;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.BlockItem;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import static com.mathmod.client.screen.FunctionWords.text;

/**
 * The function around an Anchor, built from choices: its steps on the left, what fits the chosen slot in the middle, and the
 * floor on the right. Nothing is typed. The floor only changes when the player asks for a guide or for chalk.
 */
public final class ChalkFunctionScreen extends Screen {
    private static final int MOST_WIDTH = 470;
    private static final int MOST_HEIGHT = 262;
    private static final int EDGE = 4;
    private static final int MARGIN = 7;
    private static final int TOP = 26;
    private static final int GAP = 7;
    /** Below this width the options and the floor take turns. */
    private static final int THREE_COLUMNS = 400;
    private static final int LINE = 10;
    private static final int CHIP = 14;
    private static final int ROW = 17;
    private static final int TAB = 16;
    private static final int DOT_TILE = 14;
    private static final int BUTTON = 20;
    private static final int PARAGRAPH = 5;
    private static final int INDENT = 12;
    private static final int SCROLL_STEP = 14;
    private static final int LOOK_AGAIN_TICKS = 10;
    /** Only while a piece stands over the Anchor, whose numbers the server knows. */
    private static final int ASK_TICKS = 20;
    private static final int NODE = 22;

    private record Area(int x, int y, int width, int height) {
        private int right() {
            return x + width;
        }

        private int bottom() {
            return y + height;
        }

        private boolean holds(double atX, double atY) {
            return atX >= x && atX < right() && atY >= y && atY < bottom();
        }
    }

    /** Words in a column that scrolls. */
    private record Words(FormattedCharSequence line, int x, int y, int color) {
    }

    /** One of the two columns that may be longer than the window. */
    private static final class Column {
        private Area area = new Area(0, 0, 0, 0);
        private final List<Words> words = new ArrayList<>();
        private int length;
        private int scroll;

        private int most() {
            return Math.max(0, length - area.height());
        }
    }

    private final BlockPos anchor;
    /** The ready theorem that the Anchor has, or nothing. */
    private final String inscribed;
    private final Column steps = new Column();
    private final Column options = new Column();
    private ChalkFunction function;
    private ChalkScribe.Manner manner;
    private Slot chosen;
    private List<Slot> slots = List.of();
    private ChalkScribe.Work work;
    private ChalkDrawing seen;
    private ChalkPlan planned;
    private int chalk;
    /** The names of the points that the place knows. */
    private List<String> points = List.of();
    /** What the player knows. */
    private List<Cipher> ciphers = List.of();
    /** What the window has learned from the player, or {@code null} for everything. */
    @Nullable
    private Set<String> usable;
    private int ticks;
    /** The steps give way to the nodes of the piece in the air. */
    private boolean airShows;
    private boolean pieceStands;
    /** The ritual as the server sees it, once it was asked. Only for a piece in the air. */
    @Nullable
    private Above above;
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private Area ground;
    private boolean narrow;
    /** In a narrow window, the floor shows instead of the options. */
    private boolean floorShows;
    @Nullable
    private FunctionFloor floor;
    private int floorX;
    private int floorY;
    private int saidY;
    private MathButton write;
    private MathButton guide;

    private ChalkFunctionScreen(BlockPos anchor, String inscribed, ChalkFunction function, ChalkScribe.Manner manner) {
        super(text("title"));
        this.anchor = anchor;
        this.inscribed = inscribed;
        this.function = function;
        this.manner = manner;
    }

    public static void open(BlockPos anchor, String inscribed) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.level.getBlockEntity(anchor) instanceof RuneAnchorBlockEntity entity) {
            ChalkDrawing floor = entity.drawing();
            if (!ChalkPieces.opens(minecraft.player)) {
                GuideScreen.openFirst(floor.marks().isEmpty() ? Lessons.of("jump") : Lessons.like("", floor), anchor, inscribed);
                return;
            }
            ChalkFunction function = ChalkFunction.of(entity.plan().traced(floor)).or(() -> ChalkFunction.of(entity.said())).orElseGet(() -> first(minecraft.player, entity));
            minecraft.setScreen(new ChalkFunctionScreen(anchor, inscribed, function, ChalkScribe.Manner.of(entity.plan().traced(floor))));
        }
    }

    /** The usual start, or one that the player knows. */
    private static ChalkFunction first(Player player, RuneAnchorBlockEntity entity) {
        Set<String> usable = ChalkPieces.usable(player, entity);
        if (ChalkPieces.knowsAll(player) || ChalkPieces.missing(ChalkFunction.FIRST, usable).isEmpty()) {
            return ChalkFunction.FIRST;
        }
        return ChalkFunction.FIRST.slots().stream().filter(slot -> slot.ask() == Ask.VERB).flatMap(slot -> ChalkFunction.FIRST.choices(slot).stream())
                .map(Choice::then).filter(function -> ChalkPieces.missing(function, usable).isEmpty()).findFirst().orElse(ChalkFunction.FIRST);
    }

    /** What the window does not have yet for a choice. */
    private List<String> missing(Choice choice) {
        return choice.chosen() || usable == null ? List.of() : ChalkPieces.missing(choice.then(), usable);
    }

    /** News about the ritual around the Anchor. */
    void show(RitualScene scene) {
        Above next = scene.pos().equals(anchor) ? scene.above().orElse(null) : above;
        if (!Objects.equals(next, above)) {
            above = next;
            if (airShows) {
                rebuild();
            }
        }
    }

    /** From the steps to the piece in the air, or back. */
    public void showAir(boolean shows) {
        airShows = shows;
        steps.scroll = 0;
        rebuild();
    }

    /** What is built now, for the check of the screens. */
    public ChalkFunction function() {
        return function;
    }

    @Nullable
    private RuneAnchorBlockEntity entity() {
        return minecraft.level.getBlockEntity(anchor) instanceof RuneAnchorBlockEntity entity ? entity : null;
    }

    private List<String> points() {
        return PlaceValues.around(minecraft.level, anchor).stream().filter(known -> known.value().held() instanceof PlaceValue.Point).map(known -> known.value().name()).toList();
    }

    private int chalkHeld() {
        return ChalkPurse.count(minecraft.player, ChalkScribe.kind(minecraft.player, manner));
    }

    @Override
    protected void init() {
        RuneAnchorBlockEntity entity = entity();
        if (entity == null) {
            return;
        }
        usable = ChalkPieces.knowsAll(minecraft.player) ? null : ChalkPieces.usable(minecraft.player, entity);
        points = points();
        ciphers = CipherScribe.book(minecraft.player).ciphers();
        slots = new ArrayList<>(function.slots());
        if (function.call().isEmpty() && ciphers.stream().noneMatch(Cipher::acts)) {
            // There is nothing to choose from.
            slots.removeIf(slot -> slot.ask() == Ask.CALL);
        }
        if (chosen == null || !slots.contains(chosen)) {
            chosen = slots.getFirst();
        }
        seen = entity.drawing();
        planned = entity.plan();
        chalk = chalkHeld();
        work = ChalkScribe.work(minecraft.player, entity, function, manner);

        panelWidth = Math.min(MOST_WIDTH, width - 2 * EDGE);
        panelHeight = Math.min(MOST_HEIGHT, height - 2 * EDGE);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        narrow = panelWidth < THREE_COLUMNS;
        int inside = panelWidth - 2 * MARGIN;
        int high = panelHeight - TOP - MARGIN;
        int first = narrow ? (inside - GAP) * 54 / 100 : (inside - 2 * GAP) * 38 / 100;
        int second = narrow ? inside - GAP - first : (inside - 2 * GAP) * 31 / 100;
        boolean piece = entity.solid().isPresent();
        airShows &= piece;
        pieceStands = piece;
        int tabs = piece ? TAB + 3 : 0;
        steps.area = new Area(left + MARGIN, top + TOP + tabs, first, high - tabs);
        int middleX = steps.area.right() + GAP;
        int under = narrow ? TAB + 3 : 0;
        ground = narrow ? new Area(middleX, top + TOP + under, second, high - under)
                : new Area(middleX + second + GAP, top + TOP, inside - first - second - 2 * GAP, high);
        List<Choice> amounts = function.amounts(chosen);
        int dots = amounts.isEmpty() ? 0 : DOT_TILE + LINE + 3;
        options.area = new Area(middleX, top + TOP + under + 12, second, high - under - 12 - dots);

        header();
        if (piece) {
            int half = (first - 2) / 2;
            addRenderableWidget(MathButton.tab(left + MARGIN, top + TOP, half, TAB, text("tab.steps"), pressed -> showAir(false), () -> !airShows));
            addRenderableWidget(MathButton.tab(left + MARGIN + first - half, top + TOP, half, TAB, text("tab.above"), pressed -> showAir(true), () -> airShows));
        }
        if (airShows) {
            addNodes();
        } else {
            addSteps();
        }
        if (narrow) {
            int half = (second - 2) / 2;
            addRenderableWidget(MathButton.tab(middleX, top + TOP, half, TAB, text("tab.options"), pressed -> turn(false), () -> !floorShows));
            addRenderableWidget(MathButton.tab(middleX + second - half, top + TOP, half, TAB, text("tab.floor"), pressed -> turn(true), () -> floorShows));
        }
        if (!narrow || !floorShows) {
            addOptions();
            addAmounts(amounts);
        }
        floor = null;
        if (!narrow || floorShows) {
            addFloor();
        }
    }

    private void header() {
        int x = left + panelWidth - MARGIN - 14;
        MathButton help = MathButton.iconAction(x, top + 6, 14, TAB, Component.translatable("guide.mathmod.screen.open"), Component.literal("?"),
                pressed -> GuideScreen.open(seen.marks().isEmpty() ? Lessons.of("jump") : Lessons.like("", seen)), MathButton.Tone.NEUTRAL);
        help.setTooltip(Tooltip.create(help.getMessage()));
        List<MathButton> buttons = new ArrayList<>();
        x = headerButton(buttons, x, "theorems", () -> SignPaletteScreen.open(anchor, inscribed, true));
        x = headerButton(buttons, x, "ciphers", () -> CiphersScreen.open(anchor, inscribed, ""));
        x = headerButton(buttons, x, "values", () -> PlaceValuesScreen.open(anchor, inscribed));
        if (seen.hasChalk()) {
            headerButton(buttons, x, "signs", () -> SignPaletteScreen.open(anchor, inscribed, false));
        }
        buttons.reversed().forEach(this::addRenderableWidget);
        addRenderableWidget(help);
    }

    private int headerButton(List<MathButton> buttons, int right, String name, Runnable opens) {
        Component label = text(name);
        int wide = font.width(label) + (narrow ? 8 : 14);
        MathButton button = MathButton.iconAction(right - 3 - wide, top + 6, wide, TAB, label, label,
                pressed -> opens.run(), MathButton.Tone.NEUTRAL);
        button.setTooltip(Tooltip.create(text(name + ".hint")));
        buttons.add(button);
        return right - 3 - wide;
    }

    private void turn(boolean toFloor) {
        floorShows = toFloor;
        rebuild();
    }

    /** Puts a function in the place of this one, as a choice does. */
    private void choose(Choice choice) {
        function = choice.then();
        rebuild();
    }

    private void choose(Slot slot) {
        boolean other = !slot.equals(chosen);
        chosen = slot;
        floorShows = false;
        if (other) {
            options.scroll = 0;
        }
        rebuild();
    }

    /** The widgets change with every choice, so the one that has the focus is found again by what it stands for. */
    private void rebuild() {
        Object focus = getFocused() instanceof Piece piece ? piece.key : null;
        rebuildWidgets();
        for (GuiEventListener listener : children()) {
            if (focus != null && listener instanceof Piece piece && piece.key.equals(focus)) {
                setFocused(piece);
                break;
            }
        }
    }

    // ---- the steps on the left

    /** Puts words and slots one after the other, and goes to the next line when there is no more room. */
    private final class Flow {
        private int x;
        private int y;

        private void line(int gap) {
            y += x == 0 && y == 0 ? 0 : CHIP + 3 + gap;
            x = 0;
        }

        private void say(Component words, int color) {
            int wide = font.width(words);
            if (x > INDENT && x + wide > steps.area.width() - 4) {
                y += CHIP + 2;
                x = INDENT;
            }
            steps.words.add(new Words(words.getVisualOrderText(), x, y + 3, color));
            x += wide + 4;
        }

        private void slot(Slot slot) {
            Component value = FunctionWords.value(function, slot);
            int wide = Math.min(font.width(value) + 10, steps.area.width() - 4 - INDENT);
            if (x > INDENT && x + wide > steps.area.width() - 4) {
                y += CHIP + 2;
                x = INDENT;
            }
            boolean open = slot.ask() == Ask.CORNER && function.answer(slot) instanceof Answer.Usual;
            addRenderableWidget(new Piece(steps, slot, steps.area.x() + x, y, wide, CHIP, value, () -> choose(slot)) {
                @Override
                void paint(GuiGraphics graphics, int atX, int atY, boolean lit) {
                    chip(graphics, atX, atY, width, slot.equals(chosen), open, lit);
                    int color = slot.equals(chosen) ? MathGuiTheme.TEAL : open ? MathGuiTheme.GOLD : MathGuiTheme.IVORY;
                    graphics.drawString(font, cut(getMessage(), width - 8), atX + 5, atY + 3, color, false);
                }
            });
            x += wide + 4;
        }
    }

    private void addSteps() {
        steps.words.clear();
        Flow flow = new Flow();
        int phrase = 0;
        boolean inner = false;
        for (Slot slot : slots) {
            boolean first = slot.ask() == Ask.CORNER && !slot.inner() && slot.question() == function.phrases().get(slot.phrase()).kind().questions().getFirst();
            if (first) {
                flow.line(slot.phrase() > phrase ? PARAGRAPH : 0);
                phrase = slot.phrase();
            }
            switch (slot.ask()) {
                case UNTIL, BECOMES, CHANCE, NOTICE, CALL -> {
                    flow.line(0);
                    pipe(flow);
                    flow.say(text("step." + slot.ask().name().toLowerCase(Locale.ROOT)), MathGuiTheme.MUTED);
                }
                case VERB -> {
                    flow.line(0);
                    pipe(flow);
                }
                case FROM, FRAME, START, END -> flow.say(text("step." + slot.ask().name().toLowerCase(Locale.ROOT)), MathGuiTheme.MUTED);
                case MORE -> flow.line(PARAGRAPH);
                case CHOICE -> {
                    flow.line(PARAGRAPH);
                    phrase = slot.phrase();
                    flow.say(text("step.choice"), MathGuiTheme.MUTED);
                }
                case CORNER -> {
                    if (slot.inner() && !inner) {
                        flow.line(0);
                        flow.x = INDENT;
                        flow.say(text("step.inner"), MathGuiTheme.MUTED);
                    }
                }
            }
            inner = slot.inner();
            flow.slot(slot);
        }
        manners(flow);
        int y = flow.y + CHIP + PARAGRAPH + 2;
        boolean byHand = entity().hand().isPresent();
        // The words of the hand, with its bonus, only while the window says the same.
        CircleReading said = work.obstacle().filter(ChalkScribe.Obstacle.BY_HAND::equals).isPresent() ? entity().circle() : CircleReading.of(work.target());
        for (Component line : AnchorCircle.told(said)) {
            y = paragraph(line, y, MathGuiTheme.GOLD);
        }
        if (byHand) {
            y = paragraph(text("by_hand"), y, MathGuiTheme.CORAL_SOFT);
        }
        if (!function.gaps().isEmpty()) {
            y = paragraph(text("open", String.join(", ", function.gaps().stream().map(gap -> FunctionWords.value(function, gap).getString()).toList())), y, MathGuiTheme.MUTED);
        }
        y += PARAGRAPH;
        for (String line : FunctionWords.code(function)) {
            y = code(line, y);
        }
        if (!inscribed.isEmpty()) {
            y = paragraph(text("silent"), y + PARAGRAPH, MathGuiTheme.CORAL_SOFT);
        }
        steps.length = y;
        steps.scroll = Math.clamp(steps.scroll, 0, steps.most());
    }

    // ---- the piece in the air

    /** Each node with its value, what it does and what is wrong, and then what all of them make of the circle. */
    private void addNodes() {
        steps.words.clear();
        if (above == null) {
            steps.length = paragraph(text("above.wait"), 0, MathGuiTheme.MUTED);
            steps.scroll = 0;
            return;
        }
        int wide = steps.area.width() - 4;
        Component model = text("above.model");
        List<FormattedCharSequence> asks = font.split((FormattedText) model, wide - 10);
        addRenderableWidget(new Piece(steps, "model", steps.area.x(), 0, wide, 6 + asks.size() * LINE, model, () -> RitualSceneScreen.ask(anchor)) {
            @Override
            void paint(GuiGraphics graphics, int atX, int atY, boolean lit) {
                graphics.fill(atX, atY, atX + width, atY + height, lit ? MathGuiTheme.SURFACE_RAISED : MathGuiTheme.SURFACE);
                graphics.renderOutline(atX, atY, width, height, lit ? MathGuiTheme.IVORY : MathGuiTheme.TEAL);
                for (int i = 0; i < asks.size(); i++) {
                    graphics.drawString(font, asks.get(i), atX + 5, atY + 4 + i * LINE, MathGuiTheme.TEAL, false);
                }
            }
        });
        int y = 6 + asks.size() * LINE + PARAGRAPH;
        for (Above.Told told : above.nodes()) {
            boolean near = ChalkItem.reaches(minecraft.player, told.at());
            Component name = FormulaPanel.name(told);
            Piece row = addRenderableWidget(new Piece(steps, told.at(), steps.area.x(), y, wide, NODE, name, () -> {
                if (near) {
                    NodeSignScreen.open(told.at(), this);
                }
            }) {
                @Override
                void paint(GuiGraphics graphics, int atX, int atY, boolean lit) {
                    graphics.fill(atX, atY, atX + width, atY + height, lit && near ? MathGuiTheme.SURFACE_RAISED : MathGuiTheme.SURFACE);
                    graphics.renderOutline(atX, atY, width, height, told.warns().isPresent() ? MathGuiTheme.CORAL_SOFT : lit ? MathGuiTheme.IVORY : MathGuiTheme.BORDER_STRONG);
                    told.mark().ifPresent(mark -> FormulaPanel.symbol(graphics, mark, atX + 11, atY + NODE / 2, 9));
                    int now = font.width(told.now());
                    graphics.drawString(font, cut(getMessage(), width - 31 - now), atX + 23, atY + 7, told.mark().isPresent() ? MathGuiTheme.IVORY : MathGuiTheme.MUTED, false);
                    graphics.drawString(font, told.now(), atX + width - 4 - now, atY + 7, MathGuiTheme.TEAL, false);
                }
            });
            row.setTooltip(Tooltip.create(name.copy().append("\n").append(MathGuiTheme.tooltipSecondary(text(near ? "above.write" : "above.far").copy()))));
            y = paragraph(told.says(), y + NODE + 2, MathGuiTheme.MUTED);
            if (told.warns().isPresent()) {
                y = paragraph(told.warns().get(), y, MathGuiTheme.CORAL_SOFT);
            }
            y += PARAGRAPH;
        }
        for (Component line : above.lines()) {
            y = paragraph(line, y, MathGuiTheme.GOLD) + 2;
        }
        steps.length = y;
        steps.scroll = Math.clamp(steps.scroll, 0, steps.most());
    }

    /** What goes with the function: a line beside it, and the colour. Each press goes on to the next one. */
    private void manners(Flow flow) {
        if (ChalkScribe.opensFalls(minecraft.player) || manner.fall().isPresent()) {
            List<Optional<Sign>> falls = new ArrayList<>(List.of(Optional.empty()));
            ChalkDrawing alone = FallLine.in(work.target()).rest();
            Stream.of(Sign.HEAT, Sign.ORDER).filter(sign -> manner.fall().filter(sign::equals).isPresent() || FallLine.beside(alone, sign).isPresent()).forEach(sign -> falls.add(Optional.of(sign)));
            manner(flow, "fall", manner.fall().<Component>map(sign -> Component.translatable(sign.translationKey())).orElseGet(() -> text("manner.fall.none")),
                    falls.size(), () -> manner = new ChalkScribe.Manner(next(falls, manner.fall()), manner.color()));
        }
        if (ChalkScribe.opensColors(minecraft.player)) {
            List<ChalkColor> colors = List.of(ChalkColor.values());
            manner(flow, "color", manner.color() == ChalkColor.WHITE ? Component.translatable("experience.mathmod.value.color.white") : Component.translatable("attribute.mathmod." + manner.color().id()),
                    colors.size(), () -> manner = new ChalkScribe.Manner(manner.fall(), next(colors, manner.color())));
        }
    }

    private static <T> T next(List<T> all, T now) {
        return all.get((all.indexOf(now) + 1) % all.size());
    }

    private void manner(Flow flow, String name, Component value, int many, Runnable turns) {
        flow.line(name.equals("fall") ? PARAGRAPH : 0);
        flow.say(text("manner." + name), MathGuiTheme.MUTED);
        int wide = Math.min(font.width(value) + 10, steps.area.width() - 4 - flow.x);
        Piece piece = addRenderableWidget(new Piece(steps, "manner " + name, steps.area.x() + flow.x, flow.y, wide, CHIP, value, () -> {
            if (many > 1) {
                turns.run();
                rebuild();
            }
        }) {
            @Override
            void paint(GuiGraphics graphics, int atX, int atY, boolean lit) {
                chip(graphics, atX, atY, width, false, false, lit);
                graphics.drawString(font, cut(getMessage(), width - 8), atX + 5, atY + 3, name.equals("color") ? FastColor.ARGB32.opaque(manner.color().rgb()) : MathGuiTheme.IVORY, false);
            }
        });
        piece.setTooltip(Tooltip.create(text("manner." + name + ".hint")));
        flow.x += wide + 4;
    }

    private void pipe(Flow flow) {
        flow.say(Component.literal("|>"), MathGuiTheme.TEAL);
    }

    /** What does not fit goes on below, further in than its own line. */
    private int code(String line, int y) {
        String told = line.stripLeading();
        int indent = font.width(line) - font.width(told);
        int x = indent;
        for (FormattedText part : font.getSplitter().splitLines(told, steps.area.width() - 5 - indent - INDENT, Style.EMPTY)) {
            steps.words.add(new Words(Component.literal(part.getString()).getVisualOrderText(), x, y, MathGuiTheme.TEAL));
            x = indent + INDENT;
            y += LINE;
        }
        return y;
    }

    private int paragraph(Component words, int y, int color) {
        for (FormattedCharSequence line : font.split(words, steps.area.width() - 5)) {
            steps.words.add(new Words(line, 0, y, color));
            y += LINE;
        }
        return y;
    }

    private static void chip(GuiGraphics graphics, int x, int y, int width, boolean on, boolean open, boolean lit) {
        graphics.fill(x, y, x + width, y + CHIP, on ? MathGuiTheme.SURFACE_SELECTED : lit ? MathGuiTheme.SURFACE_RAISED : MathGuiTheme.SURFACE);
        int color = lit ? MathGuiTheme.IVORY : on ? MathGuiTheme.TEAL : open ? MathGuiTheme.GOLD : MathGuiTheme.BORDER_STRONG;
        if (!open) {
            graphics.renderOutline(x, y, width, CHIP, color);
            return;
        }
        for (int at = 0; at < width; at += 5) {
            graphics.fill(x + at, y, Math.min(x + at + 3, x + width), y + 1, color);
            graphics.fill(x + at, y + CHIP - 1, Math.min(x + at + 3, x + width), y + CHIP, color);
        }
        for (int at = 0; at < CHIP; at += 5) {
            graphics.fill(x, y + at, x + 1, Math.min(y + at + 3, y + CHIP), color);
            graphics.fill(x + width - 1, y + at, x + width, Math.min(y + at + 3, y + CHIP), color);
        }
    }

    // ---- what fits, in the middle

    private void addOptions() {
        options.words.clear();
        int y = 0;
        List<Choice> choices = new ArrayList<>(function.choices(chosen, points, ciphers, blocks()));
        // What can be used now goes first.
        choices.sort(Comparator.comparing(choice -> !missing(choice).isEmpty()));
        boolean parted = false;
        for (Choice choice : choices) {
            List<String> missing = missing(choice);
            boolean locked = !missing.isEmpty();
            if (locked && !parted) {
                parted = true;
                y += y == 0 ? 0 : PARAGRAPH;
                for (FormattedCharSequence line : font.split(text("unlearned"), options.area.width() - 5)) {
                    options.words.add(new Words(line, 0, y, MathGuiTheme.GOLD));
                    y += LINE;
                }
                y += 2;
            }
            Component name = FunctionWords.name(chosen, choice);
            // A long name goes on in a second line, so that it is never cut.
            List<FormattedCharSequence> lines = font.split((FormattedText) name, options.area.width() - 4 - 23);
            int high = ROW + (lines.size() - 1) * LINE;
            Piece row = addRenderableWidget(new Piece(options, List.of(chosen, name.getString()), options.area.x(), y, options.area.width() - 4, high - 1, name, () -> {
                if (!locked) {
                    choose(choice);
                }
            }) {
                @Override
                void paint(GuiGraphics graphics, int atX, int atY, boolean lit) {
                    graphics.fill(atX, atY, atX + width, atY + height, choice.chosen() ? MathGuiTheme.SURFACE_SELECTED : lit && !locked ? MathGuiTheme.SURFACE_RAISED : MathGuiTheme.SURFACE);
                    if (lit || choice.chosen()) {
                        graphics.renderOutline(atX, atY, width, height, locked ? MathGuiTheme.BORDER_STRONG : lit ? MathGuiTheme.IVORY : MathGuiTheme.TEAL);
                    }
                    icon(graphics, choice, atX + 10, atY + height / 2);
                    for (int i = 0; i < lines.size(); i++) {
                        graphics.drawString(font, lines.get(i), atX + 21, atY + 4 + i * LINE, locked ? MathGuiTheme.MUTED : choice.none() ? MathGuiTheme.GOLD : choice.chosen() ? MathGuiTheme.TEAL : MathGuiTheme.IVORY, false);
                    }
                    if (locked) {
                        // Over its picture too.
                        graphics.fill(atX + 1, atY + 1, atX + 20, atY + height - 1, MathGuiTheme.LOCKED_VEIL);
                    }
                }
            });
            MutableComponent told = Component.empty().append(name).append("\n").append(MathGuiTheme.tooltipSecondary(FunctionWords.hint(chosen, choice).copy()));
            row.setTooltip(Tooltip.create(locked ? told.append("\n").append(MathGuiTheme.tooltip(text("unlearned.how", ChalkPieces.names(missing)).copy(), MathGuiTheme.GOLD)) : told));
            y += high;
        }
        options.length = y;
        options.scroll = Math.clamp(options.scroll, 0, options.most());
    }

    /** Blocks that keep something: those that the player has at hand, each with its widest group, and then the usual ones. */
    private static List<String> blocks() {
        Set<String> names = new LinkedHashSet<>();
        FormulaPanel.atHand().stream().filter(stack -> stack.getItem() instanceof BlockItem item && item.getBlock().defaultBlockState().hasBlockEntity()
                && !BuiltInRegistries.BLOCK.getKey(item.getBlock()).getNamespace().equals(MathMod.MOD_ID)).forEach(stack -> names.addAll(Matters.blocks(stack).stream().limit(2).toList()));
        names.addAll(List.of("minecraft:chest", "minecraft:barrel"));
        return List.copyOf(names);
    }

    /** The dots of the symbol that was chosen, under what can be chosen. */
    private void addAmounts(List<Choice> amounts) {
        if (amounts.isEmpty()) {
            return;
        }
        int wide = Math.min(DOT_TILE, options.area.width() / amounts.size());
        for (int i = 0; i < amounts.size(); i++) {
            Choice choice = amounts.get(i);
            Component number = Component.literal(Integer.toString(choice.amount()));
            addRenderableWidget(new Piece(null, "dots " + choice.amount(), options.area.x() + i * wide, options.area.bottom() + LINE + 2, wide, DOT_TILE, number, () -> choose(choice)) {
                @Override
                void paint(GuiGraphics graphics, int atX, int atY, boolean lit) {
                    graphics.fill(atX, atY, atX + width - 1, atY + height, choice.chosen() ? MathGuiTheme.SURFACE_SELECTED : lit ? MathGuiTheme.SURFACE_RAISED : MathGuiTheme.SURFACE);
                    if (lit || choice.chosen()) {
                        graphics.renderOutline(atX, atY, width - 1, height, lit ? MathGuiTheme.IVORY : MathGuiTheme.TEAL);
                    }
                    graphics.drawCenteredString(font, getMessage(), atX + width / 2, atY + 3, choice.chosen() ? MathGuiTheme.TEAL : MathGuiTheme.IVORY);
                }
            });
        }
    }

    private void icon(GuiGraphics graphics, Choice choice, int x, int y) {
        if (choice.kind() != null) {
            // The figure that says it: as many corners as it has questions.
            corners(graphics, x, y, choice.kind() == Kind.CARRY ? 2 : choice.kind().questions().size(), 1);
        } else if (choice.frame() != null) {
            corners(graphics, x, y, choice.frame().corners(), choice.frame().step());
        } else if (choice.sign() == Sign.TOWARD) {
            PlaceGlyphs.draw(graphics, choice.matter(), x, y, 2, MathGuiTheme.IVORY);
        } else if (choice.sign() == Sign.CIPHER) {
            CipherIcons.copy(graphics, choice.matter(), x, y);
        } else if (choice.sign() == Sign.PROPERTY || choice.sign() == Sign.BLOCK) {
            FormulaPanel.symbol(graphics, new Mark(Spot.CENTER, choice.sign(), 0, choice.matter()), x, y, 0);
        } else if (choice.sign() != null && choice.sign() != Sign.AMOUNT) {
            SignPaletteScreen.draw(graphics, choice.sign(), x, y);
        } else if (choice.sign() == Sign.AMOUNT) {
            FormulaPanel.symbol(graphics, new Mark(Spot.CENTER, Sign.AMOUNT, 5), x, y, 5);
        } else if (choice.amount() > 0) {
            corners(graphics, x, y, 24, 1);
        } else {
            graphics.renderOutline(x - 4, y - 4, 9, 9, MathGuiTheme.GOLD);
            graphics.fill(x - 1, y - 4, x + 2, y + 5, MathGuiTheme.SURFACE);
        }
    }

    /** A figure so small that it is only its lines. */
    private static void corners(GuiGraphics graphics, int x, int y, int corners, int step) {
        for (int i = 0; i < corners; i++) {
            Spot from = Spot.CENTER.at(6.0D, Math.PI * 2.0D * i / corners);
            Spot to = Spot.CENTER.at(6.0D, Math.PI * 2.0D * (i + step) / corners);
            for (int at = 0; at <= 12; at++) {
                Spot spot = from.toward(to, at / 12.0D);
                int pixelX = x + (int) Math.round(spot.x());
                int pixelY = y + (int) Math.round(spot.z());
                graphics.fill(pixelX, pixelY, pixelX + 1, pixelY + 1, MathGuiTheme.IVORY);
            }
        }
    }

    // ---- the floor on the right

    private void addFloor() {
        int said = 3 * LINE + 2;
        int size = Math.min(ground.width(), ground.height() - 12 - said - 2 * BUTTON - 2);
        floor = new FunctionFloor(work, seen, size);
        floorX = ground.x() + (ground.width() - size) / 2;
        floorY = ground.y() + 12;
        saidY = floorY + size + 3;
        write = addRenderableWidget(MathButton.action(ground.x(), ground.bottom() - 2 * BUTTON - 2, ground.width(), text("write"), pressed -> send(true), MathButton.Tone.PRIMARY));
        write.active = work.obstacle().isEmpty();
        guide = addRenderableWidget(MathButton.action(ground.x(), ground.bottom() - BUTTON, ground.width(), text("guide"), pressed -> send(false), MathButton.Tone.RESOURCE));
        guide.active = !work.plan().isEmpty() && !work.plan().equals(planned);
    }

    private void send(boolean inChalk) {
        PacketDistributor.sendToServer(new WriteFunctionPayload(anchor, function, manner, inChalk));
    }

    private Component said() {
        return work.obstacle().<Component>map(obstacle -> Component.translatable(obstacle.translationKey(), work.about()))
                .orElseGet(() -> text(work.plan().equals(planned) ? "price_guided" : "price", work.count()));
    }

    // ---- the window

    @Override
    public void tick() {
        RuneAnchorBlockEntity entity = entity();
        if (entity == null || !ChalkItem.reaches(minecraft.player, anchor) || !ChalkItem.inscribes(ChalkItem.held(minecraft.player))) {
            onClose();
            return;
        }
        if (entity.solid().isPresent() && ticks % ASK_TICKS == 0) {
            PacketDistributor.sendToServer(new RitualSceneRequestPayload(anchor, RitualSceneRequestPayload.Ask.SCENE));
        }
        if (entity.drawing() != seen || entity.plan() != planned || chalk != chalkHeld() || ticks % LOOK_AGAIN_TICKS == 0 && !points.equals(points()) || entity.solid().isPresent() != pieceStands) {
            rebuild();
        }
        ticks++;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        int many = key - GLFW.GLFW_KEY_0;
        Optional<Choice> amount = function.amounts(chosen).stream().filter(choice -> choice.amount() == many).findFirst();
        if (many >= 0 && amount.isPresent()) {
            choose(amount.get());
            return true;
        }
        if (minecraft.options.keyInventory.matches(key, scanCode)) {
            onClose();
            return true;
        }
        boolean used = super.keyPressed(key, scanCode, modifiers);
        if (getFocused() instanceof Piece piece && piece.column != null) {
            // The focus went on to something that is scrolled away.
            Column column = piece.column;
            column.scroll = Math.clamp(column.scroll, Math.max(0, piece.at + piece.getHeight() - column.area.height()), piece.at);
        }
        return used;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        for (Column column : List.of(steps, options)) {
            if (column.area.holds(mouseX, mouseY) && (column == steps || !narrow || !floorShows)) {
                column.scroll = Math.clamp(column.scroll - (int) Math.round(scrollY * SCROLL_STEP), 0, column.most());
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Without the blur, so that the floor can still be seen around the panel. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (work == null) {
            return;
        }
        MathGuiTheme.fillChamfered(graphics, left, top, panelWidth, panelHeight, MathGuiTheme.INK);
        MathGuiTheme.outlineChamfered(graphics, left, top, panelWidth, panelHeight, MathGuiTheme.GOLD);
        graphics.drawString(font, getTitle(), left + MARGIN, top + 10, MathGuiTheme.GOLD, false);
        graphics.enableScissor(steps.area.x(), steps.area.y(), steps.area.right(), steps.area.bottom());
        steps.words.forEach(words -> graphics.drawString(font, words.line(), steps.area.x() + words.x(), steps.area.y() + words.y() - steps.scroll, words.color(), false));
        graphics.disableScissor();
        scrollBar(graphics, steps);
        if (!narrow || !floorShows) {
            graphics.drawString(font, cut(FunctionWords.question(chosen), options.area.width()), options.area.x(), options.area.y() - 11, MathGuiTheme.TEAL, false);
            graphics.enableScissor(options.area.x(), options.area.y(), options.area.right(), options.area.bottom());
            options.words.forEach(words -> graphics.drawString(font, words.line(), options.area.x() + words.x(), options.area.y() + words.y() - options.scroll, words.color(), false));
            graphics.disableScissor();
            scrollBar(graphics, options);
            if (!function.amounts(chosen).isEmpty()) {
                graphics.drawString(font, text(chosen.ask() == Ask.NOTICE ? "dots_wait" : "dots"), options.area.x(), options.area.bottom() + 2, MathGuiTheme.MUTED, false);
            }
        }
        if (floor != null) {
            graphics.drawString(font, text("floor"), ground.x(), ground.y() + 1, MathGuiTheme.TEAL, false);
            floor.draw(graphics, floorX, floorY);
            int y = saidY;
            boolean stops = work.obstacle().filter(obstacle -> obstacle != ChalkScribe.Obstacle.ALREADY).isPresent();
            for (FormattedCharSequence line : font.split((FormattedText) said(), ground.width())) {
                graphics.drawString(font, line, ground.x(), y, stops ? MathGuiTheme.CORAL_SOFT : MathGuiTheme.MUTED, false);
                y += LINE;
            }
        }
    }

    private static void scrollBar(GuiGraphics graphics, Column column) {
        if (column.most() == 0) {
            return;
        }
        int high = column.area.height();
        int bar = Math.max(8, high * high / column.length);
        int y = column.area.y() + (high - bar) * column.scroll / column.most();
        graphics.fill(column.area.right() - 2, column.area.y(), column.area.right(), column.area.bottom(), MathGuiTheme.SCROLL_TRACK);
        graphics.fill(column.area.right() - 2, y, column.area.right(), y + bar, MathGuiTheme.TEAL);
    }

    private String cut(Component words, int room) {
        String all = words.getString();
        return font.width(all) <= room ? all : font.plainSubstrByWidth(all, room - font.width("...")) + "...";
    }

    /** Something to press, which goes along with its column. */
    private abstract static class Piece extends AbstractButton {
        @Nullable
        private final Column column;
        /** What it stands for, after everything was put anew. */
        private final Object key;
        /** Its place in the column, or on the screen without one. */
        private final int at;
        private final Runnable press;

        private Piece(@Nullable Column column, Object key, int x, int at, int width, int height, Component name, Runnable press) {
            super(x, at, width, height, name);
            this.column = column;
            this.key = key;
            this.at = at;
            this.press = press;
        }

        abstract void paint(GuiGraphics graphics, int atX, int atY, boolean lit);

        @Override
        public int getY() {
            // Asked for by the parent while it is being made.
            return column == null ? super.getY() : column.area.y() + at - column.scroll;
        }

        @Override
        public void onPress() {
            press.run();
        }

        @Override
        public boolean isMouseOver(double mouseX, double mouseY) {
            return (column == null || column.area.holds(mouseX, mouseY)) && super.isMouseOver(mouseX, mouseY);
        }

        @Override
        protected boolean clicked(double mouseX, double mouseY) {
            return (column == null || column.area.holds(mouseX, mouseY)) && super.clicked(mouseX, mouseY);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            isHovered = isMouseOver(mouseX, mouseY);
            if (column != null) {
                graphics.enableScissor(column.area.x(), column.area.y(), column.area.right(), column.area.bottom());
            }
            paint(graphics, getX(), getY(), isHoveredOrFocused());
            if (column != null) {
                graphics.disableScissor();
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
