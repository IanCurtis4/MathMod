package com.mathmod.solid;

import com.mathmod.drawing.Mark;
import java.util.Optional;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** The blocks of a piece that stands over an Anchor, with the symbols on its nodes. What they are together is only worked out when somebody asks. */
public final class SolidForm {
    private final List<Node> nodes;
    private final List<Node> chalk;
    private final Map<Node, Mark> marks;
    private final Set<Node> lost;
    private SolidReading reading;
    private Overhead.Found overhead;
    private Optional<Singing> singing;

    public SolidForm(Collection<Node> nodes, Collection<Node> chalk) {
        this(nodes, chalk, Map.of());
    }

    public SolidForm(Collection<Node> nodes, Collection<Node> chalk, Map<Node, Mark> marks) {
        this(nodes, chalk, marks, Set.of());
    }

    /** @param lost those of its places where its block is gone */
    public SolidForm(Collection<Node> nodes, Collection<Node> chalk, Map<Node, Mark> marks, Collection<Node> lost) {
        this.nodes = List.copyOf(new TreeSet<>(nodes));
        this.chalk = List.copyOf(new TreeSet<>(chalk));
        this.marks = Map.copyOf(marks);
        this.lost = Set.copyOf(lost);
    }

    /** @param mark {@code null} to leave the node without a symbol */
    public SolidForm with(Node node, @Nullable Mark mark) {
        Map<Node, Mark> next = new HashMap<>(marks);
        if (mark == null) {
            next.remove(node);
        } else {
            next.put(node, mark);
        }
        SolidForm form = new SolidForm(nodes, chalk, next, lost);
        form.reading = reading;
        return form;
    }

    /** The same with these places empty. What was on a node that is gone goes too. */
    public SolidForm missing(Collection<Node> places) {
        Map<Node, Mark> next = new HashMap<>(marks);
        next.keySet().removeAll(places);
        SolidForm form = new SolidForm(nodes, chalk, next, places);
        form.reading = reading;
        return form;
    }

    public Set<Node> lost() {
        return lost;
    }

    /** False for a piece that has to fall apart: something is gone, and no hole goes through it. */
    public boolean holds() {
        Solid solid = reading().solid();
        return lost.isEmpty() || solid != null && solid.closed() && solid.holes() > 0 && Wound.of(solid, lost).holes(solid) > 0;
    }

    /** What the other magics read, which need all of it. */
    @Nullable
    private Solid whole() {
        return lost.isEmpty() ? reading().solid() : null;
    }

    public List<Node> nodes() {
        return nodes;
    }

    public List<Node> chalk() {
        return chalk;
    }

    public Map<Node, Mark> marks() {
        return marks;
    }

    public SolidReading reading() {
        if (reading == null) {
            reading = SolidReading.read(nodes, chalk);
        }
        return reading;
    }

    /** What it says when there is a world in it. */
    public Optional<WorldCube.Found> world() {
        return WorldCube.read(whole(), marks);
    }

    /** What it says when a node has *itself*, whatever its form is. In a world it is about that. */
    public Optional<Itself.Found> itself() {
        return world().isPresent() ? Optional.empty() : Itself.read(whole(), marks);
    }

    /** What it says when things can go through it. */
    public Optional<Doorway.Found> doorway() {
        return itself().isPresent() ? Optional.empty() : Doorway.read(whole(), marks);
    }

    /** What it says when it takes a structure somewhere. */
    public Optional<Carrying.Found> carrying() {
        return itself().isPresent() ? Optional.empty() : Carrying.read(whole(), marks);
    }

    /** What it says when it takes things along the fourth axis and keeps them where they are. */
    public Optional<Shoal.Found> shoal() {
        return itself().isPresent() ? Optional.empty() : Shoal.read(whole(), marks);
    }

    /** What it says when it is a hexagon, which writes instead of moving something. */
    public Optional<Rewriting.Found> rewriting() {
        return itself().isPresent() ? Optional.empty() : Rewriting.read(whole(), marks);
    }

    /** The magics that act from its nodes, when it has nothing else on them. */
    public Optional<Singing> singing() {
        if (singing == null) {
            singing = reading().solid() == null ? Optional.empty() : Singing.read(reading().solid(), marks, Wound.of(reading().solid(), lost));
        }
        return singing;
    }

    /** What it says about the circle under it. */
    public Overhead.Found overhead() {
        if (overhead == null) {
            overhead = whole() == null || itself().isPresent() ? new Overhead.Found(null, Overhead.Problem.EMPTY, null) : Overhead.read(reading().solid(), marks);
        }
        return overhead;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof SolidForm form && nodes.equals(form.nodes) && chalk.equals(form.chalk) && marks.equals(form.marks) && lost.equals(form.lost);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * nodes.hashCode() + chalk.hashCode()) + marks.hashCode() + 17 * lost.hashCode();
    }
}
