package com.mathmod.place;

import com.mathmod.language.RuneTypeExpression;
import com.mathmod.runes.RuneType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;

/** The types of the values of a place: the ones of the language, saved as a tree. Today a value has a single leaf. */
public final class PlaceTypes {
    public static final RuneTypeExpression POINT = RuneTypeExpression.value(RuneType.BLOCK_POS);
    /** The types that a value can have. */
    public static final List<RuneTypeExpression> KNOWN = List.of(POINT);
    private static final String LEAF = "value";
    private static final String FUNCTION = "function";
    /** With the same words as the source of a program. Another kind of branch only adds a case. */
    public static final Codec<RuneTypeExpression> CODEC = Codec.recursive("place type", type -> Codec.STRING.partialDispatch("kind",
            written -> DataResult.success(written instanceof RuneTypeExpression.ValueType ? LEAF : FUNCTION), kind -> kind(kind, type)));

    private PlaceTypes() {
    }

    private static DataResult<MapCodec<? extends RuneTypeExpression>> kind(String kind, Codec<RuneTypeExpression> type) {
        return switch (kind) {
            case LEAF -> DataResult.success(RuneType.CODEC.fieldOf("rune_type").xmap(RuneTypeExpression.ValueType::new, RuneTypeExpression.ValueType::type));
            case FUNCTION -> DataResult.success(RecordCodecBuilder.<RuneTypeExpression.FunctionType>mapCodec(function -> function.group(
                    type.fieldOf("parameter_type").forGetter(RuneTypeExpression.FunctionType::parameterType),
                    type.fieldOf("result_type").forGetter(RuneTypeExpression.FunctionType::resultType)).apply(function, RuneTypeExpression.FunctionType::new)));
            default -> DataResult.error(() -> "Unknown kind of type: " + kind);
        };
    }

    /** The name of a type in {@link #KNOWN}. */
    public static String translationKey(RuneTypeExpression type) {
        return "place_value.mathmod.type." + (type.equals(POINT) ? "point" : "other");
    }
}
