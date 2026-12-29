package com.mathmod.ritual;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieces;
import com.mathmod.cipher.CipherText;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Sign;
import com.mathmod.program.CipherValues;
import com.mathmod.solid.Overhead;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;

/**
 * What a node with a whole magic says: a number from 0 to 8, looked at once in a second. A square follows it slowly, so the way
 * that it has gone is remembered here, and nothing else is.
 */
public final class NodeSense {
    /** Blocks that a plumb line reaches below its node. */
    public static final int THREAD = 16;
    private static final int LOOK_TICKS = 20;
    /** A magic, one about it, and one about that. */
    private static final int FLOORS = 3;
    /** How deep the look goes that is going on. Only the server looks, and one after the other. */
    private static int floor;

    // Not saved. After the world was loaded it starts from what it sees.
    private Overhead known;
    private OptionalInt value = OptionalInt.empty();
    private long looked;
    private long moved;
    private double gone;

    /** From 0 to 1. Empty when the node finds no number, and then the piece says nothing. */
    public OptionalDouble heard(ServerLevel level, BlockPos middle, Overhead over) {
        if (over.heard() == null) {
            return OptionalDouble.of(1.0D);
        }
        long time = level.getGameTime();
        boolean first = !over.equals(known);
        if (first || time - looked >= LOOK_TICKS || time < looked) {
            boolean lost = value.isEmpty();
            known = over;
            looked = time;
            value = read(level, middle, over);
            first |= lost;
        }
        if (value.isEmpty()) {
            return OptionalDouble.empty();
        }
        double there = Math.min(1.0D, value.getAsInt() / (double) over.most());
        double step = first || over.role() != Overhead.Role.FOLLOWS ? 1.0D : Math.max(0L, time - moved) / (double) over.ticks();
        gone += Math.clamp(there - gone, -step, step);
        moved = time;
        return OptionalDouble.of(gone);
    }

    /** The last number that was seen. */
    public OptionalInt value() {
        return value;
    }

    private static OptionalInt read(ServerLevel level, BlockPos middle, Overhead over) {
        return count(level, middle, SolidPieces.place(middle, over.heard()), over.said());
    }

    /** The number of a node with that symbol, now. */
    static OptionalInt count(ServerLevel level, BlockPos middle, BlockPos node, Mark mark) {
        if (mark.sign() == Sign.CIPHER) {
            return CipherText.read(mark.matter()).map(cipher -> OptionalInt.of(CipherValues.of(cipher, level, node))).orElse(OptionalInt.empty());
        }
        return below(level, middle, node).map(drawn -> told(level, drawn)).orElse(OptionalInt.empty());
    }

    /** The number of a drawing now. A piece over that drawing counts too, up to {@link #FLOORS}, so two that ask each other come to an end. */
    static OptionalInt told(ServerLevel level, RuneAnchorBlockEntity drawn) {
        if (floor >= FLOORS - 1) {
            return WardPlan.dots(level, drawn, drawn.circle());
        }
        floor++;
        try {
            return WardPlan.dots(level, drawn, drawn.now(level).orElse(drawn.circle()));
        } finally {
            floor--;
        }
    }

    /** The number of what a node hangs over, now. */
    public static OptionalInt under(ServerLevel level, BlockPos middle, BlockPos node) {
        return below(level, middle, node).map(drawn -> told(level, drawn)).orElse(OptionalInt.empty());
    }

    /** The first Anchor under a node, when what it says is a number. Never the one that the piece stands over. */
    public static Optional<RuneAnchorBlockEntity> below(ServerLevel level, BlockPos middle, BlockPos node) {
        return first(level, middle, node).filter(NodeSense::counts);
    }

    /** The same for the drawing that people sign. */
    public static Optional<RuneAnchorBlockEntity> signed(ServerLevel level, BlockPos middle, BlockPos node) {
        return first(level, middle, node).filter(RuneAnchorBlockEntity::isRoll);
    }

    private static Optional<RuneAnchorBlockEntity> first(ServerLevel level, BlockPos middle, BlockPos node) {
        for (int down = 1; down <= THREAD; down++) {
            if (level.getBlockEntity(node.below(down)) instanceof RuneAnchorBlockEntity drawn) {
                return node.below(down).equals(middle) ? Optional.empty() : Optional.of(drawn);
            }
        }
        return Optional.empty();
    }

    private static boolean counts(RuneAnchorBlockEntity drawn) {
        return drawn.network().found() || drawn.circle().found() && drawn.circle().phrases().getFirst().kind() == Phrase.Kind.MEASURE;
    }
}
