package com.mathmod.path;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.stream.IntStream;

/**
 * One stretch of a path: every block of chalk that the force of one place reaches before the next node. Each block keeps the
 * same part of what comes to it, so the force halves over equal lengths, and in each block the greatest one that arrives counts.
 *
 * @param steps the place that it starts from, and then the blocks from the nearest one on
 * @param ends  the nodes that it reaches
 * @param whole false when some of it is not loaded, or would be longer than a stretch may be
 */
public record PathLine(List<Step> steps, List<End> ends, boolean whole) {
    /** Below half a dot a push is over. */
    public static final double LEAST_DOTS = 0.5D;
    private static final double SAME = 1.0E-6D;

    /** A block of the world. */
    public record At(int x, int y, int z) {
    }

    /**
     * @param before index of the block that the force comes from, or -1 for the start
     * @param halves how many times the force was halved on the way here
     * @param length blocks of line on the way here
     */
    public record Step(At at, int before, double halves, int length) {
        /** The part of the force that is left. */
        public double share() {
            return Math.pow(0.5D, halves);
        }
    }

    /** @param before the last block before the node, over which the force came */
    public record End(At node, At before) {
    }

    /** The chalk in the world. */
    public interface Floor {
        /** The blocks of line that are joined to this one. */
        List<At> next(At at);

        /** Blocks over which chalk like this one loses half of the force. */
        double half(At at);

        boolean isNode(At at);

        boolean isLoaded(At at);
    }

    public PathLine {
        steps = List.copyOf(steps);
        ends = List.copyOf(ends);
    }

    private record Reached(At at, int before, double halves, int length) {
    }

    /**
     * @param from    where the force is whole: the Anchor or a node
     * @param first   the blocks beside it over which it goes out
     * @param blocked blocks that it does not go over
     * @param dots    the force there, in dots
     * @param most    the most blocks of line on one way
     */
    public static PathLine read(Floor floor, At from, Collection<At> first, Collection<At> blocked, double dots, int most) {
        double limit = Math.log(dots / LEAST_DOTS) / Math.log(2.0D) + SAME;
        PriorityQueue<Reached> open = new PriorityQueue<>(Comparator.comparingDouble(Reached::halves).thenComparingInt(Reached::length)
                .thenComparingInt((Reached one) -> one.at().x()).thenComparingInt(one -> one.at().z()).thenComparingInt(one -> one.at().y()));
        List<Step> steps = new ArrayList<>(List.of(new Step(from, -1, 0.0D, 0)));
        List<End> ends = new ArrayList<>();
        Map<At, Integer> known = new HashMap<>(Map.of(from, 0));
        blocked.forEach(at -> known.putIfAbsent(at, -1));
        boolean whole = true;
        for (At at : first) {
            open.add(new Reached(at, 0, 1.0D / floor.half(at), 1));
        }
        while (!open.isEmpty()) {
            Reached reached = open.poll();
            if (known.containsKey(reached.at())) {
                continue;
            }
            if (reached.halves() > limit) {
                // Everything after this one is weaker still.
                break;
            }
            if (!floor.isLoaded(reached.at())) {
                whole = false;
                continue;
            }
            if (reached.length() > most) {
                whole = false;
                continue;
            }
            int index = steps.size();
            known.put(reached.at(), index);
            steps.add(new Step(reached.at(), reached.before(), reached.halves(), reached.length()));
            if (floor.isNode(reached.at())) {
                ends.add(new End(reached.at(), steps.get(reached.before()).at()));
                continue;
            }
            for (At next : floor.next(reached.at())) {
                if (!known.containsKey(next)) {
                    open.add(new Reached(next, index, reached.halves() + 1.0D / floor.half(next), reached.length() + 1));
                }
            }
        }
        return new PathLine(steps, ends, whole);
    }

    /** The blocks to which the force goes on from this one, the longest way first. */
    public List<Integer> after(int index) {
        return IntStream.range(index + 1, steps.size()).filter(next -> steps.get(next).before() == index).boxed()
                .sorted(Comparator.comparingInt((Integer next) -> -reach(next))).toList();
    }

    /** Blocks to the farthest end that is reached over this one. */
    private int reach(int index) {
        int most = steps.get(index).length();
        for (int next = index + 1; next < steps.size(); next++) {
            if (steps.get(next).before() == index) {
                most = Math.max(most, reach(next));
            }
        }
        return most;
    }

    /** The block beside the start over which the force comes here. */
    public int branch(int index) {
        int at = index;
        while (steps.get(at).before() > 0) {
            at = steps.get(at).before();
        }
        return at;
    }

    /** The first block, away from the start, at which the line goes two ways. A loop does so too. */
    public Optional<At> fork() {
        int[] ways = new int[steps.size()];
        for (Step step : steps) {
            if (step.before() > 0 && ++ways[step.before()] > 1) {
                return Optional.of(steps.get(step.before()).at());
            }
        }
        return Optional.empty();
    }

    /** What all of its blocks together are worth, in blocks with the whole force. The place that it starts from is not counted. */
    public double worth() {
        return steps.stream().skip(1).mapToDouble(Step::share).sum();
    }

    /** Blocks to the farthest end. */
    public int length() {
        return steps.stream().mapToInt(Step::length).max().orElse(0);
    }
}
