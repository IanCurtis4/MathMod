package com.mathmod.item;

import com.mathmod.block.ChalkSurface;
import com.mathmod.block.SolidPieces;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.solid.Node;
import com.mathmod.solid.SolidReading;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The row of bars between two nodes, and what it lacks now. It goes over the same blocks as the edge of a piece, so the guide and
 * the plumb line never disagree. It is only looked at: nothing here puts or takes a block.
 *
 * @param bars    how many bars the whole row has
 * @param missing the places that are free for one
 * @param blocked the places where something else stands
 * @param mineral true when a bar of mineral chalk is in it, which only a path takes
 * @param edge    true when it is long enough for an edge of a piece
 */
public record BarRow(int bars, List<BlockPos> missing, List<BlockPos> blocked, boolean mineral, boolean edge) {
    private static final String KEY = "item.mathmod.ruler.row.";

    public static BarRow between(Level level, BlockPos from, BlockPos to) {
        Node other = new Node(to.getX() - from.getX(), to.getY() - from.getY(), to.getZ() - from.getZ());
        Node start = new Node(0, 0, 0);
        List<Node> row = Node.between(start, other);
        List<BlockPos> missing = new ArrayList<>();
        List<BlockPos> blocked = new ArrayList<>();
        boolean mineral = false;
        for (Node node : row) {
            BlockPos pos = SolidPieces.place(from, node);
            BlockState state = level.getBlockState(pos);
            if (state.is(ModBlocks.MINERAL_BAR.get())) {
                mineral = true;
            } else if (!level.isLoaded(pos) || state.canBeReplaced()) {
                missing.add(pos);
            } else if (!state.is(ModBlocks.CHALK_BAR.get()) && !state.is(ModBlocks.SOLID_PIECE.get())) {
                blocked.add(pos);
            }
        }
        return new BarRow(row.size(), List.copyOf(missing), List.copyOf(blocked), mineral, start.to(other).length() >= SolidReading.SHORTEST);
    }

    /** True when somebody can still see it. A guide to a node that is gone is not shown. */
    public static boolean isEnd(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return SolidPieces.isNode(state) || state.is(ModBlocks.SOLID_PIECE.get());
    }

    public static boolean reaches(BlockPos from, BlockPos to) {
        return Math.max(Math.abs(from.getX() - to.getX()), Math.max(Math.abs(from.getY() - to.getY()), Math.abs(from.getZ() - to.getZ()))) <= Ranges.ROW_GUIDE.count();
    }

    /** What it still lacks, and what it is good for. */
    public Component line() {
        if (bars == 0) {
            return Component.translatable(KEY + "touching");
        }
        int lacks = missing.size() + blocked.size();
        MutableComponent line = lacks == 0 ? Component.translatable(KEY + "whole", bars)
                : blocked.isEmpty() ? Component.translatable(KEY + "missing", lacks, bars) : Component.translatable(KEY + "blocked", lacks, bars, blocked.size());
        if (!edge) {
            line.append(" ").append(Component.translatable(KEY + "short", Math.round(SolidReading.SHORTEST)));
        } else if (mineral) {
            line.append(" ").append(Component.translatable(KEY + "mineral"));
        }
        return line;
    }

    /** For a ruler that still waits for its other end. */
    public Component aim() {
        return edge || bars == 0 ? Component.translatable(KEY + "aim", bars) : Component.translatable(KEY + "aim", bars).append(" ").append(Component.translatable(KEY + "short", Math.round(SolidReading.SHORTEST)));
    }

    // ---- the ruler

    /** The node of a click: a node, or the one under a line of chalk. */
    @Nullable
    public static BlockPos node(Level level, BlockPos clicked) {
        BlockPos pos = ChalkSurface.isChalk(level.getBlockState(clicked)) ? ChalkSurface.ground(level, clicked) : clicked;
        return SolidPieces.isNode(level.getBlockState(pos)) ? pos.immutable() : null;
    }

    public static Optional<RowGuide> guide(ItemStack stack) {
        return Optional.ofNullable(stack.get(ModDataComponents.ROW_GUIDE.get()));
    }

    /** The ruler in a hand, or while a hand goes on with a row, the first one in the bag that shows one. */
    public static ItemStack shown(Player player) {
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        if (guide(main).isPresent() || guide(off).isPresent()) {
            return guide(main).isPresent() ? main : off;
        }
        return main.is(ModItems.RULER.get()) || !builds(main) && !builds(off) ? ItemStack.EMPTY
                : player.getInventory().items.stream().filter(stack -> guide(stack).filter(guide -> !guide.waits()).isPresent()).findFirst().orElse(ItemStack.EMPTY);
    }

    /** What goes on with a row, in a hand. */
    public static boolean builds(ItemStack stack) {
        return stack.getItem() instanceof BuilderHandItem || stack.getItem() instanceof BlockItem item && (item.getBlock() == ModBlocks.CHALK_BAR.get() || item.getBlock() == ModBlocks.MINERAL_BAR.get()
                || SolidPieces.isNode(item.getBlock().defaultBlockState()));
    }

    /**
     * Lays a ruler on a node. The next row starts where this one ends, as with a line on the floor.
     *
     * @return false when there is no node
     */
    static boolean lay(Level level, Player player, ItemStack stack, BlockPos clicked) {
        BlockPos node = node(level, clicked);
        if (node == null) {
            return false;
        }
        RowGuide before = guide(stack).orElse(null);
        BlockPos from = before == null ? null : before.to().orElse(before.from());
        stack.remove(ModDataComponents.LAID_INSTRUMENT.get());
        if (node.equals(from)) {
            lift(player, stack);
            return true;
        }
        if (from == null || !level.isLoaded(from) || !isEnd(level, from) || !reaches(from, node)) {
            stack.set(ModDataComponents.ROW_GUIDE.get(), new RowGuide(node, Optional.empty()));
            player.displayClientMessage(from != null && !reaches(from, node) ? Component.translatable(KEY + "far", Ranges.ROW_GUIDE.count()) : Component.translatable(KEY + "start"), true);
        } else {
            stack.set(ModDataComponents.ROW_GUIDE.get(), new RowGuide(from, Optional.of(node)));
            player.displayClientMessage(between(level, from, node).line(), true);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.CALCITE_HIT, SoundSource.PLAYERS, 0.6F, 1.4F);
        return true;
    }

    static void lift(Player player, ItemStack stack) {
        stack.remove(ModDataComponents.ROW_GUIDE.get());
        player.displayClientMessage(Component.translatable("item.mathmod.instrument.lifted"), true);
    }

    /** The ruler goes back to the floor before it got to another node. */
    static void forgetStart(ItemStack stack) {
        if (guide(stack).filter(RowGuide::waits).isPresent()) {
            stack.remove(ModDataComponents.ROW_GUIDE.get());
        }
    }
}
