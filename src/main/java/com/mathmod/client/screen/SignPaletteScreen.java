package com.mathmod.client.screen;

import com.mathmod.tables.Prices;
import com.mathmod.network.DrawCipherPayload;
import com.mathmod.item.CipherScribe;
import com.mathmod.cipher.CipherText;
import com.mathmod.cipher.Cipher;
import com.mathmod.MathMod;
import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.client.MatterIcons;
import com.mathmod.drawing.Judgement;
import com.mathmod.drawing.Listing;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.errand.NetworkWords;
import com.mathmod.errand.PropertyWords;
import com.mathmod.figure.Freehand;
import com.mathmod.guide.Lesson;
import com.mathmod.guide.Lessons;
import com.mathmod.item.ChalkItem;
import com.mathmod.item.Matters;
import com.mathmod.network.DrawSignPayload;
import com.mathmod.network.InscribeAnchorPayload;
import com.mathmod.network.MarkLinePayload;
import com.mathmod.program.AnchorProgramPreset;
import com.mathmod.registry.ModBlocks;
import com.mathmod.tables.Property;
import com.mathmod.tables.PropertyTable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;

/**
 * The symbols that chalk can put on a spot of a drawing, sorted by the question they answer. A symbol that says how much
 * asks for its dots before it is drawn. On the Anchor itself, white chalk may choose a ready theorem instead. Without a
 * drawing around the Anchor, those are all there is.
 */
public final class SignPaletteScreen extends Screen {
    private static final String KEY = "screen.mathmod.sign_palette.";
    private static final int WIDTH = 314;
    private static final int HEIGHT = 234;
    private static final int TILE = 18;
    private static final int LEFT = 12;
    private static final int RIGHT = 140;
    private static final int TOP = 28;
    private static final int ROW = 34;
    /** The rows of the ready theorems share their edges. */
    private static final int THEOREM_ROW = ChoiceRow.HEIGHT - 1;
    /** From the name of a group to its tiles. */
    private static final int NAME = 11;
    private static final int DOTS_ROW = TOP + 5 * ROW;
    /** The block in the other hand, beside the dots: no other row has room for its groups. */
    private static final int BLOCKS = RIGHT + 102;
    private static final int SHAPES = RIGHT + 66;
    private static final List<Sign> SHAPE_SIGNS = Arrays.stream(Sign.values()).filter(Sign::ofShape).toList();
    /** Between the ready theorems and the line under them. */
    private static final int UNDER_THEOREMS = TOP + AnchorProgramPreset.values().length * THEOREM_ROW + 3;
    /** Rows of Ciphers at once. */
    private static final int CIPHERS = AnchorProgramPreset.values().length;
    /** The block itself and its widest groups. More have no room. */
    private static final int MOST_BLOCKS = 3;
    /** States of the mod in the row, before the one that opens the others. */
    private static final int MORE = (int) Arrays.stream(Sign.values()).filter(sign -> sign.group() == Sign.Group.STATE && sign != Sign.PROPERTY).count();
    /** The dots on the tile of the symbol that has nothing else. */
    private static final int SAMPLE_DOTS = 5;

    /** Draws a symbol that has a texture, around a point. */
    static void draw(GuiGraphics graphics, Sign sign, int x, int y) {
        graphics.blit(MathMod.id(sign.texture().orElseThrow()), x - TILE / 2 + (TILE - sign.width()) / 2, y - TILE / 2 + (TILE - sign.height()) / 2,
                0.0F, 0.0F, sign.width(), sign.height(), sign.width(), sign.height());
    }

    /** Where each group goes, as column and row. The states fill a whole row. */
    private enum Place {
        WHO(LEFT, 0), HOW_MUCH(RIGHT, 0), WHERE(LEFT, 1), TURN(RIGHT, 1), MEASURE(LEFT, 2), BECOMES(RIGHT, 2),
        /** Three beside how much, and the others under them. */
        FUNCTION(RIGHT + 104, 0, 3),
        /** Beside what a count becomes, because the names of what the other hand holds need a whole row. */
        SITE(RIGHT + 82, 2), MATTER(LEFT, 3), SKY(RIGHT + 95, 3), STATE(LEFT, 4),
        /** Under the functions of a list, because it is for when a list is empty. */
        IF_NONE(RIGHT + 142, 2),
        /** Behind the states: what stands on the ends of a line. */
        LIMIT(RIGHT + 124, 4);

        private final int x;
        private final int y;
        /** Tiles in one row. */
        private final int across;

        Place(int x, int row) {
            this(x, row, Integer.MAX_VALUE);
        }

        Place(int x, int row, int across) {
            this.across = across;
            this.x = x;
            this.y = TOP + row * ROW;
        }

        private Sign.Group group() {
            return Sign.Group.valueOf(name());
        }
    }

    private final BlockPos anchor;
    private final Spot spot;
    /** The ready theorem that the Anchor has, or nothing. */
    private final String inscribed;
    private final List<Tile> dots = new ArrayList<>();
    private int left;
    private int top;
    /** The symbol that waits for its dots. */
    private Mark waiting;
    /** The list of ready theorems is open instead of the symbols. */
    private boolean theorems;
    /** The Ciphers that take each bead of a list are open instead of the symbols. */
    private boolean ciphers;
    /** The properties that files of this server describe are open instead of the symbols. */
    private boolean properties;
    /** What the drawing itself is like is open instead of the symbols. */
    private boolean shapes;
    private int first;

    private SignPaletteScreen(BlockPos anchor, Spot spot, String inscribed) {
        super(Component.translatable(KEY + (spot.same(Spot.CENTER) ? "title_middle" : "title")));
        this.anchor = anchor;
        this.spot = spot;
        this.inscribed = inscribed;
    }

    public static void open(BlockPos anchor, Spot spot, String inscribed) {
        SignPaletteScreen screen = new SignPaletteScreen(anchor, spot, inscribed);
        screen.theorems = !screen.takesSigns();
        screen.shapes = screen.drawn().filter(mark -> mark.sign().ofShape()).isPresent();
        screen.properties = screen.drawn().filter(mark -> mark.sign() == Sign.PROPERTY).isPresent();
        screen.ciphers = screen.drawn().filter(mark -> mark.sign() == Sign.CIPHER).isPresent();
        screen.waiting = screen.drawn().filter(screen::asksForDots).orElse(null);
        Minecraft.getInstance().setScreen(screen);
    }

    /** From the window of the function: the symbols for the middle, or the ready theorems. */
    static void open(BlockPos anchor, String inscribed, boolean theorems) {
        SignPaletteScreen screen = new SignPaletteScreen(anchor, Spot.CENTER, inscribed);
        screen.theorems = theorems || !screen.takesSigns();
        Minecraft.getInstance().setScreen(screen);
    }

    /** An empty corner needs to know what a symbol is, and a drawing that says something what it says. */
    private Lesson lesson() {
        return onLine() ? Lessons.of("hand") : minecraft.level.getBlockEntity(anchor) instanceof RuneAnchorBlockEntity entity && !entity.drawing().marks().isEmpty()
                ? Lessons.like("", entity.drawing()) : Lessons.of("symbols");
    }

    /** Symbols need a drawing. Without one, chalk only opens this screen on an Anchor, for its theorems. */
    private boolean takesSigns() {
        return !spot.same(Spot.CENTER) || Minecraft.getInstance().level != null
                && Minecraft.getInstance().level.getBlockEntity(anchor) instanceof RuneAnchorBlockEntity entity && entity.drawing().hasChalk();
    }

    @Override
    public Component getTitle() {
        return theorems ? Component.translatable(KEY + "theorems") : ciphers ? Component.translatable(KEY + "ciphers.title") : properties ? Component.translatable(KEY + "properties") : shapes ? Component.translatable(KEY + "shapes") : super.getTitle();
    }

    /** The symbol that stands on the spot now. */
    private Optional<Mark> drawn() {
        return Minecraft.getInstance().level != null
                && Minecraft.getInstance().level.getBlockEntity(anchor) instanceof RuneAnchorBlockEntity entity
                ? entity.drawing().markAt(spot, Spot.SAME) : Optional.empty();
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        dots.clear();
        if (theorems) {
            addTheorems();
        } else if (ciphers) {
            addCiphers();
        } else if (properties) {
            addProperties();
        } else if (shapes) {
            addShapes();
        } else {
            addSigns();
        }
        if (spot.same(Spot.CENTER) && ChalkItem.inscribes(chalk()) && takesSigns()) {
            addRenderableWidget(MathButton.action(left + WIDTH - 136, top + 5, 106, Component.translatable(KEY + (theorems ? "signs" : "theorems")), pressed -> {
                theorems = !theorems;
                rebuildWidgets();
            }, MathButton.Tone.PRIMARY));
        }
        if (spot.same(Spot.CENTER) && ChalkItem.inscribes(chalk())) {
            MathButton function = MathButton.action(left + WIDTH - 136 - 62, top + 5, 60, Component.translatable(KEY + "function"),
                    pressed -> ChalkFunctionScreen.open(anchor, inscribed), MathButton.Tone.PRIMARY);
            function.setTooltip(Tooltip.create(Component.translatable(KEY + "function.hint")));
            addRenderableWidget(function);
        }
        if (onLine() && !theorems) {
            // A line drawn by hand is also a corner without a symbol, or only a line.
            addLineButton(0, "empty_corner", true);
            addLineButton(1, "plain_line", false);
        }
        if (rolls()) {
            MathButton other = MathButton.action(left + WIDTH - 30 - 72, top + 5, 70, Component.translatable(KEY + (ciphers ? "signs" : "ciphers")), pressed -> {
                ciphers = !ciphers;
                rebuildWidgets();
            }, MathButton.Tone.PRIMARY);
            other.setTooltip(Tooltip.create(Component.translatable(KEY + (ciphers ? "ciphers.back" : "ciphers.hint"))));
            addRenderableWidget(other);
        }
        MathButton guide = MathButton.iconAction(left + WIDTH - 26, top + 7, 14, 16, Component.translatable("guide.mathmod.screen.open"), Component.literal("?"),
                pressed -> GuideScreen.open(lesson()), MathButton.Tone.NEUTRAL);
        guide.setTooltip(Tooltip.create(guide.getMessage()));
        addRenderableWidget(guide);
    }

    /** True beside the line of a list. */
    private boolean rolls() {
        return minecraft.level.getBlockEntity(anchor) instanceof RuneAnchorBlockEntity entity && Listing.rollsAt(entity.drawing(), spot);
    }

    private List<Cipher> functions() {
        return CipherScribe.book(minecraft.player).ciphers().stream().filter(cipher -> cipher.isFunction() || cipher.actsOnEach() && living(cipher)).toList();
    }

    /** One that acts is only offered where the line lists creatures that it suits. */
    private boolean living(Cipher cipher) {
        return Minecraft.getInstance().level.getBlockEntity(anchor) instanceof RuneAnchorBlockEntity entity && Listing.source(entity.drawing())
                .filter(source -> source.sign().group() != Sign.Group.MATTER && cipher.suits(source.sign() == Sign.ROLL)).isPresent();
    }

    private static Component does(Cipher cipher) {
        return cipher.gaps().isEmpty() ? Component.translatable(KEY + "ciphers.acts_same")
                : Component.translatable(KEY + (cipher.isFunction() ? "ciphers.fills" : "ciphers.acts"), FunctionWords.gaps(cipher.gaps()).getFirst());
    }

    private void addCiphers() {
        List<Cipher> known = functions();
        first = Math.clamp(first, 0, Math.max(0, known.size() - CIPHERS));
        for (int i = first; i < Math.min(known.size(), first + CIPHERS); i++) {
            Cipher cipher = known.get(i);
            String copy = CipherText.open(cipher);
            addRenderableWidget(new ChoiceRow(left + LEFT + TILE, top + TOP + (i - first) * THEOREM_ROW, WIDTH - 2 * LEFT - TILE, Component.literal(cipher.name()),
                    does(cipher), () -> drawn().filter(mark -> mark.matter().equals(copy)).isPresent(), () -> {
                        PacketDistributor.sendToServer(new DrawCipherPayload(anchor, spot, cipher.id()));
                        onClose();
                    }));
        }
    }

    /** Beside the line of a list they are read, and anywhere else they are given. */
    private boolean reads() {
        return Minecraft.getInstance().level.getBlockEntity(anchor) instanceof RuneAnchorBlockEntity entity && Listing.source(entity.drawing()).isPresent();
    }

    private List<Property> known() {
        return reads() ? PropertyTable.ofCreatures() : PropertyTable.given();
    }

    private void addProperties() {
        List<Property> known = known();
        first = Math.clamp(first, 0, Math.max(0, known.size() - CIPHERS));
        for (int i = first; i < Math.min(known.size(), first + CIPHERS); i++) {
            Mark mark = new Mark(spot, Sign.PROPERTY, 0, known.get(i).id());
            addRenderableWidget(new ChoiceRow(left + LEFT + TILE, top + TOP + (i - first) * THEOREM_ROW, WIDTH - 2 * LEFT - TILE, PropertyWords.name(known.get(i)),
                    reads() ? PropertyWords.reads(known.get(i)) : PropertyWords.does(known.get(i)), () -> drawn().filter(before -> isSame(before, mark)).isPresent(), () -> draw(mark)));
        }
        if (takesSigns()) {
            addRenderableWidget(MathButton.action(left + WIDTH - 30 - 72, top + 5, 70, Component.translatable(KEY + "signs"), pressed -> {
                properties = false;
                rebuildWidgets();
            }, MathButton.Tone.PRIMARY));
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int next = first - (int) Math.signum(scrollY);
        if (!ciphers && !properties || next < 0 || next > (ciphers ? functions().size() : known().size()) - CIPHERS) {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        first = next;
        rebuildWidgets();
        return true;
    }

    private BlockPos line() {
        return anchor.offset((int) Math.round(spot.x()), 0, (int) Math.round(spot.z()));
    }

    /** True for a symbol on a line drawn block by block. */
    private boolean onLine() {
        return minecraft.level.getBlockEntity(anchor) instanceof RuneAnchorBlockEntity entity && Freehand.onBlock(entity.drawing(), spot)
                && minecraft.level.getBlockState(line()).is(ModBlocks.CHALK_GLYPH.get());
    }

    private void addLineButton(int index, String name, boolean corner) {
        MathButton button = MathButton.action(left + WIDTH - 30 - (2 - index) * 82, top + 5, 80, Component.translatable(KEY + name), pressed -> {
            PacketDistributor.sendToServer(new MarkLinePayload(line(), corner));
            onClose();
        }, MathButton.Tone.PRIMARY);
        button.setTooltip(Tooltip.create(Component.translatable(KEY + name + ".hint")));
        button.active = drawn().isPresent() || minecraft.level.getBlockState(line()).getValue(ChalkGlyphBlock.CORNER) != corner;
        addRenderableWidget(button);
    }

    private void addTheorems() {
        AnchorProgramPreset[] presets = AnchorProgramPreset.values();
        for (int i = 0; i < presets.length; i++) {
            AnchorProgramPreset preset = presets[i];
            addRenderableWidget(new ChoiceRow(left + LEFT - 4, top + TOP + i * THEOREM_ROW, WIDTH - 2 * (LEFT - 4),
                    Component.translatable(preset.displayNameKey()), Component.translatable(preset.summaryKey()),
                    () -> preset.id().equals(inscribed), () -> {
                        PacketDistributor.sendToServer(new InscribeAnchorPayload(anchor, preset.id()));
                        onClose();
                    }));
        }
    }

    private void addShapes() {
        for (int i = 0; i < SHAPE_SIGNS.size(); i++) {
            Mark mark = new Mark(spot, SHAPE_SIGNS.get(i), 0);
            addRenderableWidget(new ChoiceRow(left + LEFT + TILE, top + TOP + i * THEOREM_ROW, WIDTH - 2 * LEFT - TILE, Component.translatable(mark.sign().translationKey()),
                    Component.translatable(mark.sign().hintKey()), () -> drawn().filter(before -> isSame(before, mark)).isPresent(), () -> choose(mark)));
        }
    }

    private void addSigns() {
        for (Place place : Place.values()) {
            List<Sign> signs = Arrays.stream(Sign.values())
                    .filter(sign -> sign.group() != Sign.Group.PART && !sign.ofShape() && (sign == Sign.CHAMBER ? Place.WHERE : sign == Sign.REBOUND ? Place.SITE : Place.valueOf(sign.group().name())) == place && sign != Sign.MATTER && sign != Sign.BLOCK && sign != Sign.TOWARD && sign != Sign.CIPHER && sign != Sign.PROPERTY).toList();
            for (int i = 0; i < signs.size(); i++) {
                Sign sign = signs.get(i);
                Tile tile = new Tile(left + place.x + i % place.across * TILE, top + place.y + NAME + i / place.across * ROW, sign, SAMPLE_DOTS,
                        Component.translatable(sign.translationKey()), () -> choose(new Mark(spot, sign, 0)),
                        () -> waiting != null && isSame(waiting, new Mark(spot, sign, 0)) || waiting == null && drawn().filter(mark -> isSame(mark, new Mark(spot, sign, 0))).isPresent());
                tile.setTooltip(Tooltip.create(Component.empty().append(tile.getMessage()).append("\n")
                        .append(MathGuiTheme.tooltipSecondary(Component.translatable(sign.hintKey())))));
                addRenderableWidget(tile);
            }
        }
        addMatter();
        // After the last state, because these are more of them.
        Tile more = new Tile(left + Place.STATE.x + TILE * MORE, top + Place.STATE.y + NAME, Sign.PROPERTY, 0, Component.translatable(KEY + "properties"), () -> {
            properties = true;
            first = 0;
            rebuildWidgets();
        }, () -> false);
        more.setTooltip(Tooltip.create(Component.empty().append(more.getMessage()).append("\n").append(MathGuiTheme.tooltipSecondary(Component.translatable(Sign.PROPERTY.hintKey())))));
        addRenderableWidget(more);
        // Beside the blocks, where the dots do not reach.
        Tile shape = new Tile(left + SHAPES, top + DOTS_ROW + NAME, Sign.ANGLE, 0, Component.translatable(KEY + "shapes"), () -> {
            shapes = true;
            rebuildWidgets();
        }, () -> false);
        shape.setTooltip(Tooltip.create(Component.empty().append(shape.getMessage()).append("\n").append(MathGuiTheme.tooltipSecondary(Component.translatable(KEY + "shapes.about")))));
        addRenderableWidget(shape);
        for (int i = 0; i <= Mark.MOST_DOTS; i++) {
            int many = i;
            Tile tile = new Tile(left + LEFT + i * TILE, top + DOTS_ROW + NAME, Sign.AMOUNT, i,
                    i == 0 ? Component.translatable(KEY + "no_dots") : Component.translatable(KEY + "dots", i, Mark.MOST_DOTS),
                    () -> draw(new Mark(spot, waiting.sign(), many, waiting.matter())),
                    () -> waiting != null && drawn().filter(mark -> isSame(mark, waiting) && mark.dots() == many).isPresent());
            tile.setTooltip(Tooltip.create(tile.getMessage()));
            dots.add(addRenderableWidget(tile));
        }
        showDots();
    }

    /** The item in the other hand, and its groups. Without one, a hint in their place. */
    private void addMatter() {
        List<String> names = Matters.of(other());
        // After the symbols that name nothing.
        int x = left + Place.MATTER.x + TILE * (int) Arrays.stream(Sign.values()).filter(sign -> sign.group() == Sign.Group.MATTER && sign != Sign.MATTER).count();
        int y = top + Place.MATTER.y + NAME;
        List<Mark> marks = new ArrayList<>();
        Matters.liquid(other()).ifPresent(liquid -> marks.add(new Mark(spot, Sign.LIQUID, 0, liquid)));
        names.forEach(name -> marks.add(new Mark(spot, Sign.MATTER, 0, name)));
        addNamed(x, y, marks, Sign.MATTER, "hold_item", "group");
        addNamed(left + BLOCKS, top + DOTS_ROW + NAME,
                Matters.blocks(other()).stream().limit(MOST_BLOCKS).map(name -> new Mark(spot, Sign.BLOCK, 0, name)).toList(), Sign.BLOCK, "hold_block", "block_group");
    }

    /** Tiles for what the other hand holds, or one that says to hold something. */
    private void addNamed(int x, int y, List<Mark> named, Sign sign, String hold, String group) {
        List<Mark> marks = named.isEmpty() ? List.of(new Mark(spot, sign, 0)) : named;
        for (int i = 0; i < marks.size(); i++) {
            Mark mark = marks.get(i);
            Tile tile = new Tile(x + i * TILE, y, mark, 0, NetworkWords.matter(mark),
                    () -> waiting != null ? isSame(waiting, mark) : drawn().filter(before -> isSame(before, mark)).isPresent(),
                    named.isEmpty() ? () -> { } : () -> choose(mark));
            tile.active = !named.isEmpty();
            tile.setTooltip(Tooltip.create(Component.empty().append(tile.getMessage()).append("\n").append(MathGuiTheme.tooltipSecondary(
                    Component.translatable(named.isEmpty() ? KEY + hold : mark.group() ? KEY + group : mark.sign().hintKey())))));
            addRenderableWidget(tile);
        }
    }

    /** What the hand without the chalk holds. */
    private ItemStack other() {
        return minecraft.player.getMainHandItem() == chalk() ? minecraft.player.getOffhandItem() : minecraft.player.getMainHandItem();
    }

    private static boolean isSame(Mark mark, Mark other) {
        return mark.sign() == other.sign() && mark.matter().equals(other.matter());
    }

    /** Dots around a matter only count in the middle of a circle of a judgement and at the start of a list, where they are stacks. */
    private boolean asksForDots(Mark mark) {
        return mark.sign().measured() && (mark.sign().group() != Sign.Group.MATTER || judges());
    }

    private boolean judges() {
        return Minecraft.getInstance().level.getBlockEntity(anchor) instanceof RuneAnchorBlockEntity entity && (Judgement.drawn(entity.drawing()) || listed());
    }

    private boolean listed() {
        return Minecraft.getInstance().level.getBlockEntity(anchor) instanceof RuneAnchorBlockEntity entity && Listing.startsAt(entity.drawing(), spot);
    }

    private ItemStack chalk() {
        return ChalkItem.held(minecraft.player);
    }

    private void choose(Mark mark) {
        if (asksForDots(mark)) {
            waiting = mark;
            showDots();
        } else {
            draw(mark);
        }
    }

    private void showDots() {
        for (int i = 0; i < dots.size(); i++) {
            dots.get(i).visible = waiting != null && i >= waiting.sign().fewestDots();
            if (i == 0) {
                dots.get(i).setMessage(Component.translatable(KEY + (waiting != null && waiting.sign().group() == Sign.Group.MATTER ? listed() ? "one_stack" : "no_stacks" : waiting != null && waiting.sign() == Sign.MAYBE ? "nothing" : "no_dots")));
                dots.get(i).setTooltip(Tooltip.create(dots.get(i).getMessage()));
            }
        }
    }

    private void draw(Mark mark) {
        PacketDistributor.sendToServer(new DrawSignPayload(anchor, spot, mark.sign(), mark.dots(), mark.matter()));
        onClose();
    }

    @Override
    public void tick() {
        if (chalk().isEmpty() || !(minecraft.level.getBlockEntity(anchor) instanceof RuneAnchorBlockEntity)) {
            onClose();
        }
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        int many = key - GLFW.GLFW_KEY_0;
        if (!theorems && !ciphers && !properties && !shapes && waiting != null && many >= waiting.sign().fewestDots() && many <= Mark.MOST_DOTS) {
            draw(new Mark(spot, waiting.sign(), many, waiting.matter()));
            return true;
        }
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

    /** Without the blur, so that the drawing can still be seen around the panel. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        MathGuiTheme.fillChamfered(graphics, left, top, WIDTH, HEIGHT, MathGuiTheme.INK);
        MathGuiTheme.outlineChamfered(graphics, left, top, WIDTH, HEIGHT, MathGuiTheme.GOLD);
        graphics.drawString(font, getTitle(), left + LEFT, top + 11, MathGuiTheme.IVORY, false);
        if (theorems) {
            graphics.drawString(font, Component.translatable(KEY + (takesSigns() ? "theorem_silences" : "theorem_alone")), left + LEFT, top + UNDER_THEOREMS, MathGuiTheme.MUTED, false);
            return;
        }
        if (ciphers) {
            List<Cipher> known = functions();
            for (int i = first; i < Math.min(known.size(), first + CIPHERS); i++) {
                CipherIcons.copy(graphics, CipherText.open(known.get(i)), left + LEFT + TILE / 2 - 2, top + TOP + (i - first) * THEOREM_ROW + ChoiceRow.HEIGHT / 2);
            }
            Component below = Component.translatable(KEY + (known.isEmpty() ? "ciphers.none" : "ciphers.about"));
            int y = top + (known.isEmpty() ? TOP : UNDER_THEOREMS);
            for (var words : font.split(below, WIDTH - 2 * LEFT)) {
                graphics.drawString(font, words, left + LEFT, y, MathGuiTheme.MUTED, false);
                y += 10;
            }
            return;
        }
        if (properties) {
            List<Property> known = known();
            for (int i = first; i < Math.min(known.size(), first + CIPHERS); i++) {
                FormulaPanel.symbol(graphics, new Mark(Spot.CENTER, Sign.PROPERTY, 0, known.get(i).id()), left + LEFT + TILE / 2 - 2, top + TOP + (i - first) * THEOREM_ROW + ChoiceRow.HEIGHT / 2, 0);
            }
            graphics.drawString(font, Component.translatable(KEY + (reads() ? "properties.reads" : "properties.gives")), left + LEFT, top + UNDER_THEOREMS, MathGuiTheme.MUTED, false);
            return;
        }
        if (shapes) {
            for (int i = 0; i < SHAPE_SIGNS.size(); i++) {
                draw(graphics, SHAPE_SIGNS.get(i), left + LEFT + TILE / 2 - 2, top + TOP + i * THEOREM_ROW + ChoiceRow.HEIGHT / 2);
            }
            int y = top + TOP + SHAPE_SIGNS.size() * THEOREM_ROW + 6;
            for (var words : font.split(Component.translatable(KEY + "shapes.about"), WIDTH - 2 * LEFT)) {
                graphics.drawString(font, words, left + LEFT, y, MathGuiTheme.MUTED, false);
                y += 10;
            }
            return;
        }
        // One panel for the functions, whose second row would seem to go on from the turns.
        MathGuiTheme.fillChamfered(graphics, left + Place.FUNCTION.x - 3, top + Place.FUNCTION.y - 3, Place.FUNCTION.across * TILE + 4, 2 * ROW, MathGuiTheme.SURFACE_RAISED);
        for (Place place : Place.values()) {
            Component name = Component.translatable(place.group().translationKey());
            // The last group has one tile, and its name may be longer than that.
            graphics.drawString(font, name, left + Math.min(place.x, WIDTH - LEFT + 3 - font.width(name)), top + place.y, MathGuiTheme.TEAL, false);
        }
        Component below = waiting == null ? Component.translatable(KEY + "choose", Prices.BLOCKS_PER_SYMBOL.count())
                : Component.translatable(KEY + (waiting.sign().group() == Sign.Group.MATTER ? "how_many_stacks" : "how_many"), NetworkWords.matter(waiting));
        graphics.drawString(font, below, left + LEFT, top + DOTS_ROW, waiting == null ? MathGuiTheme.MUTED : MathGuiTheme.GOLD, false);
        if (waiting == null) {
            // A question about dots may need the whole row.
            graphics.drawString(font, Component.translatable(Sign.Group.SHAPE.translationKey()), left + SHAPES, top + DOTS_ROW, MathGuiTheme.TEAL, false);
            graphics.drawString(font, Component.translatable(Sign.BLOCK.translationKey()), left + BLOCKS, top + DOTS_ROW, MathGuiTheme.TEAL, false);
        }
    }

    /** A symbol, or a number of dots around nothing. */
    static final class Tile extends AbstractButton {
        /** Where the eight dots go in a tile, clockwise from north. */
        private static final int[][] DOTS = {{12, 3}, {15, 6}, {15, 12}, {12, 15}, {6, 15}, {3, 12}, {3, 6}, {6, 3}};
        private final Sign sign;
        /** What a symbol of matter names, which is shown in its place. */
        private final Mark mark;
        private final int many;
        private final Runnable press;
        private final BooleanSupplier selected;

        Tile(int x, int y, Sign sign, int many, Component name, Runnable press, BooleanSupplier selected) {
            this(x, y, new Mark(Spot.CENTER, sign, 0), many, name, selected, press);
        }

        Tile(int x, int y, Mark mark, int many, Component name, BooleanSupplier selected, Runnable press) {
            super(x, y, TILE, TILE, name);
            this.sign = mark.sign();
            this.mark = mark;
            this.many = many;
            this.press = press;
            this.selected = selected;
        }

        @Override
        public void onPress() {
            press.run();
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            boolean on = selected.getAsBoolean();
            MathGuiTheme.fillChamfered(graphics, getX() + 1, getY() + 1, TILE - 2, TILE - 2,
                    on ? MathGuiTheme.SURFACE_SELECTED : isHoveredOrFocused() ? MathGuiTheme.SURFACE_RAISED : MathGuiTheme.SURFACE);
            if (on || isHoveredOrFocused()) {
                MathGuiTheme.outlineChamfered(graphics, getX(), getY(), TILE, TILE, on ? MathGuiTheme.TEAL : MathGuiTheme.GOLD);
            }
            if (MatterIcons.draw(graphics, mark, getX() + (TILE - 16) / 2, getY() + (TILE - 16) / 2)) {
                if (mark.group()) {
                    // The corner of a second tile under this one, so that a group does not look like its item.
                    graphics.fill(getX() + 3, getY() + TILE - 1, getX() + TILE, getY() + TILE, MathGuiTheme.TEAL);
                    graphics.fill(getX() + TILE - 1, getY() + 3, getX() + TILE, getY() + TILE - 1, MathGuiTheme.TEAL);
                }
                return;
            }
            if (sign == Sign.MATTER) {
                return;
            }
            if (sign == Sign.TOWARD && !mark.matter().isEmpty()) {
                PlaceGlyphs.draw(graphics, mark.matter(), getX() + TILE / 2, getY() + TILE / 2, 2, MathGuiTheme.IVORY);
                return;
            }
            if (sign.texture().isPresent()) {
                draw(graphics, sign, getX() + TILE / 2, getY() + TILE / 2);
                return;
            }
            for (int i = 0; i < DOTS.length; i++) {
                graphics.fill(getX() + DOTS[i][0], getY() + DOTS[i][1], getX() + DOTS[i][0] + 2, getY() + DOTS[i][1] + 2,
                        i < many ? MathGuiTheme.TEAL : MathGuiTheme.ACCENT_DISABLED);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
