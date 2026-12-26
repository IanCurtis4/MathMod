package com.mathmod.place;

import com.mathmod.drawing.PlaceGlyph;
import com.mathmod.language.RuneTypeExpression;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * Something that a place knows by a name. It is saved with its whole type, as {@link PlaceTypes} writes it, and with the kind
 * of thing that stands behind it. So a later kind may be a function, and an older world still says what each value is.
 *
 * @param name only a label, as {@link PlaceGlyph#clean} leaves it
 */
public record PlaceValue(String name, Held held) {
    private static final Codec<String> NAME = Codec.STRING.comapFlatMap(name -> PlaceGlyph.clean(name).equals(name) && !name.isEmpty()
            ? DataResult.success(name) : DataResult.error(() -> "Not a name of a place value: " + name), name -> name);
    public static final Codec<PlaceValue> CODEC = RecordCodecBuilder.<Typed>create(value -> value.group(
            NAME.fieldOf("name").forGetter(Typed::name),
            PlaceTypes.CODEC.fieldOf("type").forGetter(Typed::type),
            Held.CODEC.fieldOf("value").forGetter(Typed::held)).apply(value, Typed::new)).comapFlatMap(Typed::checked, Typed::of);

    public RuneTypeExpression type() {
        return held.type();
    }

    /** What stands behind the name. It never changes. */
    public sealed interface Held {
        Codec<Held> CODEC = Codec.STRING.partialDispatch("kind", held -> DataResult.success(held.kind()), kind -> kind.equals(Point.KIND)
                ? DataResult.success(Point.CODEC) : DataResult.error(() -> "Unknown kind of place value: " + kind));

        String kind();

        RuneTypeExpression type();
    }

    /** Three numbers and the dimension that they count in. */
    public record Point(BlockPos at, ResourceKey<Level> dimension) implements Held {
        private static final String KIND = "point";
        private static final MapCodec<Point> CODEC = RecordCodecBuilder.mapCodec(point -> point.group(
                BlockPos.CODEC.fieldOf("at").forGetter(Point::at),
                ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(Point::dimension)).apply(point, Point::new));

        @Override
        public String kind() {
            return KIND;
        }

        @Override
        public RuneTypeExpression type() {
            return PlaceTypes.POINT;
        }
    }

    /** As it is saved. */
    private record Typed(String name, RuneTypeExpression type, Held held) {
        private static Typed of(PlaceValue value) {
            return new Typed(value.name, value.type(), value.held);
        }

        private DataResult<PlaceValue> checked() {
            return type.equals(held.type()) ? DataResult.success(new PlaceValue(name, held)) : DataResult.error(() -> "A " + held.kind() + " is no " + type);
        }
    }
}
