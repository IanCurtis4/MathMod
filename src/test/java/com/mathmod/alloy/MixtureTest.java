package com.mathmod.alloy;

import com.mathmod.alloy.Mixture.Part;
import com.mathmod.runes.RuneAspect;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class MixtureTest {
    private static final Sheet IRON = new Sheet(7.8D, 8.0D, 0.25D, 0.08D, 6.0D, 1.5D, Optional.empty(), 0xD8D8D8);
    private static final Sheet OBSIDIAN = new Sheet(4.5D, 16.0D, 0.15D, 0.01D, 12.0D, 4.0D, Optional.empty(), 0);
    private static final Sheet GLASS = new Sheet(0.8D, 1.0D, 0.9D, 0.02D, 2.5D, 0.8D, Optional.empty(), 0xFFFFFF);
    private static final Sheet BLAZE = new Sheet(1.2D, 2.0D, 0.5D, 0.1D, 16.0D, 6.0D, Optional.of(RuneAspect.IGNEOUS), 0);

    private static Mixture of(int... eighths) {
        return new Mixture(IntStream.range(0, eighths.length).mapToObj(i -> new Part("kind" + i, eighths[i], IRON)).toList());
    }

    private static double bond(Mixture mixture) {
        return mixture.bond(0.5D, 1.5D);
    }

    @Test
    void theBondIsStrongestInTheMiddle() {
        assertEquals(0.30D, bond(of(7, 1)), 0.005D);
        assertEquals(0.44D, bond(of(5, 3)) , 0.02D);
        assertEquals(4.0D, of(4, 2, 2).entropy(), 1.0E-9D);
        assertEquals(0.5D, bond(of(4, 2, 2)), 1.0E-9D);
        assertEquals(0.444D, bond(of(2, 2, 2, 2)), 0.001D);
        assertEquals(0.0D, bond(of(1, 1, 1, 1, 1, 1, 1, 1)), 1.0E-9D, "a soup");
        assertEquals(0.0D, bond(of(8)), 1.0E-9D, "and one kind alone");
    }

    @Test
    void theTableOfTheProposal() {
        Sheet glass = new Mixture(List.of(new Part("iron", 4, IRON), new Part("obsidian", 2, OBSIDIAN), new Part("glass", 2, GLASS))).sheet(0.5D, 1.5D);
        assertEquals(5.2D, glass.density(), 0.05D);
        assertEquals(12.1D, glass.strength(), 0.05D);
        assertEquals(9.3D, glass.heat(), 0.05D);
        assertEquals(3.0D, glass.magic(), 0.05D);
        Mixture ordered = new Mixture(List.of(new Part("iron", 2, IRON), new Part("obsidian", 1, OBSIDIAN), new Part("glass", 1, GLASS),
                new Part("iron", 2, IRON), new Part("obsidian", 1, OBSIDIAN), new Part("glass", 1, GLASS)));
        assertTrue(ordered.crystal());
        assertEquals(14.1D, ordered.sheet(0.5D, 1.5D).strength(), 0.05D);
        assertEquals(glass.density(), ordered.sheet(0.5D, 1.5D).density(), 1.0E-9D, "no order makes it lighter");
    }

    @Test
    void fiveAndThreeAreNeverACrystal() {
        for (int order = 0; order < 256; order++) {
            if (Integer.bitCount(order) == 5) {
                int bits = order;
                assertFalse(new Mixture(IntStream.range(0, 8).mapToObj(i -> new Part((bits >> i & 1) == 1 ? "one" : "other", 1, IRON)).toList()).crystal());
            }
        }
    }

    @Test
    void noQualityGetsBetterThanItsBestPart() {
        for (Mixture mixture : List.of(new Mixture(List.of(new Part("a", 4, IRON), new Part("b", 4, OBSIDIAN))), new Mixture(List.of(new Part("a", 1, BLAZE), new Part("b", 7, OBSIDIAN))))) {
            Sheet sheet = mixture.sheet(1.0D, 2.0D);
            assertTrue(sheet.strength() <= 16.0D && sheet.heat() <= 16.0D && sheet.magic() <= 6.0D);
        }
    }

    @Test
    void aQuarterGivesItsAspect() {
        assertEquals(List.of(), new Mixture(List.of(new Part("a", 1, BLAZE), new Part("b", 7, IRON))).aspects());
        assertEquals(Optional.of(RuneAspect.IGNEOUS), new Mixture(List.of(new Part("a", 1, BLAZE), new Part("b", 6, IRON), new Part("a", 1, BLAZE))).sheet(0.5D, 1.5D).aspect());
    }
}
