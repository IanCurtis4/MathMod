package com.mathmod.block;

import com.mathmod.ritual.Plotter;
import com.mathmod.MathMod;
import com.mathmod.block.SolidPieceBlockEntity.Piece;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.registry.ModBlocks;
import com.mathmod.solid.Edge;
import com.mathmod.solid.Node;
import com.mathmod.solid.Overhead;
import com.mathmod.solid.SolidForm;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.ListTag;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/** Finds the chalk that stands in the air over an Anchor, turns it into one piece, and back. */
public final class SolidPieces {
    /** Precious nodes that a pack adds. */
    public static final TagKey<Block> PRECIOUS = TagKey.create(Registries.BLOCK, MathMod.id("precious_nodes"));
    /** How far from its Anchor a piece may reach, in blocks: to each side, and up. */
    public static final int REACH = 24;
    public static final int HEIGHT = 48;
    /** A bound on the blocks of one piece, so that it can be made in one tick. */
    public static final int MOST_BLOCKS = 2048;
    private static final String STORAGE = "storage_blocks/";
    private static final String NODES_TAG = "nodes";
    private static final String CHALK_TAG = "chalk";
    private static final String MARKS_TAG = "marks";
    private static final String SIGN_TAG = "sign";
    private static final String DOTS_TAG = "dots";
    private static final String MATTER_TAG = "matter";
    private static final String LOST_TAG = "lost";

    /** What was found over an Anchor. */
    public enum Search {
        FOUND, NOTHING, NOT_LOADED, TOO_LARGE
    }

    /** @param form only for {@link Search#FOUND} */
    public record Found(Search search, @Nullable SolidForm form) {
    }

    private SolidPieces() {
    }

    public static BlockPos place(BlockPos middle, Node node) {
        return middle.offset(node.x(), node.y(), node.z());
    }

    /** A block that many gems are kept in, or one that a pack names. Its gem has a tag of the same name. */
    public static boolean isPrecious(BlockState state) {
        return state.is(PRECIOUS) || state.getTags().map(TagKey::location).anyMatch(tag -> tag.getNamespace().equals("c") && tag.getPath().startsWith(STORAGE)
                && BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "gems/" + tag.getPath().substring(STORAGE.length()))))
                .filter(gems -> gems.size() > 0).isPresent());
    }

    /** What ends a bar, and a stretch of a path. */
    public static boolean isNode(BlockState state) {
        return state.is(ModBlocks.CHALK_NODE.get()) || isPrecious(state);
    }

    /** The chalk that hangs together with the bar or node nearest to the line straight up from the Anchor. */
    public static Found find(ServerLevel level, BlockPos middle) {
        if (!level.isAreaLoaded(middle, REACH)) {
            return new Found(Search.NOT_LOADED, null);
        }
        Node first = null;
        int nearest = Integer.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-REACH, 1, -REACH), middle.offset(REACH, HEIGHT, REACH))) {
            BlockState state = level.getBlockState(pos);
            // A block of gems alone is no piece: somebody may just keep it there.
            if (state.is(ModBlocks.CHALK_BAR.get()) || state.is(ModBlocks.CHALK_NODE.get())) {
                Node node = node(middle, pos);
                int distance = node.x() * node.x() + node.y() * node.y() + node.z() * node.z();
                if (distance < nearest && !(state.is(ModBlocks.CHALK_BAR.get()) && Plotter.isRow(level, pos))) {
                    nearest = distance;
                    first = node;
                }
            }
        }
        if (first == null) {
            return new Found(Search.NOTHING, null);
        }
        Set<Node> nodes = new HashSet<>();
        Set<Node> chalk = new HashSet<>();
        Set<Node> seen = new HashSet<>(Set.of(first));
        Deque<Node> open = new ArrayDeque<>(seen);
        while (!open.isEmpty()) {
            Node at = open.pop();
            if (level.getBlockState(place(middle, at)).is(ModBlocks.CHALK_BAR.get())) {
                chalk.add(at);
            } else {
                nodes.add(at);
            }
            for (BlockPos near : BlockPos.betweenClosed(-1, -1, -1, 1, 1, 1)) {
                Node next = new Node(at.x() + near.getX(), at.y() + near.getY(), at.z() + near.getZ());
                BlockState state = level.getBlockState(place(middle, next));
                if (!seen.contains(next) && (state.is(ModBlocks.CHALK_BAR.get()) && !Plotter.isRow(level, place(middle, next)) || isNode(state))) {
                    if (Math.abs(next.x()) > REACH || Math.abs(next.z()) > REACH || next.y() < 1 || next.y() > HEIGHT || seen.size() >= MOST_BLOCKS) {
                        return new Found(Search.TOO_LARGE, null);
                    }
                    seen.add(next);
                    open.push(next);
                }
            }
        }
        return new Found(Search.FOUND, new SolidForm(nodes, chalk));
    }

    private static Node node(BlockPos middle, BlockPos pos) {
        return new Node(pos.getX() - middle.getX(), pos.getY() - middle.getY(), pos.getZ() - middle.getZ());
    }

    private static Stream<Node> all(SolidForm form) {
        return Stream.concat(form.nodes().stream(), form.chalk().stream());
    }

    /**
     * The blocks become one piece, as if the player had put it there.
     *
     * @param form one that reads without a fault
     * @return false when something forbids it, which leaves everything as it was
     */
    public static boolean fuse(ServerLevel level, RuneAnchorBlockEntity anchor, SolidForm form, ServerPlayer player) {
        BlockPos middle = anchor.getBlockPos();
        if (!all(form).allMatch(node -> level.mayInteract(player, place(middle, node)))) {
            return false;
        }
        Map<Node, List<Edge>> through = new HashMap<>();
        form.reading().solid().edges().forEach(edge -> edge.row().forEach(node -> through.computeIfAbsent(node, any -> new ArrayList<>()).add(edge)));
        form.nodes().forEach(through::remove);
        List<BlockSnapshot> before = new ArrayList<>();
        all(form).forEach(node -> {
            BlockPos pos = place(middle, node);
            BlockState block = level.getBlockState(pos);
            before.add(BlockSnapshot.create(level.dimension(), level, pos));
            level.setBlock(pos, ModBlocks.SOLID_PIECE.get().defaultBlockState(), Block.UPDATE_ALL);
            if (level.getBlockEntity(pos) instanceof SolidPieceBlockEntity piece) {
                piece.setPiece(new Piece(block, node, through.getOrDefault(node, List.of())));
            }
        });
        if (EventHooks.onMultiBlockPlace(player, before, Direction.UP)) {
            restore(level, middle, form, null);
            return false;
        }
        anchor.setSolid(form);
        return true;
    }

    /**
     * What is left of the piece becomes blocks again. The Anchor is not told.
     *
     * @param gone the place of a part that somebody just took, or {@code null}
     */
    static void restore(ServerLevel level, BlockPos middle, SolidForm form, @Nullable BlockPos gone) {
        List<SolidPieceBlockEntity> left = new ArrayList<>();
        all(form).map(node -> place(middle, node)).filter(pos -> !pos.equals(gone)).forEach(pos -> {
            if (level.getBlockEntity(pos) instanceof SolidPieceBlockEntity piece && piece.piece() != null && piece.piece().middle(pos).equals(middle)) {
                piece.leave();
                left.add(piece);
            }
        });
        left.forEach(piece -> level.setBlock(piece.getBlockPos(), piece.block(), Block.UPDATE_ALL));
    }

    /** One part is gone. A piece only holds as a whole, unless a hole goes through it and still does. */
    static void broken(ServerLevel level, BlockPos pos, SolidPieceBlockEntity piece) {
        if (piece.leaves() || piece.piece() == null) {
            return;
        }
        BlockPos middle = piece.piece().middle(pos);
        if (level.getBlockEntity(middle) instanceof RuneAnchorBlockEntity anchor) {
            anchor.solid().ifPresent(form -> {
                Set<Node> lost = new HashSet<>(form.lost());
                lost.add(piece.piece().at());
                SolidForm left = form.missing(lost);
                if (left.holds()) {
                    anchor.setSolid(left);
                    return;
                }
                restore(level, middle, form, pos);
                anchor.setSolid(null);
            });
        }
    }

    /**
     * Chalk that stands where a part is gone becomes that part again.
     *
     * @return how many did, or -1 when something forbids it
     */
    public static int mend(ServerLevel level, RuneAnchorBlockEntity anchor, ServerPlayer player) {
        SolidForm form = anchor.solid().orElseThrow();
        BlockPos middle = anchor.getBlockPos();
        List<Node> back = form.lost().stream().filter(node -> {
            BlockState state = level.getBlockState(place(middle, node));
            return form.nodes().contains(node) ? isNode(state) : state.is(ModBlocks.CHALK_BAR.get());
        }).toList();
        if (!back.stream().allMatch(node -> level.mayInteract(player, place(middle, node)))) {
            return -1;
        }
        List<BlockSnapshot> before = new ArrayList<>();
        back.forEach(node -> {
            BlockPos pos = place(middle, node);
            BlockState block = level.getBlockState(pos);
            before.add(BlockSnapshot.create(level.dimension(), level, pos));
            level.setBlock(pos, ModBlocks.SOLID_PIECE.get().defaultBlockState(), Block.UPDATE_ALL);
            if (level.getBlockEntity(pos) instanceof SolidPieceBlockEntity piece) {
                piece.setPiece(new Piece(block, node, form.nodes().contains(node) ? List.of() : form.reading().solid().edges().stream().filter(edge -> edge.row().contains(node)).toList()));
            }
        });
        if (!before.isEmpty() && EventHooks.onMultiBlockPlace(player, before, Direction.UP)) {
            back.forEach(node -> {
                if (level.getBlockEntity(place(middle, node)) instanceof SolidPieceBlockEntity piece) {
                    piece.leave();
                    level.setBlock(piece.getBlockPos(), piece.block(), Block.UPDATE_ALL);
                }
            });
            return -1;
        }
        Set<Node> lost = new HashSet<>(form.lost());
        back.forEach(lost::remove);
        anchor.setSolid(form.missing(lost));
        return back.size();
    }

    /** True while every part that can be seen now is there. */
    static boolean whole(ServerLevel level, BlockPos middle, SolidForm form) {
        return all(form).filter(node -> !form.lost().contains(node)).map(node -> place(middle, node)).allMatch(pos -> !level.isLoaded(pos) || level.getBlockState(pos).is(ModBlocks.SOLID_PIECE.get()));
    }

    public static int[] numbers(List<Node> nodes) {
        return nodes.stream().flatMapToInt(node -> java.util.stream.IntStream.of(node.x(), node.y(), node.z())).toArray();
    }

    public static List<Node> nodes(int[] numbers) {
        List<Node> nodes = new ArrayList<>();
        for (int i = 0; i + 2 < numbers.length; i += 3) {
            nodes.add(new Node(numbers[i], numbers[i + 1], numbers[i + 2]));
        }
        return nodes;
    }

    static CompoundTag save(SolidForm form) {
        CompoundTag tag = new CompoundTag();
        tag.putIntArray(NODES_TAG, numbers(form.nodes()));
        tag.putIntArray(CHALK_TAG, numbers(form.chalk()));
        if (!form.lost().isEmpty()) {
            tag.putIntArray(LOST_TAG, numbers(List.copyOf(form.lost())));
        }
        ListTag marks = new ListTag();
        form.marks().forEach((node, mark) -> {
            CompoundTag one = new CompoundTag();
            one.putIntArray(NODES_TAG, numbers(List.of(node)));
            one.putString(SIGN_TAG, mark.sign().id());
            one.putInt(DOTS_TAG, mark.dots());
            if (!mark.matter().isEmpty()) {
                one.putString(MATTER_TAG, mark.matter());
            }
            marks.add(one);
        });
        if (!marks.isEmpty()) {
            tag.put(MARKS_TAG, marks);
        }
        return tag;
    }

    /** {@code null} for a tag that holds none. */
    @Nullable
    static SolidForm load(CompoundTag tag) {
        List<Node> nodes = nodes(tag.getIntArray(NODES_TAG));
        Map<Node, Mark> marks = new HashMap<>();
        for (Tag any : tag.getList(MARKS_TAG, Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) any;
            nodes(one.getIntArray(NODES_TAG)).stream().filter(nodes::contains).findFirst().ifPresent(node -> Sign.fromId(one.getString(SIGN_TAG)).filter(Overhead::takes)
                    .ifPresent(sign -> marks.put(node, new Mark(Spot.CENTER, sign, one.getInt(DOTS_TAG), one.getString(MATTER_TAG)))));
        }
        return nodes.isEmpty() ? null : new SolidForm(nodes, nodes(tag.getIntArray(CHALK_TAG)), marks, nodes(tag.getIntArray(LOST_TAG)));
    }

    /** What is on the fourth axis needs a node of gems or metal at each corner. */
    public static boolean areAllPrecious(ServerLevel level, RuneAnchorBlockEntity anchor) {
        for (Node node : anchor.solid().orElseThrow().nodes()) {
            if (!(level.getBlockEntity(place(anchor.getBlockPos(), node)) instanceof SolidPieceBlockEntity piece) || !isPrecious(piece.block())) {
                return false;
            }
        }
        return true;
    }
}
