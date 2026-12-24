package com.mathmod.ritual;

import com.mathmod.ritual.Survey.Corner;
import com.mathmod.ritual.Survey.Gap;
import com.mathmod.ritual.Survey.Problem;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SurveyTest {
    private static final Corner HERE = corner(0, 0);
    private static final Corner EAST = corner(60, 0);
    private static final Corner SOUTH = corner(0, 40);

    @Test
    void twoCornersNeedAThird() {
        assertEquals(List.of(), Survey.neighbors(HERE, List.of(HERE)));
        assertEquals(new Gap(Problem.ALONE, 2), Survey.gap(HERE, List.of(HERE)));
        assertEquals(List.of(), Survey.neighbors(HERE, List.of(HERE, EAST)));
        assertEquals(new Gap(Problem.ALONE, 1), Survey.gap(HERE, List.of(HERE, EAST)));

        assertEquals(List.of(SOUTH, EAST), Survey.neighbors(HERE, List.of(EAST, HERE, SOUTH)), "the nearest first");
    }

    @Test
    void aSideFitsTheLinesAtBothEnds() {
        assertEquals(72.2D, EAST.distanceTo(SOUTH), 0.1D);
        Corner shorter = new Corner(0, 64, 40, 70.0D, "quartz");
        List<Corner> net = List.of(HERE, EAST, shorter);

        assertEquals(List.of(), Survey.neighbors(HERE, net), "the side between the other two is too long for one of them");
        assertEquals(new Gap(Problem.TOO_FAR, 73), Survey.gap(HERE, net));
        assertEquals(new Gap(Problem.TOO_FAR, 120), Survey.gap(HERE, List.of(HERE, EAST, corner(0, 120))), "the nearest of those out of reach");
        assertEquals(new Gap(Problem.ALONE, 1), Survey.gap(HERE, List.of(HERE, EAST, corner(0, 900))), "one that is nowhere near is no help");
    }

    @Test
    void aThinTriangleDoesNotClose() {
        Corner thin = corner(50, 10);
        assertEquals(new Gap(Problem.TOO_THIN, 11), Survey.gap(HERE, List.of(HERE, EAST, thin)));
        assertEquals(new Gap(Problem.TOO_THIN, 0), Survey.gap(HERE, List.of(HERE, EAST, corner(30, 0))), "three in a row");
        assertEquals(new Gap(Problem.TOO_THIN, 11), Survey.gap(HERE, List.of(HERE, EAST, thin, corner(-30, 0))), "the best of them counts");

        assertEquals(30.0D, Survey.smallestAngle(HERE, corner(100, 0), corner(25, 43)), 0.3D);
        assertTrue(Survey.closes(HERE, corner(60, 0), corner(30, 52)), "three equal sides");
        assertFalse(Survey.closes(HERE, EAST, EAST));
    }

    @Test
    void theHeightDoesNotCount() {
        Corner deep = new Corner(0, -50, 40, 100.0D, "quartz");
        assertEquals(List.of(deep, EAST), Survey.neighbors(HERE, List.of(HERE, EAST, deep)));
        assertEquals(new Gap(Problem.ALONE, 1), Survey.gap(HERE, List.of(HERE, EAST, new Corner(0, 200, 0, 100.0D, "quartz"))), "one above the other");
    }

    @Test
    void anotherWitnessIsAnotherNet() {
        Corner other = new Corner(0, 64, 40, 100.0D, "lapis");
        assertEquals(List.of(), Survey.neighbors(HERE, List.of(HERE, EAST, other)));
        assertEquals(new Gap(Problem.ALONE, 1), Survey.gap(HERE, List.of(HERE, EAST, other)));
    }

    @Test
    void aFourthCornerMakesTheNetLarger() {
        Corner far = corner(60, 60);
        List<Corner> net = List.of(HERE, EAST, SOUTH, far, corner(-65, 0));

        assertEquals(List.of(SOUTH, EAST, corner(-65, 0), far), Survey.neighbors(HERE, net));
        assertEquals(List.of(HERE, SOUTH), Survey.neighbors(corner(-65, 0), net), "this one only shares the side to the south");
    }

    @Test
    void theGazeChoosesTheCorner() {
        List<Corner> corners = List.of(SOUTH, EAST);
        assertEquals(Optional.of(SOUTH), Survey.toward(HERE, corners, 0.0D));
        assertEquals(Optional.of(EAST), Survey.toward(HERE, corners, -90.0D));
        assertEquals(Optional.of(EAST), Survey.toward(HERE, corners, 270.0D), "a full turn changes nothing");
        assertEquals(Optional.of(EAST), Survey.toward(HERE, corners, -50.0D), "the nearest to the gaze");
        assertEquals(Optional.of(EAST), Survey.toward(HERE, corners, -130.0D));
        assertEquals(Optional.empty(), Survey.toward(HERE, corners, 135.0D), "nothing lies that way");
    }

    private static Corner corner(int x, int z) {
        return new Corner(x, 64, z, 100.0D, "quartz");
    }
}
