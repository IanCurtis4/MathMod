package com.mathmod.tables;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mathmod.program.ProgramText;
import com.mathmod.program.TalismanPreset;
import com.mathmod.program.TalismanPreset.Category;
import com.mathmod.program.TalismanPreset.Provenance;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;
import com.mojang.serialization.JsonOps;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * What {@code data/<namespace>/mathmod/theorems/<name>.json} says about one ready-made magic. A field that is {@code null} was
 * left out, and stays as the mod has it. What it costs is never here, because its runes say that.
 *
 * @param tradition who found it, as the list says
 * @param program   what it does, as a talisman keeps it
 */
public record TheoremEdit(@Nullable Boolean enabled, @Nullable Category category, @Nullable Provenance tradition, @Nullable String name, @Nullable String hint,
                          @Nullable String formula, @Nullable String shortFormula, @Nullable String icon, @Nullable ProgramGraph program) {
    public static final String FOLDER = "mathmod/theorems";
    private static final Set<String> FIELDS = Set.of("schema_version", "enabled", "category", "tradition", "name", "hint", "formula", "short_formula", "icon", "program");
    /** Letters of the program in the file. The largest one that a talisman takes is shorter. */
    private static final int LONGEST_PROGRAM = 32 * 1024;
    /** This rune only says that a plan happens, which says nothing about it. */
    private static final String HAPPENS = "mathmod:execute_effect_plan";

    public static TheoremEdit parse(JsonElement element) {
        Fields file = Fields.file(element, FIELDS);
        return new TheoremEdit(file.yesOrNo("enabled"), named(file, "category", Category.values()), named(file, "tradition", Provenance.values()), file.text("name"),
                file.text("hint"), file.text("formula"), file.text("short_formula"), file.text("icon"), file.has("program") ? program(file.json().get("program")) : null);
    }

    private static <T extends Enum<T>> T named(Fields file, String field, T[] all) {
        String name = file.text(field);
        return name == null ? null : Arrays.stream(all).filter(one -> id(one).equals(name)).findFirst().orElseThrow(() ->
                new IllegalArgumentException(field + " must be one of " + Arrays.stream(all).map(TheoremEdit::id).toList() + ", got " + name));
    }

    private static String id(Enum<?> one) {
        return one.name().toLowerCase(Locale.ROOT);
    }

    private static ProgramGraph program(JsonElement element) {
        if (element.toString().length() > LONGEST_PROGRAM) {
            throw new IllegalArgumentException("program must have at most " + LONGEST_PROGRAM + " letters");
        }
        return ProgramGraph.CODEC.parse(JsonOps.INSTANCE, element).getOrThrow(message -> new IllegalArgumentException("program: " + message));
    }

    boolean off() {
        return Boolean.FALSE.equals(enabled);
    }

    /**
     * @param declared the magic as the mod has it, or {@code null} for a new one
     * @param button   the number that a click on it sends
     */
    TalismanPreset over(String id, @Nullable TalismanPreset declared, int button) {
        if (declared == null) {
            if (id.startsWith("mathmod:")) {
                throw new IllegalArgumentException("the mod has no theorem " + id + ". A new one needs a namespace of its own");
            }
            if (name == null || program == null) {
                throw new IllegalArgumentException("a new theorem needs the field " + (name == null ? "name" : "program"));
            }
        }
        // The old words would say what the old program does.
        String says = formula != null ? formula : program != null ? ProgramText.of(program) : declared.formula();
        String brief = shortFormula != null ? shortFormula : formula != null || program != null ? says : declared.catalogFormula();
        return new TalismanPreset(button, id, or(category, declared == null ? Category.CONTROL : declared.category()), or(name, declared == null ? null : declared.nameKey()),
                or(hint, declared == null ? name : declared.hintKey()), says, brief, or(icon, program != null ? icon(program) : declared.iconRuneId()),
                or(tradition, declared == null ? Provenance.CONVERGENT_EXERCISE : declared.provenance()), program == null ? declared.graphFactory() : () -> program);
    }

    /** The last thing that it does. */
    private static String icon(ProgramGraph program) {
        List<String> runes = program.nodes().stream().map(ProgramNode::runeId).filter(rune -> rune.startsWith("mathmod:") && !rune.equals(HAPPENS)).toList();
        return runes.isEmpty() ? HAPPENS : runes.getLast();
    }

    /** A whole file for this magic, which a pack can start from. */
    public static JsonObject file(TalismanPreset magic) {
        JsonObject json = new JsonObject();
        json.add("schema_version", new JsonPrimitive(1));
        json.addProperty("name", magic.nameKey());
        json.addProperty("hint", magic.hintKey());
        json.addProperty("category", id(magic.category()));
        json.addProperty("tradition", id(magic.provenance()));
        json.addProperty("formula", magic.formula());
        json.addProperty("short_formula", magic.catalogFormula());
        json.addProperty("icon", magic.iconRuneId());
        json.add("program", ProgramGraph.CODEC.encodeStart(JsonOps.INSTANCE, magic.graph()).getOrThrow());
        return json;
    }

    /** The same for a program that somebody wrote. */
    public static JsonObject file(String name, ProgramGraph program) {
        return file(new TheoremEdit(null, null, null, name, null, null, null, null, program).over("pack:theorem", null, 0));
    }

    private static <T> T or(@Nullable T said, T otherwise) {
        return said == null ? otherwise : said;
    }
}
