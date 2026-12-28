package com.mathmod.great;

import com.mathmod.block.RemainderSettings;
import net.minecraft.network.chat.Component;

/** Says how large a free outline is, and the shell that it makes. */
public final class OutlineWords {
    private static final String KEY = GreatWords.KEY + "outline.";

    private OutlineWords() {
    }

    /** Why an outline makes no solid: it still has to go on, or it crosses itself. */
    public static Component unclosed(GreatProfile profile) {
        return Component.translatable(KEY + (profile.outline().filter(Outline::open).isPresent() ? "open" : "crossed"));
    }

    /** @param key what is said about it: aimed at, a guide, or how much of it stands */
    public static Component shell(String key, GreatProfile profile, GreatFigure figure, int missing) {
        if (!profile.closes()) {
            return unclosed(profile);
        }
        GreatShell shell = GreatShell.of(profile, figure);
        return Component.translatable(KEY + key, ChamberWords.shape(profile), Math.round(shell.widest()),
                ChamberWords.hourly(shell.perHour(RemainderSettings.current().wardRadius())), missing);
    }
}
