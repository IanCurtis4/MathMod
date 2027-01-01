package com.mathmod.knowledge;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mathmod.util.NamespacedId;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExperienceTest {
    private static final NamespacedId ID = NamespacedId.parse("mathmod:fall");

    private static Trial trial(String heat, String wax, String strength) {
        return new Trial("push", Map.of("fall_heat", heat, "wax", wax), Map.of("strength", strength));
    }

    private static Experience experience(double least) {
        return new Experience(ID, "title", "fall_heat", List.of("strength"), least, List.of());
    }

    @Test
    void oneThingAtATimeShowsSomething() {
        Trial before = trial("4/4", "false", "4");
        Optional<Experience.Note> note = experience(1).shown(before, trial("7/1", "false", "6"));
        assertEquals(new Experience.Note("fall_heat", "4/4", "7/1", "strength", "4", "6"), note.orElseThrow());
        assertTrue(experience(1).shown(before, trial("7/1", "true", "6")).isEmpty(), "two things changed");
        assertTrue(experience(1).shown(before, trial("4/4", "true", "6")).isEmpty(), "it was the other one");
        assertTrue(experience(1).shown(before, trial("7/1", "false", "4")).isEmpty(), "nothing came of it");
        assertTrue(experience(3).shown(before, trial("7/1", "false", "6")).isEmpty(), "too little came of it");
        assertTrue(new Trial("other", before.place(), before.seen()).changed(before).isEmpty(), "another drawing");
        assertEquals(Optional.of("fall_heat"), trial("7/1", "false", "4").changed(new Trial("push", Map.of("wax", "false"), Map.of())), "a line that was not there");
    }

    @Test
    void aSecondGapIsAGapToo() {
        Experience rule = new Experience(ID, "title", "gap", List.of("strength"), 1, List.of());
        Trial before = new Trial("cipher", Map.of("gap", "up", "gap#2", "4"), Map.of("strength", "4"));
        assertEquals(new Experience.Note("gap", "4", "8", "strength", "4", "8"), rule.shown(before, new Trial("cipher", Map.of("gap", "up", "gap#2", "8"), Map.of("strength", "8"))).orElseThrow());
        assertTrue(rule.shown(before, new Trial("cipher", Map.of("gap", "gaze", "gap#2", "8"), Map.of("strength", "8"))).isEmpty(), "two of them changed");
    }

    @Test
    void theNotebookKeepsTheLastOfEachDrawing() {
        Notebook book = Notebook.EMPTY.with(trial("4/4", "false", "4")).with(trial("7/1", "false", "6"));
        assertEquals(List.of(trial("7/1", "false", "6")), book.trials());
        for (int i = 0; i < Notebook.MOST + 5; i++) {
            book = book.with(new Trial("drawing " + i, Map.of(), Map.of()));
        }
        assertEquals(Notebook.MOST, book.trials().size());
        assertEquals("drawing " + (Notebook.MOST + 4), book.trials().getLast().what());
        book = book.with(experience(1), new Experience.Note("fall_heat", "4/4", "7/1", "strength", "4", "6"));
        assertEquals(book, Notebook.CODEC.parse(JsonOps.INSTANCE, Notebook.CODEC.encodeStart(JsonOps.INSTANCE, book).getOrThrow()).getOrThrow());
        assertTrue(Notebook.SHOWN.parse(JsonOps.INSTANCE, Notebook.SHOWN.encodeStart(JsonOps.INSTANCE, book).getOrThrow()).getOrThrow().trials().isEmpty());
    }

    @Test
    void theFilesOfTheModCanBeRead() throws Exception {
        for (String name : List.of("fall", "node", "isolate", "exchange", "limit", "turn", "rule", "shell", "scale", "motion")) {
            Path file = Path.of("src/main/resources/data/mathmod/mathmod/experiences", name + ".json");
            Experience read = Experience.parse(NamespacedId.of("mathmod", name), JsonParser.parseString(Files.readString(file)));
            assertEquals("mathmod:experience/" + name, read.epiphany().toString());
        }
    }

    @Test
    void aWrongFileSaysWhy() {
        JsonObject json = JsonParser.parseString("{\"schema_version\":1,\"title_key\":\"t\",\"changes\":\"wind\",\"sees\":[\"strength\"]}").getAsJsonObject();
        assertTrue(assertThrows(IllegalArgumentException.class, () -> Experience.parse(ID, json)).getMessage().contains("wind"));
        json.addProperty("changes", "wax");
        assertEquals("wax", Experience.parse(ID, json).changes());
        json.addProperty("chnages", "wax");
        assertThrows(IllegalArgumentException.class, () -> Experience.parse(ID, json));
    }
}
