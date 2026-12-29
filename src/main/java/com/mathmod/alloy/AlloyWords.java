package com.mathmod.alloy;

import com.mathmod.drawing.AlloyDisc;
import com.mathmod.drawing.Mark;
import com.mathmod.errand.NetworkWords;
import com.mathmod.figure.AnchorFigure;
import com.mathmod.great.GreatWords;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.tables.Ranges;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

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
        lines.addAll(tool(Sheets.sheet(mixture)));
        return lines;
    }

    /** Why a disc melts into nothing. */
    public static ProgramExecutionResult refusal(Sheets.Found found) {
        return found.wrong() == null ? ProgramExecutionResult.failure(KEY + "one_kind")
                : ProgramExecutionResult.failure(KEY + (found.wrong().group() ? "wide" : "no_sheet"), NetworkWords.matter(found.wrong()), AnchorFigure.place(found.wrong().spot()));
    }

    public static Component name(AlloyContent content) {
        return Component.translatable(KEY + (content.crystal() ? "name.crystal" : "name.glass"), names(content));
    }

    static Component names(AlloyContent content) {
        MutableComponent names = Component.empty();
        for (int i = 0; i < content.shares().size(); i++) {
            Component name = content.shares().get(i).name();
            names = i == 0 ? name.copy() : Component.translatable(KEY + (i == content.shares().size() - 1 ? "names.last" : "names"), names, name);
        }
        return names;
    }

    public static List<Component> content(AlloyContent content) {
        List<Component> lines = new ArrayList<>();
        content.shares().forEach(share -> lines.add(Component.translatable(KEY + "part", share.eighths(), share.name())));
        lines.add(Component.translatable(KEY + "sheet_hint"));
        return lines;
    }

    private static Component part(Mark mark, int eighths) {
        return Component.translatable(KEY + "part", eighths, NetworkWords.matter(mark));
    }

    /** The sheet of a material, or of an alloy. */
    public static Optional<Sheet> sheetOf(ItemStack stack) {
        AlloyContent content = stack.get(ModDataComponents.ALLOY.get());
        return content != null ? Optional.of(content.sheet()) : Sheets.of(stack.getItem());
    }

    public static List<Component> sheet(Sheet sheet) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(KEY + "body", number(sheet.density()), number(sheet.strength()), percent(sheet.brittleness()), percent(sheet.elasticity())));
        lines.add(Component.translatable(KEY + "bears", number(sheet.heat()), number(sheet.magic())));
        sheet.aspect().ifPresent(aspect -> lines.add(Component.translatable(KEY + "aspect", Component.translatable(aspect.translationKey()))));
        return lines;
    }

    /** What a tool of it will do. The tool itself then says the same. */
    public static List<Component> tool(Sheet sheet) {
        ToolFigures figures = ToolFigures.of(sheet);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(KEY + "tool", figures.uses(), number(figures.speed()), number(figures.damage()), figures.enchanting()));
        lines.add(Component.translatable(KEY + "digs." + GreatWords.id(figures.digs())));
        if (figures.fireproof()) {
            lines.add(Component.translatable(KEY + "fireproof"));
        }
        return lines;
    }

    private static Component number(double value) {
        return ProgramMessageComponents.number(Math.round(value * 10.0D) / 10.0D);
    }

    private static long percent(double part) {
        return Math.round(part * 100.0D);
    }
}
