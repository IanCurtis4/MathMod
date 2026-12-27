package com.mathmod.client.screen;

import com.mathmod.drawing.Sign;
import com.mathmod.cipher.CipherText;
import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.CipherPixels;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.PlaceGlyph;
import com.mathmod.drawing.Spot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FastColor;

/** The symbols of Ciphers on a screen. The middle of each is given. */
final class CipherIcons {
    private CipherIcons() {
    }

    /** @param size how wide it may be */
    static void draw(GuiGraphics graphics, Cipher cipher, int x, int y, int size) {
        cipher.drawn().ifPresentOrElse(pixels -> pixels(graphics, pixels, x, y, Math.max(1, size / CipherPixels.SIZE)), () -> circle(graphics, cipher.circle(), x, y, size));
    }

    static void pixels(GuiGraphics graphics, CipherPixels pixels, int x, int y, int pixel) {
        int left = x - CipherPixels.SIZE * pixel / 2;
        int top = y - CipherPixels.SIZE * pixel / 2;
        graphics.drawManaged(() -> {
            for (PlaceGlyph.Row row : pixels.runs()) {
                graphics.fill(left + row.x() * pixel, top + row.y() * pixel, left + (row.x() + row.length()) * pixel, top + (row.y() + 1) * pixel, MathGuiTheme.IVORY);
            }
            int middle = CipherPixels.HALF * pixel;
            graphics.fill(left + middle, top + middle, left + middle + pixel, top + middle + pixel, MathGuiTheme.GOLD);
        });
    }

    /** One that stands in a drawing, as large as any symbol. */
    static void copy(GuiGraphics graphics, String copy, int x, int y) {
        CipherText.read(copy).flatMap(Cipher::drawn).ifPresentOrElse(pixels -> pixels(graphics, pixels, x, y, 2), () -> SignPaletteScreen.draw(graphics, Sign.CIPHER, x, y));
    }

    /** The whole circle, as small as it has to be. */
    static void circle(GuiGraphics graphics, ChalkDrawing drawing, int x, int y, int size) {
        double scale = size / (2.0D * (drawing.extent() + 1.1D) * DrawnPixels.BLOCK);
        graphics.drawManaged(() -> DrawnPixels.chalk(drawing).forEach(run -> {
            for (int i = 0; i < run.length(); i++) {
                int atX = x + (int) Math.floor((run.x() + i + 0.5D) * scale);
                int atY = y + (int) Math.floor((run.z() + 0.5D) * scale);
                graphics.fill(atX, atY, atX + 1, atY + 1, run.color() == ChalkColor.WHITE ? MathGuiTheme.IVORY : FastColor.ARGB32.opaque(run.color().rgb()));
            }
        }));
        for (Mark mark : drawing.marks()) {
            int atX = x + (int) Math.round(mark.spot().x() * DrawnPixels.BLOCK * scale);
            int atY = y + (int) Math.round(mark.spot().z() * DrawnPixels.BLOCK * scale);
            graphics.fill(atX - 1, atY - 1, atX + 1, atY + 1, mark.spot().same(Spot.CENTER) ? MathGuiTheme.GOLD : MathGuiTheme.TEAL);
        }
    }
}
