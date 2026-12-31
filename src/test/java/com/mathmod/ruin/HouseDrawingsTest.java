package com.mathmod.ruin;

import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.NetworkReading;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Sign;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every sheet and every circle of a house says one thing, and the network can read it. */
class HouseDrawingsTest {
    private static Errand errand(ChalkDrawing drawing) {
        NetworkReading reading = NetworkReading.of(drawing);
        assertTrue(reading.found() && reading.errands().size() == 1, "it reads: " + reading);
        return reading.errands().getFirst();
    }

    @Test
    void theSheetsSayWhatTheyAreFor() {
        Errand ore = errand(HouseDrawings.carry(HouseDrawings.matter("#c:raw_materials"), Sign.HERE));
        assertEquals(Errand.Kind.CARRY, ore.kind());
        assertEquals(Sign.HERE, ore.place());
        assertEquals(Sign.NETWORK, errand(HouseDrawings.carry(HouseDrawings.sign(Sign.ANYTHING), Sign.NETWORK)).place());
        Errand coal = errand(HouseDrawings.keep(HouseDrawings.matter("minecraft:coal"), 1));
        assertEquals(Errand.Kind.STOCK, coal.kind());
        assertEquals(1, coal.amount(Errand.Question.HOW_MANY).dots());
        assertEquals(Sign.REMAINDER, errand(HouseDrawings.keep(HouseDrawings.sign(Sign.REMAINDER), 2)).what().sign());
        assertTrue(errand(HouseDrawings.store()).stores());
        Errand bread = errand(HouseDrawings.make("minecraft:bread", 1));
        assertEquals(Errand.Kind.MAKE, bread.kind());
        assertEquals(1, bread.amount(Errand.Question.UNTIL).dots());
        assertEquals(Errand.Kind.PART, errand(HouseDrawings.purify("#c:raw_materials/copper")).kind());
        Errand engine = errand(HouseDrawings.engine("minecraft:coal", 2));
        assertTrue(engine.burns());
        assertEquals(2, engine.amount(Errand.Question.UNTIL).dots());
    }

    @Test
    void whatTheHouseFeelsRulesWhatItDoes() {
        for (ChalkDrawing drawing : List.of(HouseDrawings.lesson("night"), HouseDrawings.lesson("door"), HouseDrawings.alarm())) {
            Errand rule = errand(drawing);
            assertEquals(Sign.WORKING, rule.what().sign());
            assertTrue(rule.answer(Errand.Question.HOW_MANY) instanceof Errand.Answer.Inner, "a pentagon says how much: " + rule);
        }
        Errand foes = ((Errand.Answer.Inner) errand(HouseDrawings.alarm()).answer(Errand.Question.HOW_MANY)).count();
        assertEquals(Sign.FOES, foes.what().sign());
        assertEquals(Sign.HERE, foes.place());
    }

    @Test
    void theCirclesOnTheFloor() {
        assertTrue(errand(HouseDrawings.gather(3.0D)).gathers());
        assertEquals(3.0D, NetworkReading.of(HouseDrawings.gather(3.0D)).until(), 0.001D);
        CircleReading guard = CircleReading.of(HouseDrawings.throwsFoes());
        assertTrue(guard.found(), "it reads: " + guard);
        assertEquals(List.of(Sign.FOES), guard.phrases().stream().map(Phrase::who).toList());
    }
}
