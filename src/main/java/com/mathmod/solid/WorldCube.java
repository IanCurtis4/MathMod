package com.mathmod.solid;

import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * A closed piece of squares alone, which keeps on every side, with "outside" on one of its upper nodes: a whole world that is
 * kept outside of this one. The nodes that it stands on are the formula of its ground, and the others say the rest.
 *
 * @param formula what there is and where
 * @param sky     the hour that never passes there: a turn of the sun, "night", or "" where it goes on as everywhere
 * @param life    creatures, foes, or {@code null} for nobody
 * @param block   what it is made of, or "" for stone
 * @param ore     true with ores in it
 * @param law     how far magic reaches there, in quarters
 * @param rooms   the piece itself as the ground, where each of its squares is a room, or {@code null}
 * @param around  true when whoever leaves it on one side comes back on the other one
 */
public record WorldCube(WorldFormula formula, String sky, Sign life, String block, boolean ore, int law, boolean around, Rooms rooms) {
    public static final int USUAL_LAW = 4;
    /** The name of the dimension of one starts so, then comes its law and what tells it from others. */
    public static final String FOLDER = "world_";
    private static final String NAME = "mathmod:" + FOLDER;
    private static final int SQUARE = 4;
    private static final int USUAL_LEVEL = 4;
    private static final int USUAL_PARTS = 2;

    public enum Problem {
        /** Neither a wave nor a height. */
        NO_FORMULA,
        TWICE,
        /** Nothing is asked there that this symbol could answer. */
        WRONG_SIGN,
        /** A copy in one part is the same once more. */
        ONE_PART
    }

    /** Either is {@code null}. @param where the node that the problem is about, or {@code null} */
    public record Found(WorldCube said, Problem problem, Node where) {
        private static Optional<Found> not(Problem problem, Node where) {
            return Optional.of(new Found(null, problem, where));
        }
    }

    /** Empty for a piece that is no world. */
    public static Optional<Found> read(Solid solid, Map<Node, Mark> marks) {
        if (solid == null || !solid.closed() || solid.rest() != Solid.Rest.FACE || solid.faces().stream().anyMatch(face -> face.corners() != SQUARE)) {
            return Optional.empty();
        }
        int low = solid.nodes().first().y();
        if (solid.nodes().stream().filter(node -> node.y() != low).noneMatch(node -> marks.containsKey(node) && marks.get(node).sign() == Sign.OUTSIDE)) {
            return Optional.empty();
        }
        boolean walked = solid.nodes().stream().anyMatch(node -> node.y() != low && marks.containsKey(node) && marks.get(node).sign() == Sign.PLACE);
        // Around a hole, a piece keeps nothing. It can still be walked on.
        if (solid.holes() != 0 && !walked) {
            return Optional.empty();
        }
        double x = solid.nodes().stream().mapToInt(Node::x).average().orElseThrow();
        double y = solid.nodes().stream().mapToInt(Node::y).average().orElseThrow();
        double z = solid.nodes().stream().mapToInt(Node::z).average().orElseThrow();
        List<WorldFormula.Wave> waves = new ArrayList<>();
        boolean ground = false;
        int level = USUAL_LEVEL;
        int parts = 0;
        String sky = "";
        Sign life = null;
        String block = "";
        boolean ore = false;
        int law = USUAL_LAW;
        boolean around = false;
        Set<String> said = new HashSet<>();
        for (Node node : solid.nodes()) {
            Mark mark = marks.get(node);
            if (mark == null) {
                continue;
            }
            Sign sign = mark.sign();
            String question;
            if (node.y() == low) {
                if (walked) {
                    // The piece is the ground, and needs no formula.
                    return Found.not(Problem.WRONG_SIGN, node);
                } else if (sign == Sign.WAVE || sign == Sign.STEP) {
                    waves.add(new WorldFormula.Wave(node.x() - x, node.y() - y, node.z() - z, mark.dots(), sign == Sign.STEP));
                    continue;
                } else if (sign == Sign.PLACE) {
                    ground = true;
                    question = "height";
                } else if (sign == Sign.AMOUNT) {
                    level = mark.dots();
                    question = "level";
                } else if (sign == Sign.ITSELF) {
                    if (mark.dots() == 1) {
                        return Found.not(Problem.ONE_PART, node);
                    }
                    parts = mark.dots() == 0 ? USUAL_PARTS : mark.dots();
                    question = "again";
                } else {
                    return Found.not(Problem.WRONG_SIGN, node);
                }
            } else if (sign == Sign.OUTSIDE) {
                question = "outside";
            } else if (sign == Sign.NIGHT || sign.group() == Sign.Group.TURN && sign.ordinal() <= Sign.TURN_4.ordinal()) {
                sky = sign == Sign.NIGHT ? "night" : Integer.toString(sign.ordinal() - Sign.TURN_0.ordinal());
                question = "sky";
            } else if (sign == Sign.CREATURES || sign == Sign.FOES) {
                life = sign;
                question = "life";
            } else if (sign == Sign.BLOCK) {
                block = mark.matter();
                question = "block";
            } else if (sign == Sign.ORE) {
                ore = true;
                question = "ore";
            } else if (sign == Sign.AMOUNT) {
                // No dots at all would be no law.
                law = mark.dots() == 0 ? USUAL_LAW : mark.dots();
                question = "law";
            } else if (sign == Sign.PLACE) {
                question = "end";
            } else if (sign == Sign.ITSELF) {
                around = true;
                question = "end";
            } else {
                return Found.not(Problem.WRONG_SIGN, node);
            }
            if (!said.add(question)) {
                return Found.not(Problem.TWICE, node);
            }
        }
        if (waves.isEmpty() && !ground && !walked) {
            return Found.not(Problem.NO_FORMULA, null);
        }
        return Optional.of(new Found(new WorldCube(new WorldFormula(waves, ground, level, parts), sky, life, block, ore, law, around, walked ? Rooms.of(solid) : null), null, null));
    }

    /** How far magic reaches in a dimension with that name, or nothing for one that nobody wrote. */
    public static Optional<Double> law(String dimension) {
        return dimension.startsWith(NAME) && dimension.length() > NAME.length() ? Optional.of((dimension.charAt(NAME.length()) - '0') / (double) USUAL_LAW) : Optional.empty();
    }

    /** All that it says, for {@link #parse}. Two that say the same are the same. */
    public String text() {
        return String.join("|", formula.text(), sky, life == null ? "" : life.id(), block, ore ? "ore" : "", Integer.toString(law), around ? "around" : "") + (rooms == null ? "" : "|" + rooms.text());
    }

    public static WorldCube parse(String text) {
        String[] parts = text.split("\\|", -1);
        return new WorldCube(WorldFormula.parse(parts[0]), parts[1], parts[2].isEmpty() ? null : parts[2].equals(Sign.FOES.id()) ? Sign.FOES : Sign.CREATURES,
                parts[3], !parts[4].isEmpty(), Integer.parseInt(parts[5]), !parts[6].isEmpty(), parts.length > 7 ? Rooms.parse(parts[7]) : null);
    }
}
