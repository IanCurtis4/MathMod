package com.mathmod.client;

import com.mathmod.MathMod;
import com.mathmod.block.GreatArcBlock;
import com.mathmod.block.GreatArcBlockEntity;
import com.mathmod.block.GreatArcBlockEntity.Piece;
import com.mathmod.great.GreatProfile;
import com.mathmod.great.GreatProfile.Cell;
import com.mathmod.great.GreatProfile.Drawn;
import com.mathmod.presentation.MathSemanticColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The part of the beam that goes through one block of an arc: a square bar bent along the outline, with the face of the blocks
 * that it is made of, and a line of chalk on both sides.
 */
final class GreatArcModel extends BakedModelWrapper<BakedModel> {
    private static final float HALF = (float) GreatArcBlock.HALF;
    /** Half the width of the chalk, and how far it is above the beam. */
    private static final float CHALK = 1.0F / 16.0F;
    private static final float OVER = 0.004F;
    private static final ChunkRenderTypeSet CUTOUT = ChunkRenderTypeSet.of(RenderType.cutout());

    /** Which slices of the outline go through each block. Resources that are loaded again make a new model. */
    private final Map<GreatProfile, Map<Cell, List<Integer>>> slices = new HashMap<>();

    GreatArcModel(BakedModel plain) {
        super(plain);
    }

    private static Map<Cell, List<Integer>> slices(GreatProfile profile) {
        List<Cell> cells = profile.cells(profile.drawn());
        Map<Cell, List<Integer>> found = new HashMap<>();
        for (int i = 0; i < profile.cuts(); i++) {
            if (profile.gap(i)) {
                continue;
            }
            double[] from = profile.at(i, 0.0D);
            double[] to = profile.at(i + 1, 0.0D);
            double across = (from[0] + to[0]) / 2.0D;
            double up = (from[1] + to[1]) / 2.0D;
            if (profile.drawn() == Drawn.FIRST && across > 0.0D || profile.drawn() == Drawn.SECOND && across < 0.0D) {
                continue;
            }
            Cell nearest = null;
            double distance = Double.MAX_VALUE;
            for (Cell cell : cells) {
                double away = Math.max(Math.abs(cell.across() - across), Math.abs(cell.up() - up));
                if (away < distance) {
                    distance = away;
                    nearest = cell;
                }
            }
            found.computeIfAbsent(nearest, any -> new ArrayList<>()).add(i);
        }
        return found;
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random, ModelData data, @Nullable RenderType type) {
        Piece piece = data.get(GreatArcBlockEntity.PIECE);
        if (piece == null) {
            return super.getQuads(state, side, random, data, type);
        }
        if (side != null) {
            return List.of();
        }
        BakedModel plain = plain(piece);
        List<Integer> here;
        synchronized (slices) {
            here = slices.computeIfAbsent(piece.profile(), GreatArcModel::slices).getOrDefault(piece.cell(), List.of());
        }
        List<BakedQuad> quads = new ArrayList<>();
        if (type == null || plain.getRenderTypes(piece.block(), random, ModelData.EMPTY).contains(type)) {
            TextureAtlasSprite sprite = plain.getParticleIcon(ModelData.EMPTY);
            here.forEach(slice -> beam(quads, sprite, piece, slice));
        }
        if (type == null || type == RenderType.cutout()) {
            TextureAtlasSprite chalk = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(MathMod.id("block/chalk_stroke"));
            here.forEach(slice -> {
                chalk(quads, chalk, piece, slice, 1);
                chalk(quads, chalk, piece, slice, -1);
            });
        }
        return quads;
    }

    private static BakedModel plain(Piece piece) {
        return Minecraft.getInstance().getBlockRenderer().getBlockModel(piece.block());
    }

    private static void beam(List<BakedQuad> quads, TextureAtlasSprite sprite, Piece piece, int slice) {
        GreatProfile profile = piece.profile();
        int from = slice;
        int to = slice + 1;
        float near = -HALF;
        float far = HALF;
        float left = slice % 2 * 0.5F;
        float right = left + 0.5F;
        float low = 0.5F - HALF;
        float high = 0.5F + HALF;
        double[] outward = profile.outward(slice);
        Vector3f out = turned(profile, (float) outward[0], (float) outward[1], 0.0F);
        BarQuads.quad(quads, sprite, out, new float[][]{{left, low}, {right, low}, {right, high}, {left, high}},
                at(piece, from, far, -HALF), at(piece, to, far, -HALF), at(piece, to, far, HALF), at(piece, from, far, HALF));
        BarQuads.quad(quads, sprite, out.negate(new Vector3f()), new float[][]{{left, low}, {right, low}, {right, high}, {left, high}},
                at(piece, from, near, -HALF), at(piece, to, near, -HALF), at(piece, to, near, HALF), at(piece, from, near, HALF));
        for (int way = -1; way <= 1; way += 2) {
            BarQuads.quad(quads, sprite, turned(profile, 0.0F, 0.0F, way), new float[][]{{left, high}, {right, high}, {right, low}, {left, low}},
                    at(piece, from, near, way * HALF), at(piece, to, near, way * HALF), at(piece, to, far, way * HALF), at(piece, from, far, way * HALF));
        }
        // Half of an outline ends at its lowest and its highest place, where the cuts are upright.
        if (profile.drawn() != Drawn.ALL && (profile.free() == null || !profile.free().loop())) {
            int half = profile.cuts() / 2;
            boolean second = profile.drawn() == Drawn.SECOND;
            if (slice % half == 0) {
                end(quads, sprite, piece, from, second ? -1.0F : 1.0F);
            }
            if ((slice + 1) % half == 0) {
                end(quads, sprite, piece, to, second ? -1.0F : 1.0F);
            }
        }
    }

    private static void end(List<BakedQuad> quads, TextureAtlasSprite sprite, Piece piece, int cut, float across) {
        float near = -HALF;
        float far = HALF;
        BarQuads.quad(quads, sprite, turned(piece.profile(), across, 0.0F, 0.0F), new float[][]{{0.5F - HALF, 0.5F - HALF}, {0.5F + HALF, 0.5F - HALF}, {0.5F + HALF, 0.5F + HALF}, {0.5F - HALF, 0.5F + HALF}},
                at(piece, cut, near, -HALF), at(piece, cut, near, HALF), at(piece, cut, far, HALF), at(piece, cut, far, -HALF));
    }

    private static void chalk(List<BakedQuad> quads, TextureAtlasSprite sprite, Piece piece, int slice, int way) {
        GreatProfile profile = piece.profile();
        int from = slice;
        int to = slice + 1;
        float depth = way * (HALF + OVER);
        // Another row of the texture for each slice, so that the gaps in the chalk are not all alike.
        float row = Math.floorMod(slice * 5, 14) / 16.0F;
        float left = slice % 2 * 0.5F;
        BarQuads.quad(quads, sprite, MathSemanticColors.IVORY, turned(profile, 0.0F, 0.0F, way), new float[][]{{left, row}, {left + 0.5F, row}, {left + 0.5F, row + 2.0F * CHALK}, {left, row + 2.0F * CHALK}},
                at(piece, from, -CHALK, depth), at(piece, to, -CHALK, depth), at(piece, to, CHALK, depth), at(piece, from, CHALK, depth));
    }

    /** A place of the beam, counted from the corner of its block. @param out blocks from the outline */
    private static Vector3f at(Piece piece, int cut, float out, float depth) {
        double[] place = piece.profile().at(cut, out);
        return turned(piece.profile(), (float) (place[0] - piece.cell().across()), (float) (place[1] - piece.cell().up()), depth).add(0.5F, 0.5F, 0.5F);
    }

    private static Vector3f turned(GreatProfile profile, float across, float up, float depth) {
        return profile.alongX() ? new Vector3f(across, up, depth) : new Vector3f(depth, up, across);
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        Piece piece = data.get(GreatArcBlockEntity.PIECE);
        return piece == null ? super.getRenderTypes(state, random, data)
                : ChunkRenderTypeSet.union(plain(piece).getRenderTypes(piece.block(), random, ModelData.EMPTY), CUTOUT);
    }

    @Override
    public TextureAtlasSprite getParticleIcon(ModelData data) {
        Piece piece = data.get(GreatArcBlockEntity.PIECE);
        return piece == null ? super.getParticleIcon(data) : plain(piece).getParticleIcon(ModelData.EMPTY);
    }

    @Override
    public boolean useAmbientOcclusion() {
        return false;
    }
}
