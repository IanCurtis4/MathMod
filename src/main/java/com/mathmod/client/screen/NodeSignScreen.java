package com.mathmod.client.screen;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieceBlockEntity;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.item.ChalkItem;
import com.mathmod.network.DrawNodePayload;
import com.mathmod.place.PlaceValue;
import com.mathmod.place.PlaceValues;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** The symbols for a node of a piece in the air: a part of the circle below, how it moves, and in how much time. */
public final class NodeSignScreen extends Screen {
    private static final String KEY = "screen.mathmod.node_sign.";
    private static final int WIDTH = 236;
    private static final int HEIGHT = 206;
    private static final int TILE = 18;
    private static final int LEFT = 12;
    private static final int RIGHT = 126;
    private static final int TOP = 28;
    private static final int ROW = 34;
    private static final int NAME = 11;
    /** The points of the place that fit in a row, the nearest ones. */
    private static final int POINTS = 6;

    /** What stands together, and where. */
    private enum Group {
        PART(LEFT, 0, Sign.PART_WAY, Sign.PART_REACH, Sign.PART_STRENGTH, Sign.PART_WHO),
        MOTION(RIGHT, 0, Sign.WAVE, Sign.STEP),
        TURN(LEFT, 1, Sign.TURN_1, Sign.TURN_2, Sign.TURN_3, Sign.TURN_4, Sign.PLACE, Sign.OUTSIDE),
        AMOUNT(RIGHT, 1, Sign.TIME, Sign.AMOUNT, Sign.PLUMB),
        /** Only a hexagon asks for these. */
        WAY(LEFT, 2, Sign.UP, Sign.AWAY, Sign.STEP),
        AGAIN(RIGHT, 2, Sign.ITSELF),
        WORLD(RIGHT + 2 * TILE, 2, Sign.NIGHT, Sign.BLOCK, Sign.ORE),
        WHO(RIGHT, 3, Sign.CREATURES, Sign.FOES, Sign.WORKING, Sign.REFINE);

        private final int x;
        private final int y;
        private final List<Sign> signs;

        Group(int x, int row, Sign... signs) {
            this.x = x;
            this.y = TOP + row * ROW;
            this.signs = List.of(signs);
        }
    }

    private final BlockPos node;
    private final List<SignPaletteScreen.Tile> dots = new ArrayList<>();
    private int left;
    private int top;
    /** The symbol that waits for its dots. */
    private Sign waiting;
    /** The window that this one came from, or {@code null}. */
    private Screen before;

    private NodeSignScreen(BlockPos node) {
        super(Component.translatable(KEY + "title"));
        this.node = node;
    }

    public static void open(BlockPos node) {
        NodeSignScreen screen = new NodeSignScreen(node);
        screen.waiting = screen.drawn().map(Mark::sign).filter(Sign::measured).orElse(null);
        Minecraft.getInstance().setScreen(screen);
    }

    /** From another window, which comes back afterwards. */
    static void open(BlockPos node, Screen before) {
        open(node);
        ((NodeSignScreen) Minecraft.getInstance().screen).before = before;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(before);
    }

    private Optional<Mark> drawn() {
        return Minecraft.getInstance().level != null && Minecraft.getInstance().level.getBlockEntity(node) instanceof SolidPieceBlockEntity piece && piece.piece() != null
                && Minecraft.getInstance().level.getBlockEntity(piece.piece().middle(node)) instanceof RuneAnchorBlockEntity anchor
                ? anchor.solid().map(form -> form.marks().get(piece.piece().at())) : Optional.empty();
    }

    /** The names that the Anchor of the piece knows. */
    private List<String> points() {
        return Minecraft.getInstance().level != null && Minecraft.getInstance().level.getBlockEntity(node) instanceof SolidPieceBlockEntity piece && piece.piece() != null
                ? PlaceValues.around(Minecraft.getInstance().level, piece.piece().middle(node)).stream().filter(known -> known.value().held() instanceof PlaceValue.Point).map(known -> known.value().name()).distinct().limit(POINTS).toList() : List.of();
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        dots.clear();
        for (Group group : Group.values()) {
            for (int i = 0; i < group.signs.size(); i++) {
                Sign sign = group.signs.get(i);
                SignPaletteScreen.Tile tile = new SignPaletteScreen.Tile(left + group.x + i * TILE, top + group.y + NAME, sign, 5, Component.translatable(sign.translationKey()),
                        () -> choose(sign), () -> waiting == null ? drawn().filter(mark -> mark.sign() == sign).isPresent() : waiting == sign);
                tile.setTooltip(Tooltip.create(Component.empty().append(tile.getMessage()).append("\n")
                        .append(MathGuiTheme.tooltipSecondary(Component.translatable(sign.group() == Sign.Group.PART ? sign.hintKey() : KEY + (group == Group.WAY ? "way." : "") + sign.id())))));
                addRenderableWidget(tile);
            }
        }
        List<String> names = points();
        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            Mark mark = new Mark(Spot.CENTER, Sign.TOWARD, 0, name);
            SignPaletteScreen.Tile tile = new SignPaletteScreen.Tile(left + LEFT + i * TILE, top + TOP + 3 * ROW + NAME, mark, 0, Component.literal(name),
                    () -> drawn().filter(mark::equals).isPresent(), () -> draw(Sign.TOWARD, 0, name));
            tile.setTooltip(Tooltip.create(Component.empty().append(name).append("\n").append(MathGuiTheme.tooltipSecondary(Component.translatable(KEY + "toward")))));
            addRenderableWidget(tile);
        }
        for (int i = 0; i <= Mark.MOST_DOTS; i++) {
            int many = i;
            SignPaletteScreen.Tile tile = new SignPaletteScreen.Tile(left + LEFT + i * TILE, top + TOP + 4 * ROW + NAME, Sign.AMOUNT, i,
                    i == 0 ? Component.translatable("screen.mathmod.sign_palette.no_dots") : Component.translatable("screen.mathmod.sign_palette.dots", i, Mark.MOST_DOTS),
                    () -> draw(waiting, many, ""), () -> drawn().filter(mark -> mark.sign() == waiting && mark.dots() == many).isPresent());
            tile.setTooltip(Tooltip.create(tile.getMessage()));
            dots.add(addRenderableWidget(tile));
        }
        showDots();
    }

    private void showDots() {
        for (int i = 0; i < dots.size(); i++) {
            dots.get(i).visible = waiting != null && i >= waiting.fewestDots();
        }
    }

    private void choose(Sign sign) {
        if (sign.measured()) {
            waiting = sign;
            showDots();
        } else {
            draw(sign, 0, "");
        }
    }

    private void draw(Sign sign, int many, String name) {
        PacketDistributor.sendToServer(new DrawNodePayload(node, sign, many, name));
        onClose();
    }

    @Override
    public void tick() {
        if (ChalkItem.held(minecraft.player).isEmpty() || !(minecraft.level.getBlockEntity(node) instanceof SolidPieceBlockEntity)) {
            onClose();
        }
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        int many = key - GLFW.GLFW_KEY_0;
        if (waiting != null && many >= waiting.fewestDots() && many <= Mark.MOST_DOTS) {
            draw(waiting, many, "");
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

    /** Without the blur, so that the piece can still be seen around the panel. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        MathGuiTheme.fillChamfered(graphics, left, top, WIDTH, HEIGHT, MathGuiTheme.INK);
        MathGuiTheme.outlineChamfered(graphics, left, top, WIDTH, HEIGHT, MathGuiTheme.GOLD);
        graphics.drawString(font, getTitle(), left + LEFT, top + 11, MathGuiTheme.IVORY, false);
        for (Group group : Group.values()) {
            graphics.drawString(font, Component.translatable(KEY + "group." + group.name().toLowerCase(java.util.Locale.ROOT)), left + group.x, top + group.y, MathGuiTheme.TEAL, false);
        }
        Component below = waiting == null ? Component.translatable(KEY + "choose") : Component.translatable(KEY + "how_many." + waiting.id());
        graphics.drawString(font, Component.translatable(KEY + (points().isEmpty() ? "no_points" : "points")), left + LEFT, top + TOP + 3 * ROW, points().isEmpty() ? MathGuiTheme.MUTED : MathGuiTheme.TEAL, false);
        graphics.drawString(font, below, left + LEFT, top + TOP + 4 * ROW, waiting == null ? MathGuiTheme.MUTED : MathGuiTheme.GOLD, false);
    }
}
