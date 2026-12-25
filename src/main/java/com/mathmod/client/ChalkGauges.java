package com.mathmod.client;

import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Spot;
import com.mathmod.errand.ErrandReport.Mood;
import com.mathmod.presentation.MathSemanticColors;
import com.mathmod.scene.Gauge;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;

import java.util.List;
import java.util.stream.IntStream;

/** How a ritual goes, on its own symbols: a ring that fills clockwise from the north, and a value on its edge. */
public final class ChalkGauges {
    /** Just outside of the chalk rings around a symbol, and of the Anchor. */
    private static final int RADIUS = 13;
    /** What is not full yet. */
    private static final int EMPTY = 0x394F54;
    private static final int PLATE = 0xD01C2028;
    /** Blocks for one pixel of a letter. */
    private static final float LETTER = 1.0F / 32.0F;
    private static final float ABOVE = 0.024F;
    /** The pixels of the ring, in the order in which it fills. */
    private static final List<Spot> RING = IntStream.range(0, RADIUS * 8)
            .mapToObj(step -> Mth.TWO_PI * step / (RADIUS * 8))
            .map(turn -> new Spot(Math.round(Mth.sin(turn) * RADIUS), Math.round(-Mth.cos(turn) * RADIUS))).distinct().toList();

    private ChalkGauges() {
    }

    public static int color(Mood mood) {
        return switch (mood) {
            case WORKS -> MathSemanticColors.GREEN;
            case WAITS -> MathSemanticColors.GOLD;
            case STOPPED -> MathSemanticColors.CORAL;
        };
    }

    static void rings(ChalkFloor floor, List<Gauge> gauges) {
        for (Gauge gauge : gauges) {
            int x = (int) Math.round(gauge.spot().x() * DrawnPixels.BLOCK);
            int z = (int) Math.round(gauge.spot().z() * DrawnPixels.BLOCK);
            int full = gauge.part() == Gauge.WHOLE ? RING.size() : Math.ceilDiv(RING.size() * gauge.part(), 100);
            for (int i = 0; i < RING.size(); i++) {
                floor.glow(x + (int) RING.get(i).x(), z + (int) RING.get(i).z(), 1, 1, i < full ? color(gauge.mood()) : EMPTY, 0.015F);
            }
        }
    }

    /**
     * Flat on the floor, on the side of each symbol that is nearest to who reads.
     *
     * @param turn degrees that the letters turn from having their top to the north. Only whole quarters count
     */
    static void values(PoseStack pose, MultiBufferSource buffers, Font font, List<Gauge> gauges, float turn) {
        float quarter = Math.round(turn / 90.0F) * 90.0F;
        for (Gauge gauge : gauges) {
            if (gauge.value().isEmpty()) {
                continue;
            }
            pose.pushPose();
            pose.translate(gauge.spot().x(), ABOVE, gauge.spot().z());
            pose.mulPose(Axis.YP.rotationDegrees(quarter));
            pose.translate(0.0F, 0.0F, RADIUS / (float) DrawnPixels.BLOCK);
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            pose.scale(LETTER, LETTER, LETTER);
            font.drawInBatch(gauge.value(), -font.width(gauge.value()) / 2.0F, -4.0F, MathSemanticColors.opaque(MathSemanticColors.IVORY), false,
                    pose.last().pose(), buffers, Font.DisplayMode.NORMAL, PLATE, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
    }
}
