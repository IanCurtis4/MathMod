package com.mathmod.client;

import com.mathmod.MathMod;
import com.mathmod.block.RitualSheetBlock;
import com.mathmod.block.RitualSheetBlockEntity;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** What can be told of a sheet from afar: its figure in the colour of its chalk, what it carries and which way. */
final class RitualSheetRenderer implements BlockEntityRenderer<RitualSheetBlockEntity> {
    private static final ResourceLocation STROKE = MathMod.id("textures/block/chalk_stroke.png");
    private static final float PIXEL = 1.0F / 16.0F;
    /** From the middle of the block to the paper, which is one pixel thick at the most. */
    private static final float PAPER = -0.5F + 1.05F * PIXEL;
    private static final float ABOVE = 0.004F;
    private static final float RADIUS = 6.0F * PIXEL;
    private static final float HALF_WIDTH = 0.5F * PIXEL;
    private static final int AS_IT_IS = 0xFFFFFF;

    private final ItemRenderer items;

    RitualSheetRenderer(BlockEntityRendererProvider.Context context) {
        items = context.getItemRenderer();
    }

    @Override
    public void render(RitualSheetBlockEntity sheet, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Errand errand = sheet.errand().orElse(null);
        if (errand == null || sheet.getLevel() == null) {
            return;
        }
        Direction out = sheet.getBlockState().getValue(RitualSheetBlock.FACING);
        pose.pushPose();
        pose.translate(0.5D, 0.5D, 0.5D);
        // The south of the pose becomes the way out of the block.
        pose.mulPose(switch (out) {
            case UP -> Axis.XP.rotationDegrees(-90.0F);
            case DOWN -> Axis.XP.rotationDegrees(90.0F);
            default -> Axis.YP.rotationDegrees(-out.toYRot());
        });
        pose.translate(0.0F, 0.0F, PAPER);
        figure(errand, pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(STROKE)),
                errand.color().rgb(), light);
        Mark what = errand.what();
        if (what.sign() == Sign.MATTER || MatterIcons.has(what)) {
            pose.translate(0.0F, 0.0F, 2.0F * ABOVE);
            MatterIcons.flat(items, what, 0.36F, pose, buffers, sheet.getLevel(), light);
        } else {
            icon(what.sign(), 0.0F, 0.0F, 0.5F, pose.last(), buffers, light);
        }
        Mark block = errand.block().orElse(null);
        if (block != null && MatterIcons.has(block)) {
            pose.translate(4.0F * PIXEL, -4.0F * PIXEL, ABOVE);
            MatterIcons.flat(items, block, 0.2F, pose, buffers, sheet.getLevel(), light);
        } else {
            icon(errand.place(), 4.0F * PIXEL, -4.0F * PIXEL, 0.35F, pose.last(), buffers, light);
        }
        pose.popPose();
    }

    /** A regular figure with as many corners as the errand has questions. A line lies under what it carries. */
    private static void figure(Errand errand, PoseStack.Pose pose, VertexConsumer buffer, int color, int light) {
        int corners = errand.kind().questions().size();
        if (corners == 2) {
            stroke(-RADIUS, -RADIUS * 0.75F, RADIUS * 0.5F, -RADIUS * 0.75F, pose, buffer, color, light);
            return;
        }
        for (int i = 0; i < corners; i++) {
            float from = Mth.TWO_PI * i / corners;
            float to = Mth.TWO_PI * (i + 1) / corners;
            stroke(RADIUS * Mth.sin(from), RADIUS * Mth.cos(from), RADIUS * Mth.sin(to), RADIUS * Mth.cos(to), pose, buffer, color, light);
        }
    }

    private static void stroke(float x0, float y0, float x1, float y1, PoseStack.Pose pose, VertexConsumer buffer, int color, int light) {
        float length = Mth.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0));
        float acrossX = -(y1 - y0) / length * HALF_WIDTH;
        float acrossY = (x1 - x0) / length * HALF_WIDTH;
        vertex(x0 + acrossX, y0 + acrossY, 0.5F, 0.5F, pose, buffer, color, light);
        vertex(x0 - acrossX, y0 - acrossY, 0.5F, 0.5F, pose, buffer, color, light);
        vertex(x1 - acrossX, y1 - acrossY, 0.5F, 0.5F, pose, buffer, color, light);
        vertex(x1 + acrossX, y1 + acrossY, 0.5F, 0.5F, pose, buffer, color, light);
    }

    /** @param size how much of a pixel of the paper each of its own takes */
    private static void icon(Sign sign, float x, float y, float size, PoseStack.Pose pose, MultiBufferSource buffers, int light) {
        sign.texture().ifPresent(texture -> {
            VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(MathMod.id(texture)));
            float halfWidth = sign.width() * PIXEL * size / 2.0F;
            float halfHeight = sign.height() * PIXEL * size / 2.0F;
            vertex(x - halfWidth, y + halfHeight, 0.0F, 0.0F, pose, buffer, AS_IT_IS, light);
            vertex(x - halfWidth, y - halfHeight, 0.0F, 1.0F, pose, buffer, AS_IT_IS, light);
            vertex(x + halfWidth, y - halfHeight, 1.0F, 1.0F, pose, buffer, AS_IT_IS, light);
            vertex(x + halfWidth, y + halfHeight, 1.0F, 0.0F, pose, buffer, AS_IT_IS, light);
        });
    }

    private static void vertex(float x, float y, float u, float v, PoseStack.Pose pose, VertexConsumer buffer, int color, int light) {
        buffer.addVertex(pose, x, y, ABOVE).setColor(0xFF000000 | color).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0.0F, 0.0F, 1.0F);
    }
}
