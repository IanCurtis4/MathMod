package com.mathmod.client;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.solid.Doorway;
import com.mathmod.solid.Face;
import com.mathmod.solid.Node;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** A veil on each side of an open doorway, which nobody sees through. Slow waves run over it. */
@EventBusSubscriber(modid = MathMod.MOD_ID, value = Dist.CLIENT)
public final class DoorwayVeils {
    private static final int COLOR = 0x6A4FC4;
    private static final int LIGHT = 0xB9A6FF;
    private static final double WAVE_TICKS = 18.0D;

    private DoorwayVeils() {
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        for (RuneAnchorBlockEntity anchor : RuneAnchorBlockEntity.shownDoorways()) {
            if (minecraft.level != null && anchor.getLevel() == minecraft.level) {
                anchor.doorway().ifPresent(door -> show(minecraft, event, anchor.getBlockPos(), door));
            }
        }
    }

    private static void show(Minecraft minecraft, RenderLevelStageEvent event, BlockPos middle, Doorway door) {
        double time = (minecraft.level.getGameTime() % 100_000L + event.getPartialTick().getGameTimeDeltaPartialTick(false)) / WAVE_TICKS;
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(middle.getX() + 0.5D - camera.x, middle.getY() + 0.5D - camera.y, middle.getZ() + 0.5D - camera.z);
        VertexConsumer buffer = buffers.getBuffer(ShellDrawing.SURFACE);
        for (Face face : door.solid().faces()) {
            Vec3 center = face.nodes().stream().map(DoorwayVeils::at).reduce(Vec3.ZERO, Vec3::add).scale(1.0D / face.corners());
            for (int i = 0; i < face.corners(); i++) {
                Vec3 one = at(face.nodes().get(i));
                Vec3 next = at(face.nodes().get((i + 1) % face.corners()));
                vertex(pose, buffer, center, LIGHT, time);
                vertex(pose, buffer, one, COLOR, time);
                vertex(pose, buffer, next, COLOR, time);
                vertex(pose, buffer, center, LIGHT, time);
            }
        }
        buffers.endBatch(ShellDrawing.SURFACE);
        pose.popPose();
    }

    private static Vec3 at(Node node) {
        return new Vec3(node.x(), node.y(), node.z());
    }

    private static void vertex(PoseStack pose, VertexConsumer buffer, Vec3 at, int color, double time) {
        int alpha = (int) (150.0D + 50.0D * Math.sin(time + at.x * 0.7D + at.y * 0.4D + at.z * 0.9D));
        buffer.addVertex(pose.last(), (float) at.x, (float) at.y, (float) at.z).setColor(alpha << 24 | color);
    }
}
