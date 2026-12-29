package com.mathmod.solid;

import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldCubeTest {
    private static final int RADIUS = 512;

    private static Node at(int i, boolean up) {
        return new Node(i == 0 || i == 3 ? -3 : 3, up ? 8 : 2, i < 2 ? -3 : 3);
    }

    private static Solid cube() {
        List<Node> nodes = new ArrayList<>();
        List<Node> chalk = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            nodes.add(at(i, false));
            nodes.add(at(i, true));
            chalk.addAll(Node.between(at(i, false), at(i, true)));
            chalk.addAll(Node.between(at(i, false), at((i + 1) % 4, false)));
            chalk.addAll(Node.between(at(i, true), at((i + 1) % 4, true)));
        }
        return SolidReading.read(nodes, chalk).solid();
    }

    private static Mark mark(Sign sign, int dots) {
        return new Mark(Spot.CENTER, sign, dots, "minecraft:dirt");
    }

    private static Map<Node, Mark> marks(List<Mark> low, List<Mark> high) {
        Map<Node, Mark> marks = new HashMap<>();
        for (int i = 0; i < 4; i++) {
            if (i < low.size()) {
                marks.put(at(i, false), low.get(i));
            }
            if (i < high.size()) {
                marks.put(at(i, true), high.get(i));
            }
        }
        return marks;
    }

    private static WorldCube.Found read(List<Mark> low, List<Mark> high) {
        return WorldCube.read(cube(), marks(low, high)).orElseThrow();
    }

    @Test
    void aCubeWithOutsideSaysAWorldAndItsTextSaysTheSame() {
        WorldCube said = read(List.of(mark(Sign.WAVE, 4), mark(Sign.PLACE, 0), mark(Sign.ITSELF, 2)), List.of(mark(Sign.OUTSIDE, 0), mark(Sign.NIGHT, 0), mark(Sign.BLOCK, 0), mark(Sign.ITSELF, 0))).said();
        assertTrue(said.around() && said.formula().ground() && said.sky().equals("night") && said.block().equals("minecraft:dirt"));
        assertEquals(said, WorldCube.parse(said.text()));
        assertTrue(WorldCube.read(cube(), marks(List.of(mark(Sign.WAVE, 0)), List.of())).isEmpty());
    }

    @Test
    void itSaysWhatIsWrong() {
        Mark outside = mark(Sign.OUTSIDE, 0);
        assertEquals(WorldCube.Problem.NO_FORMULA, read(List.of(), List.of(outside)).problem());
        assertEquals(WorldCube.Problem.TWICE, read(List.of(mark(Sign.PLACE, 0)), List.of(outside, mark(Sign.FOES, 0), mark(Sign.CREATURES, 0))).problem());
        assertEquals(WorldCube.Problem.WRONG_SIGN, read(List.of(mark(Sign.FOES, 0)), List.of(outside)).problem());
        assertEquals(WorldCube.Problem.WRONG_SIGN, read(List.of(mark(Sign.PLACE, 0)), List.of(outside, new Mark(Spot.CENTER, Sign.values()[Sign.TURN_4.ordinal() + 1], 0))).problem());
        assertEquals(WorldCube.Problem.ONE_PART, read(List.of(mark(Sign.PLACE, 0), mark(Sign.ITSELF, 1)), List.of(outside)).problem());
    }

    @Test
    void bothEndsMeetAndHeightsStayInside() {
        for (List<Mark> low : List.of(List.of(mark(Sign.WAVE, 4), mark(Sign.STEP, 3), mark(Sign.PLACE, 0), mark(Sign.ITSELF, 3)), List.of(mark(Sign.WAVE, 3), mark(Sign.WAVE, 3), mark(Sign.WAVE, 3)))) {
            WorldFormula.At formula = read(low, List.of(mark(Sign.OUTSIDE, 0))).said().formula().at(RADIUS);
            int lowest = 999;
            int highest = -1;
            for (int i = -200; i < 200; i += 3) {
                assertEquals(formula.top(-RADIUS, i), formula.top(RADIUS, i));
                assertEquals(formula.top(i, -RADIUS), formula.top(i, RADIUS));
                int top = formula.top(i, i / 2);
                lowest = Math.min(lowest, top);
                highest = Math.max(highest, top);
                assertTrue(top <= formula.ceiling() && (top < 0 || formula.solid(i, top, i / 2)) && !formula.solid(i, top + 1, i / 2));
            }
            assertTrue(highest > lowest, "it is not flat");
        }
    }

    @Test
    void aHeightAloneIsFlat() {
        WorldFormula.At flat = read(List.of(mark(Sign.PLACE, 0)), List.of(mark(Sign.OUTSIDE, 0))).said().formula().at(RADIUS);
        assertEquals(64, flat.top(5, 9));
        assertEquals(64, flat.top(-300, 77));
        assertFalse(flat.solid(0, 65, 0));
    }
}
