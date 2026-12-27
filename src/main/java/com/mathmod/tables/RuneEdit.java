package com.mathmod.tables;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.mathmod.program.ProgramExecutionPolicy;
import com.mathmod.runes.AttributeRequirement;
import com.mathmod.runes.MaterialRequirement;
import com.mathmod.runes.RuneAspect;
import com.mathmod.runes.RuneDefinition;
import com.mathmod.runes.RuneInput;
import com.mathmod.runes.RuneRegistry;
import com.mathmod.runes.RuneTier;
import com.mathmod.runes.RuneType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What {@code data/<namespace>/mathmod/runes/<name>.json} says about one rune. A field that is {@code null} was left out, and
 * stays as the mod or a startup script has it. Only a new rune says its inputs, output, executor and aspects.
 */
public record RuneEdit(@Nullable Integer budgetCost, @Nullable Integer grade, @Nullable List<MaterialRequirement> materials,
                       @Nullable Map<String, Integer> quantities, @Nullable Boolean enabled, @Nullable List<RuneInput> inputs,
                       @Nullable RuneType output, @Nullable String executor, @Nullable List<RuneAspect> aspects) {
    public static final String FOLDER = "mathmod/runes";
    private static final Set<String> FIELDS = Set.of("schema_version", "budget_cost", "grade", "materials", "quantities", "enabled",
            "inputs", "output", "executor", "aspects");
    /** Every rune costs at most what a whole proof can. */
    private static final int MOST_BUDGET = com.mathmod.runes.ProgramValidator.MAX_BUDGET_LIMIT;
    private static final int MOST_ENTRIES = 16;

    public static RuneEdit parse(JsonElement element) {
        Fields file = Fields.file(element, FIELDS);
        return new RuneEdit(file.whole("budget_cost", 0, MOST_BUDGET), file.whole("grade", 1, 4),
                list(file, "materials", (entry, name) -> {
                    Fields material = Fields.of(entry, name + ".", name, Set.of("item", "count"));
                    if (!material.has("item")) {
                        throw new IllegalArgumentException(name + " needs the field item");
                    }
                    Integer count = material.whole("count", 1, Fields.MOST_AMOUNT);
                    return new MaterialRequirement(material.text("item"), count == null ? 1 : count);
                }),
                file.quantities("quantities"), file.yesOrNo("enabled"),
                list(file, "inputs", (entry, name) -> {
                    Fields input = Fields.of(entry, name + ".", name, Set.of("name", "type"));
                    if (!input.has("name") || !input.has("type")) {
                        throw new IllegalArgumentException(name + " needs the fields name and type");
                    }
                    return new RuneInput(input.text("name"), type(input.text("type"), name + ".type"));
                }),
                file.has("output") ? type(file.text("output"), "output") : null,
                file.text("executor"),
                list(file, "aspects", (entry, name) -> named(name, () -> RuneAspect.byId(entry.getAsString()))));
    }

    private interface Entry<T> {
        T read(JsonElement element, String name);
    }

    @Nullable
    private static <T> List<T> list(Fields file, String field, Entry<T> entry) {
        if (!file.has(field)) {
            return null;
        }
        if (!file.json().get(field).isJsonArray()) {
            throw new IllegalArgumentException(field + " must be a list");
        }
        JsonArray array = file.json().getAsJsonArray(field);
        if (array.size() > MOST_ENTRIES) {
            throw new IllegalArgumentException(field + " must have at most " + MOST_ENTRIES + " entries");
        }
        List<T> all = new ArrayList<>();
        for (int i = 0; i < array.size(); i++) {
            all.add(entry.read(array.get(i), field + "[" + i + "]"));
        }
        return List.copyOf(all);
    }

    private static RuneType type(String id, String name) {
        return RuneType.byId(id).getOrThrow(message -> new IllegalArgumentException(name + ": " + message));
    }

    private static <T> T named(String name, java.util.function.Supplier<T> value) {
        try {
            return value.get();
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException(name + ": " + exception.getMessage(), exception);
        }
    }

    /**
     * @param declared the rune as the mod or a script has it, or {@code null} for a new one
     * @param runes every rune that the mod and the scripts have
     */
    RuneDefinition over(String id, @Nullable RuneDefinition declared, RuneRegistry runes) {
        RuneDefinition base = declared == null ? created(id, runes) : declared;
        if (declared != null && (inputs != null || output != null || executor != null || aspects != null)) {
            throw new IllegalArgumentException((inputs != null ? "inputs" : output != null ? "output" : executor != null ? "executor" : "aspects")
                    + " can only be said of a new rune, and " + id + " exists already");
        }
        return new RuneDefinition(id, base.inputs(), base.outputType(),
                or(budgetCost, base.budgetCost()),
                or(materials, base.materialRequirements()),
                quantities == null ? base.attributeRequirements()
                        : quantities.entrySet().stream().map(entry -> new AttributeRequirement(entry.getKey(), entry.getValue())).toList(),
                grade == null ? base.tier() : RuneTier.byLevel(grade),
                base.purity(), base.executorKey(), base.params(), or(enabled, base.enabled()), base.aspects(),
                quantities == null ? base.declaredAttributeNames() : new HashSet<>(quantities.keySet()));
    }

    /** It does what a rune of the mod does, so it has to take and give the same. */
    private RuneDefinition created(String id, RuneRegistry runes) {
        if (id.startsWith("mathmod:")) {
            throw new IllegalArgumentException("the mod has no rune " + id + ". A new rune needs a namespace of its own");
        }
        if (executor == null) {
            throw new IllegalArgumentException("a new rune needs the field executor");
        }
        RuneDefinition owner = runes.builtInExecutor(executor).filter(rune -> ProgramExecutionPolicy.supportsExecutorKey(executor))
                .orElseThrow(() -> new IllegalArgumentException("executor: no rune of the mod does " + executor));
        if (inputs != null && !Set.copyOf(inputs).equals(Set.copyOf(owner.inputs()))) {
            throw new IllegalArgumentException("inputs: " + executor + " takes " + owner.inputs().stream().map(input -> input.name() + " (" + input.type().id() + ")").toList());
        }
        if (output != null && output != owner.outputType()) {
            throw new IllegalArgumentException("output: " + executor + " gives " + owner.outputType().id());
        }
        Set<RuneAspect> all = EnumSet.noneOf(RuneAspect.class);
        all.addAll(owner.aspects());
        all.addAll(or(aspects, List.of()));
        return new RuneDefinition(id, owner.inputs(), owner.outputType(), 0, List.of(), List.of(), RuneTier.FUNDAMENTAL, owner.purity(),
                executor, Map.of(), true, all, Set.of());
    }

    private static <T> T or(@Nullable T said, T otherwise) {
        return said == null ? otherwise : said;
    }
}
