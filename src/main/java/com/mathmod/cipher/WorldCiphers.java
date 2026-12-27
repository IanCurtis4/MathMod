package com.mathmod.cipher;

import com.mathmod.drawing.PlaceGlyph;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Consumer;

/** The Ciphers of the world in force. Only the server knows them. */
public final class WorldCiphers {
    /**
     * What a file gave: a Cipher, or why it was refused.
     *
     * @param shipped the one of this name in the jar of the mod, for a refused file, or {@code null}
     */
    record Read(WorldCipher cipher, String refused, WorldCipher shipped) {
        Read(WorldCipher cipher, String refused) {
            this(cipher, refused, null);
        }
    }

    private static volatile Map<String, WorldCipher> current = Map.of();

    private WorldCiphers() {
    }

    /** Sorted by name, so that every villager counts them the same way. */
    public static List<WorldCipher> all() {
        return List.copyOf(current.values());
    }

    public static Optional<WorldCipher> byId(String id) {
        return Optional.ofNullable(current.get(id));
    }

    /** @param place a ritual or a giant ruin, by the name of its epiphany */
    public static List<WorldCipher> taughtBy(String place) {
        return all().stream().filter(cipher -> cipher.taught().contains(place)).toList();
    }

    /** Puts what was read in force. In the place of a refused file, the last valid one stays, or else that of the mod. */
    static void publish(Map<String, Read> read, Consumer<String> warn) {
        Map<String, WorldCipher> next = new TreeMap<>();
        new TreeMap<>(read).forEach((id, file) -> {
            String refused = file.refused();
            WorldCipher cipher = file.cipher();
            if (refused == null) {
                refused = next.values().stream().filter(other -> clash(other, cipher)).findFirst()
                        .map(other -> "it is too much like " + other.id() + ", so nobody could know both").orElse(null);
            }
            if (refused == null) {
                next.put(id, cipher);
                return;
            }
            WorldCipher before = current.get(id);
            WorldCipher instead = before != null ? before : file.shipped();
            boolean stays = instead != null && next.values().stream().noneMatch(other -> clash(other, instead));
            if (stays) {
                next.put(id, instead);
            }
            warn.accept("Rejected the Cipher " + id + ": " + refused + ". "
                    + (!stays ? "There is none of this name now" : before != null ? "The last valid one stays" : "It has no last valid one, so that of the mod is used"));
        });
        current = Collections.unmodifiableMap(next);
    }

    /** Two that one player could not know at the same time, in some language. */
    private static boolean clash(WorldCipher one, WorldCipher other) {
        return one.cipher().drawn().isPresent() && other.cipher().drawn().filter(drawn -> drawn.difference(one.cipher().drawn().get()) < CipherLimits.DEFAULT.leastDifference()).isPresent()
                || one.names().entrySet().stream().anyMatch(name -> PlaceGlyph.same(name.getValue(), other.names().getOrDefault(name.getKey(), other.cipher().name())));
    }

    /** Keeps those of one world from leaking into the next one opened in the same game. */
    static void forget() {
        current = Map.of();
    }
}
