package com.mathmod.figure;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.Sign;
import com.mathmod.ritual.MovedPush;
import com.mathmod.solid.Overhead;
import com.mathmod.solid.SolidForm;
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

    public static Component line(SolidForm form) {
        Overhead.Found found = form.overhead();
        return found.said() != null ? said(found.said()) : Component.translatable(KEY + "problem." + found.problem().name().toLowerCase(Locale.ROOT));
    }

    private static Component said(Overhead over) {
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

    /** For a circle that says something. */
    public static List<Component> describe(ServerLevel level, RuneAnchorBlockEntity anchor) {
        List<Component> lines = new ArrayList<>();
        if (anchor.solid().isEmpty()) {
            return lines;
        }
        lines.add(line(anchor.solid().get()));
        Overhead over = anchor.overhead().orElse(null);
        if (over == null || over.ticks() == 0 || !anchor.circle().found()) {
            return lines;
        }
        if (anchor.isMovedPush(level)) {
            lines.addAll(anchor.moved().describe());
        } else if (!anchor.ritual().lit() && anchor.altar(level).isEmpty()) {
            lines.add(Component.translatable(KEY + "once"));
            return lines;
        }
        anchor.written(level).map(written -> MovedPush.mean(written, over)).filter(mean -> mean < 100)
                .ifPresent(mean -> lines.add(Component.translatable(KEY + "mean", mean)));
        return lines;
    }
}
