package com.mathmod.ritual;

import com.mathmod.structure.Cell;
import com.mathmod.structure.StructureRule;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * Half of the outline of a solid, built with blocks over a Rune Anchor. It stands in the middle of the structure, above the
 * floor, on one side of the Anchor: north or south, where the mirror of the structure is.
 *
 * @param blocks what each cell is made of, as if the mould stood on the north side: x counts away from the axis, y up
 * @param problem why it cannot be turned, or {@code null}
 * @param unfit   the name of the block that cannot, or {@code null}
 */
record Mould(Map<Cell, BlockState> blocks, Problem problem, Component unfit) {
    enum Problem {
        /** Nothing stands over the Anchor. */
        NONE,
        /** The two sides do not show the same outline. */
        TWO_SIDES,
        /** A block that is more than its own matter, that falls, or that no item places. */
        UNFIT
    }

    /** Layers over the floor of the structure that stay free, for whoever stands there. */
    private static final int MIN_LAYERS = 3;
    /** What a block keeps from its place in the mould. The rest it finds out by itself where it is put. */
    private static final List<Property<?>> KEPT = List.of(BlockStateProperties.AXIS, BlockStateProperties.HORIZONTAL_FACING,
            BlockStateProperties.FACING, BlockStateProperties.HALF, BlockStateProperties.SLAB_TYPE);

    Mould {
        blocks = Map.copyOf(blocks);
    }

    private Mould(Problem problem, Component unfit) {
        this(Map.of(), problem, unfit);
    }

    /**
     * How many layers of the structure count: from the floor up to where the mould ends, which is its first empty layer. What
     * lies above belongs to the solid, so that a solid that is whole is not read as a part of its own mould.
     *
     * @param rule the structure with all of its layers, which count while there is no mould
     * @param roof the layer where the solid already covers the mould, or 0
     */
    static int layers(ServerLevel level, BlockPos anchor, StructureRule rule, int roof) {
        int end = 1;
        while (end < rule.height() && end != roof && stands(level, anchor, rule.radius(), end)) {
            end++;
        }
        return Math.max(MIN_LAYERS, end > 1 ? end : roof > 0 ? roof : rule.height());
    }

    /** True for a layer with something in the plane of the mould. */
    static boolean stands(ServerLevel level, BlockPos anchor, int radius, int y) {
        return IntStream.rangeClosed(-radius, radius).mapToObj(away -> anchor.offset(0, y, away))
                .anyMatch(pos -> !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty());
    }

    /**
     * @param radius blocks to each side of the Anchor that belong to the structure
     * @param height its layers, from the floor up to the end of the mould
     */
    static Mould read(ServerLevel level, BlockPos anchor, int radius, int height) {
        Map<Cell, BlockState> north = new HashMap<>();
        Map<Cell, BlockState> south = new HashMap<>();
        for (int away = -radius; away <= radius; away++) {
            for (int y = 1; y < height; y++) {
                BlockPos pos = anchor.offset(0, y, away);
                BlockState state = level.getBlockState(pos);
                if (state.getCollisionShape(level, pos).isEmpty()) {
                    continue;
                }
                if (!fits(level, pos, state)) {
                    return new Mould(Problem.UNFIT, state.getBlock().getName());
                }
                Cell cell = new Cell(Math.abs(away), y - 1, 0);
                if (away <= 0) {
                    north.put(cell, kept(state));
                }
                if (away >= 0) {
                    south.put(cell, kept(state).rotate(Rotation.CLOCKWISE_180));
                }
            }
        }
        if (north.isEmpty() && south.isEmpty()) {
            return new Mould(Problem.NONE, null);
        }
        return wide(north) && wide(south) && !north.equals(south) ? new Mould(Problem.TWO_SIDES, null)
                : new Mould(wide(south) ? south : north, null, null);
    }

    /** True for a side with more than the axis, which both have. */
    private static boolean wide(Map<Cell, BlockState> side) {
        return side.keySet().stream().anyMatch(cell -> cell.x() > 0);
    }

    private static boolean fits(ServerLevel level, BlockPos pos, BlockState state) {
        Block block = state.getBlock();
        boolean plain = state.isCollisionShapeFullBlock(level, pos) || block instanceof StairBlock || block instanceof SlabBlock
                || block instanceof WallBlock || block instanceof FenceBlock || block instanceof IronBarsBlock;
        return plain && !state.hasBlockEntity() && !(block instanceof Fallable) && block.asItem() instanceof BlockItem item && item.getBlock() == block;
    }

    /** The block as its item places it, turned the same way. */
    private static BlockState kept(BlockState state) {
        BlockState kept = state.getBlock().defaultBlockState();
        for (Property<?> property : KEPT) {
            kept = copy(state, kept, property);
        }
        return kept.hasProperty(BlockStateProperties.PERSISTENT) ? kept.setValue(BlockStateProperties.PERSISTENT, true) : kept;
    }

    private static <T extends Comparable<T>> BlockState copy(BlockState from, BlockState to, Property<T> property) {
        return from.hasProperty(property) ? to.setValue(property, from.getValue(property)) : to;
    }

    /** The block for one part of the solid, turned with it. */
    BlockState at(Piece.Part part) {
        double turn = Math.atan2(part.x(), -part.z()) / (Math.PI / 2.0D);
        return blocks.get(part.mould()).rotate(Rotation.values()[Math.floorMod((int) Math.round(turn), 4)]);
    }

    /** How many items make this block. */
    static int units(BlockState state) {
        return state.hasProperty(BlockStateProperties.SLAB_TYPE) && state.getValue(BlockStateProperties.SLAB_TYPE) == SlabType.DOUBLE ? 2 : 1;
    }
}
