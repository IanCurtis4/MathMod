package com.mathmod.client;

import com.mathmod.block.SolidPieceBlock;
import com.mathmod.block.SolidPieceBlockEntity;
import com.mathmod.block.SolidPieceBlockEntity.Piece;
import com.mathmod.solid.Edge;
import com.mathmod.solid.Node;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** The part of a straight bar that goes through one block of an edge. A node looks like the block that it was. */
final class SolidPieceModel extends BakedModelWrapper<BakedModel> {
    private static final float HALF = (float) SolidPieceBlock.HALF;
    private static final float[][] FACE = {{0.0F, 0.25F}, {1.0F, 0.25F}, {1.0F, 0.75F}, {0.0F, 0.75F}};

    SolidPieceModel(BakedModel plain) {
        super(plain);
    }

    private static BakedModel plain(Piece piece) {
        return Minecraft.getInstance().getBlockRenderer().getBlockModel(piece.block());
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random, ModelData data, @Nullable RenderType type) {
        Piece piece = data.get(SolidPieceBlockEntity.PIECE);
        if (piece == null) {
            return super.getQuads(state, side, random, data, type);
        }
        if (piece.edges().isEmpty()) {
            return plain(piece).getQuads(piece.block(), side, random, ModelData.EMPTY, type);
        }
        if (side != null) {
            return List.of();
        }
        List<BakedQuad> quads = new ArrayList<>();
        TextureAtlasSprite sprite = plain(piece).getParticleIcon(ModelData.EMPTY);
        piece.edges().forEach(edge -> bar(quads, sprite, piece.at(), edge));
        return quads;
    }

    private static void bar(List<BakedQuad> quads, TextureAtlasSprite sprite, Node at, Edge edge) {
        Vector3f way = new Vector3f(edge.to().x() - edge.from().x(), edge.to().y() - edge.from().y(), edge.to().z() - edge.from().z());
        float steps = Math.max(Math.abs(way.x()), Math.max(Math.abs(way.y()), Math.abs(way.z())));
        float step = Math.max(Math.abs(at.x() - edge.from().x()), Math.max(Math.abs(at.y() - edge.from().y()), Math.abs(at.z() - edge.from().z())));
        Vector3f middle = new Vector3f(edge.from().x() - at.x() + 0.5F, edge.from().y() - at.y() + 0.5F, edge.from().z() - at.z() + 0.5F);
        // The first and the last block carry the bar into the node, which hides its end.
        Vector3f from = way.mul((step <= 1.0F ? 0.0F : step - 0.5F) / steps, new Vector3f()).add(middle);
        Vector3f to = way.mul((step >= steps - 1.0F ? steps : step + 0.5F) / steps, new Vector3f()).add(middle);
        // Two directions across the bar. An upright bar has none that is level by itself.
        Vector3f across = way.x() == 0.0F && way.z() == 0.0F ? new Vector3f(1.0F, 0.0F, 0.0F) : new Vector3f(way.z(), 0.0F, -way.x()).normalize();
        Vector3f over = across.cross(way, new Vector3f()).normalize();
        Vector3f[] out = {across, over, across.negate(new Vector3f()), over.negate(new Vector3f())};
        for (int i = 0; i < 4; i++) {
            Vector3f normal = out[i];
            Vector3f beside = out[(i + 1) % 4];
            BarQuads.quad(quads, sprite, normal, FACE, corner(from, normal, beside, -1), corner(to, normal, beside, -1), corner(to, normal, beside, 1), corner(from, normal, beside, 1));
        }
    }

    private static Vector3f corner(Vector3f end, Vector3f normal, Vector3f beside, int way) {
        return new Vector3f(end).add(normal.mul(HALF, new Vector3f())).add(beside.mul(way * HALF, new Vector3f()));
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        Piece piece = data.get(SolidPieceBlockEntity.PIECE);
        return piece == null ? super.getRenderTypes(state, random, data) : plain(piece).getRenderTypes(piece.block(), random, ModelData.EMPTY);
    }

    @Override
    public TextureAtlasSprite getParticleIcon(ModelData data) {
        Piece piece = data.get(SolidPieceBlockEntity.PIECE);
        return piece == null ? super.getParticleIcon(data) : plain(piece).getParticleIcon(ModelData.EMPTY);
    }

    @Override
    public boolean useAmbientOcclusion() {
        return false;
    }
}
