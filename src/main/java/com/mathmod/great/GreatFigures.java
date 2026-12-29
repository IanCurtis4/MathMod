package com.mathmod.great;

import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.RemainderCisternBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.cipher.CipherPixels;
import com.mathmod.drawing.DrawnPixels.Cell;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Spot;
import com.mathmod.great.GreatVerb.Question;
import com.mathmod.library.Gives;
import com.mathmod.library.LibraryEntry;
import com.mathmod.library.RitualLibrary;
import com.mathmod.ritual.Ritual;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.Arrays;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Finds the great figures in the world, and what stands on their corners. Only what is loaded counts. */
public final class GreatFigures {
    private static final String SHAPE_TAG = "shape";
    private static final String X_TAG = "x";
    private static final String Z_TAG = "z";
    private static final String TRACED_TAG = "traced";

    /** A corner or a side of a figure, by its number. */
    public record Part(RuneAnchorBlockEntity middle, int index) {
        public GreatFigure figure() {
            return middle.great().orElseThrow();
        }
    }

    private GreatFigures() {
    }

    /** The Anchors that keep a great figure around this place, the nearest first. */
    private static List<RuneAnchorBlockEntity> middles(Level level, BlockPos pos) {
        List<RuneAnchorBlockEntity> middles = new ArrayList<>();
        // A corner may be half a block farther than its exact place.
        int reach = GreatFigure.MAX_RADIUS + 1;
        for (int x = SectionPos.blockToSectionCoord(pos.getX() - reach); x <= SectionPos.blockToSectionCoord(pos.getX() + reach); x++) {
            for (int z = SectionPos.blockToSectionCoord(pos.getZ() - reach); z <= SectionPos.blockToSectionCoord(pos.getZ() + reach); z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk != null) {
                    chunk.getBlockEntities().values().stream()
                            .filter(RuneAnchorBlockEntity.class::isInstance).map(RuneAnchorBlockEntity.class::cast)
                            .filter(anchor -> anchor.getBlockPos().getY() == pos.getY() && anchor.great().isPresent()).forEach(middles::add);
                }
            }
        }
        middles.sort(Comparator.comparingDouble((RuneAnchorBlockEntity anchor) -> anchor.getBlockPos().distSqr(pos)).thenComparing(RuneAnchorBlockEntity::getBlockPos));
        return middles;
    }

    /** The corners that are meant for a block. Two figures can share one. */
    public static List<Part> cornersAt(Level level, BlockPos pos) {
        return middles(level, pos).stream().flatMap(middle -> {
            OptionalInt corner = middle.great().orElseThrow().cornerAt(new Cell(pos.getX() - middle.getBlockPos().getX(), pos.getZ() - middle.getBlockPos().getZ()));
            return corner.stream().mapToObj(index -> new Part(middle, index));
        }).toList();
    }

    /**
     * The side under a place on the floor. A drawing around another Anchor goes before it, because the line stops there.
     *
     * @param x and {@code z}: the exact place in the world
     */
    public static Optional<Part> sideAt(Level level, double x, int y, double z) {
        for (RuneAnchorBlockEntity middle : middles(level, BlockPos.containing(x, y, z))) {
            BlockPos pos = middle.getBlockPos();
            Spot pointer = new Spot(x - pos.getX() - 0.5D, z - pos.getZ() - 0.5D);
            OptionalInt side = middle.great().orElseThrow().sideAt(pointer, AnchorDrawing.SNAP);
            if (side.isPresent() && !covered(level, middle, pointer)) {
                return Optional.of(new Part(middle, side.getAsInt()));
            }
        }
        return Optional.empty();
    }

    /** True for a block that a side in chalk goes over. A guide leaves it free. */
    public static boolean chalkAt(Level level, BlockPos pos) {
        return middles(level, pos).stream().anyMatch(middle -> {
            GreatFigure figure = middle.great().orElseThrow();
            Cell cell = new Cell(pos.getX() - middle.getBlockPos().getX(), pos.getZ() - middle.getBlockPos().getZ());
            return figure.traced().stream().anyMatch(side -> figure.floor(side).contains(cell));
        });
    }

    /** True where the whole drawing of a corner stands for the line. */
    private static boolean covered(Level level, RuneAnchorBlockEntity middle, Spot pointer) {
        GreatFigure figure = middle.great().orElseThrow();
        return IntStream.range(0, figure.corners()).anyMatch(index ->
                figure.corner(index).distanceTo(pointer) < room(level, middle.getBlockPos(), figure, index));
    }

    /** Blocks around a corner that the lines leave free for what is drawn there. */
    public static double room(Level level, BlockPos middle, GreatFigure figure, int corner) {
        return level.getBlockEntity(place(middle, figure, corner)) instanceof RuneAnchorBlockEntity anchor
                ? anchor.drawing().hasChalk() ? anchor.drawing().extent() + 0.5D : anchor.cipherLook().filter(look -> look.large()).isPresent() ? CipherPixels.HALF + 1.0D : 0.0D : 0.0D;
    }

    /** The room of every corner. */
    public static List<Double> rooms(Level level, BlockPos middle, GreatFigure figure) {
        return IntStream.range(0, figure.corners()).mapToObj(corner -> room(level, middle, figure, corner)).toList();
    }

    /** The way of a drill. The game and the server find the same one, from what lies around the corners. */
    public static Gallery gallery(Level level, BlockPos middle, GreatFigure figure, GreatProfile tip) {
        double widest = IntStream.range(0, figure.corners()).mapToDouble(corner -> Math.max(room(level, middle, figure, corner),
                level.getBlockEntity(place(middle, figure, corner)) instanceof RuneAnchorBlockEntity anchor ? anchor.profile().map(GreatProfile::radius).orElse(0) : 0)).max().orElseThrow();
        return Gallery.of(figure, tip, widest);
    }

    /** The block of a corner in the world. */
    public static BlockPos place(BlockPos middle, GreatFigure figure, int corner) {
        Cell cell = figure.place(corner);
        return middle.offset(cell.x(), 0, cell.z());
    }

    /** What a figure says, with what stands on its corners now. */
    public static GreatReading read(ServerLevel level, BlockPos middle, GreatFigure figure) {
        return GreatReading.of(figure, IntStream.range(0, figure.corners()).mapToObj(corner -> given(level, place(middle, figure, corner))).toList(),
                level.getBlockEntity(middle) instanceof RuneAnchorBlockEntity anchor && anchor.profile().filter(GreatProfile::dives).isPresent(),
                level.getBlockEntity(middle) instanceof RuneAnchorBlockEntity anchor ? anchor.spread() : GreatReading.Middle.EMPTY);
    }

    /** Empty for a corner that nobody wrote on. A great figure there is not read, because it may stand on a corner of that one. */
    private static Optional<Gives> given(ServerLevel level, BlockPos pos) {
        return !level.isLoaded(pos) ? Optional.empty()
                : level.getBlockState(pos).getBlock() instanceof RemainderCisternBlock ? Optional.of(Gives.REMAINDER)
                : level.getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor && !anchor.hasProgram() && anchor.great().isPresent() ? Optional.of(Gives.GREAT)
                // A choir around the drawing says how strong something is, and not what is done.
                : level.getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor && anchor.altar(level).filter(altar -> altar.ritual() == Ritual.CHOIR).isPresent() ? Optional.of(Gives.VALUE)
                : RitualLibrary.at(level, pos).map(LibraryEntry::gives);
    }

    public static CompoundTag save(GreatFigure figure) {
        CompoundTag tag = new CompoundTag();
        tag.putString(SHAPE_TAG, figure.shape().id());
        tag.putInt(X_TAG, figure.first().x());
        tag.putInt(Z_TAG, figure.first().z());
        tag.putIntArray(TRACED_TAG, List.copyOf(figure.traced()));
        return tag;
    }

    /** Empty for a tag that holds no figure, or one that could not be drawn. */
    public static Optional<GreatFigure> load(CompoundTag tag) {
        Cell first = new Cell(tag.getInt(X_TAG), tag.getInt(Z_TAG));
        return !GreatFigure.fits(first) ? Optional.empty() : Shape.fromId(tag.getString(SHAPE_TAG))
                .map(shape -> new GreatFigure(shape, first, Arrays.stream(tag.getIntArray(TRACED_TAG)).boxed().collect(Collectors.toSet())));
    }
}
