package com.mathmod.cipher;

import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.ChalkFunction.Ask;
import com.mathmod.drawing.ChalkFunction.Choice;
import com.mathmod.drawing.ChalkFunction.Slot;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.drawing.Sign;
import com.mathmod.language.RuneTypeExpression;
import com.mathmod.place.PlaceTypes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * A question of a Cipher that whoever writes it answers. Until then the answer of its circle counts.
 *
 * @param phrase the number of the phrase that asks
 * @param inner  true inside of the measure that says how much
 * @param type   what goes in, as a tree, so that one kind can be about another
 */
public record Gap(int phrase, boolean inner, Question question, RuneTypeExpression type) {
    public static final Codec<Gap> CODEC = RecordCodecBuilder.create(gap -> gap.group(
            Codec.intRange(0, 2).fieldOf("phrase").forGetter(Gap::phrase), Codec.BOOL.optionalFieldOf("inner", false).forGetter(Gap::inner),
            FunctionCodec.QUESTION.fieldOf("question").forGetter(Gap::question), PlaceTypes.CODEC.fieldOf("type").forGetter(Gap::type)).apply(gap, Gap::new));

    public Slot slot() {
        return new Slot(Ask.CORNER, phrase, inner, question);
    }

    public boolean isNumber() {
        return type.equals(PlaceTypes.NUMBER);
    }

    /** Every question of a function that can be left open, in the order in which it is told. */
    public static List<Gap> of(ChalkFunction said) {
        // Only white chalk can be written again.
        ChalkFunction function = said.plain();
        return function.slots().stream().filter(slot -> slot.ask() == Ask.CORNER).flatMap(slot -> {
            Answer answer = function.answer(slot);
            RuneTypeExpression type = switch (slot.question()) {
                case WHERE -> answer instanceof Answer.Symbol symbol && symbol.sign() == Sign.TOWARD ? PlaceTypes.POINT : PlaceTypes.DIRECTION;
                case HOW_FAR, HOW_MUCH, LEVEL, HOW_LONG, HOW_MANY, TIMES -> answer instanceof Answer.Usual || answer instanceof Answer.Symbol symbol && symbol.sign().measured() ? PlaceTypes.NUMBER : null;
                default -> null;
            };
            return type == null ? Stream.empty() : Stream.of(new Gap(slot.phrase(), slot.inner(), slot.question(), type));
        }).toList();
    }

    /** What stands there now. For a number without a symbol, the one that says the usual amount. */
    public Answer.Symbol answer(ChalkFunction function) {
        return function.answer(slot()) instanceof Answer.Symbol symbol && (!isNumber() || symbol.dots() > 0) ? symbol : usual(function);
    }

    private Answer.Symbol usual(ChalkFunction function) {
        if (!isNumber()) {
            return new Answer.Symbol(Sign.UP, 0);
        }
        Sign sign = function.answer(slot()) instanceof Answer.Symbol symbol ? symbol.sign() : switch (question) {
            case HOW_MUCH -> Sign.IMPULSE;
            case HOW_LONG -> Sign.TIME;
            default -> Sign.AMOUNT;
        };
        return new Answer.Symbol(sign, question == Question.TIMES ? 1 : question == Question.HOW_MANY ? Mark.MOST_DOTS : ChalkFunction.USUAL_DOTS);
    }

    /** What can go in: every number of dots, or every way and point. A point also goes in where a direction is asked, and not the other way round. */
    public List<Answer.Symbol> choices(ChalkFunction function, List<String> points) {
        if (isNumber()) {
            Sign sign = answer(function).sign();
            return IntStream.rangeClosed(1, Mark.MOST_DOTS).mapToObj(dots -> new Answer.Symbol(sign, dots)).filter(answer -> takes(function, answer)).toList();
        }
        return function.plain().choices(slot(), points).stream().filter(choice -> choice.sign() != null).map(Gap::symbol).filter(answer -> takes(function, answer)).toList();
    }

    private static Answer.Symbol symbol(Choice choice) {
        return new Answer.Symbol(choice.sign(), 0, choice.matter());
    }

    /** The server asks this about what a player sends. */
    public boolean takes(ChalkFunction function, Answer.Symbol answer) {
        boolean typed = isNumber() ? answer.sign() == answer(function).sign() && answer.dots() > 0
                : answer.sign() == Sign.TOWARD || type.equals(PlaceTypes.DIRECTION) && answer.sign().group() == Sign.Group.WHERE && answer.sign() != Sign.CHORD;
        return typed && function.plain().with(slot(), answer).fits();
    }
}
