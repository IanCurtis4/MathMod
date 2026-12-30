package com.mathmod.ritual;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.CircleReading;
import com.mathmod.path.PathKind;
import com.mathmod.path.PathLine.Step;
import com.mathmod.path.PathSigns;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** What an Anchor and a line of chalk say about a path. */
public final class PathWords {
    private static final String KEY = PathBook.KEY;

    private PathWords() {
    }

    /** A number with one place, as the language writes it, and none for a whole one. */
    public static Object number(double value) {
        long tenths = Math.round(value * 10.0D);
        return tenths % 10 == 0 ? Long.toString(tenths / 10) : Component.translatable("mathmod.number.decimal", Long.toString(tenths / 10), Long.toString(tenths % 10));
    }

    static String place(BlockPos pos) {
        return pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
    }

    /** Why the line that goes out of this circle does nothing. */
    public static Optional<Component> problem(ServerLevel level, RuneAnchorBlockEntity anchor) {
        PathSigns signs = anchor.path().orElse(null);
        if (signs != null && !signs.hasWay() && signs.problem().isEmpty() && anchor.circle().trouble() != null && anchor.circle().trouble().problem() == CircleReading.Problem.NO_CHORD) {
            return Optional.of(Component.translatable(KEY + "problem.no_way"));
        }
        if (signs == null || !anchor.circle().found() && !anchor.network().found() || anchor.pathKind(level).isPresent()) {
            return Optional.empty();
        }
        return Optional.of(Component.translatable(KEY + signs.problem().map(problem -> "problem." + problem.name().toLowerCase(Locale.ROOT))
                .orElse(anchor.network().found() ? "problem.network" : KeptCircle.of(anchor.circle()).isPresent() ? "problem.needs_altar"
                        : anchor.altar(level).isPresent() ? "problem.altar" : "problem.only_pushes")));
    }

    public static List<Component> describe(ServerLevel level, RuneAnchorBlockEntity anchor) {
        List<Component> lines = new ArrayList<>();
        problem(level, anchor).ifPresent(lines::add);
        PathKind kind = anchor.pathKind(level).orElse(null);
        if (kind == null) {
            return lines;
        }
        PathBook book = PathBook.of(level);
        book.follow(level, anchor);
        PathRun run = book.run(anchor.getBlockPos()).orElseThrow();
        if (run.isChanged()) {
            run.find(level);
        }
        int blocks = run.stretches().stream().filter(stretch -> stretch.line() != null).mapToInt(stretch -> stretch.line().steps().size() - 1).sum();
        String way = run.signs().refined() == null ? "_each" : "_line";
        lines.add(Component.translatable(KEY + (kind == PathKind.PLACE ? "here" : "says") + way, number(run.reach(level))));
        lines.add(Component.translatable(KEY + "size", run.stretches().size(), blocks));
        run.signs().gates().forEach((cell, sign) -> lines.add(Component.translatable(KEY + "gate", Component.translatable(sign.translationKey()), place(anchor.getBlockPos().offset(cell.x(), 0, cell.z())))));
        if (kind == PathKind.PLACE) {
            return lines;
        }
        if (run.asksNames()) {
            lines.add(Component.translatable(KEY + "names"));
        }
        double circles = run.stretches().stream().mapToDouble(run::circles).sum();
        lines.add(Component.translatable(KEY + "price", number(circles), number(run.seconds())));
        run.fork().ifPresent(at -> lines.add(Component.translatable(KEY + "fork", place(at))));
        if (run.isFull()) {
            lines.add(Component.translatable(KEY + "full", Ranges.PATH_NODES.count()));
        }
        long poor = run.stretches().stream().filter(PathRun.Stretch::unpaid).count();
        lines.add(!run.lit() ? Component.translatable(KEY + (kind == PathKind.STATE ? "ready_altar" : "ready"))
                : poor > 0 ? Component.translatable(KEY + "unpaid", poor)
                : Component.translatable(KEY + (run.free() ? "runs_free" : "runs"), run.stretches().stream().filter(PathRun.Stretch::awake).count()));
        return lines;
    }

    /** What arrives at a block of line, of the path that brings the most. */
    public static Optional<Component> arrives(ServerLevel level, BlockPos pos) {
        Component said = null;
        double most = 0.0D;
        for (PathRun run : PathBook.of(level).runs()) {
            if (run.isChanged()) {
                run.find(level);
            }
            for (PathRun.Stretch stretch : run.stretches()) {
                if (stretch.line() == null) {
                    continue;
                }
                for (Step step : stretch.line().steps()) {
                    double dots = run.dots() * step.share();
                    if (dots > most && step.length() > 0 && PathFloor.pos(step.at()).equals(pos)) {
                        most = dots;
                        BlockPos from = PathFloor.pos(stretch.from());
                        said = run.kind() == PathKind.PLACE ? Component.translatable(KEY + "here", from.getX(), from.getY(), from.getZ())
                                : Component.translatable(KEY + (from.equals(run.anchor()) ? "arrives" : "arrives_node") + (run.lit() ? "" : "_out"), number(dots), number(run.dots()), step.length(), from.getX(), from.getY(), from.getZ());
                    }
                }
            }
        }
        return Optional.ofNullable(said);
    }
}
