package com.mathmod.fold;

import com.mathmod.figure.AnchorCircle;
import com.mathmod.item.CipherSheets;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.ritual.Ritual;
import com.mathmod.ritual.SunLine;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Says in words what a folded sheet does. */
public final class FoldedWords {
    private static final String KEY = "fold.mathmod.line.";

    private FoldedWords() {
    }

    /** The Cipher that it was, or else its ritual, or else a circle. */
    public static Component name(FoldedMagic magic) {
        return magic.cipher().map(CipherSheets::name)
                .orElseGet(() -> Component.translatable(magic.ritual().map(Ritual::titleKey).orElse(KEY + "circle")));
    }

    /** What it says, and what the place gave. */
    public static List<Component> lines(FoldedMagic magic) {
        List<Component> lines = new ArrayList<>();
        magic.reading().ifPresent(circle -> lines.addAll(magic.ritual().isEmpty() || magic.is(Ritual.CHOIR) ? AnchorCircle.told(circle) : AnchorCircle.phrases(circle)));
        if (magic.is(Ritual.CHOIR)) {
            lines.add(text("choir", ProgramMessageComponents.number(magic.gain())));
        }
        if (magic.is(Ritual.CORRESPONDENCE)) {
            lines.add(text("altar", ProgramMessageComponents.number(Ranges.FOLDED_ALTAR.now())));
        }
        if (magic.is(Ritual.GNOMON)) {
            magic.reading().flatMap(SunLine::of).ifPresent(line -> lines.add(text("gnomon", Math.round(line.reach(1.0D)))));
        }
        magic.home().ifPresent(home -> {
            BlockPos pos = home.pos();
            lines.add(text("home", pos.getX(), pos.getY(), pos.getZ(), ProgramMessageComponents.dimension(home.dimension().location().toString())));
        });
        magic.solid().ifPresent(solid -> {
            lines.add(text("solid", solid.size()));
            lines.add(text("solid_items", ProgramMessageComponents.selectors(solid.items())));
        });
        return lines;
    }

    private static Component text(String name, Object... arguments) {
        return Component.translatable(KEY + name, arguments);
    }
}
