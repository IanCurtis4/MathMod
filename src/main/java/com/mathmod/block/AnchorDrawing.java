package com.mathmod.block;

import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkPlan;
import com.mathmod.drawing.Curve;
import com.mathmod.drawing.DrawnFigures;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.errand.NetworkWords;
import com.mathmod.figure.Freehand;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** What ties a drawing to the world: the Anchor it belongs to, the floor under it and how it is saved. */
public final class AnchorDrawing {
    /** How far from a spot or a line an instrument still finds it, in blocks. */
    public static final double SNAP = 0.45D;
    /** How far from a stroke chalk still erases it, in blocks. */
    public static final double TOUCH = 0.2D;
    /** The top of the floor, or of a thin block on it. */
    private static final double FLOOR = 0.13D;
    private static final int REACH = (int) Math.ceil(ChalkDrawing.REACH);
    private static final String KEY = "block.mathmod.rune_anchor.drawing";
    private static final String LINE_TAG = "line";
    private static final String CIRCLE_TAG = "circle";
    private static final String CURVE_TAG = "curve";
    private static final String GUIDE_TAG = "guide";
    private static final String COLOR_TAG = "color";
    private static final String WAXED_TAG = "waxed";
    private static final String SIGN_TAG = "sign";
    private static final String SPOT_TAG = "spot";
    private static final String DOTS_TAG = "dots";
    private static final String MATTER_TAG = "matter";
    private static final String MARKS_TAG = "marks";
    private static final String STROKES_TAG = "strokes";

    /** @param pointer the place that was clicked, counted from the Anchor */
    public record Click(RuneAnchorBlockEntity anchor, Spot pointer) {
    }

    private AnchorDrawing() {
    }

    /**
     * The drawing that a click on the floor is for: the one already in use, or else the one with the nearest Anchor. A
     * click on the Anchor itself is a click on the middle.
     */
    public static Optional<Click> click(Level level, BlockHitResult hit, @Nullable BlockPos inUse) {
        if (level.getBlockEntity(hit.getBlockPos()) instanceof RuneAnchorBlockEntity anchor) {
            return Optional.of(new Click(anchor, Spot.CENTER));
        }
        Vec3 point = hit.getLocation();
        long floor = Math.round(point.y);
        if (hit.getDirection() != Direction.UP || Math.abs(point.y - floor) > FLOOR) {
            return Optional.empty();
        }
        return anchors(level, BlockPos.containing(point.x, floor, point.z), REACH).stream()
                .map(anchor -> new Click(anchor, new Spot(point.x - anchor.getBlockPos().getX() - 0.5D, point.z - anchor.getBlockPos().getZ() - 0.5D)))
                .filter(click -> click.pointer().within(ChalkDrawing.REACH))
                .min(Comparator.<Click>comparingInt(click -> click.anchor().getBlockPos().equals(inUse) ? 0 : 1)
                        .thenComparingDouble(click -> click.pointer().distanceTo(Spot.CENTER)));
    }

    /** The place for a symbol under the pointer, with the exact spot in the place of the pointer. */
    public static Optional<Click> markSpot(Level level, BlockHitResult hit) {
        return click(level, hit, null).flatMap(click -> ChalkDrawing.nearest(click.anchor().drawing().markSpots(), click.pointer(), SNAP)
                .map(spot -> new Click(click.anchor(), spot)));
    }

    /** The place for a symbol on a line of blocks, for the nearest Anchor whose drawing a hand can go on with. */
    public static Optional<Click> handSpot(Level level, BlockPos line) {
        return anchors(level, line, REACH).stream()
                .map(anchor -> new Click(anchor, spot(anchor, line)))
                .filter(click -> click.pointer().within(ChalkDrawing.REACH))
                .min(Comparator.comparingDouble(click -> click.pointer().distanceTo(Spot.CENTER)))
                // A ready theorem only asks for corners, and a great figure has no other drawing.
                .filter(click -> !click.anchor().hasProgram() && !click.anchor().hasCipher() && click.anchor().great().isEmpty() && Freehand.onBlock(click.anchor().drawing(), click.pointer()));
    }

    /** Rubs out the symbols that stand on a block of a line, whichever Anchor they speak to. */
    public static boolean forgetSigns(Level level, BlockPos line) {
        boolean any = false;
        for (RuneAnchorBlockEntity anchor : anchors(level, line, REACH)) {
            Mark mark = anchor.drawing().markAt(spot(anchor, line), Spot.SAME).filter(found -> Freehand.onBlock(anchor.drawing(), found)).orElse(null);
            if (mark != null) {
                anchor.setDrawing(anchor.drawing().without(mark));
                any = true;
            }
        }
        return any;
    }

    private static Spot spot(RuneAnchorBlockEntity anchor, BlockPos line) {
        return new Spot(line.getX() - anchor.getBlockPos().getX(), line.getZ() - anchor.getBlockPos().getZ());
    }

    /** The other Anchors whose drawings can touch the one of this Anchor. */
    public static List<RuneAnchorBlockEntity> others(Level level, BlockPos anchor) {
        return anchors(level, anchor, 2 * (REACH + 1)).stream().filter(other -> !other.getBlockPos().equals(anchor)).toList();
    }

    /** The Anchor on the same floor that is nearest to a place, at most so many blocks away. */
    public static Optional<RuneAnchorBlockEntity> nearest(Level level, BlockPos pos, int reach) {
        return anchors(level, pos, reach).stream().filter(anchor -> anchor.getBlockPos().distSqr(pos) <= (double) reach * reach)
                .min(Comparator.comparingDouble(anchor -> anchor.getBlockPos().distSqr(pos)));
    }

    /** @param reach blocks along each axis at which an Anchor still counts. A few more may come along */
    private static List<RuneAnchorBlockEntity> anchors(Level level, BlockPos pos, int reach) {
        List<RuneAnchorBlockEntity> anchors = new ArrayList<>();
        for (int x = (pos.getX() - reach) >> 4; x <= (pos.getX() + reach) >> 4; x++) {
            for (int z = (pos.getZ() - reach) >> 4; z <= (pos.getZ() + reach) >> 4; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk != null) {
                    chunk.getBlockEntities().values().stream()
                            .filter(RuneAnchorBlockEntity.class::isInstance)
                            .map(RuneAnchorBlockEntity.class::cast)
                            .filter(anchor -> anchor.getBlockPos().getY() == pos.getY())
                            .forEach(anchors::add);
                }
            }
        }
        return anchors;
    }

    /** True when the floor carries the chalk: every block firm, and no full block on it. The Anchor covers its own block. */
    public static boolean carries(Level level, BlockPos anchor, Collection<DrawnPixels.Cell> cells) {
        return cells.stream().allMatch(cell -> {
            BlockPos pos = anchor.offset(cell.x(), 0, cell.z());
            if (pos.equals(anchor) || !level.isLoaded(pos)) {
                return true;
            }
            BlockState below = level.getBlockState(pos.below());
            return below.isFaceSturdy(level, pos.below(), Direction.UP) && !level.getBlockState(pos).isCollisionShapeFullBlock(level, pos);
        });
    }

    /** True when water, or another liquid, stands or runs over some of these blocks. Only waxed chalk goes there. */
    public static boolean wet(Level level, BlockPos anchor, Collection<DrawnPixels.Cell> cells) {
        return cells.stream().map(cell -> anchor.offset(cell.x(), 0, cell.z())).anyMatch(pos -> level.isLoaded(pos) && !level.getFluidState(pos).isEmpty());
    }

    /** True when some of these blocks have chalk of the drawing of another Anchor, or are another Anchor. */
    public static boolean touchesOthers(Level level, BlockPos anchor, Collection<DrawnPixels.Cell> cells) {
        Set<BlockPos> floor = cells.stream().map(cell -> anchor.offset(cell.x(), 0, cell.z())).collect(Collectors.toSet());
        return others(level, anchor).stream().anyMatch(other -> {
            BlockPos middle = other.getBlockPos();
            return floor.contains(middle) || Stream.concat(
                    other.drawing().strokes().stream().filter(stroke -> !stroke.guide()).flatMap(stroke -> DrawnPixels.cells(stroke).stream()),
                    other.drawing().marks().stream().flatMap(mark -> DrawnPixels.cells(mark).stream()))
                    .anyMatch(cell -> floor.contains(middle.offset(cell.x(), 0, cell.z())));
        });
    }

    /** True when some Anchor has chalk on this block of floor. A block there would rub it out. */
    public static boolean isDrawnOn(Level level, BlockPos pos) {
        return anchors(level, pos, REACH + 1).stream().anyMatch(anchor -> {
            DrawnPixels.Cell here = new DrawnPixels.Cell(pos.getX() - anchor.getBlockPos().getX(), pos.getZ() - anchor.getBlockPos().getZ());
            return Stream.concat(anchor.drawing().strokes().stream().filter(stroke -> !stroke.guide()).flatMap(stroke -> DrawnPixels.cells(stroke).stream()),
                    anchor.drawing().marks().stream().flatMap(mark -> DrawnPixels.cells(mark).stream())).anyMatch(here::equals);
        });
    }

    /** The sigil of a value that some of these blocks would draw over. Without it the place would forget the value, so chalk goes around. */
    public static Optional<DrawnPixels.Cell> valueUnder(Level level, BlockPos anchor, Collection<DrawnPixels.Cell> cells) {
        return cells.stream().filter(cell -> {
            BlockPos pos = anchor.offset(cell.x(), 0, cell.z());
            return level.isLoaded(pos) && level.getBlockState(pos).is(ModBlocks.PLACE_SIGIL.get());
        }).findFirst();
    }

    /** True when a circle of this size around the Anchor would lie on good floor. */
    public static boolean carriesCircle(Level level, BlockPos anchor, int radius) {
        return carries(level, anchor, DrawnPixels.cells(new Stroke.Circle(Spot.CENTER, radius, false, ChalkColor.WHITE)));
    }

    /** The circles and figures around the Anchor, from the outside in, which is the order they are read. */
    public static Component describe(ChalkDrawing drawing) {
        List<Part> parts = new ArrayList<>();
        DrawnFigures.circles(drawing, Spot.CENTER).forEach(circle -> parts.add(new Part(circle.radius(), name((Shape) null))));
        DrawnFigures.figures(drawing, Spot.CENTER).forEach(figure ->
                parts.add(new Part(figure.radius(), name(new Shape(figure.corners(), figure.step())))));
        DrawnFigures.curves(drawing).forEach(curve -> parts.add(new Part(curve.trace().farthest(), curve.trace().reaches() ? name(curve) : Component.translatable(KEY + ".only_path", name(curve)))));
        if (parts.isEmpty()) {
            return Component.translatable(KEY + ".loose");
        }
        // A circle and a figure with the same radius touch: the circle is the outer one.
        parts.sort(Comparator.<Part>comparingLong(part -> Math.round(part.radius() / Spot.SAME)).reversed());
        MutableComponent list = Component.empty();
        for (Part part : parts) {
            if (!list.getSiblings().isEmpty()) {
                list.append(", ");
            }
            list.append(Component.translatable(KEY + ".part", part.name(),
                    ProgramMessageComponents.number(Math.round(part.radius() * 100.0D) / 100.0D)));
        }
        return Component.translatable(KEY, list);
    }

    /** What a curve is called, with the numbers that say how it was made. */
    public static Component name(Curve curve) {
        if (curve instanceof Curve.Wheels wheels && wheels.turns().size() > 2) {
            return Component.translatable(KEY + ".rims", wheels.turns().size());
        }
        return curve instanceof Curve.Wheels wheels ? Component.translatable(KEY + "." + curve.id(), wheels.points(), wheels.laps()) : Component.translatable(KEY + "." + curve.id());
    }

    private record Part(double radius, Component name) {
    }

    /** @param shape {@code null} for a circle */
    public static Component name(@Nullable Shape shape) {
        return shape == null ? Component.translatable(KEY + ".circle")
                : shape.step() == 1 ? Component.translatable(KEY + ".corners_" + shape.corners())
                : Component.translatable(KEY + ".star", shape.corners());
    }

    /** The symbols, clockwise from north, and then the one in the middle. */
    public static Component describeMarks(ChalkDrawing drawing) {
        MutableComponent list = Component.empty();
        drawing.marks().stream()
                .sorted(Comparator.<Mark>comparingInt(mark -> mark.spot().same(Spot.CENTER) ? 1 : 0)
                        .thenComparingLong(mark -> Math.round(Spot.CENTER.angleTo(mark.spot()) / Spot.SAME))
                        .thenComparingDouble(mark -> mark.spot().distanceTo(Spot.CENTER)))
                .forEach(mark -> {
                    if (!list.getSiblings().isEmpty()) {
                        list.append(", ");
                    }
                    Component name = mark.dots() == 0 ? NetworkWords.matter(mark)
                            : Component.translatable(KEY + ".dots", NetworkWords.matter(mark), mark.dots(), Mark.MOST_DOTS);
                    list.append(mark.spot().same(Spot.CENTER) ? Component.translatable(KEY + ".in_the_middle", name) : name);
                });
        return Component.translatable(KEY + ".marks", list);
    }

    public static ListTag save(ChalkDrawing drawing) {
        ListTag chalk = new ListTag();
        for (Stroke stroke : drawing.strokes()) {
            CompoundTag tag = new CompoundTag();
            switch (stroke) {
                case Stroke.Line line -> tag.put(LINE_TAG, numbers(line.from().x(), line.from().z(), line.to().x(), line.to().z()));
                case Stroke.Circle circle -> tag.put(CIRCLE_TAG, numbers(circle.center().x(), circle.center().z(), circle.radius()));
                case Stroke.Bend bend -> tag.putString(CURVE_TAG, bend.curve().text());
            }
            if (stroke.guide()) {
                tag.putBoolean(GUIDE_TAG, true);
            }
            if (stroke.color() != ChalkColor.WHITE) {
                tag.putString(COLOR_TAG, stroke.color().id());
            }
            if (stroke.waxed()) {
                tag.putBoolean(WAXED_TAG, true);
            }
            chalk.add(tag);
        }
        for (Mark mark : drawing.marks()) {
            CompoundTag tag = new CompoundTag();
            tag.putString(SIGN_TAG, mark.sign().id());
            tag.put(SPOT_TAG, numbers(mark.spot().x(), mark.spot().z()));
            tag.putInt(DOTS_TAG, mark.dots());
            if (!mark.matter().isEmpty()) {
                tag.putString(MATTER_TAG, mark.matter());
            }
            chalk.add(tag);
        }
        return chalk;
    }

    public static ChalkDrawing load(ListTag chalk) {
        List<Stroke> loaded = new ArrayList<>();
        List<Mark> marks = new ArrayList<>();
        for (int i = 0; i < Math.min(chalk.size(), ChalkDrawing.MAX_STROKES + ChalkDrawing.MAX_MARKS); i++) {
            CompoundTag tag = chalk.getCompound(i);
            boolean guide = tag.getBoolean(GUIDE_TAG);
            boolean waxed = tag.getBoolean(WAXED_TAG);
            ChalkColor color = ChalkColor.fromId(tag.getString(COLOR_TAG)).orElse(ChalkColor.WHITE);
            ListTag line = tag.getList(LINE_TAG, Tag.TAG_DOUBLE);
            ListTag circle = tag.getList(CIRCLE_TAG, Tag.TAG_DOUBLE);
            ListTag spot = tag.getList(SPOT_TAG, Tag.TAG_DOUBLE);
            if (line.size() == 4) {
                loaded.add(new Stroke.Line(new Spot(line.getDouble(0), line.getDouble(1)), new Spot(line.getDouble(2), line.getDouble(3)), guide, color, waxed));
            } else if (circle.size() == 3) {
                loaded.add(new Stroke.Circle(new Spot(circle.getDouble(0), circle.getDouble(1)), circle.getDouble(2), guide, color, waxed));
            } else if (tag.contains(CURVE_TAG, Tag.TAG_STRING)) {
                Curve.read(tag.getString(CURVE_TAG)).ifPresent(curve -> loaded.add(new Stroke.Bend(curve, guide, color, waxed)));
            } else if (spot.size() == 2) {
                Sign.fromId(tag.getString(SIGN_TAG)).ifPresent(sign ->
                        marks.add(new Mark(new Spot(spot.getDouble(0), spot.getDouble(1)), sign, tag.getInt(DOTS_TAG), tag.getString(MATTER_TAG))));
            }
        }
        return ChalkDrawing.checked(loaded, marks);
    }

    public static CompoundTag save(ChalkPlan plan) {
        CompoundTag tag = new CompoundTag();
        if (!plan.strokes().isEmpty()) {
            tag.put(STROKES_TAG, save(new ChalkDrawing(plan.strokes(), List.of())));
        }
        if (!plan.marks().isEmpty()) {
            tag.put(MARKS_TAG, save(new ChalkDrawing(List.of(), plan.marks())));
        }
        plan.circle().ifPresent(resize -> tag.put(CIRCLE_TAG, numbers(resize.from(), resize.to())));
        return tag;
    }

    public static ChalkPlan loadPlan(CompoundTag tag) {
        ListTag circle = tag.getList(CIRCLE_TAG, Tag.TAG_DOUBLE);
        return new ChalkPlan(load(tag.getList(STROKES_TAG, Tag.TAG_COMPOUND)).strokes(), load(tag.getList(MARKS_TAG, Tag.TAG_COMPOUND)).marks(),
                circle.size() == 2 ? Optional.of(new ChalkPlan.Resize(circle.getDouble(0), circle.getDouble(1))) : Optional.empty());
    }

    private static ListTag numbers(double... values) {
        ListTag list = new ListTag();
        for (double value : values) {
            list.add(DoubleTag.valueOf(value));
        }
        return list;
    }
}
