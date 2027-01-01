package com.mathmod.guide;

import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.drawing.Writing;
import com.mathmod.structure.Cell;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * One thing that a lesson tells and shows at once.
 *
 * @param tool   what is in the hand
 * @param before the drawing as the step finds it, guides included. Nothing when the step goes on to another Anchor
 * @param after  the drawing as it leaves it
 * @param points the places that it talks about
 * @param puts   the blocks that it places, one after another
 */
public record Step(Tool tool, ChalkDrawing before, ChalkDrawing after, List<Act> acts, List<Spot> points, List<Put> puts, Show show) {
    /** Ticks for a structure to be built, and for what a drawing does. */
    private static final double LEAST_BUILD = 14.0D;
    private static final double TICKS_PER_BLOCK = 1.0D;
    private static final double MOST_BUILD = 70.0D;
    private static final double SHOW = 70.0D;

    /** What the player holds. A tool that is not there is the empty hand. */
    public enum Tool { HAND, RULER, COMPASS, SET_SQUARE, STRING, GEAR, CHALK, SHEET, BUILDER, BLOCKS }

    /** One use of an instrument: the spots that it is laid on, and what it draws. */
    public record Act(List<Spot> clicks, Writing.Piece piece) {
        public Act {
            clicks = List.copyOf(clicks);
        }
    }

    /**
     * A block that is placed, or that changes.
     *
     * @param block its name, with its state in brackets as in commands
     * @param item  what lies on it, or nothing. For a sealed block it is the block in there, with its state
     * @param sheet what is drawn on a sheet or around another Anchor, or {@code null}
     * @param falls false for a block that is only another one from now on
     */
    public record Put(Cell cell, String block, String item, ChalkDrawing sheet, boolean falls) {
        static final String SEALED = "mathmod:sealed_block";

        /** True for a sealed block, whose item is a block. */
        public boolean isSealed() {
            return block.equals(SEALED);
        }
    }

    /** @param tip where the tool is, or nothing while it rests */
    public record Moment(Writing.Moment writing, List<Spot> clicks, Optional<Spot> tip) {
    }

    public Step {
        acts = List.copyOf(acts);
        points = List.copyOf(points);
        puts = List.copyOf(puts);
    }

    /** How long it takes to do, without the time to read about it. */
    public double ticks() {
        double drawing = acts.stream().mapToDouble(act -> act.piece().ticks()).sum();
        double building = puts.stream().anyMatch(Put::falls) ? Math.min(MOST_BUILD, LEAST_BUILD + TICKS_PER_BLOCK * puts.size()) : 0.0D;
        return Math.max(Math.max(drawing, building), show.equals(Show.NOTHING) ? 0.0D : SHOW);
    }

    /** The drawing and the tool after some ticks. */
    public Moment at(double time) {
        List<Stroke> strokes = new ArrayList<>(before.strokes());
        ChalkDrawing drawn = before;
        double left = time;
        for (int i = 0; i < acts.size(); i++) {
            Writing.Piece piece = acts.get(i).piece();
            if (left < piece.ticks() - Spot.SAME) {
                List<Stroke> fresh = piece.upTo(Math.max(0.0D, left) / piece.ticks());
                Spot tip = piece.mark() != null ? piece.mark().spot()
                        : !fresh.isEmpty() && fresh.getLast() instanceof Stroke.Line line ? line.to() : acts.get(i).clicks().stream().findFirst().orElse(Spot.CENTER);
                return new Moment(new Writing.Moment(drawn, fresh, i), acts.get(i).clicks(), Optional.of(tip));
            }
            left -= piece.ticks();
            strokes.addAll(piece.strokes());
            drawn = piece.mark() == null ? new ChalkDrawing(strokes, drawn.marks()) : drawn.mark(piece.mark()).drawing();
        }
        return new Moment(new Writing.Moment(after, List.of(), acts.size()), List.of(), Optional.empty());
    }

    /** True when the drawing so far stays around another Anchor, and this step starts a new one. */
    public boolean leaves() {
        return puts.stream().anyMatch(put -> put.sheet() != null && put.block().equals("mathmod:rune_anchor"));
    }

    /** Pieces of chalk that it takes. */
    public int chalk() {
        return acts.stream().mapToInt(act -> act.piece().chalk()).sum();
    }

    /** True for a light drawing that only leaves guides. */
    public boolean guides() {
        return !acts.isEmpty() && acts.stream().allMatch(act -> act.piece().mark() == null && act.piece().strokes().stream().allMatch(Stroke::guide));
    }
}
