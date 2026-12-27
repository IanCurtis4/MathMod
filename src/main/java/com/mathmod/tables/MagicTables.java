package com.mathmod.tables;

import com.mathmod.kubejs.KubeJsCompat;
import com.mathmod.kubejs.RuneMaterialDefinition;
import com.mathmod.program.ItemSelectors;
import com.mathmod.runes.MathModRuneBootstrap;
import com.mathmod.runes.RuneDefinition;
import com.mathmod.runes.RuneRegistry;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;

/**
 * The materials and runes in force. The mod says them first, the startup scripts of KubeJS go over that, and the data files of
 * a pack over both. Whoever plays on a server has the list of that server, and gets the own one back when they leave.
 */
public final class MagicTables {
    /** One whole list, always changed at once. */
    public record Lists(List<RuneMaterialDefinition> materials, List<RuneDefinition> runes) {
        public Lists {
            materials = List.copyOf(materials);
            runes = List.copyOf(runes);
        }
    }

    /**
     * One file. @param edit what it says, or {@code null} when it could not be read
     * @param from the file and its pack, for whoever has to mend it
     */
    record Read<T>(@Nullable T edit, String from, @Nullable String trouble) {
    }

    /** What the files of the packs say, by the id of what they are about. */
    record Edits(Map<String, MaterialEdit> materials, Map<String, RuneEdit> runes) {
        static final Edits NONE = new Edits(Map.of(), Map.of());
    }

    record Files(Map<String, Read<MaterialEdit>> materials, Map<String, Read<RuneEdit>> runes) {
    }

    record Result(Lists lists, Edits edits) {
    }

    /** {@code null} while nothing changes what the mod and the scripts declare. */
    private static volatile List<RuneMaterialDefinition> materials;
    private static Edits edits = Edits.NONE;
    private static boolean ofServer;

    private MagicTables() {
    }

    public static Collection<RuneMaterialDefinition> materials() {
        List<RuneMaterialDefinition> now = materials;
        return now == null ? declaredMaterials() : now;
    }

    /** What a player who joins has to know. */
    public static Lists inForce() {
        return new Lists(List.copyOf(materials()), List.copyOf(MathModRuneBootstrap.registry().definitions()));
    }

    private static Collection<RuneMaterialDefinition> declaredMaterials() {
        MathModRuneBootstrap.bootstrap();
        try {
            return KubeJsCompat.api().materials();
        } catch (IllegalStateException exception) {
            return KubeJsCompat.createApi(MathModRuneBootstrap.declared()).materials();
        }
    }

    /**
     * On a server, after it read its files. Lists that would not fit in one message are refused as a whole.
     *
     * @param size how many bytes the lists take on the way to a player
     */
    static synchronized void publish(Files files, ToIntFunction<Lists> size, int most, Consumer<String> trouble) {
        Result result = resolve(declaredMaterials(), MathModRuneBootstrap.declared(), files, edits, ItemSelectors::validate, trouble);
        int bytes = size.applyAsInt(result.lists());
        if (bytes > most) {
            trouble.accept("Refused every file of materials and runes: together they take " + bytes + " bytes, and a player can get at most " + most
                    + ". The last valid ones stay");
            return;
        }
        edits = result.edits();
        put(result.lists());
    }

    /** On a client, what its server told. */
    public static synchronized void publishOfServer(Lists lists) {
        ofServer = true;
        put(lists);
    }

    /** Back to what the mod and the scripts of this game declare, so nothing leaks into the next world. */
    public static synchronized void reset() {
        edits = Edits.NONE;
        ofServer = false;
        materials = null;
        MathModRuneBootstrap.publish(MathModRuneBootstrap.declared().definitions());
    }

    /** A startup script changed something late, so the files go over that again. */
    public static synchronized void declaredAgain() {
        if (!ofServer && MathModRuneBootstrap.ready()) {
            Lists lists = resolve(declaredMaterials(), MathModRuneBootstrap.declared(), new Files(Map.of(), Map.of()), edits, true, selector -> { }, line -> { }).lists();
            put(lists);
        }
    }

    private static void put(Lists lists) {
        materials = lists.materials();
        MathModRuneBootstrap.publish(lists.runes());
    }

    static Result resolve(Collection<RuneMaterialDefinition> declared, RuneRegistry runes, Files files, Edits last, Consumer<String> selectors, Consumer<String> trouble) {
        return resolve(declared, runes, files, last, false, selectors, trouble);
    }

    /**
     * @param last what was valid the last time, for the files that are not valid now
     * @param again true to use only {@code last}
     * @param selectors refuses an item that does not exist
     * @param trouble gets a line for each file that is refused
     */
    private static Result resolve(Collection<RuneMaterialDefinition> declared, RuneRegistry runes, Files files, Edits last, boolean again,
                                  Consumer<String> selectors, Consumer<String> trouble) {
        Map<String, RuneMaterialDefinition> materials = new LinkedHashMap<>();
        declared.forEach(material -> materials.put(material.id(), material));
        Map<String, RuneDefinition> all = new LinkedHashMap<>();
        runes.definitions().forEach(rune -> all.put(rune.id(), rune));
        Map<String, MaterialEdit> materialEdits = over(materials, "material", again ? asRead(last.materials()) : files.materials(), last.materials(), trouble, (id, edit) -> {
            check(edit.item(), "item", selectors);
            return edit.over(id, materials.get(id));
        });
        Map<String, RuneEdit> runeEdits = over(all, "rune", again ? asRead(last.runes()) : files.runes(), last.runes(), trouble, (id, edit) -> {
            for (int i = 0; edit.materials() != null && i < edit.materials().size(); i++) {
                check(edit.materials().get(i).itemOrTag(), "materials[" + i + "].item", selectors);
            }
            return Optional.of(edit.over(id, runes.find(id).orElse(null), runes));
        });
        return new Result(new Lists(List.copyOf(materials.values()), List.copyOf(all.values())), new Edits(materialEdits, runeEdits));
    }

    private interface Over<E, T> {
        /** @return what is then in force, or nothing when it is turned off */
        Optional<T> put(String id, E edit);
    }

    private static <E> Map<String, Read<E>> asRead(Map<String, E> edits) {
        Map<String, Read<E>> read = new TreeMap<>();
        edits.forEach((id, edit) -> read.put(id, new Read<>(edit, id, null)));
        return read;
    }

    private static <E, T> Map<String, E> over(Map<String, T> all, String kind, Map<String, Read<E>> files, Map<String, E> last, Consumer<String> trouble, Over<E, T> over) {
        Map<String, E> used = new TreeMap<>();
        new TreeMap<>(files).forEach((id, file) -> {
            String why = file.trouble();
            if (file.edit() != null) {
                try {
                    set(all, id, over.put(id, file.edit()));
                    used.put(id, file.edit());
                    return;
                } catch (RuntimeException exception) {
                    why = exception.getMessage();
                }
            }
            String stays = all.containsKey(id) ? "There was no valid file before, so the " + kind + " stays as the mod and the startup scripts have it" : "It is left out";
            E valid = last.get(id);
            if (valid != null) {
                try {
                    set(all, id, over.put(id, valid));
                    used.put(id, valid);
                    stays = "Its last valid version stays";
                } catch (RuntimeException exception) {
                    // It was valid over what a script does not say any more.
                }
            }
            trouble.accept("Rejected " + kind + " " + id + ", " + file.from() + ": " + why + ". " + stays);
        });
        return used;
    }

    private static <T> void set(Map<String, T> all, String id, Optional<T> value) {
        value.ifPresentOrElse(now -> all.put(id, now), () -> all.remove(id));
    }

    private static void check(@Nullable String selector, String field, Consumer<String> selectors) {
        if (selector == null) {
            return;
        }
        try {
            selectors.accept(selector);
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException(field + ": " + (exception.getCause() != null ? exception.getCause() : exception).getMessage());
        }
    }

    /** The runes that a player of this server cannot use now. */
    static List<String> turnedOff() {
        return MathModRuneBootstrap.registry().definitions().stream().filter(rune -> !rune.enabled()).map(RuneDefinition::id).sorted(Comparator.naturalOrder()).toList();
    }
}
