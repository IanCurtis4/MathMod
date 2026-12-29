package com.mathmod.errand;

import com.mathmod.MathMod;
import com.mathmod.environment.EnvironmentalFieldServices;
import com.mathmod.field.SamplePoint;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.registry.ModBlocks;
import com.mathmod.structure.Built;
import com.mathmod.structure.Cell;
import com.mathmod.structure.StructureScan;
import com.mathmod.tables.Ranges;
import com.mathmod.util.NamespacedId;
import java.util.function.ToDoubleFunction;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * How well a place keeps things in order. The field of the world comes first, and what somebody built adds to it: an old structure,
 * a construction with four sides alike, and a square that is paid for. A block can also say it by itself, as a heap of dregs does.
 * A Gnomon never asks here, only the field, or else Remainder would make more Remainder.
 *
 * @param degree  from 0 to 8
 * @param from    the block that says so, or {@code null} for the place
 * @param natural what the field of the world gives
 * @param old     what a structure of the world adds
 * @param built   what a construction around the place adds
 * @param kept    what squares nearby add
 */
public record Orders(int degree, @Nullable Block from, double natural, int old, int built, int kept) {
    private static final NamespacedId RESONANCE = NamespacedId.of("mathmod", "resonance");
    /** Structures that somebody put in order once. */
    public static final TagKey<Structure> ORDERED = TagKey.create(Registries.STRUCTURE, MathMod.id("ordered"));
    /** The order of a block itself. */
    public static final DataMapType<Block, Integer> BLOCKS = HeatEngine.degrees("block_order", Registries.BLOCK);
    /** What a construction has to be. */
    private static final String RULE = "mathmod:order";
    private static final int MOST = 8;
    /** Less than this in two blocks points nowhere. */
    private static final double FLAT = 1.0E-4D;
    /** The squares that work, by where their drawings are. Each says it again on every beat, so nothing is saved. */
    private static final Map<ServerLevel, Map<BlockPos, Kept>> KEPT = new WeakHashMap<>();

    /**
     * @param until the last tick for which it counts
     * @param paid  the last tick that is paid for
     */
    private record Kept(int dots, double reach, long until, long paid) {
    }

    /** What a reading tells: the place with all that adds to it, or a block that touches it and is farther from the field than that. */
    public static Orders at(ServerLevel level, BlockPos pos) {
        Orders said = here(level, pos, true);
        for (Direction side : Direction.values()) {
            BlockPos beside = pos.relative(side);
            said = level.isLoaded(beside) ? said.or(level.getBlockState(beside)) : said;
        }
        return said;
    }

    /** The same for a place that may have a block in it, which speaks too. Nobody builds around each block of a line, so that is not looked for. */
    static Orders on(ServerLevel level, BlockPos pos) {
        Orders said = here(level, pos, false).or(level.getBlockState(pos));
        for (Direction side : Direction.values()) {
            BlockPos beside = pos.relative(side);
            said = level.isLoaded(beside) ? said.or(level.getBlockState(beside)) : said;
        }
        return said;
    }

    /** Without any block that speaks for itself. */
    static Orders here(ServerLevel level, BlockPos pos, boolean whole) {
        double natural = natural(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
        int old = level.isLoaded(pos) && level.structureManager().getStructureWithPieceAt(pos, ORDERED).isValid() ? Ranges.ORDER_OLD.count() : 0;
        int built = whole && isBuilt(level, pos) ? Ranges.ORDER_BUILT.count() : 0;
        int kept = kept(level, pos);
        return new Orders((int) Math.clamp(Math.round(natural + old + built + kept), 0L, MOST), null, natural, old, built, kept);
    }

    /** This, or a block that is farther from it. Between two as far, the one in better order speaks. */
    private Orders or(BlockState state) {
        Integer block = of(state);
        return block != null && Warmth.farther(place(), block, degree) ? new Orders(block, state.getBlock(), natural, old, built, kept) : this;
    }

    /** What the place would say without a block. */
    private int place() {
        return (int) Math.clamp(Math.round(natural + old + built + kept), 0L, MOST);
    }

    @Nullable
    static Integer of(BlockState state) {
        return state.getBlockHolder().getData(BLOCKS);
    }

    /** What the field of the world gives, from 0 to 8 and not rounded. Resonance goes from about -1 to 1, and most places are near 0, as is one that is not loaded. */
    public static double natural(ServerLevel level, double x, double y, double z) {
        if (!level.isLoaded(BlockPos.containing(x, y, z))) {
            return natural(0.0D);
        }
        var session = EnvironmentalFieldServices.capture(level);
        return natural(session.snapshot().channel(EnvironmentalFieldServices.resolveChannel(RESONANCE)).isEmpty() ? 0.0D : session.sample(RESONANCE, new SamplePoint(x, y, z)));
    }

    /**
     * Where the field grows.
     *
     * @param way one block long
     * @param order what the field gives there
     */
    public record Arrow(Vec3 from, Vec3 way, double order) {
    }

    /** Arrows on an even grid around a place, which stays where it is while somebody walks. None where the field is flat, or is not loaded. */
    public static List<Arrow> arrows(ServerLevel level, BlockPos middle, int reach, int step) {
        var session = EnvironmentalFieldServices.capture(level);
        if (session.snapshot().channel(EnvironmentalFieldServices.resolveChannel(RESONANCE)).isEmpty()) {
            return List.of();
        }
        ToDoubleFunction<Vec3> field = at -> natural(session.sample(RESONANCE, new SamplePoint(at.x, at.y, at.z)));
        List<Arrow> arrows = new ArrayList<>();
        for (int x = Math.ceilDiv(middle.getX() - reach, step) * step; x <= middle.getX() + reach; x += step) {
            for (int z = Math.ceilDiv(middle.getZ() - reach, step) * step; z <= middle.getZ() + reach; z += step) {
                Vec3 from = new Vec3(x + 0.5D, middle.getY() + 0.5D, z + 0.5D);
                if (middle.getCenter().distanceTo(from) > reach || !level.isLoaded(BlockPos.containing(from))) {
                    continue;
                }
                Vec3 climb = new Vec3(field.applyAsDouble(from.add(1.0D, 0.0D, 0.0D)) - field.applyAsDouble(from.add(-1.0D, 0.0D, 0.0D)),
                        field.applyAsDouble(from.add(0.0D, 1.0D, 0.0D)) - field.applyAsDouble(from.add(0.0D, -1.0D, 0.0D)),
                        field.applyAsDouble(from.add(0.0D, 0.0D, 1.0D)) - field.applyAsDouble(from.add(0.0D, 0.0D, -1.0D)));
                if (climb.length() > FLAT) {
                    arrows.add(new Arrow(from, climb.scale(1.0D / climb.length()), field.applyAsDouble(from)));
                }
            }
        }
        return arrows;
    }

    static double natural(double resonance) {
        return Math.clamp(Ranges.ORDER_USUAL.now() + Ranges.ORDER_SPREAD.now() * resonance, 0.0D, MOST);
    }

    /** True with a construction around it that is the same on four sides and heavy enough. Anchors are no part of it, because one of them reads it. */
    private static boolean isBuilt(ServerLevel level, BlockPos pos) {
        return StructureScan.rule(level, RULE).filter(rule -> {
            String anchor = BuiltInRegistries.BLOCK.getKey(ModBlocks.RUNE_ANCHOR.get()).toString();
            Map<Cell, Built.Part> parts = new HashMap<>(StructureScan.standing(level, pos, rule).parts());
            parts.values().removeIf(part -> part.block().equals(anchor));
            return StructureScan.lacks(level, pos, rule, new Built(parts)).isEmpty();
        }).isPresent();
    }

    // ---- squares

    /**
     * A square that works for one more beat.
     *
     * @param minute what a whole minute costs
     * @return false when nobody pays for the next minute
     */
    public static boolean keep(ServerLevel level, BlockPos pos, int dots, double reach, int minute, Purse purse) {
        Map<BlockPos, Kept> all = KEPT.computeIfAbsent(level, any -> new HashMap<>());
        long now = level.getGameTime();
        Kept before = all.get(pos);
        long paid = before != null && before.dots >= dots ? before.paid : now;
        if (paid <= now) {
            if (!purse.covers(minute)) {
                all.remove(pos);
                return false;
            }
            purse.pay(minute);
            paid = now + 1200L;
        }
        all.put(pos.immutable(), new Kept(dots, reach, now + ErrandPost.SIGNAL_TICKS, paid));
        return true;
    }

    private static int kept(ServerLevel level, BlockPos pos) {
        Map<BlockPos, Kept> all = KEPT.get(level);
        if (all == null) {
            return 0;
        }
        long now = level.getGameTime();
        // A minute that is paid for is not lost when the network rests.
        all.values().removeIf(kept -> kept.until < now && kept.paid < now);
        // Two squares do not add up. The stronger one counts.
        return all.entrySet().stream().filter(entry -> entry.getValue().until >= now && entry.getKey().distSqr(pos) <= entry.getValue().reach * entry.getValue().reach)
                .mapToInt(entry -> entry.getValue().dots).max().orElse(0);
    }

    // ---- words

    /** Where it comes from: "4,3 do lugar + 2 da construção", or a block. */
    public Component why() {
        if (from != null) {
            return from.getName();
        }
        MutableComponent why = words("place", Math.round(natural * 10.0D) / 10.0D);
        add(why, "old", old);
        add(why, "built", built);
        add(why, "kept", kept);
        return why;
    }

    private static void add(MutableComponent why, String part, int dots) {
        if (dots > 0) {
            why.append(" + ").append(words(part, dots));
        }
    }

    private static MutableComponent words(String key, Object number) {
        return Component.translatable("block.mathmod.rune_anchor.circle.order." + key, ProgramMessageComponents.number(((Number) number).doubleValue()));
    }
}
