package com.mathmod.block;

import com.mathmod.alloy.AlloyContent;
import com.mathmod.registry.ModBlockEntities;
import com.mathmod.registry.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/** Remembers of what alloy the block is. A name that somebody gave it is kept by the game. */
public class AlloyBlockEntity extends BlockEntity {
    private static final String ALLOY_TAG = "alloy";
    @Nullable
    private AlloyContent content;

    public AlloyBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ALLOY_BLOCK.get(), pos, state);
    }

    public Optional<AlloyContent> content() {
        return Optional.ofNullable(content);
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        content = input.get(ModDataComponents.ALLOY.get());
        recolor();
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(ModDataComponents.ALLOY.get(), content);
    }

    @SuppressWarnings("deprecation")
    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove(ALLOY_TAG);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        content = tag.contains(ALLOY_TAG) ? AlloyContent.CODEC.parse(NbtOps.INSTANCE, tag.get(ALLOY_TAG)).result().orElse(null) : null;
        recolor();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        content().flatMap(found -> AlloyContent.CODEC.encodeStart(NbtOps.INSTANCE, found).result()).ifPresent(saved -> tag.put(ALLOY_TAG, saved));
    }

    /** The color is part of what a chunk has drawn already. */
    private void recolor() {
        if (level != null && level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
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
