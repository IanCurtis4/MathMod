package com.mathmod.figure;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.program.ChoirCast;
import com.mathmod.ritual.Carriage;
import com.mathmod.ritual.MovedPush;
import com.mathmod.ritual.Passage;
import com.mathmod.ritual.PieceAbove;
import com.mathmod.ritual.SlowPlace;
import com.mathmod.solid.Carrying;
import com.mathmod.solid.Doorway;
import com.mathmod.solid.Itself;
import com.mathmod.solid.Overhead;
import com.mathmod.solid.Rewriting;
import com.mathmod.solid.Shoal;
import com.mathmod.solid.SolidForm;
import com.mathmod.solid.WorldCube;
import com.mathmod.world.WorldWords;
import net.minecraft.network.chat.ComponentUtils;
import java.util.OptionalDouble;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** What a piece in the air says about the circle under it, in words. */
public final class OverheadWords {
    private static final String KEY = "solid.mathmod.";
    private static final int TICKS = 20;

    private OverheadWords() {
    }

    /** What is gone, and why the piece still stands. */
    public static Component wound(SolidForm form) {
        return Component.translatable(KEY + "wound", form.lost().size());
    }

    public static Component line(SolidForm form) {
        Itself.Found again = form.itself().orElse(null);
        if (again != null) {
            return again.said() == null ? Component.translatable(KEY + "itself.problem." + again.problem().name().toLowerCase(Locale.ROOT)) : itself(again.said());
        }
        Doorway.Found door = form.doorway().orElse(null);
        if (door != null) {
            return door.said() == null ? Component.translatable(Passage.KEY + "problem." + door.problem().name().toLowerCase(Locale.ROOT)) : Component.translatable(Passage.KEY + "ready");
        }
        Carrying.Found takes = form.carrying().orElse(null);
        if (takes != null) {
            return takes.said() == null ? Carriage.problem(takes.problem()) : Carriage.line(takes.said());
        }
        WorldCube.Found world = form.world().orElse(null);
        if (world != null) {
            return world.said() == null ? WorldWords.problem(world.problem()) : WorldWords.line(world.said());
        }
        Shoal.Found slows = form.shoal().orElse(null);
        if (slows != null) {
            return slows.said() == null ? SlowPlace.problem(slows.problem()) : SlowPlace.line(slows.said());
        }
        Rewriting.Found writes = form.rewriting().orElse(null);
        if (writes != null) {
            return writes.said() == null ? Component.translatable(KEY + "rewrite.problem." + writes.problem().name().toLowerCase(Locale.ROOT))
                    : Component.translatable(KEY + "rewrite", ComponentUtils.formatList(writes.said().swaps().stream().map(OverheadWords::swap).toList(), Component.literal("; ")));
        }
        if (!form.lost().isEmpty() && form.singing().isEmpty()) {
            return wound(form);
        }
        if (form.singing().isPresent()) {
            return Component.translatable(ChoirCast.KEY + "line", form.singing().get().voices().size());
        }
        Overhead.Found found = form.overhead();
        return found.said() != null ? said(found.said()) : Component.translatable(KEY + "problem." + found.problem().name().toLowerCase(Locale.ROOT));
    }

    private static Component said(Overhead over) {
        if (over.part() == Sign.PART_WHO) {
            return Component.translatable(KEY + "who." + (over.role() != Overhead.Role.NONE ? over.role().name().toLowerCase(Locale.ROOT) : over.ticks() == 0 ? "stays" : "turns"),
                    over.role() == Overhead.Role.FOLLOWS ? over.most() : over.few(0L, 1.0D).most(), over.ticks() / TICKS);
        }
        if (over.role() != Overhead.Role.NONE) {
            String part = over.part() == Sign.PART_WAY ? "way." : over.part() == Sign.PART_REACH ? "reach." : "strength.";
            return Component.translatable(KEY + part + over.role().name().toLowerCase(Locale.ROOT), over.most(), over.ticks() / TICKS);
        }
        int seconds = over.ticks() / TICKS;
        long there = Math.round(100.0D * over.share(over.ticks() / 2L));
        if (over.part() == Sign.PART_WAY) {
            String how = over.ticks() == 0 ? "stays" : over.motion() == null ? "whole" : over.motion().sign() == Sign.WAVE ? "wave" : over.motion().sign() == Sign.STEP ? "step" : "turn";
            // Half of a round of a wave is where it turns back.
            long eighths = Math.round(8.0D * over.turn(over.ticks() == 0 || how.equals("turn") ? over.ticks() : over.ticks() / 2L));
            return Component.translatable(KEY + "way." + how, eighths, seconds);
        }
        String how = over.ticks() == 0 ? "stays" : over.motion() != null && over.motion().sign() == Sign.STEP ? "step" : "wave";
        return Component.translatable(KEY + (over.part() == Sign.PART_REACH ? "reach." : "strength.") + how, there, seconds);
    }

    private static Component itself(Itself said) {
        int cut = said.parts().getFirst().cut();
        boolean alike = said.parts().stream().allMatch(part -> part.cut() == cut);
        Component parts = alike ? Component.translatable(KEY + "itself", said.parts().size(), cut) : Component.translatable(KEY + "itself.mixed", said.parts().size());
        return Component.empty().append(parts).append(" ").append(said.most() == Itself.TO_THE_BLOCK ? Component.translatable(KEY + "itself.to_the_block") : Component.translatable(KEY + "itself.most", said.most()));
    }

    private static Component swap(Rewriting.Swap swap) {
        Mark answer = swap.answer();
        return Component.translatable(KEY + "rewrite.pair", Component.translatable(swap.part().translationKey()), answer.sign() == Sign.AMOUNT ? Component.literal(Integer.toString(answer.dots()))
                : answer.sign() == Sign.STEP ? Component.translatable(KEY + "rewrite.north") : Component.translatable(answer.sign().translationKey()));
    }

    /** A Ward, with what a piece over it makes of it. */
    public static List<Component> ward(ServerLevel level, RuneAnchorBlockEntity anchor) {
        List<Component> lines = new ArrayList<>(anchor.ward().describe(level, anchor));
        lines.addAll(describe(level, anchor));
        return lines;
    }

    /** For a circle that says something. */
    public static List<Component> describe(ServerLevel level, RuneAnchorBlockEntity anchor) {
        List<Component> lines = new ArrayList<>();
        if (anchor.solid().isEmpty()) {
            return lines;
        }
        lines.add(line(anchor.solid().get()));
        if (anchor.itself().isPresent() && anchor.circle().found() && !anchor.ritual().lit() && anchor.altar(level).isEmpty()) {
            lines.add(Component.translatable(KEY + "itself.altar"));
        }
        Overhead over = anchor.overhead().orElse(null);
        if (over != null && over.role() != Overhead.Role.NONE) {
            OptionalDouble heard = anchor.sense().heard(level, anchor.getBlockPos(), over);
            lines.add(heard.isEmpty() ? Component.translatable(KEY + "heard_nothing") : over.part() == Sign.PART_WAY || over.part() == Sign.PART_WHO || over.role() == Overhead.Role.TIME
                    ? Component.translatable(KEY + "heard", anchor.sense().value().orElse(0))
                    : Component.translatable(KEY + "heard_share", anchor.sense().value().orElse(0), Math.round(100.0D * over.share(level.getGameTime(), heard.getAsDouble()))));
            PieceAbove.tooFar(level, anchor, over).ifPresent(lines::add);
        }
        if (anchor.great().isPresent() && over != null) {
            lines.add(Component.translatable(KEY + (over.part() == Sign.PART_WAY ? "ward_no_way" : over.part() == Sign.PART_WHO ? "ward_no_who" : "ward")));
            return lines;
        }
        if (over != null && over.part() == Sign.PART_REACH && anchor.circle().found() && anchor.circle().until() == 0.0D) {
            lines.add(Component.translatable(KEY + "no_circle"));
        }
        if (over == null || !over.moves() || !anchor.circle().found()) {
            return lines;
        }
        if (anchor.isMovedPush(level)) {
            lines.addAll(anchor.moved().describe());
        } else if (!anchor.ritual().lit() && anchor.altar(level).isEmpty()) {
            lines.add(Component.translatable(KEY + "once"));
            return lines;
        }
        if (over.role() != Overhead.Role.NONE) {
            return lines;
        }
        anchor.written(level).map(written -> MovedPush.mean(written, over)).filter(mean -> mean < 100)
                .ifPresent(mean -> lines.add(Component.translatable(KEY + "mean", mean)));
        return lines;
    }
}
