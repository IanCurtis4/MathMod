package com.mathmod.tables;

import com.mathmod.cipher.CipherText;
import com.mathmod.drawing.CircleReading;
import com.mathmod.program.CipherValues;
import com.mathmod.program.CircleProgram;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.program.ProgramStorage;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;
import com.mathmod.runes.RuneDefinition;
import net.minecraft.network.chat.Component;

import java.util.Optional;

/**
 * Asked before a magic that is already written acts or takes anything. When the server turned one of its runes off, it says
 * which one. The magic itself stays as it is, and acts again when the rune is back.
 */
public final class TurnedOffRunes {
    private static final String KEY = "rune_table.mathmod.";

    private TurnedOffRunes() {
    }

    public static Optional<ProgramExecutionResult> refusal(ProgramGraph graph) {
        return trouble(graph).map(rune -> ProgramExecutionResult.failure(KEY + (known(rune) ? "turned_off" : "missing"), ProgramMessageComponents.rune(rune)));
    }

    /** Nothing for a circle that cannot be read, because that has a refusal of its own. */
    public static Optional<ProgramExecutionResult> refusal(CircleReading circle) {
        if (!circle.found() || circle.phrases().isEmpty() || circle.slice().isPresent()) {
            return Optional.empty();
        }
        // While its Ciphers have not counted yet, only they can be asked.
        return CipherValues.has(circle)
                ? CipherText.copies(circle.phrases()).distinct().flatMap(text -> CipherText.read(text).stream())
                        .flatMap(cipher -> refusal(cipher.reading(false)).stream()).findFirst()
                : refusal(CircleProgram.of(circle));
    }

    /** The same for a screen, where nobody has tried yet. */
    public static Optional<Component> warning(ProgramGraph graph) {
        return trouble(graph).map(rune -> Component.translatable(KEY + (known(rune) ? "turned_off.screen" : "missing"), ProgramMessageComponents.rune(rune)));
    }

    private static Optional<String> trouble(ProgramGraph graph) {
        return graph.nodes().stream().map(ProgramNode::runeId).filter(rune -> !ProgramStorage.definition(rune).map(RuneDefinition::enabled).orElse(false)).findFirst();
    }

    private static boolean known(String rune) {
        return ProgramStorage.definition(rune).isPresent();
    }
}
