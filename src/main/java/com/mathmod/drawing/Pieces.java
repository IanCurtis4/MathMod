package com.mathmod.drawing;

import com.mathmod.drawing.CircleReading.Frame;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Kind;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * What a function of the chalk window is made of, each piece by its id: a symbol, what a figure does, the figure around the
 * others, a circle, and the ways to put them together. The window learns them one by one.
 */
public final class Pieces {
    public static final String SIGN = "sign/";
    public static final String VERB = "verb/";
    public static final String FRAME = "frame/";
    public static final String PROPERTY = "property/";
    /** Two figures around one Anchor. */
    public static final String JOIN = "join";
    /** The outer circle, and the inner one. */
    public static final String CIRCLE = "circle";
    public static final String RING = "ring";
    /** A measure on the corner of another figure. */
    public static final String INNER = "inner";
    /** The parts of a turn, all of them at once. */
    public static final String TURN = "turn";

    private Pieces() {
    }

    public static String of(Sign sign) {
        return sign.group() == Sign.Group.TURN ? TURN : SIGN + sign.id();
    }

    public static String of(Kind kind) {
        return VERB + kind.name().toLowerCase(Locale.ROOT);
    }

    public static String of(Shape shape) {
        return FRAME + shape.id();
    }

    /** Those of a function. A point of the place and a Cipher are none: whoever has one knows what it is, and no hand draws them. */
    public static Set<String> of(ChalkFunction function) {
        Set<String> pieces = new LinkedHashSet<>();
        for (Phrase phrase : function.phrases()) {
            pieces.add(of(phrase.kind()));
            answers(phrase, pieces);
        }
        for (Frame frame : function.frames()) {
            pieces.add(of(new Shape(frame.corners(), frame.step())));
        }
        if (function.phrases().size() > 1) {
            pieces.add(JOIN);
        }
        if (function.until() > 0.0D) {
            pieces.add(CIRCLE);
        }
        if (function.from() > 0.0D) {
            pieces.add(RING);
        }
        if (function.notice().isPresent()) {
            pieces.add(of(Sign.NOTE));
        }
        if (!function.luck().sure()) {
            pieces.add(of(Sign.LUCK));
        }
        return pieces;
    }

    private static void answers(Phrase phrase, Set<String> pieces) {
        for (Answer answer : phrase.answers()) {
            switch (answer) {
                case Answer.Usual usual -> {
                }
                case Answer.Symbol symbol when symbol.sign() == Sign.TOWARD || symbol.sign() == Sign.CIPHER -> {
                }
                case Answer.Symbol symbol when symbol.sign() == Sign.PROPERTY -> pieces.add(PROPERTY + symbol.matter());
                case Answer.Symbol symbol -> pieces.add(of(symbol.sign()));
                case Answer.Inner inner -> {
                    pieces.add(INNER);
                    answers(inner.phrase(), pieces);
                }
                case Answer.Gathered gathered -> {
                    pieces.add(of(phrase.answer(phrase.kind().questions().getLast()) == answer && phrase.kind() == Kind.CARRY ? Sign.TIME : Sign.WAVE));
                    pieces.add(TURN);
                }
                case Answer.Along along -> {
                    pieces.add(of(Sign.CHORD));
                    if (along.chord().refined()) {
                        pieces.add(of(Sign.REFINE));
                    }
                }
                case Answer.Summed summed -> {
                    if (phrase.climb().isPresent()) {
                        pieces.add(of(Sign.CHORD));
                        pieces.add(of(Sign.REFINE));
                    } else {
                        pieces.add(of(Sign.SUM));
                    }
                    pieces.add(of(summed.read().what()));
                }
            }
        }
        if (phrase.becomes() != null) {
            pieces.add(of(phrase.becomes()));
        }
    }

    /** These and what the window puts in with them, or else a figure could be known that nobody may start. */
    public static Set<String> withStarts(Set<String> known) {
        Set<String> all = new LinkedHashSet<>(known);
        known.forEach(piece -> all.addAll(starts(piece)));
        return all;
    }

    private static List<String> starts(String piece) {
        if (piece.startsWith(PROPERTY)) {
            return List.of(of(Sign.CREATURES));
        }
        return switch (piece) {
            case "verb/push" -> List.of(of(Sign.SELF), of(Sign.UP));
            case "verb/keep" -> List.of(of(Sign.SELF), of(Sign.SWIFTNESS));
            case "verb/carry" -> List.of(of(Sign.SELF), of(Sign.GAZE));
            case "verb/measure" -> List.of(of(Sign.CREATURES), of(Sign.COUNT), of(Sign.SIGNAL));
            case INNER -> List.of(of(Sign.CREATURES), of(Sign.COUNT));
            case "sign/step" -> List.of(of(new Shape(6, 1)));
            case "sign/chord" -> List.of(CIRCLE);
            case "sign/sealed" -> List.of(of(Sign.BLOCK));
            case "sign/withering", "sign/soul_bind" -> List.of(of(Sign.CREATURES));
            case "sign/sun" -> List.of(TURN);
            case "sign/flag" -> List.of(of(Sign.PLACE));
            case "sign/note" -> List.of(of(Sign.COUNT));
            default -> List.of();
        };
    }
}
