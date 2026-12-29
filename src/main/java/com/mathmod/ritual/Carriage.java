package com.mathmod.ritual;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieceBlockEntity;
import com.mathmod.block.SolidPieces;
import com.mathmod.place.PlaceValue;
import com.mathmod.place.PlaceValues;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.seal.StructureWork;
import com.mathmod.seal.StructureWork.Plan;
import com.mathmod.solid.Carrying;
import com.mathmod.solid.Node;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import com.mathmod.terrain.TerrainRefusal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The piece that takes a structure somewhere. The first touch is a rehearsal: it shows where every block would stand, for what
 * price and what is in the way, and costs nothing. The second one does it, all or nothing.
 */
public final class Carriage {
    public static final String KEY = "ritual.mathmod.structure.";
    /** Blocks that a rehearsal shows. */
    private static final int MOST_SHOWN = 512;

    // Not saved.
    @Nullable
    private UUID asked;
    @Nullable
    private Asked shown;
    private long askedAt;

    /** What somebody was shown. Anything else has to be shown again. */
    private record Asked(Carrying said, BoundingBox box, @Nullable BlockPos goal, int blocks, int quarters) {
    }

    /** Everything about it now. Either is {@code null}. */
    private record Look(Plan plan, Component problem) {
    }

    private static ProgramExecutionResult no(String key, Object... arguments) {
        return new ProgramExecutionResult(false, KEY + key, List.of(arguments), Map.of(), Map.of());
    }

    public static Component problem(Carrying.Problem problem) {
        return Component.translatable(KEY + "problem." + problem.name().toLowerCase(java.util.Locale.ROOT));
    }

    private static Optional<BlockPos> point(ServerLevel level, BlockPos anchor, String name) {
        return PlaceValues.named(level, anchor, name).flatMap(known -> known.value().held() instanceof PlaceValue.Point point && point.dimension() == level.dimension() ? Optional.of(point.at()) : Optional.empty());
    }

    private static Look look(ServerLevel level, RuneAnchorBlockEntity anchor, ServerPlayer player, Carrying said) {
        BlockPos pos = anchor.getBlockPos();
        for (String name : said.goal().isEmpty() ? List.of(said.from(), said.to()) : List.of(said.from(), said.to(), said.goal())) {
            if (point(level, pos, name).isEmpty()) {
                return new Look(null, Component.translatable(KEY + "missing", name));
            }
        }
        if (said.how() == Carrying.How.OUTSIDE && !precious(level, anchor)) {
            return new Look(null, Component.translatable(KEY + "precious"));
        }
        BoundingBox box = StructureWork.box(point(level, pos, said.from()).orElseThrow(), point(level, pos, said.to()).orElseThrow()).orElse(null);
        if (box == null) {
            return new Look(null, Component.translatable(KEY + "too_long", Ranges.STRUCTURE_SIDE.count()));
        }
        Plan plan = StructureWork.plan(level, player, box, said, said.goal().isEmpty() ? null : point(level, pos, said.goal()).orElseThrow());
        return plan.ways().size() > Ranges.STRUCTURE_BLOCKS.count()
                ? new Look(null, Component.translatable(KEY + "too_many", plan.ways().size(), Ranges.STRUCTURE_BLOCKS.count())) : new Look(plan, null);
    }

    private static boolean precious(ServerLevel level, RuneAnchorBlockEntity anchor) {
        for (Node node : anchor.solid().orElseThrow().nodes()) {
            if (!(level.getBlockEntity(SolidPieces.place(anchor.getBlockPos(), node)) instanceof SolidPieceBlockEntity piece) || !SolidPieces.isPrecious(piece.block())) {
                return false;
            }
        }
        return true;
    }

    private static int price(Carrying said, Plan plan) {
        return Math.max(1, (int) Math.ceil(plan.ways().size() / Prices.STRUCTURE_BLOCKS.now())) * (said.how() == Carrying.How.OUTSIDE ? Prices.STRUCTURE_OUTSIDE.count() : 1);
    }

    /** Shows it, or does it. */
    public ProgramExecutionResult touch(ServerLevel level, RuneAnchorBlockEntity anchor, @Nullable ServerPlayer toucher) {
        if (toucher == null || toucher instanceof FakePlayer) {
            return no("in_person");
        }
        if (!toucher.getAbilities().mayBuild || !level.mayInteract(toucher, anchor.getBlockPos())) {
            return no("may_not_build");
        }
        Carrying said = anchor.carrying().orElseThrow();
        Look look = look(level, anchor, toucher, said);
        if (look.plan == null) {
            return no("no", look.problem);
        }
        Plan plan = look.plan;
        int price = price(said, plan);
        Asked now = new Asked(said, plan.box(), plan.goal(), plan.ways().size(), plan.before());
        long since = level.getGameTime() - askedAt;
        if (plan.refusal().isPresent() || !toucher.getUUID().equals(asked) || !now.equals(shown) || since > GreatDrill.ASKED || since < 0L) {
            show(level, toucher, plan);
            if (plan.refusal().isPresent()) {
                asked = null;
                TerrainRefusal why = plan.refusal().get();
                if (why.pos() != null) {
                    level.sendParticles(toucher, ParticleTypes.ANGRY_VILLAGER, true, why.pos().getX() + 0.5D, why.pos().getY() + 0.5D, why.pos().getZ() + 0.5D, 6, 0.3D, 0.3D, 0.3D, 0.0D);
                }
                return no("no", why.message());
            }
            asked = toucher.getUUID();
            shown = now;
            askedAt = level.getGameTime();
            what(said, plan).forEach(toucher::sendSystemMessage);
            return ProgramExecutionResult.success(KEY + "look");
        }
        if (since < GreatDrill.READ) {
            return ProgramExecutionResult.success(KEY + "look");
        }
        BlockPos pos = anchor.getBlockPos();
        boolean free = toucher.hasInfiniteMaterials();
        if (!free && !Passage.has(level, pos, price)) {
            return no("cistern_empty", price);
        }
        Optional<TerrainRefusal> refusal = StructureWork.commit(level, toucher, plan);
        if (refusal.isPresent()) {
            asked = null;
            return no("no", refusal.get().message());
        }
        if (!free) {
            Passage.pay(level, pos, price);
        }
        asked = null;
        flash(level, plan);
        return new ProgramExecutionResult(true, KEY + (plan.leaves() ? "left" : plan.comes() ? "back" : "done"), List.of(plan.ways().size()), Map.of(), Map.of());
    }

    /** True for a first touch, whose words are in the chat. */
    public static boolean shows(ProgramExecutionResult result) {
        return result.messageKey().equals(KEY + "look");
    }

    private static void show(ServerLevel level, ServerPlayer toucher, Plan plan) {
        dots(level, toucher, plan, plan.leaves() ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.WAX_ON, 2);
    }

    private static void flash(ServerLevel level, Plan plan) {
        for (ServerPlayer player : level.players()) {
            dots(level, player, plan, ParticleTypes.PORTAL, 4);
        }
        BlockPos middle = plan.goal() != null ? plan.goal() : plan.box().getCenter();
        level.playSound(null, middle, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.BLOCKS, 1.5F, plan.leaves() ? 0.5F : 0.8F);
    }

    /** On those that somebody could see from outside, evenly over all of them when they are many. */
    private static void dots(ServerLevel level, ServerPlayer to, Plan plan, ParticleOptions kind, int many) {
        java.util.Set<BlockPos> all = new java.util.HashSet<>();
        plan.ways().forEach(way -> all.add(at(plan, way)));
        List<BlockPos> seen = plan.ways().stream().map(way -> at(plan, way)).filter(pos -> java.util.Arrays.stream(net.minecraft.core.Direction.values()).anyMatch(side -> !all.contains(pos.relative(side)))).toList();
        for (int i = 0; i < seen.size(); i += Math.ceilDiv(seen.size(), MOST_SHOWN)) {
            BlockPos pos = seen.get(i);
            level.sendParticles(to, kind, true, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, many, 0.4D, 0.4D, 0.4D, 0.0D);
        }
    }

    private static BlockPos at(Plan plan, StructureWork.Way way) {
        return plan.leaves() ? way.from().at() : way.to();
    }

    /** What would happen, and for how much. */
    private static List<Component> what(Carrying said, Plan plan) {
        List<Component> lines = new ArrayList<>();
        BoundingBox box = plan.box();
        lines.add(Component.translatable(KEY + "takes", plan.ways().size(), box.getXSpan(), box.getYSpan(), box.getZSpan()));
        if (plan.leaves()) {
            lines.add(Component.translatable(KEY + "would_leave"));
        } else if (plan.comes()) {
            lines.add(Component.translatable(KEY + (plan.after() == 0 ? "would_return" : "would_return_mirrored")));
        } else if (plan.after() == 2) {
            lines.add(Component.translatable(KEY + "would_mirror"));
        } else if (said.eighths() > 0) {
            lines.add(Component.translatable(KEY + (said.how() == Carrying.How.TWISTS ? "would_twist" : "would_turn"), said.eighths()));
        }
        if (plan.goal() != null && !plan.leaves()) {
            lines.add(Component.translatable(KEY + "would_go", said.goal()));
        }
        lines.add(Component.translatable(KEY + "price", price(said, plan)));
        return lines;
    }

    /** The piece in words, for somebody who inspects it. */
    public static Component line(Carrying said) {
        Component what = said.how() == Carrying.How.TURNS && said.eighths() == 0 ? Component.translatable(KEY + "ready.goes", said.goal())
                : Component.translatable(KEY + "ready." + said.how().name().toLowerCase(java.util.Locale.ROOT), said.eighths());
        return Component.translatable(KEY + "ready", said.from(), said.to(), what);
    }

    public List<Component> describe(ServerPlayer player, RuneAnchorBlockEntity anchor) {
        List<Component> lines = new ArrayList<>();
        Carrying said = anchor.carrying().orElseThrow();
        lines.add(line(said));
        Look look = look(player.serverLevel(), anchor, player, said);
        if (look.plan == null) {
            lines.add(look.problem);
            return lines;
        }
        lines.addAll(what(said, look.plan));
        look.plan.refusal().map(TerrainRefusal::message).ifPresent(lines::add);
        return lines;
    }
}
