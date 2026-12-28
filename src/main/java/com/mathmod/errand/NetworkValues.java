package com.mathmod.errand;

import com.google.common.base.Suppliers;
import com.mathmod.drawing.Errand.Result;
import com.mathmod.drawing.Judgement;
import com.mathmod.drawing.Seal;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.errand.LogicPost.Thought;
import com.mathmod.figure.ChalkLine;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The values of a network, each from 0 to 8. On every beat all counts and judgements read what the beat before wrote, so a
 * value that comes back to its own judgement is a memory and never an endless loop.
 *
 * <p>A wire is a line of chalk blocks. It takes the value of the Anchor that it touches, or of the note that it ends at, and
 * brings it to each circle that it ends on. What it only crosses says nothing to it.
 */
public final class NetworkValues {
    /** How far a wire is followed, in blocks of line. */
    public static final int WIRE = 128;
    private static final String POS_TAG = "pos";
    private static final String INDEX_TAG = "index";
    private static final String VALUES_TAG = "values";

    private List<LogicPost> posts = List.of();
    private Map<PostId, Thought> thoughts = new HashMap<>();
    /** Read from the save, until the drawings that said them are found. */
    private final Map<PostId, int[]> saved = new HashMap<>();
    /** The chalk that takes a value, and where from. */
    private final Map<BlockPos, List<Tap>> taps = new HashMap<>();
    /** What reaches each circle without a symbol, by the number of the condition. */
    private final Map<PostId, Map<Integer, List<Tap>>> wires = new HashMap<>();

    /** Those of the other centers of the network, which share the names. */
    private List<NetworkValues> others = List.of();

    /** What the area of the center feels. */
    private Senses senses = Senses.NOWHERE;

    /** One value that a wire takes. */
    private record Tap(BlockPos pos, Result result) {
    }

    public List<LogicPost> posts() {
        return posts;
    }

    Senses senses() {
        return senses;
    }

    public void feelIn(Beads.Area area) {
        senses = new Senses(area);
    }

    public void join(List<NetworkValues> joined) {
        others = List.copyOf(joined);
    }

    /** What stands in the network now. What is only far away keeps its value. */
    public void look(ServerLevel level, List<LogicPost> found) {
        posts = List.copyOf(found);
        Set<PostId> here = new HashSet<>();
        for (LogicPost post : posts) {
            here.add(post.id());
            Thought before = thoughts.get(post.id());
            int[] kept = saved.remove(post.id());
            List<Result> results = post.results();
            if (before == null && kept != null && kept.length == results.size()) {
                Map<Result, Integer> values = new LinkedHashMap<>();
                for (int i = 0; i < kept.length; i++) {
                    values.put(results.get(i), Mth.clamp(kept[i], 0, Judgement.YES));
                }
                thoughts.put(post.id(), new Thought(ErrandReport.of(ErrandReport.State.WAITS), List.of(), values));
            } else if (before != null && !Set.copyOf(results).containsAll(before.results().keySet())) {
                // Another drawing stands there now.
                thoughts.remove(post.id());
            }
        }
        thoughts.keySet().removeIf(id -> !here.contains(id) && level.isLoaded(id.pos()));
        saved.keySet().removeIf(id -> level.isLoaded(id.pos()));
        follow(level);
    }

    /** Finds the wires. */
    private void follow(ServerLevel level) {
        taps.clear();
        wires.clear();
        for (LogicPost post : posts) {
            if (!post.sheet() && level.isLoaded(post.pos())) {
                tap(level, post);
            }
        }
        for (LogicPost post : posts) {
            if (post.judgement() == null || !level.isLoaded(post.pos())) {
                continue;
            }
            Map<Integer, List<Tap>> brought = new HashMap<>();
            for (int i = 0; i < post.judgement().conditions().size(); i++) {
                Judgement.Condition condition = post.judgement().conditions().get(i);
                if (condition.source() instanceof Judgement.Source.Wire) {
                    List<BlockPos> ends = ends(level, post.pos(), condition.circle());
                    if (!ends.isEmpty()) {
                        brought.put(i, ends.stream().flatMap(end -> on(level, end).stream()).distinct().toList());
                    }
                }
            }
            wires.put(post.id(), brought);
        }
    }

    /** A note may stand anywhere in a judgement. Redstone always comes from the Anchor, and so does its wire. */
    private void tap(ServerLevel level, LogicPost post) {
        List<Result> onAnchor = new ArrayList<>();
        if (post.judgement() == null) {
            onAnchor.addAll(post.results());
        } else {
            for (Judgement.Outcome outcome : post.judgement().outcomes()) {
                if (outcome.result() instanceof Result.Signal || outcome.result() instanceof Result.Call || outcome.result() instanceof Result.Note && outcome.spot().same(Spot.CENTER)) {
                    onAnchor.add(outcome.result());
                } else if (outcome.result() instanceof Result.Note) {
                    // The nearest blocks to the symbol, with the one under it.
                    for (BlockPos pos : around(post.pos(), outcome.spot(), 1.0D)) {
                        if (ChalkLine.isEnd(level, pos)) {
                            tap(pos, new Tap(post.pos(), outcome.result()));
                        }
                    }
                }
            }
        }
        for (Result result : onAnchor) {
            if (!(result instanceof Result.Named)) {
                ChalkLine.beside(level, post.pos()).forEach(pos -> tap(pos, new Tap(post.pos(), result)));
            }
        }
    }

    private void tap(BlockPos pos, Tap tap) {
        taps.computeIfAbsent(pos, any -> new ArrayList<>()).add(tap);
    }

    /** The first and last blocks of lines that lie on a circle. */
    private static List<BlockPos> ends(ServerLevel level, BlockPos anchor, Stroke.Circle circle) {
        return around(anchor, circle.center(), circle.radius() + 1.0D).stream()
                .filter(pos -> crosses(circle, pos.getX() - anchor.getX(), pos.getZ() - anchor.getZ()) && ChalkLine.isEnd(level, pos)).toList();
    }

    /** True when a circle goes through a block of the floor, counted from the Anchor. */
    static boolean crosses(Stroke.Circle circle, int x, int z) {
        double dx = Math.abs(x - circle.center().x());
        double dz = Math.abs(z - circle.center().z());
        return Math.hypot(Math.max(0.0D, dx - 0.5D), Math.max(0.0D, dz - 0.5D)) <= circle.radius()
                && Math.hypot(dx + 0.5D, dz + 0.5D) >= circle.radius();
    }

    /** The blocks whose middle is no farther than this from a spot, on each axis. */
    private static List<BlockPos> around(BlockPos anchor, Spot spot, double reach) {
        List<BlockPos> blocks = new ArrayList<>();
        for (int x = Mth.ceil(spot.x() - reach); x <= Mth.floor(spot.x() + reach); x++) {
            for (int z = Mth.ceil(spot.z() - reach); z <= Mth.floor(spot.z() + reach); z++) {
                blocks.add(anchor.offset(x, 0, z));
            }
        }
        return blocks;
    }

    private Set<Tap> on(ServerLevel level, BlockPos chalk) {
        Set<Tap> found = new HashSet<>();
        ChalkLine.of(level, chalk, WIRE).forEach(pos -> found.addAll(taps.getOrDefault(pos, List.of())));
        return found;
    }

    /** One beat. @param off those that a player turned off, which say nothing. @return true when a value changed */
    public boolean beat(ServerLevel level, ItemStore store, Predicate<PostId> off) {
        senses.refresh();
        Map<PostId, Thought> next = new HashMap<>(thoughts);
        Supplier<ItemStock> stock = Suppliers.memoize(() -> ItemStock.of(store.open(level)));
        for (LogicPost post : posts) {
            if (!level.isLoaded(post.pos())) {
                continue;
            }
            if (off.test(post.id())) {
                next.remove(post.id());
            } else {
                next.put(post.id(), post.think(level, store, stock, this, condition -> greatest(wires.getOrDefault(post.id(), Map.of()).getOrDefault(condition, List.of()))));
            }
        }
        boolean changed = !next.equals(thoughts);
        thoughts = next;
        return changed;
    }

    private int greatest(Iterable<Tap> brought) {
        int most = 0;
        for (Tap tap : brought) {
            most = Math.max(most, at(tap.pos, tap.result));
        }
        return most;
    }

    /** What an Anchor says for one of its symbols. The greatest one, when it has more than one count. */
    public int at(BlockPos pos, Result result) {
        return thoughts.entrySet().stream().filter(thought -> thought.getKey().pos().equals(pos))
                .mapToInt(thought -> thought.getValue().results().getOrDefault(result, 0)).max().orElse(0);
    }

    /** The greatest value that a drawing says, or nothing when it says none. */
    public OptionalInt greatest(BlockPos pos) {
        return thoughts.entrySet().stream().filter(thought -> thought.getKey().pos().equals(pos))
                .flatMap(thought -> thought.getValue().results().values().stream()).mapToInt(Integer::intValue).max();
    }

    /** The value of a name, or nothing when nobody gives it one. */
    public OptionalInt named(Seal seal) {
        Result name = new Result.Named(seal);
        return Stream.concat(Stream.of(this), others.stream()).flatMap(values -> values.thoughts.values().stream()).filter(thought -> thought.results().containsKey(name))
                .mapToInt(thought -> thought.results().get(name)).max();
    }

    /** True when a list has this name and says that there is nothing now. */
    boolean nothing(Seal seal) {
        Result name = new Result.Named(seal);
        return Stream.concat(Stream.of(this), others.stream()).anyMatch(values -> values.posts.stream().anyMatch(post -> post.results().contains(name)
                && Optional.ofNullable(values.thoughts.get(post.id())).filter(thought -> thought.report().state() == ErrandReport.State.NOTHING).isPresent()));
    }

    /** What the line of a chalk block brings, or nothing when no value goes into it. */
    public OptionalInt wire(ServerLevel level, BlockPos chalk) {
        Set<Tap> brought = on(level, chalk);
        return brought.isEmpty() ? OptionalInt.empty() : OptionalInt.of(greatest(brought));
    }

    /** False for a circle without a symbol where no line ends. */
    public boolean wired(PostId id, int condition) {
        return wires.getOrDefault(id, Map.of()).containsKey(condition);
    }

    /** The drawings whose value a wire brings to a circle of a judgement. */
    public Set<BlockPos> sources(PostId id, int condition) {
        return wires.getOrDefault(id, Map.of()).getOrDefault(condition, List.of()).stream().map(Tap::pos).collect(Collectors.toSet());
    }

    /** The judgements that a wire from a drawing reaches. */
    public Set<BlockPos> readers(BlockPos pos) {
        return wires.entrySet().stream().filter(wire -> wire.getValue().values().stream().flatMap(List::stream).anyMatch(tap -> tap.pos.equals(pos)))
                .map(wire -> wire.getKey().pos()).collect(Collectors.toSet());
    }

    /** What it said on the last beat, or {@code null}. */
    public Thought thought(PostId id) {
        return thoughts.get(id);
    }

    public void forget() {
        posts = List.of();
        others = List.of();
        senses = Senses.NOWHERE;
        thoughts = new HashMap<>();
        saved.clear();
        taps.clear();
        wires.clear();
    }

    public ListTag save() {
        ListTag all = new ListTag();
        Map<PostId, int[]> values = new HashMap<>(saved);
        thoughts.forEach((id, thought) -> values.put(id, ordered(thought)));
        values.forEach((id, numbers) -> {
            CompoundTag one = new CompoundTag();
            one.putLong(POS_TAG, id.pos().asLong());
            one.putInt(INDEX_TAG, id.index());
            one.putIntArray(VALUES_TAG, numbers);
            all.add(one);
        });
        return all;
    }

    private static int[] ordered(Thought thought) {
        return thought.results().values().stream().mapToInt(Integer::intValue).toArray();
    }

    public void load(ListTag all) {
        forget();
        for (Tag tag : all) {
            CompoundTag one = (CompoundTag) tag;
            saved.put(new PostId(BlockPos.of(one.getLong(POS_TAG)), one.getInt(INDEX_TAG)), one.getIntArray(VALUES_TAG));
        }
    }
}
