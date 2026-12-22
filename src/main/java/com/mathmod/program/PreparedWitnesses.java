package com.mathmod.program;

import com.mathmod.kubejs.RuneMaterialDefinition;
import com.mathmod.runes.ProgramQuantities;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Witnesses made at the Witness Press (E4.6). One item is one point of one quantity, so pressing a
 * material keeps everything it can pay. They add no rune budget and count as tier I: larger proofs
 * still need some materials as they are.
 */
public final class PreparedWitnesses {
    private PreparedWitnesses() {
    }

    /** Material id and item path of the witness of a quantity. */
    public static String id(String quantity) {
        return quantity + "_witness";
    }

    public static boolean isPrepared(RuneMaterialDefinition material) {
        return ProgramQuantities.canonicalIds().stream().anyMatch(quantity -> id(quantity).equals(material.id()));
    }

    /**
     * How many witnesses of each quantity one unit becomes, in presentation order. Empty when it
     * cannot be pressed: a catalyst, a witness already prepared, or a material with an attribute
     * outside the 8 quantities, which would lose part of its value.
     */
    public static Map<String, Integer> press(RuneMaterialDefinition material) {
        boolean pressable = material.consumed() && !isPrepared(material)
                && material.attributes().keySet().stream().allMatch(ProgramQuantities::isCanonical);
        Map<String, Integer> witnesses = new LinkedHashMap<>();
        if (pressable) {
            ProgramQuantities.canonicalIds().stream().filter(quantity -> material.attributeAmount(quantity) > 0)
                    .forEach(quantity -> witnesses.put(quantity, material.attributeAmount(quantity)));
        }
        return witnesses;
    }
}
