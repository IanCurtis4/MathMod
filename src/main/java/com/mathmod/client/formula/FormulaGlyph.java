package com.mathmod.client.formula;

import java.util.Locale;

/**
 * The mod's own alphabet for operations. Each glyph is one white-and-teal texture in
 * {@code textures/gui/formula}, drawn at a whole multiple of its size.
 */
public enum FormulaGlyph {
    GATHER(17, 16),
    ACCUMULATE(8, 25),
    SPLIT(7, 7),
    JOIN(9, 7),
    REMOVE(9, 7),
    CHANGE(9, 10),
    IMPULSE(9, 9),
    PLACE(9, 9),
    EACH(7, 7),
    COUNT(7, 8),
    WAVE(13, 11),
    STEP(5, 6),
    BECOMES(11, 10),
    UP_TO(7, 6),
    PAYS(9, 7),
    ENTERS(9, 7),
    TURN_0(13, 13),
    TURN_1(13, 13),
    TURN_2(13, 13),
    TURN_3(13, 13),
    TURN_4(13, 13);

    private final int width;
    private final int height;

    FormulaGlyph(int width, int height) {
        this.width = width;
        this.height = height;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public String texture() {
        return "textures/gui/formula/" + name().toLowerCase(Locale.ROOT) + ".png";
    }

    public String translationKey() {
        return "screen.mathmod.proof_desk.glyph." + (name().startsWith("TURN_") ? "turn" : name().toLowerCase(Locale.ROOT));
    }

    /** A dial with that many eighths of a turn filled. */
    public static FormulaGlyph turn(int eighths) {
        return values()[TURN_0.ordinal() + Math.max(0, Math.min(4, eighths))];
    }
}
