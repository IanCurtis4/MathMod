package com.mathmod.ritual;

import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.ritual.Voices.Sung;
import com.mathmod.structure.Cell;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VoicesTest {
    private static final Cell NORTH = new Cell(0, 1, -3);

    @Test
    void aRatioIsOfSmallWholeNumbers() {
        Map<Integer, String> consonant = Map.ofEntries(Map.entry(0, "1:1"), Map.entry(3, "6:5"), Map.entry(4, "5:4"), Map.entry(5, "4:3"),
                Map.entry(7, "3:2"), Map.entry(8, "8:5"), Map.entry(9, "5:3"), Map.entry(12, "2:1"), Map.entry(15, "12:5"), Map.entry(16, "5:2"),
                Map.entry(17, "8:3"), Map.entry(19, "3:1"), Map.entry(20, "16:5"), Map.entry(21, "10:3"), Map.entry(24, "4:1"));
        for (int halfTones = 0; halfTones < Voices.NOTES; halfTones++) {
            Optional<Voices.Ratio> ratio = Voices.ratio(halfTones);
            assertEquals(Optional.ofNullable(consonant.get(halfTones)), ratio.map(Voices.Ratio::toString), halfTones + " half tones");
            double tempered = Math.pow(2.0D, halfTones / 12.0D);
            ratio.ifPresent(found -> assertEquals(tempered, (double) found.high() / found.low(), 0.01D * tempered, "a note block sounds almost like it"));
        }
    }

    @Test
    void eachVoiceAddsTheShareOfTheCrestsThatItMeets() {
        assertEquals(4.0D, choir(0, 12, 19, 24).gain(), 1.0E-9D, "1, 2, 3 and 4 swings meet at every crest of the bass");
        assertEquals(2.75D, choir(0, 4, 7, 12).gain(), 1.0E-9D);
        assertEquals(2.75D, choir(19, 7, 14, 11).gain(), 1.0E-9D, "the same chord from another note, and in another order");
        assertEquals("[5:4, 1:1, 3:2, 2:1]", ratios(choir(11, 7, 14, 19)).toString());
    }

    @Test
    void everyTwoVoicesMustSoundWell() {
        assertTrue(choir(0, 4, 7, 12).agree());
        assertTrue(!choir(0, 5, 7, 12).agree(), "the fourth and the fifth stand a whole tone apart");
        assertTrue(!choir(0, 0, 7, 12).agree(), "two voices on the same note are one");
        assertArrayEquals(new int[]{0, 0, 0, 5}, Voices.touches(new int[]{0, 4, 7, 7}));
        assertArrayEquals(new int[]{0, 2, 0, 0}, Voices.touches(new int[]{0, 10, 19, 24}), "only the voice that is out of tune has to change");
        assertEquals(22, Arrays.stream(Voices.touches(new int[]{0, 0, 0, 0})).sum(), "new note blocks are nearest to 0, 3, 7 and 12");
        assertEquals(3, IntStream.of(Voices.touches(new int[]{0, 0, 0, 0})).filter(touches -> touches > 0).count());
        assertArrayEquals(new int[]{0, 2, 0, 0}, Voices.touches(new int[]{24, 23, 7, 12}), "a note block starts over after its last note");
    }

    @Test
    void whatTheTouchesPromiseIsAChord() {
        for (int[] notes : new int[][]{{0, 0, 0, 0}, {24, 24, 24, 24}, {1, 2, 3, 4}, {24, 23, 22, 21}, {0, 6, 13, 18}, {5, 5, 17, 11}}) {
            int[] touches = Voices.touches(notes);
            int[] tuned = IntStream.range(0, notes.length).map(i -> (notes[i] + touches[i]) % Voices.NOTES).toArray();
            assertTrue(choir(tuned).agree(), Arrays.toString(notes) + " to " + Arrays.toString(tuned));
        }
    }

    @Test
    void fourNoteBlocksAQuarterTurnApartAreAChoir() {
        Map<Cell, Sung> noteBlocks = new HashMap<>();
        Cell cell = NORTH;
        for (int note : new int[]{0, 12, 19}) {
            noteBlocks.put(cell, new Sung(note, false));
            cell = cell.turned();
        }
        assertEquals(Optional.empty(), Voices.best(noteBlocks), "three are none");
        noteBlocks.put(cell, new Sung(24, true));
        Voices muffled = Voices.best(noteBlocks).orElseThrow();
        assertEquals(List.of(cell), muffled.wrong(), "a voice with something on top is not heard");
        assertEquals(List.of(NORTH, new Cell(3, 1, 0), new Cell(0, 1, 3), new Cell(-3, 1, 0)), muffled.cells(), "clockwise from the north");
        Cell outer = new Cell(2, 0, -4);
        for (int note : new int[]{0, 4, 7, 12}) {
            noteBlocks.put(outer, new Sung(note, false));
            outer = outer.turned();
        }
        assertEquals(2.75D, Voices.best(noteBlocks).orElseThrow().gain(), 1.0E-9D, "the ones that are in tune sing");
    }

    @Test
    void onlyPushesThatWavesMeasureAreSung() {
        Answer wave = new Answer.Gathered(4, 0, 2);
        assertEquals(Optional.of(Ritual.CHOIR), Ritual.of(circle(push(wave))));
        assertEquals(Optional.of(Ritual.CHOIR), Ritual.of(circle(push(wave), push(wave))));
        assertEquals(Optional.empty(), Ritual.of(circle(push(wave), push(new Answer.Symbol(Sign.IMPULSE, 4)))), "every triangle needs its wave");
        assertEquals(Optional.empty(), Ritual.of(circle()));
    }

    @Test
    void windsAreNamedByTheMap() {
        assertEquals(List.of("north", "northeast", "east", "southeast", "south", "southwest", "west", "northwest"), List.of(Winds.of(0, -3), Winds.of(3, -3),
                Winds.of(3, 1), Winds.of(2, 2), Winds.of(-1, 3), Winds.of(-3, 3), Winds.of(-3, 0), Winds.of(-2, -3)));
    }

    private static Voices choir(int... notes) {
        Map<Cell, Sung> noteBlocks = new HashMap<>();
        Cell cell = NORTH;
        for (int note : notes) {
            noteBlocks.put(cell, new Sung(note, false));
            cell = cell.turned();
        }
        return Voices.best(noteBlocks).orElseThrow();
    }

    private static List<String> ratios(Voices voices) {
        return voices.voices().stream().map(voice -> voices.ratio(voice).toString()).toList();
    }

    private static CircleReading circle(Phrase... phrases) {
        return new CircleReading(List.of(phrases), List.of(), 0.0D, 0.0D, null);
    }

    private static Phrase push(Answer howMuch) {
        return new Phrase(Kind.PUSH, Spot.CENTER, List.of(new Answer.Symbol(Sign.SELF, 0), new Answer.Symbol(Sign.UP, 0), howMuch), null);
    }
}
