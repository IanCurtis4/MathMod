package com.mathmod.alloy;

import com.mathmod.drawing.AlloyDisc;
import com.mathmod.drawing.Mark;
import com.mathmod.errand.NetworkWords;
import com.mathmod.figure.AnchorFigure;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.tables.Ranges;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Says what a material is like, and what a mixture would be. */
public final class AlloyWords {
    public static final String KEY = "alloy.mathmod.";
    public static final String TITLE = KEY + "title";

    private AlloyWords() {
    }

    public static List<Component> describe(AlloyDisc disc) {
        Sheets.Found found = Sheets.mix(disc);
        if (found.wrong() != null) {
            return List.of(Component.translatable(KEY + (found.wrong().group() ? "wide" : "no_sheet"), NetworkWords.matter(found.wrong()), AnchorFigure.place(found.wrong().spot())));
        }
        if (found.mixture().isEmpty()) {
            return List.of(Component.translatable(KEY + "one_kind"));
        }
        Mixture mixture = found.mixture().get();
        List<Component> lines = new ArrayList<>();
        for (AlloyDisc.Part part : disc.parts()) {
            lines.add(part(part.mark(), part.eighths()));
        }
        lines.add(Component.translatable(KEY + "entropy", number(mixture.entropy()), Math.round(100.0D * mixture.bond(Ranges.ALLOY_BOND.now(), Ranges.ALLOY_CRYSTAL.now()))));
        lines.add(Component.translatable(KEY + (mixture.crystal() ? "crystal" : mixture.kinds().values().stream().anyMatch(count -> count % 2 != 0) ? "glass_odd" : "glass")));
        lines.addAll(sheet(Sheets.sheet(mixture)));
        return lines;
    }

    private static Component part(Mark mark, int eighths) {
        return Component.translatable(KEY + "part", eighths, NetworkWords.matter(mark));
    }

    public static List<Component> sheet(Sheet sheet) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(KEY + "body", number(sheet.density()), number(sheet.strength()), percent(sheet.brittleness()), percent(sheet.elasticity())));
        lines.add(Component.translatable(KEY + "bears", number(sheet.heat()), number(sheet.magic())));
        sheet.aspect().ifPresent(aspect -> lines.add(Component.translatable(KEY + "aspect", Component.translatable(aspect.translationKey()))));
        return lines;
    }

    private static Component number(double value) {
        return ProgramMessageComponents.number(Math.round(value * 10.0D) / 10.0D);
    }

    private static long percent(double part) {
        return Math.round(part * 100.0D);
    }
}
