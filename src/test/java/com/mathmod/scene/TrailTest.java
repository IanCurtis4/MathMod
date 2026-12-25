package com.mathmod.scene;

import com.mathmod.library.Does;
import com.mathmod.library.Gives;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class TrailTest {
    private static Trail<String> into(Trail<String> trail, String here, String target) {
        return trail.into(here, target::equals);
    }

    @Test
    void theWayBackIsTheWayThatWasTaken() {
        Trail<String> trail = into(into(Trail.start(), "center", "phrase"), "phrase", "count");
        assertEquals(List.of("center", "phrase"), trail.steps());
        assertEquals(Optional.of("phrase"), trail.last());
        assertEquals(List.of("center"), trail.back().steps());
        assertEquals(Optional.empty(), trail.back().back().last());
        assertSame(Trail.start().steps(), trail.back().back().back().steps());
    }

    @Test
    void aRoundTripNeverGrows() {
        Trail<String> trail = into(into(Trail.start(), "center", "phrase"), "phrase", "center");
        assertEquals(List.of(), trail.steps(), "back at the first one");
        trail = into(into(into(Trail.start(), "a", "b"), "b", "c"), "c", "b");
        assertEquals(List.of("a"), trail.steps(), "and at one in the middle");
    }

    @Test
    void aLongTrailForgetsItsStart() {
        Trail<String> trail = Trail.start();
        for (int i = 0; i <= Trail.MOST; i++) {
            trail = into(trail, "step " + i, "step " + (i + 1));
        }
        assertEquals(Trail.MOST, trail.steps().size());
        assertEquals("step 1", trail.steps().getFirst());
    }

    @Test
    void aCornerTakesWhatADrawingGives() {
        assertEquals(Gives.ACTION, Gives.of(Does.KEEP, false));
        assertEquals(Gives.VALUE, Gives.of(Does.JUDGE, false));
        assertEquals(Gives.STORE, Gives.of(Does.STORE, false));
        assertEquals(Gives.WAY, Gives.of(Does.TRAVEL, false));
        assertEquals(Gives.NOTHING, Gives.of(Does.DRAWING, false));
        assertEquals(Gives.NOTHING, Gives.of(Does.COUNT, true), "a sheet has no Anchor");
    }
}
