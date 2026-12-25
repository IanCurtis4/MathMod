package com.mathmod.scene;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Ties words to the corners that say them. The tie is the insertion of the style, which draws nothing, so a line can go to
 * the chat too. A line has the number of its figure, and a part of it has the question of its corner.
 */
public final class PieceLinks {
    /** For the outer circle, which is no corner. */
    public static final String REACH = "reach";
    /** For the symbol on the Anchor. */
    public static final String MIDDLE = "middle";
    private static final String FIGURE = "figure:";
    private static final String PIECE = "piece:";
    private static final String SIGNATURE = "signature:";

    private PieceLinks() {
    }

    public static Component figure(int index, Component line) {
        return tied(FIGURE + index, line);
    }

    public static Component piece(Enum<?> question, Component part) {
        return piece(question.name().toLowerCase(Locale.ROOT), part);
    }

    public static Component piece(String name, Component part) {
        return tied(PIECE + name, part);
    }

    private static MutableComponent tied(String tie, Component component) {
        return component.copy().withStyle(style -> style.withInsertion(tie));
    }

    /** A line that takes a signature off a Roll, for the one who owns it. */
    public static Component signature(UUID person, Component line) {
        return tied(SIGNATURE + person, line);
    }

    public static Optional<UUID> signature(Component line) {
        return after(SIGNATURE, line.getStyle().getInsertion()).map(UUID::fromString);
    }

    /** The figure that a line is about, or -1. */
    public static int figure(Component line) {
        return after(FIGURE, line.getStyle().getInsertion()).map(Integer::parseInt).orElse(-1);
    }

    /** The part of the drawing that a style is tied to. */
    public static Optional<String> piece(String insertion) {
        return after(PIECE, insertion);
    }

    private static Optional<String> after(String start, String insertion) {
        return insertion != null && insertion.startsWith(start) ? Optional.of(insertion.substring(start.length())) : Optional.empty();
    }
}
