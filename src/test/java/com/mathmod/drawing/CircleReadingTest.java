package com.mathmod.drawing;

import com.mathmod.drawing.CircleReading.Frame;
import com.mathmod.drawing.CircleReading.Problem;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.Phrase.Question;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The circles of the manual, and what goes wrong in the ones that say nothing. */
class CircleReadingTest {
    private static final double SIXTH = Math.PI / 3.0D;
    private ChalkDrawing drawing = ChalkDrawing.EMPTY;

    @Test
    void theSweepIsReadFromTheOutsideIn() {
        circle(6.0D);
        polygon(Spot.CENTER, 6, 1, 6.0D, 0.0D);
        polygon(Spot.CENTER, 3, 1, 4.0D, 0.0D);
        signs(Spot.CENTER, 3, 4.0D, 0.0D, sign(Sign.CREATURES), sign(Sign.STEP), dots(Sign.IMPULSE, 7));
        CircleReading reading = CircleReading.of(drawing);
        assertNull(reading.trouble());
        assertEquals(6.0D, reading.until(), 1.0E-6D);
        assertEquals(0.0D, reading.from(), 1.0E-6D);
        assertEquals(List.of(new Frame(6, 1)), reading.frames());
        assertEquals(List.of(new Phrase(Kind.PUSH, Spot.CENTER, List.of(symbol(Sign.CREATURES, 0), symbol(Sign.STEP, 0), symbol(Sign.IMPULSE, 7)), null)),
                reading.phrases());
    }

    @Test
    void aPhraseStartsAtTheCornerThatSaysWho() {
        for (int turn = 0; turn < 3; turn++) {
            drawing = ChalkDrawing.EMPTY;
            polygon(Spot.CENTER, 3, 1, 4.0D, 0.0D);
            Mark[] marks = new Mark[3];
            marks[turn] = sign(Sign.SELF);
            marks[(turn + 1) % 3] = sign(Sign.UP);
            signs(Spot.CENTER, 3, 4.0D, 0.0D, marks);
            Phrase phrase = CircleReading.of(drawing).phrases().getFirst();
            assertEquals(symbol(Sign.UP, 0), phrase.answer(Question.WHERE));
            assertEquals(new Answer.Usual(), phrase.answer(Question.HOW_MUCH), "an empty corner is the usual answer");
        }
    }

    @Test
    void whatAPlaceIsLikeStandsWhereANumberIsAsked() {
        for (Sign place : Sign.values()) {
            if (!place.ofPlace()) {
                continue;
            }
            for (Sign who : List.of(Sign.SELF, Sign.CREATURES)) {
                drawing = ChalkDrawing.EMPTY;
                triangle(sign(who), null, sign(place));
                CircleReading reading = CircleReading.of(drawing);
                assertTrue(reading.found(), place + ": " + reading);
                assertEquals(java.util.Optional.of(new PlaceRead(place)), reading.phrases().getFirst().reading(Question.HOW_MUCH));
                assertEquals(who, reading.phrases().getFirst().who(), "the reading starts nothing");
                assertTrue(!NetworkReading.of(drawing).speaks(), "no network says this");
                assertEquals(1, ChalkFunction.of(drawing).orElseThrow().phrases().size());
                mark(Spot.CENTER, sign(Sign.NOTE));
                assertTrue(!NetworkReading.of(drawing).speaks() && CircleReading.of(drawing).notice().isPresent(), "it can tell others");
            }
            drawing = ChalkDrawing.EMPTY;
            polygon(Spot.CENTER, 4, 1, 4.0D, 0.0D);
            signs(Spot.CENTER, 4, 4.0D, 0.0D, sign(Sign.CREATURES), sign(Sign.HEAL), sign(place), null);
            assertTrue(CircleReading.of(drawing).found() && !NetworkReading.of(drawing).speaks(), place + " as a level");
            drawing = ChalkDrawing.EMPTY;
            triangle(sign(Sign.SELF), sign(place), null);
            assertEquals(Problem.WRONG_SIGN, trouble().problem(), "it is no direction");
            drawing = ChalkDrawing.EMPTY;
            polygon(Spot.CENTER, 5, 1, 4.0D, 0.0D);
            signs(Spot.CENTER, 5, 4.0D, 0.0D, sign(place), null, null, null, null);
            mark(Spot.CENTER, sign(Sign.SIGNAL));
            assertTrue(NetworkReading.of(drawing).found() && NetworkReading.of(drawing).errands().getFirst().readsPlace(), place + " alone in a pentagon is a value of a network");
        }
    }

    @Test
    void twoEqualFiguresThatCrossAreTwoPhrases() {
        polygon(Spot.CENTER, 3, 1, 4.5D, 0.0D);
        polygon(Spot.CENTER, 3, 1, 4.5D, SIXTH);
        signs(Spot.CENTER, 3, 4.5D, 0.0D, sign(Sign.SELF), sign(Sign.GAZE), dots(Sign.IMPULSE, 3));
        signs(Spot.CENTER, 3, 4.5D, SIXTH, sign(Sign.SELF), sign(Sign.UP), dots(Sign.IMPULSE, 2));
        CircleReading reading = CircleReading.of(drawing);
        assertTrue(reading.found() && reading.frames().isEmpty(), "a hexagram with symbols is no frame: " + reading);
        assertEquals(List.of(symbol(Sign.GAZE, 0), symbol(Sign.UP, 0)),
                reading.phrases().stream().map(phrase -> phrase.answer(Question.WHERE)).toList());
    }

    @Test
    void emptyFiguresAreFrames() {
        polygon(Spot.CENTER, 5, 2, 6.0D, 0.0D);
        polygon(Spot.CENTER, 4, 1, 5.0D, 0.0D);
        polygon(Spot.CENTER, 4, 1, 5.0D, Math.PI / 4.0D);
        polygon(Spot.CENTER, 3, 1, 3.0D, 0.0D);
        signs(Spot.CENTER, 3, 3.0D, 0.0D, sign(Sign.SELF), sign(Sign.GAZE), null);
        assertEquals(List.of(new Frame(5, 2), new Frame(4, 1), new Frame(4, 1)), CircleReading.of(drawing).frames());

        drawing = ChalkDrawing.EMPTY;
        polygon(Spot.CENTER, 5, 1, 4.0D, 0.0D);
        polygon(Spot.CENTER, 5, 2, 4.0D, 0.0D);
        signs(Spot.CENTER, 5, 4.0D, 0.0D, sign(Sign.ORE), sign(Sign.PLACE), sign(Sign.SPLIT), dots(Sign.COUNT, 8), null);
        mark(Spot.CENTER, sign(Sign.FLAG));
        CircleReading both = CircleReading.of(drawing);
        assertEquals(List.of(new Frame(5, 2)), both.frames(), "on the same corners the polygon speaks and the star turns");
        assertEquals(1, both.phrases().size());
        assertEquals(Sign.FLAG, both.phrases().getFirst().becomes());
    }

    @Test
    void aLineBetweenTwoSymbolsCarries() {
        Spot west = new Spot(-3.0D, 0.0D);
        Spot east = new Spot(3.0D, 0.0D);
        line(west, east);
        mark(west, dots(Sign.GAZE, 6));
        mark(east, sign(Sign.SELF));
        CircleReading reading = CircleReading.of(drawing);
        assertEquals(1, reading.phrases().size());
        assertEquals(Kind.CARRY, reading.phrases().getFirst().kind());
        assertEquals(List.of(symbol(Sign.SELF, 0), symbol(Sign.GAZE, 6)), reading.phrases().getFirst().answers());
    }

    @Test
    void aLineTakesSealedBlocksAndNothingElseIsSealed() {
        Spot from = new Spot(0.0D, 2.0D);
        Spot to = new Spot(0.0D, -2.0D);
        line(from, to);
        circle(5.0D);
        mark(from, new Mark(from, Sign.SEALED, 0));
        mark(to, new Mark(to, Sign.GAZE, 3));
        CircleReading reading = CircleReading.of(drawing);
        assertTrue(reading.found() && reading.phrases().getFirst().carriesSealed(), "" + reading);
        assertEquals(5.0D, reading.until(), "the circle says which blocks");
        assertState(Problem.WRONG_TARGET, 1, Sign.CREATURES, Sign.SEALED, null, null);
    }

    private void seals(String block, Mark level, Mark howLong) {
        drawing = ChalkDrawing.EMPTY;
        polygon(Spot.CENTER, 4, 1, 3.0D, 0.0D);
        signs(Spot.CENTER, 4, 3.0D, 0.0D, new Mark(Spot.CENTER, Sign.BLOCK, 0, block), sign(Sign.SEALED), level, howLong);
    }

    /** A block elsewhere is a place of a network. The seal beside it makes it the blocks of a circle. */
    @Test
    void aSquareWithTheSealSaysWhichBlocksItCloses() {
        seals("minecraft:barrel", null, null);
        CircleReading reading = CircleReading.of(drawing);
        assertTrue(reading.found() && !NetworkReading.of(drawing).speaks(), "" + reading);
        Phrase phrase = reading.phrases().getFirst();
        assertTrue(phrase.sealsBlocks() && phrase.whoMark().equals(new Mark(Spot.CENTER, Sign.BLOCK, 0, "minecraft:barrel")), "" + phrase);
        circle(6.0D);
        circle(4.0D);
        reading = CircleReading.of(drawing);
        assertEquals(6.0D, reading.until(), "the circle says how far");
        assertEquals(4.0D, reading.from());
        mark(Spot.CENTER, sign(Sign.NOTE));
        assertTrue(CircleReading.of(drawing).notice().isPresent() && !NetworkReading.of(drawing).speaks(), "the next Anchors may be told");

        seals("", null, null);
        assertTrouble(Problem.NO_BLOCK, Spot.CENTER.at(3.0D, 0.0D));
        seals("minecraft:barrel", dots(Sign.AMOUNT, 4), null);
        assertTrouble(Problem.NOT_ASKED, Spot.CENTER.at(3.0D, Math.PI));
        seals("minecraft:barrel", null, dots(Sign.TIME, 4));
        assertTrouble(Problem.NOT_ASKED, Spot.CENTER.at(3.0D, Math.PI * 1.5D));
        assertState(Problem.WRONG_TARGET, 1, Sign.SELF, Sign.SEALED, null, null);

        seals("minecraft:barrel", null, null);
        polygon(Spot.CENTER, 3, 1, 6.0D, 0.0D);
        signs(Spot.CENTER, 3, 6.0D, 0.0D, sign(Sign.SELF), sign(Sign.UP), null);
        assertEquals(Problem.ALONE, trouble().problem(), "it takes the whole circle");
    }

    @Test
    void aBlockWithoutTheSealIsStillOfTheNetwork() {
        drawing = ChalkDrawing.EMPTY;
        polygon(Spot.CENTER, 4, 1, 3.0D, 0.0D);
        signs(Spot.CENTER, 4, 3.0D, 0.0D, new Mark(Spot.CENTER, Sign.BLOCK, 0, "minecraft:barrel"), sign(Sign.SWIFTNESS), null, null);
        CircleReading reading = CircleReading.of(drawing);
        assertTrue(!reading.found(), "nothing but the seal is given to blocks: " + reading);
    }

    @Test
    void aWaveIsGatheredBetweenItsTwoCircles() {
        polygon(Spot.CENTER, 3, 1, 5.0D, 0.0D);
        Spot corner = Spot.CENTER.at(5.0D, SIXTH * 4.0D);
        signs(Spot.CENTER, 3, 5.0D, 0.0D, sign(Sign.SELF), sign(Sign.UP), dots(Sign.WAVE, 4));
        assertEquals(Problem.NO_LIMITS, trouble().problem());
        accept(drawing.circle(corner, corner.at(1.0D, 0.0D), false));
        accept(drawing.circle(corner, corner.at(2.0D, 0.0D), false));
        mark(corner.at(1.0D, 1.0D), sign(Sign.TURN_0));
        mark(corner.at(2.0D, 1.0D), sign(Sign.TURN_2));
        assertEquals(new Answer.Gathered(4, 0, 2), CircleReading.of(drawing).phrases().getFirst().answer(Question.HOW_MUCH));
    }

    @Test
    void aGazeBetweenTwoTurnsAsksForTwoHours() {
        Spot east = Spot.CENTER.at(4.0D, 0.0D);
        ChalkDrawing line = gaze(Sign.SELF, east);
        assertEquals(new Answer.Gathered(6, 1, 3), hours(line, east, Sign.TURN_1, Sign.TURN_3).phrases().getFirst().answer(Question.HOW_FAR));
        assertEquals(6, hours(line, east, Sign.TURN_1, Sign.TURN_2).phrases().getFirst().dots(Question.HOW_FAR, 4));
        assertEquals(Problem.NO_HOURS, hours(line, east, Sign.TURN_0, Sign.TURN_2).trouble().problem(), "no shadow ends as the sun rises");
        assertEquals(Problem.NO_HOURS, hours(line, east, Sign.TURN_2, Sign.TURN_4).trouble().problem());
        assertEquals(Problem.NO_HOURS, hours(line, east, Sign.TURN_3, Sign.TURN_1).trouble().problem(), "the inner circle comes first");
        assertEquals(Problem.NO_HOURS, hours(line, east, Sign.TURN_2).trouble().problem(), "one hour measures nothing");
        assertEquals(symbol(Sign.GAZE, 6), hours(line, east).phrases().getFirst().answer(Question.HOW_FAR), "circles alone say nothing here");
        assertEquals(Problem.LOOSE_SIGN, hours(gaze(Sign.FLAG, east), east, Sign.TURN_1, Sign.TURN_3).trouble().problem());
    }

    private ChalkDrawing gaze(Sign who, Spot far) {
        drawing = ChalkDrawing.EMPTY;
        accept(drawing.line(far.at(4.0D, Math.PI), far, false));
        mark(far.at(4.0D, Math.PI), sign(who));
        mark(far, dots(Sign.GAZE, 6));
        return drawing;
    }

    /** @param turns those of the circles around a corner, from the inside out */
    private CircleReading hours(ChalkDrawing line, Spot corner, Sign... turns) {
        drawing = line;
        for (int circle = 1; circle <= 2; circle++) {
            accept(drawing.circle(corner, corner.at(circle, 0.0D), false));
            if (circle <= turns.length) {
                mark(corner.at(circle, 1.0D), sign(turns[circle - 1]));
            }
        }
        return CircleReading.of(drawing);
    }

    @Test
    void aSmallerFigureStandsWhereASymbolWould() {
        polygon(Spot.CENTER, 3, 1, 5.0D, 0.0D);
        Spot corner = Spot.CENTER.at(5.0D, SIXTH * 4.0D);
        signs(Spot.CENTER, 3, 5.0D, 0.0D, sign(Sign.SELF), sign(Sign.UP), null);
        polygon(corner, 5, 1, 2.0D, 0.0D);
        signs(corner, 5, 2.0D, 0.0D, sign(Sign.CREATURES), sign(Sign.SPEED), sign(Sign.SPLIT), null, null);
        CircleReading reading = CircleReading.of(drawing);
        assertNull(reading.trouble());
        assertTrue(reading.phrases().getFirst().answer(Question.HOW_MUCH) instanceof Answer.Inner inner
                && inner.phrase().kind() == Kind.MEASURE && inner.phrase().answer(Question.WHAT).equals(symbol(Sign.CREATURES, 0)), "" + reading);
    }

    @Test
    void whatCannotBeReadSaysWhere() {
        assertTrue(!CircleReading.of(drawing).speaks());
        polygon(Spot.CENTER, 6, 1, 4.0D, 0.0D);
        assertTrue(!CircleReading.of(drawing).speaks(), "a figure alone says nothing, and is no mistake");
        mark(Spot.CENTER.at(4.0D, 0.0D), sign(Sign.SELF));
        assertEquals(new CircleReading.Trouble(Problem.LOOSE_SIGN, Spot.CENTER.at(4.0D, 0.0D), null), trouble());

        triangle(sign(Sign.UP), null, null);
        assertEquals(Problem.NO_START, trouble().problem());
        triangle(sign(Sign.SELF), sign(Sign.CREATURES), null);
        assertEquals(Problem.TWO_STARTS, trouble().problem());
        triangle(sign(Sign.SELF), sign(Sign.TIME), null);
        assertEquals(Problem.WRONG_SIGN, trouble().problem());
        assertEquals(Question.WHERE, trouble().question());
        assertTrue(trouble().spot().same(Spot.CENTER.at(4.0D, SIXTH * 2.0D)));
        triangle(sign(Sign.SELF), sign(Sign.STEP), null);
        assertEquals(Problem.NO_FRAME, trouble().problem());
        triangle(sign(Sign.SELF), sign(Sign.UP), null);
        mark(Spot.CENTER, sign(Sign.FLAG));
        assertEquals(Problem.LOOSE_SIGN, trouble().problem());

        drawing = ChalkDrawing.EMPTY;
        polygon(Spot.CENTER, 4, 1, 4.0D, 0.0D);
        signs(Spot.CENTER, 4, 4.0D, 0.0D, sign(Sign.SELF), null, null, null);
        assertEquals(new CircleReading.Trouble(Problem.EMPTY_CORNER, Spot.CENTER.at(4.0D, Math.PI / 2.0D), Question.STATE), trouble());
        drawing = ChalkDrawing.EMPTY;
        polygon(Spot.CENTER, 5, 1, 4.0D, 0.0D);
        signs(Spot.CENTER, 5, 4.0D, 0.0D, sign(Sign.ORE), sign(Sign.PLACE), null, null, null);
        assertEquals(Problem.NO_RESULT, trouble().problem());
        triangle(sign(Sign.SELF), null, null);
        for (double radius = 5.0D; radius < 8.0D; radius++) {
            circle(radius);
        }
        assertEquals(Problem.TOO_MANY_CIRCLES, trouble().problem());
    }

    @Test
    void whatMakesNoSenseSaysWhere() {
        assertState(Problem.WRONG_TARGET, 1, Sign.SELF, Sign.WITHERING, null, null);
        assertState(Problem.WRONG_TARGET, 1, Sign.CREATURES, Sign.PARSIMONY, null, null);
        assertState(Problem.NOT_ASKED, 2, Sign.SELF, Sign.CLEANSE, dots(Sign.AMOUNT, 2), null);
        assertState(Problem.NOT_ASKED, 3, Sign.SELF, Sign.HEAL, null, dots(Sign.TIME, 2));

        assertMeasure(Problem.WRONG_SIGN, 1, Sign.SIGNAL, Sign.ORE, sign(Sign.SPEED), null, null);
        assertMeasure(Problem.NOT_ASKED, 2, Sign.SIGNAL, Sign.CREATURES, sign(Sign.COUNT), sign(Sign.SPLIT), null);
        assertMeasure(Problem.NOT_ASKED, 2, Sign.FLAG, Sign.CREATURES, sign(Sign.PLACE), sign(Sign.JOIN), null);
        assertMeasure(Problem.NOT_ASKED, 4, Sign.FLAG, Sign.CREATURES, null, null, dots(Sign.AMOUNT, 2));
        pentagon(Sign.CREATURES, sign(Sign.SPEED), null, null);
        mark(Spot.CENTER, sign(Sign.FLAG));
        assertEquals(Problem.WRONG_RESULT, trouble().problem());
    }

    @Test
    void onlySomePhrasesShareACircle() {
        triangle(sign(Sign.SELF), sign(Sign.UP), null);
        polygon(Spot.CENTER, 4, 1, 6.0D, 0.0D);
        signs(Spot.CENTER, 4, 6.0D, 0.0D, sign(Sign.SELF), sign(Sign.SWIFTNESS), null, null);
        assertEquals(List.of(Kind.KEEP, Kind.PUSH), CircleReading.of(drawing).phrases().stream().map(Phrase::kind).toList());
        mark(Spot.CENTER.at(6.0D, SIXTH * 1.5D), sign(Sign.RESISTANCE));
        assertEquals(Problem.ALONE, trouble().problem(), "a defense takes the whole circle");

        triangle(sign(Sign.SELF), sign(Sign.UP), null);
        for (int i = 1; i <= CircleReading.MAX_PHRASES; i++) {
            double first = SIXTH * i / 2.0D;
            polygon(Spot.CENTER, 3, 1, 4.0D + i, first);
            signs(Spot.CENTER, 3, 4.0D + i, first, sign(Sign.SELF), sign(Sign.UP), null);
            if (i < CircleReading.MAX_PHRASES) {
                assertEquals(i + 1, CircleReading.of(drawing).phrases().size());
            }
        }
        assertEquals(Problem.TOO_MANY_PHRASES, trouble().problem());
    }

    /** A square with one symbol wrong, on the given corner. */
    private void assertState(Problem problem, int corner, Sign who, Sign state, Mark level, Mark howLong) {
        drawing = ChalkDrawing.EMPTY;
        polygon(Spot.CENTER, 4, 1, 4.0D, 0.0D);
        signs(Spot.CENTER, 4, 4.0D, 0.0D, sign(who), sign(state), level, howLong);
        assertTrouble(problem, Spot.CENTER.at(4.0D, Math.PI * corner / 2.0D));
    }

    private void assertMeasure(Problem problem, int corner, Sign becomes, Sign what, Mark measure, Mark together, Mark times) {
        pentagon(what, measure, together, times);
        mark(Spot.CENTER, sign(becomes));
        assertTrouble(problem, Spot.CENTER.at(4.0D, Math.PI * 2.0D * corner / 5.0D));
    }

    private void assertTrouble(Problem problem, Spot spot) {
        assertEquals(problem, trouble().problem());
        assertTrue(trouble().spot().same(spot), problem + " at " + trouble().spot() + ", not " + spot);
    }

    private void pentagon(Sign what, Mark measure, Mark together, Mark times) {
        drawing = ChalkDrawing.EMPTY;
        polygon(Spot.CENTER, 5, 1, 4.0D, 0.0D);
        signs(Spot.CENTER, 5, 4.0D, 0.0D, sign(what), measure, together, null, times);
    }

    @Test
    void aPhraseHasTheColourOfItsFigure() {
        accept(drawing.figure(new Shape(3, 1), Spot.CENTER, Spot.CENTER.at(5.0D, 0.0D), false, ChalkColor.ENERGY));
        accept(drawing.circle(Spot.CENTER, Spot.CENTER.at(5.0D, 0.0D), false, ChalkColor.SPACE));
        signs(Spot.CENTER, 3, 5.0D, 0.0D, sign(Sign.CREATURES), sign(Sign.UP), null);
        Phrase push = CircleReading.of(drawing).phrases().getFirst();
        assertEquals(ChalkColor.ENERGY, push.color(), "a circle in another colour changes nothing");
        assertEquals(Set.of(ChalkColor.ENERGY), push.dyes());

        // A smaller figure adds its own colour.
        Spot corner = Spot.CENTER.at(5.0D, SIXTH * 4.0D);
        accept(drawing.figure(new Shape(5, 1), corner, corner.at(1.5D, 0.0D), false, ChalkColor.INFORMATION));
        mark(corner.at(1.5D, 0.0D), sign(Sign.CREATURES));
        push = CircleReading.of(drawing).phrases().getFirst();
        assertEquals(Set.of(ChalkColor.ENERGY, ChalkColor.INFORMATION), push.dyes());

        drawing = ChalkDrawing.EMPTY;
        accept(drawing.line(new Spot(0.0D, -4.0D), new Spot(0.0D, 4.0D), false, ChalkColor.SPACE));
        mark(new Spot(0.0D, -4.0D), sign(Sign.SELF));
        mark(new Spot(0.0D, 4.0D), dots(Sign.GAZE, 6));
        assertEquals(ChalkColor.SPACE, CircleReading.of(drawing).phrases().getFirst().color());
    }

    @Test
    void aNoteInTheMiddleTellsTheNextAnchors() {
        triangle(sign(Sign.CREATURES), sign(Sign.UP), dots(Sign.IMPULSE, 3));
        assertTrue(CircleReading.of(drawing).notice().isEmpty());
        mark(Spot.CENTER, sign(Sign.NOTE));
        assertEquals(new CircleReading.Notice(0), CircleReading.of(drawing).notice().orElseThrow());
        assertEquals(Kind.PUSH, CircleReading.of(drawing).phrases().getFirst().kind());
        assertTrue(!NetworkReading.of(drawing).speaks(), "it is no drawing of a network");

        Spot south = new Spot(0.0D, 1.0D);
        line(Spot.CENTER, south);
        mark(south, sign(Sign.TIME));
        assertEquals(CircleReading.Notice.USUAL_DELAY, CircleReading.of(drawing).notice().orElseThrow().delay());
        mark(south, dots(Sign.TIME, 7));
        assertEquals(7, CircleReading.of(drawing).notice().orElseThrow().delay());
        line(Spot.CENTER, new Spot(1.0D, 0.0D));
        mark(new Spot(1.0D, 0.0D), sign(Sign.TIME));
        assertEquals(Problem.LOOSE_SIGN, trouble().problem(), "one time is enough");
    }

    @Test
    void aCountBecomesANote() {
        pentagon(Sign.CREATURES, sign(Sign.COUNT), null, null);
        mark(Spot.CENTER, sign(Sign.NOTE));
        CircleReading reading = CircleReading.of(drawing);
        assertTrue(reading.found() && reading.notice().isPresent(), "" + reading);
        assertEquals(Sign.NOTE, reading.phrases().getFirst().becomes());
        for (double radius : new double[]{2.0D, 4.0D}) {
            drawing = ChalkDrawing.EMPTY;
            polygon(Spot.CENTER, 5, 1, radius, -Math.PI / 2.0D);
            signs(Spot.CENTER, 5, radius, -Math.PI / 2.0D, sign(Sign.CREATURES), sign(Sign.COUNT), null, null, null);
            mark(Spot.CENTER, sign(Sign.NOTE));
            line(Spot.CENTER, new Spot(0.0D, 1.0D));
            mark(new Spot(0.0D, 1.0D), dots(Sign.TIME, 1));
            assertEquals(new CircleReading.Notice(1), CircleReading.of(drawing).notice().orElse(null), "radius " + radius + ": " + CircleReading.of(drawing));
        }
        assertMeasure(Problem.WRONG_SIGN, 1, Sign.NOTE, Sign.CREATURES, sign(Sign.SPEED), null, null);

        drawing = ChalkDrawing.EMPTY;
        circle(3.0D);
        mark(Spot.CENTER, sign(Sign.NOTE));
        assertEquals(Problem.NOTE_ALONE, trouble().problem());
    }

    @Test
    void aNoteAmongSymbolsOfMatterIsOfTheNetwork() {
        for (Sign what : new Sign[]{Sign.ANYTHING, Sign.SIGNAL}) {
            pentagon(what, sign(Sign.COUNT), null, null);
            mark(Spot.CENTER, sign(Sign.NOTE));
            assertTrue(NetworkReading.of(drawing).speaks() && CircleReading.of(drawing).notice().isEmpty(), what + ": " + NetworkReading.of(drawing));
        }
    }

    // ---- drawing

    private CircleReading.Trouble trouble() {
        CircleReading reading = CircleReading.of(drawing);
        assertTrue(reading.speaks() && !reading.found(), "" + reading);
        return reading.trouble();
    }

    private void triangle(Mark who, Mark where, Mark howMuch) {
        drawing = ChalkDrawing.EMPTY;
        polygon(Spot.CENTER, 3, 1, 4.0D, 0.0D);
        signs(Spot.CENTER, 3, 4.0D, 0.0D, who, where, howMuch);
    }

    private void circle(double radius) {
        accept(drawing.circle(Spot.CENTER, new Spot(0.0D, -radius), false));
    }

    private void line(Spot from, Spot to) {
        accept(drawing.line(from, to, false));
    }

    private void polygon(Spot center, int corners, int step, double radius, double first) {
        for (int i = 0; i < corners; i++) {
            line(center.at(radius, first + Math.PI * 2.0D * i / corners), center.at(radius, first + Math.PI * 2.0D * (i + step) / corners));
        }
    }

    private void signs(Spot center, int corners, double radius, double first, Mark... marks) {
        for (int i = 0; i < corners; i++) {
            if (marks[i] != null) {
                mark(center.at(radius, first + Math.PI * 2.0D * i / corners), marks[i]);
            }
        }
    }

    private void mark(Spot spot, Mark mark) {
        accept(drawing.mark(new Mark(spot, mark.sign(), mark.dots(), mark.matter())));
    }

    private void accept(ChalkDrawing.Drawn drawn) {
        assertNull(drawn.problem());
        drawing = drawn.drawing();
    }

    private static Mark sign(Sign sign) {
        return new Mark(Spot.CENTER, sign, 0);
    }

    private static Mark dots(Sign sign, int dots) {
        return new Mark(Spot.CENTER, sign, dots);
    }

    private static Answer symbol(Sign sign, int dots) {
        return new Answer.Symbol(sign, dots);
    }
}
