package com.mathmod.ruin;

import com.google.gson.JsonParser;
import com.mathmod.ruin.GreatRuinShape.Part;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The shapes of the giant ruins, without a world. */
class GreatRuinShapeTest {
    private static GreatRuinShape whole(GreatRuin ruin) {
        return new GreatRuinShape(ruin, GreatRuinRule.parse(ruin, JsonParser.parseString("{\"schema_version\": 1, \"standing\": 100}")));
    }

    private static GreatRuinShape shipped(GreatRuin ruin) {
        return new GreatRuinShape(ruin, ruin.shipped());
    }

    /** [blocks, blocks in the fullest chunk, highest layer with a block] */
    private static int[] count(GreatRuinShape shape) {
        int[] counted = new int[3];
        int[][] chunks = new int[24][24];
        Part[] column = new Part[shape.height()];
        for (int x = -shape.reach() - 1; x <= shape.reach() + 1; x++) {
            for (int z = -shape.reach() - 1; z <= shape.reach() + 1; z++) {
                shape.column(x, z, column);
                for (int y = 0; y < column.length; y++) {
                    if (column[y] != Part.NONE) {
                        counted[0]++;
                        counted[1] = Math.max(counted[1], ++chunks[x + 192 >> 4][z + 192 >> 4]);
                        counted[2] = Math.max(counted[2], y);
                    }
                }
            }
        }
        return counted;
    }

    @ParameterizedTest
    @EnumSource(GreatRuin.class)
    void itReachesItsTopAndStaysUnderTheLimit(GreatRuin ruin) {
        int[] counted = count(shipped(ruin));
        System.out.printf("%s: %d blocks, %d in the fullest chunk, reach %d%n", ruin, counted[0], counted[1], shipped(ruin).reach());
        assertTrue(counted[2] >= ruin.shipped().height() - 2, "top " + counted[2]);
        assertTrue(counted[1] < GreatRuinShape.MOST_IN_CHUNK, "in a chunk " + counted[1]);
        assertTrue(shipped(ruin).reach() <= GreatRuinRule.MAX_REACH);
        assertTrue(counted[0] < count(whole(ruin))[0] || ruin == GreatRuin.HOURGLASS, "something of it is gone");
    }

    /** Nothing that a file may say builds more than a chunk can take, or farther than a chunk can see. */
    @ParameterizedTest
    @EnumSource(GreatRuin.class)
    void theGreatestOneFitsToo(GreatRuin ruin) {
        int radius = switch (ruin) {
            case DOME -> 74;
            case MERIDIANS -> 80;
            case SUM -> 16;
            case TOWERS -> 32;
            case HOURGLASS -> 24;
        };
        String height = ruin == GreatRuin.MERIDIANS || ruin == GreatRuin.SUM ? "" : ", \"height\": 80";
        for (int standing : new int[]{50, 100}) {
            GreatRuinShape shape = new GreatRuinShape(ruin, GreatRuinRule.parse(ruin, JsonParser.parseString("{\"schema_version\": 1, \"radius\": " + radius + height + ", \"thickness\": 4, \"standing\": " + standing + "}")));
            int[] counted = count(shape);
            assertTrue(counted[1] < GreatRuinShape.MOST_IN_CHUNK, "in a chunk " + counted[1]);
            assertTrue(shape.reach() <= GreatRuinRule.MAX_REACH, "reach " + shape.reach());
        }
    }

    @ParameterizedTest
    @EnumSource(GreatRuin.class)
    void theFloorWithTheChalkIsFree(GreatRuin ruin) {
        GreatRuinShape shape = shipped(ruin);
        Part[] column = new Part[shape.height()];
        for (int x = -GreatRuinShape.COURT; x <= GreatRuinShape.COURT; x++) {
            for (int z = -GreatRuinShape.COURT; z <= GreatRuinShape.COURT; z++) {
                if (Math.hypot(x, z) <= 7.5D) {
                    shape.column(x, z, column);
                    for (int y = 0; y < 4; y++) {
                        assertEquals(Part.NONE, column[y], x + " " + y + " " + z);
                    }
                }
            }
        }
    }

    /** Rain would wash the symbol that is not ancient, and snow would lie on the line that is open. */
    @Test
    void aRoofIsOverTheChalkWhereItRainsAndSnows() {
        for (GreatRuin ruin : new GreatRuin[]{GreatRuin.DOME, GreatRuin.HOURGLASS}) {
            GreatRuinShape shape = shipped(ruin);
            Part[] column = new Part[shape.height()];
            for (int x = -6; x <= 6; x++) {
                for (int z = -6; z <= 6; z++) {
                    assertTrue(shape.column(x, z, column), ruin + " is open over " + x + " " + z);
                }
            }
        }
    }

    /** The sentence on its sign is true to the block. */
    @Test
    void whatTheHourglassLostLiesBelow() {
        int whole = count(whole(GreatRuin.HOURGLASS))[0];
        assertEquals(whole, count(shipped(GreatRuin.HOURGLASS))[0]);
        GreatRuinShape shape = shipped(GreatRuin.HOURGLASS);
        assertTrue(shape.reach() > shape.foot(), "there is a heap beside it");
    }

    /** 32, 16, 8, 4, 2 and 1 make 63. */
    @Test
    void everyCubeOfTheSumIsHalfOfTheOneBefore() {
        GreatRuinShape shape = whole(GreatRuin.SUM);
        assertEquals(63, shape.height());
        Part[] column = new Part[63];
        int base = 0;
        for (int side = 32; side >= 1; side /= 2) {
            int widest = 0;
            for (int x = -40; x <= 40; x++) {
                boolean any = false;
                for (int z = -40; z <= 40; z++) {
                    shape.column(x, z, column);
                    any |= column[base + side - 1] != Part.NONE;
                }
                widest += any ? 1 : 0;
            }
            assertEquals(side, widest);
            base += side;
        }
        assertEquals(63, base);
    }
}
