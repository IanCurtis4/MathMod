package com.mathmod.drawing;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** The colours of chalk: white, and one for each of the 8 quantities, in the colour of its prepared witness. */
public enum ChalkColor {
    WHITE(0xFFFFFF),
    ENERGY(0xFFCA43),
    INERTIA(0xA9B9D6),
    SPACE(0xAF7AFF),
    DURATION(0xD49C5A),
    INFORMATION(0x4AA3FF),
    PRECISION(0x64F4EE),
    STABILITY(0x89D567),
    VITALITY(0xF14656);

    /** Every colour that stands for a quantity. */
    public static final List<ChalkColor> DYED = Arrays.stream(values()).filter(color -> color != WHITE).toList();

    private final int rgb;

    ChalkColor(int rgb) {
        this.rgb = rgb;
    }

    /** What the texture of a stroke is tinted with. */
    public int rgb() {
        return rgb;
    }

    /** The quantity that a dyed colour stands for, by id. White stands for none, and its id is only a name. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Optional<ChalkColor> fromId(String id) {
        return Arrays.stream(values()).filter(color -> color.id().equals(id)).findFirst();
    }
}
