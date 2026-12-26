package com.mathmod.client.screen;

import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.item.ChalkItem;
import com.mathmod.network.MarkLinePayload;
import com.mathmod.registry.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;

/** What chalk can make of a line that was drawn block by block: a corner of a figure, or only a line. */
public final class ChalkLineScreen extends Screen {
    private static final String KEY = "screen.mathmod.chalk_line.";
    private static final int WIDTH = 270;
    private static final int HEIGHT = 74;
    private static final int LEFT = 10;
    private static final int TOP = 22;
    /** Under the crosshair, so that the line can still be seen. */
    private static final int BELOW = 16;

    private final BlockPos line;
    private int left;
    private int top;

    private ChalkLineScreen(BlockPos line) {
        super(Component.translatable(KEY + "title"));
        this.line = line;
    }

    public static void open(BlockPos line) {
        Minecraft.getInstance().setScreen(new ChalkLineScreen(line));
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = height / 2 + BELOW;
        addRow(0, "corner", true);
        addRow(1, "plain", false);
    }

    private void addRow(int row, String name, boolean corner) {
        addRenderableWidget(new ChoiceRow(left + LEFT, top + TOP + row * ChoiceRow.HEIGHT, WIDTH - 2 * LEFT,
                Component.translatable(KEY + name), Component.translatable(KEY + name + ".does"),
                () -> isLine() && state().getValue(ChalkGlyphBlock.CORNER) == corner,
                () -> {
                    PacketDistributor.sendToServer(new MarkLinePayload(line, corner));
                    onClose();
                }));
    }

    private BlockState state() {
        return minecraft.level.getBlockState(line);
    }

    private boolean isLine() {
        return state().is(ModBlocks.CHALK_GLYPH.get());
    }

    @Override
    public void tick() {
        if (ChalkItem.held(minecraft.player).isEmpty() || !isLine()) {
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

    /** Without the blur, so that the line can still be seen. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        MathGuiTheme.fillChamfered(graphics, left, top, WIDTH, HEIGHT, MathGuiTheme.INK);
        MathGuiTheme.outlineChamfered(graphics, left, top, WIDTH, HEIGHT, MathGuiTheme.GOLD);
        graphics.drawString(font, title, left + LEFT, top + 8, MathGuiTheme.IVORY, false);
    }
}
