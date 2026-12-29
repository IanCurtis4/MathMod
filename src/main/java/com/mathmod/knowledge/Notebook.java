package com.mathmod.knowledge;

import com.mathmod.knowledge.Experience.Note;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * What a player tried lately, and what each experience showed for the first time.
 *
 * @param trials the last one with each drawing, the newest at the end
 * @param notes  by the id of the experience
 */
public record Notebook(List<Trial> trials, Map<String, Note> notes) {
    public static final Notebook EMPTY = new Notebook(List.of(), Map.of());
    /** Drawings that are remembered. */
    public static final int MOST = 24;
    private static final Codec<String> TEXT = Codec.string(0, 128);
    private static final Codec<Note> NOTE = RecordCodecBuilder.create(note -> note.group(
            TEXT.fieldOf("changed").forGetter(Note::changed), TEXT.fieldOf("from").forGetter(Note::from), TEXT.fieldOf("to").forGetter(Note::to),
            TEXT.fieldOf("seen").forGetter(Note::seen), TEXT.fieldOf("before").forGetter(Note::before), TEXT.fieldOf("after").forGetter(Note::after)
    ).apply(note, Note::new));
    private static final Codec<Map<String, Note>> NOTES = Codec.unboundedMap(TEXT, NOTE);
    public static final Codec<Notebook> CODEC = RecordCodecBuilder.create(book -> book.group(
            Trial.CODEC.listOf(0, MOST).optionalFieldOf("trials", List.of()).forGetter(Notebook::trials),
            NOTES.optionalFieldOf("notes", Map.of()).forGetter(Notebook::notes)
    ).apply(book, Notebook::new));
    /** What screens show. Nobody needs the trials there. */
    public static final Codec<Notebook> SHOWN = NOTES.xmap(notes -> new Notebook(List.of(), notes), Notebook::notes);

    public Notebook {
        trials = List.copyOf(trials);
        notes = Map.copyOf(new TreeMap<>(notes));
    }

    /** Puts a trial in the place of the last one with the same drawing. */
    public Notebook with(Trial trial) {
        List<Trial> next = new ArrayList<>(trials);
        next.removeIf(old -> old.what().equals(trial.what()));
        next.add(trial);
        return new Notebook(next.subList(Math.max(0, next.size() - MOST), next.size()), notes);
    }

    public Notebook with(Experience experience, Note note) {
        Map<String, Note> next = new TreeMap<>(notes);
        next.put(experience.id().toString(), note);
        return new Notebook(trials, next);
    }
}
