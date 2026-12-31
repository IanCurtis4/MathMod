package com.mathmod.cipher;

import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.Chord;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.CircleReading.Frame;
import com.mathmod.drawing.CircleReading.Notice;
import com.mathmod.drawing.Luck;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.PlaceRead;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * How the function of a Cipher, or of a folded sheet, is saved: as a tree in which each node says its type, and each question keeps its own answer.
 * A later version can put a new type of node anywhere. This one does not read such a tree, and {@link KeptCipher} keeps it.
 */
public final class FunctionCodec {
    private static final String TYPE = "type";
    private static final String CIRCLE = "circle";
    /** The blocks of some mods have long names. */
    private static final int LONGEST_NAME = 256;
    private static final Codec<Sign> SIGN = named("symbol", Sign::fromId, Sign::id);
    private static final Codec<ChalkColor> COLOR = named("chalk", ChalkColor::fromId, ChalkColor::id);
    private static final Codec<Kind> KIND = named("phrase", id -> find(Kind.values(), id), FunctionCodec::id);
    static final Codec<Question> QUESTION = named("question", id -> find(Question.values(), id), FunctionCodec::id);
    private static final Codec<Frame> FRAME = named("figure", id -> Shape.fromId(id).map(shape -> new Frame(shape.corners(), shape.step())), frame -> new Shape(frame.corners(), frame.step()).id());
    private static final Codec<Integer> DOTS = Codec.intRange(0, Mark.MOST_DOTS);
    private static final Codec<Integer> TURN = Codec.intRange(0, 4);
    private static final Codec<Double> RADIUS = Codec.doubleRange(0.0D, ChalkDrawing.REACH);

    /** A Cipher inside is the same tree again, and not its text. */
    private static final Codec<String> COPY = Codec.lazyInitialized(() -> Cipher.CODEC).flatComapMap(CipherText::of, text -> CipherText.read(text).map(DataResult::success)
            .orElseGet(() -> DataResult.error(() -> "Not a Cipher")));

    static final MapCodec<Answer.Symbol> SYMBOL = RecordCodecBuilder.mapCodec(symbol -> symbol.group(
            SIGN.fieldOf("symbol").forGetter(Answer.Symbol::sign),
            DOTS.optionalFieldOf("dots", 0).forGetter(Answer.Symbol::dots),
            Codec.string(0, LONGEST_NAME).optionalFieldOf("name", "").forGetter(said -> said.sign() == Sign.CIPHER ? "" : said.matter()),
            COPY.optionalFieldOf("cipher").forGetter(said -> said.sign() == Sign.CIPHER ? Optional.of(said.matter()) : Optional.empty())
    ).apply(symbol, (sign, dots, name, copy) -> new Answer.Symbol(sign, dots, copy.orElse(name))));
    private static final MapCodec<Answer.Gathered> GATHERED = RecordCodecBuilder.mapCodec(gathered -> gathered.group(
            DOTS.fieldOf("dots").forGetter(Answer.Gathered::dots),
            TURN.fieldOf("from").forGetter(Answer.Gathered::from),
            TURN.fieldOf("to").forGetter(Answer.Gathered::to)).apply(gathered, Answer.Gathered::new));
    private static final MapCodec<Answer.Along> ALONG = RecordCodecBuilder.<Chord>mapCodec(chord -> chord.group(
            Codec.intRange(0, 12).optionalFieldOf("corners", 0).forGetter(Chord::corners),
            Codec.DOUBLE.optionalFieldOf("first", 0.0D).forGetter(Chord::first),
            Codec.DOUBLE.optionalFieldOf("start", 0.0D).forGetter(Chord::from),
            Codec.DOUBLE.fieldOf("step").forGetter(Chord::step),
            Codec.BOOL.optionalFieldOf("each", false).forGetter(Chord::each),
            Codec.BOOL.optionalFieldOf("refined", false).forGetter(Chord::refined)).apply(chord, Chord::new))
            .validate(chord -> chord.valid() ? DataResult.success(chord) : DataResult.error(() -> "No chord of a path")).xmap(Answer.Along::new, Answer.Along::chord);
    private static final Codec<Spot> SPOT = RecordCodecBuilder.create(spot -> spot.group(Codec.DOUBLE.fieldOf("x").forGetter(Spot::x), Codec.DOUBLE.fieldOf("z").forGetter(Spot::z)).apply(spot, Spot::new));
    private static final MapCodec<Answer.Summed> SUMMED = RecordCodecBuilder.<PlaceRead>mapCodec(read -> read.group(
            SIGN.fieldOf("of").forGetter(PlaceRead::what),
            SPOT.fieldOf("from").forGetter(PlaceRead::from),
            SPOT.fieldOf("to").forGetter(PlaceRead::to)).apply(read, PlaceRead::new))
            .validate(read -> read.valid() ? DataResult.success(read) : DataResult.error(() -> "No line to read the place along")).xmap(Answer.Summed::new, Answer.Summed::read);
    /** A figure on a corner of another one, which has no smaller one inside. */
    private static final MapCodec<Answer.Inner> INNER = RecordCodecBuilder.mapCodec(inner -> inner.group(
            Codec.lazyInitialized(() -> phrase(false)).fieldOf("phrase").forGetter(Answer.Inner::phrase)).apply(inner, Answer.Inner::new));

    private static final Codec<Integer> LOTS = Codec.intRange(1, Mark.MOST_DOTS);
    private static final Codec<Integer> FIGURE = Codec.intRange(0, CircleReading.MAX_PHRASES - 1);
    private static final Codec<Luck.Chance> CHANCE = RecordCodecBuilder.<Luck.Chance>create(chance -> chance.group(
            FIGURE.listOf(0, 1).optionalFieldOf("figures", List.of()).forGetter(Luck.Chance::figures),
            LOTS.fieldOf("times").forGetter(Luck.Chance::times),
            LOTS.fieldOf("in").forGetter(Luck.Chance::of)).apply(chance, Luck.Chance::new));
    private static final Codec<Luck.Choice> CHOICE = RecordCodecBuilder.<Luck.Choice>create(choice -> choice.group(
            FIGURE.fieldOf("one").forGetter(Luck.Choice::one),
            LOTS.fieldOf("weight").forGetter(Luck.Choice::weight),
            FIGURE.fieldOf("other").forGetter(Luck.Choice::other),
            LOTS.fieldOf("other_weight").forGetter(Luck.Choice::otherWeight)).apply(choice, Luck.Choice::new));
    private static final Codec<Luck> LUCK = RecordCodecBuilder.<Luck>create(luck -> luck.group(
            CHANCE.listOf(0, Luck.MOST_LINES).optionalFieldOf("chances", List.of()).forGetter(Luck::chances),
            CHOICE.listOf(0, Luck.MOST_LINES).optionalFieldOf("choices", List.of()).forGetter(Luck::choices)).apply(luck, Luck::new));

    private static final Codec<ChalkFunction> BODY = Codec.STRING.partialDispatch(TYPE, function -> DataResult.success(CIRCLE), type -> type.equals(CIRCLE)
            ? DataResult.success(RecordCodecBuilder.<ChalkFunction>mapCodec(circle -> circle.group(
                    phrase(true).listOf(1, CircleReading.MAX_PHRASES).fieldOf("phrases").forGetter(ChalkFunction::phrases),
                    FRAME.listOf(0, 8).optionalFieldOf("figures", List.of()).forGetter(ChalkFunction::frames),
                    RADIUS.optionalFieldOf("until", 0.0D).forGetter(ChalkFunction::until),
                    RADIUS.optionalFieldOf("from", 0.0D).forGetter(ChalkFunction::from),
                    DOTS.xmap(Notice::new, Notice::delay).optionalFieldOf("notice").forGetter(ChalkFunction::notice),
                    COPY.optionalFieldOf("cipher", "").forGetter(ChalkFunction::call),
                    LUCK.optionalFieldOf("luck", Luck.NONE).forGetter(ChalkFunction::luck)).apply(circle, ChalkFunction::new)))
            : unknown(type));
    /** Only what the reader of chalk allows. */
    public static final Codec<ChalkFunction> CODEC = BODY.validate(function -> function.plain().withoutFiles().fits() ? DataResult.success(function)
            : DataResult.error(() -> "Chalk cannot say this function"));

    private FunctionCodec() {
    }

    private static Codec<Answer> answer(boolean outer) {
        return Codec.STRING.partialDispatch(TYPE, answer -> DataResult.success(switch (answer) {
            case Answer.Usual usual -> "usual";
            case Answer.Symbol symbol -> "symbol";
            case Answer.Gathered gathered -> "gathered";
            case Answer.Inner inner -> "measure";
            case Answer.Along along -> "chord";
            case Answer.Summed summed -> "sum";
        }), type -> switch (type) {
            case "usual" -> DataResult.success(MapCodec.unit(new Answer.Usual()));
            case "symbol" -> DataResult.success(SYMBOL);
            case "gathered" -> DataResult.success(GATHERED);
            case "chord" -> DataResult.success(ALONG);
            case "sum" -> DataResult.success(SUMMED);
            case "measure" -> outer ? DataResult.success(INNER) : unknown(type);
            default -> unknown(type);
        });
    }

    private record Told(Kind kind, Map<Question, Answer> answers, Optional<Sign> becomes, ChalkColor color) {
        private static Told of(Phrase phrase) {
            Map<Question, Answer> answers = new LinkedHashMap<>();
            phrase.kind().questions().stream().filter(question -> !(phrase.answer(question) instanceof Answer.Usual)).forEach(question -> answers.put(question, phrase.answer(question)));
            return new Told(phrase.kind(), answers, Optional.ofNullable(phrase.becomes()), phrase.color());
        }

        private DataResult<Phrase> read() {
            if (!kind.questions().containsAll(answers.keySet())) {
                return DataResult.error(() -> "A " + id(kind) + " does not ask all of " + answers.keySet());
            }
            return DataResult.success(new Phrase(kind, Spot.CENTER, kind.questions().stream().map(question -> answers.getOrDefault(question, new Answer.Usual())).toList(),
                    becomes.orElse(null), color));
        }
    }

    private static Codec<Phrase> phrase(boolean outer) {
        return RecordCodecBuilder.<Told>create(phrase -> phrase.group(
                KIND.fieldOf("does").forGetter(Told::kind),
                Codec.unboundedMap(QUESTION, answer(outer)).fieldOf("answers").forGetter(Told::answers),
                SIGN.optionalFieldOf("becomes").forGetter(Told::becomes),
                COLOR.optionalFieldOf("chalk", ChalkColor.WHITE).forGetter(Told::color)).apply(phrase, Told::new)).comapFlatMap(Told::read, Told::of);
    }

    private static <T> DataResult<T> unknown(String type) {
        return DataResult.error(() -> "Unknown type of node: " + type);
    }

    private static <T> Codec<T> named(String what, Function<String, Optional<T>> find, Function<T, String> id) {
        return Codec.STRING.comapFlatMap(name -> find.apply(name).map(DataResult::success).orElseGet(() -> DataResult.error(() -> "Unknown " + what + ": " + name)), id);
    }

    private static <T extends Enum<T>> Optional<T> find(T[] all, String id) {
        return Arrays.stream(all).filter(one -> id(one).equals(id)).findFirst();
    }

    private static String id(Enum<?> one) {
        return one.name().toLowerCase(Locale.ROOT);
    }
}
