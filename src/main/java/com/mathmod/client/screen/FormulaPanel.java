package com.mathmod.client.screen;

import com.mathmod.block.AnchorDrawing;
import com.mathmod.client.ChalkGauges;
import com.mathmod.client.MatterIcons;
import com.mathmod.client.SceneModel;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Formula;
import com.mathmod.drawing.FormulaEdits;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.errand.NetworkWords;
import com.mathmod.great.GreatWords;
import com.mathmod.item.Matters;
import com.mathmod.library.Gives;
import com.mathmod.network.RitualMarkPayload;
import com.mathmod.network.RitualReachPayload;
import com.mathmod.presentation.MathSemanticColors;
import com.mathmod.scene.Gauge;
import com.mathmod.network.RollErasePayload;
import com.mathmod.great.RollWords;
import com.mathmod.scene.Above;
import com.mathmod.scene.PieceLinks;
import com.mathmod.scene.RitualLink;
import com.mathmod.scene.RitualLink.Role;
import com.mathmod.scene.RitualScene;
import net.minecraft.core.BlockPos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.Set;
import java.util.function.Consumer;
import javax.annotation.Nullable;

/**
 * The side of the screen that says what a drawing does: its pieces, what can change in the chosen one, and the whole of it in
 * words or as a function. Everything lies on one long page, measured from its own corner.
 */
final class FormulaPanel {
    private static final String KEY = "screen.mathmod.ritual_scene.";
    private static final int LINE = 10;
    private static final int PARAGRAPH = 4;
    private static final int PIECE = 24;
    /** Under the symbols, while a ritual says how it goes. */
    private static final int VALUE = 9;
    private static final int OPTION = 20;
    private static final int DOTS = 18;
    private static final int TAB = 14;
    private static final int GAP = 2;
    /** One way into another drawing, and where its words start. */
    private static final int LINK = 24;
    private static final int LINK_WORDS = 25;
    private static final int EMPTY_DOT = MathGuiTheme.ACCENT_DISABLED;

    /** A part of the drawing. The reach has no spot. */
    private record Key(int figure, String name, @Nullable Spot spot) {
        private boolean same(Key other) {
            return other != null && (spot == null || other.spot == null ? name.equals(other.name) : spot.same(other.spot));
        }
    }

    private interface Painter {
        void paint(GuiGraphics graphics, int x, int y);
    }

    /** @param key the part that lights up with it, or {@code null} */
    private record Box(int x, int y, int width, int height, boolean chosen, boolean golden, @Nullable Key key, Component name, Painter painter, Runnable press, @Nullable BlockPos node) {
        private Box(int x, int y, int width, int height, boolean chosen, boolean golden, @Nullable Key key, Component name, Painter painter, Runnable press) {
            this(x, y, width, height, chosen, golden, key, name, painter, press, null);
        }

        private boolean contains(double atX, double atY) {
            return atX >= x && atX < x + width && atY >= y && atY < y + height;
        }
    }

    private record Line(int y, FormattedCharSequence text, int color, int figure) {
    }

    private final Font font;
    private final int width;
    private final Consumer<RitualLink> enter;
    private RitualScene scene;
    private Formula formula;
    private final List<Box> boxes = new ArrayList<>();
    private final List<Line> lines = new ArrayList<>();
    @Nullable
    private Key chosen;
    /** The node of the piece in the air that is chosen, and then no corner is. */
    @Nullable
    private BlockPos node;
    private boolean code;
    private int height;

    /**
     * @param enter  goes into a drawing that belongs to this one
     * @param before the panel that this one takes the place of, which had a choice already
     */
    FormulaPanel(Font font, int width, RitualScene scene, Consumer<RitualLink> enter, @Nullable FormulaPanel before) {
        this.font = font;
        this.width = width;
        this.enter = enter;
        if (before != null) {
            chosen = before.chosen;
            node = before.node;
            code = before.code;
        }
        show(scene);
    }

    void show(RitualScene next) {
        scene = next;
        formula = next.great().map(great -> great.formula(next.links())).orElseGet(() -> next.speaks() ? Formula.of(next.drawing()) : Formula.EMPTY);
        if (chosen != null && parts().stream().noneMatch(chosen::same)) {
            chosen = null;
        }
        if (node != null && told(node).isEmpty()) {
            node = null;
        }
        lay();
    }

    /** The page only moves when a ritual starts or ends. */
    void show(List<Gauge> gauges) {
        boolean moves = gauges.isEmpty() != scene.gauges().isEmpty();
        scene = scene.with(gauges);
        if (moves) {
            lay();
        }
    }

    int height() {
        return height;
    }

    // ---- the parts

    private List<Key> parts() {
        List<Key> parts = new ArrayList<>();
        for (int i = 0; i < formula.clauses().size(); i++) {
            parts(i, formula.clauses().get(i), parts);
        }
        if (!parts.isEmpty()) {
            formula.middle().ifPresent(mark -> parts.add(new Key(0, PieceLinks.MIDDLE, mark.spot())));
            FormulaEdits.reach(scene.drawing()).ifPresent(radius -> parts.add(new Key(0, PieceLinks.REACH, null)));
        }
        return parts;
    }

    private static void parts(int figure, Formula.Clause clause, List<Key> parts) {
        for (Formula.Piece piece : clause.pieces()) {
            parts.add(new Key(figure, piece.question(), piece.spot()));
            piece.inner().ifPresent(inner -> parts(figure, inner, parts));
        }
    }

    /** The places of the model that can be chosen. */
    List<Spot> spots() {
        return parts().stream().map(Key::spot).filter(spot -> spot != null).toList();
    }

    void choose(Spot spot) {
        parts().stream().filter(key -> key.spot() != null && key.spot().same(spot)).findFirst().ifPresent(this::choose);
    }

    void chooseReach() {
        parts().stream().filter(key -> key.spot() == null).findFirst().ifPresent(this::choose);
    }

    private void choose(Key key) {
        chosen = key.same(chosen) ? null : key;
        node = null;
        lay();
    }

    // ---- the piece in the air

    private Optional<Above.Told> told(BlockPos at) {
        return scene.above().flatMap(above -> above.at(at));
    }

    void chooseNode(BlockPos at) {
        node = at.equals(node) ? null : at;
        chosen = null;
        lay();
    }

    /** The node to light up in the model: the one under the pointer, or the chosen one. */
    @Nullable
    BlockPos node(double x, double y) {
        return boxes.stream().filter(box -> box.contains(x, y) && box.node() != null).findFirst().map(Box::node).orElse(node);
    }

    static Component name(Above.Told told) {
        return told.mark().map(FormulaPanel::name).orElseGet(() -> text("above.empty"));
    }

    /** Its name, its value now, what it does, and what is wrong with it. */
    static List<Component> about(Above.Told told) {
        List<Component> lines = new ArrayList<>();
        lines.add(name(told));
        if (!told.now().isEmpty()) {
            lines.add(text("above.now", told.now()));
        }
        lines.add(MathGuiTheme.tooltipSecondary(told.says().copy()));
        told.warns().ifPresent(warns -> lines.add(MathGuiTheme.tooltip(warns.copy(), MathGuiTheme.CORAL_SOFT)));
        return lines;
    }

    private int above(int y) {
        List<Above.Told> nodes = scene.above().map(Above::nodes).orElse(List.of());
        if (nodes.isEmpty()) {
            return y;
        }
        y = words(text("above"), y, MathGuiTheme.TEAL, -1) + 1;
        int across = Math.max(1, width / (PIECE + 1));
        int high = PIECE + VALUE;
        for (int i = 0; i < nodes.size(); i++) {
            Above.Told told = nodes.get(i);
            Component tip = about(told).stream().reduce((one, other) -> one.copy().append("\n").append(other)).orElseThrow();
            boxes.add(new Box(i % across * (PIECE + 1), y + i / across * (high + 1), PIECE, high, told.at().equals(node), told.warns().isPresent(), null, tip, (graphics, left, top) -> {
                told.mark().ifPresentOrElse(mark -> symbol(graphics, mark, left + PIECE / 2, top + PIECE / 2, 10),
                        () -> graphics.drawCenteredString(font, "_", left + PIECE / 2, top + PIECE / 2 - 4, MathGuiTheme.MUTED));
                value(graphics, told.now(), left + PIECE / 2, top + PIECE - 1);
            }, () -> chooseNode(told.at()), told.at()));
        }
        y += (nodes.size() + across - 1) / across * (high + 1) + PARAGRAPH;
        Above.Told told = node == null ? null : told(node).orElse(null);
        if (told != null) {
            y = words(name(told), y, MathGuiTheme.IVORY, -1);
            if (!told.now().isEmpty()) {
                y = words(text("above.now", told.now()), y, MathGuiTheme.TEAL, -1);
            }
            y = words(told.says(), y, MathGuiTheme.MUTED, -1);
            if (told.warns().isPresent()) {
                y = words(told.warns().get(), y, MathGuiTheme.CORAL_SOFT, -1);
            }
            for (RitualLink link : scene.links()) {
                if (isRead(link)) {
                    y = link(link, y + GAP);
                }
            }
            y += PARAGRAPH;
        }
        return y;
    }

    /** The way into the drawing that the chosen node reads stands right under it. */
    private boolean isRead(RitualLink link) {
        return node != null && link.role() == Role.READ && link.to().isPresent() && told(node).flatMap(Above.Told::reads).equals(link.to());
    }

    void read(boolean asFunction) {
        code = asFunction;
        lay();
    }

    /** What the model lights up, with the pointer at a place of the page or, outside of it, at a spot of the model. */
    SceneModel.Lit lit(double x, double y, @Nullable Spot onModel) {
        Key hovered = keyAt(x, y).orElse(null);
        Spot spot = onModel != null ? onModel : hovered == null ? null : hovered.spot();
        boolean reach = hovered != null && hovered.spot() == null || chosen != null && chosen.spot() == null;
        return new SceneModel.Lit(spot, chosen == null ? null : chosen.spot(), reach ? FormulaEdits.reach(scene.drawing()).orElse(0.0D) : 0.0D);
    }

    private Optional<Key> keyAt(double x, double y) {
        Optional<Key> onBox = boxes.stream().filter(box -> box.contains(x, y)).findFirst().map(Box::key);
        return onBox.isPresent() ? onBox : lines.stream().filter(line -> y >= line.y() && y < line.y() + LINE && x >= 0.0D && x < width).findFirst().flatMap(line -> {
            Style style = font.getSplitter().componentStyleAtWidth(line.text(), (int) x);
            return style == null ? Optional.empty() : PieceLinks.piece(style.getInsertion()).flatMap(name -> named(line.figure(), name));
        });
    }

    private Optional<Key> named(int figure, String name) {
        return parts().stream().filter(key -> key.name().equals(name) && (key.figure() == figure || figure < 0 || name.equals(PieceLinks.MIDDLE))).findFirst();
    }

    private Component question(Key key) {
        if (key.name().equals(PieceLinks.REACH) || key.name().equals(PieceLinks.MIDDLE) || key.name().equals("condition") || key.name().equals("outcome")) {
            return text("asks." + key.name());
        }
        return Component.translatable((scene.great().isPresent() ? GreatWords.KEY + "asks."
                : formula.clauses().get(key.figure()).kind().startsWith("network.") ? "errand.mathmod.asks." : "block.mathmod.rune_anchor.circle.asks.") + key.name());
    }

    private Component answer(Key key) {
        if (key.spot() == null) {
            return text("blocks", number(FormulaEdits.reach(scene.drawing()).orElse(0.0D)));
        }
        if (scene.great().isPresent()) {
            return scene.links().stream().filter(link -> link.corner().filter(key.spot()::same).isPresent()).findFirst()
                    .map(RitualLink::note).orElseGet(() -> text("usual"));
        }
        return formula.markAt(key.spot()).map(FormulaPanel::name)
                .orElseGet(() -> formula.at(key.spot()).filter(piece -> piece.inner().isPresent()).isPresent() ? text("inner")
                        : key.name().equals("condition") ? text("wire") : text("usual"));
    }

    static Component name(Mark mark) {
        return mark.dots() == 0 ? NetworkWords.matter(mark) : text("dots", NetworkWords.matter(mark), mark.dots(), Mark.MOST_DOTS);
    }

    private static String number(double value) {
        return value == Math.rint(value) ? Integer.toString((int) value) : Double.toString(Math.round(value * 100.0D) / 100.0D);
    }

    private static Component text(String name, Object... arguments) {
        return Component.translatable(KEY + name, arguments);
    }

    // ---- the page

    private void lay() {
        boxes.clear();
        lines.clear();
        int y = 0;
        if (!formula.clauses().isEmpty()) {
            y = above(pieces(y));
            y = node != null ? y : chosen == null ? words(text("choose"), y, MathGuiTheme.MUTED, -1) + PARAGRAPH : tray(chosen, y);
            int half = (width - 2) / 2;
            tab(0, y, half, false);
            tab(half + 2, y, half, true);
            y += TAB + PARAGRAPH;
        } else {
            y = above(y);
        }
        List<Component> said = code && !formula.clauses().isEmpty() ? FormulaCode.of(scene, formula) : scene.words();
        for (Component line : said) {
            Optional<UUID> signature = PieceLinks.signature(line);
            if (signature.isPresent()) {
                y = signature(line, signature.get(), y);
                continue;
            }
            y = words(line, y, MathGuiTheme.IVORY, PieceLinks.figure(line)) + PARAGRAPH;
        }
        Role role = null;
        for (RitualLink link : scene.links()) {
            if (!onChosen(link) && !isRead(link)) {
                y = role == link.role() ? y : words(text("link." + Gauge.id(link.role())), y + GAP, MathGuiTheme.TEAL, -1) + GAP;
                role = link.role();
                y = link(link, y);
            }
        }
        height = y;
    }

    /** A name on a Roll that the reader owns. A click takes it away. */
    private int signature(Component line, UUID person, int y) {
        String name = fitted(line.getString(), width - LINE - 6);
        boxes.add(new Box(0, y, width, TAB, false, false, null, line.copy().append("\n").append(Component.translatable(RollWords.KEY + "erase")), (graphics, left, top) -> {
            graphics.drawString(font, name, left + 4, top + 3, MathGuiTheme.IVORY, false);
            graphics.drawString(font, "x", left + width - LINE, top + 3, MathGuiTheme.GOLD, false);
        }, () -> PacketDistributor.sendToServer(new RollErasePayload(scene.pos(), person))));
        return y + TAB + GAP;
    }

    // ---- other drawings

    /** The way into the drawing that answers the chosen corner stands right under it. */
    private boolean onChosen(RitualLink link) {
        return chosen != null && chosen.spot() != null && link.corner().filter(chosen.spot()::same).isPresent();
    }

    private int link(RitualLink link, int y) {
        boolean empty = link.role() == Role.EMPTY;
        // No drawing gives what pays, and a corner that asks for nothing yet has nothing to look for.
        boolean leads = empty ? link.asks() != Gives.REMAINDER && link.asks() != Gives.NOTHING : link.to().isPresent();
        String name = fitted(link.name().getString(), width - LINK_WORDS - 12);
        String note = fitted(link.note().getString(), width - LINK_WORDS - 12);
        Component tip = link.name().copy().append("\n").append(link.note()).append("\n").append(text(leads ? empty ? "link.pick" : "link.enter" : empty ? "link.place" : "link.far"));
        Key key = link.corner().flatMap(spot -> parts().stream().filter(part -> part.spot() != null && part.spot().same(spot)).findFirst()).orElse(null);
        boxes.add(new Box(0, y, width, LINK, false, empty, key, tip, (graphics, left, top) -> {
            graphics.fill(left + 2, top + 3, left + 4, top + LINK - 3, MathSemanticColors.opaque(ChalkGauges.color(link.mood())));
            symbol(graphics, link.symbol(), left + 13, top + LINK / 2, 0);
            graphics.drawString(font, name, left + LINK_WORDS, top + 3, MathGuiTheme.IVORY, false);
            graphics.drawString(font, note, left + LINK_WORDS, top + 13, MathGuiTheme.MUTED, false);
            if (leads) {
                graphics.drawString(font, ">", left + width - 9, top + 8, empty ? MathGuiTheme.GOLD : MathGuiTheme.TEAL, false);
            }
        }, () -> {
            if (leads) {
                enter.accept(link);
            }
        }));
        return y + LINK + GAP;
    }

    private String fitted(String label, int room) {
        return font.width(label) <= room ? label : font.plainSubstrByWidth(label, Math.max(0, room - font.width("..."))).stripTrailing() + "...";
    }

    /** The middle of the first way of a kind, for pictures of the screen. */
    int linkY(Role role) {
        int first = scene.links().stream().map(RitualLink::role).toList().indexOf(role);
        List<Box> ways = boxes.stream().filter(box -> box.height() == LINK && box.width() == width).toList();
        return ways.get(first).y() + LINK / 2;
    }

    private int words(Component component, int y, int color, int figure) {
        for (FormattedCharSequence line : font.split(component, width)) {
            lines.add(new Line(y, line, color, figure));
            y += LINE;
        }
        return y;
    }

    private void tab(int x, int y, int tabWidth, boolean asFunction) {
        Component name = text(asFunction ? "as_function" : "words");
        boxes.add(new Box(x, y, tabWidth, TAB, code == asFunction, false, null, Component.empty(),
                (graphics, left, top) -> graphics.drawCenteredString(font, name, left + tabWidth / 2, top + 3, code == asFunction ? MathGuiTheme.IVORY : MathGuiTheme.MUTED),
                () -> read(asFunction)));
    }

    private int pieces(int y) {
        List<Key> parts = parts();
        for (int i = 0; i < formula.clauses().size(); i++) {
            int figure = i;
            y = words(text("figure." + formula.clauses().get(i).kind()), y, MathGuiTheme.TEAL, i) + 1;
            y = row(parts.stream().filter(key -> key.figure() == figure && !isShared(key)).toList(), y);
        }
        List<Key> shared = parts.stream().filter(FormulaPanel::isShared).toList();
        return shared.isEmpty() ? y : row(shared, words(text("figure.whole"), y, MathGuiTheme.TEAL, -1) + 1);
    }

    /** What all of the figures have in common. */
    private static boolean isShared(Key key) {
        return key.name().equals(PieceLinks.MIDDLE) || key.name().equals(PieceLinks.REACH);
    }

    private int row(List<Key> keys, int y) {
        int across = Math.max(1, width / (PIECE + 1));
        int high = keys.stream().anyMatch(key -> key.spot() != null) && !scene.gauges().isEmpty() ? PIECE + VALUE : PIECE;
        for (int i = 0; i < keys.size(); i++) {
            Key key = keys.get(i);
            Optional<Mark> planned = planned(key);
            Component tip = text("corner", question(key), answer(key));
            boxes.add(new Box(i % across * (PIECE + 1), y + i / across * (high + 1), PIECE, high, key.same(chosen),
                    planned.isPresent() || key.spot() == null && scene.plan().circle().isPresent(), key, tip, (graphics, left, top) -> piece(graphics, key, left, top), () -> choose(key)));
        }
        return y + (keys.size() + across - 1) / across * (high + 1) + PARAGRAPH;
    }

    private Optional<Mark> planned(Key key) {
        return key.spot() == null ? Optional.empty() : scene.plan().markAt(key.spot(), Spot.SAME);
    }

    private void piece(GuiGraphics graphics, Key key, int x, int y) {
        if (key.spot() == null) {
            String radius = number(FormulaEdits.reach(scene.drawing()).orElse(0.0D));
            ring(graphics, x + PIECE / 2, y + PIECE / 2);
            graphics.drawString(font, radius, x + PIECE / 2 - font.width(radius) / 2 + 1, y + PIECE / 2 - 4, MathGuiTheme.IVORY, false);
            return;
        }
        Optional<Gauge> gauge = Gauge.at(scene.gauges(), key.spot());
        gauge.ifPresent(now -> bar(graphics, now, x + 2, y + PIECE + VALUE - 3));
        Optional<Mark> mark = formula.markAt(key.spot());
        if (mark.isPresent()) {
            symbol(graphics, mark.get(), x + PIECE / 2, y + PIECE / 2, 10);
        } else {
            String sign = formula.at(key.spot()).filter(piece -> piece.inner().isPresent()).isPresent() ? "( )" : "_";
            graphics.drawCenteredString(font, sign, x + PIECE / 2, y + PIECE / 2 - 4, MathGuiTheme.MUTED);
        }
        gauge.ifPresent(now -> value(graphics, now.value(), x + PIECE / 2, y + PIECE - 4));
    }

    /** What a ring shows on the floor is a bar here, as under a worn tool. */
    private static void bar(GuiGraphics graphics, Gauge gauge, int x, int y) {
        int wide = PIECE - 4;
        graphics.fill(x, y, x + wide, y + 2, MathGuiTheme.SCROLL_TRACK);
        int full = gauge.part() == Gauge.WHOLE ? wide : Math.ceilDiv(wide * gauge.part(), 100);
        graphics.fill(x, y, x + full, y + 2, MathSemanticColors.opaque(ChalkGauges.color(gauge.mood())));
    }

    /** Smaller letters when it is long. */
    private void value(GuiGraphics graphics, String value, int middle, int y) {
        if (value.isEmpty()) {
            return;
        }
        float scale = Math.min(1.0F, (PIECE - 2) / (float) font.width(value));
        graphics.pose().pushPose();
        graphics.pose().translate(middle - font.width(value) * scale / 2.0F, y + 4 * (1.0F - scale), 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, value, 0, 0, MathGuiTheme.IVORY, false);
        graphics.pose().popPose();
    }

    /** A name and, on another line, how it goes there. */
    static Component told(Component name, List<Gauge> gauges, Spot spot) {
        return Gauge.at(gauges, spot).<Component>map(gauge -> name.copy().append("\n").append(words(gauge))).orElse(name);
    }

    /** "Works. Paid: 3 min", or only how it goes. */
    private static Component words(Gauge gauge) {
        Component mood = text("mood." + Gauge.id(gauge.mood()));
        return gauge.value().isEmpty() ? mood : text("gauge", mood, text("gauge." + Gauge.id(gauge.kind()), gauge.value()));
    }

    private static void ring(GuiGraphics graphics, int x, int y) {
        for (int i = 0; i < 24; i++) {
            Spot at = Spot.CENTER.at(10.0D, Math.PI * i / 12.0D);
            graphics.fill(x + (int) Math.round(at.x()), y + (int) Math.round(at.z()), x + (int) Math.round(at.x()) + 1, y + (int) Math.round(at.z()) + 1, MathGuiTheme.IVORY);
        }
    }

    /** @param dots how far they stand from the middle */
    static void symbol(GuiGraphics graphics, Mark mark, int x, int y, int dots) {
        if (mark.sign() == Sign.TOWARD) {
            PlaceGlyphs.draw(graphics, mark.matter(), x, y, 2, MathGuiTheme.IVORY);
        } else if (mark.sign() == Sign.CIPHER) {
            CipherIcons.copy(graphics, mark.matter(), x, y);
        } else if (!MatterIcons.draw(graphics, mark, x - 8, y - 8) && mark.sign().texture().isPresent()) {
            SignPaletteScreen.draw(graphics, mark.sign(), x, y);
        } else if (mark.group()) {
            graphics.fill(x - 7, y + 8, x + 9, y + 9, MathGuiTheme.TEAL);
            graphics.fill(x + 8, y - 7, x + 9, y + 8, MathGuiTheme.TEAL);
        }
        if (mark.dots() > 0) {
            dots(graphics, mark.dots(), x, y, dots);
        }
    }

    private static void dots(GuiGraphics graphics, int many, int x, int y, int radius) {
        for (int i = 0; i < Mark.MOST_DOTS; i++) {
            Spot at = Spot.CENTER.at(radius, Math.PI * 2.0D * (i + 0.5D) / Mark.MOST_DOTS);
            int left = x + (int) Math.round(at.x()) - 1;
            int top = y + (int) Math.round(at.z()) - 1;
            graphics.fill(left, top, left + 2, top + 2, i < many ? MathGuiTheme.TEAL : EMPTY_DOT);
        }
    }

    // ---- what can change

    private int tray(Key key, int y) {
        y = words(text("corner", question(key), answer(key)), y, MathGuiTheme.IVORY, -1);
        y = scene.great().isPresent() ? words(text("great_hint"), y, MathGuiTheme.MUTED, -1) : key.spot() == null ? reaches(y) : answers(key, y);
        for (RitualLink link : scene.links()) {
            if (onChosen(link)) {
                y = link(link, y + GAP);
            }
        }
        return y + PARAGRAPH;
    }

    private int reaches(int y) {
        int planned = scene.plan().circle().map(resize -> (int) Math.round(resize.to())).orElse(0);
        if (planned > 0) {
            y = words(text("planned", text("blocks", planned)), y, MathGuiTheme.GOLD, -1);
        }
        List<Integer> reaches = scene.sheet() ? List.of() : FormulaEdits.reaches(scene.drawing());
        double now = FormulaEdits.reach(scene.drawing()).orElse(0.0D);
        y += 2;
        for (int i = 0; i < reaches.size(); i++) {
            int radius = reaches.get(i);
            // The server asks for the same floor, but its answer would hide behind the screen.
            boolean stands = Math.abs(now - radius) < Spot.SAME;
            boolean fits = stands || AnchorDrawing.carriesCircle(Minecraft.getInstance().level, scene.pos(), radius);
            boxes.add(new Box(i * (DOTS + 1), y, DOTS, DOTS, stands, planned == radius, null, fits ? text("blocks", radius) : text("no_floor"),
                    (graphics, left, top) -> graphics.drawCenteredString(font, Integer.toString(radius), left + DOTS / 2, top + 5, fits ? MathGuiTheme.IVORY : MathGuiTheme.GRID),
                    () -> {
                        if (fits) {
                            PacketDistributor.sendToServer(new RitualReachPayload(scene.pos(), radius));
                        }
                    }));
        }
        return words(text("guide_hint"), y + (reaches.isEmpty() ? 0 : DOTS + 3), MathGuiTheme.MUTED, -1);
    }

    private int answers(Key key, int y) {
        Optional<Mark> there = formula.markAt(key.spot());
        Optional<Mark> planned = planned(key);
        if (planned.isPresent()) {
            y = words(text("planned", name(planned.get())), y, MathGuiTheme.GOLD, -1);
        }
        ChalkDrawing around = scene.plan().without(key.spot()).marked(scene.drawing());
        Mark now = planned.or(() -> there).orElse(null);
        List<Integer> dots = now == null ? List.of() : FormulaEdits.dots(planned.isPresent() ? around : scene.drawing(), now);
        y += 2;
        for (int i = 0; i < dots.size(); i++) {
            int many = dots.get(i);
            boxes.add(new Box(i * (DOTS + 1), y, DOTS, DOTS, now.dots() == many, false, null, many == 0 ? text("no_dots") : text("some_dots", many, Mark.MOST_DOTS),
                    (graphics, left, top) -> dots(graphics, many, left + DOTS / 2, top + DOTS / 2, 6), () -> send(FormulaEdits.dotted(now, many))));
        }
        y += dots.isEmpty() ? 0 : DOTS + 3;
        List<Mark> symbols = scene.sheet() ? List.of() : symbols(around, key.spot(), now);
        if (symbols.size() > 1 || symbols.size() == 1 && now == null) {
            int across = Math.max(1, width / (OPTION + 1));
            for (int i = 0; i < symbols.size(); i++) {
                Mark symbol = symbols.get(i);
                boolean stands = there.filter(mark -> alike(mark, symbol)).isPresent();
                boxes.add(new Box(i % across * (OPTION + 1), y + i / across * (OPTION + 1), OPTION, OPTION, stands, planned.filter(mark -> alike(mark, symbol)).isPresent(), null,
                        symbol.sign() == Sign.AMOUNT ? text("only_dots") : NetworkWords.matter(symbol),
                        (graphics, left, top) -> symbol(graphics, symbol, left + OPTION / 2, top + OPTION / 2, 7),
                        // The one that stands there keeps its dots, which only takes the plan back.
                        () -> send(stands ? there.get() : kept(symbol, now))));
            }
            y += (symbols.size() + across - 1) / across * (OPTION + 1) + 2;
        } else {
            symbols = List.of();
        }
        String hint = scene.sheet() ? dots.isEmpty() ? "sheet_hint" : "dots_hint"
                : dots.isEmpty() ? symbols.isEmpty() ? "fixed_hint" : "guide_hint" : symbols.isEmpty() ? "dots_hint" : "both_hint";
        return words(text(hint), y, MathGuiTheme.MUTED, -1);
    }

    private static boolean alike(Mark one, Mark other) {
        return one.sign() == other.sign() && one.matter().equals(other.matter());
    }

    /** A new symbol that says how much goes on with the dots of the old one. */
    private static Mark kept(Mark symbol, @Nullable Mark now) {
        return now != null && now.dots() > 0 && symbol.sign().group() == Sign.Group.HOW_MUCH ? FormulaEdits.dotted(symbol, now.dots()) : symbol;
    }

    /** What fits on a corner. For matter, that is what the player has at hand, and the groups of what is chosen now. */
    private static List<Mark> symbols(ChalkDrawing around, Spot spot, @Nullable Mark now) {
        List<Mark> symbols = new ArrayList<>();
        for (Mark symbol : FormulaEdits.symbols(around, spot)) {
            if (symbol.sign() == Sign.MATTER) {
                matters(now).stream().map(name -> new Mark(spot, Sign.MATTER, 0, name)).filter(mark -> FormulaEdits.fits(around, mark)).forEach(symbols::add);
            } else if (symbol.sign() == Sign.BLOCK) {
                blocks(now).forEach(name -> symbols.add(new Mark(spot, Sign.BLOCK, 0, name)));
            } else {
                symbols.add(symbol);
                if (symbol.sign() == Sign.LIQUID) {
                    Set<String> liquids = new LinkedHashSet<>();
                    if (now != null && now.sign() == Sign.LIQUID && !now.matter().isEmpty()) {
                        liquids.add(now.matter());
                    }
                    atHand().forEach(stack -> Matters.liquid(stack).ifPresent(liquids::add));
                    liquids.forEach(liquid -> symbols.add(new Mark(spot, Sign.LIQUID, 0, liquid)));
                }
            }
        }
        return symbols;
    }

    private static Set<String> matters(@Nullable Mark now) {
        Set<String> names = new LinkedHashSet<>();
        if (now != null && now.sign() == Sign.MATTER) {
            names.add(now.matter());
            List<Item> items = Matters.shown(now);
            if (!now.group() && !items.isEmpty()) {
                names.addAll(Matters.of(new ItemStack(items.getFirst())));
            }
        }
        atHand().stream().filter(stack -> !stack.isEmpty()).forEach(stack -> names.add(Matters.of(stack).getFirst()));
        return names;
    }

    private static Set<String> blocks(@Nullable Mark now) {
        Set<String> names = new LinkedHashSet<>();
        if (now != null && now.sign() == Sign.BLOCK) {
            names.add(now.matter());
            List<Item> items = Matters.shown(now);
            if (!now.group() && !items.isEmpty()) {
                names.addAll(Matters.blocks(new ItemStack(items.getFirst())));
            }
        }
        atHand().forEach(stack -> Matters.blocks(stack).stream().findFirst().ifPresent(names::add));
        return names;
    }

    static List<ItemStack> atHand() {
        LocalPlayer player = Minecraft.getInstance().player;
        List<ItemStack> stacks = new ArrayList<>(player.getInventory().items.subList(0, Inventory.getSelectionSize()));
        stacks.add(player.getOffhandItem());
        return stacks;
    }

    private void send(Mark mark) {
        PacketDistributor.sendToServer(new RitualMarkPayload(scene.pos(), mark));
    }

    // ---- input and drawing, from the corner of the page

    boolean press(double x, double y) {
        Runnable press = boxes.stream().filter(box -> box.contains(x, y)).findFirst().map(Box::press)
                .or(() -> keyAt(x, y).map(key -> () -> choose(key))).orElse(null);
        if (press == null) {
            return false;
        }
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        press.run();
        return true;
    }

    /** The name of what is under a place, if it needs one. */
    Optional<Component> tooltip(double x, double y) {
        return boxes.stream().filter(box -> box.contains(x, y)).findFirst()
                .map(box -> box.key() == null || box.key().spot() == null ? box.name() : told(box.name(), scene.gauges(), box.key().spot()))
                .filter(name -> !name.getString().isEmpty());
    }

    void render(GuiGraphics graphics, int left, int top, double mouseX, double mouseY, @Nullable Spot onModel) {
        Key hovered = keyAt(mouseX, mouseY).orElse(null);
        for (Box box : boxes) {
            boolean over = box.contains(mouseX, mouseY) || box.key() != null && (box.key().same(hovered) || onModel != null && box.key().spot() != null && box.key().spot().same(onModel));
            int x = left + box.x();
            int y = top + box.y();
            MathGuiTheme.fillChamfered(graphics, x, y, box.width(), box.height(), box.chosen() ? MathGuiTheme.SURFACE_SELECTED : over ? MathGuiTheme.SURFACE_RAISED : MathGuiTheme.SURFACE_DISABLED);
            MathGuiTheme.outlineChamfered(graphics, x, y, box.width(), box.height(),
                    box.golden() ? MathGuiTheme.GOLD : box.chosen() ? MathGuiTheme.TEAL : over ? MathGuiTheme.BLUE : MathGuiTheme.GRID);
            box.painter().paint(graphics, x, y);
        }
        Key under = hovered != null ? hovered : chosen;
        for (Line line : lines) {
            if (under != null) {
                underline(graphics, line, under, left, top);
            }
            graphics.drawString(font, line.text(), left, top + line.y(), line.color(), false);
        }
    }

    /** A line under the words that the lit corner says. */
    private void underline(GuiGraphics graphics, Line line, Key key, int left, int top) {
        float[] x = {0.0F};
        line.text().accept((index, style, codePoint) -> {
            float wide = font.getSplitter().stringWidth(FormattedCharSequence.codepoint(codePoint, style));
            boolean says = PieceLinks.piece(style.getInsertion()).flatMap(name -> named(line.figure(), name)).filter(key::same).isPresent();
            if (says) {
                graphics.fill(left + (int) x[0], top + line.y() + 8, left + (int) Math.ceil(x[0] + wide), top + line.y() + 9, MathGuiTheme.TEAL);
            }
            x[0] += wide;
            return true;
        });
    }
}
