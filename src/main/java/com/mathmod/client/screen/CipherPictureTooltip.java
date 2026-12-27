package com.mathmod.client.screen;

import com.mathmod.item.CipherPicture;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;

/** Draws the symbol of a Cipher in the tooltip of its sheet. */
public record CipherPictureTooltip(CipherPicture picture) implements ClientTooltipComponent {
    private static final int SIZE = 28;
    private static final int EDGE = 2;

    @Override
    public int getHeight() {
        return SIZE + 3 * EDGE;
    }

    @Override
    public int getWidth(Font font) {
        return SIZE + 2 * EDGE;
    }

    @Override
    public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
        graphics.fill(x, y, x + SIZE + 2 * EDGE, y + SIZE + 2 * EDGE, MathGuiTheme.SURFACE);
        CipherIcons.draw(graphics, picture.cipher(), x + EDGE + SIZE / 2, y + EDGE + SIZE / 2, SIZE);
    }
}
