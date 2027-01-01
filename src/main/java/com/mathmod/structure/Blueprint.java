package com.mathmod.structure;

import com.mathmod.block.SolidPieces;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatProfile;
import com.mathmod.great.Motion;
import com.mathmod.great.Outline;
import com.mathmod.solid.Edge;
import com.mathmod.solid.Node;
import com.mathmod.solid.Solid;
import com.mathmod.solid.SolidReading;
import com.mathmod.tables.Ranges;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.IntStream;

/**
 * Only the form of a magic that somebody built: the corners and rows of a piece in the air, or the outline that stands over an
 * Anchor, with its great figure when it has one. It knows no block, no symbol and nothing that was kept there, and no list of forms.
 *
 * @param nodes   the corners of a piece, or nothing
 * @param edges   its rows
 * @param profile the outline, which is only a guide
 * @param figure  the figure on the floor, without chalk
 */
public record Blueprint(List<Node> nodes, List<Edge> edges, Optional<GreatProfile> profile, Optional<GreatFigure> figure) {
    private static final int QUARTERS = 4;

    /** Why a form does not fit as large as somebody wants it. */
    public enum Problem {
        WIDE, HIGH, BLOCKS,
        /** Its rows would not read as the same piece. */
        ROUGH,
        OUTLINE, MOTION, STEP, FIGURE
    }

    public Blueprint {
        nodes = List.copyOf(new TreeSet<>(nodes));
        edges = edges.stream().distinct().sorted(Comparator.comparing(Edge::from).thenComparing(Edge::to)).toList();
        profile = profile.map(any -> any.with(GreatProfile.Drawn.NOTHING));
        figure = figure.map(any -> new GreatFigure(any.shape(), any.first()));
    }

    public static Blueprint of(Solid solid) {
        return new Blueprint(List.copyOf(solid.nodes()), List.copyOf(solid.edges()), Optional.empty(), Optional.empty());
    }

    public static Blueprint of(GreatProfile profile, Optional<GreatFigure> figure) {
        return new Blueprint(List.of(), List.of(), Optional.of(profile), figure);
    }

    /** True for a piece in the air, false for what stands on the floor. */
    public boolean isPiece() {
        return !nodes.isEmpty();
    }

    /** True when it says something. What came from a command may not. */
    public boolean isSound() {
        return isPiece() ? nodes.size() <= SolidReading.MOST_NODES && profile.isEmpty() && figure.isEmpty() && !edges.isEmpty()
                && edges.stream().allMatch(edge -> nodes.contains(edge.from()) && nodes.contains(edge.to()))
                && nodes.stream().allMatch(node -> Math.abs(node.x()) <= SolidPieces.REACH && Math.abs(node.z()) <= SolidPieces.REACH && node.y() >= 1 && node.y() <= SolidPieces.HEIGHT)
                : profile.isPresent() && edges.isEmpty();
    }

    /** The places of its bars. */
    public Set<Node> bars() {
        Set<Node> bars = new LinkedHashSet<>();
        edges.forEach(edge -> bars.addAll(edge.row()));
        nodes.forEach(bars::remove);
        return bars;
    }

    /** White chalk for the sides on the floor. */
    public int floorChalk() {
        return figure.map(any -> IntStream.range(0, any.corners()).map(side -> any.side(side).chalk()).sum()).orElse(0);
    }

    /** Turned around the Anchor, clockwise from above. */
    public Blueprint turned(int quarters) {
        Blueprint now = this;
        for (int i = 0; i < Math.floorMod(quarters, QUARTERS); i++) {
            now = now.turned();
        }
        return now;
    }

    private Blueprint turned() {
        return new Blueprint(nodes.stream().map(Blueprint::turned).toList(), edges.stream().map(edge -> new Edge(turned(edge.from()), turned(edge.to()))).toList(),
                profile.map(any -> new GreatProfile(!any.alongX(), any.radius(), any.tall(), any.drawn(), any.free(), any.motion())),
                figure.map(any -> new GreatFigure(any.shape(), new DrawnPixels.Cell(-any.first().z(), any.first().x()))));
    }

    private static Node turned(Node node) {
        return new Node(-node.z(), node.y(), node.x());
    }

    /** So many times as large. Its lowest place stays as high over the Anchor as it is. Ask {@link #problem} whether it fits. */
    public Blueprint larger(int times) {
        int low = nodes.stream().mapToInt(Node::y).min().orElse(0);
        return times == 1 ? this : new Blueprint(nodes.stream().map(node -> larger(node, low, times)).toList(),
                edges.stream().map(edge -> new Edge(larger(edge.from(), low, times), larger(edge.to(), low, times))).toList(),
                profile.map(any -> larger(any, times)),
                figure.map(any -> new GreatFigure(any.shape(), new DrawnPixels.Cell(any.first().x() * times, any.first().z() * times))));
    }

    private static Node larger(Node node, int low, int times) {
        return new Node(node.x() * times, low + (node.y() - low) * times, node.z() * times);
    }

    private static GreatProfile larger(GreatProfile profile, int times) {
        if (profile.dives()) {
            // There is only one size of it.
            return profile;
        }
        Motion motion = profile.motion();
        Motion moved = motion.moves() ? new Motion(motion.turns(), motion.away() * times, motion.up() * times, motion.twist()) : motion;
        if (profile.free() != null) {
            // The lowest block of an outline is one over the Anchor, and it grows from there.
            List<Outline.Corner> corners = profile.free().corners().stream().map(corner -> new Outline.Corner(corner.across() * times, 1 + (corner.up() - 1) * times, corner.bend() * times)).toList();
            return GreatProfile.free(profile.alongX(), new Outline(corners, profile.free().open())).moving(moved);
        }
        return new GreatProfile(profile.alongX(), profile.radius() * times, profile.tall() > 0 ? profile.tall() * times : profile.tall(), profile.drawn(), null, moved);
    }

    /** Why nobody could build this one, or empty. It asks the same as what reads the work when it stands. */
    public Optional<Problem> problem() {
        if (isPiece()) {
            return Optional.ofNullable(pieceProblem());
        }
        if (figure.filter(any -> !GreatFigure.drawable(any.first())).isPresent()) {
            return Optional.of(Problem.FIGURE);
        }
        GreatProfile outline = profile.orElseThrow();
        if (outline.free() != null ? !outline.free().fits() : !GreatProfile.fits(outline.radius(), outline.tall())) {
            return Optional.of(outline.drills() ? Problem.STEP : Problem.OUTLINE);
        }
        return outline.motion().fits() && outline.passes() ? Optional.empty() : Optional.of(Problem.MOTION);
    }

    private Problem pieceProblem() {
        if (nodes.stream().anyMatch(node -> Math.max(Math.abs(node.x()), Math.abs(node.z())) > SolidPieces.REACH)) {
            return Problem.WIDE;
        }
        if (nodes.stream().anyMatch(node -> node.y() > SolidPieces.HEIGHT)) {
            return Problem.HIGH;
        }
        Set<Node> bars = bars();
        if (bars.size() + nodes.size() > SolidPieces.MOST_BLOCKS) {
            return Problem.BLOCKS;
        }
        SolidReading reading = SolidReading.read(nodes, bars);
        return reading.solid() != null && reading.solid().edges().equals(Set.copyOf(edges)) ? null : Problem.ROUGH;
    }

    /** The limit that a problem is about, for the words that say it. */
    public static Object[] limit(Problem problem) {
        return switch (problem) {
            case WIDE -> new Object[]{SolidPieces.REACH};
            case HIGH -> new Object[]{SolidPieces.HEIGHT};
            case BLOCKS -> new Object[]{SolidPieces.MOST_BLOCKS};
            case ROUGH -> new Object[0];
            case OUTLINE -> new Object[]{GreatProfile.MAX_RADIUS, GreatProfile.MAX_TALL};
            case MOTION -> new Object[]{Motion.MOST_STEP};
            case STEP -> new Object[]{GreatProfile.MAX_STEP};
            case FIGURE -> new Object[]{Ranges.FIGURE_MOST.count()};
        };
    }
}
