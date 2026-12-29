package com.mathmod.client;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieceBlockEntity;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

/** The symbol of a node, on each of its sides. The Anchor below knows it. */
final class SolidPieceRenderer implements BlockEntityRenderer<SolidPieceBlockEntity> {
    SolidPieceRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(SolidPieceBlockEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int overlay) {
        if (entity.getLevel() == null || entity.piece() == null || !entity.piece().edges().isEmpty()
                || !(entity.getLevel().getBlockEntity(entity.piece().middle(entity.getBlockPos())) instanceof RuneAnchorBlockEntity anchor)) {
            return;
        }
        Mark mark = anchor.solid().map(form -> form.marks().get(entity.piece().at())).orElse(null);
        if (mark == null) {
            return;
        }
        for (Direction side : Direction.values()) {
            int light = LevelRenderer.getLightColor(entity.getLevel(), entity.getBlockPos().relative(side));
            pose.pushPose();
            pose.translate(0.5D, 0.5D, 0.5D);
            pose.mulPose(side.getRotation());
            pose.translate(0.0D, 0.5D, 0.0D);
            ChalkFloor.Light even = new ChalkFloor.Light(cell -> light, light);
            mark.sign().texture().filter(texture -> mark.sign() != Sign.TOWARD).map(MathMod::id).ifPresent(texture -> floor(pose, buffers, texture, even).faceSign(mark.sign(), light));
            ChalkFloor plate = floor(pose, buffers, ChalkFloor.TEXTURE, even);
            plate.faceDots(mark, light);
            if (mark.sign() == Sign.TOWARD) {
                plate.faceGlyph(mark.matter(), light);
            }
            pose.popPose();
        }
    }

    private static ChalkFloor floor(PoseStack pose, MultiBufferSource buffers, ResourceLocation texture, ChalkFloor.Light light) {
        return new ChalkFloor(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light);
    }
}
