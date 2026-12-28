package com.mathmod.ritual;

import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Phrase;
import com.mathmod.structure.Cell;
import com.mathmod.structure.Symmetry;
import com.mathmod.tables.RitualSwitch;

import java.util.HashSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/** The rituals that a chalk circle around a Rune Anchor can start. What the circle says tells which one it is. */
public enum Ritual {
    /** A circle of lasting states, kept in a wide area. */
    CORRESPONDENCE(Symmetry.QUARTER_TURNS, 4),
    /** The same altar with a square about matter, which is the center of a network. {@link NetworkCenter} knows its drawing. */
    NETWORK(Symmetry.QUARTER_TURNS, 4),
    /** A line that carries whoever touches it, over long ways between three Anchors. */
    TRIANGULATION(Symmetry.HALF_TURN, 2),
    /** A circle of pushes that waves measure, made stronger by note blocks in tune. */
    CHOIR(Symmetry.QUARTER_TURNS, 4),
    /** A line with two hours, which the shadow of a Gnomon makes as long as the horizon is far. */
    GNOMON(Symmetry.NONE, 1),
    /** A line that takes the sun to an hour, beside the same Gnomon. */
    SUN(Symmetry.NONE, 1),
    /** A figure without symbols: the slice of a solid, which a blade turns as large as a mould says. */
    LATHE(Symmetry.NONE, 1);

    private final Symmetry turns;
    private final int count;

    /**
     * @param turns what brings one of the blocks that answer for the ritual to the next
     * @param count how many of them there are
     */
    Ritual(Symmetry turns, int count) {
        this.turns = turns;
        this.count = count;
    }

    /** Empty for a circle that only acts once, whatever stands around it. */
    public static Optional<Ritual> of(CircleReading circle) {
        return circle.slice().isPresent() ? Optional.of(LATHE)
                : KeptCircle.of(circle).isPresent() ? Optional.of(CORRESPONDENCE)
                : SightLine.of(circle).isPresent() ? Optional.of(TRIANGULATION)
                : SunLine.of(circle).isPresent() ? Optional.of(GNOMON)
                : SunHour.of(circle).isPresent() ? Optional.of(SUN)
                : circle.found() && circle.phrases().stream().allMatch(Phrase::waves) ? Optional.of(CHOIR) : Optional.empty();
    }

    /** What a file may turn off. */
    public RitualSwitch switched() {
        return RitualSwitch.valueOf(name());
    }

    /** The translation key of its name. */
    public String titleKey() {
        return key() + "title";
    }

    /** The structure that the ritual needs around its Anchor. */
    public String rule() {
        return "mathmod:" + (this == SUN ? GNOMON : this).id();
    }

    /** What an Anchor says when something of the ritual is missing. */
    public String incomplete() {
        return key() + "incomplete";
    }

    /** How its messages start. */
    String key() {
        return "ritual.mathmod." + id() + ".";
    }

    /** The sets of cells that turn into each other, and are as many as the ritual asks for. */
    Set<Set<Cell>> groups(Set<Cell> cells) {
        Set<Set<Cell>> groups = new HashSet<>();
        for (Cell cell : cells) {
            Set<Cell> images = turns.images(cell);
            if (images.size() == count && cells.containsAll(images)) {
                groups.add(Set.copyOf(images));
            }
        }
        return groups;
    }

    private String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
