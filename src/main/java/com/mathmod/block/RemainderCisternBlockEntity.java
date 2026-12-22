package com.mathmod.block;

import com.mathmod.dimension.DimensionConstantsServices;
import com.mathmod.dimension.RangeEnvelope;
import com.mathmod.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.Predicate;

/** Stores Remainder as a number. It is not an item, so hoppers cannot move it. */
public class RemainderCisternBlockEntity extends BlockEntity {
    public static final int CAPACITY = 64;
    private static final int VERSION = 1;
    private static final String VERSION_TAG = "remainder_version";
    private static final String AMOUNT_TAG = "remainder";

    private int amount;
    /** Data saved by a newer version: kept as it is, and the Cistern stays closed. */
    @Nullable
    private CompoundTag newerData;

    public RemainderCisternBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.REMAINDER_CISTERN.get(), pos, state);
    }

    public int amount() {
        return amount;
    }

    public int room() {
        return newerData == null ? CAPACITY - amount : 0;
    }

    public void add(int units) {
        setAmount(amount + Math.min(room(), Math.max(0, units)));
    }

    /** Takes all of it or nothing. */
    public boolean take(int units) {
        if (units <= 0 || units > amount) {
            return false;
        }
        setAmount(amount - units);
        return true;
    }

    public int signal() {
        return Math.ceilDiv(amount * 15, CAPACITY);
    }

    private void setAmount(int next) {
        if (next == amount) {
            return;
        }
        amount = next;
        setChanged();
        if (level != null) {
            BlockState shown = getBlockState().setValue(RemainderCisternBlock.FILL, Math.ceilDiv(amount * 4, CAPACITY));
            if (shown != getBlockState()) {
                level.setBlock(worldPosition, shown, 2);
            }
            level.updateNeighbourForOutputSignal(worldPosition, shown.getBlock());
        }
    }

    /** Blocks between a Cistern and the block that uses it, following the dimension. */
    public static int reach(ServerLevel level) {
        return (int) DimensionConstantsServices.forLevel(level).limit(RangeEnvelope.CISTERN);
    }

    /** Nearest matching Cistern in loaded chunks. Never loads a chunk. */
    public static Optional<RemainderCisternBlockEntity> nearest(
            ServerLevel level, BlockPos center, @Nullable ChunkPos onlyChunk, Predicate<RemainderCisternBlockEntity> filter) {
        int reach = reach(level);
        RemainderCisternBlockEntity nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-reach, -reach, -reach), center.offset(reach, reach, reach))) {
            double distance = pos.distSqr(center);
            if (distance >= nearestDistance
                    || onlyChunk != null && !(onlyChunk.x == pos.getX() >> 4 && onlyChunk.z == pos.getZ() >> 4)
                    || !level.isLoaded(pos)
                    || !(level.getBlockState(pos).getBlock() instanceof RemainderCisternBlock)) {
                continue;
            }
            if (level.getBlockEntity(pos) instanceof RemainderCisternBlockEntity cistern && filter.test(cistern)) {
                nearest = cistern;
                nearestDistance = distance;
            }
        }
        return Optional.ofNullable(nearest);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        newerData = null;
        amount = 0;
        if (tag.getInt(VERSION_TAG) > VERSION) {
            newerData = tag.copy();
        } else {
            amount = Math.max(0, Math.min(CAPACITY, tag.getInt(AMOUNT_TAG)));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (newerData != null) {
            tag.merge(newerData);
            return;
        }
        tag.putInt(VERSION_TAG, VERSION);
        tag.putInt(AMOUNT_TAG, amount);
    }
}
