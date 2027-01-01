package com.mathmod.ritual;

import com.mathmod.block.RitualSheetBlockEntity;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.dimension.DimensionConstants;
import com.mathmod.dimension.DimensionConstantsServices;
import com.mathmod.dimension.RangeEnvelope;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Outline;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Sign;
import com.mathmod.errand.BlockPlaces;
import com.mathmod.program.EachCast;
import com.mathmod.errand.ErrandPost;
import com.mathmod.errand.ErrandReport;
import com.mathmod.errand.ErrandReport.Mood;
import com.mathmod.errand.ErrandReport.State;
import com.mathmod.errand.ItemPlace;
import com.mathmod.errand.ItemStore;
import com.mathmod.errand.NetworkWords;
import com.mathmod.program.ProgramExecutionPolicy;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramExecutor;
import com.mathmod.program.ProgramExecutor.Foresight;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.scene.Effect;
import com.mathmod.scene.Effect.Act;
import com.mathmod.scene.Effect.Body;
import com.mathmod.scene.Effect.Site;
import com.mathmod.scene.Effect.Trip;
import com.mathmod.scene.Effect.Why;
import com.mathmod.seal.SealCircle;
import com.mathmod.seal.SealHaul;
import com.mathmod.seal.SealWork;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import com.mathmod.tables.Ranges;
import com.mathmod.terrain.TerrainRefusal;

/** Foresees what each ritual would do now. A ritual that the screen cannot show yet has {@link Effect#NONE}. */
public final class RitualEffects {
    private RitualEffects() {
    }

    /** @param viewer who looks, and is "I" for a circle that acts when it is touched */
    public static Effect of(ServerPlayer viewer, RuneAnchorBlockEntity anchor) {
        ServerLevel level = viewer.serverLevel();
        if (anchor.hasProgram()) {
            return Effect.NONE;
        }
        if (anchor.acting().isPresent()) {
            return NetworkCenters.of(level, anchor.getBlockPos()).flatMap(NetworkCenter::lists)
                    .map(area -> each(EachCast.of(level, anchor.getBlockPos(), anchor.acting().get(), area, viewer))).orElse(Effect.NONE);
        }
        if (anchor.isGroundWork()) {
            return anchor.ground().effect(level, anchor);
        }
        if (anchor.network().found()) {
            return NetworkCenter.says(anchor.network()) ? center(level, anchor) : errands(level, anchor.getBlockPos(), anchor.network().errands(),
                    errand -> BlockPlaces.of(level, anchor.getBlockPos(), errand, ItemPlace.around(anchor.getBlockPos()), anchor.network().until()));
        }
        CircleReading circle = anchor.helped(level).orElse(anchor.circle());
        if (SealHaul.says(circle)) {
            return sealed(level, anchor.getBlockPos(), circle);
        }
        if (SealCircle.says(circle)) {
            return sealing(viewer, anchor.getBlockPos(), circle);
        }
        if (!circle.found() || circle.phrases().stream().anyMatch(phrase -> phrase.kind() != Phrase.Kind.PUSH && phrase.kind() != Phrase.Kind.KEEP)) {
            return Effect.NONE;
        }
        Optional<KeptCircle> kept = KeptCircle.of(circle).filter(any -> anchor.altar(level).isPresent());
        return kept.isPresent() ? kept(viewer, anchor.getBlockPos(), kept.get()) : once(viewer, anchor, circle);
    }

    public static Effect of(ServerLevel level, RitualSheetBlockEntity sheet) {
        return sheet.errand().filter(errand -> !errand.stores())
                .map(errand -> errands(level, sheet.getBlockPos(), List.of(errand), any -> sheet.places())).orElse(Effect.NONE);
    }

    /** The blocks that would go. Only the one who touches it says where to, with a look. */
    private static Effect sealed(ServerLevel level, BlockPos anchor, CircleReading circle) {
        List<BlockPos> blocks = SealHaul.around(level, anchor, circle);
        return new Effect(Act.SEND, circle.until(), circle.from(), List.of(), blocks.stream().map(pos -> new Site(pos, false)).toList(), List.of(),
                blocks.isEmpty() ? Optional.of(Component.translatable("block.mathmod.rune_anchor.circle.no_sealed")) : note(ProgramExecutor.refusal(circle, level)), circle.outline());
    }

    /** The blocks that would be sealed. What keeps one of them keeps all, so the screen says why. */
    private static Effect sealing(ServerPlayer viewer, BlockPos anchor, CircleReading circle) {
        ServerLevel level = viewer.serverLevel();
        List<BlockPos> blocks = SealCircle.around(level, anchor, circle);
        Optional<Component> note = blocks.isEmpty() ? Optional.of(Component.translatable("block.mathmod.rune_anchor.circle.nothing_to_seal", NetworkWords.matter(circle.phrases().getFirst().whoMark())))
                : note(ProgramExecutor.refusal(circle, level)).or(() -> SealWork.refusal(level, viewer, blocks).map(TerrainRefusal::message));
        return new Effect(Act.SEAL, circle.until(), circle.from(), List.of(), blocks.stream().map(pos -> new Site(pos, false)).toList(), List.of(), note, circle.outline());
    }

    // ---- about creatures

    private static Effect kept(ServerPlayer viewer, BlockPos anchor, KeptCircle circle) {
        ServerLevel level = viewer.serverLevel();
        double scale = DimensionConstantsServices.forPlace(level, Vec3.atCenterOf(anchor)).rangeScale();
        List<Phrase> phrases = circle.reading().phrases();
        List<List<LivingEntity>> served = phrases.stream().map(phrase -> CorrespondenceRitual.served(level, anchor, circle, phrase)).toList();
        List<Body> bodies = around(viewer, anchor, circle.until(scale), circle.outline(scale)).stream().map(creature -> {
            List<Mark> states = new ArrayList<>();
            for (int i = 0; i < phrases.size(); i++) {
                if (served.get(i).contains(creature)) {
                    states.add(phrases.get(i).givenMark());
                }
            }
            return new Body(creature.getId(), states.isEmpty() ? why(phrases, creature, anchor, circle.from(scale), circle.outline(scale)) : Why.COUNTS, Vec3.ZERO, states);
        }).toList();
        return new Effect(Act.KEEP, circle.until(scale), circle.from(scale), bodies, List.of(), List.of(), note(ProgramExecutor.refusal(circle.reading(), level)), circle.outline(scale));
    }

    /** Everybody on a list, wherever they are in the area of its network. */
    private static Effect each(EachCast cast) {
        List<Body> bodies = new ArrayList<>();
        cast.targets().forEach(target -> {
            Vec3 push = target.seen().pushes().get(target.creature());
            bodies.add(new Body(target.creature().getId(), Why.COUNTS, push == null ? Vec3.ZERO : target.creature().getDeltaMovement().add(push), cast.states()));
        });
        cast.left().forEach((creature, why) -> bodies.add(new Body(creature.getId(), why == EachCast.Left.TOO_MANY ? Why.TOO_MANY : Why.NOT_NOW, Vec3.ZERO, List.of())));
        return new Effect(cast.states().isEmpty() ? Act.PUSH : Act.GIVE, 0.0D, 0.0D, bodies, List.of(), List.of(), note(cast.refusal()));
    }

    private static Effect once(ServerPlayer viewer, RuneAnchorBlockEntity anchor, CircleReading circle) {
        ServerLevel level = viewer.serverLevel();
        BlockPos pos = anchor.getBlockPos();
        Foresight seen = ProgramExecutor.foresee(circle, level, pos, viewer, anchor.choir().shines() ? anchor.choir().gain() : 1.0D);
        boolean wide = circle.phrases().stream().anyMatch(phrase -> phrase.who() != Sign.SELF);
        double until = wide ? until(circle, DimensionConstantsServices.forPlace(level, Vec3.atCenterOf(pos))) : 0.0D;
        List<LivingEntity> near = around(viewer, pos, until, circle.outline());
        seen.reached().stream().filter(LivingEntity.class::isInstance).map(LivingEntity.class::cast).filter(creature -> !near.contains(creature)).forEach(near::add);
        List<Body> bodies = near.stream().map(creature -> {
            boolean counts = seen.reached().contains(creature);
            List<Mark> states = !counts ? List.of() : circle.phrases().stream()
                    .filter(phrase -> phrase.kind() == Phrase.Kind.KEEP && CorrespondenceRitual.is(phrase.who(), creature)).map(Phrase::givenMark).toList();
            return new Body(creature.getId(), counts ? Why.COUNTS : why(circle.phrases(), creature, pos, circle.from(), circle.outline()),
                    seen.pushes().containsKey(creature) ? creature.getDeltaMovement().add(seen.pushes().get(creature)) : Vec3.ZERO, states);
        }).toList();
        boolean pushes = circle.phrases().stream().anyMatch(phrase -> phrase.kind() == Phrase.Kind.PUSH);
        return new Effect(pushes ? Act.PUSH : Act.GIVE, until, wide ? circle.from() : 0.0D, bodies, List.of(), List.of(), note(seen.refusal()), wide ? circle.outline() : Outline.NONE);
    }

    /** As far as the senses of a circle reach here, and never past its own line. */
    static double until(CircleReading circle, DimensionConstants constants) {
        double most = Ranges.CREATURE_SEARCH.now();
        double written = circle.until() > 0.0D ? Math.min(circle.until(), most) : most;
        double senses = Math.min(constants.asked(RangeEnvelope.TARGET_QUERY, written), constants.limit(RangeEnvelope.TARGET_QUERY));
        return circle.until() > 0.0D ? Math.min(senses, Math.min(written, constants.limit(RangeEnvelope.REGION_RADIUS))) : senses;
    }

    /** Everybody in the area whom the viewer could see, the nearest first. */
    private static List<LivingEntity> around(ServerPlayer viewer, BlockPos anchor, double until, Outline outline) {
        Vec3 center = Vec3.atCenterOf(anchor);
        List<LivingEntity> near = new ArrayList<>(viewer.serverLevel().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, 2.0D * until, 2.0D * until, 2.0D * until),
                creature -> creature.isAlive() && !creature.isSpectator() && !creature.isInvisibleTo(viewer) && creature.distanceToSqr(center) <= until * until
                        && CorrespondenceRitual.holds(outline.end(), center, creature)));
        near.sort(Comparator.comparingDouble(creature -> creature.distanceToSqr(center)));
        return near;
    }

    private static Why why(List<Phrase> phrases, LivingEntity creature, BlockPos anchor, double from, Outline outline) {
        if (phrases.stream().noneMatch(phrase -> CorrespondenceRitual.is(phrase.who(), creature))) {
            boolean players = phrases.stream().anyMatch(phrase -> phrase.who() == Sign.SELF);
            boolean creatures = phrases.stream().anyMatch(phrase -> phrase.who() == Sign.CREATURES);
            return creature instanceof ServerPlayer ? Why.NO_PLAYERS : players && !creatures ? Why.ONLY_PLAYERS : Why.ONLY_FOES;
        }
        Vec3 center = Vec3.atCenterOf(anchor);
        return creature.distanceToSqr(center) < from * from || !CorrespondenceRitual.holds(outline.start(), center, creature) ? Why.TOO_CLOSE
                : creature instanceof ServerPlayer ? Why.NOT_NOW : Why.TOO_MANY;
    }

    private static Optional<Component> note(Optional<ProgramExecutionResult> refusal) {
        return refusal.map(ProgramMessageComponents::executionResult);
    }

    // ---- about matter

    private static Effect center(ServerLevel level, RuneAnchorBlockEntity anchor) {
        List<Site> sites = new ArrayList<>();
        anchor.center().store().places().stream().map(ItemPlace::pos).distinct().forEach(pos -> sites.add(new Site(pos, true)));
        anchor.center().posts().stream().map(ErrandPost::pos).distinct().forEach(pos -> sites.add(new Site(pos, false)));
        BlockPos middle = anchor.getBlockPos();
        sites.sort(Comparator.comparingDouble(site -> site.pos().distSqr(middle)));
        return new Effect(Act.STORE, NetworkCenter.reach(level, anchor.network()), 0.0D, List.of(), sites, List.of(),
                anchor.center().lit() ? Optional.empty() : Optional.of(Component.translatable("screen.mathmod.ritual_scene.effect.unlit")));
    }

    private static Effect errands(ServerLevel level, BlockPos pos, List<Errand> errands, Function<Errand, List<ItemPlace>> places) {
        Optional<NetworkCenter> center = NetworkCenters.of(level, pos);
        ItemStore store = center.map(NetworkCenter::store).orElse(ItemStore.EMPTY);
        Act act = Act.NONE;
        Optional<Component> note = Optional.empty();
        Set<Site> sites = new HashSet<>();
        List<Trip> trips = new ArrayList<>();
        for (int i = 0; i < errands.size(); i++) {
            Errand errand = errands.get(i);
            Act does = act(errand);
            if (does == Act.NONE) {
                continue;
            }
            if (act == Act.NONE) {
                act = does;
                ErrandReport report = center.isEmpty() ? ErrandReport.of(State.ASLEEP) : center.get().report(pos, i);
                note = report.state().mood() == Mood.WORKS || report.state() == State.WAITS ? Optional.empty() : Optional.of(report.line());
            }
            ErrandPost.Route route = new ErrandPost(pos, i, errand, places.apply(errand), false).route(level, store);
            route.here().forEach(here -> sites.add(new Site(here, false)));
            for (BlockPos here : route.here()) {
                for (Mark what : route.comes()) {
                    store.nearest(level, here, what).ifPresent(there -> trips.add(new Trip(there, here, what, false)));
                }
                for (Mark what : route.goes()) {
                    store.nearest(level, here, what).ifPresent(there -> trips.add(new Trip(here, there, what, does == Act.MAKE)));
                }
            }
        }
        trips.forEach(trip -> {
            for (BlockPos end : List.of(trip.from(), trip.to())) {
                if (!sites.contains(new Site(end, false))) {
                    sites.add(new Site(end, true));
                }
            }
        });
        return act == Act.NONE ? Effect.NONE : new Effect(act, 0.0D, 0.0D, List.of(),
                sites.stream().sorted(Comparator.comparing(Site::pos)).toList(), trips, note);
    }

    private static Act act(Errand errand) {
        return errand.writes() ? errand.what().sign() == Sign.WORKING ? Act.CHANGE : Act.NONE : switch (errand.kind()) {
            case CARRY, MOVE -> Act.CARRY;
            case STOCK -> errand.stores() ? Act.NONE : Act.STOCK;
            case MAKE, PART -> Act.MAKE;
            case COUNT -> Act.NONE;
        };
    }
}
