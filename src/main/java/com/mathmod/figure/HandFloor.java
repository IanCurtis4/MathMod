package com.mathmod.figure;

import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.block.ChalkPowderBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Spot;
import com.mathmod.figure.ChalkFigure.Cell;
import com.mathmod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/** The lines of chalk blocks around an Anchor that has symbols on them. @see Freehand */
public record HandFloor(Set<Cell> drawn, Set<Cell> corners, Set<Cell> signed, Set<Cell> waxed) {
    private static final int REACH = Freehand.REACH;

    /** True when a symbol of the drawing may stand on a block. Without one, the blocks are not even looked at. */
    public static boolean asks(ChalkDrawing drawing) {
        return drawing.marks().stream().anyMatch(mark -> Freehand.onBlock(drawing, mark));
    }

    public static HandFloor of(Level level, BlockPos anchor, ChalkDrawing drawing) {
        Set<Cell> drawn = new HashSet<>();
        Set<Cell> corners = new HashSet<>();
        Set<Cell> waxed = new HashSet<>();
        for (BlockPos pos : BlockPos.betweenClosed(anchor.offset(-REACH, 0, -REACH), anchor.offset(REACH, 0, REACH))) {
            BlockState state = level.isLoaded(pos) ? level.getBlockState(pos) : null;
            if (state != null && state.is(ModBlocks.CHALK_GLYPH.get())) {
                Cell cell = new Cell(pos.getX() - anchor.getX(), pos.getZ() - anchor.getZ());
                drawn.add(cell);
                if (state.getValue(ChalkGlyphBlock.CORNER)) {
                    corners.add(cell);
                }
                if (state.getValue(ChalkGlyphBlock.WAX) != ChalkGlyphBlock.Wax.NONE && ChalkPowderBlockEntity.in(level, pos).isEmpty()) {
                    waxed.add(cell);
                }
            }
        }
        Set<Cell> signed = new HashSet<>();
        // A symbol by hand makes its block a corner, so one over any other block was left there by something else.
        drawing.marks().stream().filter(mark -> Freehand.onBlock(drawing, mark)).map(mark -> Freehand.cell(mark.spot())).filter(corners::contains).forEach(signed::add);
        if (!signed.isEmpty()) {
            AnchorDrawing.others(level, anchor).forEach(other -> {
                for (Mark mark : other.drawing().marks()) {
                    if (Freehand.onBlock(other.drawing(), mark)) {
                        Cell cell = Freehand.cell(new Spot(mark.spot().x() + other.getBlockPos().getX() - anchor.getX(), mark.spot().z() + other.getBlockPos().getZ() - anchor.getZ()));
                        if (corners.contains(cell)) {
                            signed.add(cell);
                        }
                    }
                }
            });
        }
        return new HandFloor(drawn, corners, signed, waxed);
    }

    /** The same blocks without those of a line that goes somewhere else. */
    public HandFloor only(Set<Cell> kept) {
        return new HandFloor(kept, kept(corners, kept), kept(signed, kept), kept(waxed, kept));
    }

    private static Set<Cell> kept(Set<Cell> cells, Set<Cell> kept) {
        Set<Cell> left = new HashSet<>(cells);
        left.retainAll(kept);
        return left;
    }

    public Optional<Freehand> read(ChalkDrawing drawing) {
        return Freehand.read(drawing, drawn, corners, signed, waxed);
    }
}
