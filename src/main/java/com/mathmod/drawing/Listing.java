package com.mathmod.drawing;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.BiPredicate;

/**
 * A line of beads that runs from the symbol of what is listed to the Anchor. Each bead is one thing with a value from 0 to 8.
 * What stands along the line changes the beads, in the order in which they meet it, and what arrives is one value. The list is
 * finite and nothing on the line goes back, so it always ends.
 *
 * @param source what is on the list. Its dots are the stacks that make 8
 * @param stages in the order in which the beads meet them
 * @param otherwise what it says when there is nothing to make a value of: a number, or 0 for no answer at all. Empty without the
 *                  symbol for it, and then such a list says the usual number
 */
public record Listing(Mark source, List<Stage> stages, Errand.Result result, OptionalInt otherwise) {
    /** The most beads on one line. */
    public static final int MOST_BEADS = 64;
    /** The most that can stand along one line. With as many beads as fit, that is 512 steps. */
    public static final int MOST_STAGES = 8;

    /** What takes two values and gives one. Both are from 0 to 8, and so is what comes out. */
    public enum Function {
        GREATEST(Sign.GREATEST, 0), LEAST(Sign.LEAST, Judgement.YES), SUM(Sign.SUM, 0),
        /** How much the second one lacks to be the first. */
        MISSING(Sign.MISSING, Judgement.YES);

        private final Sign sign;
        private final int start;

        Function(Sign sign, int start) {
            this.sign = sign;
            this.start = start;
        }

        public Sign sign() {
            return sign;
        }

        /** Where rolling up starts when the coil has no dots. */
        public int start() {
            return start;
        }

        public int of(int first, int second) {
            return switch (this) {
                case GREATEST -> Math.max(first, second);
                case LEAST -> Math.min(first, second);
                case SUM -> Math.min(Judgement.YES, first + second);
                case MISSING -> Math.max(0, first - second);
            };
        }

        public static Optional<Function> of(Sign sign) {
            for (Function function : values()) {
                if (function.sign == sign) {
                    return Optional.of(function);
                }
            }
            return Optional.empty();
        }
    }

    /** What stands on the line. */
    public sealed interface Stage {
        /** Lets some beads through: those of an item, or those with at least so many dots. */
        record Sieve(Mark keeps) implements Stage {
        }

        /**
         * A function with one answer drawn and one left open. Each bead fills the gap.
         *
         * @param gapFirst true when the gap is the first of its two questions
         */
        record Each(Function function, int held, boolean gapFirst) implements Stage {
            int of(int bead) {
                return gapFirst ? function.of(bead, held) : function.of(held, bead);
            }
        }

        /** A Cipher that counts, whose open number each bead fills. @param copy the text of the whole Cipher */
        record Through(String copy) implements Stage {
        }

        /**
         * A Cipher that acts on each creature that comes this far. It is the last one on the line, and the list is then worth how
         * many it changed.
         */
        record Act(String copy) implements Stage {
        }

        /** From here on each creature is worth what a property of it is. @param property the id of it */
        record Reads(String property) implements Stage {
        }

        /** The same with a coil in place of the number: it holds what came out for the bead before. */
        record RollUp(Function function, int start, boolean gapFirst) implements Stage {
            int of(int rolled, int bead) {
                return gapFirst ? function.of(bead, rolled) : function.of(rolled, bead);
            }
        }

        /** The line is cut: only the first bead passes. */
        record First() implements Stage {
        }

        /** The line is cut from one side: the first bead falls off there. */
        record Rest() implements Stage {
        }
    }

    /** @param thing what the bead stands for, which only a sieve asks about */
    public record Bead(Object thing, int value) {
    }

    /**
     * What happened on one beat.
     *
     * @param beads the values on the line at its start and after each stage
     * @param value 0 when it says nothing
     * @param steps how many times something was done to a bead
     * @param nothing true when there is no answer, which is not the same as 0
     */
    public record Run(List<List<Integer>> beads, int value, int steps, boolean nothing) {
    }

    public Listing {
        stages = List.copyOf(stages);
    }

    /** One that always has a number to say. */
    public Listing(Mark source, List<Stage> stages, Errand.Result result) {
        this(source, stages, result, OptionalInt.empty());
    }

    /** True for a stage after which there is one value and no list. */
    static boolean ends(Stage stage) {
        return stage instanceof Stage.First || stage instanceof Stage.RollUp;
    }

    /** What the Cipher of a place makes of a value. */
    @FunctionalInterface
    public interface Through {
        int of(String copy, int value);
    }

    /** How much of a property a thing has, from 0 to 8. */
    @FunctionalInterface
    public interface Reader {
        int of(String property, Object thing);
    }

    /** One without Ciphers. */
    public Run run(List<Bead> listed, BiPredicate<Mark, Object> is) {
        return run(listed, is, (copy, value) -> value, (property, thing) -> 0);
    }

    /** @param is whether a thing is what the symbol of a sieve names */
    public Run run(List<Bead> listed, BiPredicate<Mark, Object> is, Through through, Reader reader) {
        List<Bead> beads = listed.stream().limit(MOST_BEADS).toList();
        List<List<Integer>> after = new ArrayList<>(List.of(values(beads)));
        int steps = 0;
        for (Stage stage : stages) {
            steps += beads.size();
            // One value of no beads is no value, and nothing after it can make one.
            beads = beads.isEmpty() && otherwise.isPresent() ? beads : next(stage, beads, is, through, reader);
            after.add(values(beads));
        }
        return new Run(List.copyOf(after), beads.isEmpty() ? otherwise.orElse(0) : beads.getFirst().value(), steps, beads.isEmpty() && otherwise.orElse(1) == 0);
    }

    /** What comes to the end of the line, whatever stands there. */
    public List<Bead> arriving(List<Bead> listed, BiPredicate<Mark, Object> is, Through through, Reader reader) {
        List<Bead> beads = listed.stream().limit(MOST_BEADS).toList();
        for (Stage stage : stages) {
            beads = next(stage, beads, is, through, reader);
        }
        return beads;
    }

    /** The Cipher that acts on each one, for a list that does something. */
    public Optional<String> act() {
        return stages.isEmpty() || !(stages.getLast() instanceof Stage.Act act) ? Optional.empty() : Optional.of(act.copy());
    }

    private static List<Bead> next(Stage stage, List<Bead> beads, BiPredicate<Mark, Object> is, Through through, Reader reader) {
        return switch (stage) {
            case Stage.Sieve sieve -> beads.stream().filter(bead -> sieve.keeps().sign() == Sign.AMOUNT
                    ? bead.value() >= sieve.keeps().dots() : is.test(sieve.keeps(), bead.thing())).toList();
            case Stage.Each each -> beads.stream().map(bead -> new Bead(bead.thing(), each.of(bead.value()))).toList();
            case Stage.Through each -> beads.stream().map(bead -> new Bead(bead.thing(), Math.clamp(through.of(each.copy(), bead.value()), 0, Judgement.YES))).toList();
            case Stage.Reads reads -> beads.stream().map(bead -> new Bead(bead.thing(), Math.clamp(reader.of(reads.property(), bead.thing()), 0, Judgement.YES))).toList();
            case Stage.Act ignored -> beads;
            case Stage.RollUp up -> {
                int rolled = up.start();
                for (Bead bead : beads) {
                    rolled = up.of(rolled, bead.value());
                }
                yield List.of(new Bead(null, rolled));
            }
            // The first of an empty list is the usual value, and never an error.
            case Stage.First ignored -> beads.isEmpty() ? List.of(new Bead(null, 0)) : beads.subList(0, 1);
            case Stage.Rest ignored -> beads.isEmpty() ? beads : beads.subList(1, beads.size());
        };
    }

    private static List<Integer> values(List<Bead> beads) {
        return beads.stream().map(Bead::value).toList();
    }

    /** What can be listed: items, those who signed a Roll, and creatures. */
    static boolean lists(Sign sign) {
        return sign == Sign.MATTER || sign == Sign.ANYTHING || sign == Sign.ROLL || sign == Sign.CREATURES || sign == Sign.FOES;
    }

    /** True when the beads are items and not living things. */
    public boolean ofItems() {
        return source.sign().group() == Sign.Group.MATTER;
    }

    /** True for the middle of a circle that rolls along a list, where a Cipher can stand. */
    public static boolean rollsAt(ChalkDrawing drawing, Spot spot) {
        return !spot.same(Spot.CENTER) && ListingReader.rolls(drawing, spot);
    }

    /** What a drawing lists, even before the rest of it can be read. */
    public static Optional<Mark> source(ChalkDrawing drawing) {
        return drawing.marks().stream().filter(mark -> lists(mark.sign()) && startsAt(drawing, mark.spot())).findFirst();
    }

    /** True for a spot where the symbol of a list would stand, which asks for its stacks. */
    public static boolean startsAt(ChalkDrawing drawing, Spot spot) {
        return ListingReader.becomes(drawing) && DrawnFigures.lines(drawing).stream().anyMatch(line ->
                line.from().same(spot) && line.to().same(Spot.CENTER) || line.to().same(spot) && line.from().same(Spot.CENTER));
    }
}
