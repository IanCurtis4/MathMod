package com.mathmod.great;

import com.mathmod.block.AnchorDrawing;
import com.mathmod.figure.AnchorFigure;
import com.mathmod.great.GreatReading.Corner;
import com.mathmod.great.GreatReading.Trouble;
import com.mathmod.library.Gives;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.scene.PieceLinks;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.IntStream;

/** Says in words what a great figure does, and what its corners give or lack. */
public final class GreatWords {
    public static final String KEY = "great.mathmod.";
    private static final String GIVES = "screen.mathmod.library.gives.";

    private GreatWords() {
    }

    public static String titleKey(GreatReading reading) {
        return KEY + reading.verb().map(verb -> id(verb)).orElse("title");
    }

    /** The name of what it does in a formula. */
    public static String kind(GreatVerb verb) {
        return "great." + id(verb);
    }

    /** One line for the figure, one for its sides, one for each corner, and what is still wrong. */
    public static List<Component> describe(GreatFigure figure, GreatReading reading) {
        List<Component> lines = new ArrayList<>();
        lines.add(words("figure", AnchorDrawing.name(figure.shape()), ProgramMessageComponents.number(Math.round(figure.radius() * 100.0D) / 100.0D)));
        int chalk = IntStream.range(0, figure.corners()).filter(side -> !figure.traced().contains(side)).map(side -> figure.side(side).chalk()).sum();
        lines.add(figure.closed() ? words("sides_done") : words("sides", figure.traced().size(), figure.corners(), chalk));
        if (reading.verb().isPresent()) {
            reading.corners().forEach(corner -> lines.add(PieceLinks.figure(0, words("corner",
                    PieceLinks.piece(corner.question(), asks(corner)), AnchorFigure.place(figure.corner(corner.index())), answer(corner)))));
        }
        lines.add(ProgramMessageComponents.executionResult(touch(reading, figure)));
        return lines;
    }

    /** What stands on a corner, against what it asks for. */
    public static Component answer(Corner corner) {
        if (corner.question() == null) {
            return corner.given().map(GreatWords::gives).orElseGet(() -> words("nobody"));
        }
        Component takes = gives(corner.question().takes());
        return corner.given().isEmpty() ? words(corner.question().starts() ? "lacks" : "usual", takes)
                : corner.right() ? takes : words("wrong", takes, gives(corner.given().get()));
    }

    public static Component asks(Corner corner) {
        return corner.question() == null ? words("asks.nothing") : words("asks." + id(corner.question()));
    }

    /** What the Anchor in the middle answers to whoever touches it. */
    public static ProgramExecutionResult touch(GreatReading reading, GreatFigure figure) {
        Optional<Trouble> trouble = Optional.ofNullable(reading.trouble());
        return ProgramExecutionResult.failure(KEY + "trouble." + trouble.map(Trouble::problem).map(GreatWords::id).orElse("no_profile"),
                trouble.map(found -> switch (found.problem()) {
                    case OPEN -> new Object[]{figure.corners() - figure.traced().size()};
                    case NO_VERB -> new Object[0];
                    case NESTED -> new Object[]{asks(found.corner())};
                    case WRONG_CORNER -> new Object[]{asks(found.corner()), gives(found.corner().question().takes()), gives(found.corner().given().orElseThrow())};
                    case NO_START -> new Object[]{asks(found.corner()), gives(found.corner().question().takes())};
                }).orElseGet(() -> new Object[0]));
    }

    private static Component gives(Gives gives) {
        return Component.translatable(GIVES + id(gives));
    }

    private static Component words(String key, Object... arguments) {
        return Component.translatable(KEY + key, arguments);
    }

    public static String id(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }
}
