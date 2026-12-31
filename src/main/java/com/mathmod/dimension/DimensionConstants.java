package com.mathmod.dimension;

import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;
import com.mathmod.runes.RuneAspect;
import com.mathmod.runes.RuneDefinition;
import com.mathmod.runes.RuneRegistry;
import java.util.Collection;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * How magic behaves in one dimension (W0 §2). It scales reach, both
 * written and limit, says which magic is stronger or weaker there, and names the aspects that
 * cannot be sustained there.
 *
 * @param dimensionId    dimension the values apply to, also when they were inherited
 * @param magnitudeScale how many times as strong all magic is
 * @param strengths      the same for one aspect, on top of it
 */
public record DimensionConstants(String dimensionId, double rangeScale, Set<RuneAspect> blockedAspects, double magnitudeScale, Map<RuneAspect, Double> strengths) {
    public static final String OVERWORLD = "minecraft:overworld";
    public static final double MIN_RANGE_SCALE = 0.1D;
    public static final double MAX_RANGE_SCALE = 4.0D;
    public static final double MIN_STRENGTH = 0.1D;
    public static final double MAX_STRENGTH = 4.0D;

    private static final Codec<RuneAspect> ASPECT = Codec.STRING.xmap(RuneAspect::byId, RuneAspect::id);
    public static final Codec<DimensionConstants> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("dimension").forGetter(DimensionConstants::dimensionId),
            Codec.DOUBLE.fieldOf("range_scale").forGetter(DimensionConstants::rangeScale),
            ASPECT.listOf().fieldOf("blocked_aspects").forGetter(constants -> List.copyOf(constants.blockedAspects())),
            Codec.DOUBLE.fieldOf("magnitude_scale").forGetter(DimensionConstants::magnitudeScale),
            Codec.unboundedMap(ASPECT, Codec.DOUBLE).fieldOf("strengths").forGetter(DimensionConstants::strengths)
    ).apply(instance, (dimension, scale, blocked, magnitude, strengths) -> new DimensionConstants(dimension, scale, Set.copyOf(blocked), magnitude, strengths)));

    public DimensionConstants {
        if (!Double.isFinite(rangeScale) || rangeScale < MIN_RANGE_SCALE || rangeScale > MAX_RANGE_SCALE) {
            throw new IllegalArgumentException(
                    "range_scale must be between " + MIN_RANGE_SCALE + " and " + MAX_RANGE_SCALE + ", got " + rangeScale);
        }
        EnumSet<RuneAspect> aspects = EnumSet.noneOf(RuneAspect.class);
        aspects.addAll(blockedAspects);
        blockedAspects = Collections.unmodifiableSet(aspects);
        checkStrength("magnitude_scale", magnitudeScale);
        strengths.forEach((aspect, times) -> checkStrength(aspect.id(), times));
        Map<RuneAspect, Double> ordered = new EnumMap<>(RuneAspect.class);
        ordered.putAll(strengths);
        strengths = Collections.unmodifiableMap(ordered);
    }

    public DimensionConstants(String dimensionId, double rangeScale, Set<RuneAspect> blockedAspects) {
        this(dimensionId, rangeScale, blockedAspects, 1.0D, Map.of());
    }

    private static void checkStrength(String name, double times) {
        if (!Double.isFinite(times) || times < MIN_STRENGTH || times > MAX_STRENGTH) {
            throw new IllegalArgumentException(name + " must be between " + MIN_STRENGTH + " and " + MAX_STRENGTH + ", got " + times);
        }
    }

    public static DimensionConstants neutral(String dimensionId) {
        return new DimensionConstants(dimensionId, 1.0D, Set.of());
    }

    public DimensionConstants in(String otherDimensionId) {
        return new DimensionConstants(otherDimensionId, rangeScale, blockedAspects, magnitudeScale, strengths);
    }

    /** The same rules with another reach. */
    public DimensionConstants reaching(double otherRangeScale) {
        return new DimensionConstants(dimensionId, Math.clamp(otherRangeScale, MIN_RANGE_SCALE, MAX_RANGE_SCALE), blockedAspects, magnitudeScale, strengths);
    }

    /** How many times as strong magic of these aspects is here. It changes no price, and no limit of the server. */
    public double strength(Collection<RuneAspect> aspects) {
        double times = magnitudeScale;
        for (RuneAspect aspect : aspects) {
            times *= strengths.getOrDefault(aspect, 1.0D);
        }
        return Math.clamp(times, MIN_STRENGTH, MAX_STRENGTH);
    }

    /** The aspects of a proof that are stronger or weaker here, and how many times. */
    public Map<RuneAspect, Double> strengthsFor(ProgramGraph graph, RuneRegistry registry) {
        Map<RuneAspect, Double> changed = new EnumMap<>(RuneAspect.class);
        for (RuneAspect aspect : RuneAspect.of(graph, registry)) {
            double times = strength(Set.of(aspect));
            if (times != 1.0D) {
                changed.put(aspect, times);
            }
        }
        return changed;
    }

    public boolean isNeutral() {
        return rangeScale == 1.0D && blockedAspects.isEmpty() && magnitudeScale == 1.0D && strengths.isEmpty();
    }

    /** The reach limit in force here. Every reader of a scaled limit goes through this method. */
    public double limit(RangeEnvelope envelope) {
        return Math.min(envelope.ceiling(), envelope.base() * rangeScale);
    }

    /**
     * What a value written in a proof asks for here, before the limit. This is the only place that
     * multiplies it, and each rune that reads a reach calls it once.
     */
    public double asked(RangeEnvelope envelope, double written) {
        return envelope.scalesWritten() ? written * rangeScale : written;
    }

    /** The limits this proof is subject to, already scaled for the dimension. */
    public Map<RangeEnvelope, Double> limitsFor(ProgramGraph graph, RuneRegistry registry) {
        Map<RangeEnvelope, Double> limits = new EnumMap<>(RangeEnvelope.class);
        for (ProgramNode node : graph.nodes()) {
            String executorKey = registry.find(node.runeId()).map(RuneDefinition::executorKey).orElse("");
            for (RangeEnvelope envelope : RangeEnvelope.values()) {
                if (envelope.appliesTo(executorKey)) {
                    limits.put(envelope, limit(envelope));
                }
            }
        }
        return limits;
    }

    /** First step of the proof that this dimension forbids. */
    public Optional<BlockedRune> firstBlocked(ProgramGraph graph, RuneRegistry registry) {
        if (blockedAspects.isEmpty()) {
            return Optional.empty();
        }
        for (ProgramNode node : graph.nodes()) {
            Set<RuneAspect> aspects = registry.find(node.runeId()).map(RuneDefinition::aspects).orElse(Set.of());
            for (RuneAspect aspect : blockedAspects) {
                if (aspects.contains(aspect)) {
                    return Optional.of(new BlockedRune(node.id(), node.runeId(), aspect));
                }
            }
        }
        return Optional.empty();
    }

    public record BlockedRune(String nodeId, String runeId, RuneAspect aspect) {
    }
}
