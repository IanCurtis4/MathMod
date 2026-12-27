package com.mathmod.tables;

import com.mathmod.program.ProgramPresets;
import com.mathmod.program.TalismanPreset;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;

/** The files about ready-made magics that are in force, and the list that comes of them. */
public final class TheoremTable {
    /**
     * What a file gave.
     *
     * @param refused why it could not be read, or {@code null}
     */
    public record Read(@Nullable TheoremEdit edit, String from, @Nullable String refused) {
    }

    /** The last valid file of each magic. */
    private static Map<String, TheoremEdit> edits = Map.of();
    /** A number stays with its magic until the game ends, so a late click never means another one. */
    private static final Map<String, Integer> BUTTONS = new HashMap<>();

    private TheoremTable() {
    }

    /**
     * Puts what was read in force. A refused file is told, and the last valid one of that name stays.
     *
     * @param check what only the game knows. It throws for a magic that nobody could inscribe
     * @param size  how many bytes a magic takes on the way to a player
     * @param most  how many all of those with a file may take together
     */
    static synchronized void publish(Map<String, Read> files, Consumer<TalismanPreset> check, ToIntFunction<TalismanPreset> size, int most, Consumer<String> warn) {
        Map<String, TheoremEdit> next = new TreeMap<>();
        Map<String, TalismanPreset> changed = new TreeMap<>();
        int left = most;
        for (Map.Entry<String, Read> file : new TreeMap<>(files).entrySet()) {
            String id = file.getKey();
            TheoremEdit edit = file.getValue().edit();
            String refused = file.getValue().refused();
            if (refused == null) {
                refused = trouble(id, edit, check, size, left);
            }
            if (refused != null) {
                edit = edits.get(id);
                if (edit != null && trouble(id, edit, any -> { }, size, left) != null) {
                    edit = null;
                }
                warn.accept("Rejected theorem file " + file.getValue().from() + ": " + refused + ". " + (edit != null ? "The last valid one stays"
                        : ProgramPresets.ofTheMod(id).isPresent() ? "The one of the mod stays" : "There is no such theorem now"));
            }
            if (edit != null) {
                next.put(id, edit);
                if (!edit.off()) {
                    changed.put(id, over(id, edit));
                    left -= size.applyAsInt(changed.get(id));
                }
            }
        }
        List<TalismanPreset> all = new ArrayList<>();
        for (TalismanPreset own : ProgramPresets.ofTheMod()) {
            if (!next.containsKey(own.id())) {
                all.add(own);
            } else if (changed.containsKey(own.id())) {
                all.add(changed.remove(own.id()));
            }
        }
        all.addAll(changed.values());
        if (all.isEmpty()) {
            // The screens always show one.
            TalismanPreset first = ProgramPresets.ofTheMod().getFirst();
            warn.accept("Every theorem is turned off, and one has to stay, so " + first.id() + " does");
            all.add(first);
        }
        edits = next;
        ProgramPresets.publish(all);
    }

    @Nullable
    private static String trouble(String id, TheoremEdit edit, Consumer<TalismanPreset> check, ToIntFunction<TalismanPreset> size, int left) {
        try {
            if (edit.off()) {
                if (id.startsWith("mathmod:") && ProgramPresets.ofTheMod(id).isEmpty()) {
                    throw new IllegalArgumentException("the mod has no theorem " + id);
                }
                return null;
            }
            TalismanPreset magic = over(id, edit);
            check.accept(magic);
            return size.applyAsInt(magic) > left ? "there is no room left in the message to the players" : null;
        } catch (IllegalArgumentException exception) {
            return exception.getMessage();
        }
    }

    private static TalismanPreset over(String id, TheoremEdit edit) {
        TalismanPreset own = ProgramPresets.ofTheMod(id).orElse(null);
        return edit.over(id, own, own != null ? own.buttonId() : BUTTONS.computeIfAbsent(id, any -> ProgramPresets.FIRST_BUTTON_OF_PACKS + BUTTONS.size()));
    }

    /** Back to what the mod has, for a world that closes. */
    public static synchronized void reset() {
        edits = Map.of();
        ProgramPresets.publish(ProgramPresets.ofTheMod());
    }
}
