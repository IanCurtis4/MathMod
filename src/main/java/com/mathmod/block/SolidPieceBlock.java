package com.mathmod.block;

import com.mathmod.block.SolidPieceBlockEntity.Piece;
import com.mathmod.solid.Edge;
import com.mathmod.solid.Node;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** A block of a piece that a plumb line made out of chalk in the air: a straight bar along its edge, or a node. */
public class SolidPieceBlock extends FusedBlock {
    public static final MapCodec<SolidPieceBlock> CODEC = BlockBehaviour.simpleCodec(SolidPieceBlock::new);
    /** Half the width of a bar, in blocks. */
    public static final double HALF = 0.25D;
    private static final int BOXES = 8;

    private static final Map<Bar, VoxelShape> SHAPES = new ConcurrentHashMap<>();

    /** One edge as a block sees it. */
    private record Bar(Node from, Node to) {
    }

    public SolidPieceBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SolidPieceBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (!(level.getBlockEntity(pos) instanceof SolidPieceBlockEntity entity) || entity.piece() == null || entity.piece().edges().isEmpty()) {
            return Shapes.block();
        }
        Piece piece = entity.piece();
        VoxelShape shape = Shapes.empty();
        for (Edge edge : piece.edges()) {
            shape = Shapes.or(shape, SHAPES.computeIfAbsent(new Bar(from(piece.at(), edge.from()), from(piece.at(), edge.to())), SolidPieceBlock::shape));
        }
        return shape.isEmpty() ? Shapes.block() : shape;
    }

    private static Node from(Node at, Node node) {
        return new Node(node.x() - at.x(), node.y() - at.y(), node.z() - at.z());
    }

    /** The small boxes of the block that the bar goes through. */
    private static VoxelShape shape(Bar bar) {
        Vec3 from = new Vec3(bar.from().x(), bar.from().y(), bar.from().z());
        Vec3 way = new Vec3(bar.to().x(), bar.to().y(), bar.to().z()).subtract(from).normalize();
        double size = 1.0D / BOXES;
        VoxelShape shape = Shapes.empty();
        for (int x = 0; x < BOXES; x++) {
            for (int y = 0; y < BOXES; y++) {
                for (int z = 0; z < BOXES; z++) {
                    Vec3 at = new Vec3((x + 0.5D) * size - 0.5D, (y + 0.5D) * size - 0.5D, (z + 0.5D) * size - 0.5D).subtract(from);
                    if (at.subtract(way.scale(at.dot(way))).length() <= HALF + size / 2.0D) {
                        shape = Shapes.joinUnoptimized(shape, Shapes.box(x * size, y * size, z * size, (x + 1) * size, (y + 1) * size, (z + 1) * size), BooleanOp.OR);
                    }
                }
            }
        }
        return shape.optimize();
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        SolidPieceBlockEntity gone = !state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof SolidPieceBlockEntity found ? found : null;
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (gone != null && level instanceof ServerLevel serverLevel) {
            SolidPieces.broken(serverLevel, pos, gone);
        }
    }
}
