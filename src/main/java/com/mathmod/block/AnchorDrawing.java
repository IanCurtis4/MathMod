package com.mathmod.block;

import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.DrawnFigures;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.program.ProgramMessageComponents;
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
    private static final String GUIDE_TAG = "guide";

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
        return anchors(level, BlockPos.containing(point.x, floor, point.z)).stream()
                .map(anchor -> new Click(anchor, new Spot(point.x - anchor.getBlockPos().getX() - 0.5D, point.z - anchor.getBlockPos().getZ() - 0.5D)))
                .filter(click -> click.pointer().within(ChalkDrawing.REACH))
                .min(Comparator.<Click>comparingInt(click -> click.anchor().getBlockPos().equals(inUse) ? 0 : 1)
                        .thenComparingDouble(click -> click.pointer().distanceTo(Spot.CENTER)));
    }

    private static List<RuneAnchorBlockEntity> anchors(Level level, BlockPos pos) {
        List<RuneAnchorBlockEntity> anchors = new ArrayList<>();
        for (int x = (pos.getX() - REACH) >> 4; x <= (pos.getX() + REACH) >> 4; x++) {
            for (int z = (pos.getZ() - REACH) >> 4; z <= (pos.getZ() + REACH) >> 4; z++) {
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

    /** The circles and figures around the Anchor, from the outside in, which is the order they are read. */
    public static Component describe(ChalkDrawing drawing) {
        List<Part> parts = new ArrayList<>();
        DrawnFigures.circles(drawing, Spot.CENTER).forEach(circle -> parts.add(new Part(circle.radius(), Component.translatable(KEY + ".circle"))));
        DrawnFigures.figures(drawing, Spot.CENTER).forEach(figure -> parts.add(new Part(figure.radius(), figure.step() == 1
                ? Component.translatable(KEY + ".corners_" + figure.corners())
                : Component.translatable(KEY + ".star", figure.corners()))));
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

    private record Part(double radius, Component name) {
    }

    static ListTag save(ChalkDrawing drawing) {
        ListTag strokes = new ListTag();
        for (Stroke stroke : drawing.strokes()) {
            CompoundTag tag = new CompoundTag();
            switch (stroke) {
                case Stroke.Line line -> tag.put(LINE_TAG, numbers(line.from().x(), line.from().z(), line.to().x(), line.to().z()));
                case Stroke.Circle circle -> tag.put(CIRCLE_TAG, numbers(circle.center().x(), circle.center().z(), circle.radius()));
            }
            if (stroke.guide()) {
                tag.putBoolean(GUIDE_TAG, true);
            }
            strokes.add(tag);
        }
        return strokes;
    }

    static ChalkDrawing load(ListTag strokes) {
        List<Stroke> loaded = new ArrayList<>();
        for (int i = 0; i < Math.min(strokes.size(), ChalkDrawing.MAX_STROKES); i++) {
            CompoundTag tag = strokes.getCompound(i);
            boolean guide = tag.getBoolean(GUIDE_TAG);
            ListTag line = tag.getList(LINE_TAG, Tag.TAG_DOUBLE);
            ListTag circle = tag.getList(CIRCLE_TAG, Tag.TAG_DOUBLE);
            if (line.size() == 4) {
                loaded.add(new Stroke.Line(new Spot(line.getDouble(0), line.getDouble(1)), new Spot(line.getDouble(2), line.getDouble(3)), guide));
            } else if (circle.size() == 3) {
                loaded.add(new Stroke.Circle(new Spot(circle.getDouble(0), circle.getDouble(1)), circle.getDouble(2), guide));
            }
        }
        return ChalkDrawing.checked(loaded);
    }

    private static ListTag numbers(double... values) {
        ListTag list = new ListTag();
        for (double value : values) {
            list.add(DoubleTag.valueOf(value));
        }
        return list;
    }
}
