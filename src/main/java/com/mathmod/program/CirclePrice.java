package com.mathmod.program;

import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Luck;
import com.mathmod.drawing.Phrase;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.RuneRegistry;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.IntStream;

/**
 * What a chalk circle takes from the place around it for each use. Every quantity that its proof asks for counts the
 * same: a point is one Remainder. Amethyst pays several points, so amethyst that a rune names is counted as points too.
 *
 * @param quantities what the proof asks for, by quantity
 * @param dyed how many of the points of a quantity may be paid with its own materials, because a figure has its colour
 * @param materials the other things its runes name, by item or tag
 */
public record CirclePrice(int points, Map<String, Integer> quantities, Map<String, Integer> dyed, Map<String, Integer> materials) {
    static final String AMETHYST = "minecraft:amethyst_shard";

    /** Some units of one thing near the Anchor. @param worth the points of one unit, by quantity */
    public record Pile(int units, Map<String, Integer> worth) {
    }

    /**
     * What the materials of dyed figures pay.
     *
     * @param units how many of each pile
     * @param left the points that are still to be paid
     */
    public record Share(int[] units, int left) {
    }

    public CirclePrice {
        materials = Map.copyOf(materials);
    }

    /** @param amethystPrice the points that one amethyst shard pays */
    static CirclePrice of(CircleReading said, RuneRegistry runes, int amethystPrice) {
        return of(said, runes, amethystPrice, CircleProgram::of);
    }

    /** What it takes for one creature of a list. */
    static CirclePrice onEach(CircleReading said, RuneRegistry runes, int amethystPrice) {
        return of(said, runes, amethystPrice, CircleProgram::onEach);
    }

    private static CirclePrice of(CircleReading said, RuneRegistry runes, int amethystPrice, Function<CircleReading, ProgramGraph> proof) {
        if (!said.luck().sure()) {
            return expected(said, runes, amethystPrice, proof);
        }
        // What a hand adds is a gift.
        CircleReading circle = said.plain();
        ProgramGraph graph = proof.apply(circle);
        Map<String, Integer> quantities = ProgramCosts.attributeRequirementsFor(graph, runes);
        Map<String, Integer> dyed = new LinkedHashMap<>();
        for (Phrase phrase : circle.phrases()) {
            // What two phrases ask together is asked once, so none of them pays for more than the whole circle.
            Map<String, Integer> alone = phrase.dyes().isEmpty() ? Map.of()
                    : ProgramCosts.attributeRequirementsFor(proof.apply(circle.only(phrase)), runes);
            for (ChalkColor dye : phrase.dyes()) {
                dyed.put(dye.id(), Math.min(dyed.getOrDefault(dye.id(), 0) + alone.getOrDefault(dye.id(), 0),
                        quantities.getOrDefault(dye.id(), 0)));
            }
        }
        int points = quantities.values().stream().mapToInt(Integer::intValue).sum();
        Map<String, Integer> materials = new LinkedHashMap<>(ProgramCosts.requirementsFor(graph, runes));
        Integer amethyst = materials.remove(AMETHYST);
        return new CirclePrice(points + (amethyst == null ? 0 : amethyst * amethystPrice), quantities, dyed, materials);
    }

    /** What it costs in the long run when it only acts now and then: the price of each thing that may come out, as often as it does. */
    private static CirclePrice expected(CircleReading said, RuneRegistry runes, int amethystPrice, Function<CircleReading, ProgramGraph> proof) {
        double points = 0.0D;
        Map<String, Double> asked = new LinkedHashMap<>();
        Map<String, Double> own = new LinkedHashMap<>();
        for (Luck.Outcome outcome : said.luck().outcomes(said.phrases().size())) {
            CirclePrice one = said.having(outcome).map(circle -> of(circle, runes, amethystPrice, proof)).orElse(null);
            if (one != null) {
                points += one.points * outcome.odds();
                one.quantities.forEach((id, amount) -> asked.merge(id, amount * outcome.odds(), Double::sum));
                one.dyed.forEach((id, amount) -> own.merge(id, amount * outcome.odds(), Double::sum));
            }
        }
        Map<String, Integer> quantities = whole(asked);
        quantities.values().removeIf(amount -> amount == 0);
        return new CirclePrice((int) Math.ceil(points - 1.0E-6D), quantities, whole(own), of(said.with(Luck.NONE), runes, amethystPrice, proof).materials);
    }

    private static Map<String, Integer> whole(Map<String, Double> amounts) {
        Map<String, Integer> all = new LinkedHashMap<>();
        amounts.forEach((id, amount) -> all.put(id, (int) Math.floor(amount + 1.0E-6D)));
        return all;
    }

    /** The same points, and other things that its runes name. */
    CirclePrice withMaterials(CirclePrice other) {
        return new CirclePrice(points, quantities, dyed, other.materials);
    }

    /** The same circle this many times over. What its runes spend is given once. */
    public CirclePrice times(int times) {
        return new CirclePrice(points * times, times(quantities, times), times(dyed, times), materials);
    }

    /** A part of the circle, or some of them and a part. No quantity gets more points than it asks for. */
    public CirclePrice part(double circles) {
        Map<String, Integer> asked = new LinkedHashMap<>();
        quantities.forEach((id, amount) -> asked.put(id, (int) Math.floor(amount * circles + 1.0E-6D)));
        Map<String, Integer> own = new LinkedHashMap<>();
        dyed.forEach((id, amount) -> own.put(id, (int) Math.floor(amount * circles + 1.0E-6D)));
        return new CirclePrice((int) Math.ceil(points * circles - 1.0E-6D), asked, own, materials);
    }

    /** The same circle, which asks for this much more Space. Violet chalk pays for that too. */
    public CirclePrice withSpace(int more) {
        Map<String, Integer> space = Map.of(ChalkColor.SPACE.id(), more);
        return new CirclePrice(points + more, plus(quantities, space), dyed.containsKey(ChalkColor.SPACE.id()) ? plus(dyed, space) : dyed, materials);
    }

    /** Both, paid at once. @param spent false for a thing that stays, which serves both */
    CirclePrice plus(CirclePrice other, Predicate<String> spent) {
        Map<String, Integer> both = new LinkedHashMap<>(materials);
        other.materials.forEach((id, amount) -> both.merge(id, amount, spent.test(id) ? Integer::sum : Math::max));
        return new CirclePrice(points + other.points, plus(quantities, other.quantities), plus(dyed, other.dyed), both);
    }

    private static Map<String, Integer> plus(Map<String, Integer> amounts, Map<String, Integer> more) {
        Map<String, Integer> all = new LinkedHashMap<>(amounts);
        more.forEach((id, amount) -> all.merge(id, amount, Integer::sum));
        return all;
    }

    private static Map<String, Integer> times(Map<String, Integer> amounts, int times) {
        Map<String, Integer> all = new LinkedHashMap<>();
        amounts.forEach((id, amount) -> all.put(id, amount * times));
        return all;
    }

    /** The shards that pay it. Change is not given: a Cistern pays the exact points. */
    public int amethyst(int amethystPrice) {
        return Math.ceilDiv(points, amethystPrice);
    }

    /**
     * Chooses what to take from the piles, the most valuable things first. Nothing is taken that would be worth more than
     * what is left to pay, nor that would save no payment.
     *
     * @param step the points that one unit of the other payment is worth: 1 for Remainder
     */
    public Share share(List<Pile> piles, int step) {
        int[] units = new int[piles.size()];
        List<Take> takes = new ArrayList<>();
        int left = points;
        for (Map.Entry<String, Integer> quantity : dyed.entrySet()) {
            int open = quantity.getValue();
            for (int pile : order(piles, quantity.getKey())) {
                int worth = piles.get(pile).worth().get(quantity.getKey());
                Take take = new Take(pile, Math.min(piles.get(pile).units() - units[pile], open / worth), worth);
                takes.add(take);
                units[pile] += take.units();
                open -= take.units() * worth;
                left -= take.units() * worth;
            }
        }
        takes.sort(Comparator.comparingInt(Take::worth).reversed());
        int spare = Math.ceilDiv(left, step) * step - left;
        for (Take take : takes) {
            int back = Math.min(take.units(), spare / take.worth());
            units[take.pile()] -= back;
            left += back * take.worth();
            spare -= back * take.worth();
        }
        return new Share(units, left);
    }

    private record Take(int pile, int units, int worth) {
    }

    /** The piles that can pay for a quantity. What serves other colours of the circle too goes last. */
    private List<Integer> order(List<Pile> piles, String quantity) {
        return IntStream.range(0, piles.size()).filter(pile -> piles.get(pile).worth().getOrDefault(quantity, 0) > 0).boxed()
                .sorted(Comparator.<Integer>comparingLong(pile -> piles.get(pile).worth().keySet().stream().filter(dyed::containsKey).count())
                        .thenComparingInt(pile -> -piles.get(pile).worth().get(quantity)))
                .toList();
    }
}
