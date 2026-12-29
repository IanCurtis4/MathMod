package com.mathmod.client;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import org.joml.Vector3f;

import java.util.List;

/** Faces of bars that do not lie along the grid. */
final class BarQuads {
    private static final int WHITE = 0xFFFFFF;

    private BarQuads() {
    }

    static void quad(List<BakedQuad> quads, TextureAtlasSprite sprite, Vector3f normal, float[][] uvs, Vector3f... corners) {
        quad(quads, sprite, WHITE, normal, uvs, corners);
    }

    /** Four corners in one or the other direction around, whichever faces along the normal. */
    static void quad(List<BakedQuad> quads, TextureAtlasSprite sprite, int color, Vector3f normal, float[][] uvs, Vector3f... corners) {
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
}
