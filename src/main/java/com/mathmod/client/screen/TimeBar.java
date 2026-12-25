package com.mathmod.client.screen;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The bar of time under a model, with a gap where each part starts, and over it a line that says what happens now. */
record TimeBar(int x, int y, int width) {
    private static final int CAPTION = 14;

    boolean contains(double mouseX, double mouseY) {
        return mouseX >= x - 2 && mouseX < x + width + 2 && mouseY >= y - 4 && mouseY < y + 7;
    }

    /** The part of the time at a point of the screen. */
    double share(double mouseX) {
        return Math.clamp((mouseX - x) / width, 0.0D, 1.0D);
    }

    /** @return true when the pointer is on a line that had no room */
    boolean render(GuiGraphics graphics, Font font, int mouseX, int mouseY, Component told, double share, List<Double> parts) {
        String caption = told.getString();
        boolean cut = font.width(caption) > width;
        graphics.drawString(font, cut ? font.plainSubstrByWidth(caption, width - font.width("...")) + "..." : caption, x, y - CAPTION, MathGuiTheme.IVORY, false);
        render(graphics, share, parts);
        return cut && mouseX >= x && mouseX < x + width && mouseY >= y - CAPTION - 1 && mouseY < y - CAPTION + 9;
    }

    /** The bar alone. */
    void render(GuiGraphics graphics, double share, List<Double> parts) {
        graphics.fill(x, y, x + width, y + 3, MathGuiTheme.SCROLL_TRACK);
        int reached = (int) Math.round(width * share);
        graphics.fill(x, y, x + reached, y + 3, MathGuiTheme.TEAL);
        for (double start : parts.subList(Math.min(1, parts.size()), parts.size())) {
            int at = x + (int) Math.round(width * start);
            graphics.fill(at, y, at + 1, y + 3, MathGuiTheme.SURFACE);
        }
        int thumb = Math.clamp(x + reached - 2, x, x + width - 4);
        graphics.fill(thumb, y - 2, thumb + 4, y + 5, MathGuiTheme.GOLD);
    }
}
