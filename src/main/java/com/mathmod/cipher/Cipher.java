package com.mathmod.cipher;

import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.PlaceGlyph;
import com.mathmod.language.RuneTypeExpression;
import com.mathmod.place.PlaceTypes;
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
 * @param gaps     what it still asks for. This version makes none
 * @param function what it says, with every question by itself
 */
public record Cipher(String id, String name, String author, Optional<CipherPixels> drawn, List<Gap> gaps, ChalkFunction function) {
    public static final int VERSION = 1;
    private static final int MOST_LETTERS_OF_ID = 64;
    private static final Codec<String> NAME = Codec.STRING.comapFlatMap(name -> PlaceGlyph.clean(name).equals(name) && !name.isEmpty()
            ? DataResult.success(name) : DataResult.error(() -> "Not a name of a Cipher: " + name), name -> name);

    /** A question that whoever uses the Cipher answers. @param type as a tree, so that one kind can be about another */
    public record Gap(String name, RuneTypeExpression type) {
        private static final Codec<Gap> CODEC = RecordCodecBuilder.create(gap -> gap.group(
                NAME.fieldOf("name").forGetter(Gap::name), PlaceTypes.CODEC.fieldOf("type").forGetter(Gap::type)).apply(gap, Gap::new));
    }

    private static final Codec<Integer> KNOWN_VERSION = Codec.INT.validate(version -> version == VERSION ? DataResult.success(version)
            : DataResult.error(() -> "A Cipher of version " + version));
    /** The way it looks is a node with a type too. */
    private static final Codec<Optional<CipherPixels>> LOOK = Codec.STRING.partialDispatch("type", look -> DataResult.success(look.isPresent() ? "drawn" : "built"), type -> switch (type) {
        case "drawn" -> DataResult.success(CipherPixels.CODEC.fieldOf("pixels").xmap(Optional::of, Optional::orElseThrow));
        case "built" -> DataResult.success(com.mojang.serialization.MapCodec.unit(Optional.<CipherPixels>empty()));
        default -> DataResult.error(() -> "Unknown look of a Cipher: " + type);
    });
    public static final Codec<Cipher> CODEC = RecordCodecBuilder.create(cipher -> cipher.group(
            KNOWN_VERSION.fieldOf("version").forGetter(any -> VERSION),
            Codec.string(1, MOST_LETTERS_OF_ID).fieldOf("id").forGetter(Cipher::id),
            NAME.fieldOf("name").forGetter(Cipher::name),
            Codec.string(0, MOST_LETTERS_OF_ID).optionalFieldOf("author", "").forGetter(Cipher::author),
            LOOK.fieldOf("look").forGetter(Cipher::drawn),
            // Nothing in this version fills a gap, so one that asks is kept and not read.
            Gap.CODEC.listOf(0, 0).optionalFieldOf("gaps", List.of()).forGetter(Cipher::gaps),
            FunctionCodec.CODEC.fieldOf("function").forGetter(Cipher::function)
    ).apply(cipher, (version, id, name, author, drawn, gaps, function) -> new Cipher(id, name, author, drawn, gaps, function)));

    public Cipher {
        gaps = List.copyOf(gaps);
    }

    /** The same one under another name and symbol. */
    public Cipher looking(String next, Optional<CipherPixels> pixels) {
        return new Cipher(id, next, author, pixels, gaps, function);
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
            Phrase said = function.phrases().get(i);
            phrases.add(new Phrase(said.kind(), plain.phrases().get(i).center(), said.answers(), said.becomes(), said.color(), byHand));
        }
        return new CircleReading(List.copyOf(phrases), plain.frames(), plain.until(), plain.from(), plain.trouble(), plain.slice(), plain.notice());
    }

    /** True for the same circle in any size, which is how one that is not drawn in pixels is known. */
    public boolean isLike(ChalkFunction other) {
        return proportions(function.plain()).equals(proportions(other.plain()));
    }

    private static ChalkFunction proportions(ChalkFunction function) {
        double whole = function.until();
        return whole == 0.0D ? function : new ChalkFunction(function.phrases(), function.frames(), 1.0D, Math.round(function.from() / whole * 100.0D) / 100.0D, function.notice());
    }

    /** True when some of it is in dyed chalk, which pays for a part of it. */
    public boolean dyed() {
        return function.phrases().stream().anyMatch(phrase -> phrase.dyes().stream().anyMatch(color -> color != ChalkColor.WHITE));
    }
}
