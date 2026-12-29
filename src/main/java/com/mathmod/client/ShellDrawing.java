package com.mathmod.client;

import com.mathmod.great.GreatShell;
import com.mathmod.great.Outline;
import com.mathmod.presentation.MathSemanticColors;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Draws the shell of a great figure around the middle of its Anchor. */
final class ShellDrawing {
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
    /** Looks for the ground in one turn of a motion, and the farthest that two of them can be from each other. */
    private static final int GROUND_LOOKS = 128;
    private static final double LONG_CLIFF = 8.0D;

    static final RenderType SURFACE = Surface.TYPE;

    /** Like the quads of the debug screens, but what is behind them stays. */
    private static final class Surface extends RenderStateShard {
        static final RenderType TYPE = RenderType.create("mathmod_shell", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1 << 16, false, true,
                RenderType.CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE).createCompositeState(false));

        private Surface() {
            super("mathmod_shell", () -> { }, () -> { });
        }
    }

    private ShellDrawing() {
    }

    /** The shell as it is at a moment, with its net. */
    static void shell(GreatShell shell, GreatShell.Moment moment, PoseStack pose, MultiBufferSource.BufferSource buffers, float strength) {
        surface(shell, moment, pose, buffers.getBuffer(SURFACE), (int) (SURFACE_ALPHA * strength));
        buffers.endBatch(SURFACE);
        net(shell, moment, pose, buffers.getBuffer(RenderType.lines()), (int) (LINE_ALPHA * strength));
        buffers.endBatch(RenderType.lines());
    }

    /** A place on the shell. The angles go from its lowest place up, and around the axis from the start of its arm. */
    private static Vec3 on(GreatShell shell, double radius, double up, double start, double turned) {
        double around = start + turned;
        if (shell.outline().isPresent()) {
            double[] place = shell.along(up / Math.PI, turned / Mth.TWO_PI, radius);
            return new Vec3(Math.cos(around) * place[0], place[1], Math.sin(around) * place[0]);
        }
        double away = Math.sin(up) * radius;
        return new Vec3(Math.cos(around) * away, shell.profile().height() - Math.cos(up) * radius, Math.sin(around) * away);
    }

    /** Pieces from the lowest place to the highest one, so that each corner of an outline has one. */
    private static int pieces(GreatShell shell) {
        int sides = shell.outline().map(Outline::sides).orElse(1);
        return sides * Math.ceilDiv(moves(shell) ? PARALLELS : PARALLELS * FINE, sides);
    }

    private static boolean moves(GreatShell shell) {
        return shell.profile().swept().isPresent();
    }

    /** Lines of the net in a turn. After many turns there are fewer, so that they stay cheap to draw. */
    private static int meridians(GreatShell shell) {
        return moves(shell) ? MERIDIANS / 2 : MERIDIANS;
    }

    private static void surface(GreatShell shell, GreatShell.Moment moment, PoseStack pose, VertexConsumer buffer, int alpha) {
        double sweep = Mth.TWO_PI * shell.turns() * moment.turned();
        int around = Math.max(1, (int) Math.ceil(meridians(shell) * FINE * shell.turns() * moment.turned()));
        int up = pieces(shell);
        for (double start : shell.starts()) {
            for (int i = 0; i < around; i++) {
                for (int j = 0; j < up; j++) {
                    double left = sweep * i / around;
                    double right = sweep * (i + 1) / around;
                    double low = Math.PI * j / up;
                    double high = Math.PI * (j + 1) / up;
                    vertex(pose, buffer, on(shell, moment.radius(), low, start, left), MathSemanticColors.TEAL, alpha);
                    vertex(pose, buffer, on(shell, moment.radius(), low, start, right), MathSemanticColors.TEAL, alpha);
                    vertex(pose, buffer, on(shell, moment.radius(), high, start, right), MathSemanticColors.TEAL, alpha);
                    vertex(pose, buffer, on(shell, moment.radius(), high, start, left), MathSemanticColors.TEAL, alpha);
                }
            }
        }
    }

    private static void net(GreatShell shell, GreatShell.Moment moment, PoseStack pose, VertexConsumer buffer, int alpha) {
        double sweep = Mth.TWO_PI * shell.turns() * moment.turned();
        double step = Mth.TWO_PI / meridians(shell);
        int up = pieces(shell);
        for (double start : shell.starts()) {
            // The arm itself goes ahead of the net that it leaves.
            for (double turn = 0.0D; turn < sweep; turn += step) {
                meridian(shell, moment.radius(), start, turn, up, pose, buffer, MathSemanticColors.IVORY, alpha);
            }
            if (!moment.closed()) {
                meridian(shell, moment.radius(), start, sweep, up, pose, buffer, MathSemanticColors.GOLD, 0xFF);
            }
            int around = Math.max(1, (int) Math.ceil(sweep / step * FINE));
            if (shell.solid()) {
                slices(shell, start, sweep, around, pose, buffer, alpha);
            }
            for (int j = 1; j < PARALLELS && !shell.solid(); j++) {
                double height = Math.PI * j / PARALLELS;
                for (int i = 0; i < around; i++) {
                    line(pose, buffer, on(shell, moment.radius(), height, start, sweep * i / around), on(shell, moment.radius(), height, start, sweep * (i + 1) / around),
                            MathSemanticColors.IVORY, alpha);
                }
            }
        }
    }

    /** The layers of a solid, one block thick each. */
    private static void slices(GreatShell shell, double start, double sweep, int around, PoseStack pose, VertexConsumer buffer, int alpha) {
        for (int slice = 0; slice <= shell.profile().slices(); slice++) {
            double up = 1.0D + slice;
            double from = shell.profile().width(up);
            for (int i = 0; i < around && from > 0.0D; i++) {
                double left = start + sweep * i / around;
                double right = start + sweep * (i + 1) / around;
                line(pose, buffer, new Vec3(Math.cos(left) * from, up, Math.sin(left) * from), new Vec3(Math.cos(right) * from, up, Math.sin(right) * from), MathSemanticColors.TEAL, alpha);
            }
        }
    }

    private static void meridian(GreatShell shell, double radius, double start, double turned, int up, PoseStack pose, VertexConsumer buffer, int color, int alpha) {
        for (int j = 0; j < up; j++) {
            line(pose, buffer, on(shell, radius, Math.PI * j / up, start, turned), on(shell, radius, Math.PI * (j + 1) / up, start, turned), color, alpha);
        }
    }

    /** Where the shell cuts the ground, one place for each block of the way around, from the middle of the Anchor. */
    static List<Vec3> ground(ClientLevel level, BlockPos middle, GreatShell shell, double radius) {
        if (moves(shell)) {
            return cuts(level, middle, shell, radius);
        }
        int places = (int) Math.ceil(Mth.TWO_PI * radius);
        List<Vec3> line = new ArrayList<>();
        for (int i = 0; i < places; i++) {
            line.add(ground(level, middle, shell, radius, Mth.TWO_PI * i / places));
        }
        line.add(line.getFirst());
        return line;
    }

    /** The same for what a motion leaves behind. It may cut the ground in many places, so each piece of the line ends with a null. */
    private static List<Vec3> cuts(ClientLevel level, BlockPos middle, GreatShell shell, double radius) {
        List<Vec3> line = new ArrayList<>();
        int around = (int) Math.ceil(shell.turns() * GROUND_LOOKS);
        int up = pieces(shell) * FINE;
        for (double start : shell.starts()) {
            List<Vec3> last = List.of();
            for (int i = 0; i <= around; i++) {
                double turned = Mth.TWO_PI * shell.turns() * i / around;
                List<Vec3> now = new ArrayList<>();
                Vec3 before = null;
                double over = 0.0D;
                for (int j = 0; j <= up; j++) {
                    Vec3 place = on(shell, radius, Math.PI * j / up, start, turned);
                    int x = Mth.floor(middle.getX() + 0.5D + place.x);
                    int z = Mth.floor(middle.getZ() + 0.5D + place.z);
                    if (!level.hasChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z))) {
                        before = null;
                        continue;
                    }
                    double above = place.y - (level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - middle.getY() - 0.5D);
                    if (before != null && above > 0.0D != over > 0.0D) {
                        Vec3 cut = before.lerp(place, over / (over - above));
                        now.add(cut.add(0.0D, ABOVE, 0.0D));
                    }
                    before = place;
                    over = above;
                }
                for (Vec3 cut : now) {
                    last.stream().min(Comparator.comparingDouble(cut::distanceToSqr)).ifPresent(from -> {
                        line.add(from);
                        line.add(cut);
                        line.add(null);
                    });
                }
                last = now;
            }
        }
        return line;
    }

    /** Chalk on those places. @param places null where there is none */
    static void line(List<Vec3> places, PoseStack pose, VertexConsumer buffer, float strength) {
        int alpha = (int) (0xFF * strength);
        Vec3 last = null;
        for (Vec3 now : places) {
            if (now != null && last != null && now.distanceTo(last) < (places.contains(null) ? LONG_CLIFF : CLIFF)) {
                Vec3 aside = new Vec3(now.x, 0.0D, now.z).normalize().scale(CHALK / 2.0D);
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
    private static Vec3 ground(ClientLevel level, BlockPos middle, GreatShell shell, double radius, double around) {
        double away = radius;
        double height = 0.0D;
        for (int look = 0; look < LOOKS; look++) {
            int x = Mth.floor(middle.getX() + 0.5D + Math.cos(around) * away);
            int z = Mth.floor(middle.getZ() + 0.5D + Math.sin(around) * away);
            if (!level.hasChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z))) {
                return null;
            }
            height = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - middle.getY() - 0.5D;
            away = shell.width(height, radius);
            if (away < 0.0D) {
                return null;
            }
        }
        return new Vec3(Math.cos(around) * away, height + ABOVE, Math.sin(around) * away);
    }

    static void line(PoseStack pose, VertexConsumer buffer, Vec3 from, Vec3 to, int color, int alpha) {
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
