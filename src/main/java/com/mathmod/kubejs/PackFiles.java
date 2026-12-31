package com.mathmod.kubejs;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mathmod.acquisition.RuinMapSettings;
import com.mathmod.block.RemainderSettings;
import com.mathmod.cipher.CipherLimits;
import com.mathmod.drawing.HandBonus;
import com.mathmod.knowledge.Experience;
import com.mathmod.ruin.GreatRuin;
import com.mathmod.ruin.GreatRuinRule;
import com.mathmod.ruin.Ruin;
import com.mathmod.ruin.RuinRarity;
import com.mathmod.ruin.SmallRuinRule;
import com.mathmod.structure.StructureRule;
import com.mathmod.tables.Balance;
import com.mathmod.tables.MaterialEdit;
import com.mathmod.tables.Property;
import com.mathmod.tables.RitualSwitch;
import com.mathmod.tables.RuneEdit;
import com.mathmod.tables.TheoremEdit;
import com.mathmod.tables.TradeList;
import com.mathmod.util.NamespacedId;
import com.mathmod.util.Nearest;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * The files that server scripts write with {@code MathMod.change} and {@code MathMod.add}. A script says only the fields it wants,
 * and a mistake is told at its line. A wrong file is still written: the game refuses it by itself, and keeps the last valid one.
 */
final class PackFiles {
    private static final String END = ".json";
    private static final String RARITY = "ruin_rarity";
    private static final Map<String, Kind> KINDS = kinds();

    private final Path shipped;
    private final Function<String, Collection<String>> named;
    private final Consumer<String> trouble;
    private final Map<String, JsonObject> files = new LinkedHashMap<>();

    /**
     * @param brief a field left out keeps its value, so a file with only the changed fields is enough. The others have to be whole
     * @param check  refuses a wrong file, as the game will. {@code null} where only the game can tell
     */
    private record Kind(boolean one, boolean brief, BiConsumer<String, JsonObject> check) {
    }

    /**
     * @param shipped the folder data/mathmod/mathmod of the mod
     * @param named   what the mod has of a kind besides files, such as runes. Whole names, with the mod before them
     */
    PackFiles(Path shipped, Function<String, Collection<String>> named, Consumer<String> trouble) {
        this.shipped = shipped;
        this.named = named;
        this.trouble = trouble;
    }

    private static Map<String, Kind> kinds() {
        Map<String, Kind> kinds = new TreeMap<>();
        BiConsumer<String, Consumer<JsonElement>> one = (name, check) -> kinds.put(name, new Kind(true, true, (id, file) -> check.accept(file)));
        one.accept("prices", Balance::parsePrices);
        one.accept("ranges", Balance::parseRanges);
        one.accept("remainder", RemainderSettings::parse);
        one.accept("ruin_map", RuinMapSettings::parse);
        one.accept("hand_drawing", HandBonus::parse);
        one.accept("ciphers", CipherLimits::parse);
        kinds.put("mathemagician_trades", new Kind(true, false, (id, file) -> TradeList.parse(file)));
        BiConsumer<String, Consumer<JsonElement>> some = (name, check) -> kinds.put(name, new Kind(false, true, (id, file) -> check.accept(file)));
        some.accept("materials", MaterialEdit::parse);
        some.accept("runes", RuneEdit::parse);
        some.accept("theorems", TheoremEdit::parse);
        some.accept("rituals", file -> RitualSwitch.parse(file));
        kinds.put("small_ruins", new Kind(false, true, (id, file) -> Arrays.stream(Ruin.values()).filter(ruin -> id.equals("mathmod:" + ruin.getSerializedName()))
                .findFirst().ifPresent(ruin -> SmallRuinRule.parse(ruin, file))));
        kinds.put("great_ruins", new Kind(false, true, (id, file) -> Arrays.stream(GreatRuin.values()).filter(ruin -> id.equals("mathmod:" + ruin.id()))
                .findFirst().ifPresent(ruin -> GreatRuinRule.parse(ruin, file))));
        kinds.put(RARITY, new Kind(false, true, (id, file) -> RuinRarity.parse(file)));
        kinds.put("structures", new Kind(false, false, StructureRule::parse));
        kinds.put("properties", new Kind(false, false, Property::parse));
        kinds.put("experiences", new Kind(false, false, (id, file) -> Experience.parse(NamespacedId.parse(id), file)));
        for (String name : new String[]{"world_ciphers", "epiphanies", "discoveries", "knowledge_aliases", "traditions", "manuscripts", "manuscript_aliases",
                "manuscript_acquisition", "dimension_constants", "environment", "physics"}) {
            kinds.put(name, new Kind(false, false, null));
        }
        return kinds;
    }

    /** Changes something that is already there. What is left out stays, and {@code null} takes a field away. */
    void change(String name, JsonObject fields) {
        Place place = place(name);
        if (place == null) {
            return;
        }
        JsonObject base = files.get(place.file());
        if (base == null) {
            Set<String> there = there(place);
            if (!there.contains(place.id())) {
                Set<String> plain = new TreeSet<>();
                there.forEach(id -> plain.add(id.startsWith("mathmod:") ? id.substring(8) : id));
                trouble.accept(name + ": there is nothing with this name to change" + Nearest.hint(place.plain(), plain)
                        + (place.kind().one() || RARITY.equals(place.folder()) ? "" : ". For something new, use MathMod.add"));
                return;
            }
            base = place.kind().brief() ? new JsonObject() : shipped(place);
        }
        put(name, place, over(base, fields));
    }

    /** Something new, with every field it needs. */
    void add(String name, JsonObject fields) {
        Place place = place(name);
        if (place == null) {
            return;
        }
        if (files.containsKey(place.file()) || there(place).contains(place.id())) {
            trouble.accept(name + ": this name is taken. To change what is there, use MathMod.change");
        } else if (RARITY.equals(place.folder())) {
            trouble.accept(name + ": there are only small_ruins and great_ruins. To change them, use MathMod.change");
        } else {
            put(name, place, over(new JsonObject(), fields));
        }
    }

    private void put(String name, Place place, JsonObject file) {
        if (!file.has("schema_version") && !RARITY.equals(place.folder())) {
            file.addProperty("schema_version", 1);
        }
        try {
            if (place.kind().check() != null) {
                place.kind().check().accept(place.name(), file);
            }
        } catch (RuntimeException exception) {
            trouble.accept(name + ": " + exception.getMessage());
            // The server does not open with a wrong rarity, so that one is never written.
            if (RARITY.equals(place.folder())) {
                return;
            }
        }
        files.put(place.file(), file);
    }

    /** The files to write, each with its place in the data of a pack. */
    Map<String, JsonObject> written() {
        Map<String, JsonObject> written = new LinkedHashMap<>();
        files.forEach((file, json) -> {
            if (file.startsWith("mathmod:mathmod/" + RARITY + "/")) {
                String set = file.substring(("mathmod:mathmod/" + RARITY + "/").length());
                written.put("mathmod:" + RuinRarity.FOLDER + "/" + set, RuinRarity.over(read(shipped.resolveSibling(RuinRarity.FOLDER).resolve(set)), json));
            } else {
                written.put(file, json);
            }
        });
        return written;
    }

    /** @param folder of the kind; empty for a file that stands alone */
    private record Place(Kind kind, String folder, String space, String path) {
        /** As the game calls it: {@code mathmod:lathe}. */
        String name() {
            return space + ":" + path;
        }

        /** With its folder: {@code mathmod:structures/lathe}. */
        String id() {
            return space + ":" + plain();
        }

        String plain() {
            return folder.isEmpty() ? path : folder + "/" + path;
        }

        String file() {
            return space + ":mathmod/" + plain() + END;
        }
    }

    private Place place(String name) {
        NamespacedId id = NamespacedId.tryParse(name.contains(":") ? name : "mathmod:" + name).orElse(null);
        if (id == null) {
            trouble.accept(name + ": this is not a name. Write it as structures/lathe, or my_pack:structures/lathe");
            return null;
        }
        String path = id.path().endsWith(END) ? id.path().substring(0, id.path().length() - END.length()) : id.path();
        int slash = path.indexOf('/');
        String head = slash < 0 ? path : path.substring(0, slash);
        Kind kind = KINDS.get(head);
        if (kind == null) {
            trouble.accept(name + ": MathMod has no files called " + head + Nearest.hint(head, KINDS.keySet()) + ". It has " + String.join(", ", KINDS.keySet()));
            return null;
        }
        if (kind.one() ? slash >= 0 || !id.namespace().equals("mathmod") : slash < 0 || slash == path.length() - 1) {
            trouble.accept(name + (kind.one() ? ": there is only one, called just " + head : ": say which one, as in " + head + "/name"));
            return null;
        }
        return kind.one() ? new Place(kind, "", "mathmod", path) : new Place(kind, head, id.namespace(), path.substring(slash + 1));
    }

    /** Everything of the kind that already has a name. */
    private Set<String> there(Place place) {
        if (place.kind().one()) {
            return Set.of(place.id());
        }
        Set<String> there = new TreeSet<>();
        if (RARITY.equals(place.folder())) {
            return Set.of("mathmod:" + RARITY + "/small_ruins", "mathmod:" + RARITY + "/great_ruins");
        }
        named.apply(place.folder()).forEach(id -> there.add(id.replaceFirst(":", ":" + place.folder() + "/")));
        Path folder = shipped.resolve(place.folder());
        if (Files.isDirectory(folder)) {
            try (Stream<Path> found = Files.walk(folder)) {
                found.map(file -> folder.relativize(file).toString().replace('\\', '/')).filter(file -> file.endsWith(END))
                        .forEach(file -> there.add("mathmod:" + place.folder() + "/" + file.substring(0, file.length() - END.length())));
            } catch (IOException exception) {
                throw new IllegalStateException("Cannot read " + folder, exception);
            }
        }
        return there;
    }

    private JsonObject shipped(Place place) {
        Path file = shipped.resolve(place.plain() + END);
        return Files.exists(file) ? read(file) : new JsonObject();
    }

    private static JsonObject read(Path file) {
        try (Reader reader = Files.newBufferedReader(file)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read " + file, exception);
        }
    }

    /** Groups are changed field by field, lists are replaced. */
    private static JsonObject over(JsonObject base, JsonObject fields) {
        JsonObject result = base.deepCopy();
        for (Map.Entry<String, JsonElement> field : fields.entrySet()) {
            JsonElement value = field.getValue();
            if (value == null || value.isJsonNull()) {
                result.remove(field.getKey());
            } else if (value.isJsonObject()) {
                JsonElement here = result.get(field.getKey());
                result.add(field.getKey(), over(here != null && here.isJsonObject() ? here.getAsJsonObject() : new JsonObject(), value.getAsJsonObject()));
            } else {
                result.add(field.getKey(), value.deepCopy());
            }
        }
        return result;
    }
}
