package com.mathmod.seal;

import com.mathmod.registry.ModBlockEntities;
import com.mathmod.registry.ModDataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Knows which number stands here, and what to look like. */
public class SealedBlockEntity extends BlockEntity {
    private static final String NUMBER_TAG = "number";
    private static final String BLOCK_TAG = "block";
    private static final String ITEMS_TAG = "items";
    private static final String INSIDE_TAG = "inside";

    private SealedContent content = SealedContent.NOTHING;
    /** What is in one that came with the land. It gets its number when somebody first touches it, so that a village costs nothing. */
    @Nullable
    private CompoundTag inside;
    /** Both come from the content, and are asked for all the time. */
    @Nullable
    private BlockState shown;
    @Nullable
    private VoxelShape shape;

    public SealedBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SEALED_BLOCK.get(), pos, state);
    }

    public SealedContent content() {
        return content;
    }

    /** The block that it was, or air when no mod has that block now. */
    public BlockState shown() {
        if (shown == null) {
            shown = content.state();
        }
        return shown;
    }

    public VoxelShape shape() {
        if (shape == null) {
            shape = shape(shown());
        }
        return shape;
    }

    /** The shape of a block that is sealed. */
    public static VoxelShape shape(BlockState state) {
        try {
            VoxelShape shape = state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
            return state.isAir() || shape.isEmpty() ? Shapes.block() : shape;
        } catch (RuntimeException exception) {
            // A block of a mod that wants to see itself in the world.
            return Shapes.block();
        }
    }

    /** For one that comes with the land. @param data what the block entity of the block would save */
    public void putAway(BlockState block, CompoundTag data) {
        take(SealedContent.of(SealedContent.NOTHING.number(), block, SealedContent.UNOPENED));
        inside = data.copy();
        setChanged();
    }

    /** True for one that came with the land and that nobody has touched. It has no number yet. */
    boolean isNew() {
        return inside != null;
    }

    /** What stands here, with its number in the vault. */
    SealedContent registered(ServerLevel here) {
        if (inside != null) {
            SealVault vault = SealVault.get(here.getServer());
            int number = vault.keep(content.state(), inside, content.items(), SealVault.home(here, worldPosition), SealWork.now(here));
            inside = null;
            take(vault.find(number).orElseThrow().content(number));
            setChanged();
        }
        return content;
    }

    /** For a model that is in no world: only the looks of it. */
    public void show(BlockState block) {
        take(SealedContent.of(0, block, SealedContent.UNCOUNTED));
    }

    void hold(SealedContent next) {
        take(next);
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void take(SealedContent next) {
        content = next;
        shown = null;
        shape = null;
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        take(new SealedContent(tag.getInt(NUMBER_TAG), tag.getCompound(BLOCK_TAG), tag.contains(ITEMS_TAG) ? tag.getInt(ITEMS_TAG) : SealedContent.UNCOUNTED));
        inside = tag.contains(INSIDE_TAG) ? tag.getCompound(INSIDE_TAG) : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(NUMBER_TAG, content.number());
        tag.put(BLOCK_TAG, content.shown().copy());
        tag.putInt(ITEMS_TAG, content.items());
        if (inside != null) {
            tag.put(INSIDE_TAG, inside.copy());
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput components) {
        super.applyImplicitComponents(components);
        take(components.getOrDefault(ModDataComponents.SEALED_BLOCK.get(), SealedContent.NOTHING));
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(ModDataComponents.SEALED_BLOCK.get(), content);
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove(NUMBER_TAG);
        tag.remove(BLOCK_TAG);
        tag.remove(ITEMS_TAG);
        tag.remove(INSIDE_TAG);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag told = saveCustomOnly(registries);
        // Whoever looks does not get to know.
        told.remove(INSIDE_TAG);
        return told;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
