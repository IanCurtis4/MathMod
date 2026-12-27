package com.mathmod.client;

import com.mathmod.MathMod;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.presentation.MathSemanticColors;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.joml.Quaternionf;

import java.util.List;

/**
 * Symbols and things in a model that always face whoever looks.
 *
 * @param half  half their size, in blocks
 * @param pixel a pixel of the screen, in blocks
 */
record Billboard(float yaw, float pitch, float half, float pixel) {
    /** In blocks, and the least one on the screen. */
    private static final float HALF = 0.35F;
    private static final float LEAST_HALF = 6.0F;
    /** The plate behind a thing, against the size of the thing. */
    private static final float PLATE = 1.1F;
    private static final float PLATE_BEHIND = 0.1F;
    /** Behind words. */
    private static final int LABEL = 0xD01C2028;

    /** @param scale pixels for a block */
    static Billboard of(float yaw, float pitch, float scale) {
        return new Billboard(yaw, pitch, Math.max(HALF, LEAST_HALF / scale), 1.0F / scale);
    }

    void face(PoseStack pose) {
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.mulPose(Axis.XP.rotationDegrees(-pitch));
    }

    /** For what turns to a camera by itself. */
    Quaternionf camera() {
        return new Quaternionf().rotationY(-yaw * Mth.DEG_TO_RAD).rotateX(-pitch * Mth.DEG_TO_RAD);
    }

    /** Symbols side by side, some blocks above the pose. */
    void row(PoseStack pose, MultiBufferSource buffers, List<Mark> signs, float above, Level level) {
        pose.translate(0.0F, above + half, 0.0F);
        for (int i = 0; i < signs.size(); i++) {
            pose.pushPose();
            pose.translate((i * 2 - signs.size() + 1) * half, 0.0F, 0.0F);
            thing(pose, buffers, signs.get(i), level);
            pose.popPose();
        }
    }

    private void sign(PoseStack pose, MultiBufferSource buffers, Sign sign, float x) {
        sign.texture().ifPresent(texture -> {
            VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(MathMod.id(texture)));
            for (int corner = 0; corner < 4; corner++) {
                boolean right = corner == 2 || corner == 3;
                boolean low = corner == 1 || corner == 2;
                buffer.addVertex(pose.last(), x + (right ? half : -half), low ? -half : half, 0.0F).setColor(-1).setUv(right ? 1.0F : 0.0F, low ? 1.0F : 0.0F)
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0.0F, 1.0F, 0.0F);
            }
        });
    }

    /** Words as large as those of the screen, in the middle of the pose. */
    void label(PoseStack pose, MultiBufferSource buffers, String text) {
        Font font = Minecraft.getInstance().font;
        // The font lays the plate behind the words on the other side of them.
        pose.scale(pixel, -pixel, -pixel);
        font.drawInBatch(text, -font.width(text) / 2.0F, -4.0F, MathSemanticColors.opaque(MathSemanticColors.IVORY), false, pose.last().pose(), buffers,
                Font.DisplayMode.NORMAL, LABEL, LightTexture.FULL_BRIGHT);
    }

    /** What a symbol names, or the symbol itself. */
    void thing(PoseStack pose, MultiBufferSource buffers, Mark what, Level level) {
        if (MatterIcons.has(what)) {
            plate(pose, buffers);
            MatterIcons.flat(Minecraft.getInstance().getItemRenderer(), what, 2.0F * half, pose, buffers, level, LightTexture.FULL_BRIGHT);
        } else {
            sign(pose, buffers, what.sign(), 0.0F);
        }
    }

    /** Something pale behind a thing, because coal can not be seen on a dark floor. */
    private void plate(PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer buffer = buffers.getBuffer(RenderType.debugQuads());
        float edge = half * PLATE;
        for (int corner = 0; corner < 4; corner++) {
            buffer.addVertex(pose.last(), corner == 2 || corner == 3 ? edge : -edge, corner == 1 || corner == 2 ? -edge : edge, -PLATE_BEHIND)
                    .setColor(MathSemanticColors.opaque(MathSemanticColors.IVORY));
        }
    }
}
