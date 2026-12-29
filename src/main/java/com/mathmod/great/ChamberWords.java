package com.mathmod.great;

import com.mathmod.block.RemainderSettings;
import com.mathmod.program.ProgramMessageComponents;
import net.minecraft.network.chat.Component;

/** Says what a Chamber keeps and costs. */
public final class ChamberWords {
    public static final String KEY = GreatWords.KEY + "chamber.";
    public static final String TITLE = GreatWords.KEY + "chamber";

    private ChamberWords() {
    }

    /** What the solid of an outline would be worth, and how many blocks it still lacks. */
    public static Component size(String key, GreatProfile profile, int missing) {
        if (!profile.closes()) {
            return OutlineWords.unclosed(profile);
        }
        ChamberSize size = RemainderSettings.current().chamber(profile);
        return Component.translatable(KEY + key, shape(profile), number(size.items()), size.kinds(), hourly(size.perHour()), missing);
    }

    public static Component shape(GreatProfile profile) {
        if (profile.free() != null) {
            if (profile.free().loop()) {
                return Component.translatable(KEY + "ring", profile.radius(), profile.slices());
            }
            boolean pointed = profile.free().corners().getLast().across() == 0 && profile.free().corners().size() == 3 && profile.free().corners().get(1).up() == profile.free().corners().getFirst().up() && profile.free().corners().stream().allMatch(corner -> corner.bend() == 0);
            return Component.translatable(KEY + (pointed ? "pointed" : "solid"), profile.radius(), profile.slices());
        }
        return profile.round() ? Component.translatable(KEY + "sphere", profile.radius())
                : Component.translatable(KEY + (profile.tall() > profile.radius() ? "column" : "disc"), profile.radius(), profile.tall());
    }

    public static Component hourly(double perHour) {
        return ProgramMessageComponents.number(Math.round(perHour * 10.0D) / 10.0D);
    }

    /** Whole up to ten thousand, and then in thousands or millions. */
    public static Component number(long items) {
        if (items < 10_000L) {
            return ProgramMessageComponents.number(items);
        }
        boolean millions = items >= 1_000_000L;
        double shown = items / (millions ? 1_000_000.0D : 1_000.0D);
        return Component.translatable(KEY + (millions ? "millions" : "thousands"), ProgramMessageComponents.number(millions ? Math.floor(shown * 10.0D) / 10.0D : Math.floor(shown)));
    }
}
