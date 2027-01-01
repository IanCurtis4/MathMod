package com.mathmod.structure;

import com.mathmod.great.GreatProfile;
import com.mathmod.great.Outline;
import com.mathmod.solid.Edge;
import com.mathmod.solid.Node;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * A form without its size. Two works have the same one when each length of the larger is as many times that of the smaller.
 * Where it stands over its Anchor, which way it is turned and what it is made of do not count.
 *
 * @param form   the same text for the same form
 * @param size   its lengths have no common measure but this many blocks
 * @param blocks how many it takes
 */
public record Likeness(String form, int size, int blocks) {
    public static Likeness of(Blueprint work) {
        return work.isPiece() ? piece(work) : arc(work.profile().orElseThrow());
    }

    private static Likeness piece(Blueprint work) {
        int size = 0;
        String least = null;
        for (int quarters = 0; quarters < 4; quarters++) {
            List<Edge> edges = work.turned(quarters).edges();
            List<Node> ends = edges.stream().flatMap(edge -> Stream.of(edge.from(), edge.to())).toList();
            int x = ends.stream().mapToInt(Node::x).min().orElse(0);
            int y = ends.stream().mapToInt(Node::y).min().orElse(0);
            int z = ends.stream().mapToInt(Node::z).min().orElse(0);
            int times = measure(ends.stream().flatMapToInt(end -> IntStream.of(end.x() - x, end.y() - y, end.z() - z)));
            String text = edges.stream().map(edge -> Stream.of(edge.from(), edge.to()).map(end -> (end.x() - x) / times + "," + (end.y() - y) / times + "," + (end.z() - z) / times).sorted().collect(Collectors.joining("-")))
                    .sorted().collect(Collectors.joining(";"));
            if (least == null || text.compareTo(least) < 0) {
                least = text;
            }
            size = times;
        }
        return new Likeness(name("piece " + least), size, work.nodes().size() + work.bars().size());
    }

    private static Likeness arc(GreatProfile outline) {
        // The lowest block of an outline is one over the Anchor, whatever its size.
        int[] lengths = outline.free() != null ? outline.free().corners().stream().flatMapToInt((Outline.Corner corner) -> IntStream.of(corner.across(), corner.up() - 1, corner.bend())).toArray()
                : outline.tall() > 0 ? new int[]{outline.radius(), outline.tall()} : new int[]{outline.radius()};
        int[] moves = outline.motion().moves() ? new int[]{outline.motion().away(), outline.motion().up()} : new int[0];
        int times = measure(IntStream.concat(Arrays.stream(lengths), Arrays.stream(moves)));
        String kind = outline.free() != null ? "lines" + outline.free().open() : outline.tall() > 0 ? "box" : outline.dives() ? "pole" : outline.drills() ? "tip" : "ball";
        String text = kind + IntStream.concat(Arrays.stream(lengths), Arrays.stream(moves)).mapToObj(length -> " " + length / times).collect(Collectors.joining())
                + (outline.motion().moves() ? " turns " + outline.motion().turns() + " " + outline.motion().twist() : "");
        return new Likeness(name(text), times, outline.cells().size());
    }

    /** The largest length that all of them are made of. */
    private static int measure(IntStream lengths) {
        return Math.max(1, lengths.mapToObj(BigInteger::valueOf).reduce(BigInteger.ZERO, BigInteger::gcd).intValue());
    }

    private static String name(String text) {
        return "form/" + UUID.nameUUIDFromBytes(text.getBytes(StandardCharsets.UTF_8));
    }
}
