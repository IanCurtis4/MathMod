package com.mathmod.tables;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Every price and every range in force, swapped at once, so nobody sees half of a change. What the mod ships comes from the
 * files in its own jar. {@link Prices} and {@link Ranges} say how far a pack may go.
 */
public final class Balance {
    static final String PRICES = "prices";
    static final String RANGES = "ranges";
    private static final double SAME = 1.0E-9D;
    private static final Balance OWN = new Balance(shipped(PRICES, Prices.values()), shipped(RANGES, Ranges.values()));
    private static volatile Balance now = OWN;

    private final double[] prices;
    private final double[] ranges;

    private Balance(double[] prices, double[] ranges) {
        this.prices = prices;
        this.ranges = ranges;
    }

    static Balance now() {
        return now;
    }

    double price(Prices price) {
        return prices[price.ordinal()];
    }

    double range(Ranges range) {
        return ranges[range.ordinal()];
    }

    /** What the mod ships, whatever a pack says. */
    public static double own(Prices price) {
        return OWN.price(price);
    }

    public static double own(Ranges range) {
        return OWN.range(range);
    }

    /** All prices in force, in the order of {@link Prices}, for the message to the client. */
    public static double[] prices() {
        return now.prices.clone();
    }

    public static double[] ranges() {
        return now.ranges.clone();
    }

    /** @param prices from a file or from the server, or {@code null} to keep those in force. The same for the ranges */
    public static void publish(double[] prices, double[] ranges) {
        Balance before = now;
        now = new Balance(prices == null ? before.prices : prices.clone(), ranges == null ? before.ranges : ranges.clone());
    }

    /** Back to what the mod ships. */
    public static void reset() {
        now = OWN;
    }

    /** Strict reader: an unknown field or a bad value refuses the file. A field left out keeps what the mod ships. */
    public static double[] parsePrices(JsonElement file) {
        double[] read = parse(file, Prices.values(), OWN.prices);
        order(read, Prices.TIMES_FOR_TWO_TARGETS, Prices.TIMES_FOR_FIVE_TARGETS);
        return read;
    }

    public static double[] parseRanges(JsonElement file) {
        double[] read = parse(file, Ranges.values(), OWN.ranges);
        order(read, Ranges.PUSH_CREATURES, Ranges.PUSH_SUNG);
        order(read, Ranges.REGION_STEP_LEAST, Ranges.REGION_STEP_MOST);
        order(read, Ranges.CIRCLE_SIGNAL_SECONDS, Ranges.SIGNAL_SECONDS);
        order(read, Ranges.FIGURE_LEAST, Ranges.FIGURE_MOST);
        order(read, Ranges.ARC_LEAST, Ranges.ARC_MOST);
        return read;
    }

    private static double[] shipped(String name, Knob[] knobs) {
        String path = "/data/mathmod/mathmod/" + name + ".json";
        try (InputStream file = Balance.class.getResourceAsStream(path)) {
            if (file == null) {
                throw new IllegalStateException("The jar has no " + path);
            }
            double[] nothing = new double[knobs.length];
            Arrays.fill(nothing, Double.NaN);
            double[] read = parse(JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8)), knobs, nothing);
            for (Knob knob : knobs) {
                if (Double.isNaN(read[knob.ordinal()])) {
                    throw new IllegalStateException(path + " has no " + knob.path());
                }
            }
            return read;
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read " + path, exception);
        }
    }

    private static double[] parse(JsonElement element, Knob[] knobs, double[] usual) {
        Set<String> groups = Arrays.stream(knobs).map(Knob::group).collect(Collectors.toCollection(LinkedHashSet::new));
        Set<String> known = new LinkedHashSet<>(groups);
        known.add("schema_version");
        Fields file = Fields.file(element, known);
        double[] read = usual.clone();
        for (String group : groups) {
            if (!file.has(group)) {
                continue;
            }
            List<Knob> here = Arrays.stream(knobs).filter(knob -> knob.group().equals(group)).toList();
            Fields fields = Fields.of(file.json().get(group), group + ".", group, here.stream().map(Knob::field).collect(Collectors.toSet()));
            for (Knob knob : here) {
                if (fields.has(knob.field())) {
                    read[knob.ordinal()] = knob.whole() ? fields.whole(knob.field(), (int) knob.least(), (int) knob.most()) : fields.number(knob.field(), knob.least(), knob.most());
                }
            }
        }
        return read;
    }

    private static void order(double[] read, Knob less, Knob more) {
        if (read[less.ordinal()] > read[more.ordinal()]) {
            throw new IllegalArgumentException(less.path() + " must not be more than " + more.path() + ", got "
                    + Fields.plain(read[less.ordinal()]) + " and " + Fields.plain(read[more.ordinal()]));
        }
    }

    /** What is not as the mod ships it, for the log. */
    public static List<String> changed() {
        Balance here = now;
        List<String> changed = new ArrayList<>();
        for (Prices price : Prices.values()) {
            changed(changed, price, here.price(price), OWN.price(price));
        }
        for (Ranges range : Ranges.values()) {
            changed(changed, range, here.range(range), OWN.range(range));
        }
        return changed;
    }

    private static void changed(List<String> changed, Knob knob, double here, double own) {
        if (Math.abs(here - own) > SAME) {
            changed.add(knob.path() + "=" + Fields.plain(here) + " (" + Fields.plain(own) + ")");
        }
    }
}
