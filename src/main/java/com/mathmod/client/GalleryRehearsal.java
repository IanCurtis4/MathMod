package com.mathmod.client;

import com.mathmod.MathMod;
import com.mathmod.great.Descent;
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

/** Shows a player the way of a drill, also through the rock: a gallery, or the first sheet of a descent. Only this player sees it, and it costs nothing. */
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
    /** Pieces of a sheet around the axis, every how many of them a line goes outward, and rings between its two edges. */
    private static final int SPOKES = 120;
    private static final int SPOKE_EVERY = 5;
    private static final int RIMS = 4;
    private static final int ALPHA = 200;
    private static final int RING_ALPHA = 110;

    @Nullable
    private static Show show;

    /** @param alpha before it fades out */
    private record Line(Vec3 from, Vec3 to, int color, int alpha) {
    }

    /** What appears together. @param head seen only while it is the last piece */
    private record Piece(List<Line> lines, List<Line> head) {
    }

    private record Show(ClientLevel level, BlockPos middle, List<Piece> pieces, long start) {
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
        List<Piece> pieces = new ArrayList<>();
        Vec3[] before = null;
        for (double turned = 0.0D; turned <= gallery.turning(); turned += gallery.turn(turned, PIECE)) {
            double[] at = gallery.at(turned);
            double away = gallery.away(turned);
            Vec3[] cut = {new Vec3(at[0], Gallery.MIDDLE, at[1]), new Vec3(at[0] / away, 0.0D, at[1] / away)};
            List<Line> lines = new ArrayList<>();
            if (before != null) {
                for (double side : new double[]{0.0D, 0.5D, 1.0D}) {
                    lines.add(new Line(on(before, side), on(cut, side), MathSemanticColors.TEAL, ALPHA));
                }
                if (pieces.size() % RINGS == 0) {
                    lines.addAll(ring(cut, MathSemanticColors.IVORY, RING_ALPHA));
                }
            }
            pieces.add(new Piece(lines, ring(cut, MathSemanticColors.GOLD, 0xFF)));
            before = cut;
        }
        show = new Show(minecraft.level, middle, pieces, minecraft.level.getGameTime());
        if (tell) {
            minecraft.player.displayClientMessage(Component.translatable("great.mathmod.drill.rehearsal", Math.round(gallery.length())), true);
        }
    }

    /** The first sheet: a line from the axis outward that turns once and goes down by the height of a sheet. */
    public static void start(BlockPos middle, Descent descent, boolean tell) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }
        List<Piece> pieces = new ArrayList<>();
        for (int i = 0; i <= SPOKES; i++) {
            List<Line> lines = new ArrayList<>();
            Vec3 near = spoke(descent.start(), i);
            Vec3 far = spoke(descent.reach(), i);
            if (i > 0) {
                for (int rim = 0; rim <= RIMS; rim++) {
                    double away = descent.start() + (descent.reach() - descent.start()) * rim / RIMS;
                    lines.add(new Line(spoke(away, i - 1), spoke(away, i), MathSemanticColors.TEAL, rim % RIMS == 0 ? ALPHA : RING_ALPHA));
                }
            }
            if (i % SPOKE_EVERY == 0) {
                lines.add(new Line(near, far, MathSemanticColors.IVORY, RING_ALPHA));
            }
            pieces.add(new Piece(lines, List.of(new Line(near, far, MathSemanticColors.GOLD, 0xFF))));
        }
        show = new Show(minecraft.level, middle, pieces, minecraft.level.getGameTime());
        if (tell) {
            minecraft.player.displayClientMessage(Component.translatable("great.mathmod.descent.rehearsal"), true);
        }
    }

    private static Vec3 spoke(double away, int spoke) {
        double angle = Math.PI * 2.0D * spoke / SPOKES;
        return new Vec3(Math.cos(angle) * away, -Descent.depth((double) spoke / SPOKES), Math.sin(angle) * away);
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
        int dug = (int) Math.clamp(ticks / GOES * show.pieces().size(), 1.0D, show.pieces().size());
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(show.middle().getX() + 0.5D - camera.x, show.middle().getY() + 0.5D - camera.y, show.middle().getZ() + 0.5D - camera.z);
        VertexConsumer lines = buffers.getBuffer(Lines.TYPE);
        show.pieces().subList(0, dug).forEach(piece -> piece.lines().forEach(line -> draw(pose, lines, line, strength)));
        show.pieces().get(dug - 1).head().forEach(line -> draw(pose, lines, line, strength));
        // The state of the lines only leaves the depth test as it is, and here it is on.
        RenderSystem.disableDepthTest();
        buffers.endBatch(Lines.TYPE);
        RenderSystem.enableDepthTest();
        pose.popPose();
    }

    private static void draw(PoseStack pose, VertexConsumer lines, Line line, float strength) {
        ShellDrawing.line(pose, lines, line.from(), line.to(), line.color(), (int) (line.alpha() * strength));
    }

    private static List<Line> ring(Vec3[] cut, int color, int alpha) {
        List<Line> ring = new ArrayList<>();
        for (int i = 0; i < SIDES; i++) {
            ring.add(new Line(on(cut, 2.0D * i / SIDES), on(cut, 2.0D * (i + 1) / SIDES), color, alpha));
        }
        return ring;
    }

    /** A place on a ring. @param half turns around the way: 0 is far from the axis, 0.5 the top and 1 near the axis */
    private static Vec3 on(Vec3[] cut, double half) {
        return cut[0].add(cut[1].scale(Math.cos(half * Math.PI) * Gallery.TIP)).add(0.0D, Math.sin(half * Math.PI) * Gallery.TIP, 0.0D);
    }
}
