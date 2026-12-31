package com.mathmod.drawing;

import com.mathmod.drawing.Errand.Amount;
import com.mathmod.drawing.Errand.Answer;
import com.mathmod.drawing.Errand.Kind;
import com.mathmod.drawing.Errand.Question;
import com.mathmod.drawing.Errand.Result;
import com.mathmod.drawing.Errand.Unit;
import com.mathmod.drawing.NetworkReading.Problem;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What a network reads: the examples of the design, and what goes wrong in the drawings that say nothing. */
class NetworkReadingTest {
    private static final double TURN = Math.PI * 2.0D;
    private static final Mark IRON = item("minecraft:iron_ingot");
    private static final Mark COAL = item("minecraft:coal");
    private static final Mark FURNACES = new Mark(Spot.CENTER, Sign.BLOCK, 0, "#c:furnaces");
    private static final Mark ORES = new Mark(Spot.CENTER, Sign.BLOCK, 0, "#c:ores");
    private static final Mark COBBLE = item("minecraft:cobblestone");
    private static final Spot WEST = new Spot(-3.0D, 0.0D);
    private static final Spot EAST = new Spot(3.0D, 0.0D);
    private ChalkDrawing drawing = ChalkDrawing.EMPTY;

    // ---- errands

    @Test
    void aFurnaceIsFedWithThreeDrawings() {
        line(item("#c:ores"), sign(Sign.HERE));
        Errand ores = only();
        assertEquals(Kind.CARRY, ores.kind());
        assertEquals("#c:ores", ores.what().matter());
        assertTrue(ores.what().group());
        assertEquals(Sign.HERE, ores.place());

        line(sign(Sign.NETWORK), sign(Sign.ANYTHING));
        assertEquals(Sign.ANYTHING, only().what().sign(), "either end of a line can say what");
        assertEquals(Sign.NETWORK, only().place());

        polygon(4, COAL, sign(Sign.HERE), dots(Sign.AMOUNT, 1), null);
        assertEquals(Kind.STOCK, only().kind());
        assertEquals(new Amount(Unit.EIGHTHS_OF_A_STACK, 1), only().amount(Question.HOW_MANY));
        assertFalse(only().stores());
    }

    @Test
    void anErrandStartsAtTheCornerThatSaysWhat() {
        for (int turn = 0; turn < 3; turn++) {
            Mark[] marks = new Mark[3];
            marks[turn] = IRON;
            marks[(turn + 1) % 3] = sign(Sign.HERE);
            marks[(turn + 2) % 3] = dots(Sign.COUNT, 2);
            polygon(3, marks);
            assertEquals(Kind.MOVE, only().kind());
            assertEquals(Sign.HERE, only().place());
            assertEquals(new Amount(Unit.STACKS, 2), only().amount(Question.HOW_MANY));
        }
    }

    @Test
    void anEmptyCornerIsTheUsualAnswer() {
        polygon(3, IRON, null, null);
        assertEquals(Sign.NETWORK, only().place());
        assertEquals(new Amount(Unit.EIGHTHS_OF_A_STACK, 4), only().amount(Question.HOW_MANY));
        polygon(4, IRON, null, dots(Sign.FULL, 0), null);
        assertEquals(Sign.HERE, only().place());
        assertEquals(new Amount(Unit.EIGHTHS_OF_THE_ROOM, 4), only().amount(Question.HOW_MANY));
    }

    @Test
    void aSquareOfEverythingIsTheStore() {
        polygon(4, sign(Sign.ANYTHING), sign(Sign.NETWORK), null, null);
        circle(Spot.CENTER, 8.0D);
        assertTrue(only().stores());
        assertEquals(8.0D, NetworkReading.of(drawing).until(), 1.0E-6D);
        polygon(4, sign(Sign.ANYTHING), null, null, null);
        assertTrue(only().stores());
        assertTrouble(Problem.WRONG_SIGN, 4, 1, sign(Sign.ANYTHING), sign(Sign.HERE), null, null);
        assertTrouble(Problem.NOT_ASKED, 4, 2, sign(Sign.ANYTHING), null, dots(Sign.AMOUNT, 3), null);
        assertTrouble(Problem.WRONG_SIGN, 4, 1, IRON, sign(Sign.NETWORK), null, null);
    }

    @Test
    void aLineBesideTheStoreJoinsCenters() {
        Spot one = new Spot(7.0D, -2.0D);
        Spot other = new Spot(7.0D, 2.0D);
        polygon(4, sign(Sign.ANYTHING), sign(Sign.NETWORK), null, null);
        assertEquals(0, NetworkReading.of(drawing).sight());
        accept(drawing.line(one, other, false));
        assertEquals(0, NetworkReading.of(drawing).sight(), "a line without symbols says nothing");
        mark(one, sign(Sign.ANYTHING));
        mark(other, sign(Sign.GAZE));
        assertTrue(only().stores());
        assertEquals(4, NetworkReading.of(drawing).sight());
        mark(other, dots(Sign.GAZE, 7));
        assertEquals(7, NetworkReading.of(drawing).sight());
        accept(drawing.line(new Spot(-7.0D, -2.0D), new Spot(-7.0D, 2.0D), false));
        mark(new Spot(-7.0D, -2.0D), sign(Sign.GAZE));
        mark(new Spot(-7.0D, 2.0D), sign(Sign.ANYTHING));
        assertEquals(Problem.NOT_ASKED, trouble().problem(), "one line is enough");

        line(sign(Sign.ANYTHING), sign(Sign.GAZE));
        assertEquals(Problem.WRONG_SIGN, trouble().problem(), "only a center looks for others");
    }

    @Test
    void aCountBecomesWhatIsInTheMiddle() {
        polygon(5, IRON, null, null, dots(Sign.COUNT, 8), null);
        assertEquals(Problem.NO_RESULT, trouble().problem());
        mark(Spot.CENTER, sign(Sign.SIGNAL));
        assertEquals(new Result.Signal(), only().result());
        assertEquals(Sign.NETWORK, only().place());
        assertEquals(new Amount(Unit.STACKS, 8), only().amount(Question.UNTIL));
        mark(Spot.CENTER, sign(Sign.NOTE));
        assertEquals(new Result.Note(), only().result());
        mark(Spot.CENTER, sign(Sign.CALL));
        assertEquals(new Result.Call(), only().result());
        mark(Spot.CENTER, sign(Sign.TIME));
        star(Spot.CENTER, new Shape(5, 2), 2.0D, 0.0D);
        assertEquals(new Result.Named(new Seal(new Shape(5, 2), Sign.TIME, "")), only().result());

        polygon(5, sign(Sign.ANYTHING), sign(Sign.WORKING), null, null, null);
        mark(Spot.CENTER, sign(Sign.SIGNAL));
        assertEquals(Sign.HERE, only().place(), "only a block works");
        assertTrouble(Problem.WRONG_SIGN, 5, 0, IRON, sign(Sign.WORKING), null, null, null);
        assertTrouble(Problem.WRONG_SIGN, 5, 2, sign(Sign.ANYTHING), sign(Sign.WORKING), sign(Sign.NETWORK), null, null);
        assertTrouble(Problem.NOT_ASKED, 5, 3, IRON, sign(Sign.FULL), null, dots(Sign.AMOUNT, 3), null);
        assertTrouble(Problem.NOT_ASKED, 5, 1, IRON, dots(Sign.FULL, 3), null, null, null);
    }

    @Test
    void aHexagonMakes() {
        polygon(6, item("minecraft:piston"), dots(Sign.AMOUNT, 1), null, null, null, dots(Sign.COUNT, 1));
        assertEquals(Kind.MAKE, only().kind());
        assertEquals("minecraft:piston", only().what().matter());
        assertEquals(new Amount(Unit.STACKS, 1), only().amount(Question.UNTIL));
        assertEquals(new Answer.Usual(), only().answer(Question.FROM), "the recipe that the game knows");

        for (int turn = 0; turn < 6; turn++) {
            Mark[] marks = new Mark[6];
            marks[turn] = IRON;
            marks[(turn + 2) % 6] = sign(Sign.HERE);
            marks[(turn + 3) % 6] = item("minecraft:raw_iron");
            polygon(6, marks);
            assertEquals("minecraft:iron_ingot", only().what().matter(), "turned " + turn);
        }
        polygon(6, IRON, null, null, item("minecraft:raw_iron"), null, null);
        assertEquals(Problem.NO_PLACE, trouble().problem(), "it could be read both ways");
        polygon(6, IRON, item("minecraft:raw_iron"), null, null, null, null);
        assertEquals(Problem.TWO_STARTS, trouble().problem());
        assertTrouble(Problem.WRONG_SIGN, 6, 0, item("#c:ingots"), null, null, null, null, null);
        assertTrouble(Problem.WRONG_SIGN, 6, 2, IRON, null, sign(Sign.NETWORK), null, null, null);
        assertTrouble(Problem.NOT_ASKED, 6, 4, IRON, null, null, null, dots(Sign.AMOUNT, 1), null);
    }

    @Test
    void aSquareOfHeatIsAnOven() {
        polygon(4, sign(Sign.HEAT), sign(Sign.HERE), null, null);
        assertTrue(only().heats());
        assertTrouble(Problem.WRONG_SIGN, 4, 1, sign(Sign.HEAT), sign(Sign.NETWORK), null, null);
        assertTrouble(Problem.NOT_ASKED, 4, 3, sign(Sign.HEAT), sign(Sign.HERE), null, dots(Sign.TIME, 2));
        polygon(3, sign(Sign.HEAT), sign(Sign.HERE), null);
        assertEquals(Problem.NO_START, trouble().problem(), "heat is only kept, never carried");
    }

    @Test
    void aHexagonOfEnergyIsAnEngine() {
        for (int turn = 0; turn < 6; turn++) {
            Mark[] marks = new Mark[6];
            marks[turn] = sign(Sign.SPARK);
            marks[(turn + 3) % 6] = COAL;
            polygon(6, marks);
            assertTrue(only().burns(), "energy only comes out, so nothing else has to say where it starts");
            assertEquals("minecraft:coal", only().from().orElseThrow().matter());
        }
        polygon(6, sign(Sign.SPARK), null, null, sign(Sign.REMAINDER), null, null);
        assertTrue(only().burns());
        assertTrouble(Problem.WRONG_SIGN, 6, 3, sign(Sign.SPARK), null, null, null, null, null);
        assertTrouble(Problem.NOT_ASKED, 6, 4, sign(Sign.SPARK), null, null, COAL, dots(Sign.AMOUNT, 1), null);
        assertTrouble(Problem.WRONG_SIGN, 6, 3, IRON, null, sign(Sign.HERE), sign(Sign.REMAINDER), null, null);
    }

    @Test
    void aNameOrACountStandsForAnAmount() {
        polygon(3, IRON, sign(Sign.HERE), sign(Sign.TIME));
        assertEquals(Problem.WRONG_SIGN, trouble().problem());
        Spot corner = Spot.CENTER.at(5.0D, TURN * 2.0D / 3.0D);
        star(corner, new Shape(8, 3), 1.5D, 0.3D);
        assertEquals(new Answer.Named(new Seal(new Shape(8, 3), Sign.TIME, "")), only().answer(Question.HOW_MANY));

        mark(corner, COAL);
        assertEquals(new Answer.Named(new Seal(new Shape(8, 3), Sign.MATTER, "minecraft:coal")), only().answer(Question.HOW_MANY),
                "an item in a name starts nothing");

        polygon(3, IRON, sign(Sign.HERE), null);
        figure(corner, 5, 2.0D, COAL, sign(Sign.FULL), null, null, null);
        assertTrue(only().answer(Question.HOW_MANY) instanceof Answer.Inner inner && inner.count().kind() == Kind.COUNT
                && inner.count().result() == null && inner.count().measure() == Sign.FULL, "" + only());

        Spot second = Spot.CENTER.at(5.0D, TURN / 3.0D);
        polygon(3, IRON, sign(Sign.TIME), null);
        star(second, new Shape(5, 2), 1.5D, 0.0D);
        assertEquals(Problem.WRONG_SIGN, trouble().problem(), "a value is no place");
    }

    @Test
    void namesAreEqualWhateverTheirSizeAndTurn() {
        Seal first = seal(1.0D, 0.0D, new Shape(5, 2), Sign.TIME);
        assertEquals(first, seal(2.5D, 0.4D, new Shape(5, 2), Sign.TIME));
        Set<Seal> names = new HashSet<>();
        Shape.ALL.stream().filter(shape -> shape.step() > 1).forEach(shape -> {
            names.add(seal(2.0D, 0.0D, shape, Sign.TIME));
            names.add(seal(2.0D, 0.0D, shape, Sign.WAVE));
        });
        assertEquals(8, names.size());
    }

    @Test
    void threeErrandsShareACircleAndCountsStayTogether() {
        polygon(3, IRON, sign(Sign.HERE), null);
        for (int i = 1; i <= NetworkReading.MAX_ERRANDS; i++) {
            figure(Spot.CENTER, 3, 5.0D + i, i * 0.35D, COAL, null, null);
            if (i < NetworkReading.MAX_ERRANDS) {
                assertEquals(i + 1, NetworkReading.of(drawing).errands().size());
            }
        }
        assertEquals(Problem.TOO_MANY_ERRANDS, trouble().problem());

        polygon(5, IRON, null, null, null, null);
        mark(Spot.CENTER, sign(Sign.SIGNAL));
        figure(Spot.CENTER, 5, 7.0D, 0.2D, COAL, null, null, null, null);
        assertEquals(2, NetworkReading.of(drawing).errands().size());
        figure(Spot.CENTER, 3, 3.0D, 0.0D, COAL, null, null);
        assertEquals(Problem.ALONE, trouble().problem());
    }

    @Test
    void whatCannotBeReadSaysWhere() {
        assertFalse(NetworkReading.of(drawing).speaks());
        assertTrouble(Problem.NO_START, 3, 0, null, sign(Sign.HERE), null);
        assertTrouble(Problem.TWO_STARTS, 3, 1, IRON, COAL, null);
        assertTrouble(Problem.WRONG_SIGN, 3, 1, IRON, sign(Sign.UP), null);
        assertEquals(Question.WHERE_TO, trouble().question());
        assertTrouble(Problem.WRONG_SIGN, 3, 0, sign(Sign.CREATURES), sign(Sign.HERE), null);
        assertTrouble(Problem.NO_ITEM, 3, 0, item(""), null, null);
        assertTrouble(Problem.NOT_ASKED, 3, 0, new Mark(Spot.CENTER, Sign.MATTER, 2, "minecraft:coal"), null, null);
        polygon(3, IRON, null, null);
        mark(Spot.CENTER, sign(Sign.UP));
        assertEquals(Problem.LOOSE_SIGN, trouble().problem());
        line(IRON, COAL);
        assertEquals(Problem.TWO_STARTS, trouble().problem());
        polygon(3, IRON, null, null);
        circle(Spot.CENTER, 6.0D);
        circle(Spot.CENTER, 7.0D);
        assertEquals(Problem.TOO_MANY_CIRCLES, trouble().problem());
    }

    @Test
    void aBlockWithANameIsHereInManyPlaces() {
        line(IRON, FURNACES);
        assertEquals(Kind.CARRY, only().kind());
        assertEquals(Sign.HERE, only().place());
        assertEquals("#c:furnaces", only().block().orElseThrow().matter());
        polygon(4, COAL, FURNACES, dots(Sign.AMOUNT, 1), null);
        circle(Spot.CENTER, 6.0D);
        assertEquals(Kind.STOCK, only().kind());
        assertEquals(6.0D, NetworkReading.of(drawing).until(), 1.0E-6D);
        line(IRON, sign(Sign.HERE));
        assertTrue(only().block().isEmpty());

        assertTrouble(Problem.NO_ITEM, 3, 1, IRON, new Mark(Spot.CENTER, Sign.BLOCK, 0, ""), null);
        line(sign(Sign.SIGNAL), FURNACES);
        assertEquals(Problem.WRONG_SIGN, trouble().problem());
        assertEquals(Question.WHERE_TO, trouble().question());
    }

    @Test
    void blocksThatNothingElseStartsAreTaken() {
        line(ORES, sign(Sign.HERE));
        assertTrue(only().harvests());
        assertEquals(Kind.CARRY, only().kind());
        assertEquals("#c:ores", only().what().matter());
        assertEquals(Sign.HERE, only().place());
        assertTrue(only().block().isEmpty(), "they are what is taken, and not where it goes");
        line(sign(Sign.NETWORK), ORES);
        assertEquals(Sign.NETWORK, only().place());

        polygon(3, ORES, null, null);
        assertEquals(Kind.MOVE, only().kind());
        assertTrue(only().harvests());
        assertEquals(Sign.NETWORK, only().place());
        polygon(3, ORES, sign(Sign.HERE), dots(Sign.AMOUNT, 2));
        assertEquals(new Amount(Unit.EIGHTHS_OF_A_STACK, 2), only().amount(Question.HOW_MANY));

        line(IRON, ORES);
        assertFalse(only().harvests(), "what an item starts goes to the blocks, as always");
        assertTrue(NetworkReading.of(drawing).harvest().isEmpty());
        assertTrue(NetworkReading.of(drawing).filling().isEmpty());
    }

    @Test
    void aHarvestOnlySaysWhatItCanDo() {
        line(ORES, FURNACES);
        assertEquals(Problem.TWO_STARTS, trouble().problem());
        assertTrouble(Problem.TWO_STARTS, 3, 1, ORES, FURNACES, null);
        assertTrouble(Problem.WRONG_SIGN, 3, 1, ORES, dots(Sign.AMOUNT, 2), null);
        assertTrouble(Problem.WRONG_SIGN, 3, 2, ORES, sign(Sign.HERE), dots(Sign.COUNT, 2));
        assertTrouble(Problem.NO_START, 4, 0, ORES, null, null, null);
        assertTrouble(Problem.NO_START, 5, 0, ORES, null, null, null, null);
        for (Mark middle : List.of(sign(Sign.TIME), dots(Sign.IMPULSE, 2))) {
            polygon(3, ORES, null, null);
            mark(Spot.CENTER, middle);
            assertEquals(Problem.NOT_ASKED, trouble().problem(), "a harvest has a corner for its pace");
        }
    }

    @Test
    void aSignalInTheMiddleMakesItWaitForACall() {
        line(sign(Sign.SPARK), sign(Sign.GAZE));
        assertFalse(only().waits());
        mark(Spot.CENTER, sign(Sign.SIGNAL));
        assertTrue(only().waits() && only().shines());
        polygon(4, sign(Sign.HEAT), sign(Sign.HERE), dots(Sign.AMOUNT, 2), null);
        mark(Spot.CENTER, sign(Sign.SIGNAL));
        assertTrue(only().waits() && only().heats());
        polygon(4, sign(Sign.ORDER), sign(Sign.HERE), null, null);
        mark(Spot.CENTER, sign(Sign.SIGNAL));
        assertEquals(Problem.NOT_ASKED, trouble().problem());
    }

    @Test
    void aSecondLinePutsSomethingInTheirPlace() {
        harvestAnd(COBBLE, ORES);
        NetworkReading reading = NetworkReading.of(drawing);
        assertTrue(reading.found());
        assertEquals(Kind.MOVE, reading.harvest().orElseThrow().kind());
        assertEquals("minecraft:cobblestone", reading.filling().orElseThrow().what().matter());
        assertEquals("#c:ores", reading.filling().orElseThrow().block().orElseThrow().matter());

        harvestAnd(COBBLE, FURNACES);
        assertTrue(NetworkReading.of(drawing).filling().isPresent(), "only some of them may be filled");
        harvestAnd(COBBLE, sign(Sign.HERE));
        assertEquals(Problem.HARVEST_ALONE, trouble().problem());
        harvestAnd(item("#c:cobblestones"), ORES);
        assertEquals(Problem.HARVEST_ALONE, trouble().problem(), "a group does not say which one");
        harvestAnd(sign(Sign.ANYTHING), ORES);
        assertEquals(Problem.HARVEST_ALONE, trouble().problem());
        harvestAnd(ORES, sign(Sign.HERE));
        assertEquals(Problem.HARVEST_ALONE, trouble().problem(), "one harvest is enough");
    }

    /** A triangle that takes ores, and a line under it. */
    private void harvestAnd(Mark west, Mark east) {
        polygon(3, ORES, sign(Sign.HERE), null);
        accept(drawing.line(new Spot(-3.0D, 5.0D), new Spot(3.0D, 5.0D), false));
        mark(new Spot(-3.0D, 5.0D), west);
        mark(new Spot(3.0D, 5.0D), east);
    }

    @Test
    void aHexagonOfBlocksTurnsThem() {
        Mark bricks = item("minecraft:stone_bricks");
        Mark stones = new Mark(Spot.CENTER, Sign.BLOCK, 0, "#c:stones");
        polygon(6, bricks, null, null, stones, null, null);
        assertTrue(only().turns() && only().byHand() && !only().harvests());
        assertEquals("minecraft:stone_bricks", only().what().matter());
        assertEquals(Sign.HERE, only().place(), "the bench touches the Anchor");
        assertTrue(NetworkReading.of(drawing).turning().isPresent() && NetworkReading.of(drawing).harvest().isEmpty());
        assertEquals("network.turn", Formula.of(drawing).clauses().getFirst().kind());

        for (int turn = 0; turn < 6; turn++) {
            Mark[] marks = new Mark[6];
            marks[turn] = bricks;
            marks[(turn + 1) % 6] = dots(Sign.AMOUNT, 2);
            marks[(turn + 2) % 6] = FURNACES;
            marks[(turn + 3) % 6] = stones;
            polygon(6, marks);
            assertEquals(new Amount(Unit.EIGHTHS_OF_A_STACK, 2), only().amount(Question.AT_ONCE), "turned " + turn);
            assertEquals(FURNACES.matter(), only().block().orElseThrow().matter(), "a bench farther away");
        }
        polygon(6, IRON, null, sign(Sign.HERE), item("minecraft:raw_iron"), null, null);
        assertFalse(only().turns(), "items are for a machine, as always");
        assertEquals("network.make", Formula.of(drawing).clauses().getFirst().kind());

        assertTrouble(Problem.NOT_ASKED, 6, 4, bricks, null, null, stones, dots(Sign.AMOUNT, 1), null);
        assertTrouble(Problem.NOT_ASKED, 6, 5, bricks, null, null, stones, null, dots(Sign.AMOUNT, 1));
        assertTrouble(Problem.WRONG_SIGN, 6, 1, bricks, dots(Sign.COUNT, 1), null, stones, null, null);
        assertTrouble(Problem.WRONG_SIGN, 6, 2, bricks, null, sign(Sign.NETWORK), stones, null, null);
        assertTrouble(Problem.NO_START, 6, 0, null, null, null, stones, null, null);
        for (Mark middle : List.of(sign(Sign.TIME), dots(Sign.IMPULSE, 2))) {
            polygon(6, bricks, null, null, stones, null, null);
            mark(Spot.CENTER, middle);
            assertEquals(Problem.NOT_ASKED, trouble().problem());
        }
        polygon(6, bricks, null, null, stones, null, null);
        accept(drawing.line(new Spot(-2.0D, 0.0D), new Spot(2.0D, 0.0D), false));
        mark(new Spot(-2.0D, 0.0D), IRON);
        mark(new Spot(2.0D, 0.0D), sign(Sign.HERE));
        assertEquals(Problem.TURN_ALONE, trouble().problem());
    }

    @Test
    void theOtherCirclesAreNotForANetwork() {
        polygon(3, sign(Sign.SELF), sign(Sign.UP), null);
        assertFalse(NetworkReading.of(drawing).speaks());
        assertTrue(CircleReading.of(drawing).found());
        polygon(5, sign(Sign.CREATURES), null, null, null, null);
        mark(Spot.CENTER, sign(Sign.SIGNAL));
        assertFalse(NetworkReading.of(drawing).speaks());
        assertTrue(CircleReading.of(drawing).found());
        mark(Spot.CENTER, sign(Sign.NOTE));
        assertFalse(NetworkReading.of(drawing).speaks());
        assertTrue(CircleReading.of(drawing).notice().isPresent(), "a proof about creatures sends the note to the next Anchor");

        drawing = ChalkDrawing.EMPTY;
        circle(EAST, 1.0D);
        circle(EAST, 2.0D);
        mark(EAST, dots(Sign.GAZE, 6));
        assertFalse(NetworkReading.of(drawing).speaks(), "the hours of the sun, before their line is drawn");
    }

    // ---- flow, blocks and what has no pieces

    @Test
    void theMiddleSaysHowFast() {
        line(IRON, sign(Sign.HERE));
        assertEquals(1, only().times());
        assertEquals(1, only().period());
        mark(Spot.CENTER, dots(Sign.IMPULSE, 3));
        assertEquals(3, only().times());
        mark(Spot.CENTER, dots(Sign.TIME, 5));
        assertEquals(5, only().period());
        mark(Spot.CENTER, sign(Sign.TIME));
        assertEquals(Errand.USUAL_DOTS, only().period(), "without dots it is the usual amount");

        polygon(4, IRON, sign(Sign.HERE), null, dots(Sign.TIME, 2));
        mark(Spot.CENTER, dots(Sign.TIME, 8));
        assertEquals(2, only().period(), "the corner of a stock says more than the middle");
        polygon(4, sign(Sign.ANYTHING), sign(Sign.NETWORK), null, null);
        mark(Spot.CENTER, dots(Sign.TIME, 2));
        assertEquals(Problem.NOT_ASKED, trouble().problem(), "the store does nothing by itself");
    }

    /** Who is there and what the sky does are counted, and nothing else is done with them. */
    @Test
    void aPentagonFeelsWhoIsThereAndTheSky() {
        for (Sign who : new Sign[]{Sign.ROLL, Sign.CREATURES, Sign.FOES}) {
            polygon(5, sign(who), null, sign(Sign.HERE), dots(Sign.AMOUNT, 3), dots(Sign.AMOUNT, 2));
            mark(Spot.CENTER, sign(Sign.SIGNAL));
            assertTrue(only().ofLiving() && !only().readsPlace() && only().place() == Sign.HERE, "" + only());
            polygon(5, sign(who), null, sign(Sign.NETWORK), null, null);
            mark(Spot.CENTER, sign(Sign.NOTE));
            assertEquals(Sign.NETWORK, only().place());
            assertTrouble(Problem.WRONG_SIGN, 5, 1, sign(who), sign(Sign.FULL), sign(Sign.HERE), null, null);
            assertTrouble(Problem.WRONG_SIGN, 5, 3, sign(who), null, sign(Sign.HERE), dots(Sign.COUNT, 2), null);
            assertTrouble(Problem.WRONG_SIGN, 3, 0, sign(who), sign(Sign.HERE), null);
        }
        for (Sign sky : new Sign[]{Sign.LIGHT, Sign.NIGHT, Sign.RAIN, Sign.ORDER}) {
            polygon(5, sign(sky), null, null, null, null);
            mark(Spot.CENTER, sign(Sign.SIGNAL));
            assertTrue(only().readsPlace() && only().place() == Sign.HERE, "the sky is always the one over the drawing");
            assertTrouble(Problem.WRONG_SIGN, 5, 2, sign(sky), null, sign(Sign.NETWORK), null, null);
            assertTrouble(Problem.NOT_ASKED, 5, 3, sign(sky), null, null, dots(Sign.AMOUNT, 3), null);
            if (sky != Sign.ORDER) {
                assertTrouble(Problem.WRONG_SIGN, 4, 0, sign(sky), sign(Sign.HERE), null, null);
            }
        }
        assertTrouble(Problem.WRONG_SIGN, 5, 0, sign(Sign.SELF), null, sign(Sign.HERE), null, null);
        assertTrouble(Problem.WRONG_SIGN, 5, 2, sign(Sign.ROLL), null, FURNACES, null, null);

        // Without a word about a place, a pentagon about creatures is the circle that it always was.
        polygon(5, sign(Sign.FOES), sign(Sign.COUNT), null, null, null);
        mark(Spot.CENTER, sign(Sign.NOTE));
        assertFalse(NetworkReading.of(drawing).speaks());
        assertTrue(CircleReading.of(drawing).found());

        polygon(3, sign(Sign.WORKING), sign(Sign.HERE), null);
        figure(Spot.CENTER.at(5.0D, TURN * 2.0D / 3.0D), 5, 2.0D, sign(Sign.NIGHT), null, null, null, null);
        assertTrue(only().answer(Question.HOW_MANY) instanceof Answer.Inner inner && inner.count().readsPlace(), "" + only());
    }

    @Test
    void hereInTheMiddlePicksUpFromTheFloor() {
        polygon(3, sign(Sign.ANYTHING), null, null);
        circle(Spot.CENTER, 6.0D);
        assertFalse(only().gathers());
        mark(Spot.CENTER, sign(Sign.HERE));
        assertTrue(only().gathers() && only().place() == Sign.NETWORK && only().times() == 1 && only().period() == 1);
        assertEquals(6.0D, NetworkReading.of(drawing).until(), 1.0E-6D);
        mark(Spot.CENTER.at(5.0D, TURN / 3.0D), sign(Sign.HERE));
        assertEquals(Problem.NOT_ASKED, trouble().problem(), "what lies on the floor only goes to the network");

        polygon(3, IRON, sign(Sign.NETWORK), dots(Sign.AMOUNT, 8));
        mark(Spot.CENTER, sign(Sign.HERE));
        assertEquals(Problem.NO_RING, trouble().problem(), "nobody could tell how far");
        circle(Spot.CENTER, 6.0D);
        assertTrue(only().gathers());

        polygon(3, sign(Sign.LIQUID), null, null);
        circle(Spot.CENTER, 6.0D);
        mark(Spot.CENTER, sign(Sign.HERE));
        assertEquals(Problem.NOT_ASKED, trouble().problem(), "a liquid does not lie on a floor");
        polygon(4, IRON, sign(Sign.HERE), null, null);
        circle(Spot.CENTER, 6.0D);
        mark(Spot.CENTER, sign(Sign.HERE));
        assertEquals(Problem.NOT_ASKED, trouble().problem());
    }

    @Test
    void aNameInTheMiddleRulesTheFlow() {
        line(IRON, sign(Sign.HERE));
        mark(Spot.CENTER, sign(Sign.TIME));
        star(Spot.CENTER, new Shape(5, 2), 1.0D, 0.0D);
        assertTrue(only().pace() instanceof Errand.Answer.Named);
        assertEquals(1, only().period());
    }

    @Test
    void someFiguresChangeABlock() {
        line(sign(Sign.SIGNAL), sign(Sign.HERE));
        assertTrue(only().writes());
        polygon(3, sign(Sign.WORKING), sign(Sign.HERE), dots(Sign.AMOUNT, 2));
        assertTrue(only().writes());
        mark(Spot.CENTER, dots(Sign.IMPULSE, 2));
        assertEquals(Problem.NOT_ASKED, trouble().problem());
        polygon(3, sign(Sign.SIGNAL), sign(Sign.NETWORK), null);
        assertEquals(Question.WHERE_TO, trouble().question(), "a network has no redstone of its own");
        polygon(5, sign(Sign.SIGNAL), sign(Sign.COUNT), sign(Sign.HERE), null, null);
        mark(Spot.CENTER, sign(Sign.NOTE));
        assertEquals(Kind.COUNT, only().kind());
        assertFalse(only().writes(), "a count only reads");
        polygon(4, sign(Sign.SIGNAL), sign(Sign.HERE), null, null);
        assertEquals(Problem.WRONG_SIGN, trouble().problem());
    }

    @Test
    void aLiquidMayHaveAName() {
        line(new Mark(Spot.CENTER, Sign.LIQUID, 0, "minecraft:lava"), sign(Sign.HERE));
        assertEquals("minecraft:lava", only().what().matter());
        for (Sign sign : new Sign[]{Sign.LIQUID, Sign.SPARK, Sign.REMAINDER}) {
            line(sign(sign), sign(Sign.HERE));
            assertEquals(sign, only().what().sign());
        }
    }

    // ---- judgements

    @Test
    void whereTheSymbolStandsIsTheOperation() {
        assertEquals(List.of(true, true), place(Spot.CENTER));
        assertEquals(List.of(true, false), place(new Spot(-4.0D, 0.0D)));
        assertEquals(List.of(false, true), place(new Spot(4.0D, 0.0D)));
        assertEquals(List.of(false, false), place(new Spot(0.0D, 6.0D)));
    }

    private List<Boolean> place(Spot spot) {
        twoCircles();
        circle(Spot.CENTER, 8.0D);
        mark(new Spot(-2.0D, 0.0D), IRON);
        mark(new Spot(2.0D, 0.0D), new Mark(Spot.CENTER, Sign.MATTER, 8, "minecraft:coal"));
        assertTrue(drawing.markSpots().stream().anyMatch(spot::same), "a symbol can be put at " + spot);
        mark(spot, sign(Sign.SIGNAL));
        Judgement judgement = judgement();
        assertEquals(List.of(new Judgement.Source.Stored(at(-2.0D, IRON), 0),
                new Judgement.Source.Stored(new Mark(new Spot(2.0D, 0.0D), Sign.MATTER, 8, "minecraft:coal"), 8)),
                judgement.conditions().stream().map(Judgement.Condition::source).toList());
        return judgement.outcomes().getFirst().inside();
    }

    @Test
    void threeCirclesHaveEightPlacesAndEachIsOneAnswer() {
        List<Spot> places = List.of(Spot.CENTER, new Spot(0.0D, 2.0D), new Spot(-2.0D, -2.0D), new Spot(2.0D, -2.0D),
                new Spot(-5.0D, 0.0D), new Spot(5.0D, 0.0D), new Spot(0.0D, -5.0D), new Spot(0.0D, 6.0D));
        Set<List<Boolean>> found = new HashSet<>();
        for (Spot place : places) {
            drawing = ChalkDrawing.EMPTY;
            circle(WEST, 4.0D);
            circle(EAST, 4.0D);
            circle(new Spot(0.0D, -3.0D), 4.0D);
            circle(Spot.CENTER, 8.0D);
            mark(place, sign(Sign.NOTE));
            Judgement judgement = judgement();
            List<Boolean> inside = judgement.outcomes().getFirst().inside();
            found.add(inside);
            for (int state = 0; state < 8; state++) {
                List<Integer> values = List.of((state & 1) * 8, (state >> 1 & 1) * 8, (state >> 2 & 1) * 8);
                boolean same = values.equals(inside.stream().map(in -> in ? 8 : 0).toList());
                assertEquals(Map.of(new Result.Note(), same ? 8 : 0), judgement.judge(values));
            }
        }
        assertEquals(8, found.size());
    }

    @Test
    void severalSymbolsAskForAnyOfTheirPlaces() {
        twoCircles();
        mark(new Spot(-4.0D, 0.0D), sign(Sign.SIGNAL));
        mark(new Spot(4.0D, 0.0D), sign(Sign.SIGNAL));
        mark(Spot.CENTER, sign(Sign.NOTE));
        Judgement judgement = judgement();
        assertEquals(new Judgement.Source.Wire(), judgement.conditions().getFirst().source());
        assertEquals(new Spot(-4.0D, 0.0D), judgement.outcomes().getFirst().spot(), "a wire starts at its symbol");
        assertEquals(Map.of(new Result.Signal(), 8, new Result.Note(), 0), judgement.judge(List.of(8, 0)));
        assertEquals(Map.of(new Result.Signal(), 0, new Result.Note(), 8), judgement.judge(List.of(8, 8)));
        assertEquals(Map.of(new Result.Signal(), 5, new Result.Note(), 3), judgement.judge(List.of(6, 3)));
    }

    @Test
    void aFarmStopsWhenTheStoreIsFull() {
        circle(new Spot(-3.0D, 0.0D), 2.0D);
        circle(Spot.CENTER, 8.0D);
        mark(new Spot(-3.0D, 0.0D), new Mark(Spot.CENTER, Sign.MATTER, 8, "minecraft:iron_ingot"));
        mark(Spot.CENTER, sign(Sign.SIGNAL));
        Judgement judgement = judgement();
        int goal = 8 * 64;
        for (int count = 0; count <= goal + 64; count++) {
            boolean works = judgement.judge(List.of(Judgement.value(count, goal))).get(new Result.Signal()) > 0;
            assertEquals(count < goal, works, "with " + count);
        }
        assertEquals(7, Judgement.value(Long.MAX_VALUE / 2 - 1, Long.MAX_VALUE / 2));
        assertEquals(8, Judgement.value(1, 1));
    }

    @Test
    void aNoteThatComesBackRemembers() {
        circle(WEST, 4.0D);
        circle(EAST, 4.0D);
        circle(new Spot(0.0D, -3.0D), 4.0D);
        circle(Spot.CENTER, 8.0D);
        // West sets, east clears, north is the note of the beat before. Kept without clearing, or set in any way.
        for (Spot place : List.of(Spot.CENTER, new Spot(0.0D, 2.0D), new Spot(-2.0D, -2.0D), new Spot(-5.0D, 0.0D), new Spot(0.0D, -5.0D))) {
            mark(place, sign(Sign.NOTE));
        }
        Judgement judgement = judgement();
        int note = 0;
        StringBuilder beats = new StringBuilder();
        for (int[] beat : new int[][]{{0, 0}, {8, 0}, {0, 0}, {0, 0}, {0, 8}, {0, 0}}) {
            note = judgement.judge(List.of(beat[0], beat[1], note)).get(new Result.Note());
            beats.append(note);
        }
        assertEquals("088800", beats.toString());
    }

    @Test
    void aJudgementTakesNames() {
        circle(WEST, 2.5D);
        mark(WEST, sign(Sign.TIME));
        star(WEST, new Shape(5, 2), 1.5D, 0.0D);
        mark(EAST, sign(Sign.WAVE));
        star(EAST, new Shape(5, 2), 1.5D, 0.0D);
        circle(Spot.CENTER, 8.0D);
        Judgement judgement = judgement();
        assertEquals(new Judgement.Source.Named(new Seal(new Shape(5, 2), Sign.TIME, "")), judgement.conditions().getFirst().source());
        assertEquals(new Result.Named(new Seal(new Shape(5, 2), Sign.WAVE, "")), judgement.outcomes().getFirst().result());
    }

    @Test
    void whatCannotBeJudgedSaysWhere() {
        twoCircles();
        mark(new Spot(0.0D, 6.0D), sign(Sign.SIGNAL));
        assertEquals(Problem.NO_OUTSIDE, trouble().problem());
        circle(Spot.CENTER, 8.0D);
        assertNull(NetworkReading.of(drawing).trouble());
        circle(Spot.CENTER, 7.0D);
        assertEquals(Problem.TOO_MANY_CIRCLES, trouble().problem());

        twoCircles();
        mark(new Spot(6.0D, 0.0D), sign(Sign.SIGNAL));
        assertEquals(Problem.ON_THE_EDGE, trouble().problem());
        twoCircles();
        mark(new Spot(2.0D, 0.0D), sign(Sign.HERE));
        assertEquals(Problem.WRONG_SIGN, trouble().problem());
        twoCircles();
        mark(new Spot(2.0D, 0.0D), IRON);
        assertEquals(Problem.NO_RESULT, trouble().problem());
        mark(Spot.CENTER, sign(Sign.UP));
        assertEquals(Problem.LOOSE_SIGN, trouble().problem());
        twoCircles();
        circle(new Spot(0.0D, 3.0D), 3.0D);
        circle(new Spot(0.0D, -3.0D), 3.0D);
        mark(Spot.CENTER, sign(Sign.SIGNAL));
        assertEquals(Problem.TOO_MANY_CONDITIONS, trouble().problem());
    }

    // ---- drawing

    // ---- the disc

    @Test
    void aDiscSaysHowMuchOrderToBuy() {
        for (int turn = 0; turn < 8; turn++) {
            for (int eighths = 1; eighths < 8; eighths++) {
                disc(turn, item("#c:raw_materials"), turn + 8 - eighths, sign(Sign.ENTROPY));
                assertEquals(Kind.PART, only().kind());
                assertEquals("#c:raw_materials", only().what().matter());
                assertEquals(eighths, only().order(), "the slice goes clockwise from its own ray, turned " + turn);
                assertEquals(Sign.NETWORK, only().place());
                assertTrue(only().block().isEmpty() && !only().harvests() && !only().turns() && !only().stores() && !only().writes());
            }
        }
        Formula.Clause clause = Formula.of(drawing).clauses().getFirst();
        assertEquals("network.part", clause.kind());
        assertEquals(List.of("what", "order"), clause.pieces().stream().map(Formula.Piece::question).toList());
    }

    @Test
    void aDiscSaysWhatIsWrongWithIt() {
        disc(0, IRON, 4, sign(Sign.ENTROPY));
        circle(Spot.CENTER, 3.0D);
        assertEquals(Problem.TOO_MANY_CIRCLES, trouble().problem());

        drawing = ChalkDrawing.EMPTY;
        accept(drawing.line(Spot.CENTER, ray(0), false));
        mark(Spot.CENTER, sign(Sign.SPLIT));
        mark(ray(0), IRON);
        assertEquals(Problem.NO_RIM, trouble().problem());

        circle(Spot.CENTER, 5.0D);
        assertEquals(Problem.TWO_RAYS, trouble().problem());
        mark(ray(2), sign(Sign.ENTROPY));
        assertEquals(Problem.NO_RAY, trouble().problem());
        accept(drawing.line(Spot.CENTER, ray(2), false));
        assertEquals(6, only().order());
        accept(drawing.line(Spot.CENTER, ray(5), false));
        assertEquals(Problem.EMPTY_RAY, trouble().problem());
        mark(ray(5), COAL);
        assertEquals(Problem.TWO_RAYS, trouble().problem(), "a third ray waits for the mixtures");

        disc(0, IRON, 3, IRON);
        assertEquals(Problem.TWO_RAYS, trouble().problem());
        disc(0, item(""), 3, sign(Sign.ENTROPY));
        assertEquals(Problem.NO_ITEM, trouble().problem());

        drawing = ChalkDrawing.EMPTY;
        circle(Spot.CENTER, 5.0D);
        Spot crooked = Spot.CENTER.at(5.0D, TURN / 6.0D);
        accept(drawing.line(Spot.CENTER, crooked, false));
        accept(drawing.line(Spot.CENTER, ray(4), false));
        mark(Spot.CENTER, sign(Sign.SPLIT));
        mark(crooked, IRON);
        mark(ray(4), sign(Sign.ENTROPY));
        assertEquals(Problem.NOT_AN_EIGHTH, trouble().problem());
    }

    @Test
    void aDiscThatJoinsIsAMixture() {
        disc(1, IRON, 4, COAL);
        accept(drawing.line(Spot.CENTER, ray(6), false));
        mark(ray(6), IRON);
        mark(Spot.CENTER, sign(Sign.JOIN));
        assertFalse(NetworkReading.of(drawing).speaks(), "no network melts anything");
        assertFalse(CircleReading.of(drawing).speaks());
        assertEquals(List.of(3, 2, 3), AlloyDisc.of(drawing).orElseThrow().parts().stream().map(AlloyDisc.Part::eighths).toList());
        mark(ray(6), sign(Sign.ENTROPY));
        assertEquals(Problem.ONLY_MATTER, trouble().problem());
        assertTrue(AlloyDisc.of(drawing).isEmpty());
    }

    @Test
    void aPentagonMeasuresAMixture() {
        polygon(5, sign(Sign.ANYTHING), sign(Sign.ENTROPY), null, null, dots(Sign.AMOUNT, 2));
        mark(Spot.CENTER, sign(Sign.SIGNAL));
        assertEquals(Sign.ENTROPY, only().measure());
        assertTrouble(Problem.NOT_ASKED, 5, 3, sign(Sign.ANYTHING), sign(Sign.ENTROPY), null, dots(Sign.AMOUNT, 2), null);
        assertTrouble(Problem.WRONG_SIGN, 5, 0, sign(Sign.SPARK), sign(Sign.ENTROPY), null, null, null);
    }

    private void disc(int first, Mark one, int second, Mark other) {
        drawing = ChalkDrawing.EMPTY;
        circle(Spot.CENTER, 5.0D);
        accept(drawing.line(Spot.CENTER, ray(first), false));
        accept(drawing.line(Spot.CENTER, ray(second), false));
        mark(Spot.CENTER, sign(Sign.SPLIT));
        mark(ray(first), one);
        mark(ray(second), other);
    }

    private static Spot ray(int eighth) {
        return Spot.CENTER.at(5.0D, TURN * (eighth % 8) / 8.0D);
    }

    private Judgement judgement() {
        NetworkReading reading = NetworkReading.of(drawing);
        assertNull(reading.trouble());
        assertTrue(reading.errands().isEmpty());
        return reading.judgement().orElseThrow();
    }

    private Errand only() {
        NetworkReading reading = NetworkReading.of(drawing);
        assertNull(reading.trouble());
        assertEquals(1, reading.errands().size());
        assertTrue(reading.judgement().isEmpty());
        return reading.errands().getFirst();
    }

    private NetworkReading.Trouble trouble() {
        NetworkReading reading = NetworkReading.of(drawing);
        assertTrue(reading.speaks() && !reading.found(), "" + reading);
        return reading.trouble();
    }

    private void assertTrouble(Problem problem, int corners, int corner, Mark... marks) {
        polygon(corners, marks);
        if (corners == 5) {
            mark(Spot.CENTER, sign(Sign.SIGNAL));
        }
        assertEquals(problem, trouble().problem());
        assertTrue(trouble().spot().same(Spot.CENTER.at(5.0D, TURN * corner / corners)), problem + " at " + trouble().spot());
    }

    private Seal seal(double radius, double first, Shape shape, Sign sign) {
        drawing = ChalkDrawing.EMPTY;
        mark(EAST, sign(sign));
        star(EAST, shape, radius, first);
        return Seal.of(drawing, drawing.marks().getFirst()).orElseThrow();
    }

    private void twoCircles() {
        drawing = ChalkDrawing.EMPTY;
        circle(new Spot(-2.0D, 0.0D), 4.0D);
        circle(new Spot(2.0D, 0.0D), 4.0D);
    }

    private void line(Mark west, Mark east) {
        drawing = ChalkDrawing.EMPTY;
        accept(drawing.line(WEST, EAST, false));
        mark(WEST, west);
        mark(EAST, east);
    }

    private void polygon(int corners, Mark... marks) {
        drawing = ChalkDrawing.EMPTY;
        figure(Spot.CENTER, corners, 5.0D, 0.0D, marks);
    }

    private void figure(Spot center, int corners, double radius, Mark... marks) {
        figure(center, corners, radius, 0.0D, marks);
    }

    private void figure(Spot center, int corners, double radius, double first, Mark... marks) {
        star(center, new Shape(corners, 1), radius, first);
        for (int i = 0; i < corners; i++) {
            if (marks[i] != null) {
                mark(center.at(radius, first + TURN * i / corners), marks[i]);
            }
        }
    }

    private void star(Spot center, Shape shape, double radius, double first) {
        accept(drawing.figure(shape, center, center.at(radius, first), false, ChalkColor.WHITE));
    }

    private void circle(Spot center, double radius) {
        accept(drawing.circle(center, center.at(radius, 0.0D), false));
    }

    private void mark(Spot spot, Mark mark) {
        accept(drawing.mark(new Mark(spot, mark.sign(), mark.dots(), mark.matter())));
    }

    private void accept(ChalkDrawing.Drawn drawn) {
        assertNull(drawn.problem());
        drawing = drawn.drawing();
    }

    private static Mark at(double x, Mark mark) {
        return new Mark(new Spot(x, 0.0D), mark.sign(), mark.dots(), mark.matter());
    }

    private static Mark item(String matter) {
        return new Mark(Spot.CENTER, Sign.MATTER, 0, matter);
    }

    private static Mark sign(Sign sign) {
        return new Mark(Spot.CENTER, sign, 0);
    }

    private static Mark dots(Sign sign, int dots) {
        return new Mark(Spot.CENTER, sign, dots);
    }
}
