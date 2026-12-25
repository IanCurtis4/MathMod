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
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The part of the beam that goes through one block of an arc: a square bar bent along the circle, with the face of the blocks
 * that it is made of, and a line of chalk on both sides.
 */
final class GreatArcModel extends BakedModelWrapper<BakedModel> {
    private static final float HALF = (float) GreatArcBlock.HALF;
    /** Half the width of the chalk, and how far it is above the beam. */
    private static final float CHALK = 1.0F / 16.0F;
    private static final float OVER = 0.004F;
    private static final int WHITE = 0xFFFFFF;
    private static final ChunkRenderTypeSet CUTOUT = ChunkRenderTypeSet.of(RenderType.cutout());

    /** Which slices of the circle go through each block. Resources that are loaded again make a new model. */
    private final Map<GreatProfile, Map<Cell, List<Integer>>> slices = new HashMap<>();

    GreatArcModel(BakedModel plain) {
        super(plain);
    }

    /** Slices of about half a block, so that a cut falls on the lowest and the highest place. */
    private static int count(GreatProfile profile) {
        return 4 * (int) Math.ceil(Math.PI * profile.radius());
    }

    /** Where a cut is, in radians from the lowest place of the circle, toward the east or the south. */
    private static double angle(GreatProfile profile, int cut) {
        return Math.PI * 2.0D * cut / count(profile);
    }

    private static Map<Cell, List<Integer>> slices(GreatProfile profile) {
        List<Cell> cells = profile.cells(profile.drawn());
        Map<Cell, List<Integer>> found = new HashMap<>();
        for (int i = 0; i < count(profile); i++) {
            double middle = (angle(profile, i) + angle(profile, i + 1)) / 2.0D;
            double across = Math.sin(middle) * profile.radius();
            double up = profile.height() - Math.cos(middle) * profile.radius();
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
        double from = angle(profile, slice);
        double to = angle(profile, slice + 1);
        float near = profile.radius() - HALF;
        float far = profile.radius() + HALF;
        float left = slice % 2 * 0.5F;
        float right = left + 0.5F;
        float low = 0.5F - HALF;
        float high = 0.5F + HALF;
        double middle = (from + to) / 2.0D;
        Vector3f out = turned(profile, (float) Math.sin(middle), (float) -Math.cos(middle), 0.0F);
        quad(quads, sprite, WHITE, out, new float[][]{{left, low}, {right, low}, {right, high}, {left, high}},
                at(piece, from, far, -HALF), at(piece, to, far, -HALF), at(piece, to, far, HALF), at(piece, from, far, HALF));
        quad(quads, sprite, WHITE, out.negate(new Vector3f()), new float[][]{{left, low}, {right, low}, {right, high}, {left, high}},
                at(piece, from, near, -HALF), at(piece, to, near, -HALF), at(piece, to, near, HALF), at(piece, from, near, HALF));
        for (int way = -1; way <= 1; way += 2) {
            quad(quads, sprite, WHITE, turned(profile, 0.0F, 0.0F, way), new float[][]{{left, high}, {right, high}, {right, low}, {left, low}},
                    at(piece, from, near, way * HALF), at(piece, to, near, way * HALF), at(piece, to, far, way * HALF), at(piece, from, far, way * HALF));
        }
        // Half of a circle ends at its lowest and its highest place, where the cuts are upright.
        if (profile.drawn() != Drawn.ALL) {
            int half = count(profile) / 2;
            boolean second = profile.drawn() == Drawn.SECOND;
            if (slice % half == 0) {
                end(quads, sprite, piece, from, second ? -1.0F : 1.0F);
            }
            if ((slice + 1) % half == 0) {
                end(quads, sprite, piece, to, second ? -1.0F : 1.0F);
            }
        }
    }

    private static void end(List<BakedQuad> quads, TextureAtlasSprite sprite, Piece piece, double angle, float across) {
        float near = piece.profile().radius() - HALF;
        float far = piece.profile().radius() + HALF;
        quad(quads, sprite, WHITE, turned(piece.profile(), across, 0.0F, 0.0F), new float[][]{{0.5F - HALF, 0.5F - HALF}, {0.5F + HALF, 0.5F - HALF}, {0.5F + HALF, 0.5F + HALF}, {0.5F - HALF, 0.5F + HALF}},
                at(piece, angle, near, -HALF), at(piece, angle, near, HALF), at(piece, angle, far, HALF), at(piece, angle, far, -HALF));
    }

    private static void chalk(List<BakedQuad> quads, TextureAtlasSprite sprite, Piece piece, int slice, int way) {
        GreatProfile profile = piece.profile();
        double from = angle(profile, slice);
        double to = angle(profile, slice + 1);
        float depth = way * (HALF + OVER);
        // Another row of the texture for each slice, so that the gaps in the chalk are not all alike.
        float row = Math.floorMod(slice * 5, 14) / 16.0F;
        float left = slice % 2 * 0.5F;
        quad(quads, sprite, MathSemanticColors.IVORY, turned(profile, 0.0F, 0.0F, way), new float[][]{{left, row}, {left + 0.5F, row}, {left + 0.5F, row + 2.0F * CHALK}, {left, row + 2.0F * CHALK}},
                at(piece, from, profile.radius() - CHALK, depth), at(piece, to, profile.radius() - CHALK, depth), at(piece, to, profile.radius() + CHALK, depth), at(piece, from, profile.radius() + CHALK, depth));
    }

    /** A place of the beam, counted from the corner of its block. */
    private static Vector3f at(Piece piece, double angle, float radius, float depth) {
        GreatProfile profile = piece.profile();
        float across = (float) (Math.sin(angle) * radius) - piece.cell().across();
        float up = (float) (profile.height() - Math.cos(angle) * radius) - piece.cell().up();
        return turned(profile, across, up, depth).add(0.5F, 0.5F, 0.5F);
    }

    private static Vector3f turned(GreatProfile profile, float across, float up, float depth) {
        return profile.alongX() ? new Vector3f(across, up, depth) : new Vector3f(depth, up, across);
    }

    /** Four corners in one or the other direction around, whichever faces along the normal. */
    private static void quad(List<BakedQuad> quads, TextureAtlasSprite sprite, int color, Vector3f normal, float[][] uvs, Vector3f... corners) {
        Vector3f faces = corners[1].sub(corners[0], new Vector3f()).cross(corners[2].sub(corners[0], new Vector3f()));
        boolean turns = faces.dot(normal) < 0.0F;
        // As the game shades the faces of a block, but without a step from one slice to the next.
        float shade = normal.x() * normal.x() * 0.6F + normal.z() * normal.z() * 0.8F + normal.y() * normal.y() * (normal.y() > 0.0F ? 1.0F : 0.5F);
        QuadBakingVertexConsumer quad = new QuadBakingVertexConsumer();
        quad.setSprite(sprite);
        quad.setDirection(Direction.getNearest(normal.x(), normal.y(), normal.z()));
        quad.setShade(false);
        for (int i = 0; i < 4; i++) {
            int corner = turns ? 3 - i : i;
            quad.addVertex(corners[corner].x(), corners[corner].y(), corners[corner].z())
                    .setColor((int) ((color >> 16 & 0xFF) * shade), (int) ((color >> 8 & 0xFF) * shade), (int) ((color & 0xFF) * shade), 0xFF)
                    .setUv(sprite.getU(uvs[corner][0]), sprite.getV(uvs[corner][1])).setUv2(0, 0).setNormal(normal.x(), normal.y(), normal.z());
        }
        quads.add(quad.bakeQuad());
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
