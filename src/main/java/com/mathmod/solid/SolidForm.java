package com.mathmod.solid;

import com.mathmod.drawing.Mark;
import java.util.Optional;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/** The blocks of a piece that stands over an Anchor, with the symbols on its nodes. What they are together is only worked out when somebody asks. */
public final class SolidForm {
    private final List<Node> nodes;
    private final List<Node> chalk;
    private final Map<Node, Mark> marks;
    private SolidReading reading;
    private Overhead.Found overhead;
    private Optional<Singing> singing;

    public SolidForm(Collection<Node> nodes, Collection<Node> chalk) {
        this(nodes, chalk, Map.of());
    }

    public SolidForm(Collection<Node> nodes, Collection<Node> chalk, Map<Node, Mark> marks) {
        this.nodes = List.copyOf(new TreeSet<>(nodes));
        this.chalk = List.copyOf(new TreeSet<>(chalk));
        this.marks = Map.copyOf(marks);
    }

    /** @param mark {@code null} to leave the node without a symbol */
    public SolidForm with(Node node, @Nullable Mark mark) {
        Map<Node, Mark> next = new HashMap<>(marks);
        if (mark == null) {
            next.remove(node);
        } else {
            next.put(node, mark);
        }
        SolidForm form = new SolidForm(nodes, chalk, next);
        form.reading = reading;
        return form;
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
        return WorldCube.read(reading().solid(), marks);
    }

    /** What it says when a node has *itself*, whatever its form is. In a world it is about that. */
    public Optional<Itself.Found> itself() {
        return world().isPresent() ? Optional.empty() : Itself.read(reading().solid(), marks);
    }

    /** What it says when things can go through it. */
    public Optional<Doorway.Found> doorway() {
        return itself().isPresent() ? Optional.empty() : Doorway.read(reading().solid(), marks);
    }

    /** What it says when it takes a structure somewhere. */
    public Optional<Carrying.Found> carrying() {
        return itself().isPresent() ? Optional.empty() : Carrying.read(reading().solid(), marks);
    }

    /** What it says when it takes things along the fourth axis and keeps them where they are. */
    public Optional<Shoal.Found> shoal() {
        return itself().isPresent() ? Optional.empty() : Shoal.read(reading().solid(), marks);
    }

    /** What it says when it is a hexagon, which writes instead of moving something. */
    public Optional<Rewriting.Found> rewriting() {
        return itself().isPresent() ? Optional.empty() : Rewriting.read(reading().solid(), marks);
    }

    /** The magics that act from its nodes, when it has nothing else on them. */
    public Optional<Singing> singing() {
        if (singing == null) {
            singing = Singing.read(reading().solid(), marks);
        }
        return singing;
    }

    /** What it says about the circle under it. */
    public Overhead.Found overhead() {
        if (overhead == null) {
            overhead = reading().solid() == null || itself().isPresent() ? new Overhead.Found(null, Overhead.Problem.EMPTY, null) : Overhead.read(reading().solid(), marks);
        }
        return overhead;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof SolidForm form && nodes.equals(form.nodes) && chalk.equals(form.chalk) && marks.equals(form.marks);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * nodes.hashCode() + chalk.hashCode()) + marks.hashCode();
    }
}
