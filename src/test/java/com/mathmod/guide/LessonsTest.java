package com.mathmod.guide;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mathmod.drawing.AlloyDisc;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChamberDrawing;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.DrawnFigures;
import com.mathmod.drawing.NetworkReading;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.RollDrawing;
import com.mathmod.drawing.Spot;
import com.mathmod.figure.ChalkFigure.Cell;
import com.mathmod.figure.Freehand;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LessonsTest {
    /** Three lines under the model in a small window. */
    private static final int MOST_LETTERS = 135;

    /** Nobody can lay an instrument beside a spot, so a lesson that does would teach something wrong. */
    @Test
    void everyClickIsOnASpotThatIsThere() {
        for (Lesson lesson : Lessons.ALL) {
            for (Step step : lesson.steps()) {
                double time = 0.0D;
                for (Step.Act act : step.acts()) {
                    ChalkDrawing drawing = step.at(time).writing().done();
                    List<Spot> spots = act.piece().mark() == null ? drawing.spots() : drawing.markSpots();
                    for (Spot click : act.clicks()) {
                        // Chalk also goes on a line of blocks that is there by now.
                        boolean onBlock = act.piece().mark() != null && lesson.steps().stream().flatMap(any -> any.puts().stream()).anyMatch(put ->
                                put.block().startsWith("mathmod:chalk_glyph") && click.same(new Spot(put.cell().x(), put.cell().z())));
                        // The string also takes a straight line in place of its second nail.
                        boolean onLine = step.tool() == Step.Tool.STRING && drawing.lineAt(click, Spot.SAME).isPresent();
                        assertTrue(onBlock || onLine || spots.stream().anyMatch(click::same), () -> lesson.id() + " clicks on nothing at " + click);
                    }
                    time += act.piece().ticks();
                }
            }
        }
    }

    /** The blocks of the lesson are read as the Anchor reads them. */
    @Test
    void theFigureDrawnByHandPushesWithItsBonus() {
        Lesson lesson = Lessons.of("hand");
        Map<Cell, String> floor = new HashMap<>();
        lesson.steps().forEach(step -> step.puts().forEach(put -> floor.put(new Cell(put.cell().x(), put.cell().z()), put.block())));
        Set<Cell> corners = new HashSet<>();
        floor.forEach((cell, block) -> {
            if (block.contains("corner=true")) {
                corners.add(cell);
            }
        });
        Freehand hand = Freehand.read(lesson.steps().getLast().after(), floor.keySet(), corners, corners).orElseThrow();
        assertTrue(hand.circle().found() && corners.size() == 3, () -> "" + hand.trouble());
        assertEquals(5, hand.circle().phrases().getFirst().dots(Phrase.Question.HOW_MUCH, 4));
    }

    @Test
    void whatIsDrawnStepByStepIsTheWholeDrawing() {
        for (Lesson lesson : Lessons.ALL) {
            ChalkDrawing before = ChalkDrawing.EMPTY;
            for (Step step : lesson.steps()) {
                assertEquals(step.leaves() ? ChalkDrawing.EMPTY : before, step.before(), lesson.id());
                assertEquals(step.after(), step.at(step.ticks()).writing().done(), lesson.id());
                before = step.after();
            }
        }
    }

    @Test
    void theFiguresAreExact() {
        for (Map.Entry<String, Integer> figure : Map.of("triangle", 3, "square", 4, "hexagon", 6, "pentagon", 5, "star", 5).entrySet()) {
            Step last = Lessons.of(figure.getKey()).steps().getLast();
            assertTrue(DrawnFigures.figures(last.after(), Spot.CENTER).stream().anyMatch(found -> found.corners() == figure.getValue()
                    && found.step() == (figure.getKey().equals("star") ? 2 : 1)), figure.getKey());
            assertTrue(last.after().strokes().stream().noneMatch(stroke -> stroke.guide()), figure.getKey());
        }
    }

    /** What a lesson draws has to be what the Anchor reads, and the screen has to find the lesson by it. */
    @Test
    void theDrawingsSayWhatTheLessonsTell() {
        for (Lesson lesson : Lessons.ALL) {
            ChalkDrawing drawing = lesson.steps().getLast().after();
            CircleReading circle = CircleReading.of(drawing);
            NetworkReading network = NetworkReading.of(drawing);
            switch (lesson.group()) {
                case CIRCLES -> {
                    assertTrue(circle.found(), () -> lesson.id() + ": " + circle.trouble());
                    // The last Anchor of a chain tells nobody, and what the others say has a note.
                    assertEquals(lesson, Lessons.like("", lesson.id().equals("chain") ? lesson.steps().get(2).after() : drawing));
                }
                // Nothing is drawn below a piece that does not speak of it.
                case RITUALS -> assertTrue(Set.of("doorway", "structure", "shoal", "twins", "world", "rooms", "plotter", "builder").contains(lesson.id()) || circle.found() || circle.slice().isPresent() || network.found(), () -> lesson.id() + ": " + circle.trouble());
                case NETWORK -> {
                    assertTrue(network.found() || lesson.id().equals("alloy") && AlloyDisc.of(drawing).isPresent(), () -> lesson.id() + ": " + network.trouble());
                    if (!Set.of("sheet", "union").contains(lesson.id())) {
                        assertEquals(lesson, Lessons.like("", drawing));
                    }
                }
                case FIGURES -> assertNotNull(Lessons.like("", drawing));
                // The corners of a great figure do not fit in a lesson, so that one shows only its shape.
                case GREAT -> {
                    assertEquals(lesson.id().equals("roll"), RollDrawing.is(drawing), lesson.id());
                    assertEquals(lesson.id().equals("chamber"), ChamberDrawing.is(drawing), lesson.id());
                }
            }
        }
        assertEquals(4, NetworkReading.of(Lessons.of("union").steps().getLast().after()).sight());
        assertEquals("choir", Lessons.like("ritual.mathmod.choir.title", ChalkDrawing.EMPTY).id());
        assertEquals("ward", Lessons.like("great.mathmod.ward", ChalkDrawing.EMPTY).id());
        assertEquals("spread", Lessons.like("great.mathmod.spread_push", ChalkDrawing.EMPTY).id());
        assertEquals("nexus", Lessons.like("great.mathmod.nexus", ChalkDrawing.EMPTY).id());
        assertEquals("drill", Lessons.like("great.mathmod.drill", ChalkDrawing.EMPTY).id());
        assertEquals("descent", Lessons.like("great.mathmod.descent", ChalkDrawing.EMPTY).id());
        assertEquals("points", Lessons.like("", ChalkDrawing.EMPTY).id());
    }

    @Test
    void everyStepIsToldInBothLanguagesAndFits() throws IOException {
        for (String language : List.of("en_us", "pt_br")) {
            JsonObject texts = JsonParser.parseString(Files.readString(Path.of("src/main/resources/assets/mathmod/lang/" + language + ".json"))).getAsJsonObject();
            Set<String> told = new HashSet<>();
            for (Lesson lesson : Lessons.ALL) {
                assertTrue(texts.has(lesson.titleKey()), lesson.titleKey());
                told.add(lesson.titleKey());
                for (int step = 0; step < lesson.steps().size(); step++) {
                    String key = lesson.textKey(step);
                    assertTrue(texts.has(key), key);
                    told.add(key);
                    int letters = texts.get(key).getAsString().length();
                    assertTrue(letters <= MOST_LETTERS, () -> language + " " + key + " has " + letters + " letters");
                }
            }
            texts.keySet().stream().filter(key -> key.startsWith("guide.mathmod.") && !key.startsWith("guide.mathmod.group.") && !key.startsWith("guide.mathmod.screen."))
                    .forEach(key -> assertTrue(told.contains(key), () -> key + " belongs to no step"));
        }
    }

    @Test
    void theStructuresAreThoseOfTheManual() {
        assertEquals(4, ManualStructures.read("rituals/correspondence_altar").stream().filter(put -> put.block().equals("mathmod:witness_pedestal")).count());
        Step solid = Lessons.of("lathe").steps().getLast();
        assertTrue(solid.puts().size() > 200, () -> "a dome of " + solid.puts().size() + " blocks");
        for (Lesson lesson : Lessons.ALL) {
            assertTrue(lesson.reach() <= 10 && lesson.height() <= 12, () -> lesson.id() + " is " + lesson.reach() + " wide and " + lesson.height() + " high");
        }
    }

    @Test
    void aStepIsDoneFirstAndThenRead() {
        Playback playback = new Playback(List.of(10.0D, 0.0D, 20.0D), List.of(5.0D, 5.0D, 5.0D));
        assertEquals(45.0D, playback.ticks());
        assertEquals(new Playback.Moment(0, 10.0D), playback.at(12.0D));
        assertEquals(new Playback.Moment(1, 0.0D), playback.at(15.0D));
        assertEquals(new Playback.Moment(2, 1.0D), playback.at(21.0D));
        assertEquals(new Playback.Moment(2, 20.0D), playback.at(100.0D));
    }

    @Test
    void theItemsOpenTheirLessons() {
        assertEquals("symbols", Lessons.about("blue_chalk").orElseThrow().id());
        assertEquals("points", Lessons.about("ruler").orElseThrow().id());
        assertTrue(Lessons.about("field_ledger").isEmpty());
    }
}
