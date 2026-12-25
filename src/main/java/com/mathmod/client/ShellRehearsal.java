package com.mathmod.client;

import com.mathmod.MathMod;
import com.mathmod.great.GreatShell;
import com.mathmod.presentation.MathSemanticColors;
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
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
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
    private static final int MERIDIANS = 24;
    private static final int PARALLELS = 12;
    /** Pieces between two lines of the net. */
    private static final int FINE = 3;
    private static final int SURFACE_ALPHA = 26;
    private static final int LINE_ALPHA = 150;
    /** Width of the chalk on the ground, in blocks, and how far it is above it. */
    private static final float CHALK = 0.25F;
    private static final float ABOVE = 0.06F;
    /** Looks for the ground under the shell, each one nearer to it. */
    private static final int LOOKS = 6;
    /** Blocks between two places of the line on the ground at which it breaks off. */
    private static final double CLIFF = 3.0D;

    @Nullable
    private static Show show;

    private record Show(ClientLevel level, BlockPos middle, GreatShell shell, long start) {
    }

    /** Like the quads of the debug screens, but what is behind them stays. */
    private static final class Surface extends RenderStateShard {
        static final RenderType TYPE = RenderType.create("mathmod_shell", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1 << 16, false, true,
                RenderType.CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE).createCompositeState(false));

        private Surface() {
            super("mathmod_shell", () -> { }, () -> { });
        }
    }

    private ShellRehearsal() {
    }

    public static void start(ClientLevel level, BlockPos middle, GreatShell shell) {
        show = new Show(level, middle, shell, level.getGameTime());
        if (Minecraft.getInstance().player != null) {
            Minecraft.getInstance().player.displayClientMessage(Component.translatable("great.mathmod.rehearsal", Math.round(shell.reach())), true);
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
            ground(show, moment.radius(), pose, buffers.getBuffer(Surface.TYPE), strength);
        }
        surface(show.shell(), moment, pose, buffers.getBuffer(Surface.TYPE), (int) (SURFACE_ALPHA * strength));
        buffers.endBatch(Surface.TYPE);
        net(show.shell(), moment, pose, buffers.getBuffer(RenderType.lines()), (int) (LINE_ALPHA * strength));
        buffers.endBatch(RenderType.lines());
        pose.popPose();
    }

    /** A place on the shell. The angles go from its lowest place up, and around the axis. */
    private static Vec3 on(GreatShell shell, double radius, double up, double around) {
        double away = Math.sin(up) * radius;
        return new Vec3(Math.cos(around) * away, shell.profile().height() - Math.cos(up) * radius, Math.sin(around) * away);
    }

    private static void surface(GreatShell shell, GreatShell.Moment moment, PoseStack pose, VertexConsumer buffer, int alpha) {
        double sweep = Mth.TWO_PI / shell.arms() * moment.turned();
        int around = Math.max(1, (int) Math.ceil(MERIDIANS * FINE / (double) shell.arms() * moment.turned()));
        int up = PARALLELS * FINE;
        for (double start : shell.starts()) {
            for (int i = 0; i < around; i++) {
                for (int j = 0; j < up; j++) {
                    double left = start + sweep * i / around;
                    double right = start + sweep * (i + 1) / around;
                    double low = Math.PI * j / up;
                    double high = Math.PI * (j + 1) / up;
                    vertex(pose, buffer, on(shell, moment.radius(), low, left), MathSemanticColors.TEAL, alpha);
                    vertex(pose, buffer, on(shell, moment.radius(), low, right), MathSemanticColors.TEAL, alpha);
                    vertex(pose, buffer, on(shell, moment.radius(), high, right), MathSemanticColors.TEAL, alpha);
                    vertex(pose, buffer, on(shell, moment.radius(), high, left), MathSemanticColors.TEAL, alpha);
                }
            }
        }
    }

    private static void net(GreatShell shell, GreatShell.Moment moment, PoseStack pose, VertexConsumer buffer, int alpha) {
        double sweep = Mth.TWO_PI / shell.arms() * moment.turned();
        double step = Mth.TWO_PI / MERIDIANS;
        int up = PARALLELS * FINE;
        for (double start : shell.starts()) {
            // The arm itself goes ahead of the net that it leaves.
            for (double turn = 0.0D; turn < sweep; turn += step) {
                meridian(shell, moment.radius(), start + turn, up, pose, buffer, MathSemanticColors.IVORY, alpha);
            }
            if (!moment.closed()) {
                meridian(shell, moment.radius(), start + sweep, up, pose, buffer, MathSemanticColors.GOLD, 0xFF);
            }
            int around = Math.max(1, (int) Math.ceil(sweep / step * FINE));
            for (int j = 1; j < PARALLELS; j++) {
                double height = Math.PI * j / PARALLELS;
                for (int i = 0; i < around; i++) {
                    line(pose, buffer, on(shell, moment.radius(), height, start + sweep * i / around), on(shell, moment.radius(), height, start + sweep * (i + 1) / around),
                            MathSemanticColors.IVORY, alpha);
                }
            }
        }
    }

    private static void meridian(GreatShell shell, double radius, double around, int up, PoseStack pose, VertexConsumer buffer, int color, int alpha) {
        for (int j = 0; j < up; j++) {
            line(pose, buffer, on(shell, radius, Math.PI * j / up, around), on(shell, radius, Math.PI * (j + 1) / up, around), color, alpha);
        }
    }

    /** Chalk where the shell cuts the ground. */
    private static void ground(Show show, double radius, PoseStack pose, VertexConsumer buffer, float strength) {
        int places = (int) Math.ceil(Mth.TWO_PI * radius);
        Vec3 first = null;
        Vec3 last = null;
        for (int i = 0; i <= places; i++) {
            double around = Mth.TWO_PI * i / places;
            Vec3 now = i == places ? first : ground(show, radius, around);
            first = i == 0 ? now : first;
            if (now != null && last != null && now.distanceTo(last) < CLIFF) {
                Vec3 aside = new Vec3(now.x, 0.0D, now.z).normalize().scale(CHALK / 2.0D);
                int alpha = (int) (0xFF * strength);
                vertex(pose, buffer, last.subtract(aside), MathSemanticColors.IVORY, alpha);
                vertex(pose, buffer, last.add(aside), MathSemanticColors.IVORY, alpha);
                vertex(pose, buffer, now.add(aside), MathSemanticColors.IVORY, alpha);
                vertex(pose, buffer, now.subtract(aside), MathSemanticColors.IVORY, alpha);
            }
            last = now;
        }
    }

    /** Null where the shell goes over or under all of the ground, or where that is not loaded. */
    @Nullable
    private static Vec3 ground(Show show, double radius, double around) {
        double away = radius;
        double height = 0.0D;
        for (int look = 0; look < LOOKS; look++) {
            int x = Mth.floor(show.middle().getX() + 0.5D + Math.cos(around) * away);
            int z = Mth.floor(show.middle().getZ() + 0.5D + Math.sin(around) * away);
            if (!show.level().hasChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z))) {
                return null;
            }
            height = show.level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - show.middle().getY() - 0.5D;
            away = show.shell().width(height, radius);
            if (away < 0.0D) {
                return null;
            }
        }
        return new Vec3(Math.cos(around) * away, height + ABOVE, Math.sin(around) * away);
    }

    private static void line(PoseStack pose, VertexConsumer buffer, Vec3 from, Vec3 to, int color, int alpha) {
        Vec3 way = to.subtract(from).normalize();
        for (Vec3 end : new Vec3[]{from, to}) {
            buffer.addVertex(pose.last(), (float) end.x, (float) end.y, (float) end.z).setColor(alpha << 24 | color)
                    .setNormal(pose.last(), (float) way.x, (float) way.y, (float) way.z);
        }
    }

    private static void vertex(PoseStack pose, VertexConsumer buffer, Vec3 at, int color, int alpha) {
        buffer.addVertex(pose.last(), (float) at.x, (float) at.y, (float) at.z).setColor(alpha << 24 | color);
    }
}
