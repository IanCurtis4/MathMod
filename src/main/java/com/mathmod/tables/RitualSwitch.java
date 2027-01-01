package com.mathmod.tables;

import com.google.gson.JsonElement;
import com.mathmod.program.ProgramExecutionResult;
import net.minecraft.network.chat.Component;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * The rituals that {@code data/mathmod/mathmod/rituals/<name>.json} can turn off, the small ones and the great ones. What is lit
 * then stays as it is, takes nothing and does nothing, until its ritual is back.
 */
public enum RitualSwitch {
    CORRESPONDENCE, NETWORK, TRIANGULATION, CHOIR, GNOMON, SUN, LATHE,
    /** Blocks that a line or a triangle takes to a chest. */
    BLOCK_HAUL,
    /** Blocks that a hexagon turns into others by a recipe. */
    BLOCK_TURN,
    /** Two pieces in the air that are just alike. */
    DOORWAY,
    /** A cube with a world in it. One that was made stays, but nobody goes in. */
    WORLD,
    /** One that slows whatever is in it. */
    SHOAL,
    /** A piece in the air that takes a structure somewhere. */
    STRUCTURE,
    /** The magics on the nodes of a piece in the air. */
    SOLID_CHOIR,
    /** Strokes that turn back what reaches them. */
    REBOUND,
    /** Blocks that go up by the form of a plan. */
    PLOTTER,
    /** Pieces that carry a chalk, and what somebody keeps of them in the pocket. */
    TRACER,
    /** Wheels on wheels, for a line that a hand drew. */
    CONTOUR,
    WARD(true), NEXUS(true), DRILL(true), DESCENT(true),
    /** The crucible. What is in it stays there. */
    MELTING(true),
    /** A Cipher that acts on everybody inside of a great figure. */
    SPREAD(true),
    /** One that has something in it opens all the same, so nobody loses what is theirs. */
    CHAMBER(true);

    public static final String FOLDER = "mathmod/rituals";
    private static final Set<String> FIELDS = Set.of("schema_version", "enabled");
    private static volatile Set<RitualSwitch> off = Set.of();

    private final boolean great;

    RitualSwitch() {
        this(false);
    }

    RitualSwitch(boolean great) {
        this.great = great;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Optional<RitualSwitch> of(String id) {
        return Arrays.stream(values()).filter(ritual -> ritual.id().equals(id)).findFirst();
    }

    public boolean on() {
        return !off.contains(this);
    }

    public String titleKey() {
        return great ? "great.mathmod." + id() : "ritual.mathmod." + id() + ".title";
    }

    private Component title() {
        return Component.translatable(titleKey());
    }

    /** What an Anchor says to whoever wants to start it. */
    public ProgramExecutionResult refusal() {
        return ProgramExecutionResult.failure("ritual_table.mathmod.off", title());
    }

    /** What it says to whoever only looks. */
    public Component line() {
        return Component.translatable("ritual_table.mathmod.off.here", title());
    }

    /** @return true when the file leaves the ritual on */
    public static boolean parse(JsonElement element) {
        Boolean enabled = Fields.file(element, FIELDS).yesOrNo("enabled");
        return enabled == null || enabled;
    }

    /** Those that are turned off now. */
    public static List<RitualSwitch> off() {
        return Arrays.stream(values()).filter(ritual -> !ritual.on()).toList();
    }

    /** All others are on. */
    public static void turnOff(Collection<RitualSwitch> next) {
        off = Set.copyOf(next);
    }
}
