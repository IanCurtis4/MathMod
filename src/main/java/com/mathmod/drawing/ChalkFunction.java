package com.mathmod.drawing;

import com.mathmod.drawing.CircleReading.Frame;
import com.mathmod.drawing.CircleReading.Notice;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.Phrase.Question;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * What a circle says, without any place on the floor: the window of the chalk builds one from choices, and it becomes a
 * drawing. {@link CircleReading} is the only judge of what is allowed. A function is offered when the reader gets the same
 * one back from its drawing.
 *
 * @param phrases what it does, each without a place or a colour
 * @param until   the radius of the outer circle, or 0
 * @param from    the radius of the inner circle, or 0
 */
public record ChalkFunction(List<Phrase> phrases, List<Frame> frames, double until, double from, Optional<Notice> notice) {
    /** The dots that a new symbol starts with, which is what an empty corner means. */
    public static final int USUAL_DOTS = 4;
    private static final Frame USUAL_FRAME = new Frame(6, 1);
    private static final Answer USUAL = new Answer.Usual();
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
        MORE
    }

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

        /** True for the choice that leaves the slot empty. */
        public boolean none() {
            return sign == null && amount == 0 && frame == null && kind == null;
        }
    }

    public ChalkFunction {
        phrases = List.copyOf(phrases);
        frames = List.copyOf(frames);
    }

    /** The function that a drawing says, if it is one about creatures and can be read. */
    public static Optional<ChalkFunction> of(ChalkDrawing drawing) {
        if (NetworkReading.of(drawing).speaks()) {
            return Optional.empty();
        }
        CircleReading reading = CircleReading.of(drawing);
        return reading.found() ? Optional.of(new ChalkFunction(reading.phrases().stream().map(ChalkFunction::placeless).toList(), reading.frames(),
                reading.until(), reading.from(), reading.notice())) : Optional.empty();
    }

    /** The function of a circle, with the colours of its chalk, which say what else can pay for it. Empty for one that cannot be read. */
    public static Optional<ChalkFunction> dyed(CircleReading reading) {
        return reading.found() ? Optional.of(new ChalkFunction(reading.phrases().stream().map(ChalkFunction::dyedPlaceless).toList(), reading.frames(),
                reading.until(), reading.from(), reading.notice())) : Optional.empty();
    }

    private static Phrase dyedPlaceless(Phrase phrase) {
        return new Phrase(phrase.kind(), Spot.CENTER, phrase.answers().stream()
                .map(answer -> answer instanceof Answer.Inner inner ? new Answer.Inner(dyedPlaceless(inner.phrase())) : answer).toList(), phrase.becomes(), phrase.color());
    }

    /** The same one in white chalk. */
    public ChalkFunction plain() {
        return new ChalkFunction(phrases.stream().map(ChalkFunction::placeless).toList(), frames, until, from, notice);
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
        return of(drawing).filter(this::equals).isPresent();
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
        slots.add(Slot.of(Ask.NOTICE, 0));
        slots.add(Slot.of(Ask.MORE, phrases.size()));
        slots.removeIf(slot -> choices(slot).stream().allMatch(Choice::chosen));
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
        return phrase.kind() != Kind.CARRY && phrase.who() != Sign.SELF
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
        return (switch (slot.ask()) {
            case CORNER -> corner(slot, points);
            case VERB -> verbs(slot.phrase());
            case UNTIL -> IntStream.rangeClosed(0, ChalkDrawing.UNITS).mapToObj(radius -> choice(radius, until,
                    new ChalkFunction(phrases, frames, radius, radius > from ? from : 0.0D, notice))).toList();
            case FROM -> IntStream.range(0, (int) Math.ceil(until)).mapToObj(radius -> choice(radius, from,
                    new ChalkFunction(phrases, frames, until, radius, notice))).toList();
            case FRAME -> frames(slot);
            case START, END -> turns(slot);
            case BECOMES -> List.of(Sign.SIGNAL, Sign.FLAG, Sign.NOTE).stream().map(sign -> becomes(slot, sign)).toList();
            case NOTICE -> notices();
            case MORE -> more();
        }).stream().filter(choice -> choice.chosen() || choice.then().fits()).toList();
    }

    /** The numbers of dots that the symbol in a slot can have. */
    public List<Choice> amounts(Slot slot) {
        if (slot.ask() == Ask.NOTICE) {
            return notice.stream().flatMap(now -> IntStream.rangeClosed(0, Mark.MOST_DOTS).mapToObj(dots -> choice(dots, now.delay(),
                    new ChalkFunction(phrases, frames, until, from, Optional.of(new Notice(dots)))))).filter(choice -> choice.then().fits()).toList();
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

    private List<Choice> corner(Slot slot, List<String> points) {
        Answer now = answer(slot);
        List<Choice> choices = new ArrayList<>();
        choices.add(new Choice(null, 0, null, null, now instanceof Answer.Usual, with(slot, USUAL)));
        for (Sign sign : Sign.values()) {
            if (sign == Sign.TOWARD) {
                toward(slot, now, points, choices);
                continue;
            }
            boolean chosen = switch (now) {
                case Answer.Symbol symbol -> symbol.sign() == sign;
                case Answer.Gathered gathered -> sign == (slot.question() == Question.HOW_FAR ? Sign.TIME : Sign.WAVE);
                case Answer.Inner inner -> sign == Sign.COUNT && slot.question() == Question.HOW_MUCH;
                case Answer.Usual usual -> false;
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
            Sign who = sign.needsSelf() ? Sign.SELF : sign.harms() && phrase.who() == Sign.SELF ? Sign.CREATURES : phrase.who();
            phrase = with(with(with(phrase, Question.WHO, new Answer.Symbol(who, 0)),
                    Question.LEVEL, sign.hasLevel() ? phrase.answer(Question.LEVEL) : USUAL), Question.HOW_LONG, sign.lasts() ? phrase.answer(Question.HOW_LONG) : USUAL);
            next = next.with(slot, phrase);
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
                reaches ? until : 0.0D, reaches ? from : 0.0D, notice);
    }

    private List<Choice> verbs(int index) {
        List<Choice> choices = new ArrayList<>();
        if (phrases.size() > 1) {
            List<Phrase> left = new ArrayList<>(phrases);
            left.remove(index);
            choices.add(new Choice(null, 0, null, null, false, new ChalkFunction(left, frames, until, from, notice).tidy()));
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
        return new ChalkFunction(next, frames, until, from, phrase.kind() == Kind.MEASURE ? Optional.empty() : notice).tidy();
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
        choices.add(new Choice(null, 0, null, null, frames.isEmpty(), new ChalkFunction(phrases, List.of(), until, from, notice)));
        for (Shape shape : Shape.ALL) {
            Frame frame = new Frame(shape.corners(), shape.step());
            choices.add(new Choice(null, 0, frame, null, frames.equals(List.of(frame)), new ChalkFunction(phrases, List.of(frame), until, from, notice)));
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

    private Choice becomes(Slot slot, Sign sign) {
        Phrase phrase = phrases.get(slot.phrase());
        ChalkFunction then = with(slot, becoming(phrase, sign));
        return new Choice(sign, 0, null, null, phrase.becomes() == sign,
                new ChalkFunction(then.phrases, frames, until, from, sign == Sign.NOTE ? Optional.of(notice.orElse(new Notice(0))) : Optional.empty()));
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
        return List.of(new Choice(null, 0, null, null, notice.isEmpty(), new ChalkFunction(phrases, frames, until, from, Optional.empty())),
                new Choice(Sign.NOTE, 0, null, null, notice.isPresent(), notice.isPresent() ? this : new ChalkFunction(phrases, frames, until, from, Optional.of(new Notice(0)))));
    }

    private List<Choice> more() {
        return Arrays.stream(Kind.values()).map(kind -> {
            List<Phrase> next = new ArrayList<>(phrases);
            next.add(starting(kind, phrases.getFirst().who()));
            return new Choice(null, 0, null, kind, false, new ChalkFunction(next, frames, until, from, notice));
        }).toList();
    }

    /** The function with another answer in a corner. */
    ChalkFunction with(Slot slot, Answer answer) {
        return with(slot, with(phrase(slot), slot.question(), answer));
    }

    private ChalkFunction with(Slot slot, Phrase phrase) {
        List<Phrase> next = new ArrayList<>(phrases);
        next.set(slot.phrase(), slot.inner() ? with(phrases.get(slot.phrase()), Question.HOW_MUCH, new Answer.Inner(phrase)) : phrase);
        return new ChalkFunction(next, frames, until, from, notice);
    }

    private static Phrase with(Phrase phrase, Question question, Answer answer) {
        List<Answer> answers = new ArrayList<>(phrase.answers());
        answers.set(phrase.kind().questions().indexOf(question), answer);
        return new Phrase(phrase.kind(), Spot.CENTER, answers, phrase.becomes());
    }
}
