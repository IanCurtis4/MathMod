package com.mathmod.runes;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * MR-06: the 8 quantities a proof can demand and a material can pay.
 *
 * <p>This is the only place that knows the legacy attribute names. They are aliases read when a
 * rune requirement or a material attribute is declared; nothing past that point sees them, so
 * saved talismans need no migration (they store graphs and material ids, never attribute names).
 *
 * <p>A name that is neither a quantity nor an alias belongs to a pack. It is kept as declared and
 * still balances requirements against materials, but {@link #isCanonical} is false for it.
 */
public final class ProgramQuantities {
    public static final String ENERGY = "energy";
    public static final String INERTIA = "inertia";
    public static final String SPACE = "space";
    public static final String DURATION = "duration";
    public static final String INFORMATION = "information";
    public static final String PRECISION = "precision";
    public static final String STABILITY = "stability";
    public static final String VITALITY = "vitality";

    private static final List<String> CANONICAL = List.of(
            ENERGY, INERTIA, SPACE, DURATION, INFORMATION, PRECISION, STABILITY, VITALITY);
    private static final Map<String, String> ALIASES = aliasTable();

    private ProgramQuantities() {
    }

    /** The 8 canonical ids, in presentation order. */
    public static List<String> canonicalIds() {
        return CANONICAL;
    }

    /** Legacy attribute name to canonical id. Canonical ids are not listed as their own alias. */
    public static Map<String, String> aliases() {
        return ALIASES;
    }

    public static boolean isCanonical(String name) {
        return name != null && CANONICAL.contains(name);
    }

    /** Canonical id for a quantity or legacy alias; an unknown name is returned trimmed. */
    public static String canonical(String name) {
        if (name == null) {
            return "";
        }
        String trimmed = name.trim();
        String key = trimmed.toLowerCase(Locale.ROOT);
        return CANONICAL.contains(key) ? key : ALIASES.getOrDefault(key, trimmed);
    }

    /** Canonicalizes every name, adding amounts that land on the same quantity. */
    public static Map<String, Integer> canonicalAmounts(Map<String, Integer> declared) {
        Map<String, Integer> amounts = new LinkedHashMap<>();
        declared.forEach((name, amount) -> amounts.merge(canonical(name), amount, Integer::sum));
        return Collections.unmodifiableMap(amounts);
    }

    /** One requirement per quantity, in declaration order. */
    static List<AttributeRequirement> merge(List<AttributeRequirement> requirements) {
        Map<String, Integer> amounts = new LinkedHashMap<>();
        requirements.forEach(requirement ->
                amounts.merge(requirement.attribute(), requirement.amount(), Integer::sum));
        List<AttributeRequirement> merged = new ArrayList<>(amounts.size());
        amounts.forEach((quantity, amount) -> merged.add(new AttributeRequirement(quantity, amount)));
        return List.copyOf(merged);
    }

    private static Map<String, String> aliasTable() {
        Map<String, String> aliases = new LinkedHashMap<>();
        alias(aliases, ENERGY, "force", "motion", "haste", "transmutation");
        alias(aliases, INERTIA, "mechanical");
        alias(aliases, SPACE, "spatial", "orientation", "symmetry");
        alias(aliases, DURATION, "continuity");
        alias(aliases, INFORMATION, "sight", "resonance");
        alias(aliases, STABILITY, "binding", "conservation", "economy", "metamagic", "arcane");
        alias(aliases, VITALITY, "restoration", "infusion", "decay", "soul", "concealment");
        return Collections.unmodifiableMap(aliases);
    }

    private static void alias(Map<String, String> aliases, String quantity, String... names) {
        for (String name : names) {
            aliases.put(name, quantity);
        }
    }
}
