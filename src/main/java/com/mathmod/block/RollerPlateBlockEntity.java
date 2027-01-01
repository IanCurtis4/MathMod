package com.mathmod.block;

import com.mathmod.drawing.Machine;
import com.mathmod.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Optional;

/** The edge that a Cipher cut into a plate. Clients get it too, to show what the machine would draw. */
public class RollerPlateBlockEntity extends BlockEntity {
    private static final String EDGE_TAG = "edge";
    private static final String CIPHER_TAG = "cipher";
    @Nullable
    private Machine.Cam edge;
    private String cipher = "";

    public RollerPlateBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ROLLER_PLATE.get(), pos, state);
    }

    public Optional<Machine.Cam> edge() {
        return Optional.ofNullable(edge);
    }

    /** The name of the Cipher that cut it. */
    public String cipher() {
        return cipher;
    }

    void cut(Machine.Cam next, String name) {
        edge = next;
        cipher = name;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        int[] heights = tag.getIntArray(EDGE_TAG);
        edge = heights.length == Machine.NOTCHES + 1 ? new Machine.Cam(Arrays.stream(heights).map(height -> Math.clamp(height, 0, Machine.NOTCHES)).boxed().toList()) : null;
        cipher = tag.getString(CIPHER_TAG);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (edge != null) {
            tag.putIntArray(EDGE_TAG, edge.heights());
            tag.putString(CIPHER_TAG, cipher);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
