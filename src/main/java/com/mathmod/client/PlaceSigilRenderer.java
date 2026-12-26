package com.mathmod.client;

import com.mathmod.block.PlaceSigilBlockEntity;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.PlaceGlyph;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** The sigil of a value in chalk: the symbol of its name, as large as its block. */
final class PlaceSigilRenderer implements BlockEntityRenderer<PlaceSigilBlockEntity> {
    PlaceSigilRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(PlaceSigilBlockEntity sigil, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int overlay) {
        sigil.value().ifPresent(value -> {
            pose.pushPose();
            pose.translate(0.5D, ChalkFloor.HEIGHT, 0.5D);
            int light = sigil.getLevel() == null ? packedLight : LevelRenderer.getLightColor(sigil.getLevel(), sigil.getBlockPos());
            new ChalkFloor(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(ChalkFloor.TEXTURE)), new ChalkFloor.Light(cell -> light, light))
                    .glyph(value.name(), 0, 0, 2, ChalkColor.WHITE.rgb(), light, 0.0F);
            pose.popPose();
        });
    }
}
