package com.mathmod.client;

import com.mathmod.MathMod;
import com.mathmod.great.GreatShell;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Shows a player the shell that a great figure would make: the circle turns around the axis, the shell closes and grows to its
 * size in the world. Only this player sees it, and it costs nothing.
 */
@EventBusSubscriber(modid = MathMod.MOD_ID, value = Dist.CLIENT)
public final class ShellRehearsal {
    /** Ticks that the whole shell stays, and those in which it fades out at the end. */
    private static final int STAYS = 240;
    private static final int FADES = 30;

    @Nullable
    private static Show show;

    private record Show(ClientLevel level, BlockPos middle, GreatShell shell, long start) {
    }

    private ShellRehearsal() {
    }

    public static void start(ClientLevel level, BlockPos middle, GreatShell shell) {
        show = new Show(level, middle, shell, level.getGameTime());
        if (Minecraft.getInstance().player != null) {
            Minecraft.getInstance().player.displayClientMessage(Component.translatable("great.mathmod.rehearsal", Math.round(shell.widest())), true);
        }
    }

    /** For whoever has no world of the client at hand. */
    public static void start(BlockPos middle, GreatShell shell) {
        if (Minecraft.getInstance().level != null) {
            start(Minecraft.getInstance().level, middle, shell);
        }
    }

    public static void stop() {
        show = null;
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (show == null || event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        double ticks = show.level().getGameTime() - show.start() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        double left = show.shell().forming() + STAYS - ticks;
        if (minecraft.level != show.level() || left <= 0.0D || ticks < -1.0D) {
            show = null;
            return;
        }
        float strength = (float) Math.min(1.0D, left / FADES);
        GreatShell.Moment moment = show.shell().at(ticks);
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(show.middle().getX() + 0.5D - camera.x, show.middle().getY() + 0.5D - camera.y, show.middle().getZ() + 0.5D - camera.z);
        if (moment.closed()) {
            ShellDrawing.line(ShellDrawing.ground(show.level(), show.middle(), show.shell(), moment.radius()), pose, buffers.getBuffer(ShellDrawing.SURFACE), strength);
        }
        buffers.endBatch(ShellDrawing.SURFACE);
        ShellDrawing.shell(show.shell(), moment, pose, buffers, strength);
        pose.popPose();
    }
}
