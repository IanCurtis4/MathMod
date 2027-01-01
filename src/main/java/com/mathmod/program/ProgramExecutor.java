package com.mathmod.program;

import java.util.function.Function;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RemainderSettings;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.dimension.DimensionConstants;
import com.mathmod.dimension.DimensionConstantsServices;
import com.mathmod.dimension.RangeEnvelope;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Chord;
import com.mathmod.drawing.Curve;
import com.mathmod.drawing.Outline;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.place.PlaceValues;
import com.mathmod.effect.SoulBoundEffect;
import com.mathmod.field.CastFieldSampleCache;
import com.mathmod.field.FieldCalculus;
import com.mathmod.field.FieldProviderPublication;
import com.mathmod.field.FieldProviderServices;
import com.mathmod.field.FieldSampleException;
import com.mathmod.field.FieldSampleValue;
import com.mathmod.field.FieldSampler;
import com.mathmod.field.FieldSamplingContext;
import com.mathmod.field.SampleBoundary;
import com.mathmod.field.SamplePlan;
import com.mathmod.field.SamplePlanResult;
import com.mathmod.field.SamplePlanner;
import com.mathmod.field.SamplePoint;
import com.mathmod.field.BuiltInFieldProviders;
import com.mathmod.environment.EnvironmentalFieldServices;
import com.mathmod.environment.EnvironmentalSampleReport;
import com.mathmod.errand.NetworkWords;
import com.mathmod.tables.Property;
import com.mathmod.tables.PropertyTable;
import com.mathmod.tables.Ranges;
import com.mathmod.util.NamespacedId;
import com.mathmod.registry.ModMobEffects;
import com.mathmod.ritual.AutomaticMagic;
import com.mathmod.ritual.CavalieriLathe;
import com.mathmod.ritual.HarmonicChoir;
import com.mathmod.ritual.HarmonicChoir.Chorus;
import com.mathmod.terrain.BlockChange;
import com.mathmod.terrain.TerrainRefusal;
import com.mathmod.terrain.TerrainWork;
import com.mathmod.runes.MathModRuneBootstrap;
import com.mathmod.runes.ProgramEdge;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;
import com.mathmod.runes.RuneDefinition;
import com.mathmod.figure.AnchorFigure;
import com.mathmod.figure.ChalkFigure;
import com.mathmod.knowledge.KnowledgeProgressService;
import com.mathmod.ritual.PathBook;
import com.mathmod.ritual.PathRun;
import com.mathmod.seal.SealCircle;
import com.mathmod.seal.SealHaul;
import com.mathmod.seal.SealWork;
import com.mathmod.seal.SealedContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.tags.FluidTags;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.DoubleSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;

public final class ProgramExecutor {
    private ProgramExecutor() {
    }

    public static ProgramExecutionResult execute(ItemStack stack, ServerPlayer caster) {
        ProgramGraph graph = ProgramStorage.get(stack)
                .orElseThrow(() -> new IllegalArgumentException("Talisman has no program"));
        return execute(graph, ProgramResources.get(stack), caster);
    }

    public static ProgramExecutionResult execute(ProgramGraph graph, ServerPlayer caster) {
        return execute(graph, List.of(), caster);
    }

    private static ProgramExecutionResult execute(ProgramGraph graph, List<ResourceSelection> resources, ServerPlayer caster) {
        CastModifiers modifiers = PlayerCastModifiers.snapshot(caster);
        ProgramCostPlan plan = PlayerProgramCosts.planFor(caster, graph, resources, modifiers);
        Optional<ProgramExecutionResult> refusal = CastCheck.refusal(new CastCheck.Cast(
                graph, modifiers.constants(), plan.budgetBonus(), "item.mathmod.programmed_talisman.execute_invalid"));
        if (refusal.isPresent()) {
            return refusal.get();
        }
        if (!plan.success()) {
            return ProgramExecutionResult.failure(ProgramCostResult.failure(plan));
        }
        if (hasFillMaterialConflict(graph, plan)) {
            return ProgramExecutionResult.failure("item.mathmod.programmed_talisman.execute_region_invalid");
        }

        try {
            new Runtime(graph, caster.serverLevel(), caster, caster.position(), null, modifiers.constants(), true).checkOutput();
        } catch (ProgramExecutionException exception) {
            return ProgramExecutionResult.failure(exception.messageKey(), exception.messageArguments());
        }

        Chorus chorus = Waves.push(graph) ? HarmonicChoir.around(caster).orElse(null) : null;
        double growth = GrownMatter.shapedBy(graph) ? CavalieriLathe.growth(caster) : 1.0D;
        // The spell may move the caster: what is left over stays where it was cast.
        ServerLevel level = caster.serverLevel();
        BlockPos place = caster.blockPosition();
        PlayerProgramCosts.CostEscrow escrow = PlayerProgramCosts.escrowPlanned(caster, plan);
        if (escrow == null) {
            return ProgramExecutionResult.failure("item.mathmod.programmed_talisman.execute_missing_items");
        }
        try {
            Runtime runtime = new Runtime(graph, level, caster, caster.position(), null, modifiers.constants(), false);
            runtime.growth = growth;
            runtime.enact(chorus);
            int stored = RemainderCisternBlockEntity.store(level, place, escrow.settle(caster.getRandom()));
            KnowledgeProgressService.recordSuccessfulCast(caster, plan);
            return runtime.success().withRemainderStored(stored);
        } catch (WorldNotRestoredException exception) {
            // The world kept a part of the effect, so it is paid for.
            escrow.settle(caster.getRandom());
            return ProgramExecutionResult.failure(exception.refusal.messageKey(), exception.refusal.messageArguments());
        } catch (ProgramExecutionException exception) {
            escrow.restore();
            return ProgramExecutionResult.failure(exception.messageKey(), exception.messageArguments());
        } catch (RuntimeException exception) {
            escrow.restore();
            throw exception;
        }
    }

    public static ProgramExecutionResult executeFromAnchor(ProgramGraph graph, ServerLevel level, Vec3 origin) {
        DimensionConstants constants = DimensionConstantsServices.forPlace(level, origin);
        Optional<ProgramExecutionResult> refusal = CastCheck.refusal(new CastCheck.Cast(graph, constants, 0, "block.mathmod.rune_anchor.execute_invalid"));
        if (refusal.isPresent()) {
            return refusal.get();
        }
        if (P9EffectPolicy.usesDefensiveAlchemy(graph, MathModRuneBootstrap.registry())) {
            return ProgramExecutionResult.failure("block.mathmod.rune_anchor.execute_p9_player_only");
        }

        BlockPos anchorPos = BlockPos.containing(origin);
        try {
            new Runtime(graph, level, null, origin, anchorPos, constants, true).checkOutput();
            Runtime runtime = new Runtime(graph, level, null, origin, anchorPos, constants, false);
            runtime.evaluate(graph.outputNodeId());
            if (runtime.remainderSpent > 0) {
                return new ProgramExecutionResult(true, "block.mathmod.rune_anchor.executed_remainder",
                        List.of(runtime.remainderSpent), Map.of(), Map.of(), runtime.saturations());
            }
            return ProgramExecutionResult.success("block.mathmod.rune_anchor.executed", runtime.saturations());
        } catch (ProgramExecutionException exception) {
            return ProgramExecutionResult.failure(exception.messageKey(), exception.messageArguments());
        }
    }

    /**
     * Enacts what the chalk circle around an Anchor says. The place pays, and only once it is clear that nothing is in
     * the way of the effect.
     *
     * @param circle one that was {@linkplain CircleReading#found() found}
     * @param caster "I" on the floor: who touched the Anchor or stepped on its trigger. {@code null} for anything else
     */
    public static ProgramExecutionResult executeCircle(CircleReading circle, ServerLevel level, BlockPos anchorPos, @Nullable ServerPlayer caster) {
        return executeCircle(circle, level, anchorPos, caster, null);
    }

    /** @param chorus the choir around the Anchor, which makes the waves of the circle stronger, or {@code null} */
    public static ProgramExecutionResult executeCircle(
            CircleReading circle, ServerLevel level, BlockPos anchorPos, @Nullable ServerPlayer caster, @Nullable Chorus chorus) {
        return executeCircle(circle, level, anchorPos, caster, chorus, true);
    }

    /** What would come of the circle now. Nothing is paid and nothing happens, and what a success says was not spent. */
    public static ProgramExecutionResult rehearseCircle(CircleReading circle, ServerLevel level, BlockPos anchorPos, @Nullable ServerPlayer caster) {
        return executeCircle(circle, level, anchorPos, caster, null, false);
    }

    /** @param really false to change nothing */
    private static ProgramExecutionResult executeCircle(CircleReading circle, ServerLevel level, BlockPos anchorPos, @Nullable ServerPlayer toucher,
                                                        @Nullable Chorus chorus, boolean really) {
        ServerPlayer caster = toucher;
        Optional<ProgramExecutionResult> refusal = refusal(circle, level).or(() -> forgotten(circle, level, anchorPos));
        if (refusal.isPresent()) {
            return refusal.get();
        }
        if (circle.phrases().getFirst().carriesSun()) {
            return ProgramExecutionResult.failure("ritual.mathmod.sun.needs_gnomon");
        }
        ProgramGraph graph = graph(circle, level, anchorPos);
        boolean carries = SealHaul.says(circle);
        boolean seals = SealCircle.says(circle);
        if ((carries || seals) && AutomaticMagic.is(toucher)) {
            // It changes the ground, so somebody has to answer for it.
            return ProgramExecutionResult.failure("block.mathmod.rune_anchor.circle." + (seals ? "seals_in_person" : "sealed_in_person"));
        }
        if (caster == null && graph.nodes().stream().anyMatch(node -> node.runeId().equals("mathmod:self_player"))) {
            AutomaticMagic.Self self = AutomaticMagic.self(level, anchorPos, circle);
            if (self.person() == null) {
                return self.refusal();
            }
            caster = self.person();
        }
        boolean notes = circle.phrases().getFirst().becomes() == Sign.NOTE;
        if (notes && measured(circle, level, anchorPos) < 1.0D) {
            return ProgramExecutionResult.failure("block.mathmod.rune_anchor.circle.counts_nothing");
        }
        DimensionConstants constants = DimensionConstantsServices.forPlace(level, Vec3.atCenterOf(anchorPos));
        Vec3 origin = Vec3.atCenterOf(anchorPos);
        try {
            new Runtime(graph, level, caster, origin, anchorPos, constants, true).checkOutput();
            if (carries || seals) {
                CirclePrice price = CirclePayment.price(circle, plain -> seals ? SealCircle.price(plain, SealCircle.around(level, anchorPos, circle)) : SealHaul.price(plain, SealHaul.around(level, anchorPos, circle)));
                if (really && CirclePayment.draw(level, circle).isEmpty()) {
                    ProgramExecutionResult payment = toucher.getAbilities().instabuild ? ProgramExecutionResult.success("") : CirclePayment.take(level, anchorPos, CirclePayment.again(price));
                    return payment.success() ? CirclePayment.missed(circle, payment) : payment;
                }
                return changeBlocks(level, anchorPos, toucher, price, seals, really, () -> new Runtime(graph, level, toucher, origin, anchorPos, constants, false).enact(null));
            }
            if (!really) {
                return toucher != null && toucher.getAbilities().instabuild ? ProgramExecutionResult.success("block.mathmod.rune_anchor.circle.executed")
                        : CirclePayment.refusal(level, anchorPos, CirclePayment.price(circle)).orElseGet(() -> ProgramExecutionResult.success("block.mathmod.rune_anchor.circle.executed"));
            }
            CirclePrice price = CirclePayment.price(circle);
            CircleReading acts = circle;
            if (!circle.luck().sure()) {
                // Nobody learns what would come out by not paying for it.
                Optional<ProgramExecutionResult> unpaid = toucher != null && toucher.getAbilities().instabuild ? Optional.empty() : CirclePayment.refusal(level, anchorPos, price);
                if (unpaid.isPresent()) {
                    return unpaid.get();
                }
                acts = CirclePayment.draw(level, circle).orElse(null);
                price = CirclePayment.drawn(price, acts);
            }
            // Who is only acted on does not pay, and does not make it free either.
            ProgramExecutionResult payment = toucher != null && toucher.getAbilities().instabuild
                    ? ProgramExecutionResult.success("block.mathmod.rune_anchor.circle." + (chorus == null ? "executed" : "sung"))
                    : chorus == null ? CirclePayment.take(level, anchorPos, price)
                    : CirclePayment.sing(level, anchorPos, price);
            if (payment.success() && acts == null) {
                return CirclePayment.missed(circle, payment);
            }
            // A count that becomes a note has nothing else to do.
            if (payment.success() && !notes) {
                new Runtime(acts == circle ? graph : graph(acts, level, anchorPos), level, caster, origin, anchorPos, constants, false).enact(chorus);
                if (toucher == null && caster != null) {
                    AutomaticMagic.tell(caster);
                }
            }
            return payment;
        } catch (ProgramExecutionException exception) {
            return ProgramExecutionResult.failure(exception.messageKey(), exception.messageArguments());
        }
    }

    /**
     * One of some circles that act at once, for which somebody else pays.
     *
     * @param really false to change nothing
     * @return why it can do nothing now, or empty
     */
    static Optional<ProgramExecutionResult> voice(CircleReading circle, ServerLevel level, BlockPos at, @Nullable ServerPlayer toucher, boolean really) {
        Optional<ProgramExecutionResult> refusal = refusal(circle, level).or(() -> forgotten(circle, level, at));
        if (refusal.isPresent()) {
            return refusal;
        }
        ProgramGraph graph = graph(circle, level, at);
        ServerPlayer caster = toucher;
        if (caster == null && graph.nodes().stream().anyMatch(node -> node.runeId().equals("mathmod:self_player"))) {
            AutomaticMagic.Self self = AutomaticMagic.self(level, at, circle);
            if (self.person() == null) {
                return Optional.of(self.refusal());
            }
            caster = self.person();
        }
        Vec3 origin = Vec3.atCenterOf(at);
        DimensionConstants constants = DimensionConstantsServices.forPlace(level, origin);
        try {
            new Runtime(graph, level, caster, origin, at, constants, true).checkOutput();
            CircleReading acts = really ? CirclePayment.draw(level, circle).orElse(null) : null;
            if (acts != null) {
                new Runtime(acts == circle ? graph : graph(acts, level, at), level, caster, origin, at, constants, false).enact(null);
                if (toucher == null && caster != null) {
                    AutomaticMagic.tell(caster);
                }
            }
            return Optional.empty();
        } catch (ProgramExecutionException exception) {
            return Optional.of(ProgramExecutionResult.failure(exception.messageKey(), exception.messageArguments()));
        }
    }

    /**
     * Enacts a circle around whoever holds it on a folded sheet. A place has paid for it already.
     *
     * @param gain how many times stronger a choir made its waves there, or 1
     */
    public static ProgramExecutionResult executeFolded(CircleReading circle, ServerPlayer caster, double gain) {
        ServerLevel level = caster.serverLevel();
        Optional<ProgramExecutionResult> refusal = refusal(circle, level);
        if (refusal.isPresent()) {
            return refusal.get();
        }
        ProgramGraph graph = CircleProgram.of(circle);
        DimensionConstants constants = DimensionConstantsServices.forPlace(level, caster.position());
        try {
            new Runtime(graph, level, caster, caster.position(), null, constants, true).checkOutput();
            CircleReading acts = CirclePayment.draw(level, circle).orElse(null);
            if (acts == null) {
                return CirclePayment.missed(circle, ProgramExecutionResult.success(""));
            }
            Runtime runtime = new Runtime(acts == circle ? graph : CircleProgram.of(acts), level, caster, caster.position(), null, constants, false);
            runtime.gain = gain;
            runtime.evaluate(runtime.graph.outputNodeId());
            return ProgramExecutionResult.success("fold.mathmod.cast", runtime.saturations());
        } catch (ProgramExecutionException exception) {
            return ProgramExecutionResult.failure(exception.messageKey(), exception.messageArguments());
        }
    }

    /** Ticks of rest after a circle, as after a talisman with the same proof. */
    public static int rest(CircleReading circle) {
        return CastCooldown.ticks(ProgramStorage.validate(CircleProgram.of(circle)).budgetUsed());
    }

    /** Another mod may still forbid it while the blocks go, so it is paid once they are there. */
    private static ProgramExecutionResult changeBlocks(ServerLevel level, BlockPos anchorPos, ServerPlayer toucher, CirclePrice price, boolean seals, boolean really, Runnable act) {
        ProgramExecutionResult done = ProgramExecutionResult.success("block.mathmod.rune_anchor.circle." + (seals ? "sealed" : "carried"));
        boolean free = toucher.getAbilities().instabuild;
        Optional<ProgramExecutionResult> unpaid = free ? Optional.empty() : CirclePayment.refusal(level, anchorPos, price);
        if (unpaid.isPresent() || !really) {
            return unpaid.orElse(done);
        }
        act.run();
        return free ? done : seals ? CirclePayment.seal(level, anchorPos, price) : CirclePayment.carry(level, anchorPos, price);
    }

    /**
     * What a circle would do if somebody touched its Anchor now, or a talisman if it was cast. Nothing is paid and nothing
     * happens.
     *
     * @param pushes  in blocks a tick, for each creature that would get one
     * @param reached every creature that would get something
     * @param given   the same creatures, by the rune that reaches them
     * @param start   where what is thrown leaves from
     * @param goal    where the caster, a mark or what is thrown would go to
     * @param thrown  the block that what is thrown is made of, or nothing
     * @param undone  the blocks that would be gone, or sealed
     * @param refusal why nothing would happen
     */
    public record Foresight(Map<Entity, Vec3> pushes, Set<Entity> reached, Map<String, Set<Entity>> given, Optional<Vec3> start, Optional<Vec3> goal,
                            String thrown, List<BlockPos> undone, Optional<ProgramExecutionResult> refusal) {
        private static Foresight none(ProgramExecutionResult refusal) {
            return new Foresight(Map.of(), Set.of(), Map.of(), Optional.empty(), Optional.empty(), "", List.of(), Optional.of(refusal));
        }
    }

    /** What a talisman would do in this hand now. Whether its cost could be paid does not matter here. */
    public static Foresight foresee(ProgramGraph graph, ServerPlayer caster) {
        DimensionConstants constants = PlayerCastModifiers.snapshot(caster).constants();
        Optional<ProgramExecutionResult> refusal = CastCheck.refusal(CastCheck.Cast.unpaid(graph, constants));
        if (refusal.isPresent()) {
            return Foresight.none(refusal.get());
        }
        try {
            Runtime runtime = new Runtime(graph, caster.serverLevel(), caster, caster.position(), null, constants, true);
            runtime.gain = Waves.push(graph) ? HarmonicChoir.around(caster).map(Chorus::gain).orElse(1.0D) : 1.0D;
            return runtime.foresee();
        } catch (ProgramExecutionException exception) {
            return Foresight.none(ProgramExecutionResult.failure(exception.messageKey(), exception.messageArguments()));
        }
    }

    /**
     * @param circle one of pushes and states
     * @param gain   how many times stronger a choir makes its waves, or 1
     */
    public static Foresight foresee(CircleReading circle, ServerLevel level, BlockPos anchorPos, ServerPlayer caster, double gain) {
        Optional<ProgramExecutionResult> refusal = refusal(circle, level).or(() -> forgotten(circle, level, anchorPos));
        if (refusal.isPresent()) {
            return Foresight.none(refusal.get());
        }
        try {
            Runtime runtime = new Runtime(graph(circle, level, anchorPos), level, caster, Vec3.atCenterOf(anchorPos), anchorPos,
                    DimensionConstantsServices.forPlace(level, Vec3.atCenterOf(anchorPos)), true);
            runtime.gain = gain;
            return runtime.foresee();
        } catch (ProgramExecutionException exception) {
            return Foresight.none(ProgramExecutionResult.failure(exception.messageKey(), exception.messageArguments()));
        }
    }

    /** The proof of a circle that is not {@link #forgotten}, with the points that its place knows. */
    private static ProgramGraph graph(CircleReading circle, ServerLevel level, BlockPos anchorPos) {
        return PathBook.counts(circle) && PathBook.counted(level, anchorPos).isPresent() ? CircleProgram.along(circle) : CircleProgram.of(circle, points(level, anchorPos));
    }

    private static Function<String, CircleProgram.Way> points(ServerLevel level, BlockPos anchorPos) {
        return name -> {
            Vec3 way = PlaceValues.way(level, anchorPos, name).orElseThrow();
            return new CircleProgram.Way(way.x, way.y, way.z);
        };
    }

    // ---- a circle on one creature of a list

    /** Why this circle could act on no creature of a list in this place. Empty when it can. */
    static Optional<ProgramExecutionResult> refusalOnEach(CircleReading circle, ServerLevel level, BlockPos anchorPos, @Nullable ServerPlayer caster) {
        ProgramGraph graph = CircleProgram.onEach(circle);
        return CastCheck.refusal(new CastCheck.Cast(graph, DimensionConstantsServices.forLevel(level), 0, "block.mathmod.rune_anchor.circle.too_long"))
                .or(() -> forgotten(circle, level, anchorPos))
                .or(() -> caster != null || graph.nodes().stream().noneMatch(node -> node.runeId().equals("mathmod:self_player")) ? Optional.empty()
                        : Optional.of(ProgramExecutionResult.failure("errand.mathmod.act.needs_player")));
    }

    /** What this creature would get now, or why it would get nothing. Nothing happens. */
    static Foresight foreseeOn(LivingEntity target, CircleReading circle, ServerLevel level, BlockPos anchorPos, @Nullable ServerPlayer caster) {
        try {
            return on(target, circle, level, anchorPos, caster, true, false).foresee();
        } catch (ProgramExecutionException exception) {
            return Foresight.none(ProgramExecutionResult.failure(exception.messageKey(), exception.messageArguments()));
        }
    }

    /** After {@link #foreseeOn}, in the same tick, and paid. @param soft true when a player lands without harm @return whether it got something */
    static boolean enactOn(LivingEntity target, CircleReading circle, ServerLevel level, BlockPos anchorPos, @Nullable ServerPlayer caster, boolean soft) {
        try {
            on(target, circle, level, anchorPos, caster, false, soft).enact(null);
            return true;
        } catch (ProgramExecutionException exception) {
            return false;
        }
    }

    private static Runtime on(LivingEntity target, CircleReading circle, ServerLevel level, BlockPos anchorPos, @Nullable ServerPlayer caster, boolean preview, boolean soft) {
        Runtime runtime = new Runtime(CircleProgram.onEach(circle, points(level, anchorPos)), level, caster, Vec3.atCenterOf(anchorPos), anchorPos,
                DimensionConstantsServices.forPlace(level, Vec3.atCenterOf(anchorPos)), preview);
        runtime.valuesByNode.put(CircleProgram.EACH, List.of(target));
        runtime.soft = soft;
        return runtime;
    }

    /** A circle that goes to a point stops when nobody knows the point any more, and says which one. */
    private static Optional<ProgramExecutionResult> forgotten(CircleReading circle, ServerLevel level, BlockPos anchorPos) {
        return PlaceValues.missing(circle.phrases(), level, anchorPos).map(name -> ProgramExecutionResult.failure("block.mathmod.rune_anchor.circle.forgotten", name));
    }

    /** Why this circle can do nothing in this place, whoever is around. Empty when it can. */
    public static Optional<ProgramExecutionResult> refusal(CircleReading circle, ServerLevel level) {
        return CastCheck.refusal(new CastCheck.Cast(CircleProgram.of(circle), DimensionConstantsServices.forLevel(level), 0, "block.mathmod.rune_anchor.circle.too_long"));
    }

    /**
     * Gives one creature the state that a circle writes, for the time that it writes, also when it still has some left. An
     * altar chose the creature and paid.
     *
     * @param circle one with a single phrase, which keeps a state
     */
    public static void keep(CircleReading circle, ServerLevel level, BlockPos anchorPos, LivingEntity target) {
        ServerPlayer caster = target instanceof ServerPlayer player ? player : null;
        try {
            new Runtime(CircleProgram.of(circle), level, caster, Vec3.atCenterOf(anchorPos), anchorPos,
                    DimensionConstantsServices.forPlace(level, Vec3.atCenterOf(anchorPos)), false).keepFor(target);
        } catch (ProgramExecutionException exception) {
            // This creature cannot have the state now. The altar looks again at its next beat.
        }
    }

    /** What a circle counts now, without the signal that it would give. @param circle one that measures, and becomes a signal or a note */
    public static double measured(CircleReading circle, ServerLevel level, BlockPos anchorPos) {
        try {
            Runtime runtime = new Runtime(graph(circle, level, anchorPos), level, null, Vec3.atCenterOf(anchorPos), anchorPos,
                    DimensionConstantsServices.forPlace(level, Vec3.atCenterOf(anchorPos)), true);
            return runtime.evaluate(runtime.source(runtime.graph.outputNodeId(), "power")) instanceof Number number ? number.doubleValue() : 0.0D;
        } catch (ProgramExecutionException exception) {
            // As a mean of nothing.
            return 0.0D;
        }
    }

    private static boolean hasFillMaterialConflict(ProgramGraph graph, ProgramCostPlan plan) {
        for (ProgramNode node : graph.nodes()) {
            if (!node.runeId().equals("mathmod:fill_region")) {
                continue;
            }
            try {
                ItemStack material = new ItemStack(ItemSelectors.exactItem(
                        node.constants().getOrDefault("material", "minecraft:stone")
                ));
                for (ProgramCostLine line : plan.lines()) {
                    if (line.consumed() && ItemSelectors.matches(material, line.selector())) {
                        return true;
                    }
                }
            } catch (IllegalArgumentException exception) {
                return true;
            }
        }
        return false;
    }

    private static final class Runtime {
        private final ProgramGraph graph;
        private final ServerLevel level;
        private final ServerPlayer caster;
        private final Vec3 origin;
        private final BlockPos anchorPos;
        private final DimensionConstants constants;
        /** Observes only: a rune that would consume something returns its value without doing it. */
        private final boolean preview;
        private int remainderSpent;
        /** The creature that an altar gives its state to, in the place of the ones that the proof looks for. */
        private LivingEntity kept;
        /** How many times stronger the waves are, because a choir sings along. */
        private double gain = 1.0D;
        /** True when whoever is pushed did not ask for it, and so lands without harm. */
        private boolean soft;
        /** How many times larger what is shaped out of blocks may get, because it is cast inside of a Lathe. */
        private double growth = 1.0D;
        /** Blocks that this cast took away. */
        private int undone;
        /** The block that was sealed, or {@code null}. */
        @Nullable
        private SealedContent sealed;
        private ChalkFigure figure;
        private final Map<String, ProgramNode> nodesById = new HashMap<>();
        private final Map<String, RuneDefinition> definitionsByNode = new HashMap<>();
        private final Map<String, Object> valuesByNode = new HashMap<>();
        private final CastFieldSampleCache fieldSampleCache = new CastFieldSampleCache();
        private final FieldProviderPublication fieldProviders = FieldProviderServices.snapshot();
        private final Map<String, ProgramSaturation> saturations = new java.util.LinkedHashMap<>();

        private Runtime(ProgramGraph graph, ServerLevel level, ServerPlayer caster, Vec3 origin, BlockPos anchorPos, DimensionConstants constants, boolean preview) {
            this.preview = preview;
            this.graph = graph;
            this.level = level;
            this.caster = caster;
            this.origin = origin;
            this.anchorPos = anchorPos;
            this.constants = constants;
            for (ProgramNode node : graph.nodes()) {
                nodesById.put(node.id(), node);
                ProgramStorage.definition(node.runeId()).ifPresent(definition -> definitionsByNode.put(node.id(), definition));
            }
            ProgramNormalizer.normalize(graph, MathModRuneBootstrap.registry())
                    .valuesByNode()
                    .forEach((nodeId, value) -> valuesByNode.put(nodeId, value.runtimeValue()));
        }

        /** Enacts the whole proof, with the choir around it when there is one. */
        private void enact(@Nullable Chorus chorus) {
            gain = chorus == null ? 1.0D : chorus.gain();
            evaluate(graph.outputNodeId());
            if (chorus != null) {
                chorus.sing(level);
            }
        }

        private Object evaluate(String nodeId) {
            if (valuesByNode.containsKey(nodeId)) {
                return valuesByNode.get(nodeId);
            }

            ProgramNode node = nodesById.get(nodeId);
            if (node == null) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_missing_node");
            }
            RuneDefinition definition = definitionsByNode.get(node.id());
            if (definition == null) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_missing_node");
            }

            Object value = switch (definition.executorKey()) {
                case "constant_number" -> constantNumber(node);
                case "vector_from_numbers" -> new Vec3(
                        numberInput(node, "x"),
                        numberInput(node, "y"),
                        numberInput(node, "z")
                );
                case "self_player" -> {
                    if (caster == null) {
                        throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_missing_player");
                    }
                    yield caster;
                }
                case "player_position" -> playerInput(node, "player").position();
                case "look_vector" -> playerInput(node, "player").getLookAngle();
                case "player_frame" -> playerFrame(node);
                case "transform_local_vector" -> transformLocalVector(node);
                case "scale_vector" -> vectorInput(node, "vector").scale(numberInput(node, "factor"));
                case "number_add" -> numberInput(node, "a") + numberInput(node, "b");
                case "number_subtract" -> numberInput(node, "a") - numberInput(node, "b");
                case "number_multiply" -> numberInput(node, "a") * numberInput(node, "b");
                case "number_divide" -> divide(numberInput(node, "a"), numberInput(node, "b"));
                case "number_clamp" -> clampNumber(node);
                case "number_round" -> (double) Math.round(numberInput(node, "value"));
                case "number_abs" -> scalarNumber("number_abs", numberInput(node, "value"));
                case "number_min" -> scalarNumber("number_min", numberInput(node, "a"), numberInput(node, "b"));
                case "number_max" -> scalarNumber("number_max", numberInput(node, "a"), numberInput(node, "b"));
                case "number_power" -> scalarNumber("number_power", numberInput(node, "base"), numberInput(node, "exponent"));
                case "number_sqrt" -> scalarNumber("number_sqrt", numberInput(node, "value"));
                case "number_log" -> scalarNumber("number_log", numberInput(node, "value"), numberInput(node, "base"));
                case "number_exp" -> scalarNumber("number_exp", numberInput(node, "value"));
                case "number_atan2" -> scalarNumber("number_atan2", numberInput(node, "y"), numberInput(node, "x"));
                case "number_lerp" -> scalarNumber("number_lerp", numberInput(node, "a"), numberInput(node, "b"), numberInput(node, "t"));
                case "number_at_least" -> ScalarOperations.atLeast(numberInput(node, "value"), numberInput(node, "threshold"));
                case "number_select" -> booleanInput(node, "condition")
                        ? scalarNumber("number_select", 1.0D, numberInput(node, "when_true"), numberInput(node, "when_false"))
                        : scalarNumber("number_select", 0.0D, numberInput(node, "when_true"), numberInput(node, "when_false"));
                case "number_sin" -> mathematicalNumber(
                        () -> MathematicalOperations.sine(numberInput(node, "angle"))
                );
                case "number_cos" -> mathematicalNumber(
                        () -> MathematicalOperations.cosine(numberInput(node, "angle"))
                );
                case "living_density_field" -> new ScalarFieldValue(BuiltInFieldProviders.LIVING_DENSITY);
                case "environmental_field" -> AttributeFieldValue.INSTANCE;
                case "project_environmental_channel" -> projectEnvironmentalChannel(node);
                case "field_gradient" -> fieldGradient(node);
                case "dimensional_survey" -> dimensionalSurvey();
                case "finite_difference" -> mathematicalNumber(
                        () -> MathematicalOperations.finiteDifference(
                                numberInput(node, "start"),
                                numberInput(node, "end"),
                                numberInput(node, "step")
                        )
                );
                case "simpson_integral" -> mathematicalNumber(
                        () -> MathematicalOperations.simpsonIntegral(
                                numberInput(node, "start"),
                                numberInput(node, "midpoint"),
                                numberInput(node, "end"),
                                numberInput(node, "width")
                        )
                );
                case "vector_add" -> vectorInput(node, "a").add(vectorInput(node, "b"));
                case "vector_subtract" -> vectorInput(node, "a").subtract(vectorInput(node, "b"));
                case "vector_normalize" -> normalize(vectorInput(node, "vector"));
                case "vector_length" -> vectorInput(node, "vector").length();
                case "vector_dot" -> vectorInput(node, "a").dot(vectorInput(node, "b"));
                case "vector_cross" -> mathematicalVector(
                        () -> MathematicalOperations.cross(
                                operationVector(vectorInput(node, "a")),
                                operationVector(vectorInput(node, "b"))
                        )
                );
                case "vector_project" -> mathematicalVector(
                        () -> MathematicalOperations.project(
                                operationVector(vectorInput(node, "vector")),
                                operationVector(vectorInput(node, "onto"))
                        )
                );
                case "vector_reflect" -> mathematicalVector(
                        () -> MathematicalOperations.reflect(
                                operationVector(vectorInput(node, "vector")),
                                operationVector(vectorInput(node, "normal"))
                        )
                );
                case "vector_distance" -> vectorInput(node, "a").distanceTo(vectorInput(node, "b"));
                case "cyclic_element" -> mathematical(
                        () -> MathematicalOperations.cyclicElement(
                                numberInput(node, "order"),
                                numberInput(node, "value")
                        )
                );
                case "cyclic_compose" -> mathematical(
                        () -> cyclicElementInput(node, "a").compose(cyclicElementInput(node, "b"))
                );
                case "cyclic_inverse" -> cyclicElementInput(node, "element").inverse();
                case "cyclic_rotate_y" -> mathematicalVector(
                        () -> MathematicalOperations.rotateY(
                                operationVector(vectorInput(node, "vector")),
                                cyclicElementInput(node, "element")
                        )
                );
                case "figure_turn" -> new CyclicGroupElement(figure().corners(), figure().step());
                case "figure_radius" -> figure().radius();
                case "sphere_region" -> sphereRegion(node);
                case "curve_region" -> curveRegion(node);
                case "box_region" -> boxRegion(node);
                case "region_union" -> new UnionSpatialRegion(
                        regionInput(node, "first"), regionInput(node, "second")
                );
                case "region_intersection" -> new IntersectionSpatialRegion(
                        regionInput(node, "first"), regionInput(node, "second")
                );
                case "region_difference" -> new DifferenceSpatialRegion(
                        regionInput(node, "first"), regionInput(node, "second")
                );
                case "solid_of_revolution" -> solidOfRevolution(node);
                case "fill_region" -> fillRegion(node);
                case "disintegrate_region" -> disintegrateRegion(node);
                case "seal_block" -> sealBlock(node);
                case "seal_blocks" -> sealBlocks(node);
                case "materialize_construct" -> materializeConstruct(node);
                case "compress_construct" -> constructBodyInput(node, "body").compress(numberInput(node, "scale"));
                case "spin_construct" -> spinConstruct(node);
                case "launch_construct" -> launchConstruct(node);
                case "region_contains" -> regionInput(node, "region").contains(vectorInput(node, "position"));
                case "sample_region" -> sampleRegion(node);
                case "raycast_block" -> raycastBlock(node);
                case "ray_hit_position" -> rayHitPosition(node);
                case "blink_self_to_hit" -> blinkSelfToHit(node);
                case "carry_sun" -> throw new ProgramExecutionException("ritual.mathmod.sun.needs_gnomon");
                case "carry_sealed" -> carrySealed(node);
                case "anchor_origin" -> origin;
                case "consume_nearby_item" -> consumeNearbyItem(node);
                case "spawn_item" -> spawnItem(node);
                case "pulse_nearby_entities" -> pulseNearbyEntities(node);
                case "nearby_entities" -> nearbyEntities(node);
                case "sense_nearby_entities" -> senseNearbyEntities(node);
                case "filter_entities" -> filterEntities(node);
                case "filter_entities_in_region" -> filterEntitiesInRegion(node);
                case "nearest_entities" -> nearestEntities(node);
                case "farthest_entities" -> farthestEntities(node);
                case "entity_positions" -> entityPositions(node);
                case "entity_velocities" -> entityVelocities(node);
                case "vector_lengths" -> vectorLengths(node);
                case "sum_numbers" -> sumNumbers(node);
                case "mean_number" -> meanNumber(node);
                case "max_number" -> maxNumber(node);
                case "count_entities" -> (double) entityListInput(node, "entities").size();
                case "nearby_blocks" -> nearbyBlocks(node);
                case "block_positions" -> blockPositions(node);
                case "filter_blocks_in_region" -> filterBlocksInRegion(node);
                case "count_blocks" -> (double) blockPosListInput(node, "blocks").size();
                case "average_position" -> averagePosition(node);
                case "emit_anchor_redstone" -> emitAnchorRedstone(node);
                case "push_entities_plan" -> pushEntitiesPlan(node);
                case "push_entities_from_plan" -> pushEntitiesFromPlan(node);
                case "push_entities_along_plan" -> pushEntitiesAlongPlan(node);
                case "write_property_plan" -> writePropertyPlan(node);
                case "player_as_entity_list" -> List.of(playerInput(node, "player"));
                case "heal_entities_plan" -> healEntitiesPlan(node);
                case "cleanse_entities_plan" -> cleanseEntitiesPlan(node);
                case "resistance_entities_plan" -> defensiveStatusEffectPlan(
                        node,
                        MobEffects.DAMAGE_RESISTANCE,
                        ParticleTypes.ENCHANT
                );
                case "absorption_entities_plan" -> defensiveStatusEffectPlan(
                        node,
                        MobEffects.ABSORPTION,
                        ParticleTypes.HEART
                );
                case "speed_entities_plan" -> statusEffectPlan(
                        node,
                        MobEffects.MOVEMENT_SPEED,
                        Ranges.BENEFICIAL_SECONDS.ticks(),
                        true,
                        ParticleTypes.ELECTRIC_SPARK
                );
                case "invisibility_entities_plan" -> statusEffectPlan(
                        node,
                        MobEffects.INVISIBILITY,
                        Ranges.BENEFICIAL_SECONDS.ticks(),
                        true,
                        ParticleTypes.POOF
                );
                case "night_vision_entities_plan" -> statusEffectPlan(
                        node,
                        MobEffects.NIGHT_VISION,
                        Ranges.BENEFICIAL_SECONDS.ticks(),
                        true,
                        ParticleTypes.GLOW
                );
                case "wither_entities_plan" -> statusEffectPlan(
                        node,
                        MobEffects.WITHER,
                        Ranges.HARMFUL_SECONDS.ticks(),
                        false,
                        ParticleTypes.SMOKE
                );
                case "soul_bind_entities_plan" -> soulBindEntitiesPlan(node);
                case "vital_infusion_plan" -> statusEffectPlan(
                        node,
                        ModMobEffects.VITAL_INFUSION,
                        Ranges.BENEFICIAL_SECONDS.ticks(),
                        true,
                        ParticleTypes.WAX_ON
                );
                case "parsimony_plan" -> statusEffectPlan(
                        node,
                        ModMobEffects.PARSIMONY,
                        Ranges.METAMAGIC_SECONDS.ticks(),
                        true,
                        ParticleTypes.ENCHANT
                );
                case "conservation_plan" -> statusEffectPlan(
                        node,
                        ModMobEffects.CONSERVATION,
                        Ranges.METAMAGIC_SECONDS.ticks(),
                        true,
                        ParticleTypes.ELECTRIC_SPARK
                );
                case "combine_effect_plans" -> new CompositeEffectPlan(List.of(
                        effectPlanInput(node, "first"),
                        effectPlanInput(node, "second")
                ));
                case "execute_effect_plan" -> executeEffectPlan(node);
                case "push_self" -> pushSelf(node);
                case "debug_marker" -> debugMarker(node);
                default -> throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_unsupported");
            };

            valuesByNode.put(nodeId, value);
            return value;
        }

        private double constantNumber(ProgramNode node) {
            String value = node.constants().getOrDefault("value", "0");
            try {
                double parsed = Double.parseDouble(value);
                if (!Double.isFinite(parsed)) {
                    throw new NumberFormatException("Non-finite number");
                }
                return parsed;
            } catch (NumberFormatException exception) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_constant");
            }
        }

        private double divide(double a, double b) {
            if (Math.abs(b) < 0.0000001D) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_math_error");
            }
            return a / b;
        }

        private double clampNumber(ProgramNode node) {
            double value = numberInput(node, "value");
            double min = numberInput(node, "min");
            double max = numberInput(node, "max");
            if (min > max) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_math_error");
            }
            return clamp(value, min, max);
        }

        private double mathematicalNumber(DoubleSupplier operation) {
            try {
                return operation.getAsDouble();
            } catch (IllegalArgumentException exception) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_math_error");
            }
        }

        private double scalarNumber(String executorKey, double... values) {
            return mathematicalNumber(() -> ScalarOperations.number(executorKey, values));
        }

        private <T> T mathematical(Supplier<T> operation) {
            try {
                return operation.get();
            } catch (IllegalArgumentException exception) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_math_error");
            }
        }

        private Vec3 mathematicalVector(Supplier<MathematicalOperations.Vector> operation) {
            MathematicalOperations.Vector vector = mathematical(operation);
            return finiteVector(new Vec3(vector.x(), vector.y(), vector.z()));
        }

        private static MathematicalOperations.Vector operationVector(Vec3 vector) {
            return new MathematicalOperations.Vector(vector.x, vector.y, vector.z);
        }

        private Vec3 normalize(Vec3 vector) {
            if (vector.lengthSqr() < 0.0000001D) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_math_error");
            }
            return vector.normalize();
        }

        private CoordinateFrame playerFrame(ProgramNode node) {
            ServerPlayer player = playerInput(node, "player");
            Vec3 horizontalLook = Vec3.directionFromRotation(0.0F, player.getYRot());
            try {
                return CoordinateFrame.horizontal(horizontalLook.x, horizontalLook.z);
            } catch (IllegalArgumentException exception) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_math_error");
            }
        }

        private Vec3 transformLocalVector(ProgramNode node) {
            Vec3 local = vectorInput(node, "vector");
            CoordinateFrame.Axis world = frameInput(node, "frame").toWorld(local.x, local.y, local.z);
            return finiteVector(new Vec3(world.x(), world.y(), world.z()));
        }

        /** The chalk figure around the Anchor, read once per proof. */
        private ChalkFigure figure() {
            if (figure == null) {
                if (anchorPos == null) {
                    throw new ProgramExecutionException("block.mathmod.rune_anchor.execute_requires_anchor");
                }
                ChalkFigure.Reading reading = AnchorFigure.read(level, anchorPos);
                if (!reading.found()) {
                    throw new ProgramExecutionException(
                            AnchorFigure.problemKey(reading.problem()), AnchorFigure.problemArguments(reading));
                }
                figure = reading.figure();
            }
            return figure;
        }

        private SpatialRegion sphereRegion(ProgramNode node) {
            Vec3 center = finiteVector(vectorInput(node, "center"));
            double radius = limitedFinite(node, "radius", numberInput(node, "radius"), 0.0D, constants.limit(RangeEnvelope.REGION_RADIUS));
            return new SphereSpatialRegion(center, radius);
        }

        private SpatialRegion curveRegion(ProgramNode node) {
            Curve curve = curve(node, "curve");
            if (curve == null || !curve.trace().reaches()) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_invalid");
            }
            Vec3 center = finiteVector(vectorInput(node, "center"));
            double radius = limitedFinite(node, "radius", numberInput(node, "radius"), 0.0D, constants.limit(RangeEnvelope.REGION_RADIUS));
            return new CurveSpatialRegion(center, radius, new Outline(curve, null, beside(node, "past"), 0.0D, curveScale(node)));
        }

        /** @return {@code null} without one */
        @Nullable
        private Curve curve(ProgramNode node, String name) {
            return Curve.read(node.constants().getOrDefault(name, "")).orElse(null);
        }

        private double beside(ProgramNode node, String name) {
            return Math.clamp(doubleConstant(node, name, 0.0D), -ChalkDrawing.UNITS, ChalkDrawing.UNITS);
        }

        private double curveScale(ProgramNode node) {
            return Math.clamp(doubleConstant(node, "scale", 1.0D), 1.0E-3D, 1.0E3D);
        }

        private Outline outline(ProgramNode node) {
            Curve outer = curve(node, "outer");
            Curve inner = curve(node, "inner");
            if (outer != null && !outer.trace().reaches() || inner != null && !inner.trace().reaches()) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_invalid");
            }
            return new Outline(outer, inner, beside(node, "past"), beside(node, "before"), curveScale(node));
        }

        private SpatialRegion boxRegion(ProgramNode node) {
            Vec3 first = finiteVector(vectorInput(node, "min"));
            Vec3 second = finiteVector(vectorInput(node, "max"));
            Vec3 center = first.add(second).scale(0.5D);
            double halfMax = constants.limit(RangeEnvelope.REGION_BOX) * 0.5D;
            double requestedExtent = Math.max(
                    Math.abs(first.x - second.x),
                    Math.max(Math.abs(first.y - second.y), Math.abs(first.z - second.z))
            );
            if (requestedExtent > constants.limit(RangeEnvelope.REGION_BOX)) {
                recordSaturation(node, "extent", requestedExtent, constants.limit(RangeEnvelope.REGION_BOX));
            }
            Vec3 halfSize = new Vec3(
                    Math.min(Math.abs(first.x - second.x) * 0.5D, halfMax),
                    Math.min(Math.abs(first.y - second.y) * 0.5D, halfMax),
                    Math.min(Math.abs(first.z - second.z) * 0.5D, halfMax)
            );
            return new BoxSpatialRegion(center.subtract(halfSize), center.add(halfSize));
        }

        private SpatialRegion solidOfRevolution(ProgramNode node) {
            double outer = doubleConstant(node, "outer", 1.0D);
            double lower = doubleConstant(node, "lower", -1.0D);
            double upper = doubleConstant(node, "upper", 1.0D);
            if (Math.sqrt(Math.max(lower * lower, upper * upper) + outer * outer) > constants.limit(RangeEnvelope.REGION_RADIUS)) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_solid_too_large");
            }
            try {
                return new RevolutionSpatialRegion(
                        finiteVector(vectorInput(node, "origin")),
                        finiteVector(vectorInput(node, "axis")),
                        doubleConstant(node, "inner", 0.0D),
                        outer,
                        lower,
                        upper
                );
            } catch (IllegalArgumentException exception) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_constant");
            }
        }

        private Unit fillRegion(ProgramNode node) {
            if (caster == null) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_missing_player");
            }
            String material = stringConstant(node, "material", "minecraft:stone");
            ConstructionFillService.Outcome outcome = null;
            for (SpatialRegion region : GrownMatter.sizes(regionInput(node, "region"), growth)) {
                outcome = ConstructionFillService.fill(level, caster, region, material);
                if (outcome.success()) {
                    return Unit.INSTANCE;
                }
            }
            throw new ProgramExecutionException(outcome.messageKey());
        }

        private Unit disintegrateRegion(ProgramNode node) {
            TerrainWork.Receipt receipt = TerrainWork.commit(level, caster, disintegration(node));
            if (receipt.broken()) {
                throw new WorldNotRestoredException(receipt.refusal().orElseThrow());
            }
            receipt.refusal().ifPresent(Runtime::refuse);
            undone = receipt.changes().size();
            TerrainWork.show(level, receipt);
            return Unit.INSTANCE;
        }

        /** What would go, looked at before any payment and once more right before it goes. */
        private TerrainWork.Plan disintegration(ProgramNode node) {
            if (caster == null) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_missing_player");
            }
            double hardest = limitedFinite(node, "hardest", doubleConstant(node, "hardest", TerrainWork.STONE_HARDNESS), 0.0D, Ranges.CARVED_HARDNESS.now());
            RegionCandidatePlan solid = RegionCandidatePlanner.plan(regionInput(node, "region")).plan().orElse(null);
            if (solid == null) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_terrain_too_many", Ranges.CARVED_BLOCKS.count());
            }
            TerrainWork.Plan plan = TerrainWork.planRemoval(level, caster,
                    solid.positions().stream().map(cell -> new BlockPos(cell.x(), cell.y(), cell.z())).toList(), hardest);
            plan.refusal().ifPresent(Runtime::refuse);
            return plan;
        }

        private Unit sealBlock(ProgramNode node) {
            sealed = seal(List.of(sealable(node))).content();
            return Unit.INSTANCE;
        }

        private SealWork.Result seal(List<BlockPos> blocks) {
            SealWork.Result result = SealWork.seal(level, caster, blocks);
            result.refusal().ifPresent(why -> {
                if (why.why() == TerrainRefusal.Why.BROKEN) {
                    throw new WorldNotRestoredException(why);
                }
                refuse(why);
            });
            SealWork.show(level, blocks);
            return result;
        }

        private Unit sealBlocks(ProgramNode node) {
            seal(sealables(node));
            return Unit.INSTANCE;
        }

        /** The blocks around the Anchor that would be sealed together. */
        private List<BlockPos> sealables(ProgramNode node) {
            if (anchorPos == null || !(level.getBlockEntity(anchorPos) instanceof RuneAnchorBlockEntity)) {
                throw new ProgramExecutionException("block.mathmod.rune_anchor.execute_requires_anchor");
            }
            if (caster == null || playerInput(node, "player") != caster) {
                throw new ProgramExecutionException("block.mathmod.rune_anchor.circle.seals_in_person");
            }
            Mark block = new Mark(Spot.CENTER, Sign.BLOCK, 0, node.constants().getOrDefault("selector", ""));
            List<BlockPos> blocks = SealCircle.around(level, BlockPos.containing(vectorInput(node, "center")), block,
                    limited(node, "until", numberInput(node, "until"), 0.0D, ChalkDrawing.UNITS), numberInput(node, "from"), outline(node));
            if (blocks.isEmpty()) {
                throw new ProgramExecutionException("block.mathmod.rune_anchor.circle.nothing_to_seal", NetworkWords.matter(block));
            }
            SealWork.refusal(level, caster, blocks).ifPresent(Runtime::refuse);
            return blocks;
        }

        /** The block that would be sealed. */
        private BlockPos sealable(ProgramNode node) {
            if (caster == null) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_missing_player");
            }
            if (!(input(node, "hit") instanceof BlockHitResult hit)) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_type");
            }
            if (hit.getType() == HitResult.Type.MISS) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_miss");
            }
            SealWork.refusal(level, caster, hit.getBlockPos()).ifPresent(Runtime::refuse);
            return hit.getBlockPos();
        }

        private ProgramExecutionResult success() {
            if (sealed != null) {
                return ProgramExecutionResult.sealed(sealed.name(), saturations());
            }
            return undone == 0 ? ProgramExecutionResult.success("item.mathmod.programmed_talisman.executed", saturations())
                    : ProgramExecutionResult.undone(undone, saturations());
        }

        private static void refuse(TerrainRefusal refusal) {
            throw new ProgramExecutionException(refusal.messageKey(), refusal.messageArguments());
        }

        private ConstructBody materializeConstruct(ProgramNode node) {
            try {
                String material = stringConstant(node, "material", "minecraft:stone");
                if (!(ItemSelectors.exactItem(material) instanceof net.minecraft.world.item.BlockItem)) {
                    throw new IllegalArgumentException();
                }
                SpatialRegion written = regionInput(node, "region");
                RegionCandidatePlanner.Result result = GrownMatter.sizes(written, growth).stream().map(RegionCandidatePlanner::plan)
                        .filter(size -> hasBlocksFor(size, material)).findFirst().orElseGet(() -> RegionCandidatePlanner.plan(written));
                if (!result.valid() || result.plan().orElseThrow().positions().isEmpty()) {
                    throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_empty_positions");
                }
                return ConstructBody.materialize(material, result.plan().orElseThrow().positions());
            } catch (IllegalArgumentException exception) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_item");
            }
        }

        /** True for a size that a construct may have, and that the caster can give the blocks for. */
        private boolean hasBlocksFor(RegionCandidatePlanner.Result size, String material) {
            int blocks = size.plan().map(plan -> plan.positions().size()).orElse(0);
            return blocks > 0 && blocks <= GrownMatter.MAX_BLOCKS && caster != null
                    && (caster.getAbilities().instabuild || caster.getInventory().countItem(ItemSelectors.exactItem(material)) >= blocks);
        }

        private ConstructBody spinConstruct(ProgramNode node) {
            Vec3 axis = vectorInput(node, "axis");
            try {
                return constructBodyInput(node, "body").spin(new GeometryPoint(axis.x, axis.y, axis.z), numberInput(node, "speed"));
            } catch (IllegalArgumentException exception) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_constant");
            }
        }

        private Unit launchConstruct(ProgramNode node) {
            if (caster == null || !ConstructFlightManager.launch(caster, constructBodyInput(node, "body"),
                    launchPlace(node), vectorInput(node, "velocity").scale(strength(node)))) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_region_invalid");
            }
            return Unit.INSTANCE;
        }

        /** What is thrown from the place of its caster leaves from the eyes. From the feet, a look a little down would end in the floor. */
        private Vec3 launchPlace(ProgramNode node) {
            Vec3 origin = vectorInput(node, "origin");
            return caster != null && origin.equals(caster.position()) ? caster.getEyePosition() : origin;
        }

        private ConstructBody constructBodyInput(ProgramNode node, String inputName) {
            Object value = input(node, inputName);
            if (value instanceof ConstructBody body) {
                return body;
            }
            throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_type");
        }

        private List<Vec3> sampleRegion(ProgramNode node) {
            SpatialRegion region = regionInput(node, "region");
            double step = limitedFinite(
                    node,
                    "step",
                    doubleConstant(node, "step", 1.0D),
                    Ranges.REGION_STEP_LEAST.now(),
                    Ranges.REGION_STEP_MOST.now()
            );
            int limit = intConstant(node, "limit", 32, 1, Ranges.REGION_SAMPLES.count());
            AABB bounds = region.bounds();
            ensureFiniteBounds(bounds);

            List<Vec3> samples = new ArrayList<>();
            double startX = Math.floor(bounds.minX) + 0.5D;
            double startY = Math.floor(bounds.minY) + 0.5D;
            double startZ = Math.floor(bounds.minZ) + 0.5D;

            for (double x = startX; x <= bounds.maxX && samples.size() < limit; x += step) {
                for (double y = startY; y <= bounds.maxY && samples.size() < limit; y += step) {
                    for (double z = startZ; z <= bounds.maxZ && samples.size() < limit; z += step) {
                        Vec3 sample = new Vec3(x, y, z);
                        if (region.contains(sample)) {
                            samples.add(sample);
                        }
                    }
                }
            }

            if (samples.isEmpty()) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_empty_positions");
            }
            return List.copyOf(samples);
        }

        private Vec3 consumeNearbyItem(ProgramNode node) {
            Vec3 position = vectorInput(node, "position");
            String itemSelector = itemSelectorConstant(node, "item", AnchorPresetConfig.sacrificeSelector());
            int count = intConstant(node, "count", 1, 1, 64);
            double radius = limited(node, "radius", doubleConstant(node, "radius", 2.5D), 0.25D, Ranges.OFFERING_RADIUS.now());
            validateItemSelector(itemSelector);
            if (preview) {
                return position;
            }
            AABB bounds = new AABB(
                    position.x - radius,
                    position.y - radius,
                    position.z - radius,
                    position.x + radius,
                    position.y + radius,
                    position.z + radius
            );

            for (ItemEntity itemEntity : level.getEntitiesOfClass(ItemEntity.class, bounds, entity -> !entity.isRemoved())) {
                if (!ItemSelectors.matches(itemEntity.getItem(), itemSelector) || itemEntity.getItem().getCount() < count) {
                    continue;
                }

                itemEntity.getItem().shrink(count);
                if (itemEntity.getItem().isEmpty()) {
                    itemEntity.discard();
                }
                return position;
            }

            if (anchorPos != null && (payFromAnchor(itemSelector, count) || payWithRemainder(itemSelector, count))) {
                return position;
            }
            throw new ProgramExecutionException("block.mathmod.rune_anchor.missing_sacrifice", count * RemainderSettings.current().amethystPrice());
        }

        /** From what hoppers and networks put in the Anchor. */
        private boolean payFromAnchor(String itemSelector, int count) {
            if (!(level.getBlockEntity(anchorPos) instanceof RuneAnchorBlockEntity anchor)) {
                return false;
            }
            for (int slot = 0; slot < anchor.offerings().getSlots(); slot++) {
                ItemStack stack = anchor.offerings().getStackInSlot(slot);
                if (stack.getCount() >= count && ItemSelectors.matches(stack, itemSelector)) {
                    anchor.offerings().extractItem(slot, count, false);
                    return true;
                }
            }
            return false;
        }

        /** Only stands in for amethyst, so a pack that asks for a dearer offering is not undercut. */
        private boolean payWithRemainder(String itemSelector, int count) {
            if (!ItemSelectors.matches(new ItemStack(Items.AMETHYST_SHARD), itemSelector)) {
                return false;
            }
            int price = count * RemainderSettings.current().amethystPrice();
            boolean paid = RemainderCisternBlockEntity.nearest(level, anchorPos, null, cistern -> cistern.amount() >= price)
                    .map(cistern -> cistern.take(price))
                    .orElse(false);
            if (paid) {
                remainderSpent += price;
            }
            return paid;
        }

        private Object spawnItem(ProgramNode node) {
            Vec3 position = vectorInput(node, "position");
            Item item = itemConstant(node, "item", "minecraft:glowstone_dust");
            int count = intConstant(node, "count", 1, 1, Ranges.OFFERING_ITEMS.count());
            ItemEntity itemEntity = new ItemEntity(
                    level,
                    position.x,
                    position.y + 0.4D,
                    position.z,
                    new ItemStack(item, count)
            );

            level.addFreshEntity(itemEntity);
            level.sendParticles(
                    ParticleTypes.END_ROD,
                    position.x,
                    position.y + 0.4D,
                    position.z,
                    16,
                    0.25D,
                    0.25D,
                    0.25D,
                    0.01D
            );
            level.playSound(
                    null,
                    position.x,
                    position.y,
                    position.z,
                    SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.BLOCKS,
                    0.8F,
                    1.1F
            );
            return Unit.INSTANCE;
        }

        private Object pulseNearbyEntities(ProgramNode node) {
            Vec3 position = vectorInput(node, "position");
            double radius = reach(node, "radius", doubleConstant(node, "radius", 4.0D), 0.5D, RangeEnvelope.ENTITY_PULSE);
            double strength = limited(node, "strength", doubleConstant(node, "strength", 0.8D) * strength(node), 0.0D, Ranges.PULSE_STRENGTH.now());
            AABB bounds = new AABB(
                    position.x - radius,
                    position.y - radius,
                    position.z - radius,
                    position.x + radius,
                    position.y + radius,
                    position.z + radius
            );

            int affected = 0;
            for (LivingEntity entity : level.getEntitiesOfClass(
                    LivingEntity.class,
                    bounds,
                    entity -> entity.isAlive() && !(entity instanceof ServerPlayer)
            )) {
                Vec3 offset = entity.position().subtract(position);
                Vec3 horizontal = new Vec3(offset.x, 0.0D, offset.z);
                if (horizontal.lengthSqr() < 0.0001D) {
                    horizontal = new Vec3(0.0D, 0.0D, 1.0D);
                } else {
                    horizontal = horizontal.normalize();
                }

                entity.push(horizontal.x * strength, 0.25D, horizontal.z * strength);
                entity.hasImpulse = true;
                affected++;
            }

            if (affected > 0) {
                level.sendParticles(
                        ParticleTypes.END_ROD,
                        position.x,
                        position.y + 0.4D,
                        position.z,
                        32,
                        0.45D,
                        0.25D,
                        0.45D,
                        0.03D
                );
                level.playSound(
                        null,
                        position.x,
                        position.y,
                        position.z,
                        SoundEvents.AMETHYST_BLOCK_CHIME,
                        SoundSource.BLOCKS,
                        1.0F,
                        0.75F
                );
            }

            return Unit.INSTANCE;
        }

        private List<Entity> nearbyEntities(ProgramNode node) {
            return nearbyEntities(node, true);
        }

        private List<Entity> senseNearbyEntities(ProgramNode node) {
            PathRun line = PathBook.counted(level, anchorPos).orElse(null);
            if (line != null) {
                String predicate = node.constants().getOrDefault("predicate", "non_player_living");
                return sortedAndLimited(new ArrayList<>(line.beside(level, LivingEntity.class, entity -> matchesTargetPredicate(entity, predicate))),
                        vectorInput(node, "center"), intConstant(node, "limit", 4, 1, Ranges.CREATURE_LIST.count()));
            }
            return nearbyEntities(node, false);
        }

        private List<Entity> nearbyEntities(ProgramNode node, boolean requireTargets) {
            Vec3 center = vectorInput(node, "center");
            String predicate = node.constants().getOrDefault("predicate", "non_player_living");
            double radius = reach(node, "radius", doubleConstant(node, "radius", 4.0D), 0.25D, RangeEnvelope.TARGET_QUERY);
            int limit = intConstant(node, "limit", 4, 1, Ranges.CREATURE_LIST.count());
            AABB bounds = new AABB(
                    center.x - radius,
                    center.y - radius,
                    center.z - radius,
                    center.x + radius,
                    center.y + radius,
                    center.z + radius
            );

            List<LivingEntity> targets = level.getEntitiesOfClass(
                    LivingEntity.class,
                    bounds,
                    entity -> matchesTargetPredicate(entity, predicate)
            );
            if (requireTargets && targets.isEmpty()) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_empty_targets");
            }

            return sortedAndLimited(targets, center, limit);
        }

        private List<Entity> filterEntities(ProgramNode node) {
            List<Entity> entities = entityListInput(node, "entities");
            String predicate = node.constants().getOrDefault("predicate", "non_player_living");
            List<Entity> filtered = entities.stream()
                    .filter(entity -> entity instanceof LivingEntity livingEntity && matchesTargetPredicate(livingEntity, predicate))
                    .toList();
            if (filtered.isEmpty()) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_empty_targets");
            }
            return filtered;
        }

        private List<Entity> filterEntitiesInRegion(ProgramNode node) {
            List<Entity> entities = entityListInput(node, "entities");
            SpatialRegion region = regionInput(node, "region");
            List<Entity> filtered = entities.stream()
                    .filter(entity -> region.contains(entity.position()))
                    .toList();
            if (filtered.isEmpty()) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_empty_targets");
            }
            return filtered;
        }

        private List<Entity> nearestEntities(ProgramNode node) {
            List<Entity> entities = entityListInput(node, "entities");
            Vec3 origin = vectorInput(node, "origin");
            int limit = intConstant(node, "limit", Ranges.CREATURE_LIST.count(), 1, Ranges.CREATURE_LIST.count());
            if (entities.isEmpty()) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_empty_targets");
            }
            return sortedAndLimited(entities, origin, limit);
        }

        private List<Entity> farthestEntities(ProgramNode node) {
            List<Entity> entities = entityListInput(node, "entities");
            Vec3 origin = vectorInput(node, "origin");
            int limit = intConstant(node, "limit", Ranges.CREATURE_LIST.count(), 1, Ranges.CREATURE_LIST.count());
            if (entities.isEmpty()) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_empty_targets");
            }
            return sortedAndLimited(entities, origin, limit, false);
        }

        private List<Vec3> entityPositions(ProgramNode node) {
            return entityListInput(node, "entities").stream()
                    .map(Entity::position)
                    .toList();
        }

        private List<Vec3> entityVelocities(ProgramNode node) {
            return entityListInput(node, "entities").stream()
                    .map(Entity::getDeltaMovement)
                    .map(Runtime::finiteVector)
                    .toList();
        }

        private List<Double> vectorLengths(ProgramNode node) {
            return vec3ListInput(node, "vectors").stream()
                    .map(Vec3::length)
                    .toList();
        }

        private double sumNumbers(ProgramNode node) {
            double total = 0.0D;
            for (double value : numberListInput(node, "values")) {
                total += value;
            }
            return boundedNumber(total, -Double.MAX_VALUE, Double.MAX_VALUE);
        }

        private double meanNumber(ProgramNode node) {
            List<Double> values = numberListInput(node, "values");
            if (values.isEmpty()) {
                return 0.0D;
            }
            return sumNumbers(node) / values.size();
        }

        private double maxNumber(ProgramNode node) {
            return numberListInput(node, "values").stream()
                    .mapToDouble(Double::doubleValue)
                    .max()
                    .orElse(0.0D);
        }

        private List<BlockPos> nearbyBlocks(ProgramNode node) {
            Vec3 center = vectorInput(node, "center");
            String selector = node.constants().getOrDefault("selector", "any");
            double radius = reach(node, "radius", doubleConstant(node, "radius", 3.0D), 0.0D, RangeEnvelope.BLOCK_QUERY);
            int limit = intConstant(node, "limit", 16, 1, Ranges.BLOCK_LIST.count());
            int wholeRadius = (int) Math.ceil(radius);
            BlockPos centerPos = BlockPos.containing(center);
            BlockPos min = centerPos.offset(-wholeRadius, -wholeRadius, -wholeRadius);
            BlockPos max = centerPos.offset(wholeRadius, wholeRadius, wholeRadius);
            List<BlockPos> matches = new ArrayList<>();

            for (BlockPos candidate : BlockPos.betweenClosed(min, max)) {
                BlockPos blockPos = candidate.immutable();
                if (Vec3.atCenterOf(blockPos).distanceToSqr(center) > radius * radius) {
                    continue;
                }
                if (matchesBlockSelector(level.getBlockState(blockPos), selector)) {
                    matches.add(blockPos);
                }
            }

            if (matches.isEmpty()) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_empty_blocks");
            }
            return sortedBlockPositions(matches, center, limit);
        }

        private List<Vec3> blockPositions(ProgramNode node) {
            return blockPosListInput(node, "blocks").stream()
                    .map(Vec3::atCenterOf)
                    .toList();
        }

        private List<BlockPos> filterBlocksInRegion(ProgramNode node) {
            List<BlockPos> blocks = blockPosListInput(node, "blocks");
            SpatialRegion region = regionInput(node, "region");
            List<BlockPos> filtered = blocks.stream()
                    .filter(blockPos -> region.contains(Vec3.atCenterOf(blockPos)))
                    .toList();
            if (filtered.isEmpty()) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_empty_blocks");
            }
            return filtered;
        }

        private Vec3 averagePosition(ProgramNode node) {
            List<Vec3> positions = vec3ListInput(node, "positions");
            if (positions.isEmpty()) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_empty_positions");
            }

            Vec3 total = Vec3.ZERO;
            for (Vec3 position : positions) {
                total = total.add(position);
            }
            return total.scale(1.0D / positions.size());
        }

        private Object emitAnchorRedstone(ProgramNode node) {
            if (anchorPos == null || !(level.getBlockEntity(anchorPos) instanceof RuneAnchorBlockEntity anchor)) {
                throw new ProgramExecutionException("block.mathmod.rune_anchor.execute_requires_anchor");
            }
            int power = (int) limited(node, "power", Math.round(numberInput(node, "power")), 0.0D, 15.0D);
            double seconds = limitedFinite(
                    node,
                    "duration",
                    numberInput(node, "duration"),
                    0.05D,
                    Ranges.SIGNAL_SECONDS.now()
            );
            int durationTicks = Math.max(1, Math.min(
                    Ranges.SIGNAL_SECONDS.ticks(),
                    (int) Math.round(seconds * 20.0D)
            ));
            anchor.activateSignal(level, power, durationTicks);
            return Unit.INSTANCE;
        }

        private Object dimensionalSurvey() {
            if (anchorPos == null || !(level.getBlockEntity(anchorPos) instanceof RuneAnchorBlockEntity anchor)) {
                throw new ProgramExecutionException("block.mathmod.rune_anchor.execute_requires_anchor");
            }
            List<SurveyChannel> channels = List.of(
                    new SurveyChannel(BuiltInFieldProviders.ENVIRONMENTAL_SPATIAL, NamespacedId.of("mathmod", "spatial")),
                    new SurveyChannel(BuiltInFieldProviders.ENVIRONMENTAL_STABILITY, NamespacedId.of("mathmod", "stability")),
                    new SurveyChannel(BuiltInFieldProviders.ENVIRONMENTAL_VITALITY, NamespacedId.of("mathmod", "vitality"))
            );
            SamplePoint anchorPoint = new SamplePoint(origin.x, origin.y, origin.z);
            FieldSamplingContext fieldContext = new FieldSamplingContext(level, anchorPoint);
            double strongest = -1.0D;
            double normalizedMaximum = 0.0D;
            NamespacedId dominant = null;
            Map<NamespacedId, EnvironmentalSampleReport.Intensity> intensities = new java.util.LinkedHashMap<>();
            for (SurveyChannel channel : channels) {
                SamplePlanResult result = new SamplePlanner(fieldProviders.definitions()).planField(
                        com.mathmod.field.CalculusOperator.GRADIENT,
                        channel.providerId(), anchorPoint, anchorPoint, 1.0D, 1,
                        sample -> level.hasChunkAt(BlockPos.containing(sample.x(), sample.y(), sample.z()))
                );
                if (!result.valid()) {
                    throw new ProgramExecutionException("block.mathmod.rune_anchor.execute_field_invalid");
                }
                FieldSampler sampler = fieldProviders.runtime()
                        .sampler(channel.providerId(), fieldContext)
                        .orElseThrow(() -> new ProgramExecutionException("block.mathmod.rune_anchor.execute_field_invalid"));
                try {
                    List<Double> samples = new ArrayList<>(6);
                    for (com.mathmod.field.SampleRequest request : result.plan().orElseThrow().worldSamples()) {
                        FieldSampleValue value = fieldSampleCache.sample(request.providerId(), request.point(), sampler);
                        if (!(value instanceof FieldSampleValue.Scalar scalar)) {
                            throw new ProgramExecutionException("block.mathmod.rune_anchor.execute_field_invalid");
                        }
                        samples.add(scalar.value());
                    }
                    com.mathmod.field.FieldVector gradient = FieldCalculus.centeredGradient(
                            samples.get(0), samples.get(1), samples.get(2), samples.get(3), samples.get(4), samples.get(5), 1.0D
                    );
                    double magnitude = Math.sqrt(gradient.x() * gradient.x()
                            + gradient.y() * gradient.y() + gradient.z() * gradient.z());
                    double scale = fieldContext.environmentalSession().snapshot().channel(channel.channelId())
                            .orElseThrow(() -> new ProgramExecutionException("block.mathmod.rune_anchor.execute_field_invalid"))
                            .reportScale();
                    strongest = Math.max(strongest, magnitude);
                    double normalized = Math.min(1.0D, magnitude / scale);
                    intensities.put(channel.channelId(), EnvironmentalSampleReport.Intensity.fromNormalized(normalized));
                    if (normalized > normalizedMaximum || (normalized == normalizedMaximum
                            && (dominant == null || channel.channelId().compareTo(dominant) < 0))) {
                        normalizedMaximum = normalized;
                        dominant = channel.channelId();
                    }
                } catch (FieldSampleException | IllegalArgumentException exception) {
                    throw new ProgramExecutionException("block.mathmod.rune_anchor.execute_field_invalid");
                }
            }
            if (!Double.isFinite(strongest) || !Double.isFinite(normalizedMaximum)) {
                throw new ProgramExecutionException("block.mathmod.rune_anchor.execute_field_invalid");
            }
            int signal = Math.max(0, Math.min(15, (int) Math.floor(15.0D * normalizedMaximum + 0.5D)));
            anchor.activateSignal(level, signal, 200);
            anchor.setEnvironmentalReport(new EnvironmentalSampleReport(
                    fieldContext.environmentalSession().generation(), 18, signal,
                    java.util.Objects.requireNonNull(dominant, "dominant"), intensities
            ));
            return Unit.INSTANCE;
        }

        private EffectPlan pushEntitiesPlan(ProgramNode node) {
            List<Entity> targets = entityListInput(node, "entities");
            Vec3 vector = vectorInput(node, "vector");
            if (targets.isEmpty()) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_empty_targets");
            }
            return new EntityPushEffectPlan(targets, pushed(node, vector, Ranges.PUSH_CREATURES.now()), soft || sung(node));
        }

        /** Each one its own way, from the center to where it stands, and a push that is the same for all on top of it. */
        private EffectPlan pushEntitiesFromPlan(ProgramNode node) {
            List<Entity> targets = entityListInput(node, "entities");
            Vec3 center = finiteVector(vectorInput(node, "center"));
            Vec3 vector = finiteVector(vectorInput(node, "vector"));
            double outward = limitedFinite(node, "outward", numberInput(node, "outward"), 0.0D, Ranges.PUSH_CREATURES.now());
            double turn = numberInput(node, "turn");
            if (targets.isEmpty()) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_empty_targets");
            }
            return targets.stream().<EffectPlan>map(target -> new EntityPushEffectPlan(List.of(target),
                    pushed(node, vector.add(away(center, target.position(), turn).scale(outward)), Ranges.PUSH_CREATURES.now()), soft || sung(node)))
                    .reduce((one, other) -> new CompositeEffectPlan(List.of(one, other))).orElseThrow();
        }

        /**
         * Each one along the path, from its own place on it. Where the path has a corner, or for whoever stands on the center,
         * there is no direction, and the push gives nothing along it.
         */
        private EffectPlan pushEntitiesAlongPlan(ProgramNode node) {
            List<Entity> targets = entityListInput(node, "entities");
            Vec3 center = finiteVector(vectorInput(node, "center"));
            Vec3 vector = finiteVector(vectorInput(node, "vector"));
            double most = Ranges.PUSH_CREATURES.now();
            double along = limitedFinite(node, "along", numberInput(node, "along"), 0.0D, most);
            double outward = limitedFinite(node, "outward", numberInput(node, "outward"), 0.0D, most);
            double turn = numberInput(node, "turn");
            Chord chord = new Chord(intConstant(node, "corners", 0, 0, 12), doubleConstant(node, "first", 0.0D), 0.0D, doubleConstant(node, "step", 0.25D), true,
                    Boolean.parseBoolean(node.constants().getOrDefault("refined", "false")), curve(node, "curve"));
            if (targets.isEmpty()) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_empty_targets");
            }
            if (!chord.valid()) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_invalid");
            }
            return targets.stream().<Optional<EffectPlan>>map(target -> {
                Spot place = new Spot(target.getX() - center.x, target.getZ() - center.z);
                Vec3 going = turned(target.getRootVehicle().getDeltaMovement(), -turn);
                Optional<Double> angle = chord.direction(place, new Spot(going.x, going.z));
                Vec3 rest = vector.add(outward == 0.0D ? Vec3.ZERO : away(center, target.position(), turn).scale(outward));
                if (angle.isEmpty() && rest.lengthSqr() == 0.0D) {
                    return Optional.empty();
                }
                Vec3 way = angle.map(found -> turned(new Vec3(Math.sin(found), 0.0D, -Math.cos(found)), turn).scale(along)).orElse(Vec3.ZERO);
                return Optional.of(new EntityPushEffectPlan(List.of(target), pushed(node, rest.add(way), most), soft || sung(node)));
            }).flatMap(Optional::stream).reduce((one, other) -> new CompositeEffectPlan(List.of(one, other)))
                    .orElseThrow(() -> new ProgramExecutionException("item.mathmod.programmed_talisman.execute_no_limit"));
        }

        private static Vec3 turned(Vec3 way, double turn) {
            MathematicalOperations.Vector turned = MathematicalOperations.rotateY(operationVector(way), turn);
            return new Vec3(turned.x(), turned.y(), turned.z());
        }

        /** Level with the floor, one block long. Whoever stands exactly on the center has no way out but up. */
        private static Vec3 away(Vec3 center, Vec3 place, double turn) {
            Vec3 way = new Vec3(place.x - center.x, 0.0D, place.z - center.z);
            if (way.lengthSqr() < 1.0E-6D) {
                return new Vec3(0.0D, 1.0D, 0.0D);
            }
            return turned(way.normalize(), turn);
        }

        /** A push within its limit, which is a higher one for a wave that a choir makes stronger. */
        private Vec3 pushed(ProgramNode node, Vec3 vector, double most) {
            Vec3 here = vector.scale(strength(node));
            return sung(node) ? limitedLength(node, "vector_length", here.scale(gain), Ranges.PUSH_SUNG.now())
                    : limitedLength(node, "vector_length", here, most);
        }

        /** How many times as strong the dimension makes this rune. The limits stay, and so does the price. */
        private double strength(ProgramNode node) {
            return constants.strength(definitionsByNode.get(node.id()).aspects());
        }

        private boolean sung(ProgramNode node) {
            return gain > 1.0D && Waves.measure(graph, node.id());
        }

        /** What a wave lifts it also puts down: only a fall below this place hurts, as after a wind charge. */
        private static void softenLanding(ServerPlayer player) {
            player.currentImpulseImpactPos = player.position();
            player.setIgnoreFallDamageFromCurrentImpulse(true);
        }

        private EffectPlan healEntitiesPlan(ProgramNode node) {
            List<Entity> targets = entityListInput(node, "entities");
            double amount = limitedFinite(
                    node,
                    "amount",
                    numberInput(node, "amount") * strength(node),
                    0.0D,
                    Ranges.HEALING.now()
            );
            if (targets.isEmpty() || amount <= 0.0D) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_empty_targets");
            }
            return new EntityHealEffectPlan(targets, (float) amount);
        }

        private EffectPlan writePropertyPlan(ProgramNode node) {
            Property property = PropertyTable.find(node.constants().getOrDefault("property", "")).filter(found -> found.writes() && !found.ofBlocks())
                    .orElseThrow(() -> new ProgramExecutionException("property.mathmod.gone"));
            List<Entity> targets = entityListInput(node, "entities");
            double level = numberInput(node, "level");
            double seconds = numberInput(node, "duration");
            if (targets.isEmpty() || !Double.isFinite(level) || !Double.isFinite(seconds) || (property.lasts() ? seconds : level) <= 0.0D) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_empty_targets");
            }
            double times = strength(node);
            return times == 1.0D ? new PropertyPlan(targets, property, level, seconds) : property.lasts()
                    ? new PropertyPlan(targets, property, level, Math.min(Math.max(seconds, property.most()), seconds * times))
                    : new PropertyPlan(targets, property, Math.min(Math.max(level, property.most()), level * times), seconds);
        }

        private EffectPlan cleanseEntitiesPlan(ProgramNode node) {
            return new CleansingEffectPlan(defensiveTarget(entityListInput(node, "entities")));
        }

        private EffectPlan defensiveStatusEffectPlan(ProgramNode node, Holder<MobEffect> effect, ParticleOptions particles) {
            int duration = effectDurationTicks(node, Ranges.DEFENSIVE_SECONDS.ticks());
            int amplifier = defensiveEffectAmplifier(node);
            return new DefensiveStatusEffectPlan(defensiveTarget(entityListInput(node, "entities")), effect, duration, amplifier, particles, kept != null);
        }

        private void keepFor(LivingEntity target) {
            kept = target;
            valuesByNode.put(source(source(graph.outputNodeId(), "plan"), "entities"), List.of(target));
            evaluate(graph.outputNodeId());
        }

        private DefensiveTarget defensiveTarget(List<Entity> targets) {
            if (kept != null) {
                return new DefensiveTarget(kept.getUUID(), kept.getUUID());
            }
            if (caster == null || targets.size() != 1 || !(targets.getFirst() instanceof LivingEntity livingEntity)) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_p9_bad_target");
            }
            if (livingEntity instanceof ServerPlayer player && !player.getUUID().equals(caster.getUUID())) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_p9_bad_target");
            }
            return new DefensiveTarget(livingEntity.getUUID(), caster.getUUID());
        }

        private EffectPlan statusEffectPlan(
                ProgramNode node,
                Holder<MobEffect> effect,
                int maxDurationTicks,
                boolean affectPlayers,
                ParticleOptions particles
        ) {
            List<Entity> targets = entityListInput(node, "entities");
            int duration = effectDurationTicks(node, maxDurationTicks);
            int amplifier = effectAmplifier(node);
            if (targets.isEmpty()) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_empty_targets");
            }
            return new EntityStatusEffectPlan(targets, effect, duration, amplifier, affectPlayers, particles);
        }

        private EffectPlan soulBindEntitiesPlan(ProgramNode node) {
            List<Entity> targets = entityListInput(node, "entities");
            Vec3 anchor = finiteVector(vectorInput(node, "anchor"));
            int duration = effectDurationTicks(node, Ranges.HARMFUL_SECONDS.ticks());
            if (targets.isEmpty()) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_empty_targets");
            }
            return new SoulBindingEffectPlan(targets, anchor, duration);
        }

        private int effectDurationTicks(ProgramNode node, int maxDurationTicks) {
            // An altar gives a state anew before it ends, so there it lasts as written.
            double seconds = limitedFinite(node, "duration", numberInput(node, "duration") * (kept == null ? strength(node) : 1.0D), 0.05D, maxDurationTicks / 20.0D);
            return Math.max(1, Math.min(maxDurationTicks, (int) Math.round(seconds * 20.0D)));
        }

        private int effectAmplifier(ProgramNode node) {
            double level = limitedFinite(
                    node,
                    "level",
                    numberInput(node, "level"),
                    1.0D,
                    Ranges.EFFECT_LEVEL.count()
            );
            return Math.max(0, Math.min(
                    Ranges.EFFECT_LEVEL.count() - 1,
                    (int) Math.round(level) - 1
            ));
        }

        private int defensiveEffectAmplifier(ProgramNode node) {
            double level = limitedFinite(
                    node,
                    "level",
                    numberInput(node, "level"),
                    1.0D,
                    Ranges.DEFENSIVE_LEVEL.count()
            );
            return Math.max(0, Math.min(
                    Ranges.DEFENSIVE_LEVEL.count() - 1,
                    (int) Math.round(level) - 1
            ));
        }

        private Object executeEffectPlan(ProgramNode node) {
            // Nothing happened yet when none of its parts did anything, so all of it can still be given back.
            if (!effectPlanInput(node, "plan").execute(level)) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_empty_targets");
            }
            return Unit.INSTANCE;
        }

        private boolean matchesTargetPredicate(LivingEntity entity, String predicate) {
            if (!entity.isAlive() || entity == caster) {
                return false;
            }

            return switch (predicate.trim().toLowerCase(Locale.ROOT)) {
                case "living", "any_living" -> true;
                case "non_player_living" -> !(entity instanceof ServerPlayer);
                case "hostile" -> entity instanceof Monster;
                case "players" -> entity instanceof ServerPlayer;
                default -> throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_predicate");
            };
        }

        private static List<Entity> sortedAndLimited(List<? extends Entity> entities, Vec3 origin, int limit) {
            return sortedAndLimited(entities, origin, limit, true);
        }

        private static List<Entity> sortedAndLimited(List<? extends Entity> entities, Vec3 origin, int limit, boolean nearestFirst) {
            Comparator<Entity> comparator = Comparator
                    .comparingDouble((Entity entity) -> entity.position().distanceToSqr(origin));
            if (!nearestFirst) {
                comparator = comparator.reversed();
            }
            return entities.stream()
                    .sorted(comparator.thenComparing(entity -> entity.getUUID().toString()))
                    .limit(limit)
                    .map(entity -> (Entity) entity)
                    .toList();
        }

        private static List<BlockPos> sortedBlockPositions(List<BlockPos> blockPositions, Vec3 origin, int limit) {
            return blockPositions.stream()
                    .sorted(Comparator
                            .comparingDouble((BlockPos blockPos) -> Vec3.atCenterOf(blockPos).distanceToSqr(origin))
                            .thenComparingInt(BlockPos::getX)
                            .thenComparingInt(BlockPos::getY)
                            .thenComparingInt(BlockPos::getZ))
                    .limit(limit)
                    .toList();
        }

        private boolean matchesBlockSelector(BlockState state, String selector) {
            String normalized = selector.trim().toLowerCase(Locale.ROOT);
            if (normalized.equals("any") || normalized.equals("not_air")) {
                return !state.isAir();
            }
            if (normalized.equals("air")) {
                return state.isAir();
            }
            try {
                BlockSelectors.validate(selector);
                return BlockSelectors.matches(state, selector);
            } catch (IllegalArgumentException exception) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_block");
            }
        }

        private String itemSelectorConstant(ProgramNode node, String constantName, String defaultValue) {
            String value = node.constants().getOrDefault(constantName, defaultValue);
            if (value == null || value.isBlank()) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_item");
            }
            return value;
        }

        private void validateItemSelector(String selector) {
            try {
                ItemSelectors.validate(selector);
            } catch (IllegalArgumentException exception) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_item");
            }
        }

        private Item itemConstant(ProgramNode node, String constantName, String defaultValue) {
            String value = node.constants().getOrDefault(constantName, defaultValue);
            try {
                return ItemSelectors.exactItem(value);
            } catch (IllegalArgumentException exception) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_item");
            }
        }

        private int intConstant(ProgramNode node, String constantName, int defaultValue, int min, int max) {
            String value = node.constants().getOrDefault(constantName, Integer.toString(defaultValue));
            try {
                int parsed = Integer.parseInt(value);
                int applied = Math.max(min, Math.min(max, parsed));
                if (applied != parsed) {
                    recordSaturation(node, constantName, parsed, applied);
                }
                return applied;
            } catch (NumberFormatException exception) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_constant");
            }
        }

        private double doubleConstant(ProgramNode node, String constantName, double defaultValue) {
            String value = node.constants().getOrDefault(constantName, Double.toString(defaultValue));
            try {
                double parsed = Double.parseDouble(value);
                if (!Double.isFinite(parsed)) {
                    throw new NumberFormatException("Non-finite number");
                }
                return parsed;
            } catch (NumberFormatException exception) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_constant");
            }
        }

        private String stringConstant(ProgramNode node, String constantName, String defaultValue) {
            String value = node.constants().getOrDefault(constantName, defaultValue);
            if (value == null || value.isBlank()) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_constant");
            }
            return value.trim();
        }

        private BlockHitResult raycastBlock(ProgramNode node) {
            ServerPlayer player = playerInput(node, "player");
            double range = reach(node, "range", numberInput(node, "range"), 0.0D, RangeEnvelope.RAYCAST);
            Vec3 start = player.getEyePosition();
            Vec3 end = start.add(player.getLookAngle().normalize().scale(range));
            BlockHitResult hit = level.clip(new ClipContext(start, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
            // Whoever touches the Anchor of a circle looks at it, so that look goes on behind it.
            Vec3 step = player.getLookAngle().normalize().scale(0.125D);
            while (hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(anchorPos)) {
                Vec3 next = hit.getLocation().add(step);
                if (next.distanceToSqr(start) >= range * range) {
                    return BlockHitResult.miss(end, hit.getDirection(), BlockPos.containing(end));
                }
                hit = level.clip(new ClipContext(next, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
            }
            return hit;
        }

        private Vec3 rayHitPosition(ProgramNode node) {
            Object value = input(node, "hit");
            if (value instanceof BlockHitResult hitResult) {
                if (hitResult.getType() == HitResult.Type.MISS) {
                    throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_miss");
                }
                return hitResult.getLocation();
            }
            throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_type");
        }

        /** Builds the effect of an Anchor before any payment, so a proof that would change nothing spends nothing. */
        private void checkPlan() {
            RuneDefinition output = definitionsByNode.get(graph.outputNodeId());
            if (output != null && output.executorKey().equals("execute_effect_plan")) {
                effectPlanInput(nodesById.get(graph.outputNodeId()), "plan").check(level, target -> false);
            }
        }

        private Foresight foresee() {
            checkOutput();
            ProgramNode output = nodesById.get(graph.outputNodeId());
            Map<Entity, Vec3> pushes = new java.util.LinkedHashMap<>();
            Set<Entity> reached = new java.util.LinkedHashSet<>();
            Optional<Vec3> start = Optional.empty();
            Optional<Vec3> goal = Optional.empty();
            String thrown = "";
            List<BlockPos> gone = List.of();
            switch (definitionsByNode.get(output.id()).executorKey()) {
                case "push_self" -> pushes.put(playerInput(output, "player"), pushed(output, vectorInput(output, "vector"), Ranges.PUSH_SELF.now()));
                case "execute_effect_plan" -> effectPlanInput(output, "plan").foresee(level, pushes, reached);
                case "blink_self_to_hit" -> goal = Optional.of(blinkDestination(output, playerInput(output, "player")));
                case "debug_marker" -> goal = Optional.of(vectorInput(output, "position"));
                case "disintegrate_region" -> gone = disintegration(output).changes().stream().map(BlockChange::pos).toList();
                case "seal_block" -> gone = List.of(sealable(output));
                case "launch_construct" -> {
                    thrown = constructBodyInput(output, "body").materialId();
                    start = Optional.of(launchPlace(output));
                    goal = Optional.of(ConstructFlightManager.end(caster, start.get(), vectorInput(output, "velocity").scale(strength(output))));
                }
                default -> { }
            }
            reached.addAll(pushes.keySet());
            return new Foresight(pushes, reached, given(), start, goal, thrown, gone, Optional.empty());
        }

        private Map<String, Set<Entity>> given() {
            Map<String, Set<Entity>> given = new java.util.LinkedHashMap<>();
            for (ProgramNode node : graph.nodes()) {
                if (valuesByNode.get(node.id()) instanceof EffectPlan plan && !(plan instanceof CompositeEffectPlan)) {
                    Set<Entity> reached = new java.util.LinkedHashSet<>();
                    plan.foresee(level, new HashMap<>(), reached);
                    given.computeIfAbsent(node.runeId(), rune -> new java.util.LinkedHashSet<>()).addAll(reached);
                }
            }
            return given;
        }

        /**
         * The rehearsal of the whole proof: works out everything the last step needs, and asks whether that step can act. Only
         * the last step changes the world, and the only thing taken before it is an offering.
         */
        private void checkOutput() {
            ProgramNode output = nodesById.get(graph.outputNodeId());
            graph.edges().stream().filter(edge -> edge.toNodeId().equals(output.id())).forEach(edge -> evaluate(edge.fromNodeId()));
            checkPlan();
            checkBlink();
            checkHaul();
            checkSeals();
            RuneDefinition definition = definitionsByNode.get(output.id());
            if (definition != null && definition.executorKey().equals("spawn_item")) {
                itemConstant(output, "item", "minecraft:glowstone_dust");
            }
        }

        /** Runs before any payment or effect; a blink is always the last step of its proof. */
        private void checkBlink() {
            RuneDefinition output = definitionsByNode.get(graph.outputNodeId());
            if (output != null && output.executorKey().equals("blink_self_to_hit")) {
                ProgramNode node = nodesById.get(graph.outputNodeId());
                blinkDestination(node, playerInput(node, "player"));
            }
        }

        /** Before any payment too, and also the last step. */
        private void checkHaul() {
            RuneDefinition output = definitionsByNode.get(graph.outputNodeId());
            if (output != null && output.executorKey().equals("carry_sealed")) {
                SealHaul.refusal(level, caster, sealedWays(nodesById.get(graph.outputNodeId()))).ifPresent(Runtime::refuse);
            }
        }

        /** The same for blocks that are sealed together. */
        private void checkSeals() {
            RuneDefinition output = definitionsByNode.get(graph.outputNodeId());
            if (output != null && output.executorKey().equals("seal_blocks")) {
                sealables(nodesById.get(graph.outputNodeId()));
            }
        }

        private Unit carrySealed(ProgramNode node) {
            SealHaul.carry(level, caster, sealedWays(node)).ifPresent(Runtime::refuse);
            return Unit.INSTANCE;
        }

        /** From where to where each sealed block around the Anchor goes. */
        private Map<BlockPos, BlockPos> sealedWays(ProgramNode node) {
            if (anchorPos == null || !(level.getBlockEntity(anchorPos) instanceof RuneAnchorBlockEntity)) {
                throw new ProgramExecutionException("block.mathmod.rune_anchor.execute_requires_anchor");
            }
            if (caster == null || playerInput(node, "player") != caster) {
                throw new ProgramExecutionException("block.mathmod.rune_anchor.circle.sealed_in_person");
            }
            if (!(input(node, "hit") instanceof BlockHitResult hit)) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_type");
            }
            if (hit.getType() == HitResult.Type.MISS) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_miss");
            }
            List<BlockPos> blocks = SealHaul.around(level, anchorPos, limited(node, "until", numberInput(node, "until"), 0.0D, ChalkDrawing.UNITS), numberInput(node, "from"), outline(node));
            if (blocks.isEmpty()) {
                throw new ProgramExecutionException("block.mathmod.rune_anchor.circle.no_sealed");
            }
            return SealHaul.toward(blocks, SealHaul.beside(level, hit));
        }

        private Vec3 blinkDestination(ProgramNode node, ServerPlayer player) {
            Object value = input(node, "hit");
            if (!(value instanceof BlockHitResult hitResult)) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_type");
            }
            if (hitResult.getType() == HitResult.Type.MISS) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_miss");
            }

            BlockPos targetBlock = hitResult.getBlockPos().relative(hitResult.getDirection());
            Vec3 target = Vec3.atBottomCenterOf(targetBlock);
            if (target.distanceTo(player.position()) > constants.limit(RangeEnvelope.BLINK) + 1.0D) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_miss");
            }
            AABB body = player.getDimensions(player.getPose()).makeBoundingBox(target);
            if (!level.noCollision(player, body)) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_no_space");
            }
            if (touchesLava(body)) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_lava");
            }
            return target;
        }

        private boolean touchesLava(AABB body) {
            AABB inside = body.deflate(1.0E-7D);
            for (BlockPos pos : BlockPos.betweenClosed(
                    BlockPos.containing(inside.minX, inside.minY, inside.minZ),
                    BlockPos.containing(inside.maxX, inside.maxY, inside.maxZ))) {
                FluidState fluid = level.getFluidState(pos);
                if (fluid.is(FluidTags.LAVA) && pos.getY() + fluid.getHeight(level, pos) > inside.minY) {
                    return true;
                }
            }
            return false;
        }

        private Object blinkSelfToHit(ProgramNode node) {
            ServerPlayer player = playerInput(node, "player");
            Vec3 target = blinkDestination(node, player);
            Vec3 start = player.position();
            level.sendParticles(ParticleTypes.PORTAL, start.x, start.y + 1.0D, start.z, 24, 0.25D, 0.45D, 0.25D, 0.05D);
            player.teleportTo(target.x, target.y, target.z);
            player.resetFallDistance();
            level.sendParticles(ParticleTypes.PORTAL, target.x, target.y + 1.0D, target.z, 32, 0.25D, 0.45D, 0.25D, 0.05D);
            level.playSound(null, target.x, target.y, target.z, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 0.8F, 1.0F);
            return Unit.INSTANCE;
        }

        private Object pushSelf(ProgramNode node) {
            ServerPlayer player = playerInput(node, "player");
            player.push(pushed(node, vectorInput(node, "vector"), Ranges.PUSH_SELF.now()));
            player.hurtMarked = true;
            player.hasImpulse = true;
            player.resetFallDistance();
            if (sung(node)) {
                softenLanding(player);
            }
            return Unit.INSTANCE;
        }

        private Object debugMarker(ProgramNode node) {
            Vec3 position = vectorInput(node, "position");
            level.sendParticles(
                    ParticleTypes.END_ROD,
                    position.x,
                    position.y + 0.2D,
                    position.z,
                    24,
                    0.35D,
                    0.35D,
                    0.35D,
                    0.015D
            );
            level.playSound(
                    null,
                    position.x,
                    position.y,
                    position.z,
                    SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.BLOCKS,
                    0.7F,
                    1.25F
            );
            return Unit.INSTANCE;
        }

        private double numberInput(ProgramNode node, String inputName) {
            Object value = input(node, inputName);
            if (value instanceof Number number) {
                return number.doubleValue();
            }
            throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_type");
        }

        private boolean booleanInput(ProgramNode node, String inputName) {
            Object value = input(node, inputName);
            if (value instanceof Boolean bool) {
                return bool;
            }
            throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_type");
        }

        private Vec3 vectorInput(ProgramNode node, String inputName) {
            Object value = input(node, inputName);
            if (value instanceof Vec3 vector) {
                return vector;
            }
            throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_type");
        }

        private ServerPlayer playerInput(ProgramNode node, String inputName) {
            Object value = input(node, inputName);
            if (value instanceof ServerPlayer player) {
                return player;
            }
            throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_type");
        }

        private List<Entity> entityListInput(ProgramNode node, String inputName) {
            Object value = input(node, inputName);
            if (value instanceof List<?> list && list.stream().allMatch(Entity.class::isInstance)) {
                List<Entity> entities = new ArrayList<>();
                for (Object entry : list) {
                    entities.add((Entity) entry);
                }
                return List.copyOf(entities);
            }
            throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_type");
        }

        private List<BlockPos> blockPosListInput(ProgramNode node, String inputName) {
            Object value = input(node, inputName);
            if (value instanceof List<?> list && list.stream().allMatch(BlockPos.class::isInstance)) {
                List<BlockPos> blockPositions = new ArrayList<>();
                for (Object entry : list) {
                    blockPositions.add((BlockPos) entry);
                }
                return List.copyOf(blockPositions);
            }
            throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_type");
        }

        private List<Vec3> vec3ListInput(ProgramNode node, String inputName) {
            Object value = input(node, inputName);
            if (value instanceof List<?> list && list.stream().allMatch(Vec3.class::isInstance)) {
                List<Vec3> positions = new ArrayList<>();
                for (Object entry : list) {
                    positions.add((Vec3) entry);
                }
                return List.copyOf(positions);
            }
            throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_type");
        }

        private List<Double> numberListInput(ProgramNode node, String inputName) {
            Object value = input(node, inputName);
            if (value instanceof List<?> list && list.stream().allMatch(Number.class::isInstance)) {
                List<Double> numbers = new ArrayList<>();
                for (Object entry : list) {
                    numbers.add(((Number) entry).doubleValue());
                }
                return List.copyOf(numbers);
            }
            throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_type");
        }

        private EffectPlan effectPlanInput(ProgramNode node, String inputName) {
            Object value = input(node, inputName);
            if (value instanceof EffectPlan plan) {
                return plan;
            }
            throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_type");
        }

        private SpatialRegion regionInput(ProgramNode node, String inputName) {
            Object value = input(node, inputName);
            if (value instanceof SpatialRegion region) {
                return region;
            }
            throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_type");
        }

        private CoordinateFrame frameInput(ProgramNode node, String inputName) {
            Object value = input(node, inputName);
            if (value instanceof CoordinateFrame frame) {
                return frame;
            }
            throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_type");
        }

        private CyclicGroupElement cyclicElementInput(ProgramNode node, String inputName) {
            Object value = input(node, inputName);
            if (value instanceof CyclicGroupElement element) {
                return element;
            }
            throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_type");
        }

        private Object input(ProgramNode node, String inputName) {
            return evaluate(source(node.id(), inputName));
        }

        private String source(String nodeId, String inputName) {
            for (ProgramEdge edge : graph.edges()) {
                if (edge.toNodeId().equals(nodeId) && edge.inputName().equals(inputName)) {
                    return edge.fromNodeId();
                }
            }
            throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_missing_input");
        }

        private Vec3 fieldGradient(ProgramNode node) {
            ScalarFieldValue field = scalarFieldInput(node, "field");
            Vec3 point = vectorInput(node, "point");
            double step = numberInput(node, "step");
            SamplePoint originPoint = new SamplePoint(origin.x, origin.y, origin.z);
            SamplePoint targetPoint = new SamplePoint(point.x, point.y, point.z);
            SamplePlanResult result = new SamplePlanner(fieldProviders.definitions()).planField(
                    com.mathmod.field.CalculusOperator.GRADIENT,
                    field.providerId(),
                    originPoint,
                    targetPoint,
                    step,
                    1,
                    sample -> level.hasChunkAt(BlockPos.containing(sample.x(), sample.y(), sample.z()))
            );
            if (!result.valid()) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_field_invalid");
            }
            SamplePlan plan = result.plan().orElseThrow();
            FieldSampler sampler = fieldProviders.runtime()
                    .sampler(field.providerId(), new FieldSamplingContext(level, originPoint))
                    .orElseThrow(() -> new ProgramExecutionException("item.mathmod.programmed_talisman.execute_field_invalid"));
            try {
                List<Double> samples = new ArrayList<>(6);
                for (com.mathmod.field.SampleRequest request : plan.worldSamples()) {
                    FieldSampleValue value = fieldSampleCache.sample(request.providerId(), request.point(), sampler);
                    if (!(value instanceof FieldSampleValue.Scalar scalar)) {
                        throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_field_invalid");
                    }
                    samples.add(scalar.value());
                }
                com.mathmod.field.FieldVector gradient = FieldCalculus.centeredGradient(
                        samples.get(0), samples.get(1), samples.get(2),
                        samples.get(3), samples.get(4), samples.get(5), step
                );
                return new Vec3(gradient.x(), gradient.y(), gradient.z());
            } catch (FieldSampleException | IllegalArgumentException exception) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_field_invalid");
            }
        }

        private ScalarFieldValue projectEnvironmentalChannel(ProgramNode node) {
            attributeFieldInput(node, "field");
            String encoded = node.constants().get("channel");
            if (encoded == null || encoded.isBlank()) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_field_invalid");
            }
            try {
                NamespacedId channel = EnvironmentalFieldServices.resolveChannel(NamespacedId.parse(encoded));
                if (EnvironmentalFieldServices.snapshot().channel(channel).isEmpty()) {
                    throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_field_invalid");
                }
                NamespacedId provider = BuiltInFieldProviders.providerForEnvironmentalChannel(channel);
                if (fieldProviders.definitions().find(provider).isEmpty()) {
                    throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_field_invalid");
                }
                return new ScalarFieldValue(provider);
            } catch (IllegalArgumentException exception) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_field_invalid");
            }
        }

        private ScalarFieldValue scalarFieldInput(ProgramNode node, String inputName) {
            Object value = input(node, inputName);
            if (value instanceof ScalarFieldValue field) {
                return field;
            }
            throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_type");
        }

        private AttributeFieldValue attributeFieldInput(ProgramNode node, String inputName) {
            Object value = input(node, inputName);
            if (value instanceof AttributeFieldValue field) return field;
            throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_type");
        }

        private static double clamp(double value, double min, double max) {
            return Math.max(min, Math.min(max, value));
        }

        /** Applies a server envelope and records the cut when it changes the requested value (MR-02). */
        /** A written reach as it is here: multiplied by the dimension once, then limited. */
        private double reach(ProgramNode node, String parameter, double written, double min, RangeEnvelope envelope) {
            return limited(node, parameter, constants.asked(envelope, written), min, constants.limit(envelope));
        }

        private double limited(ProgramNode node, String parameter, double value, double min, double max) {
            double applied = clamp(value, min, max);
            if (Double.compare(applied, value) != 0) {
                recordSaturation(node, parameter, value, applied);
            }
            return applied;
        }

        private double limitedFinite(ProgramNode node, String parameter, double value, double min, double max) {
            if (!Double.isFinite(value)) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_constant");
            }
            return limited(node, parameter, value, min, max);
        }

        private Vec3 limitedLength(ProgramNode node, String parameter, Vec3 vector, double maxLength) {
            double length = vector.length();
            if (length > maxLength) {
                recordSaturation(node, parameter, length, maxLength);
                return vector.normalize().scale(maxLength);
            }
            return vector;
        }

        private void recordSaturation(ProgramNode node, String parameter, double requested, double applied) {
            ProgramSaturation saturation = new ProgramSaturation(node.id(), node.runeId(), parameter, requested, applied);
            saturations.putIfAbsent(saturation.key(), saturation);
        }

        private List<ProgramSaturation> saturations() {
            return List.copyOf(saturations.values());
        }

        private static double boundedNumber(double value, double min, double max) {
            if (!Double.isFinite(value)) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_constant");
            }
            return clamp(value, min, max);
        }

        private static Vec3 finiteVector(Vec3 vector) {
            if (!Double.isFinite(vector.x) || !Double.isFinite(vector.y) || !Double.isFinite(vector.z)) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_constant");
            }
            return vector;
        }

        private static void ensureFiniteBounds(AABB bounds) {
            if (!Double.isFinite(bounds.minX)
                    || !Double.isFinite(bounds.minY)
                    || !Double.isFinite(bounds.minZ)
                    || !Double.isFinite(bounds.maxX)
                    || !Double.isFinite(bounds.maxY)
                    || !Double.isFinite(bounds.maxZ)) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_bad_constant");
            }
        }

        private interface EffectPlan {
            /**
             * Throws when it would change nothing. Asked before any payment, and of every part before the first one acts.
             *
             * @param roomier who will have more health to fill by then, because of the parts before this one
             */
            void check(ServerLevel level, Predicate<Entity> roomier);

            /** True when it raises how much health this one can have. */
            default boolean makesRoom(Entity target) {
                return false;
            }

            /** Never throws, since another part may have acted before. @return whether it did something */
            boolean execute(ServerLevel level);

            /** Says who gets something, and who gets which push. */
            void foresee(ServerLevel level, Map<Entity, Vec3> pushes, Set<Entity> reached);
        }

        /** @param soft true when the players among them land without harm */
        private record EntityPushEffectPlan(List<Entity> targets, Vec3 vector, boolean soft) implements EffectPlan {
            @Override
            public void foresee(ServerLevel level, Map<Entity, Vec3> pushes, Set<Entity> reached) {
                targets.stream().filter(Entity::isAlive).forEach(target -> pushes.merge(target, vector, Vec3::add));
            }

            @Override
            public void check(ServerLevel level, Predicate<Entity> roomier) {
                requireSome(targets, target -> true);
            }

            @Override
            public boolean execute(ServerLevel level) {
                int affected = 0;
                for (Entity entity : targets) {
                    if (!(entity instanceof LivingEntity livingEntity) || !livingEntity.isAlive()) {
                        continue;
                    }
                    livingEntity.push(vector.x, vector.y, vector.z);
                    livingEntity.hasImpulse = true;
                    if (livingEntity instanceof ServerPlayer player) {
                        player.hurtMarked = true;
                        if (soft) {
                            softenLanding(player);
                        }
                    }
                    level.sendParticles(
                            ParticleTypes.END_ROD,
                            livingEntity.getX(),
                            livingEntity.getY() + 0.6D,
                            livingEntity.getZ(),
                            8,
                            0.2D,
                            0.2D,
                            0.2D,
                            0.015D
                    );
                    affected++;
                }

                if (affected > 0) {
                    Entity first = targets.get(0);
                    level.playSound(
                            null,
                            first.getX(),
                            first.getY(),
                            first.getZ(),
                            SoundEvents.AMETHYST_BLOCK_CHIME,
                            SoundSource.PLAYERS,
                            0.7F,
                            1.4F
                    );
                }
                return affected > 0;
            }
        }

        private record EntityHealEffectPlan(List<Entity> targets, float amount) implements EffectPlan {
            @Override
            public void foresee(ServerLevel level, Map<Entity, Vec3> pushes, Set<Entity> reached) {
                reached.addAll(targets);
            }

            @Override
            public void check(ServerLevel level, Predicate<Entity> roomier) {
                requireSome(targets, target -> true);
                if (targets.stream().noneMatch(entity -> entity instanceof LivingEntity livingEntity
                        && livingEntity.isAlive() && (livingEntity.getHealth() < livingEntity.getMaxHealth() || roomier.test(entity)))) {
                    throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_nobody_hurt");
                }
            }

            @Override
            public boolean execute(ServerLevel level) {
                int affected = 0;
                for (Entity entity : targets) {
                    if (!(entity instanceof LivingEntity livingEntity) || !livingEntity.isAlive()) {
                        continue;
                    }
                    float before = livingEntity.getHealth();
                    livingEntity.heal(amount);
                    if (livingEntity.getHealth() <= before) {
                        continue;
                    }
                    level.sendParticles(
                            ParticleTypes.HEART,
                            livingEntity.getX(),
                            livingEntity.getY() + livingEntity.getBbHeight() * 0.65D,
                            livingEntity.getZ(),
                            6,
                            0.25D,
                            0.25D,
                            0.25D,
                            0.02D
                    );
                    affected++;
                }
                return affected > 0;
            }
        }

        private record EntityStatusEffectPlan(
                List<Entity> targets,
                Holder<MobEffect> effect,
                int duration,
                int amplifier,
                boolean affectPlayers,
                ParticleOptions particles
        ) implements EffectPlan {
            @Override
            public void foresee(ServerLevel level, Map<Entity, Vec3> pushes, Set<Entity> reached) {
                targets.stream().filter(target -> affectPlayers || !(target instanceof ServerPlayer)).forEach(reached::add);
            }

            @Override
            public void check(ServerLevel level, Predicate<Entity> roomier) {
                requireSome(targets, target -> affectPlayers || !(target instanceof ServerPlayer));
            }

            @Override
            public boolean makesRoom(Entity target) {
                if (!targets.contains(target) || !(target instanceof LivingEntity living) || !affectPlayers && target instanceof ServerPlayer
                        || living.hasEffect(effect) && living.getEffect(effect).getAmplifier() >= amplifier) {
                    return false;
                }
                boolean[] more = {false};
                effect.value().createModifiers(amplifier, (attribute, modifier) -> more[0] |= attribute.is(Attributes.MAX_HEALTH) && modifier.amount() > 0.0D);
                return more[0];
            }

            @Override
            public boolean execute(ServerLevel level) {
                int affected = 0;
                for (Entity entity : targets) {
                    if (!(entity instanceof LivingEntity livingEntity)
                            || !livingEntity.isAlive()
                            || (!affectPlayers && livingEntity instanceof ServerPlayer)) {
                        continue;
                    }
                    livingEntity.addEffect(new MobEffectInstance(
                            effect,
                            duration,
                            amplifier,
                            false,
                            true,
                            true
                    ));
                    level.sendParticles(
                            particles,
                            livingEntity.getX(),
                            livingEntity.getY() + livingEntity.getBbHeight() * 0.6D,
                            livingEntity.getZ(),
                            8,
                            0.25D,
                            0.3D,
                            0.25D,
                            0.02D
                    );
                    affected++;
                }
                return affected > 0;
            }
        }

        /** Whoever it would not change now is left alone. */
        private record PropertyPlan(List<Entity> targets, Property property, double level, double seconds) implements EffectPlan {
            private boolean changes(Entity target) {
                return target instanceof LivingEntity creature && PropertyWork.changes(property, creature, level, seconds);
            }

            @Override
            public void foresee(ServerLevel world, Map<Entity, Vec3> pushes, Set<Entity> reached) {
                targets.stream().filter(this::changes).forEach(reached::add);
            }

            @Override
            public void check(ServerLevel world, Predicate<Entity> roomier) {
                requireSome(targets, target -> !property.harms() || !(target instanceof ServerPlayer));
                if (targets.stream().noneMatch(this::changes)) {
                    throw new ProgramExecutionException("property.mathmod.nothing_to_change");
                }
            }

            @Override
            public boolean execute(ServerLevel world) {
                int affected = 0;
                for (Entity entity : targets) {
                    if (entity instanceof LivingEntity creature && PropertyWork.write(property, creature, level, seconds)) {
                        world.sendParticles(property.harms() ? ParticleTypes.CRIT : ParticleTypes.HAPPY_VILLAGER, creature.getX(), creature.getY() + creature.getBbHeight() * 0.6D, creature.getZ(),
                                8, 0.25D, 0.3D, 0.25D, 0.02D);
                        affected++;
                    }
                }
                return affected > 0;
            }
        }

        private record DefensiveTarget(java.util.UUID entityId, java.util.UUID casterId) {
            private LivingEntity resolve(ServerLevel level) {
                return find(level).orElseThrow(() -> new ProgramExecutionException("item.mathmod.programmed_talisman.execute_p9_bad_target"));
            }

            private Optional<LivingEntity> find(ServerLevel level) {
                return level.getEntity(entityId) instanceof LivingEntity living && living.isAlive()
                        && !(living instanceof ServerPlayer player && !player.getUUID().equals(casterId)) ? Optional.of(living) : Optional.empty();
            }
        }

        private record CleansingEffectPlan(DefensiveTarget target) implements EffectPlan {
            private static final List<Holder<MobEffect>> CLEANSED = List.of(MobEffects.POISON, MobEffects.WITHER, MobEffects.WEAKNESS);

            @Override
            public void foresee(ServerLevel level, Map<Entity, Vec3> pushes, Set<Entity> reached) {
                reached.add(target.resolve(level));
            }

            @Override
            public void check(ServerLevel level, Predicate<Entity> roomier) {
                if (CLEANSED.stream().noneMatch(target.resolve(level)::hasEffect)) {
                    throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_p9_no_effect");
                }
            }

            @Override
            public boolean execute(ServerLevel level) {
                LivingEntity livingEntity = target.find(level).orElse(null);
                if (livingEntity == null || CLEANSED.stream().noneMatch(livingEntity::hasEffect)) {
                    return false;
                }
                CLEANSED.forEach(livingEntity::removeEffect);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        livingEntity.getX(), livingEntity.getY() + livingEntity.getBbHeight() * 0.6D, livingEntity.getZ(),
                        10, 0.25D, 0.3D, 0.25D, 0.02D);
                level.playSound(null, livingEntity.getX(), livingEntity.getY(), livingEntity.getZ(),
                        SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7F, 1.65F);
                return true;
            }
        }

        private record DefensiveStatusEffectPlan(
                DefensiveTarget target,
                Holder<MobEffect> effect,
                int duration,
                int amplifier,
                ParticleOptions particles,
                boolean renews
        ) implements EffectPlan {
            @Override
            public void foresee(ServerLevel level, Map<Entity, Vec3> pushes, Set<Entity> reached) {
                reached.add(target.resolve(level));
            }

            @Override
            public void check(ServerLevel level, Predicate<Entity> roomier) {
                if (!renews && target.resolve(level).hasEffect(effect)) {
                    throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_effect_active");
                }
            }

            @Override
            public boolean execute(ServerLevel level) {
                LivingEntity livingEntity = target.find(level).orElse(null);
                if (livingEntity == null) {
                    return false;
                }
                livingEntity.addEffect(new MobEffectInstance(effect, duration, amplifier, false, true, true));
                level.sendParticles(particles,
                        livingEntity.getX(), livingEntity.getY() + livingEntity.getBbHeight() * 0.6D, livingEntity.getZ(),
                        10, 0.25D, 0.3D, 0.25D, 0.02D);
                return true;
            }
        }

        private record SoulBindingEffectPlan(List<Entity> targets, Vec3 anchor, int duration) implements EffectPlan {
            @Override
            public void foresee(ServerLevel level, Map<Entity, Vec3> pushes, Set<Entity> reached) {
                targets.stream().filter(target -> !(target instanceof ServerPlayer)).forEach(reached::add);
            }

            @Override
            public void check(ServerLevel level, Predicate<Entity> roomier) {
                requireSome(targets, target -> !(target instanceof ServerPlayer));
            }

            @Override
            public boolean execute(ServerLevel level) {
                int affected = 0;
                for (Entity entity : targets) {
                    if (!(entity instanceof LivingEntity livingEntity)
                            || !livingEntity.isAlive()
                            || livingEntity instanceof ServerPlayer) {
                        continue;
                    }
                    SoulBoundEffect.bindTo(livingEntity, anchor);
                    livingEntity.addEffect(new MobEffectInstance(
                            ModMobEffects.SOUL_BOUND,
                            duration,
                            0,
                            false,
                            true,
                            true
                    ));
                    level.sendParticles(
                            ParticleTypes.SOUL_FIRE_FLAME,
                            livingEntity.getX(),
                            livingEntity.getY() + livingEntity.getBbHeight() * 0.5D,
                            livingEntity.getZ(),
                            10,
                            0.3D,
                            0.35D,
                            0.3D,
                            0.015D
                    );
                    affected++;
                }
                return affected > 0;
            }
        }

        private record CompositeEffectPlan(List<EffectPlan> plans) implements EffectPlan {
            @Override
            public void foresee(ServerLevel level, Map<Entity, Vec3> pushes, Set<Entity> reached) {
                plans.forEach(plan -> plan.foresee(level, pushes, reached));
            }

            @Override
            public void check(ServerLevel level, Predicate<Entity> roomier) {
                Predicate<Entity> before = roomier;
                for (EffectPlan plan : plans) {
                    plan.check(level, before);
                    before = before.or(plan::makesRoom);
                }
            }

            @Override
            public boolean makesRoom(Entity target) {
                return plans.stream().anyMatch(plan -> plan.makesRoom(target));
            }

            @Override
            public boolean execute(ServerLevel level) {
                boolean acted = false;
                for (EffectPlan plan : plans) {
                    acted |= plan.execute(level);
                }
                return acted;
            }
        }

        private static void requireSome(List<Entity> targets, Predicate<Entity> reaches) {
            if (targets.stream().noneMatch(target -> target instanceof LivingEntity living && living.isAlive() && reaches.test(target))) {
                throw new ProgramExecutionException("item.mathmod.programmed_talisman.execute_empty_targets");
            }
        }

        private record ScalarFieldValue(com.mathmod.util.NamespacedId providerId) { }

        private enum AttributeFieldValue { INSTANCE }

        private record SurveyChannel(NamespacedId providerId, NamespacedId channelId) { }
    }

    private enum Unit {
        INSTANCE
    }

    /** A work on the world that failed and could not be taken back whole. Whoever reads the log can mend it. */
    private static final class WorldNotRestoredException extends RuntimeException {
        private final transient TerrainRefusal refusal;

        private WorldNotRestoredException(TerrainRefusal refusal) {
            this.refusal = refusal;
        }
    }

    private static final class ProgramExecutionException extends RuntimeException {
        private final String messageKey;
        private final transient Object[] messageArguments;

        private ProgramExecutionException(String messageKey, Object... messageArguments) {
            this.messageKey = messageKey;
            this.messageArguments = messageArguments;
        }

        private Object[] messageArguments() {
            return messageArguments;
        }

        private String messageKey() {
            return messageKey;
        }
    }
}
