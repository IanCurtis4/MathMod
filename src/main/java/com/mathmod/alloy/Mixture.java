package com.mathmod.alloy;

import com.mathmod.runes.RuneAspect;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToDoubleFunction;

/**
 * What comes out when materials melt together. There is no list of alloys: every quality is the mean of the parts, and then the
 * bond draws it towards the best of them. The bond is strongest at half of the most entropy there can be. One kind alone has
 * nothing to bond with, and in too many kinds nothing holds on to anything.
 *
 * @param parts clockwise. Their eighths are one whole
 */
public record Mixture(List<Part> parts) {
    public static final int EIGHTHS = 8;
    /** A material gives its aspect to the whole from so many eighths. */
    private static final int ASPECT = 2;

    /** @param kind equal for what is the same material */
    public record Part(String kind, int eighths, Sheet sheet) {
    }

    public Mixture {
        parts = List.copyOf(parts);
        if (parts.stream().mapToInt(Part::eighths).sum() != EIGHTHS || parts.stream().anyMatch(part -> part.eighths() < 1)) {
            throw new IllegalArgumentException("The parts of a mixture are eighths of one whole");
        }
    }

    /** How much there is of each kind. */
    public Map<String, Integer> kinds() {
        Map<String, Integer> kinds = new LinkedHashMap<>();
        parts.forEach(part -> kinds.merge(part.kind(), part.eighths(), Integer::sum));
        return kinds;
    }

    /** From 0 to 8, and not rounded. */
    public double entropy() {
        double bits = kinds().values().stream().mapToDouble(count -> (double) count / EIGHTHS).map(share -> -share * Math.log(share) / Math.log(2.0D)).sum();
        return bits * EIGHTHS / (Math.log(EIGHTHS) / Math.log(2.0D));
    }

    /** True when it looks the same after half a turn. A quarter is half of that, so it is asked by the same. */
    public boolean crystal() {
        List<String> round = new ArrayList<>();
        parts.forEach(part -> {
            for (int i = 0; i < part.eighths(); i++) {
                round.add(part.kind());
            }
        });
        int half = EIGHTHS / 2;
        return round.subList(0, half).equals(round.subList(half, EIGHTHS));
    }

    /**
     * How far the bond draws a quality from the mean to the best.
     *
     * @param most    at half of the most entropy
     * @param crystal how many times as strong it is in a crystal
     */
    public double bond(double most, double crystal) {
        double mixed = entropy() / EIGHTHS;
        return Math.clamp(4.0D * mixed * (1.0D - mixed) * most * (crystal() ? crystal : 1.0D), 0.0D, 1.0D);
    }

    /** What the alloy is like. More weight and more brittleness are not better, so nothing draws these. */
    public Sheet sheet(double most, double crystal) {
        double bond = bond(most, crystal);
        return new Sheet(mean(Sheet::density), drawn(Sheet::strength, bond), mean(Sheet::brittleness), drawn(Sheet::elasticity, bond), drawn(Sheet::heat, bond), drawn(Sheet::magic, bond),
                aspects().stream().findFirst(), color());
    }

    /** The aspects of whatever is a quarter of it or more, the largest part first. */
    public List<RuneAspect> aspects() {
        Map<RuneAspect, Integer> shares = new LinkedHashMap<>();
        parts.forEach(part -> part.sheet().aspect().ifPresent(aspect -> shares.merge(aspect, part.eighths(), Integer::sum)));
        Set<RuneAspect> enough = EnumSet.noneOf(RuneAspect.class);
        shares.forEach((aspect, share) -> {
            if (share >= ASPECT) {
                enough.add(aspect);
            }
        });
        return enough.stream().sorted((one, other) -> shares.get(other) - shares.get(one)).toList();
    }

    private double mean(ToDoubleFunction<Sheet> quality) {
        return parts.stream().mapToDouble(part -> quality.applyAsDouble(part.sheet()) * part.eighths()).sum() / EIGHTHS;
    }

    private double drawn(ToDoubleFunction<Sheet> quality, double bond) {
        double mean = mean(quality);
        double best = parts.stream().map(Part::sheet).mapToDouble(quality).max().orElseThrow();
        return mean + (best - mean) * bond;
    }

    private int color() {
        int mixed = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int at = shift;
            mixed |= (int) Math.round(mean(sheet -> sheet.color() >> at & 0xFF)) << shift;
        }
        return mixed;
    }
}
