package com.mathmod.solid;

import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * A closed piece with whole magics on its nodes and nothing else. Each one acts from its own node, no stronger than that node is
 * pointed. Those that a turn of the piece takes to each other sing together, and that makes each of them stronger.
 *
 * @param voices what is on each node that sings
 */
public record Singing(SortedMap<Node, Voice> voices) {
    private static final double MOST = 8.0D;

    /**
     * @param said   the magic
     * @param points how pointed its node is
     * @param choir  how many sing together there
     */
    public record Voice(Mark said, double points, int choir) {
        /** A flat node or a saddle has no strength to give. */
        public boolean mute() {
            return points < 0.05D;
        }

        /** The dots that it has alone, which is what it pays. @param written the dots that somebody wrote */
        public int alone(int written) {
            return (int) Math.clamp(Math.round(Math.min(written, points)), 1L, (long) MOST);
        }

        /** The dots that it acts with. */
        public int together(int written, double gain) {
            return (int) Math.clamp(Math.round(Math.min(written, points) * gain), 1L, (long) MOST);
        }
    }

    /** How many times stronger each voice of a choir is. @param doubled what each doubling of the voices adds */
    public static double gain(int choir, double doubled, double most) {
        return Math.min(most, 1.0D + doubled * Math.log(choir) / Math.log(2.0D));
    }

    public static Optional<Singing> read(Solid solid, Map<Node, Mark> marks) {
        return read(solid, marks, Wound.NONE);
    }

    /** @param wound what is gone. Beside it nothing sings, and a turn has to leave it where it is */
    public static Optional<Singing> read(Solid solid, Map<Node, Mark> marks, Wound wound) {
        if (solid == null || marks.isEmpty() || !solid.closed() || marks.values().stream().anyMatch(mark -> mark.sign() != Sign.CIPHER)) {
            return Optional.empty();
        }
        SortedMap<Node, Voice> voices = new TreeMap<>();
        List<Set<Node>> choirs = Symmetry.choirs(solid, Symmetry.turns(solid).stream().filter(wound::stays).toList(), marks);
        for (Set<Node> choir : choirs) {
            for (Node node : choir) {
                if (marks.containsKey(node)) {
                    voices.put(node, new Voice(marks.get(node), wound.nodes().contains(node) ? 0.0D : solid.strength(node), choir.size()));
                }
            }
        }
        return Optional.of(new Singing(voices));
    }
}
