package com.mathmod.drawing;

import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.CipherText;
import com.mathmod.drawing.CircleReading.Frame;
import com.mathmod.drawing.CircleReading.Notice;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.tables.PropertyTable;
import java.util.function.BiFunction;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * What a circle says, without any place on the floor: the window of the chalk builds one from choices, and it becomes a
 * drawing. {@link CircleReading} is the only judge of what is allowed. A function is offered when the reader gets the same
 * one back from its drawing.
 *
 * @param phrases what it does, each without a place or a colour
 * @param until   the radius of the outer circle, or 0
 * @param from    the radius of the inner circle, or 0
 * @param call    the copy of the Cipher in the middle, which acts too, or nothing
 * @param luck    how often each of its own phrases acts
 */
public record ChalkFunction(List<Phrase> phrases, List<Frame> frames, double until, double from, Optional<Notice> notice, String call, Luck luck) {
    /** The dots that a new symbol starts with, which is what an empty corner means. */
    public static final int USUAL_DOTS = 4;
    private static final Frame USUAL_FRAME = new Frame(6, 1);
    /** The outer circle of a drawing that needs one for its chord. */
    private static final double USUAL_CHORD_CIRCLE = 5.0D;
    /** How far from the Anchor the line of a sum starts and ends, the best first. It goes from one quarter to the next one. */
    private static final int[] SUM_ENDS = {6, 7, 8, 5, 4};
    /** Symbols that are nearer than this seem to touch. */
    private static final double SUM_CLEAR = 2.0D;
    private static final Answer USUAL = new Answer.Usual();
    /** What a square seals when nobody says more. */
    private static final String USUAL_BLOCK = "minecraft:chest";
    /** A push of whoever starts it, upwards. */
    public static final ChalkFunction FIRST = new ChalkFunction(List.of(phrase(Kind.PUSH, Sign.SELF)), List.of(), 0.0D, 0.0D, Optional.empty());

    /** A place of the function that asks for something. */
    public enum Ask {
        /** The question of a corner. */
        CORNER,
        /** What a phrase does. */
        VERB,
        UNTIL, FROM,
        /** The figure around the others, which turns the directions. */
        FRAME,
        /** Where the turns around a symbol start and end. */
        START, END,
        /** What a measure turns into. */
        BECOMES,
        /** What the next Anchors are told. */
        NOTICE,
        /** One more phrase. */
        MORE,
        /** The Cipher in the middle. */
        CALL,
        /** How often all of it acts. */
        CHANCE,
        /** Which of two figures that follow each other acts. */
        CHOICE
    }

    /** The parts of a chance that the window offers, out of the second number. */
    private static final int[][] CHANCES = {{1, 2}, {1, 3}, {2, 3}, {1, 4}, {3, 4}, {1, 8}, {3, 8}, {5, 8}, {7, 8}};
    private static final int[][] WEIGHTS = {{1, 1}, {2, 1}, {1, 2}, {3, 1}, {1, 3}, {5, 3}, {3, 5}, {7, 1}, {1, 7}};

    /**
     * @param phrase   the number of the phrase that it belongs to
     * @param inner    true inside of the measure that says how much
     * @param question what a corner asks, or {@code null}
     */
    public record Slot(Ask ask, int phrase, boolean inner, Question question) {
        private static Slot of(Ask ask, int phrase) {
            return new Slot(ask, phrase, false, null);
        }
    }

    /**
     * Something that fits a slot.
     *
     * @param sign   its symbol, or {@code null}
     * @param amount a number that says it, as the blocks of a circle, or 0
     * @param frame  the figure around the others, or {@code null}
     * @param kind   what a phrase does, or {@code null}
     * @param chosen true for what the slot has now
     * @param matter what the symbol names, as a value of the place, or nothing
     * @param then   the function with this in the slot
     */
    public record Choice(Sign sign, int amount, Frame frame, Kind kind, boolean chosen, String matter, ChalkFunction then) {
        private Choice(Sign sign, int amount, Frame frame, Kind kind, boolean chosen, ChalkFunction then) {
            this(sign, amount, frame, kind, chosen, "", then);
        }

        private Choice measured() {
            return new Choice(sign, amount, frame, kind, chosen, matter, then.measured());
        }

        /** True for the choice that leaves the slot empty. */
        public boolean none() {
            return sign == null && amount == 0 && frame == null && kind == null;
        }
    }

    /** Without a Cipher in the middle. */
    public ChalkFunction(List<Phrase> phrases, List<Frame> frames, double until, double from, Optional<Notice> notice) {
        this(phrases, frames, until, from, notice, "");
    }

    /** All of it always acts. */
    public ChalkFunction(List<Phrase> phrases, List<Frame> frames, double until, double from, Optional<Notice> notice, String call) {
        this(phrases, frames, until, from, notice, call, Luck.NONE);
    }

    public ChalkFunction {
        phrases = List.copyOf(phrases);
        frames = List.copyOf(frames);
        luck = luck.among(phrases.size());
    }

    /** The function that a drawing says, if it is one about creatures and can be read. */
    public static Optional<ChalkFunction> of(ChalkDrawing drawing) {
        if (NetworkReading.of(drawing).speaks()) {
            return Optional.empty();
        }
        return of(CircleReading.of(drawing), ChalkFunction::placeless);
    }

    private static Optional<ChalkFunction> of(CircleReading reading, UnaryOperator<Phrase> said) {
        if (!reading.found() || reading.bends()) {
            // A function only has sizes, and a curve is more than that.
            return Optional.empty();
        }
        List<Phrase> phrases = reading.phrases().stream().map(said).toList();
        // What the one in the middle says belongs to it.
        return Optional.of(reading.call().map(call -> new ChalkFunction(phrases.subList(0, call.own()), call.frames(), call.until(), call.from(), reading.notice(), call.cipher(), call.luck()))
                .orElseGet(() -> new ChalkFunction(phrases, reading.frames(), reading.until(), reading.from(), reading.notice(), "", reading.luck())));
    }

    /** The function of a circle, with the colours of its chalk, which say what else can pay for it. Empty for one that cannot be read. */
    public static Optional<ChalkFunction> dyed(CircleReading reading) {
        return of(reading, ChalkFunction::dyedPlaceless);
    }

    private static Phrase dyedPlaceless(Phrase phrase) {
        return new Phrase(phrase.kind(), Spot.CENTER, phrase.answers().stream()
                .map(answer -> answer instanceof Answer.Inner inner ? new Answer.Inner(dyedPlaceless(inner.phrase())) : answer).toList(), phrase.becomes(), phrase.color());
    }

    /** The same one in white chalk. */
    public ChalkFunction plain() {
        return new ChalkFunction(phrases.stream().map(ChalkFunction::placeless).toList(), frames, until, from, notice, call, luck);
    }

    /**
     * The same one with a state of the mod in the place of each property. A saved one is checked like this, because the file of a
     * property may be gone or say something else by now, and nobody loses a Cipher for that.
     */
    public ChalkFunction withoutFiles() {
        return new ChalkFunction(phrases.stream().map(phrase -> phrase.kind() != Kind.KEEP || phrase.state() != Sign.PROPERTY ? phrase : new Phrase(phrase.kind(), phrase.center(),
                phrase.answers().stream().map(answer -> answer instanceof Answer.Symbol symbol && symbol.sign() == Sign.PROPERTY ? new Answer.Symbol(Sign.SWIFTNESS, 0) : answer).toList(),
                phrase.becomes(), phrase.color(), phrase.byHand())).toList(), frames, until, from, notice, call, luck);
    }

    private static Phrase placeless(Phrase phrase) {
        return new Phrase(phrase.kind(), Spot.CENTER, phrase.answers().stream()
                .map(answer -> answer instanceof Answer.Inner inner ? new Answer.Inner(placeless(inner.phrase())) : answer).toList(), phrase.becomes());
    }

    /** Its drawing on an empty floor. */
    public ChalkDrawing drawing() {
        return FunctionLayout.of(this);
    }

    /** Its drawing on a floor that has something already. What still says the same stays where it is. */
    public ChalkDrawing over(ChalkDrawing floor) {
        return FunctionLayout.over(this, floor).filter(this::isSaidBy).orElseGet(this::drawing);
    }

    /** True when the reader gets this same function from the drawing. */
    public boolean isSaidBy(ChalkDrawing drawing) {
        return of(drawing).filter(said -> said.unmeasured().equals(unmeasured())).isPresent();
    }

    /** Without what a shape says, which is only known where it is drawn. */
    private ChalkFunction unmeasured() {
        return shaped((said, symbol) -> new Answer.Symbol(symbol.sign(), 0));
    }

    /** With what its shape says when ruler and compass draw it. A figure of the hand has corners of its own, and this one is even. */
    public ChalkFunction measured() {
        if (unmeasured() == this) {
            return this;
        }
        List<Phrase> even = of(drawing()).map(ChalkFunction::phrases).filter(said -> said.size() == phrases.size()).orElse(phrases);
        return shaped((slot, symbol) -> even.get(slot.phrase()).kind() == phrases.get(slot.phrase()).kind()
                && even.get(slot.phrase()).answer(slot.question()) instanceof Answer.Symbol said && said.sign() == symbol.sign() ? said : symbol);
    }

    private ChalkFunction shaped(BiFunction<Slot, Answer.Symbol, Answer> change) {
        ChalkFunction next = this;
        for (int i = 0; i < phrases.size(); i++) {
            for (Question question : phrases.get(i).kind().questions()) {
                Slot slot = new Slot(Ask.CORNER, i, false, question);
                if (phrases.get(i).answer(question) instanceof Answer.Symbol symbol && symbol.sign().ofShape()) {
                    next = next.with(slot, change.apply(slot, symbol));
                }
            }
        }
        return next;
    }

    /** True when it can be written with chalk. */
    public boolean fits() {
        return !phrases.isEmpty() && isSaidBy(drawing());
    }

    /** The corners that nobody answered. They are the arguments of the function, and until then the usual answer counts. */
    public List<Slot> gaps() {
        return slots().stream().filter(slot -> slot.ask() == Ask.CORNER && answer(slot) instanceof Answer.Usual).toList();
    }

    /** The names of the points that it goes to. */
    public List<String> points() {
        return phrases.stream().filter(phrase -> phrase.kind() == Kind.PUSH && !phrase.toward().isEmpty()).map(Phrase::toward).distinct().toList();
    }

    /** Every place that asks for something, in the order in which the function is told. */
    public List<Slot> slots() {
        List<Slot> slots = new ArrayList<>();
        for (int i = 0; i < phrases.size(); i++) {
            Phrase phrase = phrases.get(i);
            if (i > 0) {
                slots.add(Slot.of(Ask.CHOICE, i));
            }
            slots.add(new Slot(Ask.CORNER, i, false, phrase.kind().questions().getFirst()));
            if (i == 0 && reaches()) {
                slots.add(Slot.of(Ask.UNTIL, i));
                if (until > 1.0D) {
                    slots.add(Slot.of(Ask.FROM, i));
                }
            }
            slots.add(Slot.of(Ask.VERB, i));
            corners(slots, i, phrase, false);
            if (phrase.becomes() != null) {
                slots.add(Slot.of(Ask.BECOMES, i));
            }
        }
        slots.add(Slot.of(Ask.CHANCE, 0));
        slots.add(Slot.of(Ask.NOTICE, 0));
        slots.add(Slot.of(Ask.MORE, phrases.size()));
        // Which blocks there are to seal is for whoever has them at hand.
        slots.removeIf(slot -> !(slot.question() == Question.WHO && phrase(slot).sealsBlocks()) && choices(slot).stream().allMatch(Choice::chosen));
        if (!call.isEmpty() || notice.isEmpty() && phrases.size() < CircleReading.MAX_PHRASES && phrases.stream().allMatch(phrase -> phrase.kind() == Kind.PUSH || phrase.kind() == Kind.KEEP && !phrase.sealsBlocks())) {
            // Which ones there are is for whoever knows Ciphers.
            slots.add(!slots.isEmpty() && slots.getLast().ask() == Ask.MORE ? slots.size() - 1 : slots.size(), Slot.of(Ask.CALL, phrases.size()));
        }
        return slots;
    }

    private void corners(List<Slot> slots, int index, Phrase phrase, boolean inner) {
        List<Question> questions = phrase.kind().questions();
        for (Question question : inner ? questions : questions.subList(1, questions.size())) {
            slots.add(new Slot(Ask.CORNER, index, inner, question));
            Answer answer = phrase.answer(question);
            if (question == Question.WHERE && turned(phrase)) {
                slots.add(Slot.of(Ask.FRAME, index));
            }
            if (answer instanceof Answer.Gathered) {
                slots.add(new Slot(Ask.START, index, inner, question));
                slots.add(new Slot(Ask.END, index, inner, question));
            }
            if (answer instanceof Answer.Inner measure) {
                corners(slots, index, measure.phrase(), true);
            }
        }
    }

    /** True for a push whose direction the figures around it turn. Up is the axis, so it stays. */
    private static boolean turned(Phrase phrase) {
        return phrase.kind() == Kind.PUSH && phrase.where() != Sign.UP;
    }

    /** True when a circle says something: it asks for others than the one who starts it. */
    private boolean reaches() {
        return until > 0.0D || phrases.stream().anyMatch(ChalkFunction::reaches);
    }

    private static boolean reaches(Phrase phrase) {
        // A chord stands on the outer circle.
        return phrase.chord().filter(chord -> chord.corners() == 0).isPresent() || phrase.carriesSealed() || phrase.kind() != Kind.CARRY && phrase.who() != Sign.SELF
                || phrase.answers().stream().anyMatch(answer -> answer instanceof Answer.Inner);
    }

    public Phrase phrase(Slot slot) {
        Phrase phrase = phrases.get(slot.phrase());
        return slot.inner() && phrase.answer(Question.HOW_MUCH) instanceof Answer.Inner inner ? inner.phrase() : phrase;
    }

    public Answer answer(Slot slot) {
        return phrase(slot).answer(slot.question());
    }

    /** What fits a slot, wherever the function is. */
    public List<Choice> choices(Slot slot) {
        return choices(slot, List.of());
    }

    /** What fits a slot, and nothing else. @param points the names of the points that the place knows */
    public List<Choice> choices(Slot slot, List<String> points) {
        return choices(slot, points, List.of());
    }

    /** @param ciphers the copies of the Ciphers that the player knows */
    public List<Choice> choices(Slot slot, List<String> points, List<Cipher> ciphers) {
        return choices(slot, points, ciphers, List.of(USUAL_BLOCK));
    }

    /** @param blocks the names of the blocks, or of groups of them, that the player may mean. One at least */
    public List<Choice> choices(Slot slot, List<String> points, List<Cipher> ciphers, List<String> blocks) {
        return (switch (slot.ask()) {
            case CORNER -> corner(slot, points, ciphers, blocks);
            case VERB -> verbs(slot.phrase());
            case UNTIL -> IntStream.rangeClosed(0, ChalkDrawing.UNITS).mapToObj(radius -> choice(radius, until,
                    new ChalkFunction(phrases, frames, radius, radius > from ? from : 0.0D, notice, call, luck))).toList();
            case FROM -> IntStream.range(0, (int) Math.ceil(until)).mapToObj(radius -> choice(radius, from,
                    new ChalkFunction(phrases, frames, until, radius, notice, call, luck))).toList();
            case FRAME -> frames(slot);
            case START, END -> turns(slot);
            case BECOMES -> List.of(Sign.SIGNAL, Sign.FLAG, Sign.NOTE).stream().map(sign -> becomes(slot, sign)).toList();
            case NOTICE -> notices();
            case MORE -> more();
            case CALL -> calls(ciphers);
            case CHANCE -> chances();
            case CHOICE -> weights(slot.phrase());
        }).stream().filter(choice -> choice.chosen() || choice.then().fits()).map(choice -> choice.chosen() ? choice : choice.measured()).toList();
    }

    /** The numbers of dots that the symbol in a slot can have. */
    public List<Choice> amounts(Slot slot) {
        if (slot.ask() == Ask.NOTICE) {
            return notice.stream().flatMap(now -> IntStream.rangeClosed(0, Mark.MOST_DOTS).mapToObj(dots -> choice(dots, now.delay(),
                    new ChalkFunction(phrases, frames, until, from, Optional.of(new Notice(dots)), call, luck)))).filter(choice -> choice.then().fits()).toList();
        }
        if (slot.ask() != Ask.CORNER) {
            return List.of();
        }
        return IntStream.rangeClosed(1, Mark.MOST_DOTS).boxed().flatMap(dots -> (switch (answer(slot)) {
            case Answer.Symbol symbol when symbol.sign().measured() -> Optional.of(choice(dots, symbol.dots(), with(slot, new Answer.Symbol(symbol.sign(), dots))));
            case Answer.Gathered gathered -> Optional.of(choice(dots, gathered.dots(), with(slot, new Answer.Gathered(dots, gathered.from(), gathered.to()))));
            default -> Optional.<Choice>empty();
        }).stream()).toList();
    }

    private static Choice choice(int amount, double now, ChalkFunction then) {
        return new Choice(null, amount, null, null, Math.abs(now - amount) < Spot.SAME, then);
    }

    private List<Choice> corner(Slot slot, List<String> points, List<Cipher> ciphers, List<String> blocks) {
        Answer now = answer(slot);
        List<Choice> choices = new ArrayList<>();
        choices.add(new Choice(null, 0, null, null, now instanceof Answer.Usual, with(slot, USUAL)));
        for (Sign sign : Sign.values()) {
            if (sign == Sign.TOWARD) {
                toward(slot, now, points, choices);
                continue;
            }
            if (sign == Sign.CIPHER) {
                counted(slot, now, ciphers, choices);
                continue;
            }
            if (sign == Sign.PROPERTY) {
                properties(slot, now, choices);
                continue;
            }
            if (sign == Sign.BLOCK) {
                blocks(slot, now, blocks, choices);
                continue;
            }
            if (sign == Sign.CHORD) {
                chords(slot, now, choices);
                continue;
            }
            if (sign == Sign.SUM) {
                sums(slot, now, choices);
                continue;
            }
            if (sign == Sign.SEALED && slot.question() == Question.STATE) {
                boolean seals = phrase(slot).sealsBlocks();
                choices.add(new Choice(sign, 0, null, null, seals, seals ? this : sealing(slot, blocks.getFirst())));
                continue;
            }
            boolean chosen = switch (now) {
                case Answer.Symbol symbol -> symbol.sign() == sign;
                case Answer.Gathered gathered -> sign == (slot.question() == Question.HOW_FAR ? Sign.TIME : Sign.WAVE);
                case Answer.Inner inner -> sign == Sign.COUNT && slot.question() == Question.HOW_MUCH;
                case Answer.Usual usual -> false;
                case Answer.Along along -> false;
                case Answer.Summed summed -> false;
            };
            choices.add(new Choice(sign, 0, null, null, chosen, chosen ? this : settled(slot, sign, answer(slot, sign, now))));
        }
        return choices;
    }

    /** One for each point, and the one that stands there, also when the place forgot it. */
    private void toward(Slot slot, Answer now, List<String> points, List<Choice> choices) {
        String there = now instanceof Answer.Symbol symbol && symbol.sign() == Sign.TOWARD ? symbol.matter() : "";
        if (!there.isEmpty()) {
            choices.add(new Choice(Sign.TOWARD, 0, null, null, true, there, this));
        }
        points.stream().filter(name -> !PlaceGlyph.same(name, there)).forEach(name -> choices.add(new Choice(Sign.TOWARD, 0, null, null, false, name,
                settled(slot, Sign.TOWARD, new Answer.Symbol(Sign.TOWARD, 0, name)))));
    }

    /** Whole or refined, and both ways around the outer circle. A chord of another kind that stands there is one more. */
    private void chords(Slot slot, Answer now, List<Choice> choices) {
        if (slot.question() != Question.WHERE) {
            return;
        }
        if (now instanceof Answer.Along) {
            choices.add(new Choice(Sign.CHORD, 0, null, null, true, this));
        }
        there().or(() -> line(slot)).map(read -> new Answer.Summed(new PlaceRead(Sign.ORDER, read.from(), read.to()))).ifPresent(climb ->
                choices.add(new Choice(Sign.CHORD, 0, null, null, climb.equals(now), climb.equals(now) ? this : settled(slot, Sign.CHORD, climb))));
        for (boolean refined : new boolean[]{false, true}) {
            for (double step : new double[]{Chord.USUAL_STEP, -Chord.USUAL_STEP}) {
                Answer along = new Answer.Along(new Chord(0, 0.0D, 0.0D, step, true, refined));
                if (!along.equals(now)) {
                    ChalkFunction then = with(slot, along);
                    choices.add(new Choice(Sign.CHORD, 0, null, null, false,
                            new ChalkFunction(then.phrases, frames, until == 0.0D ? USUAL_CHORD_CIRCLE : until, from, notice, call, luck).tidy()));
                }
            }
        }
    }

    /** One for each reading, along the line that the drawing has already or along a usual one. A drawing has one such line. */
    private void sums(Slot slot, Answer now, List<Choice> choices) {
        if (slot.question() != Question.HOW_MUCH && slot.question() != Question.LEVEL && slot.question() != Question.HOW_LONG) {
            return;
        }
        Optional<PlaceRead> there = there().or(() -> line(slot));
        for (Sign what : Sign.values()) {
            if (what.ofPlace() && there.isPresent()) {
                Answer summed = new Answer.Summed(new PlaceRead(what, there.get().from(), there.get().to()));
                boolean chosen = summed.equals(now);
                choices.add(new Choice(Sign.SUM, 0, null, null, chosen, chosen ? this : settled(slot, Sign.SUM, summed)));
            }
        }
    }

    /** The line of a reading that the drawing has already. */
    private Optional<PlaceRead> there() {
        return phrases.stream().flatMap(phrase -> phrase.answers().stream()).flatMap(answer -> answer instanceof Answer.Summed summed ? Stream.of(summed.read()) : Stream.empty()).findFirst();
    }

    /** A line that fits beside what is drawn, on places where the ruler can start and end. */
    private Optional<PlaceRead> line(Slot slot) {
        List<Mark> marks = drawing().marks();
        return IntStream.of(SUM_ENDS).boxed().flatMap(far -> IntStream.range(0, 4).mapToObj(quarter -> new PlaceRead(Sign.ORDER, quarter(far, quarter), quarter(far, quarter + 1))))
                .filter(read -> marks.stream().allMatch(mark -> mark.spot().distanceTo(read.from()) > SUM_CLEAR - Spot.SAME && mark.spot().distanceTo(read.to()) > SUM_CLEAR - Spot.SAME))
                .filter(read -> settled(slot, Sign.SUM, new Answer.Summed(read)).fits()).findFirst();
    }

    private static Spot quarter(int far, int quarter) {
        return Spot.CENTER.at(far, Math.PI / 2.0D * quarter);
    }

    /** One for each kind of block that can be sealed, and the one that stands there. */
    private void blocks(Slot slot, Answer now, List<String> blocks, List<Choice> choices) {
        if (slot.question() != Question.WHO || !phrase(slot).sealsBlocks()) {
            return;
        }
        String there = now instanceof Answer.Symbol symbol ? symbol.matter() : "";
        choices.add(new Choice(Sign.BLOCK, 0, null, null, true, there, this));
        blocks.stream().filter(name -> !name.equals(there)).forEach(name -> choices.add(new Choice(Sign.BLOCK, 0, null, null, false, name,
                with(slot, new Answer.Symbol(Sign.BLOCK, 0, name)))));
    }

    /** The whole square changes, because it is about blocks now, and nothing goes with it. */
    private ChalkFunction sealing(Slot slot, String block) {
        return with(slot, new Phrase(Kind.KEEP, Spot.CENTER, List.of(new Answer.Symbol(Sign.BLOCK, 0, block), new Answer.Symbol(Sign.SEALED, 0), USUAL, USUAL),
                null, phrase(slot).color())).tidy();
    }

    /** One for each property that a file of this server describes. */
    private void properties(Slot slot, Answer now, List<Choice> choices) {
        if (slot.question() != Question.STATE) {
            return;
        }
        String there = now instanceof Answer.Symbol symbol && symbol.sign() == Sign.PROPERTY ? symbol.matter() : "";
        PropertyTable.given().forEach(property -> choices.add(new Choice(Sign.PROPERTY, 0, null, null, property.id().equals(there), property.id(),
                property.id().equals(there) ? this : settled(slot, Sign.PROPERTY, new Answer.Symbol(Sign.PROPERTY, 0, property.id())))));
    }

    /** One for each Cipher that counts, and the one that stands there, also when the player forgot it. */
    private void counted(Slot slot, Answer now, List<Cipher> ciphers, List<Choice> choices) {
        if (slot.question() != Question.HOW_MUCH && slot.question() != Question.LEVEL && slot.question() != Question.HOW_LONG) {
            return;
        }
        String there = phrase(slot).cipher(slot.question());
        if (!there.isEmpty()) {
            choices.add(new Choice(Sign.CIPHER, 0, null, null, true, there, this));
        }
        ciphers.stream().filter(Cipher::counts).map(CipherText::of).filter(copy -> !copy.equals(there)).forEach(copy -> choices.add(new Choice(Sign.CIPHER, 0, null, null, false, copy,
                settled(slot, Sign.CIPHER, new Answer.Symbol(Sign.CIPHER, 0, copy)))));
    }

    /** What can stand in the middle: nothing, or a Cipher that does something. */
    private List<Choice> calls(List<Cipher> ciphers) {
        List<Choice> choices = new ArrayList<>();
        choices.add(new Choice(null, 0, null, null, call.isEmpty(), new ChalkFunction(phrases, frames, until, from, notice, "", luck)));
        if (!call.isEmpty()) {
            choices.add(new Choice(Sign.CIPHER, 0, null, null, true, call, this));
        }
        ciphers.stream().filter(Cipher::acts).map(CipherText::of).filter(copy -> !copy.equals(call))
                .forEach(copy -> choices.add(new Choice(Sign.CIPHER, 0, null, null, false, copy, new ChalkFunction(phrases, frames, until, from, notice, copy, luck))));
        return choices;
    }

    /** What a symbol answers. Some stand for more than themselves: a measure for how much, and two hours for how far. */
    private static Answer answer(Slot slot, Sign sign, Answer now) {
        int dots = now instanceof Answer.Symbol symbol && symbol.dots() > 0 ? symbol.dots() : now instanceof Answer.Gathered gathered && gathered.dots() > 0 ? gathered.dots() : USUAL_DOTS;
        if (slot.question() == Question.HOW_MUCH && sign == Sign.COUNT) {
            return new Answer.Inner(new Phrase(Kind.MEASURE, Spot.CENTER, phrase(Kind.MEASURE, Sign.CREATURES).answers(), null));
        }
        if (slot.question() == Question.HOW_MUCH && sign == Sign.WAVE) {
            return new Answer.Gathered(dots, 0, Sign.TURN_4.ordinal() - Sign.TURN_0.ordinal());
        }
        if (slot.question() == Question.HOW_FAR && sign == Sign.TIME) {
            return new Answer.Gathered(dots, 1, 3);
        }
        return new Answer.Symbol(sign, sign.measured() ? dots : 0);
    }

    /** With an answer, and without what no longer goes with it. */
    private ChalkFunction settled(Slot slot, Sign sign, Answer answer) {
        ChalkFunction next = with(slot, answer);
        Phrase phrase = next.phrase(slot);
        if (slot.question() == Question.STATE) {
            Phrase.Given given = phrase.given();
            // What was about blocks is about somebody again.
            Sign before = phrase.who() == Sign.BLOCK ? Sign.SELF : phrase.who();
            Sign who = sign.needsSelf() ? Sign.SELF : given.harms() && before == Sign.SELF ? Sign.CREATURES : before;
            phrase = with(with(with(phrase, Question.WHO, new Answer.Symbol(who, 0)),
                    Question.LEVEL, given.hasLevel() ? phrase.answer(Question.LEVEL) : USUAL), Question.HOW_LONG, given.lasts() ? phrase.answer(Question.HOW_LONG) : USUAL);
            next = next.with(slot, phrase);
        } else if (slot.question() == Question.WHO && phrase.kind() == Kind.CARRY && (sign == Sign.SUN) != (phrase(slot).who() == Sign.SUN)) {
            // The sun goes to an hour, and all others go where somebody looks.
            next = next.with(slot, with(phrase, Question.HOW_FAR, sign == Sign.SUN ? new Answer.Symbol(Sign.TURN_2, 0) : new Answer.Symbol(Sign.GAZE, USUAL_DOTS)));
        } else if (slot.question() == Question.MEASURE) {
            phrase = with(phrase, Question.TOGETHER, USUAL);
            next = next.with(slot, sign == Sign.PLACE || phrase.becomes() != Sign.FLAG ? phrase : becoming(phrase, Sign.SIGNAL));
        }
        return next.tidy();
    }

    /** Without circles that reach nobody and figures that turn nothing. A step needs a figure to walk on. */
    private ChalkFunction tidy() {
        boolean reaches = phrases.stream().anyMatch(ChalkFunction::reaches);
        boolean steps = phrases.stream().anyMatch(phrase -> phrase.kind() == Kind.PUSH && phrase.where() == Sign.STEP);
        return new ChalkFunction(phrases, phrases.stream().noneMatch(ChalkFunction::turned) ? List.of() : frames.isEmpty() && steps ? List.of(USUAL_FRAME) : frames,
                reaches ? until : 0.0D, reaches ? from : 0.0D, notice, call, luck);
    }

    private List<Choice> verbs(int index) {
        List<Choice> choices = new ArrayList<>();
        if (phrases.size() > 1) {
            List<Phrase> left = new ArrayList<>(phrases);
            left.remove(index);
            choices.add(new Choice(null, 0, null, null, false, new ChalkFunction(left, frames, until, from, notice, call, luck.without(index)).tidy()));
        }
        for (Kind kind : Kind.values()) {
            boolean chosen = phrases.get(index).kind() == kind;
            choices.add(new Choice(null, 0, null, kind, chosen, chosen ? this : replaced(index, starting(kind, phrases.get(index).who()))));
        }
        return choices;
    }

    private ChalkFunction replaced(int index, Phrase phrase) {
        List<Phrase> next = new ArrayList<>(phrases);
        next.set(index, phrase);
        // A measure has its result in the middle, where the note would stand.
        return new ChalkFunction(next, frames, until, from, phrase.kind() == Kind.MEASURE ? Optional.empty() : notice, phrase.kind() == Kind.MEASURE || phrase.kind() == Kind.CARRY ? "" : call, luck).tidy();
    }

    /** A phrase of its kind, about the same ones when it can be about them. */
    private static Phrase starting(Kind kind, Sign who) {
        return phrase(kind, switch (kind) {
            case CARRY -> Sign.SELF;
            case MEASURE -> who == Sign.FOES || who == Sign.ORE ? who : Sign.CREATURES;
            case PUSH, KEEP -> who == Sign.CREATURES || who == Sign.FOES ? who : Sign.SELF;
        });
    }

    private static Phrase phrase(Kind kind, Sign who) {
        Answer first = new Answer.Symbol(who, 0);
        return switch (kind) {
            case CARRY -> new Phrase(kind, Spot.CENTER, List.of(first, new Answer.Symbol(Sign.GAZE, USUAL_DOTS)), null);
            case PUSH -> new Phrase(kind, Spot.CENTER, List.of(first, new Answer.Symbol(Sign.UP, 0), USUAL), null);
            case KEEP -> new Phrase(kind, Spot.CENTER, List.of(first, new Answer.Symbol(Sign.SWIFTNESS, 0), USUAL, USUAL), null);
            case MEASURE -> new Phrase(kind, Spot.CENTER, List.of(first, new Answer.Symbol(Sign.COUNT, 0), USUAL, USUAL, USUAL), Sign.SIGNAL);
        };
    }

    private List<Choice> frames(Slot slot) {
        List<Choice> choices = new ArrayList<>();
        choices.add(new Choice(null, 0, null, null, frames.isEmpty(), new ChalkFunction(phrases, List.of(), until, from, notice, call, luck)));
        for (Shape shape : Shape.ALL) {
            Frame frame = new Frame(shape.corners(), shape.step());
            choices.add(new Choice(null, 0, frame, null, frames.equals(List.of(frame)), new ChalkFunction(phrases, List.of(frame), until, from, notice, call, luck)));
        }
        return choices;
    }

    private List<Choice> turns(Slot slot) {
        Answer.Gathered now = (Answer.Gathered) answer(slot);
        boolean start = slot.ask() == Ask.START;
        return Arrays.stream(Sign.values()).filter(sign -> sign.group() == Sign.Group.TURN).map(sign -> {
            int eighths = sign.ordinal() - Sign.TURN_0.ordinal();
            return new Choice(sign, 0, null, null, eighths == (start ? now.from() : now.to()),
                    with(slot, new Answer.Gathered(now.dots(), start ? eighths : now.from(), start ? now.to() : eighths)));
        }).toList();
    }

    /** Without any chance. */
    ChalkFunction sure() {
        return with(Luck.NONE);
    }

    private ChalkFunction with(Luck next) {
        return new ChalkFunction(phrases, frames, until, from, notice, call, next);
    }

    /** Always, or so many times in so many. What stands there and is none of these is one more. */
    private List<Choice> chances() {
        Luck.Chance now = luck.whole().orElse(null);
        List<Choice> choices = new ArrayList<>();
        choices.add(new Choice(null, 0, null, null, luck.chances().stream().noneMatch(chance -> chance.figures().isEmpty()), with(luck.whole(0, 0))));
        if (now != null && Arrays.stream(CHANCES).noneMatch(said -> said[0] == now.times() && said[1] == now.of())) {
            choices.add(new Choice(Sign.LUCK, 0, null, null, true, now.times() + "/" + now.of(), this));
        }
        for (int[] said : CHANCES) {
            choices.add(new Choice(Sign.LUCK, 0, null, null, now != null && now.times() == said[0] && now.of() == said[1], said[0] + "/" + said[1], with(luck.whole(said[0], said[1]))));
        }
        return choices;
    }

    /** Both, or one of them by weight. @param index the second one */
    private List<Choice> weights(int index) {
        Luck.Choice now = luck.between(index - 1, index).orElse(null);
        List<Choice> choices = new ArrayList<>();
        choices.add(new Choice(null, 0, null, null, now == null, with(luck.between(index - 1, 0, index, 0))));
        if (now != null && Arrays.stream(WEIGHTS).noneMatch(said -> said[0] == now.weight() && said[1] == now.otherWeight())) {
            choices.add(new Choice(Sign.LUCK, 0, null, null, true, now.weight() + ":" + now.otherWeight(), this));
        }
        for (int[] said : WEIGHTS) {
            choices.add(new Choice(Sign.LUCK, 0, null, null, now != null && now.weight() == said[0] && now.otherWeight() == said[1], said[0] + ":" + said[1],
                    with(luck.between(index - 1, said[0], index, said[1]))));
        }
        return choices;
    }

    private Choice becomes(Slot slot, Sign sign) {
        Phrase phrase = phrases.get(slot.phrase());
        ChalkFunction then = with(slot, becoming(phrase, sign));
        return new Choice(sign, 0, null, null, phrase.becomes() == sign,
                new ChalkFunction(then.phrases, frames, until, from, sign == Sign.NOTE ? Optional.of(notice.orElse(new Notice(0))) : Optional.empty(), call, luck));
    }

    /** A mark is a place, a note is a count, and neither can be multiplied. */
    private static Phrase becoming(Phrase phrase, Sign sign) {
        Phrase next = new Phrase(phrase.kind(), Spot.CENTER, phrase.answers(), sign);
        if (sign == Sign.SIGNAL) {
            return next;
        }
        Sign measure = sign == Sign.FLAG ? Sign.PLACE : Sign.COUNT;
        if (phrase.measure() != measure) {
            next = with(with(next, Question.MEASURE, new Answer.Symbol(measure, 0)), Question.TOGETHER, USUAL);
        }
        return with(next, Question.TIMES, USUAL);
    }

    private List<Choice> notices() {
        return List.of(new Choice(null, 0, null, null, notice.isEmpty(), new ChalkFunction(phrases, frames, until, from, Optional.empty(), call, luck)),
                new Choice(Sign.NOTE, 0, null, null, notice.isPresent(), notice.isPresent() ? this : new ChalkFunction(phrases, frames, until, from, Optional.of(new Notice(0)), call, luck)));
    }

    private List<Choice> more() {
        return Arrays.stream(Kind.values()).map(kind -> {
            List<Phrase> next = new ArrayList<>(phrases);
            next.add(starting(kind, phrases.getFirst().who()));
            return new Choice(null, 0, null, kind, false, new ChalkFunction(next, frames, until, from, notice, call, luck.grown(until > 0.0D)));
        }).toList();
    }

    /** The function with another answer in a corner. */
    public ChalkFunction with(Slot slot, Answer answer) {
        return with(slot, with(phrase(slot), slot.question(), answer));
    }

    private ChalkFunction with(Slot slot, Phrase phrase) {
        List<Phrase> next = new ArrayList<>(phrases);
        next.set(slot.phrase(), slot.inner() ? with(phrases.get(slot.phrase()), Question.HOW_MUCH, new Answer.Inner(phrase)) : phrase);
        return new ChalkFunction(next, frames, until, from, notice, call, luck);
    }

    private static Phrase with(Phrase phrase, Question question, Answer answer) {
        List<Answer> answers = new ArrayList<>(phrase.answers());
        answers.set(phrase.kind().questions().indexOf(question), answer);
        return new Phrase(phrase.kind(), Spot.CENTER, answers, phrase.becomes(), phrase.color());
    }

    /**
     * What it says after so many quarters of a turn, clockwise: what goes some way goes the turned way. A line that adds up a place
     * stays where it was when it would touch a symbol after the turn.
     */
    public ChalkFunction turned(int quarters) {
        int turn = Math.floorMod(quarters, 4);
        if (turn == 0) {
            return this;
        }
        ChalkFunction all = turned(turn, true);
        return all.fits() ? all : turned(turn, false);
    }

    private ChalkFunction turned(int quarters, boolean lines) {
        List<Phrase> next = phrases.stream().map(phrase -> new Phrase(phrase.kind(), phrase.center(), phrase.answers().stream().map(answer -> switch (answer) {
            case Answer.Along along -> new Answer.Along(along.chord().turned(quarters));
            case Answer.Summed summed when lines -> new Answer.Summed(summed.read().turned(quarters));
            case Answer.Symbol symbol when symbol.sign() == Sign.BEARING && symbol.dots() > 0 -> new Answer.Symbol(symbol.sign(), (symbol.dots() + 2 * quarters - 1) % Mark.MOST_DOTS + 1);
            default -> answer;
        }).toList(), phrase.becomes(), phrase.color())).toList();
        return new ChalkFunction(next, frames, until, from, notice, call.isEmpty() ? call
                : CipherText.inside(call).map(inside -> CipherText.of(inside.turned(quarters))).orElse(call), luck);
    }
}
