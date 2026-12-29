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

    /** The hourly price is that of a Ward, so where a Cipher stands these words leave it out. */
    private static String plain(String key, boolean cipher) {
        return KEY + key + (cipher ? ".cipher" : "");
    }

    /** How an outline moves, and the shell that comes of it. */
    public static Component motion(String key, GreatProfile profile, GreatFigure figure, boolean cipher) {
        Motion motion = profile.motion();
        if (!profile.passes()) {
            return Component.translatable("item.mathmod.instrument.great_passes_axis");
        }
        if (!motion.moves()) {
            return Component.translatable(KEY + "motion.none");
        }
        GreatShell shell = GreatShell.of(profile, figure);
        return Component.translatable(plain(key, cipher), motion.turns(), motion.up(), motion.away(), motion.twist(), Math.round(shell.widest()), ChamberWords.hourly(shell.perHour(RemainderSettings.current().wardRadius())));
    }

    /** @param key what is said about it: aimed at, a guide, or how much of it stands */
    public static Component shell(String key, GreatProfile profile, GreatFigure figure, int missing, boolean cipher) {
        if (!profile.closes()) {
            return unclosed(profile);
        }
        GreatShell shell = GreatShell.of(profile, figure);
        return Component.translatable(plain(key, cipher), ChamberWords.shape(profile), Math.round(shell.widest()),
                ChamberWords.hourly(shell.perHour(RemainderSettings.current().wardRadius())), missing);
    }
}
