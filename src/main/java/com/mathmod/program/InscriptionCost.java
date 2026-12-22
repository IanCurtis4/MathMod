package com.mathmod.program;

import com.mathmod.registry.ModDataComponents;
import com.mathmod.runes.ProgramGraph;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * What a proof cost when it was inscribed, before metamagic. It only feeds the notice on the
 * resources screen: casting never reads it, and a talisman without it stays valid.
 */
public record InscriptionCost(int version, Map<String, Integer> attributes, Map<String, Integer> items) {
    public static final int CURRENT_VERSION = 1;
    private static final Codec<Map<String, Integer>> AMOUNTS = Codec.unboundedMap(Codec.STRING, Codec.INT);
    public static final Codec<InscriptionCost> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("version", 0).forGetter(InscriptionCost::version),
            AMOUNTS.optionalFieldOf("attributes", Map.of()).forGetter(InscriptionCost::attributes),
            AMOUNTS.optionalFieldOf("items", Map.of()).forGetter(InscriptionCost::items)
    ).apply(instance, InscriptionCost::new));

    public InscriptionCost {
        attributes = sorted(attributes);
        items = sorted(items);
    }

    public static InscriptionCost of(ProgramGraph graph) {
        return new InscriptionCost(CURRENT_VERSION,
                ProgramCosts.attributeRequirementsFor(graph), ProgramCosts.requirementsFor(graph));
    }

    /** Called after a successful inscription or clearing. A missing record is only a neutral notice. */
    static void record(ItemStack stack, ProgramGraph graph) {
        if (graph == null) {
            stack.remove(ModDataComponents.PROGRAM_INSCRIPTION_COST.get());
            return;
        }
        stack.set(ModDataComponents.PROGRAM_INSCRIPTION_COST.get(), of(graph));
    }

    public static Change changeFor(ItemStack stack, ProgramGraph graph) {
        return change(stack.get(ModDataComponents.PROGRAM_INSCRIPTION_COST.get()), of(graph));
    }

    /** {@code recorded} is null, or of another version, on talismans whose old cost is not known. */
    static Change change(InscriptionCost recorded, InscriptionCost current) {
        if (recorded == null || recorded.version() != current.version()) {
            return new Change(Kind.UNKNOWN, Map.of(), Map.of());
        }
        Map<String, Amounts> attributes = differences(recorded.attributes(), current.attributes());
        Map<String, Amounts> items = differences(recorded.items(), current.items());
        boolean up = java.util.stream.Stream.concat(attributes.values().stream(), items.values().stream())
                .anyMatch(amounts -> amounts.after() > amounts.before());
        boolean down = java.util.stream.Stream.concat(attributes.values().stream(), items.values().stream())
                .anyMatch(amounts -> amounts.after() < amounts.before());
        Kind kind = up && down ? Kind.MIXED : up ? Kind.HIGHER : down ? Kind.LOWER : Kind.SAME;
        return new Change(kind, attributes, items);
    }

    private static Map<String, Amounts> differences(Map<String, Integer> before, Map<String, Integer> after) {
        TreeSet<String> keys = new TreeSet<>(before.keySet());
        keys.addAll(after.keySet());
        Map<String, Amounts> result = new TreeMap<>();
        for (String key : keys) {
            Amounts amounts = new Amounts(before.getOrDefault(key, 0), after.getOrDefault(key, 0));
            if (amounts.before() != amounts.after()) {
                result.put(key, amounts);
            }
        }
        return Collections.unmodifiableMap(result);
    }

    private static Map<String, Integer> sorted(Map<String, Integer> amounts) {
        return amounts == null ? Map.of() : Collections.unmodifiableMap(new TreeMap<>(amounts));
    }

    public enum Kind { SAME, HIGHER, LOWER, MIXED, UNKNOWN }

    public record Amounts(int before, int after) {
    }

    public record Change(Kind kind, Map<String, Amounts> attributes, Map<String, Amounts> items) {
        public String translationKey() {
            return "screen.mathmod.talisman_resources.cost_change." + kind.name().toLowerCase(java.util.Locale.ROOT);
        }
    }
}
