package com.mathmod.client;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.great.GreatShell;
import com.mathmod.great.WardView;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Shows everybody the Wards that are lit: the shell while it forms, and then only a line of chalk where it cuts the ground. */
@EventBusSubscriber(modid = MathMod.MOD_ID, value = Dist.CLIENT)
public final class WardShells {
    /** Ticks in which the whole shell fades, once it has its size. */
    private static final int FADES = 40;
    /** Ticks between two looks at the ground. */
    private static final int LOOK_TICKS = 20;
    private static final float DIM = 0.25F;
    private static final double BLINK_TICKS = 6.0D;

    private static final Map<RuneAnchorBlockEntity, Ground> GROUNDS = new WeakHashMap<>();

    private record Ground(GreatShell shell, long seen, List<Vec3> line) {
    }

    /** A shell on its way to another size, as the server counts it. */
    private record Sized(GreatShell shell, long time) {
    }

    private static final Map<RuneAnchorBlockEntity, Sized> SIZES = new WeakHashMap<>();

    private WardShells() {
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        for (RuneAnchorBlockEntity anchor : RuneAnchorBlockEntity.shownWards()) {
            if (minecraft.level != null && anchor.getLevel() == minecraft.level) {
                anchor.wardView().ifPresent(view -> show(minecraft, event, anchor, view));
            }
        }
    }

    private static void show(Minecraft minecraft, RenderLevelStageEvent event, RuneAnchorBlockEntity anchor, WardView view) {
        BlockPos middle = anchor.getBlockPos();
        long now = minecraft.level.getGameTime();
        double ticks = now - view.start() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        GreatShell shell = sized(anchor, view.shell(), now);
        GreatShell.Moment moment = shell.at(ticks);
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(middle.getX() + 0.5D - camera.x, middle.getY() + 0.5D - camera.y, middle.getZ() + 0.5D - camera.z);
        if (moment.closed()) {
            ShellDrawing.line(ticks < shell.forming() ? ShellDrawing.ground(minecraft.level, middle, shell, moment.radius()) : ground(minecraft, anchor, shell, now),
                    pose, buffers.getBuffer(ShellDrawing.SURFACE), strength(view.state(), ticks));
            buffers.endBatch(ShellDrawing.SURFACE);
        }
        double left = shell.forming() + FADES - ticks;
        if (left > 0.0D) {
            ShellDrawing.shell(shell, moment, pose, buffers, (float) Math.min(1.0D, left / FADES));
        }
        pose.popPose();
    }

    private static GreatShell sized(RuneAnchorBlockEntity anchor, GreatShell to, long now) {
        Sized known = SIZES.get(anchor);
        if (known != null && known.time() == now && known.shell().equals(to)) {
            return to;
        }
        GreatShell shell = known == null || !known.shell().profile().equals(to.profile()) || now < known.time() ? to
                : new GreatShell(to.profile(), GreatShell.toward(known.shell().reach(), to.reach(), now - known.time()));
        SIZES.put(anchor, new Sized(shell, now));
        return shell;
    }

    private static List<Vec3> ground(Minecraft minecraft, RuneAnchorBlockEntity anchor, GreatShell shell, long now) {
        Ground known = GROUNDS.get(anchor);
        if (known == null || !known.shell().equals(shell) || Math.abs(now - known.seen()) >= LOOK_TICKS) {
            known = new Ground(shell, now, ShellDrawing.ground(minecraft.level, anchor.getBlockPos(), shell, shell.reach()));
            GROUNDS.put(anchor, known);
        }
        return known.line();
    }

    private static float strength(WardView.State state, double ticks) {
        return switch (state) {
            case FORMING, WORKS -> 1.0F;
            case RESTS -> 0.5F;
            case UNPAID -> DIM;
            case BROKEN -> (float) (0.6D + 0.4D * Math.sin(ticks / BLINK_TICKS));
        };
    }
}
