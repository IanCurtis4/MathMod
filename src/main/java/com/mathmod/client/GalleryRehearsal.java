package com.mathmod.client;

import com.mathmod.MathMod;
import com.mathmod.great.Gallery;
import com.mathmod.presentation.MathSemanticColors;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Shows a player the gallery that a drill would dig, also through the rock. Only this player sees it, and it costs nothing. */
@EventBusSubscriber(modid = MathMod.MOD_ID, value = Dist.CLIENT)
public final class GalleryRehearsal {
    /** Ticks in which the tip goes the whole way, those that the gallery stays, and those in which it fades out at the end. */
    private static final int GOES = 100;
    private static final int STAYS = 400;
    private static final int FADES = 30;
    /** Blocks between two places of the lines, and lines between two rings. */
    private static final double PIECE = 1.5D;
    private static final int RINGS = 6;
    private static final int SIDES = 12;
    private static final int ALPHA = 200;
    private static final int RING_ALPHA = 110;

    @Nullable
    private static Show show;

    /** @param cuts rings around the way, each with its middle and the way out from the axis */
    private record Show(ClientLevel level, BlockPos middle, List<Vec3[]> cuts, long start) {
    }

    /** Lines that no block hides. */
    private static final class Lines extends RenderStateShard {
        static final RenderType TYPE = RenderType.create("mathmod_gallery", DefaultVertexFormat.POSITION_COLOR_NORMAL, VertexFormat.Mode.LINES, 1 << 16, false, true,
                RenderType.CompositeState.builder().setShaderState(RENDERTYPE_LINES_SHADER).setLineState(DEFAULT_LINE).setLayeringState(VIEW_OFFSET_Z_LAYERING)
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setDepthTestState(NO_DEPTH_TEST).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false));

        private Lines() {
            super("mathmod_gallery", () -> { }, () -> { });
        }
    }

    private GalleryRehearsal() {
    }

    /** @param tell true to say how long it is, where nothing else says it */
    public static void start(BlockPos middle, Gallery gallery, boolean tell) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }
        List<Vec3[]> cuts = new ArrayList<>();
        for (double turned = 0.0D; turned <= gallery.turning(); turned += gallery.turn(turned, PIECE)) {
            double[] at = gallery.at(turned);
            double away = gallery.away(turned);
            cuts.add(new Vec3[]{new Vec3(at[0], Gallery.MIDDLE, at[1]), new Vec3(at[0] / away, 0.0D, at[1] / away)});
        }
        show = new Show(minecraft.level, middle, cuts, minecraft.level.getGameTime());
        if (tell) {
            minecraft.player.displayClientMessage(Component.translatable("great.mathmod.drill.rehearsal", Math.round(gallery.length())), true);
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
        double left = GOES + STAYS - ticks;
        if (minecraft.level != show.level() || left <= 0.0D || ticks < -1.0D) {
            show = null;
            return;
        }
        float strength = (float) Math.min(1.0D, left / FADES);
        int dug = (int) Math.clamp(ticks / GOES * show.cuts().size(), 1.0D, show.cuts().size());
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(show.middle().getX() + 0.5D - camera.x, show.middle().getY() + 0.5D - camera.y, show.middle().getZ() + 0.5D - camera.z);
        VertexConsumer lines = buffers.getBuffer(Lines.TYPE);
        for (int i = 1; i < dug; i++) {
            for (double side : new double[]{0.0D, 0.5D, 1.0D}) {
                ShellDrawing.line(pose, lines, on(show.cuts().get(i - 1), side), on(show.cuts().get(i), side), MathSemanticColors.TEAL, (int) (ALPHA * strength));
            }
            if (i % RINGS == 0) {
                ring(show.cuts().get(i), pose, lines, MathSemanticColors.IVORY, (int) (RING_ALPHA * strength));
            }
        }
        ring(show.cuts().get(dug - 1), pose, lines, MathSemanticColors.GOLD, (int) (0xFF * strength));
        // The state of the lines only leaves the depth test as it is, and here it is on.
        RenderSystem.disableDepthTest();
        buffers.endBatch(Lines.TYPE);
        RenderSystem.enableDepthTest();
        pose.popPose();
    }

    private static void ring(Vec3[] cut, PoseStack pose, VertexConsumer lines, int color, int alpha) {
        for (int i = 0; i < SIDES; i++) {
            ShellDrawing.line(pose, lines, on(cut, 2.0D * i / SIDES), on(cut, 2.0D * (i + 1) / SIDES), color, alpha);
        }
    }

    /** A place on a ring. @param half turns around the way: 0 is far from the axis, 0.5 the top and 1 near the axis */
    private static Vec3 on(Vec3[] cut, double half) {
        return cut[0].add(cut[1].scale(Math.cos(half * Math.PI) * Gallery.TIP)).add(0.0D, Math.sin(half * Math.PI) * Gallery.TIP, 0.0D);
    }
}
