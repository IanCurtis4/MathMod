package com.mathmod.program;

import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.runes.ProgramEdge;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WavesTest {
    @Test
    void theReadySpellsThatPushWithAWave() {
        assertEquals(List.of(ProgramPresets.HARMONIC_STEP_PRESET_ID, ProgramPresets.QUADRATURE_LEAP_PRESET_ID),
                ProgramPresets.talismanPresets().stream().filter(preset -> Waves.push(preset.graph())).map(TalismanPreset::buttonId).toList());
    }

    @Test
    void aCircleWithAWaveOnTheCornerThatAsksHowMuch() {
        for (Sign who : List.of(Sign.SELF, Sign.FOES)) {
            assertTrue(Waves.push(circle(who, new Answer.Gathered(4, 0, 2))), who.id());
            assertTrue(!Waves.push(circle(who, new Answer.Symbol(Sign.IMPULSE, 4))), who.id());
        }
    }

    @Test
    void aWaveThatChoosesWhomToPushIsNoStrength() {
        ProgramGraph graph = new ProgramGraph(
                List.of(new ProgramNode("wave", "mathmod:number_sin"), new ProgramNode("near", "mathmod:nearby_entities"),
                        new ProgramNode("up", "mathmod:vector_from_numbers"), new ProgramNode("push", "mathmod:push_entities_plan")),
                List.of(new ProgramEdge("wave", "near", "radius"), new ProgramEdge("near", "push", "entities"), new ProgramEdge("up", "push", "vector")),
                "push", 64);
        assertTrue(!Waves.push(graph));
    }

    private static ProgramGraph circle(Sign who, Answer howMuch) {
        return CircleProgram.of(new CircleReading(List.of(new Phrase(Kind.PUSH, Spot.CENTER,
                List.of(new Answer.Symbol(who, 0), new Answer.Symbol(Sign.UP, 0), howMuch), null)), List.of(), 0.0D, 0.0D, null));
    }
}
