package com.mathmod.block;

import com.mathmod.registry.ModBlockEntities;
import com.mathmod.solid.Edge;
import com.mathmod.solid.Node;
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

import java.util.ArrayList;
import java.util.List;

/** Remembers the block that one block of a piece in the air was, and where in the piece it is. */
public class SolidPieceBlockEntity extends BlockEntity implements FusedBlock.Fused {
    public static final ModelProperty<Piece> PIECE = new ModelProperty<>();
    private static final String BLOCK_TAG = "block";
    private static final String AT_TAG = "at";
    private static final String EDGES_TAG = "edges";

    /**
     * @param block what it was
     * @param at    its place, counted from the Anchor
     * @param edges the edges through it, or none for a node
     */
    public record Piece(BlockState block, Node at, List<Edge> edges) {
        public Piece {
            edges = List.copyOf(edges);
        }

        public BlockPos middle(BlockPos pos) {
            return pos.offset(-at.x(), -at.y(), -at.z());
        }
    }

    @Nullable
    private Piece piece;
    /** True while the whole piece goes back to blocks, so that no part asks for it again. */
    private boolean leaves;

    public SolidPieceBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SOLID_PIECE.get(), pos, state);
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

    @Override
    public BlockState block() {
        return piece == null ? Blocks.STONE.defaultBlockState() : piece.block();
    }

    void setPiece(Piece next) {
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
        List<Node> at = SolidPieces.nodes(tag.getIntArray(AT_TAG));
        List<Node> ends = SolidPieces.nodes(tag.getIntArray(EDGES_TAG));
        List<Edge> edges = new ArrayList<>();
        for (int i = 0; i + 1 < ends.size(); i += 2) {
            edges.add(new Edge(ends.get(i), ends.get(i + 1)));
        }
        piece = at.isEmpty() ? null : new Piece(NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag.getCompound(BLOCK_TAG)), at.getFirst(), edges);
        if (level != null && level.isClientSide) {
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (piece != null) {
            tag.put(BLOCK_TAG, NbtUtils.writeBlockState(piece.block()));
            tag.putIntArray(AT_TAG, SolidPieces.numbers(List.of(piece.at())));
            tag.putIntArray(EDGES_TAG, SolidPieces.numbers(piece.edges().stream().flatMap(edge -> java.util.stream.Stream.of(edge.from(), edge.to())).toList()));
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
