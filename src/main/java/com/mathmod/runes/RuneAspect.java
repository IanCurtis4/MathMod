package com.mathmod.runes;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * What kind of magic a rune is, independent of what it costs.
 *
 * <p>Each rune declares its aspects in its {@link RuneDefinition}. Nothing reads them during
 * execution yet: dimensional constants (plan step E3) will block or amplify a proof by aspect.
 */
public enum RuneAspect {
    AQUATIC,
    IGNEOUS,
    VITAL,
    SPATIAL,
    UMBRAL,
    KINETIC,
    SENSORY,
    METAMAGIC;

    /** Stable id used by packs and, later, by dimension profiles. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String translationKey() {
        return "aspect.mathmod." + id();
    }

    public static RuneAspect byId(String id) {
        String key = id == null ? "" : id.trim();
        for (RuneAspect aspect : values()) {
            if (aspect.id().equals(key)) {
                return aspect;
            }
        }
        throw new IllegalArgumentException("Unknown aspect '" + key + "'; known aspects: "
                + Arrays.stream(values()).map(RuneAspect::id).collect(Collectors.joining(", ")));
    }

    /** Every aspect used by a proof. Nodes whose rune is not registered contribute nothing. */
    public static Set<RuneAspect> of(ProgramGraph graph, RuneRegistry registry) {
        EnumSet<RuneAspect> aspects = EnumSet.noneOf(RuneAspect.class);
        for (ProgramNode node : graph.nodes()) {
            registry.find(node.runeId()).ifPresent(definition -> aspects.addAll(definition.aspects()));
        }
        return Collections.unmodifiableSet(aspects);
    }

    static Set<RuneAspect> orderedCopy(Collection<RuneAspect> aspects) {
        EnumSet<RuneAspect> copy = EnumSet.noneOf(RuneAspect.class);
        copy.addAll(aspects);
        return Collections.unmodifiableSet(copy);
    }
}
