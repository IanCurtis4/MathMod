package com.mathmod.block;

import com.mathmod.block.GreatArcBlockEntity.Piece;
import com.mathmod.great.GreatProfile;
import com.mathmod.great.GreatProfile.Cell;
import com.mathmod.great.GreatProfile.Drawn;
import com.mathmod.great.Motion;
import com.mathmod.great.Outline;
import com.mathmod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/** Turns the blocks under an outline that stands into one arc, and back. */
public final class GreatArcs {
    private static final String ALONG_X_TAG = "along_x";
    private static final String RADIUS_TAG = "radius";
    private static final String TALL_TAG = "tall";
    private static final String DRAWN_TAG = "drawn";

    private static final String MOTION_TAG = "motion";
    private static final String OPEN_TAG = "open";
    private static final String CORNERS_TAG = "corners";

    private GreatArcs() {
    }

    /** Where a block of the circle stands in the world. */
    public static BlockPos place(BlockPos middle, GreatProfile profile, Cell cell) {
        return middle.offset(profile.alongX() ? cell.across() : 0, cell.up(), profile.alongX() ? 0 : cell.across());
    }

    /** The places of the circle where a block stands that can become a piece of the arc. */
    public static List<Cell> standing(Level level, BlockPos middle, GreatProfile profile) {
        return profile.cells().stream().filter(cell -> fits(level, place(middle, profile, cell))).toList();
    }

    /** A whole and firm block that does not fall and keeps nothing, so that it can come back as it was. */
    private static boolean fits(Level level, BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return false;
        }
        return fits(level, pos, level.getBlockState(pos));
    }

    /** The same for a block that is still to come. */
    public static boolean fits(Level level, BlockPos pos, BlockState state) {
        Block block = state.getBlock();
        return state.isCollisionShapeFullBlock(level, pos) && state.isFaceSturdy(level, pos, Direction.UP) && !state.hasBlockEntity()
                && !(block instanceof Fallable) && state.getDestroySpeed(level, pos) >= 0.0F && block.asItem() instanceof BlockItem item && item.getBlock() == block;
    }

    /** The Anchor whose circle goes through a block, the nearest one first. */
    public static Optional<RuneAnchorBlockEntity> anchorOf(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof GreatArcBlockEntity arc && arc.piece() != null) {
            return level.getBlockEntity(arc.piece().middle(pos)) instanceof RuneAnchorBlockEntity anchor ? Optional.of(anchor) : Optional.empty();
        }
        List<RuneAnchorBlockEntity> found = new ArrayList<>();
        int reach = GreatProfile.MOST_ACROSS;
        for (int x = SectionPos.blockToSectionCoord(pos.getX() - reach); x <= SectionPos.blockToSectionCoord(pos.getX() + reach); x++) {
            for (int z = SectionPos.blockToSectionCoord(pos.getZ() - reach); z <= SectionPos.blockToSectionCoord(pos.getZ() + reach); z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk != null) {
                    chunk.getBlockEntities().values().stream().filter(RuneAnchorBlockEntity.class::isInstance).map(RuneAnchorBlockEntity.class::cast)
                            .filter(anchor -> anchor.profile().filter(profile -> goesThrough(profile, anchor.getBlockPos(), pos)).isPresent()).forEach(found::add);
                }
            }
        }
        return found.stream().min(Comparator.comparingDouble((RuneAnchorBlockEntity anchor) -> anchor.getBlockPos().distSqr(pos)).thenComparing(RuneAnchorBlockEntity::getBlockPos));
    }

    private static boolean goesThrough(GreatProfile profile, BlockPos middle, BlockPos pos) {
        BlockPos from = pos.subtract(middle);
        return (profile.alongX() ? from.getZ() : from.getX()) == 0 && profile.cells().contains(new Cell(profile.alongX() ? from.getX() : from.getZ(), from.getY()));
    }

    /**
     * The blocks become one arc, as if the player had put it there.
     *
     * @return false when something forbids it, which leaves everything as it was
     */
    public static boolean fuse(ServerLevel level, RuneAnchorBlockEntity anchor, Drawn part, ServerPlayer player) {
        BlockPos middle = anchor.getBlockPos();
        GreatProfile profile = anchor.profile().orElseThrow().with(part);
        List<BlockSnapshot> before = new ArrayList<>();
        List<Cell> cells = profile.cells(part);
        if (!cells.stream().allMatch(cell -> level.mayInteract(player, place(middle, profile, cell)))) {
            return false;
        }
        for (Cell cell : cells) {
            BlockPos pos = place(middle, profile, cell);
            BlockState block = level.getBlockState(pos);
            before.add(BlockSnapshot.create(level.dimension(), level, pos));
            level.setBlock(pos, ModBlocks.GREAT_ARC.get().defaultBlockState(), Block.UPDATE_ALL);
            if (level.getBlockEntity(pos) instanceof GreatArcBlockEntity arc) {
                arc.setPiece(new Piece(block, profile.still(), cell));
            }
        }
        if (EventHooks.onMultiBlockPlace(player, before, Direction.UP)) {
            restore(level, middle, profile, null);
            return false;
        }
        anchor.setProfile(profile);
        return true;
    }

    /**
     * The pieces that are left become blocks again. The Anchor is not told.
     *
     * @param gone the place of a piece that somebody just took, or {@code null}
     */
    public static void restore(ServerLevel level, BlockPos middle, GreatProfile profile, BlockPos gone) {
        List<GreatArcBlockEntity> left = new ArrayList<>();
        for (Cell cell : profile.cells(profile.drawn())) {
            BlockPos pos = place(middle, profile, cell);
            if (!pos.equals(gone) && level.getBlockEntity(pos) instanceof GreatArcBlockEntity arc && arc.piece() != null && arc.piece().middle(pos).equals(middle)) {
                arc.leave();
                left.add(arc);
            }
        }
        left.forEach(arc -> level.setBlock(arc.getBlockPos(), arc.block(), Block.UPDATE_ALL));
    }

    /** One piece is gone, and an arc only holds as a whole. */
    static void broken(ServerLevel level, BlockPos pos, GreatArcBlockEntity arc) {
        if (arc.leaves() || arc.piece() == null) {
            return;
        }
        BlockPos middle = arc.piece().middle(pos);
        restore(level, middle, arc.piece().profile(), pos);
        if (level.getBlockEntity(middle) instanceof RuneAnchorBlockEntity anchor && anchor.profile().filter(GreatProfile::stands).isPresent()) {
            anchor.setProfile(anchor.profile().get().with(Drawn.NOTHING));
        }
    }

    /** True while every piece that can be seen now is there. */
    static boolean whole(ServerLevel level, BlockPos middle, GreatProfile profile) {
        return profile.cells(profile.drawn()).stream().map(cell -> place(middle, profile, cell))
                .allMatch(pos -> !level.isLoaded(pos) || level.getBlockState(pos).is(ModBlocks.GREAT_ARC.get()));
    }

    public static void save(GreatProfile profile, CompoundTag tag) {
        tag.putBoolean(ALONG_X_TAG, profile.alongX());
        tag.putInt(RADIUS_TAG, profile.radius());
        tag.putInt(TALL_TAG, profile.tall());
        tag.putInt(DRAWN_TAG, profile.drawn().ordinal());
        if (profile.motion().moves()) {
            Motion motion = profile.motion();
            tag.putIntArray(MOTION_TAG, new int[]{motion.turns(), motion.away(), motion.up(), motion.twist()});
        }
        profile.outline().filter(outline -> profile.free() != null).ifPresent(outline -> {
            tag.putBoolean(OPEN_TAG, outline.open());
            tag.putIntArray(CORNERS_TAG, outline.corners().stream().flatMapToInt(corner -> IntStream.of(corner.across(), corner.up(), corner.bend())).toArray());
        });
    }

    /** Empty for a tag that holds no circle, or one that could not be drawn. */
    public static Optional<GreatProfile> load(CompoundTag tag) {
        int[] kept = tag.getIntArray(MOTION_TAG);
        Motion motion = kept.length == 4 ? new Motion(kept[0], kept[1], kept[2], kept[3]) : Motion.NONE;
        return still(tag).map(profile -> motion.fits() && profile.moving(motion).passes() ? profile.moving(motion) : profile);
    }

    private static Optional<GreatProfile> still(CompoundTag tag) {
        int drawn = tag.getInt(DRAWN_TAG);
        if (tag.contains(CORNERS_TAG)) {
            int[] kept = tag.getIntArray(CORNERS_TAG);
            List<Outline.Corner> corners = IntStream.range(0, Math.min(kept.length / 3, Outline.MOST_CORNERS)).mapToObj(i -> new Outline.Corner(kept[3 * i], kept[3 * i + 1], kept[3 * i + 2])).toList();
            if (corners.isEmpty() || corners.stream().anyMatch(corner -> Math.abs(corner.bend()) > Outline.HIGHEST) || drawn < 0 || drawn >= Drawn.values().length) {
                return Optional.empty();
            }
            Outline outline = new Outline(corners, tag.getBoolean(OPEN_TAG));
            return outline.fits() ? Optional.of(GreatProfile.free(tag.getBoolean(ALONG_X_TAG), outline).with(Drawn.values()[drawn])) : Optional.empty();
        }
        return !GreatProfile.fits(tag.getInt(RADIUS_TAG), tag.getInt(TALL_TAG)) || drawn < 0 || drawn >= Drawn.values().length ? Optional.empty()
                : Optional.of(new GreatProfile(tag.getBoolean(ALONG_X_TAG), tag.getInt(RADIUS_TAG), tag.getInt(TALL_TAG), Drawn.values()[drawn]));
    }
}
