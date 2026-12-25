package com.mathmod.client.screen;

import com.mathmod.client.ChalkGauges;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.errand.ErrandReport.Mood;
import com.mathmod.library.Does;
import com.mathmod.library.Gives;
import com.mathmod.library.LibraryEntry;
import com.mathmod.library.RitualLibrary;
import com.mathmod.library.RitualTags;
import com.mathmod.library.Target;
import com.mathmod.network.RitualTagPayload;
import com.mathmod.presentation.MathSemanticColors;
import com.mathmod.scene.Gauge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import javax.annotation.Nullable;

/**
 * The side of the screen that lists the rituals around. What each does, on what and how it goes are tags that it has by itself.
 * The colored ones belong to this player alone. It outlives the screen of one ritual, because a click on another opens that one.
 */
final class LibraryPanel {
    private static final String KEY = "screen.mathmod.library.";
    /** Under the page, where a tag is made. */
    static final int FOOT = 30;
    private static final int LINE = 10;
    private static final int GAP = 2;
    private static final int BUTTON = 14;
    private static final int CHIP = 12;
    private static final int ENTRY = 24;
    /** From the left of an entry to its words. */
    private static final int WORDS = 23;
    private static final int SWATCH = 9;
    private static final int TOOLTIP = 220;

    private enum Grouping { NONE, DOES, TARGET, MOOD, TAG }

    private enum Order { NEAR, NAME, PROBLEMS }

    private interface Painter {
        void paint(GuiGraphics graphics, int x, int y, boolean over);
    }

    private record Box(int x, int y, int width, int height, List<Component> tip, Painter painter, Runnable press) {
        private boolean contains(double atX, double atY) {
            return atX >= x && atX < x + width && atY >= y && atY < y + height;
        }
    }

    private record Line(int y, FormattedCharSequence text, int color) {
    }

    /** A chip to press, or only to read. */
    private record Chip(Component name, int color, boolean on, List<Component> tip, Runnable press) {
    }

    private Consumer<BlockPos> open;
    private final List<Box> boxes = new ArrayList<>();
    private final List<Line> lines = new ArrayList<>();
    /** Where each ritual lies on the page for the first time. */
    private final Map<BlockPos, int[]> places = new HashMap<>();
    private final Set<Does> does = EnumSet.noneOf(Does.class);
    private final Set<Target> targets = EnumSet.noneOf(Target.class);
    private final Set<Mood> moods = EnumSet.noneOf(Mood.class);
    private final Set<String> tags = new HashSet<>();
    private Font font;
    private int width;
    /** {@code null} until the server answers. */
    @Nullable
    private List<LibraryEntry> entries;
    private RitualTags own = RitualTags.NONE;
    private BlockPos chosen;
    private Grouping grouping = Grouping.NONE;
    private Order order = Order.NEAR;
    private boolean filters;
    /** What an empty corner asks for, while the player looks for something to put there. */
    private Gives fits = Gives.NOTHING;
    @Nullable
    private BlockPos corner;
    private String query = "";
    private ChalkColor color = ChalkColor.DURATION;
    private int height;

    /** @param open shows a ritual of the list */
    LibraryPanel(Consumer<BlockPos> open) {
        this.open = open;
    }

    /** For the next screen, which it belongs to from then on. */
    LibraryPanel movedTo(Consumer<BlockPos> next) {
        open = next;
        return this;
    }

    /** @param shown the ritual on the other side of the screen */
    void fit(Font nextFont, int nextWidth, BlockPos shown) {
        font = nextFont;
        width = nextWidth;
        chosen = shown;
        own = RitualTags.of(player());
        lay();
    }

    void show(List<LibraryEntry> next) {
        entries = next;
        lay();
    }

    /** The tags come on their own way. */
    void tick() {
        if (!own.equals(RitualTags.of(player()))) {
            own = RitualTags.of(player());
            tags.retainAll(own.colors().keySet());
            lay();
        }
    }

    /** Only what fits on an empty corner of a drawing, until the player lets it go. */
    void fitting(Gives asked, BlockPos asker) {
        fits = asked;
        corner = asker;
        lay();
    }

    boolean fitting() {
        return fits != Gives.NOTHING;
    }

    String query() {
        return query;
    }

    void search(String written) {
        query = written;
        lay();
    }

    int height() {
        return height;
    }

    private static LocalPlayer player() {
        return Minecraft.getInstance().player;
    }

    private static Component text(String name, Object... arguments) {
        return Component.translatable(KEY + name, arguments);
    }

    private static Component name(Enum<?> tag) {
        return tag instanceof Mood ? Component.translatable("screen.mathmod.ritual_scene.mood." + Gauge.id(tag))
                : text((tag instanceof Does ? "does." : "target.") + Gauge.id(tag));
    }

    private static GlobalPos place(BlockPos pos) {
        return GlobalPos.of(player().level().dimension(), pos);
    }

    private Set<String> tagsOf(LibraryEntry entry) {
        return own.at(place(entry.pos()));
    }

    private int color(String tag) {
        return MathSemanticColors.opaque(own.colors().getOrDefault(tag, ChalkColor.WHITE).rgb());
    }

    // ---- which ones, and in which order

    private boolean passes(LibraryEntry entry) {
        return (!fitting() || entry.gives() == fits && !entry.pos().equals(corner)) && (does.isEmpty() || does.contains(entry.does())) && (targets.isEmpty() || entry.targets().stream().anyMatch(targets::contains))
                && (moods.isEmpty() || moods.contains(entry.mood())) && (tags.isEmpty() || tagsOf(entry).stream().anyMatch(tags::contains))
                && (query.isBlank() || PaletteSearch.matches(query, said(entry)));
    }

    private String[] said(LibraryEntry entry) {
        List<String> said = new ArrayList<>(List.of(entry.name().getString(), entry.state().getString(), name(entry.does()).getString(), name(entry.mood()).getString()));
        entry.words().forEach(line -> said.add(line.getString()));
        entry.targets().forEach(target -> said.add(name(target).getString()));
        entry.blocks().forEach(block -> said.add(block.getName().getString()));
        said.addAll(tagsOf(entry));
        return said.toArray(String[]::new);
    }

    private static double distance(LibraryEntry entry) {
        return Math.sqrt(entry.pos().distSqr(player().blockPosition()));
    }

    private Comparator<LibraryEntry> comparator() {
        Comparator<LibraryEntry> near = Comparator.comparingDouble(LibraryPanel::distance);
        return switch (order) {
            case NEAR -> near;
            case NAME -> Comparator.<LibraryEntry, String>comparing(entry -> PaletteSearch.normalize(entry.name().getString())).thenComparing(near);
            case PROBLEMS -> Comparator.comparing(LibraryEntry::mood, Comparator.reverseOrder()).thenComparing(near);
        };
    }

    private int chosenFilters() {
        return does.size() + targets.size() + moods.size() + tags.size();
    }

    // ---- the page

    private void lay() {
        boxes.clear();
        lines.clear();
        places.clear();
        int half = (width - GAP) / 2;
        int y = 0;
        if (fitting()) {
            button(0, y, width, text("fits", text("gives." + Gauge.id(fits))), true, () -> fits = Gives.NOTHING);
            y += BUTTON + GAP;
        }
        button(0, y, half, text("group." + Gauge.id(grouping)), false, () -> grouping = next(grouping, Grouping.values()));
        button(half + GAP, y, width - half - GAP, text("order", text("order." + Gauge.id(order))), false, () -> order = next(order, Order.values()));
        y += BUTTON + GAP;
        boolean chosenAny = chosenFilters() > 0;
        button(0, y, half, chosenAny ? text("filters_on", chosenFilters()) : text("filters"), filters, () -> filters = !filters);
        if (chosenAny) {
            button(half + GAP, y, width - half - GAP, text("clear"), false, () -> {
                does.clear();
                targets.clear();
                moods.clear();
                tags.clear();
            });
        }
        y += BUTTON + 2 * GAP;
        List<LibraryEntry> all = entries == null ? List.of() : entries;
        if (filters) {
            y = choices("does", all.stream().map(LibraryEntry::does).toList(), does, y);
            y = choices("target", all.stream().flatMap(entry -> entry.targets().stream()).toList(), targets, y);
            y = choices("mood", all.stream().map(LibraryEntry::mood).toList(), moods, y);
            if (!own.colors().isEmpty()) {
                y = words(text("asks.tag"), y, MathGuiTheme.TEAL);
                y = chips(0, y, width, own.colors().keySet().stream()
                        .map(tag -> new Chip(Component.literal(tag), color(tag), tags.contains(tag), List.of(), () -> turn(tags, tag))).toList()) + GAP;
            }
        }
        List<LibraryEntry> found = all.stream().filter(this::passes).sorted(comparator()).toList();
        if (entries != null && found.isEmpty()) {
            y = words(all.isEmpty() ? text("empty", RitualLibrary.REACH) : text(fitting() ? "no_fit" : "no_match"), y + GAP, MathGuiTheme.MUTED);
        }
        height = groups(found, y);
    }

    private static <T> T next(T now, T[] all) {
        return all[(Arrays.asList(all).indexOf(now) + 1) % all.length];
    }

    private static <T> void turn(Set<T> set, T one) {
        if (!set.remove(one)) {
            set.add(one);
        }
    }

    private int words(Component component, int y, int color) {
        for (FormattedCharSequence line : font.split(component, width)) {
            lines.add(new Line(y, line, color));
            y += LINE;
        }
        return y;
    }

    private void button(int x, int y, int wide, Component name, boolean on, Runnable press) {
        String label = fitted(name.getString(), wide - 6);
        boxes.add(new Box(x, y, wide, BUTTON, label.equals(name.getString()) ? List.of() : List.of(name), (graphics, left, top, over) -> {
            frame(graphics, left, top, wide, BUTTON, on, over, MathGuiTheme.GRID);
            graphics.drawCenteredString(font, label, left + wide / 2, top + 3, MathGuiTheme.IVORY);
        }, press));
    }

    private static void frame(GuiGraphics graphics, int x, int y, int wide, int high, boolean on, boolean over, int border) {
        MathGuiTheme.fillChamfered(graphics, x, y, wide, high, on ? MathGuiTheme.SURFACE_SELECTED : over ? MathGuiTheme.SURFACE_RAISED : MathGuiTheme.SURFACE_DISABLED);
        MathGuiTheme.outlineChamfered(graphics, x, y, wide, high, on ? MathGuiTheme.TEAL : over ? MathGuiTheme.BLUE : border);
    }

    private String fitted(String label, int room) {
        return font.width(label) <= room ? label : font.plainSubstrByWidth(label, Math.max(0, room - font.width("..."))).stripTrailing() + "...";
    }

    /** The tags that some ritual around has, each of them once. */
    private <T extends Enum<T>> int choices(String question, List<T> there, Set<T> picked, int y) {
        // One that was picked stays, so that it can be let go.
        List<T> some = new ArrayList<>(there);
        some.addAll(picked);
        if (some.isEmpty()) {
            return y;
        }
        y = words(text("asks." + question), y, MathGuiTheme.TEAL);
        return chips(0, y, width, some.stream().distinct().sorted()
                .map(tag -> new Chip(name(tag), MathGuiTheme.TEAL, picked.contains(tag), List.of(), () -> turn(picked, tag))).toList()) + GAP;
    }

    /** As many in a row as there is room for. @return the place under the last row */
    private int chips(int from, int y, int until, List<Chip> chips) {
        int x = from;
        for (Chip chip : chips) {
            String label = fitted(chip.name.getString(), until - from - 8);
            int wide = font.width(label) + 8;
            if (x > from && x + wide > until) {
                x = from;
                y += CHIP + 1;
            }
            boxes.add(new Box(x, y, wide, CHIP, chip.tip, (graphics, left, top, over) -> {
                MathGuiTheme.fillChamfered(graphics, left, top, wide, CHIP, chip.on ? MathGuiTheme.SURFACE_SELECTED : MathGuiTheme.SURFACE_DISABLED);
                MathGuiTheme.outlineChamfered(graphics, left, top, wide, CHIP, chip.on ? chip.color : over ? MathGuiTheme.BLUE : MathGuiTheme.GRID);
                graphics.drawString(font, label, left + 4, top + 2, chip.on ? MathGuiTheme.IVORY : MathGuiTheme.MUTED, false);
            }, chip.press));
            x += wide + GAP;
        }
        return chips.isEmpty() ? y : y + CHIP + 1;
    }

    private int groups(List<LibraryEntry> found, int y) {
        return switch (grouping) {
            case NONE -> list(found, y);
            case DOES -> {
                for (Does one : Does.values()) {
                    y = group(name(one), found, entry -> entry.does() == one, y);
                }
                yield y;
            }
            case TARGET -> {
                for (Target one : Target.values()) {
                    y = group(name(one), found, entry -> entry.targets().contains(one), y);
                }
                yield y;
            }
            case MOOD -> {
                for (Mood one : List.of(Mood.STOPPED, Mood.WAITS, Mood.WORKS)) {
                    y = group(name(one), found, entry -> entry.mood() == one, y);
                }
                yield y;
            }
            case TAG -> {
                for (String one : own.colors().keySet()) {
                    y = group(Component.literal(one), found, entry -> tagsOf(entry).contains(one), y);
                }
                yield group(text("no_tag"), found, entry -> tagsOf(entry).isEmpty(), y);
            }
        };
    }

    private int group(Component name, List<LibraryEntry> found, Predicate<LibraryEntry> belongs, int y) {
        List<LibraryEntry> some = found.stream().filter(belongs).toList();
        return some.isEmpty() ? y : list(some, words(text("count", name, some.size()), y + GAP, MathGuiTheme.TEAL)) + GAP;
    }

    private int list(Collection<LibraryEntry> some, int y) {
        for (LibraryEntry entry : some) {
            y = entry(entry, y) + GAP;
        }
        return y;
    }

    /** Its tags lie on it. Those of the chosen one can be put on and taken off there. */
    private int entry(LibraryEntry entry, int y) {
        boolean here = entry.pos().equals(chosen);
        Set<String> has = tagsOf(entry);
        Runnable choose = () -> {
            if (!here) {
                open.accept(entry.pos());
            }
        };
        int at = boxes.size();
        int end = chips(5, y + ENTRY, width - 3, (here ? own.colors().keySet() : has).stream().map(tag -> new Chip(Component.literal(tag), color(tag), has.contains(tag),
                here ? List.of(text(has.contains(tag) ? "take_off" : "put_on")) : tip(entry), here ? () -> send(tag, own.colors().get(tag), !has.contains(tag)) : choose)).toList());
        int high = Math.max(ENTRY, end - y + (end > y + ENTRY ? GAP : 0));
        String away = text("away", Math.round(distance(entry))).getString();
        String name = fitted(entry.name().getString(), width - WORDS - 3);
        String state = fitted(entry.state().getString(), width - WORDS - 7 - font.width(away));
        // Under its chips, which are pressed first.
        boxes.add(at, new Box(0, y, width, high, tip(entry), (graphics, left, top, over) -> {
            frame(graphics, left, top, width, high, here, over, MathGuiTheme.GRID);
            graphics.fill(left + 2, top + 3, left + 4, top + high - 3, MathSemanticColors.opaque(ChalkGauges.color(entry.mood())));
            FormulaPanel.symbol(graphics, entry.symbol(), left + 13, top + ENTRY / 2, 0);
            graphics.drawString(font, name, left + WORDS, top + 3, MathGuiTheme.IVORY, false);
            graphics.drawString(font, state, left + WORDS, top + 13, MathGuiTheme.MUTED, false);
            graphics.drawString(font, away, left + width - 3 - font.width(away), top + 13, MathGuiTheme.MUTED, false);
        }, choose));
        places.putIfAbsent(entry.pos(), new int[]{width / 2, y + ENTRY / 2});
        return y + high;
    }

    private List<Component> tip(LibraryEntry entry) {
        List<Component> tip = new ArrayList<>(List.of(entry.name()));
        entry.words().stream().filter(line -> !line.getString().equals(entry.name().getString())).forEach(line -> tip.add(MathGuiTheme.tooltipSecondary(line.copy())));
        tip.add(MathGuiTheme.tooltip(entry.state().copy(), ChalkGauges.color(entry.mood())));
        MutableComponent all = name(entry.does()).copy();
        entry.targets().stream().filter(target -> target != Target.NOTHING).forEach(target -> all.append(", ").append(name(target)));
        tip.add(MathGuiTheme.tooltipSecondary(all));
        if (entry.gives() != Gives.NOTHING) {
            tip.add(MathGuiTheme.tooltipSecondary(text("as_corner", text("gives." + Gauge.id(entry.gives()))).copy()));
        }
        if (!entry.blocks().isEmpty()) {
            tip.add(MathGuiTheme.tooltipSecondary(text("blocks", ComponentUtils.formatList(entry.blocks(), Block::getName)).copy()));
        }
        return tip;
    }

    // ---- the tags of the player

    /** Puts a new tag, in the color that is chosen, on the ritual that shows. @return whether it says something */
    boolean tag(String written) {
        String name = RitualTags.clean(written);
        if (name.isEmpty()) {
            return false;
        }
        send(name, color, true);
        return true;
    }

    private void send(String name, ChalkColor of, boolean on) {
        PacketDistributor.sendToServer(new RitualTagPayload(chosen, name, of, on));
    }

    private int swatchX(int index) {
        return width - (ChalkColor.values().length - index) * (SWATCH + 1);
    }

    private Optional<ChalkColor> swatchAt(double x, double y) {
        return y < 0.0D || y >= SWATCH ? Optional.empty() : Arrays.stream(ChalkColor.values())
                .filter(one -> x >= swatchX(one.ordinal()) && x < swatchX(one.ordinal()) + SWATCH).findFirst();
    }

    /** The colors stand in the first line of the foot. */
    boolean pressFoot(double x, double y) {
        Optional<ChalkColor> swatch = swatchAt(x, y);
        swatch.ifPresent(one -> {
            color = one;
            click();
        });
        return swatch.isPresent();
    }

    void renderFoot(GuiGraphics graphics, int left, int top) {
        graphics.drawString(font, fitted(text("new_tag").getString(), swatchX(0) - GAP), left, top + 1, MathGuiTheme.TEAL, false);
        for (ChalkColor one : ChalkColor.values()) {
            int x = left + swatchX(one.ordinal());
            graphics.fill(x, top, x + SWATCH, top + SWATCH, one == color ? MathGuiTheme.IVORY : MathGuiTheme.GRID);
            graphics.fill(x + 1, top + 1, x + SWATCH - 1, top + SWATCH - 1, one == color ? MathGuiTheme.INK : MathGuiTheme.SURFACE);
            graphics.fill(x + 2, top + 2, x + SWATCH - 2, top + SWATCH - 2, MathSemanticColors.opaque(one.rgb()));
        }
    }

    Optional<List<Component>> footTooltip(double x, double y) {
        return swatchAt(x, y).map(one -> List.of(Component.translatable("item.mathmod." + (one == ChalkColor.WHITE ? "" : one.id() + "_") + "chalk")));
    }

    // ---- input and drawing, from the corner of the page

    private Optional<Box> at(double x, double y) {
        return boxes.reversed().stream().filter(box -> box.contains(x, y)).findFirst();
    }

    private static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    boolean press(double x, double y) {
        Optional<Box> box = at(x, y);
        box.ifPresent(pressed -> {
            click();
            pressed.press.run();
            lay();
        });
        return box.isPresent();
    }

    /** What is under a place says, if it does not say all by itself. */
    List<FormattedCharSequence> tooltip(double x, double y) {
        return at(x, y).map(Box::tip).orElse(List.of()).stream().flatMap(line -> font.split(line, TOOLTIP).stream()).toList();
    }

    void render(GuiGraphics graphics, int left, int top, double mouseX, double mouseY) {
        Box over = at(mouseX, mouseY).orElse(null);
        for (Box box : boxes) {
            box.painter.paint(graphics, left + box.x, top + box.y, box == over);
        }
        for (Line line : lines) {
            graphics.drawString(font, line.text, left, top + line.y, line.color, false);
        }
    }

    // ---- for pictures of the screen

    void look(String groupingName, String orderName, boolean showsFilters) {
        grouping = Grouping.valueOf(groupingName);
        order = Order.valueOf(orderName);
        filters = showsFilters;
        lay();
    }

    Component nameOf(BlockPos pos) {
        return entries.stream().filter(entry -> entry.pos().equals(pos)).findFirst().map(LibraryEntry::name).orElse(Component.empty());
    }

    int[] placeOf(BlockPos pos) {
        return places.get(pos);
    }

    void only(Target target) {
        turn(targets, target);
        lay();
    }
}
