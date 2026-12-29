package com.mathmod.solid;

import java.util.Collection;
import java.util.List;
import java.util.TreeSet;

/** The blocks of a piece that stands over an Anchor. What they are together is only worked out when somebody asks. */
public final class SolidForm {
    private final List<Node> nodes;
    private final List<Node> chalk;
    private SolidReading reading;

    public SolidForm(Collection<Node> nodes, Collection<Node> chalk) {
        this.nodes = List.copyOf(new TreeSet<>(nodes));
        this.chalk = List.copyOf(new TreeSet<>(chalk));
    }

    public List<Node> nodes() {
        return nodes;
    }

    public List<Node> chalk() {
        return chalk;
    }

    public SolidReading reading() {
        if (reading == null) {
            reading = SolidReading.read(nodes, chalk);
        }
        return reading;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof SolidForm form && nodes.equals(form.nodes) && chalk.equals(form.chalk);
    }

    @Override
    public int hashCode() {
        return 31 * nodes.hashCode() + chalk.hashCode();
    }
}
