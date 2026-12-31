package com.mathmod.runes;

import com.mathmod.util.Nearest;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.UnaryOperator;

public final class RuneRegistry {
    private final Map<String, RuneDefinition> definitions = new LinkedHashMap<>();
    private long generation;

    public synchronized RuneDefinition register(RuneDefinition definition) {
        if (definitions.containsKey(definition.id())) {
            throw new IllegalArgumentException("Rune '" + definition.id() + "' is already registered");
        }
        advanceGeneration();
        definitions.put(definition.id(), definition);
        return definition;
    }

    public synchronized RuneDefinition registerOrReplace(RuneDefinition definition) {
        if (definition.equals(definitions.get(definition.id()))) {
            return definition;
        }
        advanceGeneration();
        definitions.put(definition.id(), definition);
        return definition;
    }

    public synchronized Optional<RuneDefinition> find(String id) {
        return Optional.ofNullable(definitions.get(id));
    }

    public synchronized void setEnabled(String id, boolean enabled) {
        RuneDefinition definition = definitions.get(id);
        if (definition == null) {
            throw new IllegalArgumentException("Rune '" + id + "' is not registered" + Nearest.hint(id, definitions.keySet()));
        }
        RuneDefinition updated = definition.withEnabled(enabled);
        if (!updated.equals(definition)) {
            advanceGeneration();
            definitions.put(id, updated);
        }
    }

    public synchronized RuneDefinition update(String id, UnaryOperator<RuneDefinition> updater) {
        RuneDefinition definition = definitions.get(id);
        if (definition == null) {
            throw new IllegalArgumentException("Rune '" + id + "' is not registered" + Nearest.hint(id, definitions.keySet()));
        }
        RuneDefinition updated = updater.apply(definition);
        if (!updated.id().equals(id)) {
            throw new IllegalArgumentException("Updated rune id must remain '" + id + "'");
        }
        if (!updated.equals(definition)) {
            advanceGeneration();
            definitions.put(id, updated);
        }
        return updated;
    }

    /**
     * Purity declared by the built-in ({@code mathmod:}) rune that owns a trusted executor key.
     * Pack runes reuse trusted executors, so they inherit that declaration.
     */
    public synchronized Optional<RunePurity> builtInExecutorPurity(String executorKey) {
        return builtInExecutorOwner(executorKey).map(RuneDefinition::purity);
    }

    /** Aspects of the built-in rune that owns a trusted executor key; pack runes inherit them. */
    public synchronized Set<RuneAspect> builtInExecutorAspects(String executorKey) {
        return builtInExecutorOwner(executorKey).map(RuneDefinition::aspects).orElse(Set.of());
    }

    /** The rune of the mod that does what this executor does. */
    public synchronized Optional<RuneDefinition> builtInExecutor(String executorKey) {
        return builtInExecutorOwner(executorKey);
    }

    private Optional<RuneDefinition> builtInExecutorOwner(String executorKey) {
        if (executorKey == null || executorKey.isBlank()) {
            return Optional.empty();
        }
        String key = executorKey.trim();
        return definitions.values().stream()
                .filter(definition -> definition.id().startsWith("mathmod:"))
                .filter(definition -> definition.executorKey().equals(key))
                .findFirst();
    }

    public synchronized Collection<RuneDefinition> definitions() {
        return List.copyOf(definitions.values());
    }

    public synchronized RuneRegistrySnapshot captureSnapshot() {
        return new RuneRegistrySnapshot(generation, definitions);
    }

    public synchronized long generation() {
        return generation;
    }

    /** Puts a whole new list in force at once. */
    synchronized void publishComplete(Map<String, RuneDefinition> candidate) {
        Map<String, RuneDefinition> validated = validateComplete(candidate);
        if (definitions.equals(validated)) {
            return;
        }
        advanceGeneration();
        definitions.clear();
        definitions.putAll(validated);
    }

    private static Map<String, RuneDefinition> validateComplete(Map<String, RuneDefinition> candidate) {
        if (candidate == null) {
            throw new IllegalArgumentException("candidate must not be null");
        }
        Map<String, RuneDefinition> copy = new LinkedHashMap<>();
        candidate.forEach((id, definition) -> {
            if (id == null || definition == null || !id.equals(definition.id()) || copy.putIfAbsent(id, definition) != null) {
                throw new IllegalArgumentException("candidate contains an invalid rune definition");
            }
        });
        return copy;
    }

    private void advanceGeneration() {
        if (generation == Long.MAX_VALUE) {
            throw new IllegalStateException("Rune registry generation exhausted");
        }
        generation++;
    }
}
