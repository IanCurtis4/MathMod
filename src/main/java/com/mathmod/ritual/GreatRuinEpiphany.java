package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Sign;
import com.mathmod.program.AnchorProgramPreset;
import com.mathmod.ruin.GreatRuin;
import com.mathmod.ruin.GreatRuinRule;
import com.mathmod.ruin.GreatRuins;
import com.mathmod.knowledge.KnowledgeKind;
import com.mathmod.knowledge.KnowledgeService;
import com.mathmod.util.NamespacedId;
import net.minecraft.server.level.ServerPlayer;

import java.util.EnumSet;
import java.util.Set;

/**
 * The epiphany of a giant ruin: whoever makes magic of its kind act for the first time, there or at home, finds out what its
 * tradition knew. Each person has each one once.
 */
public final class GreatRuinEpiphany {
    private GreatRuinEpiphany() {
    }

    public static NamespacedId id(GreatRuin ruin) {
        return NamespacedId.of(MathMod.MOD_ID, RitualEpiphany.PLACE + ruin.id());
    }

    public static boolean has(ServerPlayer player, GreatRuin ruin) {
        return KnowledgeService.get(player).knows(KnowledgeKind.EPIPHANY, id(ruin));
    }

    /**
     * An Anchor has acted for somebody.
     *
     * @param woken how many others it told
     */
    public static void reach(ServerPlayer player, RuneAnchorBlockEntity anchor, int woken) {
        for (GreatRuin ruin : shown(anchor, woken)) {
            GreatRuinRule rule = GreatRuins.rule(ruin);
            RitualEpiphany.teach(player, anchor.getBlockPos(), id(ruin), "place." + ruin.id(), rule.grants(), rule.figures());
        }
    }

    /** What this magic is an example of. */
    private static Set<GreatRuin> shown(RuneAnchorBlockEntity anchor, int woken) {
        Set<GreatRuin> shown = EnumSet.noneOf(GreatRuin.class);
        if (anchor.hasProgram()) {
            if (anchor.programPreset().filter(AnchorProgramPreset.FIGURE_SWEEP::equals).isPresent()) {
                shown.add(GreatRuin.SUM);
            }
            return shown;
        }
        CircleReading circle = anchor.circle();
        if (!circle.found()) {
            return shown;
        }
        for (Phrase phrase : circle.phrases()) {
            if (phrase.kind() == Phrase.Kind.MEASURE && circle.until() > 0.0D && phrase.becomes() == Sign.SIGNAL) {
                shown.add(GreatRuin.DOME);
            } else if (phrase.kind() == Phrase.Kind.PUSH && phrase.where() == Sign.TOWARD) {
                shown.add(GreatRuin.MERIDIANS);
            } else if (phrase.kind() == Phrase.Kind.PUSH && phrase.where() == Sign.STEP && phrase.who() == Sign.SELF) {
                shown.add(GreatRuin.TOWERS);
            }
        }
        if (woken > 0) {
            shown.add(GreatRuin.HOURGLASS);
        }
        return shown;
    }
}
