package com.mathmod.ritual;

import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RemainderSettings;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatFigures;
import com.mathmod.great.GreatReading;
import com.mathmod.great.GreatShell;
import com.mathmod.great.GreatWords;
import com.mathmod.great.Roll;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.CirclePrice;
import com.mathmod.program.CipherValues;
import com.mathmod.program.CircleProgram;
import com.mathmod.program.ProgramExecutionPolicy;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramExecutor;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import com.mathmod.tables.TurnedOffRunes;
import com.mathmod.tables.Ranges;

/**
 * What the corners of a Ward say together, read again on every beat.
 *
 * @param people  who passes, and gets what is kept on "me"
 * @param circle  what the shell does. There is always a push in it
 * @param level   from 0 to 8, or empty when the dots of the circle count
 * @param gain    how many times stronger a choir makes the pushes
 * @param shell   as large as a piece over the middle leaves it
 * @param whole   as large as it is written, which is what is paid
 * @param force   how much a piece over the middle leaves of the pushes
 * @param cistern the one on the corner that pays. Without it, amethyst or Remainder around the middle pays
 */
record WardPlan(Roll people, CircleReading circle, OptionalInt level, double gain, Optional<BlockPos> cistern, GreatShell shell, GreatShell whole, double force) {
    private static final int HOUR = 60 * 60 * 20;
    private static final Phrase PUSH = new Phrase(Phrase.Kind.PUSH, Spot.CENTER, List.of(new Answer.Symbol(Sign.FOES, 0), new Answer.Usual(), new Answer.Usual()), null);
    private static final Phrase RESIST = new Phrase(Phrase.Kind.KEEP, Spot.CENTER,
            List.of(new Answer.Symbol(Sign.SELF, 0), new Answer.Symbol(Sign.RESISTANCE, 0), new Answer.Usual(), new Answer.Usual()), null);

    /** Either a plan, or why there is none. */
    record Found(@Nullable WardPlan plan, @Nullable ProgramExecutionResult refusal) {
    }

    /** What makes a corner no good for a Ward, though it gives what it is asked for. */
    private static final class Refused extends Exception {
        private final transient ProgramExecutionResult why;

        private Refused(ProgramExecutionResult why) {
            super(null, null, false, false);
            this.why = why;
        }

        private Refused(String key, Object... arguments) {
            this(ProgramExecutionResult.failure(GreatWard.KEY + key, arguments));
        }
    }

    /** False while a corner is too far to be loaded, when nobody can tell what stands there. */
    static boolean loaded(ServerLevel level, BlockPos middle, GreatFigure figure) {
        for (int corner = 0; corner < figure.corners(); corner++) {
            if (!level.isLoaded(GreatFigures.place(middle, figure, corner))) {
                return false;
            }
        }
        return true;
    }

    static Found read(ServerLevel level, RuneAnchorBlockEntity middle) {
        GreatFigure figure = middle.great().orElseThrow();
        GreatReading reading = GreatFigures.read(level, middle.getBlockPos(), figure);
        ProgramExecutionResult ready = GreatWords.touch(reading, figure, GreatWords.Upright.of(middle));
        if (!ready.success()) {
            return new Found(null, ready);
        }
        try {
            return new Found(read(level, middle, figure, reading), null);
        } catch (Refused refused) {
            return new Found(null, refused.why);
        }
    }

    private static WardPlan read(ServerLevel level, RuneAnchorBlockEntity middle, GreatFigure figure, GreatReading reading) throws Refused {
        Roll people = Roll.EMPTY;
        CircleReading circle = new CircleReading(List.of(RESIST, PUSH), List.of(), 0.0D, 0.0D, null);
        OptionalInt value = OptionalInt.empty();
        double gain = 1.0D;
        Optional<BlockPos> cistern = Optional.empty();
        for (GreatReading.Corner corner : reading.corners()) {
            BlockPos pos = GreatFigures.place(middle.getBlockPos(), figure, corner.index());
            RuneAnchorBlockEntity drawn = corner.given().isPresent() && level.getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor ? anchor : null;
            switch (corner.question()) {
                case WHO -> people = drawn == null ? Roll.EMPTY : drawn.roll();
                case STATE -> circle = drawn == null ? circle : said(drawn);
                case LEVEL -> {
                    if (drawn != null && choir(level, drawn)) {
                        gain = drawn.choir().gain();
                    } else if (drawn != null) {
                        value = OptionalInt.of(value(level, drawn));
                    }
                }
                case HOW_LONG -> cistern = corner.given().map(any -> pos);
                default -> {
                    // Other figures ask the others.
                }
            }
        }
        if (people.isEmpty()) {
            throw new Refused("nobody_signed");
        }
        for (Phrase phrase : circle.phrases()) {
            CircleReading one = circle.only(phrase);
            Optional<ProgramExecutionResult> refusal = ProgramExecutor.refusal(one, level);
            if (refusal.isPresent()) {
                throw new Refused(refusal.get());
            }
        }
        GreatShell whole = GreatShell.of(middle.profile().orElseThrow(), figure);
        return new WardPlan(people, circle, value, gain, cistern, whole.sized(middle.share(level, Sign.PART_REACH)), whole, middle.share(level, Sign.PART_STRENGTH));
    }

    /** What is written on the corner of the state. A shell without a push of its own still pushes what is hostile. */
    private static CircleReading said(RuneAnchorBlockEntity drawn) throws Refused {
        CircleReading circle = drawn.circle();
        if (!circle.found()) {
            // It moves items or changes blocks, for a network.
            throw new Refused("no_creatures");
        }
        if (CipherValues.has(circle)) {
            throw new Refused("no_cipher");
        }
        if (!circle.luck().sure()) {
            throw new Refused("no_luck");
        }
        for (Phrase phrase : circle.phrases()) {
            if (phrase.kind() == Phrase.Kind.PUSH && phrase.who() == Sign.SELF) {
                throw new Refused("pushes_self");
            }
            if (phrase.kind() == Phrase.Kind.PUSH && (!(phrase.answer(Question.WHERE) instanceof Answer.Usual)
                    || !(phrase.answer(Question.HOW_MUCH) instanceof Answer.Usual || phrase.answer(Question.HOW_MUCH) instanceof Answer.Symbol))) {
                throw new Refused("plain_push");
            }
            if (phrase.kind() == Phrase.Kind.KEEP && !phrase.given().lasts()) {
                throw new Refused("at_once");
            }
        }
        if (circle.phrases().stream().anyMatch(phrase -> phrase.kind() == Phrase.Kind.PUSH)) {
            return circle;
        }
        List<Phrase> phrases = new ArrayList<>(circle.phrases());
        phrases.add(PUSH);
        return new CircleReading(phrases, circle.frames(), circle.until(), circle.from(), null).within(circle.outline());
    }

    static boolean choir(ServerLevel level, RuneAnchorBlockEntity drawn) {
        return drawn.altar(level).filter(altar -> altar.ritual() == Ritual.CHOIR).isPresent();
    }

    private static int value(ServerLevel level, RuneAnchorBlockEntity drawn) throws Refused {
        return dots(level, drawn).orElseThrow(() -> new Refused("no_number"));
    }

    /** The value of a drawing from 0 to 8, or nothing when it does not say one. */
    static OptionalInt dots(ServerLevel level, RuneAnchorBlockEntity drawn) {
        return dots(level, drawn, drawn.circle());
    }

    /** @param circle what its circle says now */
    static OptionalInt dots(ServerLevel level, RuneAnchorBlockEntity drawn, CircleReading circle) {
        if (drawn.network().found()) {
            return OptionalInt.of(NetworkCenters.of(level, drawn.getBlockPos()).map(center -> center.values().greatest(drawn.getBlockPos()).orElse(0)).orElse(0));
        }
        if (circle.phrases().getFirst().becomes() != Sign.SIGNAL || !circle.luck().sure()) {
            // What is only there now and then is no number.
            return OptionalInt.empty();
        }
        if (TurnedOffRunes.refusal(circle).isPresent()) {
            return OptionalInt.of(0);
        }
        return OptionalInt.of((int) Math.clamp(Math.floor(ProgramExecutor.measured(circle, level, drawn.getBlockPos())), 0.0D, CircleProgram.DOTS));
    }

    /** False at level 0, when the shell does nothing. */
    boolean acts() {
        return level.orElse(1) > 0;
    }

    /** Blocks in a tick that a push gives. */
    double strength(Phrase push) {
        int dots = level.orElseGet(() -> push.dots(Question.HOW_MUCH, CircleProgram.USUAL_DOTS));
        return Math.min(Ranges.PUSH_SUNG.now(), dots * gain * force * Ranges.PUSH_CREATURES.now() / CircleProgram.DOTS);
    }

    /** The same state with the dots that the corner of the level says. */
    Phrase atLevel(Phrase state) {
        if (level.isEmpty() || !state.given().hasLevel()) {
            return state;
        }
        List<Answer> answers = new ArrayList<>(state.answers());
        answers.set(state.kind().questions().indexOf(Question.LEVEL), new Answer.Symbol(Sign.AMOUNT, level.getAsInt()));
        return new Phrase(state.kind(), state.center(), answers, state.becomes(), state.color());
    }

    double perHour() {
        return whole.perHour(RemainderSettings.current().wardRadius());
    }

    /** What a beat uses of the time that is paid. A smaller shell uses less, as the area that it has. */
    int used(GreatShell now) {
        double radius = RemainderSettings.current().wardRadius();
        return Math.max(1, (int) Math.round(CorrespondenceRitual.BEAT * Math.min(1.0D, now.perHour(radius) / whole.perHour(radius))));
    }

    /** Ticks that one unit of Remainder lasts. */
    private int unit() {
        return Math.max(1, (int) (HOUR / perHour()));
    }

    /** Takes the next payment. @return the ticks that it lasts, or 0 when nobody could pay */
    int pay(ServerLevel level, BlockPos middle) {
        if (cistern.isPresent()) {
            return level.getBlockEntity(cistern.get()) instanceof RemainderCisternBlockEntity store && store.take(1) ? unit() : 0;
        }
        // A whole shard, which is worth some units.
        int units = RemainderSettings.current().amethystPrice();
        return CirclePayment.turn(level, middle, new CirclePrice(units, Map.of(), Map.of(), Map.of())).success() ? units * unit() : 0;
    }

    /** Units that the Cistern on the corner still has. */
    OptionalInt stored(ServerLevel level) {
        return cistern.isPresent() && level.getBlockEntity(cistern.get()) instanceof RemainderCisternBlockEntity store ? OptionalInt.of(store.amount()) : OptionalInt.empty();
    }
}
