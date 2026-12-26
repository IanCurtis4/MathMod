package com.mathmod.block;

import com.mathmod.place.PlaceValue;
import com.mathmod.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/** Keeps the value that a sigil on the floor stands for. What a later version wrote is kept as it is, and says nothing here. */
public class PlaceSigilBlockEntity extends BlockEntity {
    private static final String VALUE_TAG = "place_value";
    @Nullable
    private Tag written;
    private Optional<PlaceValue> value = Optional.empty();

    public PlaceSigilBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PLACE_SIGIL.get(), pos, state);
    }

    public Optional<PlaceValue> value() {
        return value;
    }

    public void write(PlaceValue next) {
        read(PlaceValue.CODEC.encodeStart(NbtOps.INSTANCE, next).getOrThrow());
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void read(@Nullable Tag tag) {
        written = tag;
        value = tag == null ? Optional.empty() : PlaceValue.CODEC.parse(NbtOps.INSTANCE, tag).result();
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        read(tag.get(VALUE_TAG));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (written != null) {
            tag.put(VALUE_TAG, written);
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
