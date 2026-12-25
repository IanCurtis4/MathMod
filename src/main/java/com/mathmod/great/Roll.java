package com.mathmod.great;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The people who signed. Each one signs in person, so nobody is put on it without knowing. The first one owns it, and only the
 * owner can take a signature away.
 */
public record Roll(List<Signature> signatures) {
    public static final Roll EMPTY = new Roll(List.of());
    public static final int MOST = 32;

    /** @param name what the person was called when they signed */
    public record Signature(UUID id, String name) {
    }

    public Roll {
        signatures = List.copyOf(signatures);
    }

    public boolean isEmpty() {
        return signatures.isEmpty();
    }

    public boolean has(UUID person) {
        return signatures.stream().anyMatch(signature -> signature.id().equals(person));
    }

    public boolean full() {
        return signatures.size() >= MOST;
    }

    public boolean owns(UUID person) {
        return !isEmpty() && signatures.getFirst().id().equals(person);
    }

    /** The same Roll for somebody who is on it, and for one more than it can hold. */
    public Roll signed(UUID person, String name) {
        if (has(person) || full()) {
            return this;
        }
        List<Signature> next = new ArrayList<>(signatures);
        next.add(new Signature(person, name));
        return new Roll(next);
    }

    /** @param by only the owner changes something. When the owner leaves, the next one owns the Roll */
    public Roll without(UUID person, UUID by) {
        return owns(by) ? new Roll(signatures.stream().filter(signature -> !signature.id().equals(person)).toList()) : this;
    }
}
