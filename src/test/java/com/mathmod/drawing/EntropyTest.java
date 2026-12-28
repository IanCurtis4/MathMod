package com.mathmod.drawing;

import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EntropyTest {
    @Test
    void aMixtureIsMeasuredInQuestions() {
        assertEquals(0, Entropy.of(List.of()));
        assertEquals(0, Entropy.of(List.of(64L)), "one kind has nothing to ask");
        assertEquals(0, Entropy.of(List.of(64L, 0L)));
        assertEquals(1, Entropy.of(List.of(7L, 1L)), "1.45");
        assertEquals(2, Entropy.of(List.of(4L, 4L)), "2.67");
        assertEquals(4, Entropy.of(List.of(4L, 2L, 2L)), "exactly 4");
        assertEquals(5, Entropy.of(List.of(2L, 2L, 2L, 2L)), "5.33");
        assertEquals(8, Entropy.of(Collections.nCopies(8, 1L)), "exactly 8");
        assertEquals(8, Entropy.of(Collections.nCopies(27, 64L)), "there is no more than 8");
        assertEquals(1, Entropy.of(List.of(1_000_000L, 1L)), "a single stranger is seen");
    }
}
