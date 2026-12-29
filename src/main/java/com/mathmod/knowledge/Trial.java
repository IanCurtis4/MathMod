package com.mathmod.knowledge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * One time that a magic worked: what was around it, and what came of it.
 *
 * @param what  the drawing, without all that {@code place} says about it
 * @param place what may change from one time to the next, by its name
 * @param seen  what came of it, by its name
 */
public record Trial(String what, Map<String, String> place, Map<String, String> seen) {
    private static final Codec<Map<String, String>> VALUES = Codec.unboundedMap(Codec.string(1, 32), Codec.string(0, 128));
    public static final Codec<Trial> CODEC = RecordCodecBuilder.create(trial -> trial.group(
            Codec.string(1, 64).fieldOf("what").forGetter(Trial::what),
            VALUES.fieldOf("place").forGetter(Trial::place),
            VALUES.fieldOf("seen").forGetter(Trial::seen)
    ).apply(trial, Trial::new));

    public Trial {
        place = Map.copyOf(new TreeMap<>(place));
        seen = Map.copyOf(new TreeMap<>(seen));
    }

    /** The one thing that is not as it was then, in the same drawing. Nothing when it is more than one, because then nobody knows which of them did it. */
    public Optional<String> changed(Trial before) {
        if (!what.equals(before.what)) {
            return Optional.empty();
        }
        TreeSet<String> names = new TreeSet<>(place.keySet());
        names.addAll(before.place.keySet());
        names.removeIf(name -> Objects.equals(place.get(name), before.place.get(name)));
        return names.size() == 1 ? Optional.of(names.first()) : Optional.empty();
    }
}
