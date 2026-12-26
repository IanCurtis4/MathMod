package com.mathmod.block;

import com.mathmod.program.ProgramExecutionResult;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AnchorStateTest {
    private static AnchorState refused(String key) {
        return AnchorState.resting(true, true, ProgramExecutionResult.failure(key));
    }

    /** People build circuits on these numbers, so they must not change by accident. */
    @Test
    void theNumbersStay() {
        assertEquals(0, AnchorState.EMPTY.signal());
        assertEquals(1, AnchorState.READY.signal());
        assertEquals(2, AnchorState.WORKS.signal());
        assertEquals(3, AnchorState.WAITS.signal());
        assertEquals(4, AnchorState.REFUSED.signal());
    }

    @Test
    void onlyAMissingPriceWaits() {
        assertEquals(AnchorState.WAITS, refused("block.mathmod.rune_anchor.circle.missing_payment"));
        assertEquals(AnchorState.WAITS, refused("block.mathmod.rune_anchor.missing_sacrifice"));
        assertEquals(AnchorState.WAITS, refused("great.mathmod.ward.cistern_empty"));
        assertEquals(AnchorState.REFUSED, refused("block.mathmod.rune_anchor.circle.needs_player"));
        assertEquals(AnchorState.REFUSED, refused("ritual.mathmod.correspondence.incomplete"));
    }

    @Test
    void whatIsWrittenComesFirst() {
        assertEquals(AnchorState.EMPTY, AnchorState.resting(false, false, null));
        assertEquals(AnchorState.REFUSED, AnchorState.resting(true, false, null));
        assertEquals(AnchorState.READY, AnchorState.resting(true, true, null));
    }
}
