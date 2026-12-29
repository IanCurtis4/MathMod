package com.mathmod.client;

import com.mathmod.MathMod;
import com.mathmod.errand.Orders;
import com.mathmod.item.FieldLensItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.FastColor;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** The arrows of a field lens, for the player who holds it. */
@EventBusSubscriber(modid = MathMod.MOD_ID, value = Dist.CLIENT)
public final class LensArrows {
    /** Longer than the server takes to say them again. */
    private static final int STAYS = 30;
    private static final double LENGTH = 1.6D;
    private static final double HEAD = 0.45D;
    /** Nearer than this it would only stand in the way. */
    private static final double CLOSE = 2.0D;
    private static final int POOR = 0xFFAF7AFF;
    private static final int RICH = 0xFFFFCA43;

    private static List<Orders.Arrow> arrows = List.of();
    @Nullable
    private static ClientLevel level;
    private static long heard;

    private LensArrows() {
    }

    public static void hear(List<Orders.Arrow> next) {
        level = Minecraft.getInstance().level;
        arrows = next;
        heard = level == null ? 0L : level.getGameTime();
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || arrows.isEmpty() || minecraft.player == null) {
            return;
        }
        if (minecraft.level != level || level.getGameTime() - heard > STAYS || !(minecraft.player.getMainHandItem().getItem() instanceof FieldLensItem)
                && !(minecraft.player.getOffhandItem().getItem() instanceof FieldLensItem)) {
            arrows = List.of();
            level = null;
            return;
        }
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer buffer = buffers.getBuffer(RenderType.lines());
        Vec3 camera = event.getCamera().getPosition();
        for (Orders.Arrow arrow : arrows) {
            int color = FastColor.ARGB32.lerp((float) Math.clamp(arrow.order() / 8.0D, 0.0D, 1.0D), POOR, RICH);
            Vec3 middle = arrow.from().subtract(camera);
            if (middle.length() < CLOSE) {
                continue;
            }
            Vec3 tip = middle.add(arrow.way().scale(LENGTH / 2.0D));
            line(event.getPoseStack(), buffer, middle.subtract(arrow.way().scale(LENGTH / 2.0D)), tip, color);
            // Turned to the eye, so its head never looks like a line.
            Vec3 side = arrow.way().cross(middle).normalize().scale(HEAD * 0.6D);
            Vec3 back = tip.subtract(arrow.way().scale(HEAD));
            line(event.getPoseStack(), buffer, tip, back.add(side), color);
            line(event.getPoseStack(), buffer, tip, back.subtract(side), color);
            line(event.getPoseStack(), buffer, back.add(side), back.subtract(side), color);
        }
        buffers.endBatch(RenderType.lines());
    }

    private static void line(PoseStack pose, VertexConsumer buffer, Vec3 from, Vec3 to, int color) {
        Vec3 along = to.subtract(from).normalize();
        for (Vec3 end : List.of(from, to)) {
            buffer.addVertex(pose.last(), (float) end.x, (float) end.y, (float) end.z).setColor(color)
                    .setNormal(pose.last(), (float) along.x, (float) along.y, (float) along.z);
        }
    }
}
