package com.mathmod.ritual;

import com.mathmod.drawing.CircleReading;
import com.mathmod.structure.Symmetry;

import java.util.Locale;
import java.util.Optional;

/** The rituals that a chalk circle around a Rune Anchor can start. What the circle says tells which one it is. */
public enum Ritual {
    /** A circle of lasting states, kept in a wide area. */
    CORRESPONDENCE(Symmetry.QUARTER_TURNS, 4),
    /** A line that carries whoever touches it, over long ways between three Anchors. */
    TRIANGULATION(Symmetry.HALF_TURN, 2);

    private final Symmetry turns;
    private final int pedestals;

    /** @param turns what brings one pedestal to the next */
    Ritual(Symmetry turns, int pedestals) {
        this.turns = turns;
        this.pedestals = pedestals;
    }

    /** Empty for a circle that only acts once, whatever stands around it. */
    static Optional<Ritual> of(CircleReading circle) {
        return KeptCircle.of(circle).isPresent() ? Optional.of(CORRESPONDENCE)
                : SightLine.of(circle).isPresent() ? Optional.of(TRIANGULATION) : Optional.empty();
    }

    /** The structure that the ritual needs around its Anchor. */
    public String rule() {
        return "mathmod:" + id();
    }

    /** How its messages start. */
    String key() {
        return "ritual.mathmod." + id() + ".";
    }

    Symmetry turns() {
        return turns;
    }

    int pedestals() {
        return pedestals;
    }

    private String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
