package com.mathmod.block;

import com.mathmod.item.ChalkItem;
import com.mathmod.item.ChalkPowder;
import com.mathmod.registry.ModBlockEntities;
import com.mathmod.registry.ModDataComponents;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.Optional;

/** Remembers what is in a line of chalk that no rain washes off. */
public class ChalkPowderBlockEntity extends BlockEntity {
    private static final String POWDER_TAG = "powder";
    private static final String WAX_TAG = "wax";
    @Nullable
    private ChalkPowder powder;
    private boolean waxed;

    public ChalkPowderBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CHALK_POWDER.get(), pos, state);
    }

    /** What the line at this place has in it, if it is of mineral chalk. */
    public static Optional<ChalkPowder> in(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ChalkPowderBlockEntity line ? line.powder() : Optional.empty();
    }

    public Optional<ChalkPowder> powder() {
        return Optional.ofNullable(powder);
    }

    /** True for wax on a wall. On a floor the block itself says so. */
    public boolean waxed() {
        return waxed;
    }

    /** Takes over what the chalk was that drew it. */
    public void drawnWith(ItemStack chalk) {
        powder = chalk.get(ModDataComponents.CHALK_POWDER.get());
        waxed = ChalkItem.isWaxed(chalk);
        setChanged();
        recolor();
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        powder = input.get(ModDataComponents.CHALK_POWDER.get());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(ModDataComponents.CHALK_POWDER.get(), powder);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove(POWDER_TAG);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        powder = tag.contains(POWDER_TAG) ? ChalkPowder.CODEC.parse(NbtOps.INSTANCE, tag.get(POWDER_TAG)).result().orElse(null) : null;
        waxed = tag.getBoolean(WAX_TAG);
        recolor();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        powder().flatMap(found -> ChalkPowder.CODEC.encodeStart(NbtOps.INSTANCE, found).result()).ifPresent(saved -> tag.put(POWDER_TAG, saved));
        if (waxed) {
            tag.putBoolean(WAX_TAG, true);
        }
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
