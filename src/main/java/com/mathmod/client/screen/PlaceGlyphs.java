package com.mathmod.client.screen;

import com.mathmod.drawing.PlaceGlyph;
import net.minecraft.client.gui.GuiGraphics;

/** The symbols of the values of a place, on a screen. */
final class PlaceGlyphs {
    private PlaceGlyphs() {
    }

    /** @param x the middle of the symbol */
    static void draw(GuiGraphics graphics, String name, int x, int y, int pixel, int color) {
        int left = x - PlaceGlyph.SIZE * pixel / 2;
        int top = y - PlaceGlyph.SIZE * pixel / 2;
        graphics.drawManaged(() -> PlaceGlyph.rows(name).forEach(row -> graphics.fill(left + row.x() * pixel, top + row.y() * pixel,
                left + (row.x() + row.length()) * pixel, top + (row.y() + 1) * pixel, color)));
    }
}
