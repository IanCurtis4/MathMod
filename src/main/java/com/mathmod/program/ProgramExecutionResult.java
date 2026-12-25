package com.mathmod.program;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record ProgramExecutionResult(
        boolean success,
        String messageKey,
        List<Object> messageArguments,
        Map<String, Integer> itemDeficits,
        Map<String, Integer> attributeDeficits,
        List<ProgramSaturation> saturations,
        int remainderStored
) {
    public static final String UNDONE = "item.mathmod.programmed_talisman.executed_undone";

    public ProgramExecutionResult(
            boolean success,
            String messageKey,
            List<Object> messageArguments,
            Map<String, Integer> itemDeficits,
            Map<String, Integer> attributeDeficits,
            List<ProgramSaturation> saturations
    ) {
        this(success, messageKey, messageArguments, itemDeficits, attributeDeficits, saturations, 0);
    }

    public ProgramExecutionResult(
            boolean success,
            String messageKey,
            List<Object> messageArguments,
            Map<String, Integer> itemDeficits,
            Map<String, Integer> attributeDeficits
    ) {
        this(success, messageKey, messageArguments, itemDeficits, attributeDeficits, List.of());
    }

    public ProgramExecutionResult {
        saturations = saturations == null ? List.of() : List.copyOf(saturations);
        messageKey = messageKey == null ? "" : messageKey;
        messageArguments = messageArguments == null ? List.of() : List.copyOf(messageArguments);
        itemDeficits = itemDeficits == null || itemDeficits.isEmpty()
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(itemDeficits));
        attributeDeficits = attributeDeficits == null || attributeDeficits.isEmpty()
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(attributeDeficits));
    }

    public static ProgramExecutionResult success(String messageKey) {
        return new ProgramExecutionResult(true, messageKey, List.of(), Map.of(), Map.of());
    }

    public static ProgramExecutionResult success(String messageKey, List<ProgramSaturation> saturations) {
        return new ProgramExecutionResult(true, messageKey, List.of(), Map.of(), Map.of(), saturations);
    }

    /** A cast that took blocks away, which drop nothing. */
    static ProgramExecutionResult undone(int blocks, List<ProgramSaturation> saturations) {
        return new ProgramExecutionResult(true, UNDONE, List.of(blocks), Map.of(), Map.of(), saturations);
    }

    /** The same result, with the Remainder that a Cistern took in from this cast (E4.3). */
    ProgramExecutionResult withRemainderStored(int units) {
        return new ProgramExecutionResult(success, messageKey, messageArguments, itemDeficits, attributeDeficits, saturations, units);
    }

    /** True when at least one server envelope cut a requested value (MR-02). */
    public boolean saturated() {
        return !saturations.isEmpty();
    }

    public static ProgramExecutionResult failure(String messageKey, Object... messageArguments) {
        return new ProgramExecutionResult(false, messageKey, List.of(messageArguments), Map.of(), Map.of());
    }

    public static ProgramExecutionResult failure(ProgramCostResult costResult) {
        return new ProgramExecutionResult(
                false,
                costResult.messageKey(),
                costResult.messageArguments(),
                costResult.itemDeficits(),
                costResult.attributeDeficits()
        );
    }

}
