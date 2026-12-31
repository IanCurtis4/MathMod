package com.mathmod.program;

import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.CircleReading.Frame;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Luck;
import com.mathmod.guide.Lessons;
import com.mathmod.runes.BuiltInRunes;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;
import com.mathmod.runes.RuneRegistry;
import com.mathmod.runes.ValidationResult;
import com.mathmod.tables.Property;
import com.mathmod.tables.PropertyTable;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CircleProgramTest {
    private static final Answer NOTHING = new Answer.Usual();
    private static final int AMETHYST_PRICE = 4;
    private final RuneRegistry runes = new RuneRegistry();

    CircleProgramTest() {
        BuiltInRunes.registerAll(runes);
    }

    @Test
    void everyPhraseIsAProofThatRuns() {
        List<Phrase> all = new ArrayList<>();
        for (Sign who : List.of(Sign.SELF, Sign.CREATURES, Sign.FOES)) {
            for (Sign where : List.of(Sign.UP, Sign.GAZE, Sign.AHEAD, Sign.STEP, Sign.TOWARD, Sign.AWAY)) {
                for (Answer howMuch : List.of(NOTHING, dots(Sign.IMPULSE, 8), new Answer.Gathered(4, 0, 2),
                        new Answer.Inner(measure(null, sign(Sign.CREATURES), sign(Sign.SPEED), NOTHING, NOTHING, NOTHING)),
                        new Answer.Inner(measure(null, sign(Sign.ORE), sign(Sign.COUNT), NOTHING, NOTHING, dots(Sign.AMOUNT, 2))))) {
                    all.add(phrase(Kind.PUSH, sign(who), sign(where), howMuch));
                }
            }
            for (Sign state : Sign.values()) {
                if (state.group() == Sign.Group.STATE && state != Sign.PROPERTY && state != Sign.SEALED) {
                    all.add(phrase(Kind.KEEP, sign(who), sign(state), NOTHING, NOTHING));
                }
            }
            for (Property property : PropertyTable.given()) {
                all.add(phrase(Kind.KEEP, sign(who), new Answer.Symbol(Sign.PROPERTY, 0, property.id()), NOTHING, NOTHING));
            }
        }
        for (Sign who : List.of(Sign.SELF, Sign.FLAG, Sign.SEALED)) {
            all.add(phrase(Kind.CARRY, sign(who), dots(Sign.GAZE, 6)));
        }
        for (Sign what : List.of(Sign.CREATURES, Sign.FOES, Sign.ORE)) {
            for (Sign becomes : List.of(Sign.FLAG, Sign.SIGNAL)) {
                all.add(measure(becomes, sign(what), NOTHING, NOTHING, NOTHING, NOTHING));
            }
            all.add(measure(Sign.SIGNAL, sign(what), sign(Sign.PLACE), sign(Sign.SPLIT), dots(Sign.COUNT, 3), dots(Sign.AMOUNT, 2)));
        }
        all.add(measure(Sign.SIGNAL, sign(Sign.CREATURES), sign(Sign.SPEED), sign(Sign.JOIN), NOTHING, dots(Sign.AMOUNT, 2)));
        for (Phrase phrase : all) {
            assertRuns(new CircleReading(List.of(phrase), List.of(new Frame(5, 2)), 0.0D, 0.0D, null));
            assertRuns(new CircleReading(List.of(phrase), List.of(new Frame(6, 1), new Frame(4, 1)), 6.0D, 2.0D, null));
        }
    }

    /** What each block adds is not in the proof, because nobody knows how many there are before they look. */
    @Test
    void toTakeSealedBlocksCostsWhatTheSameLineCosts() {
        CircleReading self = new CircleReading(List.of(phrase(Kind.CARRY, sign(Sign.SELF), dots(Sign.GAZE, 6))), List.of(), 0.0D, 0.0D, null);
        CircleReading sealed = new CircleReading(List.of(phrase(Kind.CARRY, sign(Sign.SEALED), dots(Sign.GAZE, 6))), List.of(), 5.0D, 0.0D, null);
        CirclePrice line = CirclePrice.of(sealed, runes, AMETHYST_PRICE);
        assertEquals(CirclePrice.of(self, runes, AMETHYST_PRICE), line);
        CirclePrice three = line.withSpace(3);
        assertEquals(line.points() + 3, three.points());
        assertEquals(line.quantities().get("space") + 3, three.quantities().get("space"));
        assertTrue(three.dyed().isEmpty(), "white chalk takes nothing else for it");
        CircleReading violet = new CircleReading(List.of(new Phrase(Kind.CARRY, Spot.CENTER, sealed.phrases().getFirst().answers(), null, ChalkColor.SPACE)), List.of(), 5.0D, 0.0D, null);
        CirclePrice dyed = CirclePrice.of(violet, runes, AMETHYST_PRICE);
        assertEquals(dyed.dyed().get("space") + 3, dyed.withSpace(3).dyed().get("space"), "violet chalk pays for the blocks too");
    }

    /** The price of the whole magic, as often as it acts. */
    @Test
    void luckPaysWhatItCostsInTheLongRun() {
        CircleReading lucky = CircleReading.of(Lessons.of("luck").steps().getLast().after());
        CirclePrice whole = CirclePrice.of(lucky.with(Luck.NONE), runes, AMETHYST_PRICE);
        CirclePrice quarter = CirclePrice.of(lucky, runes, AMETHYST_PRICE);
        assertTrue(whole.points() > 1, "" + whole);
        assertEquals(Math.ceilDiv(whole.points(), 4), quarter.points(), whole + " and " + quarter);
        whole.quantities().forEach((id, amount) -> assertEquals(amount / 4, quarter.quantities().getOrDefault(id, 0)));
        assertEquals(whole.materials(), quarter.materials());
    }

    /** The price of the proof is that of one block, and each one costs the same. */
    @Test
    void aSquareThatSealsPaysForEachBlock() {
        Answer barrel = new Answer.Symbol(Sign.BLOCK, 0, "minecraft:barrel");
        CircleReading square = new CircleReading(List.of(phrase(Kind.KEEP, barrel, sign(Sign.SEALED), NOTHING, NOTHING)), List.of(), 6.0D, 2.0D, null);
        ProgramGraph graph = assertRuns(square);
        ProgramNode seals = graph.nodes().stream().filter(node -> node.runeId().equals("mathmod:seal_blocks")).findFirst().orElseThrow();
        assertEquals("minecraft:barrel", seals.constants().get("selector"));
        CirclePrice one = CirclePrice.of(square, runes, AMETHYST_PRICE);
        assertEquals(Map.of("space", 2, "stability", 4), one.quantities());
        assertEquals(6, one.points());
        assertEquals(48, one.times(8).points());
        assertTrue(one.materials().isEmpty(), "chalk is all that it takes: " + one);
    }

    @Test
    void theWayToAPointComesFromItsPlace() {
        CircleReading circle = new CircleReading(List.of(phrase(Kind.PUSH, sign(Sign.SELF), new Answer.Symbol(Sign.TOWARD, 0, "casa"), NOTHING)), List.of(), 0.0D, 0.0D, null);
        List<String> asked = new ArrayList<>();
        ProgramGraph east = CircleProgram.of(circle, name -> {
            asked.add(name);
            return new CircleProgram.Way(1.0D, 0.0D, 0.0D);
        });
        ProgramGraph somewhere = CircleProgram.of(circle);
        assertEquals(List.of("casa"), asked);
        assertTrue(!east.equals(somewhere), "the way is in the proof");
        assertEquals(ProgramCosts.attributeRequirementsFor(somewhere, runes), ProgramCosts.attributeRequirementsFor(east, runes), "and the price is the same for every point");
    }

    @Test
    void awayIsOnePushWithWhateverElseMovesTheSameOnes() {
        Phrase away = phrase(Kind.PUSH, sign(Sign.FOES), sign(Sign.AWAY), dots(Sign.IMPULSE, 4));
        Phrase up = phrase(Kind.PUSH, sign(Sign.FOES), sign(Sign.UP), dots(Sign.IMPULSE, 2));
        ProgramGraph graph = assertRuns(new CircleReading(List.of(away, up), List.of(new Frame(4, 1)), 5.0D, 0.0D, null));
        assertEquals(1, graph.nodes().stream().filter(node -> node.runeId().startsWith("mathmod:push_")).count(), "one push, with one limit");
        assertTrue(graph.nodes().stream().anyMatch(node -> node.runeId().equals("mathmod:push_entities_from_plan")));
        ProgramGraph self = assertRuns(new CircleReading(List.of(phrase(Kind.PUSH, sign(Sign.SELF), sign(Sign.AWAY), NOTHING)), List.of(), 0.0D, 0.0D, null));
        assertTrue(self.nodes().stream().noneMatch(node -> node.runeId().equals("mathmod:push_self")));
    }

    /** On a list, the figure acts on the one creature that it is given, whoever it names. */
    @Test
    void onEachActsOnOneCreature() {
        for (Sign who : List.of(Sign.SELF, Sign.CREATURES, Sign.FOES)) {
            CircleReading heals = new CircleReading(List.of(phrase(Kind.KEEP, sign(who), sign(Sign.HEAL), dots(Sign.AMOUNT, 4), NOTHING),
                    phrase(Kind.PUSH, sign(Sign.CREATURES), sign(Sign.AWAY), NOTHING)), List.of(), 6.0D, 0.0D, null);
            ProgramGraph graph = CircleProgram.onEach(heals);
            assertEquals(1, graph.nodes().stream().filter(node -> node.id().equals(CircleProgram.EACH)).count());
            assertEquals(1, graph.nodes().stream().filter(node -> node.runeId().equals("mathmod:sense_nearby_entities")).count(), "nobody else is looked for");
            CirclePrice one = CirclePrice.onEach(heals, runes, AMETHYST_PRICE);
            CirclePrice two = one.plus(one, any -> true);
            assertEquals(2 * one.points(), two.points());
            one.materials().forEach((id, amount) -> assertEquals(2 * amount, two.materials().get(id)));
            assertEquals(one.materials(), one.plus(one, any -> false).materials(), "one catalyst serves both");
        }
    }

    @Test
    void theLongestCircleStillFits() {
        List<Phrase> phrases = new ArrayList<>();
        for (Sign who : List.of(Sign.SELF, Sign.CREATURES, Sign.FOES)) {
            phrases.add(phrase(Kind.PUSH, sign(who), sign(Sign.STEP),
                    new Answer.Inner(measure(null, sign(Sign.ORE), sign(Sign.COUNT), NOTHING, dots(Sign.COUNT, phrases.size() + 1), dots(Sign.AMOUNT, 3)))));
        }
        assertEquals(CircleReading.MAX_PHRASES, phrases.size());
        List<Frame> frames = List.of(new Frame(3, 1), new Frame(4, 1), new Frame(5, 2), new Frame(6, 1));
        ProgramGraph graph = assertRuns(new CircleReading(phrases, frames, 7.5D, 2.0D, null));
        assertTrue(graph.nodes().size() <= 64, graph.nodes().size() + " runes");
    }

    @Test
    void dotsAreEighthsOfTheMost() {
        assertEquals(1.5D * 3 / 8, factor(phrase(Kind.PUSH, sign(Sign.SELF), sign(Sign.GAZE), dots(Sign.IMPULSE, 3))), 1.0E-9D);
        assertEquals(7 / 8.0D, factor(phrase(Kind.PUSH, sign(Sign.CREATURES), sign(Sign.GAZE), dots(Sign.IMPULSE, 7))), 1.0E-9D);
        assertEquals(0.75D, factor(phrase(Kind.PUSH, sign(Sign.SELF), sign(Sign.UP), NOTHING)), 1.0E-9D, "an empty corner is half");
        Phrase swift = phrase(Kind.KEEP, sign(Sign.SELF), sign(Sign.SWIFTNESS), dots(Sign.AMOUNT, 8), dots(Sign.TIME, 3));
        assertEquals(2, CircleProgram.level(swift));
        assertEquals(22.5D, CircleProgram.seconds(swift), 1.0E-9D);
        assertEquals(7.5D, CircleProgram.seconds(phrase(Kind.KEEP, sign(Sign.FOES), sign(Sign.WITHERING), NOTHING, NOTHING)), 1.0E-9D);
    }

    /** The file says what the dots are worth, and the figure what they are. */
    @Test
    void aPropertyIsWrittenAsItsFileSays() {
        Phrase wounds = phrase(Kind.KEEP, sign(Sign.FOES), new Answer.Symbol(Sign.PROPERTY, 0, "mathmod:wound"), dots(Sign.AMOUNT, 6), NOTHING);
        ProgramGraph graph = assertRuns(new CircleReading(List.of(wounds), List.of(), 4.0D, 0.0D, null));
        ProgramNode writes = runes(graph, "write_property_plan").getFirst();
        assertEquals(Map.of("property", "mathmod:wound"), writes.constants());
        Map<String, Integer> price = ProgramCosts.attributeRequirementsFor(graph, runes);
        assertTrue(price.get("vitality") >= 3, "6 health at 2 for each point, and more for many: " + price);
        Phrase burns = phrase(Kind.KEEP, sign(Sign.FOES), new Answer.Symbol(Sign.PROPERTY, 0, "mathmod:fire"), NOTHING, dots(Sign.TIME, 8));
        assertEquals(15.0D, CircleProgram.seconds(burns), 1.0E-9D);
        assertTrue(assertRuns(new CircleReading(List.of(burns), List.of(), 4.0D, 0.0D, null)).nodes().size() > 3);
    }

    @Test
    void equalQuestionsAreAskedOnceAndPushesOnTheSameOnesAddUp() {
        Phrase out = phrase(Kind.PUSH, sign(Sign.CREATURES), sign(Sign.STEP), dots(Sign.IMPULSE, 6));
        Phrase up = phrase(Kind.PUSH, sign(Sign.CREATURES), sign(Sign.UP), dots(Sign.IMPULSE, 3));
        ProgramGraph graph = assertRuns(new CircleReading(List.of(out, up), List.of(new Frame(4, 1)), 5.0D, 0.0D, null));
        assertEquals(1, runes(graph, "sense_nearby_entities").size());
        assertEquals(1, runes(graph, "push_entities_plan").size());
        assertEquals("5.0", runes(graph, "sense_nearby_entities").getFirst().constants().get("radius"));
        assertTrue(runes(graph, "combine_effect_plans").isEmpty());

        Phrase sight = phrase(Kind.KEEP, sign(Sign.SELF), sign(Sign.NIGHT_SIGHT), NOTHING, NOTHING);
        ProgramGraph mantle = assertRuns(new CircleReading(List.of(up, sight), List.of(), 0.0D, 0.0D, null));
        assertEquals(1, runes(mantle, "combine_effect_plans").size());
    }

    @Test
    void theFewNearestAreChosenOutsideTheInnerCircle() {
        Phrase two = measure(Sign.SIGNAL, sign(Sign.CREATURES), sign(Sign.COUNT), NOTHING, dots(Sign.COUNT, 2), NOTHING);
        ProgramGraph disc = assertRuns(new CircleReading(List.of(two), List.of(), 5.0D, 0.0D, null));
        assertEquals("2", runes(disc, "sense_nearby_entities").getFirst().constants().get("limit"));
        assertTrue(runes(disc, "nearest_entities").isEmpty());
        ProgramGraph ring = assertRuns(new CircleReading(List.of(two), List.of(), 5.0D, 2.0D, null));
        assertEquals("8", runes(ring, "sense_nearby_entities").getFirst().constants().get("limit"));
        assertEquals("2", runes(ring, "nearest_entities").getFirst().constants().get("limit"));
    }

    @Test
    void theAnchorIsPaidInRemainder() {
        CirclePrice hop = price(phrase(Kind.PUSH, sign(Sign.SELF), sign(Sign.UP), dots(Sign.IMPULSE, 2)));
        assertEquals(1, hop.points());
        assertTrue(hop.dyed().isEmpty() && hop.materials().isEmpty(), "white chalk only takes amethyst: " + hop);
        assertEquals(1, hop.amethyst(AMETHYST_PRICE));
        CirclePrice blink = price(phrase(Kind.CARRY, sign(Sign.SELF), dots(Sign.GAZE, 6)));
        assertEquals(Map.of("minecraft:ender_pearl", 1), blink.materials());
        CirclePrice far = blink.times(8);
        assertTrue(far.points() == 8 * blink.points() && far.materials().equals(blink.materials()), "a longer way costs more points, and still one pearl: " + far);
        CirclePrice sweep = price(phrase(Kind.PUSH, sign(Sign.CREATURES), sign(Sign.STEP), dots(Sign.IMPULSE, 7)));
        assertTrue(sweep.materials().isEmpty(), "amethyst that a rune names is counted in points: " + sweep);
        assertTrue(sweep.points() > price(phrase(Kind.PUSH, sign(Sign.CREATURES), sign(Sign.STEP), dots(Sign.IMPULSE, 2))).points(), "more dots cost more");
        assertEquals((sweep.points() + 3) / 4, sweep.amethyst(AMETHYST_PRICE));
    }

    @Test
    void aColourLetsItsOwnQuantityPay() {
        Phrase white = phrase(Kind.PUSH, sign(Sign.CREATURES), sign(Sign.STEP), dots(Sign.IMPULSE, 7));
        CirclePrice sweep = price(dyed(white, ChalkColor.ENERGY));
        assertEquals(price(white).points(), sweep.points(), "a colour changes neither what the circle does nor its price");
        int energy = sweep.quantities().get("energy");
        assertEquals(Map.of("energy", energy), sweep.dyed());
        assertEquals(Map.of("vitality", 0), price(dyed(white, ChalkColor.VITALITY)).dyed(), "a push asks for no vitality");

        // Two figures that ask the same thing ask it once.
        CircleReading two = new CircleReading(List.of(dyed(white, ChalkColor.SPACE), dyed(white, ChalkColor.SPACE)), List.of(new Frame(6, 1)), 6.0D, 0.0D, null);
        CirclePrice both = CirclePrice.of(two, runes, AMETHYST_PRICE);
        assertEquals(both.quantities().get("space"), both.dyed().get("space"));
    }

    @Test
    void materialsPayNoMoreThanTheirQuantity() {
        CirclePrice price = new CirclePrice(21, Map.of("energy", 12, "space", 3, "information", 6), Map.of("energy", 12), Map.of());
        CirclePrice.Pile feathers = new CirclePrice.Pile(64, Map.of("energy", 1));
        CirclePrice.Pile draughts = new CirclePrice.Pile(64, Map.of("energy", 4));
        CirclePrice.Pile pearls = new CirclePrice.Pile(64, Map.of("space", 3));
        assertShare(price, 1, 9, List.of(feathers), 12);
        assertShare(price, 4, 9, List.of(feathers, draughts, pearls), 0, 3, 0);
        assertShare(price, 4, 21, List.of(pearls), 0);

        // What is left takes three shards after nine feathers too, so the other three would be wasted.
        assertShare(price, 4, 12, List.of(feathers), 9);
        assertShare(price, 4, 12, List.of(new CirclePrice.Pile(2, Map.of("energy", 4)), feathers), 2, 1);
        assertShare(price, 4, 21, List.of(new CirclePrice.Pile(0, Map.of("energy", 1))), 0);
        assertShare(new CirclePrice(3, Map.of("energy", 3), Map.of("energy", 3), Map.of()), 4, 3, List.of(draughts), 0);
    }

    @Test
    void aThingThatServesTwoColoursIsKeptForTheOtherOne() {
        CirclePrice price = new CirclePrice(8, Map.of("energy", 4, "inertia", 4), new java.util.TreeMap<>(Map.of("energy", 4, "inertia", 4)), Map.of());
        CirclePrice.Pile iron = new CirclePrice.Pile(4, Map.of("energy", 1, "inertia", 1));
        CirclePrice.Pile feathers = new CirclePrice.Pile(4, Map.of("energy", 1));
        assertShare(price, 4, 0, List.of(iron, feathers), 4, 4);
        assertShare(price, 4, 0, List.of(new CirclePrice.Pile(8, iron.worth())), 8);
    }

    private static void assertShare(CirclePrice price, int step, int left, List<CirclePrice.Pile> piles, int... units) {
        CirclePrice.Share share = price.share(piles, step);
        assertEquals(Arrays.toString(units) + " left " + left, Arrays.toString(share.units()) + " left " + share.left());
    }

    // ---- writing

    private ProgramGraph assertRuns(CircleReading reading) {
        ProgramGraph graph = CircleProgram.of(reading);
        ValidationResult result = ProgramExecutionPolicy.validateExecutable(graph, runes);
        assertTrue(result.valid(), reading + "\n" + result.issues());
        return graph;
    }

    private CirclePrice price(Phrase phrase) {
        CircleReading circle = new CircleReading(List.of(phrase), List.of(new Frame(6, 1)), 6.0D, 0.0D, null);
        assertRuns(circle);
        return CirclePrice.of(circle, runes, AMETHYST_PRICE);
    }

    /** How long the only push of a circle is. */
    private double factor(Phrase phrase) {
        ProgramGraph graph = assertRuns(new CircleReading(List.of(phrase), List.of(), 0.0D, 0.0D, null));
        String scale = runes(graph, "scale_vector").getFirst().id();
        String factor = graph.edges().stream().filter(edge -> edge.toNodeId().equals(scale) && edge.inputName().equals("factor"))
                .findFirst().orElseThrow().fromNodeId();
        return Double.parseDouble(graph.nodes().stream().filter(node -> node.id().equals(factor)).findFirst().orElseThrow().constants().get("value"));
    }

    private static List<ProgramNode> runes(ProgramGraph graph, String rune) {
        return graph.nodes().stream().filter(node -> node.runeId().equals("mathmod:" + rune)).toList();
    }

    private static Phrase phrase(Kind kind, Answer... answers) {
        return new Phrase(kind, Spot.CENTER, Arrays.asList(answers), null);
    }

    private static Phrase dyed(Phrase phrase, ChalkColor color) {
        return new Phrase(phrase.kind(), phrase.center(), phrase.answers(), phrase.becomes(), color);
    }

    private static Phrase measure(Sign becomes, Answer... answers) {
        return new Phrase(Kind.MEASURE, Spot.CENTER, Arrays.asList(answers), becomes);
    }

    private static Answer sign(Sign sign) {
        return new Answer.Symbol(sign, 0);
    }

    private static Answer dots(Sign sign, int dots) {
        return new Answer.Symbol(sign, dots);
    }
}
