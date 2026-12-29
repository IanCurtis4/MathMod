package com.mathmod.ritual;

import com.mathmod.block.RitualSheetBlockEntity;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.Errand.Answer;
import com.mathmod.drawing.Errand.Result;
import com.mathmod.drawing.Formula;
import com.mathmod.drawing.Judgement;
import com.mathmod.drawing.Judgement.Source;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.NetworkReading;
import com.mathmod.drawing.Seal;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.errand.ErrandReport.Mood;
import com.mathmod.errand.LogicPost;
import com.mathmod.errand.NetworkValues;
import com.mathmod.errand.PostId;
import com.mathmod.figure.ChalkWave;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatFigures;
import com.mathmod.great.GreatReading;
import com.mathmod.great.GreatVerb;
import com.mathmod.great.GreatWords;
import com.mathmod.library.Gives;
import com.mathmod.library.LibraryEntry;
import com.mathmod.library.RitualLibrary;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.ritual.Survey.Corner;
import com.mathmod.scene.RitualLink;
import com.mathmod.scene.RitualLink.Role;
import com.mathmod.scene.RitualScenes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Finds the whole drawings that another one has to do with: the corners of its triangle, what gives it a value or takes one,
 * and a Center and its phrases. It only reads what the rituals know already.
 */
public final class RitualLinks {
    private final ServerPlayer player;
    private final ServerLevel level;
    private final BlockPos pos;
    private final List<RitualLink> links = new ArrayList<>();

    private RitualLinks(ServerPlayer player, BlockPos pos) {
        this.player = player;
        level = player.serverLevel();
        this.pos = pos;
    }

    public static List<RitualLink> of(ServerPlayer player, RuneAnchorBlockEntity anchor) {
        RitualLinks found = new RitualLinks(player, anchor.getBlockPos());
        found.whole();
        found.waves(anchor);
        found.add(Role.READ, PieceAbove.read(found.level, anchor), null);
        found.add(Role.HEEDED, PieceAbove.readers(found.level, found.pos), null);
        if (!anchor.hasProgram() && anchor.great().isPresent()) {
            found.great(anchor.great().get());
        } else if (!anchor.hasProgram()) {
            NetworkReading network = anchor.network();
            if (NetworkCenter.says(network)) {
                found.center(anchor, network);
            } else if (network.found() || network.judgement().isPresent()) {
                found.phrase(anchor.said(), network.errands(), network.judgement());
            } else {
                found.corner(anchor);
            }
        }
        return found.sorted();
    }

    public static List<RitualLink> of(ServerPlayer player, RitualSheetBlockEntity sheet) {
        RitualLinks found = new RitualLinks(player, sheet.getBlockPos());
        sheet.errand().ifPresent(errand -> found.phrase(sheet.drawing(), List.of(errand), Optional.empty()));
        return found.sorted();
    }

    /** By role, and as they were found in each. */
    private List<RitualLink> sorted() {
        return links.stream().sorted(Comparator.comparing(RitualLink::role)).limit(RitualLink.MOST).toList();
    }

    // ---- great figures

    /** What stands on each corner of the figure, or could. */
    private void great(GreatFigure figure) {
        GreatReading reading = GreatFigures.read(level, pos, figure);
        boolean cipher = reading.verb().filter(GreatVerb::spreads).isPresent();
        for (GreatReading.Corner corner : reading.corners()) {
            BlockPos place = GreatFigures.place(pos, figure, corner.index());
            Optional<Spot> spot = Optional.of(figure.corner(corner.index()));
            Component answer = GreatWords.answer(corner, cipher);
            LibraryEntry entry = RitualLibrary.at(player, place).orElse(null);
            if (corner.given().isEmpty()) {
                links.add(new RitualLink(Role.EMPTY, Optional.empty(), new Mark(Spot.CENTER, Sign.PLACE, 0), GreatWords.asks(corner), answer, Mood.WAITS,
                        corner.question() == null ? Gives.NOTHING : corner.question().takes(), spot));
            } else {
                Mood mood = corner.question() != null && !corner.right() ? Mood.STOPPED : entry == null ? Mood.WORKS : entry.mood();
                links.add(new RitualLink(Role.CORNER, entry != null && RitualScenes.mayLook(player, place) ? Optional.of(place) : Optional.empty(),
                        entry == null ? new Mark(Spot.CENTER, Sign.FULL, 0) : entry.symbol(), entry == null ? level.getBlockState(place).getBlock().getName() : entry.name(),
                        answer, mood, Gives.NOTHING, spot));
            }
        }
    }

    private void whole() {
        GreatFigures.cornersAt(level, pos).forEach(part -> add(Role.WHOLE, part.middle().getBlockPos(), null));
    }

    // ---- waves

    private void waves(RuneAnchorBlockEntity anchor) {
        if (!anchor.hears()) {
            return;
        }
        List<BlockPos> others = ChalkWave.reached(level, pos);
        others.stream().filter(other -> level.getBlockEntity(other) instanceof RuneAnchorBlockEntity block && block.notes()).forEach(other -> wave(Role.WAKER, other));
        if (anchor.notes()) {
            others.forEach(other -> wave(Role.WAKES, other));
        }
    }

    /** One that was refused shows where the last wave stopped. */
    private void wave(Role role, BlockPos other) {
        add(role, other, null);
        if (level.getBlockEntity(other) instanceof RuneAnchorBlockEntity block && block.refusal().isPresent()) {
            links.replaceAll(link -> link.role() == role && link.to().filter(other::equals).isPresent()
                    ? new RitualLink(role, link.to(), link.symbol(), link.name(), link.note(), Mood.STOPPED, link.asks(), link.corner()) : link);
        }
    }

    // ---- triangles

    private void corner(RuneAnchorBlockEntity anchor) {
        Optional<Corner> here = TriangulationNet.of(level).at(pos);
        if (here.isEmpty() || SightLine.of(anchor.circle()).isEmpty()) {
            return;
        }
        List<Corner> others = anchor.corner().neighbors(level, pos);
        others.forEach(corner -> add(Role.CORNER, at(corner), new Mark(Spot.CENTER, Sign.SELF, 0), Component.translatable(Ritual.TRIANGULATION.titleKey()), null));
        if (others.isEmpty()) {
            ProgramExecutionResult gap = TriangulationCorner.gap(level, here.get());
            empty(Gives.WAY, Component.translatable(gap.messageKey(), gap.messageArguments().toArray()));
        }
    }

    private void center(RuneAnchorBlockEntity anchor, NetworkReading reading) {
        NetworkCenter center = anchor.center();
        if (!center.lit()) {
            return;
        }
        Corner here = center.corner(level, pos, reading);
        if (here != null) {
            List<NetworkCenters.Member> others = NetworkCenters.joined(level, here);
            others.forEach(other -> add(Role.CORNER, other.anchor(), new Mark(Spot.CENTER, Sign.NETWORK, 0), Component.translatable(Ritual.NETWORK.titleKey()), null));
            if (others.isEmpty()) {
                empty(Gives.STORE, NetworkCenter.gap(level, here));
            }
        }
        Stream.concat(center.posts().stream().map(post -> post.pos()), center.values().posts().stream().map(LogicPost::pos))
                .distinct().sorted(Comparator.comparingDouble(pos::distSqr)).limit(RitualLink.MOST).forEach(post -> add(Role.PHRASE, post, null));
    }

    private static BlockPos at(Corner corner) {
        return new BlockPos(corner.x(), corner.y(), corner.z());
    }

    private void empty(Gives asks, Component lacks) {
        links.add(new RitualLink(Role.EMPTY, Optional.empty(), new Mark(Spot.CENTER, asks == Gives.STORE ? Sign.NETWORK : Sign.SELF, 0),
                Component.translatable("screen.mathmod.ritual_scene.link.missing"), lacks, Mood.WAITS, asks, Optional.empty()));
    }

    // ---- a phrase and its values

    private void phrase(ChalkDrawing drawing, List<Errand> errands, Optional<Judgement> judgement) {
        NetworkCenters.Member own = NetworkCenters.around(level, pos).orElse(null);
        if (own == null) {
            return;
        }
        add(Role.NETWORK, own.anchor(), null);
        List<NetworkCenter> network = own.center().members();
        NetworkValues values = own.center().values();
        Formula formula = Formula.of(drawing);
        for (int i = 0; i < errands.size(); i++) {
            Errand errand = errands.get(i);
            for (int question = 0; question < errand.kind().questions().size(); question++) {
                Spot corner = spot(formula, i, errand.kind().questions().get(question));
                seals(errand.answers().get(question)).forEach(seal -> add(Role.SOURCE, sayers(network, seal), corner));
            }
            seals(errand.pace()).forEach(seal -> add(Role.SOURCE, sayers(network, seal), Spot.CENTER));
        }
        judgement.ifPresent(judged -> {
            for (int i = 0; i < judged.conditions().size(); i++) {
                Judgement.Condition condition = judged.conditions().get(i);
                switch (condition.source()) {
                    case Source.Wire ignored -> add(Role.SOURCE, values.sources(new PostId(pos, 0), i), condition.circle().center());
                    case Source.Named named -> add(Role.SOURCE, sayers(network, named.seal()), condition.circle().center());
                    case Source.Stored ignored -> {
                    }
                }
            }
        });
        add(Role.READER, values.readers(pos), null);
        values.posts().stream().filter(post -> post.pos().equals(pos)).flatMap(post -> post.results().stream()).forEach(result -> {
            if (result instanceof Result.Named named) {
                add(Role.READER, network.stream().flatMap(center -> readers(center, named.seal())).toList(), null);
            }
        });
    }

    private static Spot spot(Formula formula, int figure, Errand.Question question) {
        return figure >= formula.clauses().size() ? null : formula.clauses().get(figure).pieces().stream()
                .filter(piece -> piece.question().equals(question.name().toLowerCase(Locale.ROOT))).map(Formula.Piece::spot).findFirst().orElse(null);
    }

    /** The names that an answer reads, also those of a smaller figure on its corner. */
    private static Stream<Seal> seals(Answer answer) {
        return switch (answer) {
            case Answer.Named named -> Stream.of(named.seal());
            case Answer.Inner inner -> seals(inner.count());
            case Answer.Usual ignored -> Stream.empty();
            case Answer.Symbol ignored -> Stream.empty();
        };
    }

    private static Stream<Seal> seals(Errand errand) {
        return Stream.concat(errand.answers().stream(), Stream.of(errand.pace())).flatMap(RitualLinks::seals);
    }

    private static List<BlockPos> sayers(List<NetworkCenter> network, Seal seal) {
        return network.stream().flatMap(center -> center.values().posts().stream()).filter(post -> post.results().contains(new Result.Named(seal))).map(LogicPost::pos).toList();
    }

    private static Stream<BlockPos> readers(NetworkCenter center, Seal seal) {
        return Stream.concat(
                center.posts().stream().filter(post -> seals(post.errand()).anyMatch(seal::equals)).map(post -> post.pos()),
                center.values().posts().stream().filter(post -> post.count() != null ? seals(post.count()).anyMatch(seal::equals)
                        : post.judgement() != null && post.judgement().conditions().stream().anyMatch(condition -> condition.source().equals(new Source.Named(seal)))).map(LogicPost::pos));
    }

    // ---- one link

    private void add(Role role, Collection<BlockPos> others, Spot corner) {
        others.stream().distinct().sorted(Comparator.comparingDouble(pos::distSqr)).forEach(other -> add(role, other, corner));
    }

    private void add(Role role, BlockPos other, Spot corner) {
        add(role, other, new Mark(Spot.CENTER, Sign.NETWORK, 0), Component.translatable("screen.mathmod.ritual_scene.drawing"), corner);
    }

    /** @param symbol and the name of it when it is not loaded */
    private void add(Role role, BlockPos other, Mark symbol, Component name, Spot corner) {
        // A value that comes back to its own drawing leads nowhere, and two wires from one place are one way.
        if (other.equals(pos) || links.stream().anyMatch(link -> link.role() == role && link.to().filter(other::equals).isPresent() && link.corner().equals(Optional.ofNullable(corner)))) {
            return;
        }
        Component way = other.getX() == pos.getX() && other.getZ() == pos.getZ() ? Component.translatable("screen.mathmod.ritual_scene.link.same_column")
                : Journey.way(other.getX() - pos.getX(), other.getZ() - pos.getZ(), Math.round(Math.sqrt(other.distSqr(pos))));
        LibraryEntry entry = RitualLibrary.at(player, other).orElse(null);
        links.add(new RitualLink(role, entry != null && RitualScenes.mayLook(player, other) ? Optional.of(other) : Optional.empty(),
                entry == null ? symbol : entry.symbol(), entry == null ? name : entry.name(), way, entry == null ? Mood.WAITS : entry.mood(), Gives.NOTHING, Optional.ofNullable(corner)));
    }
}
