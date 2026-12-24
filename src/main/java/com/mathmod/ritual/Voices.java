package com.mathmod.ritual;

import com.mathmod.structure.Cell;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Four note blocks around an Anchor, as the voices of one chord. Every two of them must stand to each other in a ratio of
 * small whole numbers. The lowest one is the bass: a voice that swings p times while the bass swings q times meets it at
 * every q-th crest, so it adds one part in q to a wave. The bass itself adds one.
 *
 * @param voices clockwise from the north
 */
public record Voices(List<Voice> voices) implements Testimony {
    /** The notes of a note block. Each one is half a tone above the one before. */
    public static final int NOTES = 25;
    private static final int OCTAVE = 12;
    private static final int COUNT = 4;
    /** Every set of notes that is a chord, the lowest note first. */
    private static final List<int[]> CHORDS = chords();

    /** What one note block sings. @param muffled true when something on top of it keeps it silent */
    public record Sung(int note, boolean muffled) {
    }

    /** @param touches how many more touches bring it in tune with the others, or 0 */
    public record Voice(Cell cell, int note, boolean muffled, int touches) {
        boolean ready() {
            return !muffled && touches == 0;
        }
    }

    /** So many swings of the higher note for so many of the lower one. */
    public record Ratio(int high, int low) {
        /** One octave more doubles the swings of the higher note. */
        private Ratio octavesUp(int octaves) {
            return octaves == 0 ? this
                    : (low % 2 == 0 ? new Ratio(high, low / 2) : new Ratio(high * 2, low)).octavesUp(octaves - 1);
        }

        @Override
        public String toString() {
            return high + ":" + low;
        }
    }

    public Voices {
        voices = List.copyOf(voices);
    }

    /** The ones that need the fewest changes. Empty when no four note blocks stand a quarter turn apart. */
    public static Optional<Voices> best(Map<Cell, Sung> noteBlocks) {
        return Ritual.CHOIR.groups(noteBlocks.keySet()).stream().map(group -> of(group, noteBlocks)).min(BEST);
    }

    private static Voices of(Set<Cell> group, Map<Cell, Sung> noteBlocks) {
        List<Cell> cells = group.stream().sorted(Comparator.comparingDouble(Voices::turn)).toList();
        int[] touches = touches(cells.stream().mapToInt(cell -> noteBlocks.get(cell).note()).toArray());
        List<Voice> voices = new ArrayList<>();
        for (int i = 0; i < touches.length; i++) {
            Sung sung = noteBlocks.get(cells.get(i));
            voices.add(new Voice(cells.get(i), sung.note(), sung.muffled(), touches[i]));
        }
        return new Voices(voices);
    }

    private static double turn(Cell cell) {
        double turn = Math.atan2(cell.x(), -cell.z());
        return turn < 0.0D ? turn + 2.0D * Math.PI : turn;
    }

    /** How two notes stand to each other when they sound well together, rounded as a note block rounds them. */
    static Optional<Ratio> ratio(int halfTones) {
        Ratio within = switch (halfTones % OCTAVE) {
            case 0 -> new Ratio(1, 1);
            case 3 -> new Ratio(6, 5);
            case 4 -> new Ratio(5, 4);
            case 5 -> new Ratio(4, 3);
            case 7 -> new Ratio(3, 2);
            case 8 -> new Ratio(8, 5);
            case 9 -> new Ratio(5, 3);
            default -> null;
        };
        return Optional.ofNullable(within).map(ratio -> ratio.octavesUp(halfTones / OCTAVE));
    }

    private static List<int[]> chords() {
        List<int[]> chords = new ArrayList<>();
        add(chords, new int[COUNT], 0);
        return chords;
    }

    /** Adds every chord that starts with the notes chosen so far. */
    private static void add(List<int[]> chords, int[] notes, int chosen) {
        if (chosen == COUNT) {
            chords.add(notes.clone());
            return;
        }
        for (int note = chosen == 0 ? 0 : notes[chosen - 1] + 1; note < NOTES; note++) {
            int next = note;
            if (Arrays.stream(notes, 0, chosen).allMatch(other -> ratio(next - other).isPresent())) {
                notes[chosen] = note;
                add(chords, notes, chosen + 1);
            }
        }
    }

    /** What makes a chord of these notes: as few note blocks as possible to touch, and then as few touches. */
    static int[] touches(int[] notes) {
        int[] best = null;
        for (int[] chord : CHORDS) {
            best = fewest(notes, chord.clone(), new int[COUNT], 0, best);
        }
        return best;
    }

    /** Tries every way to share the notes of a chord among the voices from this one on. */
    private static int[] fewest(int[] notes, int[] chord, int[] touches, int voice, int[] best) {
        if (voice == COUNT) {
            return best == null || effort(touches) < effort(best) ? touches.clone() : best;
        }
        for (int i = voice; i < COUNT; i++) {
            swap(chord, voice, i);
            touches[voice] = Math.floorMod(chord[voice] - notes[voice], NOTES);
            best = fewest(notes, chord, touches, voice + 1, best);
            swap(chord, voice, i);
        }
        return best;
    }

    private static void swap(int[] notes, int one, int other) {
        int note = notes[one];
        notes[one] = notes[other];
        notes[other] = note;
    }

    /** One note block more weighs more than any number of touches. */
    private static int effort(int[] touches) {
        return Arrays.stream(touches).map(count -> count == 0 ? 0 : COUNT * NOTES + count).sum();
    }

    @Override
    public List<Cell> cells() {
        return voices.stream().map(Voice::cell).toList();
    }

    @Override
    public List<Cell> wrong() {
        return voices.stream().filter(voice -> !voice.ready()).map(Voice::cell).toList();
    }

    /** How a voice of a chord in tune stands to the bass. */
    public Ratio ratio(Voice voice) {
        return ratio(voice.note() - voices.stream().mapToInt(Voice::note).min().orElseThrow()).orElseThrow();
    }

    /** How many times stronger a wave is with this chord, when it is in tune. */
    public double gain() {
        return voices.stream().mapToDouble(voice -> 1.0D / ratio(voice).low()).sum();
    }
}
