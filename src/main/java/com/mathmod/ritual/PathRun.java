package com.mathmod.ritual;

import com.mathmod.drawing.Luck;
import com.mathmod.block.ChalkSurface;
import net.minecraft.core.Direction;
import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.dimension.DimensionConstantsServices;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Chord;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.figure.Freehand;
import com.mathmod.great.Roll;
import com.mathmod.path.PathKind;
import com.mathmod.path.PathLine;
import com.mathmod.path.PathLine.At;
import com.mathmod.path.PathLine.End;
import com.mathmod.path.PathLine.Step;
import com.mathmod.path.PathSigns;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.CirclePrice;
import com.mathmod.program.CircleProgram;
import com.mathmod.tables.RitualSwitch;
import com.mathmod.tables.TurnedOffRunes;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * One circle that also acts along a line, stretch by stretch from node to node. Only a stretch with somebody in it works and
 * pays. One without is looked at once a second, and one that is not loaded not at all.
 */
public final class PathRun {
    /** Ticks between two pushes, and between two looks at a stretch in which nobody was. */
    static final int EVERY = 5;
    static final int SECOND = 20;
    /** Seconds between two tries to pay. */
    private static final int PAY_SECONDS = 5;
    /** Ticks after which nobody knows any more which way somebody took. */
    private static final int FORGOTTEN = 100;
    /** Nearer than this to a node, the node says which way. */
    private static final double AT_NODE = 1.5D;
    /** Less than this up or down is level. A step of a mob is not more either. */
    private static final double LEVEL = 0.1D;
    private static final double SIDEWAYS = 0.1D;
    /** Blocks in a tick that somebody goes down a wall. */
    private static final double SOFTLY = 0.4D;
    private static final double GAP = 0.1D;
    /** Nearer than this to a symbol that is not for them, somebody is left alone. */
    private static final double WAITS = 0.5D;
    private static final int SPARKS = 6;
    private static final double SPARKS_SEEN = 24.0D;

    private final BlockPos anchor;
    private final Map<At, Stretch> stretches = new LinkedHashMap<>();
    private ChalkDrawing said = ChalkDrawing.EMPTY;
    private List<Spot> spots = List.of();
    private PathSigns signs;
    /** What the circle says now, or said when its Anchor was last loaded. */
    private CircleReading circle;
    private CircleReading written;
    private PathKind kind = PathKind.PUSH;
    private boolean lit;
    private boolean free;
    /** Who signed a Roll beside the Anchor. Only they get a state out here. */
    private Set<UUID> signed = Set.of();
    /** Blocks around the Anchor that its altar serves by itself, or that a network calls <em>here</em>. */
    private double area;
    private final KeptStates states = new KeptStates();
    /** Some line changed, so the stretches have to be found again. */
    private boolean changed = true;
    /** There are more nodes than one circle may have. */
    private boolean full;

    private record Exit(At first, long seen) {
    }

    /** From one node to the next ones. */
    static final class Stretch {
        private final At from;
        private final At parent;
        private Set<At> blocked = Set.of();
        private List<End> ends = List.of();
        /** {@code null} until somebody could look at it. */
        private PathLine line;
        /** The middle of each of its steps, on the surface that the chalk is on, and which side of the block that is. */
        private List<Vec3> points = List.of();
        private List<Direction> faces = List.of();
        private AABB box;
        private double paid;
        private boolean unpaid;
        private boolean awake;
        /** For each step, who may go there. Nobody asks where it is empty. */
        private List<Set<Sign>> gates = List.of();
        /** Those that are asked on the way to its start. */
        private Set<Sign> before = Set.of();
        /** Which way each one goes from here, and when it was last seen. Not saved. */
        private final Map<UUID, Exit> exits = new HashMap<>();
        private int turn;
        /** What pushes in this second, when the circle leaves that to chance. Not saved. */
        private Luck.Outcome lots;

        private Stretch(At from, At parent) {
            this.from = from;
            this.parent = parent;
        }

        At from() {
            return from;
        }

        PathLine line() {
            return line;
        }

        boolean awake() {
            return awake;
        }

        boolean unpaid() {
            return unpaid;
        }

        double paid() {
            return paid;
        }

        private void set(PathLine next, PathFloor floor) {
            // What it led to before may still be there, where nothing is loaded now.
            List<End> known = new ArrayList<>(next.ends());
            if (!next.whole()) {
                ends.stream().filter(end -> !floor.isLoaded(end.node()) && known.stream().noneMatch(other -> other.node().equals(end.node()))).forEach(known::add);
            }
            line = next;
            points = next.steps().stream().map(step -> PathFloor.point(floor.level(), PathFloor.pos(step.at()))).toList();
            faces = next.steps().stream().map(step -> Optional.ofNullable(ChalkSurface.face(floor.level().getBlockState(PathFloor.pos(step.at())))).orElse(Direction.DOWN)).toList();
            ends = List.copyOf(known);
            box = null;
        }

        private AABB box(double reach) {
            if (box == null) {
                double[] least = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE};
                double[] most = {-Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
                for (Step step : line.steps()) {
                    double[] at = {step.at().x(), step.at().y(), step.at().z()};
                    for (int i = 0; i < 3; i++) {
                        least[i] = Math.min(least[i], at[i]);
                        most[i] = Math.max(most[i], at[i] + 1.0D);
                    }
                }
                box = new AABB(least[0], least[1], least[2], most[0], most[1], most[2]);
            }
            return box.inflate(reach);
        }
    }

    /**
     * A place beside the line.
     *
     * @param point the nearest one on it
     * @param index the step of the stretch that it belongs to
     */
    record Near(Vec3 point, int index, double distance) {
    }

    PathRun(BlockPos anchor) {
        this.anchor = anchor.immutable();
    }

    BlockPos anchor() {
        return anchor;
    }

    PathKind kind() {
        return kind;
    }

    boolean lit() {
        return lit;
    }

    /** True for a magic that asks people to sign, while nobody did. */
    boolean asksNames() {
        return kind == PathKind.STATE && circle != null && circle.phrases().stream().anyMatch(phrase -> phrase.who() == Sign.SELF) && signed.isEmpty();
    }

    boolean free() {
        return free;
    }

    boolean isFull() {
        return full;
    }

    Collection<Stretch> stretches() {
        return stretches.values();
    }

    CircleReading circle() {
        return circle;
    }

    PathSigns signs() {
        return signs;
    }

    boolean shines() {
        return lit && stretches.values().stream().noneMatch(Stretch::unpaid);
    }

    void light(boolean free) {
        lit = true;
        this.free = free;
        stretches.values().forEach(stretch -> stretch.unpaid = false);
    }

    void putOut() {
        lit = false;
        free = false;
        stretches.values().forEach(stretch -> {
            stretch.awake = false;
            stretch.unpaid = false;
        });
    }

    /** Takes over what the Anchor says now. @return true when that is something else than before */
    boolean follow(ServerLevel level, RuneAnchorBlockEntity from) {
        PathSigns next = from.path().orElseThrow();
        PathKind goes = from.pathKind(level).orElseThrow();
        // What is kept has no end, and its level is no dot of a fall.
        CircleReading now = goes == PathKind.PUSH ? from.helped(level).orElse(null) : goes == PathKind.STATE ? from.now(level).orElse(null) : null;
        boolean altar = goes == PathKind.STATE && serves(level, from, now);
        double around = goes != PathKind.PLACE ? area : from.network().speaks() ? from.network().until()
                : CorrespondenceRitual.plainReach(from.circle().until()) * DimensionConstantsServices.forPlace(level, Vec3.atCenterOf(anchor)).rangeScale();
        if (next.equals(signs) && Objects.equals(now, circle) && goes == kind && around == area) {
            return altar;
        }
        if (!next.equals(signs) || dots(now, goes) != dots()) {
            changed();
        }
        kind = goes;
        area = around;
        signs = next;
        // Nothing while a Cipher in it counts nothing.
        circle = now;
        written = from.written(level).orElse(now);
        said = from.said();
        spots = from.hand().map(Freehand::spots).orElse(List.of());
        return true;
    }

    /** An altar lights its line, puts it out, and says who may be served. @return true when something of that changed */
    private boolean serves(ServerLevel level, RuneAnchorBlockEntity from, @Nullable CircleReading now) {
        boolean burns = from.ritual().lit();
        boolean gratis = from.ritual().free();
        double around = now == null ? 0.0D : KeptCircle.of(now).map(circle -> circle.until(DimensionConstantsServices.forPlace(level, Vec3.atCenterOf(anchor)).rangeScale())).orElse(0.0D);
        Set<UUID> names = Math.floorMod(level.getGameTime(), (long) SECOND) != 0L && !signed.isEmpty() ? signed
                : AutomaticMagic.rolls(level, anchor).stream().flatMap(roll -> roll.signatures().stream()).map(Roll.Signature::id).collect(Collectors.toUnmodifiableSet());
        boolean changes = burns != lit || gratis != free || around != area || !names.equals(signed);
        if (burns && !lit) {
            light(gratis);
        } else if (!burns && lit) {
            putOut();
        }
        free = gratis;
        area = around;
        signed = names;
        return changes;
    }

    boolean isChanged() {
        return changed;
    }

    double dots() {
        return dots(circle, kind);
    }

    /** Seconds that a payment lasts. */
    double seconds() {
        return kind == PathKind.STATE ? KeptCircle.of(written).map(KeptCircle::period).orElse(SECOND) / (double) SECOND : Prices.MOVED_SECONDS.count();
    }

    /** Blocks to each side of the line. */
    double reach(ServerLevel level) {
        return kind == PathKind.PLACE ? area : circle == null ? 0.0D : CorrespondenceRitual.plainReach(circle.until()) * DimensionConstantsServices.forPlace(level, Vec3.atCenterOf(anchor)).rangeScale();
    }

    void changed() {
        changed = true;
        stretches.values().forEach(stretch -> stretch.line = null);
    }

    /** Some chalk or a node was put or taken away here. Only the stretches beside it are read again. */
    void changed(BlockPos pos) {
        for (Stretch stretch : stretches.values()) {
            if (stretch.line != null && stretch.box(2.5D).contains(Vec3.atCenterOf(pos)) && stretch.line.steps().stream().anyMatch(step -> Math.abs(step.at().x() - pos.getX()) <= 1
                    && Math.abs(step.at().y() - pos.getY()) <= 2 && Math.abs(step.at().z() - pos.getZ()) <= 1)) {
                stretch.line = null;
                changed = true;
            }
        }
    }

    /** Of a state it is the level, or else how long it lasts. Where nothing is strong or weak the line is worth all of them. */
    private static double dots(CircleReading circle, PathKind kind) {
        return kind == PathKind.PLACE ? Mark.MOST_DOTS : circle == null ? 0.0D : circle.phrases().stream().mapToInt(PathRun::dots).max().orElse(0);
    }

    private static int dots(Phrase phrase) {
        return phrase.dots(phrase.kind() == Phrase.Kind.PUSH ? Question.HOW_MUCH : phrase.given().hasLevel() ? Question.LEVEL : Question.HOW_LONG, CircleProgram.USUAL_DOTS);
    }

    /** What is not loaded any more is as it was. What is loaded now and was not before is read. */
    void look(ServerLevel level) {
        for (Stretch stretch : stretches.values()) {
            boolean here = level.isLoaded(PathFloor.pos(stretch.from));
            if (here && (stretch.line == null || !stretch.line.whole() && reads(level, stretch) || lost(level, stretch))) {
                stretch.line = null;
                changed = true;
            }
        }
        if (changed) {
            find(level);
        }
    }

    /** True when one of its nodes is none any more. Not every block tells the line about that. */
    private static boolean lost(ServerLevel level, Stretch stretch) {
        PathFloor floor = new PathFloor(level);
        return stretch.ends.stream().anyMatch(end -> floor.isLoaded(end.node()) && !floor.isNode(end.node()));
    }

    /** True for a place beside the line. */
    public boolean holds(ServerLevel level, Entity entity) {
        Vec3 where = entity.position();
        double until = reach(level);
        return stretches.values().stream().anyMatch(stretch -> stretch.line != null && stretch.box(until).contains(where) && near(stretch, entity, 0.0D, until).isPresent());
    }

    /** All of them beside the line, each of them once. */
    public <E extends Entity> Collection<E> beside(ServerLevel level, Class<E> type, Predicate<E> which) {
        double until = reach(level);
        Set<E> found = new LinkedHashSet<>();
        for (Stretch stretch : stretches.values()) {
            if (stretch.line != null) {
                found.addAll(level.getEntitiesOfClass(type, stretch.box(until), entity -> which.test(entity) && near(stretch, entity, 0.0D, until).isPresent()));
            }
        }
        return found;
    }

    // ---- where it goes

    /** Finds every stretch, from the circle outward. What is not loaded is taken as it was. */
    void find(ServerLevel level) {
        changed = false;
        full = false;
        PathFloor floor = new PathFloor(level);
        Map<At, Stretch> before = new HashMap<>(stretches);
        stretches.clear();
        Map<At, Set<At>> entries = new HashMap<>();
        Deque<Stretch> open = new ArrayDeque<>();
        At root = PathFloor.at(anchor);
        open.add(before.getOrDefault(root, new Stretch(root, null)));
        stretches.put(root, open.getFirst());
        while (!open.isEmpty()) {
            Stretch stretch = open.poll();
            Set<At> blocked = stretch.from.equals(root) ? circleBlocks() : entries.getOrDefault(stretch.from, Set.of());
            if (!blocked.equals(stretch.blocked)) {
                stretch.blocked = Set.copyOf(blocked);
                stretch.line = null;
            }
            if (stretch.line == null && floor.isLoaded(stretch.from)) {
                stretch.set(PathLine.read(floor, stretch.from, stretch.from.equals(root) ? first(floor) : floor.next(stretch.from), blocked, Math.max(PathLine.LEAST_DOTS, dots()), Ranges.PATH_STRETCH.count()), floor);
            }
            asks(stretch);
            for (End end : stretch.ends) {
                entries.computeIfAbsent(end.node(), any -> new HashSet<>()).add(end.before());
                if (stretches.containsKey(end.node())) {
                    continue;
                }
                if (stretches.size() > Ranges.PATH_NODES.count()) {
                    full = true;
                    continue;
                }
                Stretch known = before.get(end.node());
                Stretch next = known != null && stretch.from.equals(known.parent) ? known : new Stretch(end.node(), stretch.from);
                if (known != null && known != next) {
                    next.paid = known.paid;
                }
                int reached = stretch.line == null ? -1 : index(stretch, end.node());
                next.before = reached < 0 ? next.before : stretch.gates.get(reached);
                stretches.put(end.node(), next);
                open.add(next);
            }
        }
    }

    /** A symbol of somebody on a block is for that block, and for all that the line reaches over it. */
    private void asks(Stretch stretch) {
        if (stretch.line == null) {
            return;
        }
        Map<At, Sign> signed = new HashMap<>();
        signs.gates().forEach((cell, sign) -> signed.put(at(cell), sign));
        List<Set<Sign>> gates = new ArrayList<>();
        for (Step step : stretch.line.steps()) {
            Set<Sign> asked = step.before() < 0 ? stretch.before : gates.get(step.before());
            // The node itself was asked by the stretch before.
            Sign own = step.before() < 0 ? null : signed.get(step.at());
            if (own != null && !asked.contains(own)) {
                asked = Stream.concat(asked.stream(), Stream.of(own)).collect(Collectors.toUnmodifiableSet());
            }
            gates.add(asked);
        }
        stretch.gates = gates;
    }

    /** Whom the line lets go on. Things are nobody, so no symbol is about them. */
    private static Predicate<Set<Sign>> passes(Entity entity) {
        return asked -> !(entity instanceof LivingEntity creature) || asked.stream().allMatch(who -> CorrespondenceRitual.is(who, creature));
    }

    private List<At> first(PathFloor floor) {
        return signs.first().stream().map(this::at).filter(at -> !floor.isLoaded(at) || PathFloor.isChalk(floor.level(), PathFloor.pos(at))).toList();
    }

    private At at(com.mathmod.figure.ChalkFigure.Cell cell) {
        return new At(anchor.getX() + cell.x(), anchor.getY(), anchor.getZ() + cell.z());
    }

    /** The line never goes back into its circle. */
    private Set<At> circleBlocks() {
        Set<At> blocked = new HashSet<>();
        signs.circle().forEach(cell -> blocked.add(at(cell)));
        int reach = (int) Math.ceil(signs.radius());
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                if (Math.hypot(x, z) <= signs.radius() - 0.5D) {
                    blocked.add(new At(anchor.getX() + x, anchor.getY(), anchor.getZ() + z));
                }
            }
        }
        return blocked;
    }

    // ---- what it does

    /** @return true when something changed that has to be saved */
    boolean tick(ServerLevel level, long time) {
        if (!lit || circle == null) {
            return false;
        }
        boolean second = Math.floorMod(time + anchor.hashCode(), (long) SECOND) == 0L;
        if (changed && second) {
            find(level);
        }
        boolean saves = false;
        int number = 0;
        for (Stretch stretch : List.copyOf(stretches.values())) {
            // Not all of them in one tick.
            long own = time + anchor.hashCode() + number++;
            if (Math.floorMod(own, (long) (stretch.awake ? every() : SECOND)) == 0L) {
                saves |= act(level, stretch, own);
            }
        }
        return saves;
    }

    /** A state lasts longer than a push. */
    private int every() {
        return kind == PathKind.PUSH ? EVERY : SECOND;
    }

    private boolean act(ServerLevel level, Stretch stretch, long time) {
        boolean second = Math.floorMod(time, (long) SECOND) == 0L;
        if (stretch.line == null || second && (!stretch.line.whole() && reads(level, stretch) || lost(level, stretch))) {
            // Its ground was not loaded before.
            changed |= level.isLoaded(PathFloor.pos(stretch.from));
            stretch.line = level.isLoaded(PathFloor.pos(stretch.from)) ? null : stretch.line;
            stretch.awake = false;
            return false;
        }
        double scale = DimensionConstantsServices.forPlace(level, Vec3.atCenterOf(PathFloor.pos(stretch.from))).rangeScale();
        double until = CorrespondenceRitual.plainReach(circle.until()) * scale;
        double from = circle.from() * scale;
        List<Phrase> phrases = circle.phrases();
        List<List<LivingEntity>> all = phrases.stream().map(phrase -> served(level, stretch, from, until, phrase)).toList();
        List<List<LivingEntity>> found = all.stream().map(creatures -> CorrespondenceRitual.few(circle, creatures)).toList();
        stretch.awake = found.stream().anyMatch(some -> !some.isEmpty());
        if (second) {
            stretch.exits.values().removeIf(exit -> level.getGameTime() - exit.seen() > FORGOTTEN);
            show(level, stretch);
        }
        if (!stretch.awake || kind == PathKind.STATE && (!RitualSwitch.CORRESPONDENCE.on() || TurnedOffRunes.refusal(circle).isPresent())) {
            return false;
        }
        if (!free && !pays(level, stretch, found.stream().mapToInt(List::size).sum() / (double) all.stream().mapToInt(List::size).sum(), second && Math.floorMod(time / SECOND, (long) PAY_SECONDS) == 0L)) {
            return false;
        }
        if (second || stretch.lots == null) {
            stretch.lots = circle.luck().drawn(phrases.size(), level.random.nextDouble());
        }
        for (int i = 0; i < phrases.size(); i++) {
            Phrase phrase = phrases.get(i);
            if (kind == PathKind.PUSH && !stretch.lots.has(i)) {
                continue;
            }
            if (kind == PathKind.STATE) {
                for (LivingEntity creature : found.get(i)) {
                    Step step = stretch.line.steps().get(near(stretch, creature, from, until).orElseThrow().index());
                    Phrase left = phrase.leveled((int) Math.max(1L, Math.round(dots(phrase) * step.share())));
                    states.give(level, PathFloor.pos(step.at()), circle, i, left, List.of(creature));
                }
                continue;
            }
            double strength = phrase.dots(Question.HOW_MUCH, CircleProgram.USUAL_DOTS) * Ranges.PUSH_CREATURES.now() / CircleProgram.DOTS;
            for (LivingEntity creature : found.get(i)) {
                boolean along = along(phrase);
                Near near = along ? onLine(level, stretch, creature, until).orElseThrow() : near(stretch, creature, from, until).orElseThrow();
                Step step = stretch.line.steps().get(near.index());
                Aim target = along ? aim(level, stretch, near, creature) : null;
                if (along && target == null) {
                    continue;
                }
                Vec3 side = along ? target.at().subtract(creature.position()).multiply(1.0D, 0.0D, 1.0D).normalize() : side(stretch, near.index());
                MovedPush.way(level, PathFloor.pos(step.at()), near.point(), side, circle, phrase, creature.position())
                        .ifPresent(way -> MovedPush.push(creature, way, along ? Math.min(strength * step.share(), sideways(creature, target)) : strength * step.share()));
                if (along) {
                    climb(creature, target, strength * step.share());
                }
            }
        }
        return true;
    }

    private static boolean reads(ServerLevel level, Stretch stretch) {
        PathFloor floor = new PathFloor(level);
        return stretch.line.length() < Ranges.PATH_STRETCH.count() && stretch.line.steps().stream().skip(1)
                .anyMatch(step -> floor.isLoaded(step.at()) && floor.next(step.at()).stream().anyMatch(next -> floor.isLoaded(next) && stretch.line.steps().stream().noneMatch(other -> other.at().equals(next)) && !stretch.blocked.contains(next)));
    }

    private static boolean along(Phrase phrase) {
        return phrase.chord().filter(Chord::isLine).isPresent();
    }

    private List<LivingEntity> served(ServerLevel level, Stretch stretch, double from, double until, Phrase phrase) {
        Sign who = phrase.who();
        Map<LivingEntity, Double> away = new HashMap<>();
        for (LivingEntity creature : level.getEntitiesOfClass(LivingEntity.class, stretch.box(until), creature -> creature.isAlive() && !creature.isSpectator() && CorrespondenceRitual.is(who, creature) && reaches(creature))) {
            (along(phrase) ? onLine(level, stretch, creature, until).filter(near -> near.distance() >= from && owns(level, stretch, near, creature, until))
                    : near(stretch, creature, from, until)).ifPresent(near -> away.put(creature, near.distance()));
        }
        return away.entrySet().stream().sorted(Map.Entry.comparingByValue()).limit(Ranges.CREATURE_LIST.count()).map(Map.Entry::getKey).toList();
    }

    /** Whoever is in the area of the altar gets everything there. Out here nobody can see it, so people are asked first. */
    private boolean reaches(LivingEntity creature) {
        return kind != PathKind.STATE || !isServed(creature.position()) && (!(creature instanceof ServerPlayer person) || AutomaticMagic.allowsOnPath(signed.contains(person.getUUID())));
    }

    private boolean isServed(Vec3 where) {
        return kind == PathKind.STATE && Vec3.atCenterOf(anchor).closerThan(where, area);
    }

    /**
     * The place of the stretch that is nearest to somebody in its reach. The circle itself has the whole force, so it goes before
     * the line. Without the symbol of a limit only the start of a stretch counts.
     */
    Optional<Near> near(Stretch stretch, Entity entity, double from, double until) {
        Vec3 where = entity.position();
        Predicate<Set<Sign>> passes = passes(entity);
        List<Step> steps = stretch.line.steps();
        boolean root = stretch.from.equals(PathFloor.at(anchor));
        Vec3 start = root ? Vec3.atCenterOf(anchor) : point(stretch, 0);
        double first = start.distanceTo(where);
        Near best = first <= until && first >= from && inside(start, where, until) && passes.test(stretch.gates.getFirst()) ? new Near(start, 0, first) : null;
        if (signs.refined() == null || root && best != null) {
            return Optional.ofNullable(best);
        }
        for (int i = 1; i < steps.size(); i++) {
            if (!passes.test(stretch.gates.get(i))) {
                continue;
            }
            Vec3 point = point(stretch, i);
            int before = steps.get(i).before();
            if (before > 0 || !root) {
                // Between two blocks too, so that nobody is pushed in jerks.
                Vec3 other = point(stretch, before);
                Vec3 along = point.subtract(other);
                double part = part(where.subtract(other), along);
                point = other.add(along.scale(part));
            }
            double distance = point.distanceTo(where);
            if (distance <= until && distance >= from && inside(point, where, until) && (best == null || distance < best.distance() - 1.0E-9D)) {
                best = new Near(point, i, distance);
            }
        }
        return Optional.ofNullable(best);
    }

    /** True within the curves of the circle, which go along with each place of the line. */
    private boolean inside(Vec3 point, Vec3 where, double until) {
        return circle == null || circle.outline().isEmpty() || circle.outline().scaled(until / CorrespondenceRitual.plainReach(circle.until()))
                .holds(where.x - point.x, where.y - point.y, where.z - point.z);
    }

    /** How much of a way somebody has done. Chalk and the bar under it are in one place. */
    private static double part(Vec3 done, Vec3 way) {
        return way.lengthSqr() < 1.0E-9D ? 0.0D : Math.clamp(done.dot(way) / way.lengthSqr(), 0.0D, 1.0D);
    }

    // ---- along the line

    /** The first place where the line goes two ways without a node, for a magic that needs one. */
    Optional<BlockPos> fork() {
        return circle == null || circle.phrases().stream().noneMatch(PathRun::along) ? Optional.empty()
                : stretches.values().stream().filter(stretch -> stretch.line != null).flatMap(stretch -> stretch.line.fork().stream()).map(PathFloor::pos).findFirst();
    }

    /** Where a step of a stretch is. The line starts in the middle of the Anchor. */
    private Vec3 point(Stretch stretch, int index) {
        return stretch.points.get(index);
    }

    /** The place of the line that is nearest to somebody, on the way that this one took from the node. */
    private Optional<Near> onLine(ServerLevel level, Stretch stretch, LivingEntity creature, double until) {
        if (stretch.line == null) {
            return Optional.empty();
        }
        if (!passes(creature).test(stretch.gates.getFirst())) {
            return Optional.empty();
        }
        Near any = nearest(stretch, creature, 0);
        if (!signs.turned() && any.distance() <= until && stretch.line.after(0).size() > 1) {
            any = nearest(stretch, creature, exit(level, stretch, creature, any));
        }
        return Optional.of(any).filter(near -> near.distance() <= until);
    }

    /** @param branch only the line over this first block, 0 for all of them, or -1 for the start alone */
    private Near nearest(Stretch stretch, LivingEntity creature, int branch) {
        Vec3 where = creature.position();
        Predicate<Set<Sign>> passes = passes(creature);
        Vec3 start = point(stretch, 0);
        Near best = new Near(start, 0, start.distanceTo(where));
        List<Step> steps = stretch.line.steps();
        for (int i = 1; i < steps.size(); i++) {
            if (branch != 0 && stretch.line.branch(i) != branch || !passes.test(stretch.gates.get(i))) {
                continue;
            }
            Vec3 other = point(stretch, steps.get(i).before());
            Vec3 way = point(stretch, i).subtract(other);
            Vec3 point = other.add(way.scale(part(where.subtract(other), way)));
            double distance = point.distanceTo(where);
            if (distance < best.distance() - 1.0E-9D) {
                best = new Near(point, i, distance);
            }
        }
        return best;
    }

    /**
     * Each one goes out of a node another way than the one before, in turns, and stays on it. A way with a symbol of somebody is
     * for them alone, and they take no other.
     *
     * @param near where on the line it is now, or {@code null} for one that is still on its way to the node
     * @return the first step of that way, or -1 when none is for this one
     */
    private int exit(ServerLevel level, Stretch stretch, LivingEntity creature, @Nullable Near near) {
        List<Integer> open = stretch.line.after(0).stream().filter(way -> passes(creature).test(asked(stretch, way))).sorted().toList();
        int best = open.stream().mapToInt(way -> PathSigns.rank(own(stretch, way))).min().orElse(0);
        List<Integer> ways = open.stream().filter(way -> PathSigns.rank(own(stretch, way)) == best).toList();
        if (ways.isEmpty()) {
            return -1;
        }
        Exit known = stretch.exits.get(creature.getUUID());
        int chosen = known == null ? 0 : ways.stream().filter(way -> stretch.line.steps().get(way).at().equals(known.first())).findFirst().orElse(0);
        if (chosen == 0) {
            int here = near == null || near.index() == 0 ? 0 : stretch.line.branch(near.index());
            chosen = ways.contains(here) && near.point().distanceTo(point(stretch, 0)) > AT_NODE ? here
                    : ways.get(Math.floorMod(stretch.turn++, ways.size()));
        }
        stretch.exits.put(creature.getUUID(), new Exit(stretch.line.steps().get(chosen).at(), level.getGameTime()));
        return chosen;
    }

    /** Whom a way out of a node asks for as far as it goes, before the next node. */
    private static Set<Sign> asked(Stretch stretch, int way) {
        int last = way;
        for (int next = way; next >= 0; next = stretch.line.after(next).stream().findFirst().orElse(-1)) {
            last = next;
        }
        return stretch.gates.get(last);
    }

    private static Set<Sign> own(Stretch stretch, int way) {
        return asked(stretch, way).stream().filter(who -> !stretch.gates.getFirst().contains(who)).collect(Collectors.toSet());
    }

    /** Near a node only one of the stretches beside it leads somebody, or they would pull two ways. */
    private boolean owns(ServerLevel level, Stretch stretch, Near near, LivingEntity creature, double until) {
        List<Stretch> beside = new ArrayList<>();
        if (stretch.parent != null) {
            beside.add(stretches.get(stretch.parent));
        }
        stretch.ends.forEach(end -> beside.add(stretches.get(end.node())));
        for (Stretch other : beside) {
            if (other == null || other == stretch || other.line == null || other.line.steps().size() < 2) {
                continue;
            }
            double away = onLine(level, other, creature, until).map(Near::distance).orElse(Double.MAX_VALUE);
            boolean later = stretch.from.equals(other.parent) != signs.turned();
            if (away < near.distance() - 1.0E-6D || later && away <= near.distance() + 1.0E-6D) {
                return false;
            }
        }
        return stretch.line.steps().size() > 1;
    }

    /** @param top how high somebody has to be on the way to that place */
    private record Aim(Vec3 at, double top) {
    }

    /** The place on the line that is some blocks ahead of somebody. Past its end it goes straight on. {@code null} for who waits there. */
    @Nullable
    private Aim aim(ServerLevel level, Stretch stretch, Near near, LivingEntity creature) {
        double left = Ranges.PATH_AHEAD.now();
        boolean back = signs.turned();
        Stretch on = stretch;
        int index = near.index();
        Vec3 at = near.point();
        // Whoever stands on the very end goes on the way that the line came.
        Vec3 way = before(on, index) < 0 || back ? Vec3.ZERO : point(on, index).subtract(point(on, before(on, index))).normalize();
        Direction face = on.faces.get(index);
        double top = -Double.MAX_VALUE;
        // Between two blocks the next one is still ahead, and on the start it is the first one of a way.
        int next = back ? before(on, index) : index == 0 ? first(level, on, creature) : index;
        while (true) {
            if (next < 0) {
                Stretch other = back ? on.parent == null ? null : stretches.get(on.parent) : index == 0 ? null : stretches.get(on.line.steps().get(index).at());
                if (other == null || other.line == null || other == on) {
                    // Toward the Anchor it ends there.
                    return new Aim(stands(back ? at : at.add(way.scale(left)), face, creature), top);
                }
                At node = back ? on.from : other.from;
                on = other;
                index = back ? index(on, node) : 0;
                next = back ? before(on, index) : first(level, on, creature);
                if (next < 0) {
                    return new Aim(stands(back ? at : at.add(way.scale(left)), face, creature), top);
                }
            }
            if (!passes(creature).test(on.gates.get(next))) {
                // From here on it is for others.
                return at.subtract(creature.position()).horizontalDistance() < WAITS ? null : new Aim(stands(at, face, creature), top);
            }
            Vec3 point = point(on, next);
            double length = point.distanceTo(at);
            if (length > 1.0E-6D) {
                way = point.subtract(at).scale(1.0D / length);
            }
            face = on.faces.get(next);
            if (length >= left) {
                Vec3 there = stands(at.add(way.scale(left)), face, creature);
                return new Aim(there, Math.max(top, there.y));
            }
            left -= length;
            at = point;
            top = Math.max(top, stands(point, face, creature).y);
            index = next;
            next = back ? before(on, index) : on.line.after(index).stream().findFirst().orElse(-1);
        }
    }

    /** Where somebody stands who is at this place of the line: beside a wall, and with the head under a ceiling. */
    private static Vec3 stands(Vec3 at, Direction face, LivingEntity creature) {
        return face == Direction.DOWN ? at : face == Direction.UP ? at.subtract(0.0D, creature.getBbHeight(), 0.0D)
                : at.relative(face.getOpposite(), creature.getBbWidth() / 2.0D + GAP);
    }

    /** Whoever still has to go up is hardly pushed sideways, or the edge of a wall would hold them. */
    private static double sideways(LivingEntity creature, Aim target) {
        return target.top() - creature.getY() > LEVEL ? SIDEWAYS : Double.MAX_VALUE;
    }

    /** Lifts somebody as high as the line goes ahead of them and not higher, and lets them down softly where it goes down. */
    private static void climb(LivingEntity creature, Aim target, double strength) {
        double up = target.top() - creature.getY();
        if (up > LEVEL) {
            MovedPush.push(creature, new Vec3(0.0D, 1.0D, 0.0D), Math.min(strength, Math.sqrt(2.0D * creature.getGravity() * up) + creature.getGravity()));
            creature.resetFallDistance();
        } else if (target.at().y - creature.getY() < -LEVEL && !creature.onGround()) {
            MovedPush.push(creature, new Vec3(0.0D, 1.0D, 0.0D), -SOFTLY);
            creature.resetFallDistance();
        }
    }

    private static int before(Stretch stretch, int index) {
        return index < 0 ? -1 : stretch.line.steps().get(index).before();
    }

    private static int index(Stretch stretch, At node) {
        List<Step> steps = stretch.line.steps();
        return IntStream.range(0, steps.size()).filter(i -> steps.get(i).at().equals(node)).findFirst().orElse(-1);
    }

    private int first(ServerLevel level, Stretch stretch, LivingEntity creature) {
        List<Integer> ways = stretch.line.after(0);
        return ways.isEmpty() ? -1 : ways.size() == 1 ? ways.getFirst() : exit(level, stretch, creature, null);
    }

    /** To the right of the line, for somebody who stands on it. */
    private static Vec3 side(Stretch stretch, int index) {
        Step step = stretch.line.steps().get(index);
        if (step.before() < 0) {
            return Vec3.ZERO;
        }
        Vec3 along = stretch.points.get(index).subtract(stretch.points.get(step.before()));
        return new Vec3(-along.z, 0.0D, along.x).normalize();
    }

    // ---- what it costs

    /** Circles that a stretch is worth: one for its start, and with the symbol of a limit one for so many blocks of line. */
    double circles(Stretch stretch) {
        boolean root = stretch.from.equals(PathFloor.at(anchor));
        // The altar pays for its own area.
        double worth = signs.refined() == null || stretch.line == null ? 0.0D
                : kind != PathKind.STATE ? stretch.line.worth()
                : IntStream.range(1, stretch.line.steps().size()).filter(i -> !isServed(point(stretch, i))).mapToDouble(i -> stretch.line.steps().get(i).share()).sum();
        double line = worth / Prices.PATH_BLOCKS.now();
        return kind == PathKind.STATE && root ? line : signs.refined() == null ? 1.0D : line + (root ? 1.0D : 0.0D);
    }

    CirclePrice price(Stretch stretch) {
        return CirclePayment.price(written).part(circles(stretch));
    }

    /** @param part of those that it finds get it */
    private boolean pays(ServerLevel level, Stretch stretch, double part, boolean tries) {
        if (stretch.paid <= 0.0D) {
            if (stretch.unpaid && !tries) {
                return false;
            }
            if (!renews(level, stretch)) {
                if (!stretch.unpaid) {
                    level.playSound(null, PathFloor.pos(stretch.from), SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 0.7F);
                }
                stretch.unpaid = true;
                return false;
            }
            stretch.unpaid = false;
            stretch.paid += seconds();
        }
        stretch.paid -= part * every() / SECOND;
        return true;
    }

    /** The Cistern beside its node pays, or else the one of the node before, back to the Anchor. */
    private boolean renews(ServerLevel level, Stretch stretch) {
        CirclePrice price = price(stretch);
        Stretch payer = stretch;
        for (int i = 0; i <= stretches.size() && payer != null && payer.parent != null; i++) {
            if (CirclePayment.fromCistern(level, PathFloor.pos(payer.from), price)) {
                return true;
            }
            payer = stretches.get(payer.parent);
        }
        return level.isLoaded(anchor) && CirclePayment.renew(level, anchor, price).success();
    }

    void pay(double seconds) {
        root().ifPresent(stretch -> stretch.paid += seconds);
    }

    Optional<Stretch> root() {
        return Optional.ofNullable(stretches.get(PathFloor.at(anchor)));
    }

    // ---- what is seen

    /** More light where more of the force arrives. */
    private void show(ServerLevel level, Stretch stretch) {
        AABB seen = stretch.box(SPARKS_SEEN);
        for (ServerPlayer player : level.players()) {
            if (!seen.contains(player.position())) {
                continue;
            }
            List<Step> near = stretch.line.steps().stream().skip(1).filter(step -> Vec3.atCenterOf(PathFloor.pos(step.at())).closerThan(player.position(), SPARKS_SEEN)).toList();
            for (int i = 0; i < SPARKS && !near.isEmpty(); i++) {
                Step step = near.get(level.random.nextInt(near.size()));
                if (level.random.nextDouble() < step.share()) {
                    Vec3 at = PathFloor.point(level, PathFloor.pos(step.at()));
                    level.sendParticles(player, ParticleTypes.END_ROD, false, at.x, at.y + 0.15D, at.z, 1, 0.1D, 0.02D, 0.1D, 0.0D);
                }
            }
        }
    }

    // ---- saving

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("anchor", anchor.asLong());
        tag.putString("kind", kind.name());
        tag.putDouble("area", area);
        tag.putLongArray("signed", signed.stream().flatMapToLong(person -> java.util.stream.LongStream.of(person.getMostSignificantBits(), person.getLeastSignificantBits())).toArray());
        tag.putBoolean("lit", lit);
        tag.putBoolean("free", free);
        tag.put("drawing", AnchorDrawing.save(said));
        ListTag corners = new ListTag();
        for (Spot spot : spots) {
            CompoundTag one = new CompoundTag();
            one.putDouble("x", spot.x());
            one.putDouble("z", spot.z());
            corners.add(one);
        }
        tag.put("corners", corners);
        if (signs != null) {
            tag.put("signs", PathSignsTag.save(signs));
        }
        ListTag all = new ListTag();
        for (Stretch stretch : stretches.values()) {
            CompoundTag one = new CompoundTag();
            one.putLong("from", PathFloor.pos(stretch.from).asLong());
            if (stretch.parent != null) {
                one.putLong("parent", PathFloor.pos(stretch.parent).asLong());
            }
            one.putDouble("paid", stretch.paid);
            one.putString("asks", stretch.before.stream().map(Sign::id).sorted().collect(Collectors.joining(",")));
            one.putLongArray("ends", stretch.ends.stream().flatMapToLong(end -> java.util.stream.LongStream.of(PathFloor.pos(end.node()).asLong(), PathFloor.pos(end.before()).asLong())).toArray());
            all.add(one);
        }
        tag.put("stretches", all);
        return tag;
    }

    /** @return {@code null} for one that says nothing now */
    static PathRun load(CompoundTag tag) {
        PathRun run = new PathRun(BlockPos.of(tag.getLong("anchor")));
        run.said = AnchorDrawing.load(tag.getList("drawing", Tag.TAG_COMPOUND));
        run.spots = tag.getList("corners", Tag.TAG_COMPOUND).stream().map(CompoundTag.class::cast).map(one -> new Spot(one.getDouble("x"), one.getDouble("z"))).toList();
        run.signs = PathSignsTag.load(tag.getCompound("signs"));
        run.circle = CircleReading.of(run.said, run.spots, run.signs.hasWay());
        run.written = run.circle;
        run.kind = tag.getString("kind").equals(PathKind.STATE.name()) ? PathKind.STATE : PathKind.PUSH;
        if (run.kind == PathKind.STATE ? KeptCircle.of(run.circle).isEmpty() : !MovedPush.goesOn(run.circle)) {
            return null;
        }
        run.area = tag.getDouble("area");
        long[] names = tag.getLongArray("signed");
        run.signed = IntStream.range(0, names.length / 2).mapToObj(i -> new UUID(names[2 * i], names[2 * i + 1])).collect(Collectors.toUnmodifiableSet());
        run.lit = tag.getBoolean("lit");
        run.free = tag.getBoolean("free");
        for (Tag any : tag.getList("stretches", Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) any;
            Stretch stretch = new Stretch(PathFloor.at(BlockPos.of(one.getLong("from"))), one.contains("parent") ? PathFloor.at(BlockPos.of(one.getLong("parent"))) : null);
            stretch.paid = Math.clamp(one.getDouble("paid"), -1.0D, run.seconds());
            long[] ends = one.getLongArray("ends");
            List<End> known = new ArrayList<>();
            for (int i = 0; i + 1 < ends.length; i += 2) {
                known.add(new End(PathFloor.at(BlockPos.of(ends[i])), PathFloor.at(BlockPos.of(ends[i + 1]))));
            }
            stretch.ends = known;
            stretch.before = Arrays.stream(one.getString("asks").split(",")).flatMap(id -> Sign.fromId(id).stream()).collect(Collectors.toUnmodifiableSet());
            run.stretches.put(stretch.from, stretch);
        }
        return run;
    }
}
