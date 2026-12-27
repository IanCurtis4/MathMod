package com.mathmod.program;

import com.mathmod.dimension.DimensionConstants;
import com.mathmod.runes.MathModRuneBootstrap;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramValidator;
import com.mathmod.tables.TurnedOffRunes;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Why a magic would not act, asked before its first act and before any payment. A magic acts whole or not at all, and one
 * that does not act costs nothing. Talismans, Anchors, circles and their previews all ask here.
 *
 * <p>One more reason that only needs the proof and its place is one more line in {@link #REASONS}. What an act needs from the
 * world, as somebody who is hurt, is asked by the rehearsal of {@link ProgramExecutor}.
 */
final class CastCheck {
    /**
     * A magic in its place.
     *
     * @param budgetBonus what its materials add to its budget
     * @param invalidKey  what to say about a proof that cannot run
     */
    record Cast(ProgramGraph graph, DimensionConstants constants, int budgetBonus, String invalidKey) {
        /** For a look ahead, where it does not matter whether the materials are there. */
        static Cast unpaid(ProgramGraph graph, DimensionConstants constants) {
            return new Cast(graph, constants, ProgramValidator.MAX_BUDGET_LIMIT, "item.mathmod.programmed_talisman.execute_invalid");
        }
    }

    /** The first one that has something to say is what the player reads, so the clearer ones come first. */
    private static final List<Function<Cast, Optional<ProgramExecutionResult>>> REASONS = List.of(CastCheck::turnedOff, CastCheck::invalid, CastCheck::forbidden);

    private CastCheck() {
    }

    /** Why this proof does not run in this place, whoever is around. Empty when it does. */
    static Optional<ProgramExecutionResult> refusal(Cast cast) {
        return REASONS.stream().map(reason -> reason.apply(cast)).flatMap(Optional::stream).findFirst();
    }

    /** Before {@link #invalid}, which would refuse it too, but without the name of the rune. */
    private static Optional<ProgramExecutionResult> turnedOff(Cast cast) {
        return TurnedOffRunes.refusal(cast.graph());
    }

    private static Optional<ProgramExecutionResult> invalid(Cast cast) {
        return ProgramStorage.validateExecutable(cast.graph(), cast.budgetBonus()).valid() ? Optional.empty()
                : Optional.of(ProgramExecutionResult.failure(cast.invalidKey()));
    }

    private static Optional<ProgramExecutionResult> forbidden(Cast cast) {
        return cast.constants().firstBlocked(cast.graph(), MathModRuneBootstrap.registry()).map(blocked -> ProgramExecutionResult.failure(
                "item.mathmod.programmed_talisman.execute_dimension_blocked",
                ProgramMessageComponents.blockedArguments(blocked, cast.constants().dimensionId())));
    }
}
