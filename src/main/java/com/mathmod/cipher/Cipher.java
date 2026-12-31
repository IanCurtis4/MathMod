package com.mathmod.cipher;

import com.mathmod.drawing.Mark;
import java.util.function.ToIntFunction;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.PlaceGlyph;
import com.mathmod.drawing.Sign;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A symbol that stands for a whole circle.
 *
 * @param id       the same in every copy, also after its owner drew another symbol for it
 * @param name     only a label, as {@link PlaceGlyph#clean} leaves it
 * @param author   the name of who made it
 * @param drawn    its pixels, or empty for one that looks like its own circle. Whoever reads chalk understands that one
 * @param gaps     what whoever writes it answers again
 * @param function what it says, with every question by itself
 */
public record Cipher(String id, String name, String author, Optional<CipherPixels> drawn, List<Gap> gaps, ChalkFunction function) {
    public static final int VERSION = 1;
    static final int MOST_LETTERS_OF_ID = 64;
    private static final Codec<String> NAME = Codec.STRING.comapFlatMap(name -> PlaceGlyph.clean(name).equals(name) && !name.isEmpty()
            ? DataResult.success(name) : DataResult.error(() -> "Not a name of a Cipher: " + name), name -> name);

    private static final Codec<Integer> KNOWN_VERSION = Codec.INT.validate(version -> version == VERSION ? DataResult.success(version)
            : DataResult.error(() -> "A Cipher of version " + version));
    /** The way it looks is a node with a type too. */
    private static final Codec<Optional<CipherPixels>> LOOK = Codec.STRING.partialDispatch("type", look -> DataResult.success(look.isPresent() ? "drawn" : "built"), type -> switch (type) {
        case "drawn" -> DataResult.success(CipherPixels.CODEC.fieldOf("pixels").xmap(Optional::of, Optional::orElseThrow));
        case "built" -> DataResult.success(com.mojang.serialization.MapCodec.unit(Optional.<CipherPixels>empty()));
        default -> DataResult.error(() -> "Unknown look of a Cipher: " + type);
    });
    public static final Codec<Cipher> CODEC = RecordCodecBuilder.<Cipher>create(cipher -> cipher.group(
            KNOWN_VERSION.fieldOf("version").forGetter(any -> VERSION),
            Codec.string(1, MOST_LETTERS_OF_ID).fieldOf("id").forGetter(Cipher::id),
            NAME.fieldOf("name").forGetter(Cipher::name),
            Codec.string(0, MOST_LETTERS_OF_ID).optionalFieldOf("author", "").forGetter(Cipher::author),
            LOOK.fieldOf("look").forGetter(Cipher::drawn),
            Gap.CODEC.listOf(0, CipherLimits.MOST_GAPS_EVER).optionalFieldOf("gaps", List.of()).forGetter(Cipher::gaps),
            FunctionCodec.CODEC.fieldOf("function").forGetter(Cipher::function)
    ).apply(cipher, (version, id, name, author, drawn, gaps, function) -> new Cipher(id, name, author, drawn, gaps, function))).validate(cipher -> cipher.gapsFit()
            ? DataResult.success(cipher) : DataResult.error(() -> "A gap of a Cipher is no question of its circle"));

    public Cipher {
        gaps = List.copyOf(gaps);
    }

    /** The same one under another name and symbol. */
    public Cipher looking(String next, Optional<CipherPixels> pixels, List<Gap> open) {
        return new Cipher(id, next, author, pixels, open, function);
    }

    /** The same one in the words of a language. */
    public Cipher called(String next, String maker) {
        return new Cipher(id, next, maker, drawn, gaps, function);
    }

    private boolean gapsFit() {
        return gaps.stream().distinct().count() == gaps.size() && Gap.of(function.plain().withoutFiles()).containsAll(gaps);
    }

    /** With other answers in its gaps, in their order. What does not go in changes nothing. */
    public Cipher filled(List<Phrase.Answer.Symbol> fills) {
        ChalkFunction next = function;
        for (int i = 0; i < Math.min(gaps.size(), fills.size()); i++) {
            if (gaps.get(i).takes(next, fills.get(i))) {
                next = next.with(gaps.get(i).slot(), fills.get(i));
            }
        }
        return new Cipher(id, name, author, drawn, gaps, next);
    }

    /** The same symbol and circle after so many quarters of a turn, clockwise. */
    public Cipher turned(int quarters) {
        return Math.floorMod(quarters, 4) == 0 ? this : new Cipher(id, name, author, drawn.map(pixels -> pixels.turned(quarters)), gaps, function.turned(quarters));
    }

    /** What its gaps have now. */
    public List<Phrase.Answer.Symbol> fills() {
        return gaps.stream().map(gap -> gap.answer(function)).toList();
    }

    /** True for one that always counts and does nothing else, so it can say how much in another circle. */
    public boolean counts() {
        return function.luck().sure() && function.phrases().stream().allMatch(phrase -> phrase.kind() == Phrase.Kind.MEASURE && phrase.becomes() == Sign.SIGNAL);
    }

    /** True for one that counts and leaves one number open. What fills it in decides what it counts to. */
    public boolean isFunction() {
        return counts() && gaps.size() == 1 && gaps.getFirst().isNumber();
    }

    /** What it counts to when a value from 0 to 8 fills its gap. @param counted how much a Cipher without gaps counts */
    public int of(int value, ToIntFunction<Cipher> counted) {
        // Nobody can draw 0 dots, and nothing of something is nothing.
        return value <= 0 ? 0 : counted.applyAsInt(with(value));
    }

    /** With this many dots in its only gap. @param value 1 or more */
    public Cipher with(int value) {
        return gaps.isEmpty() ? this : filled(List.of(new Phrase.Answer.Symbol(gaps.getFirst().answer(function).sign(), Math.min(value, Mark.MOST_DOTS))));
    }

    /** True for one that does something and tells nobody, so it can stand in the middle of another circle. */
    public boolean acts() {
        return function.notice().isEmpty() && function.phrases().stream().noneMatch(phrase -> phrase.kind() == Phrase.Kind.MEASURE || phrase.kind() == Phrase.Kind.CARRY || phrase.sealsBlocks());
    }

    /**
     * True for one that can act on each creature of a list: it pushes or gives states, and leaves at most one number open.
     * Defensive alchemy stays out, because its proof cannot be joined to others.
     */
    public boolean actsOnEach() {
        return acts() && gaps.size() <= 1 && gaps.stream().allMatch(Gap::isNumber) && reading(false).found() && reading(false).phrases().stream()
                .allMatch(phrase -> phrase.kind() == Phrase.Kind.PUSH || phrase.kind() == Phrase.Kind.KEEP && !phrase.state().defends());
    }

    /** False when a state in it is not for those who signed a Roll, or only for them. @param people true for a list of people */
    public boolean suits(boolean people) {
        return reading(false).phrases().stream().filter(phrase -> phrase.kind() == Phrase.Kind.KEEP)
                .noneMatch(phrase -> people ? phrase.given().harms() : phrase.state().needsSelf());
    }

    /** Its circle, as ruler and compass draw it in white. */
    public ChalkDrawing circle() {
        return function.drawing();
    }

    /**
     * What an Anchor reads in its place: the same as in the circle that it was made from, chalk colours too.
     *
     * @param byHand true for one that was drawn pixel by pixel
     */
    public CircleReading reading(boolean byHand) {
        CircleReading plain = CircleReading.of(circle());
        List<Phrase> phrases = new ArrayList<>();
        for (int i = 0; i < plain.phrases().size(); i++) {
            // Those of a Cipher in its middle come after its own.
            Phrase said = i < function.phrases().size() ? function.phrases().get(i) : plain.phrases().get(i);
            phrases.add(new Phrase(said.kind(), plain.phrases().get(i).center(), said.answers(), said.becomes(), said.color(), byHand && i < function.phrases().size()));
        }
        return new CircleReading(List.copyOf(phrases), plain.frames(), plain.until(), plain.from(), plain.trouble(), plain.slice(), plain.notice(), plain.call(), null, plain.luck());
    }

    /** True for the same circle in any size, which is how one that is not drawn in pixels is known. */
    public boolean isLike(ChalkFunction other) {
        return proportions(function.plain()).equals(proportions(other.plain()));
    }

    private static ChalkFunction proportions(ChalkFunction function) {
        double whole = function.until();
        return whole == 0.0D ? function : new ChalkFunction(function.phrases(), function.frames(), 1.0D, Math.round(function.from() / whole * 100.0D) / 100.0D, function.notice(), function.call(), function.luck());
    }

    /** True when some of it is in dyed chalk, which pays for a part of it. */
    public boolean dyed() {
        return function.phrases().stream().anyMatch(phrase -> phrase.dyes().stream().anyMatch(color -> color != ChalkColor.WHITE));
    }
}
