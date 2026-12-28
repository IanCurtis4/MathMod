package com.mathmod.drawing;

import java.util.Optional;

/** Which circles may leave their place on a sheet. What a circle says about its place has no meaning anywhere else. */
public final class Foldable {
    private Foldable() {
    }

    /** Why this one stays, as one word of the messages: it tells something, seals or carries blocks, moves the sun of everybody, or goes to a point. */
    public static Optional<String> refusal(CircleReading circle) {
        if (circle.notice().isPresent() || circle.phrases().stream().anyMatch(phrase -> phrase.kind() == Phrase.Kind.MEASURE)) {
            return Optional.of("tells");
        }
        if (circle.phrases().stream().anyMatch(phrase -> phrase.carriesSealed() || phrase.sealsBlocks())) {
            return Optional.of("seals");
        }
        if (circle.phrases().stream().anyMatch(Phrase::carriesSun)) {
            return Optional.of("sun");
        }
        return circle.phrases().stream().anyMatch(phrase -> phrase.kind() == Phrase.Kind.PUSH && !phrase.toward().isEmpty()) ? Optional.of("points") : Optional.empty();
    }
}
