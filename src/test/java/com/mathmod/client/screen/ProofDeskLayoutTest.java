package com.mathmod.client.screen;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProofDeskLayoutTest {
    @Test
    void partsFitAndNeverOverlapFromTheSmallestWindowUp() {
        for (int[] size : new int[][]{{320, 240}, {427, 240}, {512, 400}, {960, 540}}) {
            for (boolean overlay : new boolean[]{false, true}) {
                ProofDeskLayout desk = ProofDeskLayout.forViewport(size[0], size[1], overlay);
                List<ProgrammerLayout.Rect> parts = new ArrayList<>(List.of(
                        desk.title(), desk.strip(), desk.board(), desk.tray(), desk.recipe(), desk.actions()));
                if (desk.besideModel()) {
                    parts.add(desk.model());
                }
                assertTrue(desk.width() <= size[0] && desk.height() <= size[1]);
                for (int first = 0; first < parts.size(); first++) {
                    assertTrue(parts.get(first).right() <= desk.width() && parts.get(first).bottom() <= desk.height());
                    for (int second = first + 1; second < parts.size(); second++) {
                        assertFalse(parts.get(first).overlaps(parts.get(second)));
                    }
                }
                assertTrue(desk.formula().height() >= 80, "room for a formula with limits");
            }
        }
    }

    @Test
    void theModelHasItsOwnPlaceOnlyWhereTheFormulaKeepsRoom() {
        assertFalse(ProofDeskLayout.forViewport(320, 240, false).besideModel());
        assertFalse(ProofDeskLayout.forViewport(427, 240, false).besideModel());
        for (int[] size : new int[][]{{512, 400}, {640, 360}, {960, 540}}) {
            ProofDeskLayout desk = ProofDeskLayout.forViewport(size[0], size[1], false);
            assertTrue(desk.besideModel() && desk.board().width() >= 330 && desk.model().width() >= 110);
        }
        assertFalse(ProofDeskLayout.forViewport(512, 400, true).besideModel(), "a list of items at the sides leaves no room");
    }
}
