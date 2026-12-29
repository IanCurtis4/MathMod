package com.mathmod.block;

import com.mathmod.great.GreatProfile;
import com.mathmod.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.Nullable;

/** Remembers the block that a piece of an arc is made of, and which piece it is. */
public class GreatArcBlockEntity extends BlockEntity implements FusedBlock.Fused {
    public static final ModelProperty<Piece> PIECE = new ModelProperty<>();
    private static final String BLOCK_TAG = "block";
    private static final String ACROSS_TAG = "across";
    private static final String UP_TAG = "up";

    /**
     * One block of an arc.
     *
     * @param block   what it was
     * @param profile the arc
     * @param cell    its place in it
     */
    public record Piece(BlockState block, GreatProfile profile, GreatProfile.Cell cell) {
        public BlockPos middle(BlockPos pos) {
            return pos.offset(profile.alongX() ? -cell.across() : 0, -cell.up(), profile.alongX() ? 0 : -cell.across());
        }
    }

    @Nullable
    private Piece piece;
    /** True while the whole arc goes back to blocks, so that no piece asks for it again. */
    private boolean leaves;

    public GreatArcBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GREAT_ARC.get(), pos, state);
    }

    /** {@code null} for one that was put there by a command. */
    @Nullable
    public Piece piece() {
        return piece;
    }

    @Override
    public boolean known() {
        return piece != null;
    }

    /** What it is made of. */
    @Override
    public BlockState block() {
        return piece == null ? Blocks.STONE.defaultBlockState() : piece.block();
    }

    public void setPiece(Piece next) {
        piece = next;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    boolean leaves() {
        return leaves;
    }

    void leave() {
        leaves = true;
    }

    @Override
    public ModelData getModelData() {
        return piece == null ? ModelData.EMPTY : ModelData.builder().with(PIECE, piece).build();
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        piece = GreatArcs.load(tag).map(profile -> new Piece(NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag.getCompound(BLOCK_TAG)),
                profile, new GreatProfile.Cell(tag.getInt(ACROSS_TAG), tag.getInt(UP_TAG)))).orElse(null);
        if (level != null && level.isClientSide) {
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (piece != null) {
            GreatArcs.save(piece.profile(), tag);
            tag.put(BLOCK_TAG, NbtUtils.writeBlockState(piece.block()));
            tag.putInt(ACROSS_TAG, piece.cell().across());
            tag.putInt(UP_TAG, piece.cell().up());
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
