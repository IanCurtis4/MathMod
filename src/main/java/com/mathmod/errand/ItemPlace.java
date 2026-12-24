package com.mathmod.errand;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/** A side of a block, where an inventory may open. A furnace, for one, opens another on each side. */
public record ItemPlace(BlockPos pos, Direction side) {
    /** The blocks that touch this one, each on the side that does. */
    public static List<ItemPlace> around(BlockPos pos) {
        return Arrays.stream(Direction.values()).map(way -> new ItemPlace(pos.relative(way), way.getOpposite())).toList();
    }

    /** The inventory on this side, or nothing. */
    public List<IItemHandler> open(Level level) {
        return open(level, List.of(this));
    }

    static List<IItemHandler> open(Level level, List<ItemPlace> places) {
        return places.stream().filter(place -> level.isLoaded(place.pos))
                .map(place -> level.getCapability(Capabilities.ItemHandler.BLOCK, place.pos, place.side))
                .filter(Objects::nonNull).toList();
    }

    /** The most that these inventories could hold. */
    static int room(List<IItemHandler> places) {
        return places.stream().mapToInt(place -> {
            int room = 0;
            for (int slot = 0; slot < place.getSlots(); slot++) {
                room += Math.min(64, place.getSlotLimit(slot));
            }
            return room;
        }).sum();
    }

    /** The same for both halves of a large chest, which are one inventory. */
    BlockPos home(Level level) {
        BlockState state = level.isLoaded(pos) ? level.getBlockState(pos) : null;
        if (state == null || !(state.getBlock() instanceof ChestBlock) || state.getValue(ChestBlock.TYPE) == ChestType.SINGLE) {
            return pos;
        }
        BlockPos other = pos.relative(ChestBlock.getConnectedDirection(state));
        return other.compareTo(pos) < 0 ? other : pos;
    }
}
