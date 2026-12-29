package com.mathmod.library;

import com.mathmod.alloy.AlloyWords;
import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.RitualSheetBlockEntity;
import com.mathmod.block.RuneAnchorBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.cipher.WrittenCipher;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.Judgement;
import com.mathmod.drawing.Listing;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.NetworkReading;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.errand.BlockPlaces;
import com.mathmod.errand.ErrandReport;
import com.mathmod.errand.ErrandReport.Mood;
import com.mathmod.errand.ErrandReport.State;
import com.mathmod.errand.ItemPlace;
import com.mathmod.errand.NetworkWords;
import com.mathmod.figure.AnchorCircle;
import com.mathmod.figure.AnchorFigure;
import com.mathmod.great.ChamberWords;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatFigures;
import com.mathmod.great.GreatReading;
import com.mathmod.great.GreatWords;
import com.mathmod.great.RollWords;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.ritual.NetworkCenter;
import com.mathmod.ritual.NetworkCenters;
import com.mathmod.ritual.Ritual;
import com.mathmod.ritual.RitualAltar;
import com.mathmod.ritual.RitualGauges;
import com.mathmod.scene.Gauge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.TreeSet;

/** Lists the drawings around a player, with the tags that each of them has by itself. Only what is loaded counts, and nothing is kept. */
public final class RitualLibrary {
    /** How far a player can look, in blocks. */
    public static final int REACH = 64;
    /** The most drawings in one list, the nearest ones. */
    public static final int MOST = 256;
    private static final String KEY = "screen.mathmod.library.state.";

    private RitualLibrary() {
    }

    /** True for a place that a player could find in the list. */
    public static boolean lists(ServerPlayer player, BlockPos pos) {
        return near(player, pos) && player.serverLevel().isLoaded(pos) && written(player.serverLevel().getBlockEntity(pos));
    }

    /** The nearest first. */
    public static List<LibraryEntry> of(ServerPlayer player) {
        return around(player).stream().map(drawing -> entry(player.serverLevel(), drawing, player)).toList();
    }

    public static Optional<BlockPos> nearest(ServerPlayer player) {
        return around(player).stream().findFirst().map(BlockEntity::getBlockPos);
    }

    /** What stands at a place that is loaded, whoever knows it. */
    public static Optional<LibraryEntry> at(ServerLevel level, BlockPos pos) {
        return at(level, pos, null);
    }

    /** The same, as one player knows it. */
    public static Optional<LibraryEntry> at(ServerPlayer player, BlockPos pos) {
        return at(player.serverLevel(), pos, player);
    }

    private static Optional<LibraryEntry> at(ServerLevel level, BlockPos pos, @Nullable ServerPlayer viewer) {
        return level.isLoaded(pos) ? Optional.ofNullable(level.getBlockEntity(pos)).filter(RitualLibrary::written).map(drawing -> entry(level, drawing, viewer)) : Optional.empty();
    }

    private static List<BlockEntity> around(ServerPlayer player) {
        List<BlockEntity> found = new ArrayList<>();
        BlockPos middle = player.blockPosition();
        for (int x = SectionPos.blockToSectionCoord(middle.getX() - REACH); x <= SectionPos.blockToSectionCoord(middle.getX() + REACH); x++) {
            for (int z = SectionPos.blockToSectionCoord(middle.getZ() - REACH); z <= SectionPos.blockToSectionCoord(middle.getZ() + REACH); z++) {
                LevelChunk chunk = player.serverLevel().getChunkSource().getChunkNow(x, z);
                if (chunk != null) {
                    chunk.getBlockEntities().values().stream().filter(entity -> near(player, entity.getBlockPos()) && written(entity)).forEach(found::add);
                }
            }
        }
        return found.stream().sorted(Comparator.comparingDouble((BlockEntity entity) -> entity.getBlockPos().distSqr(middle)).thenComparing(BlockEntity::getBlockPos))
                .limit(MOST).toList();
    }

    private static boolean near(ServerPlayer player, BlockPos pos) {
        return pos.distSqr(player.blockPosition()) <= REACH * REACH;
    }

    static boolean written(BlockEntity entity) {
        return switch (entity) {
            case RuneAnchorBlockEntity anchor -> anchor.hasProgram() || anchor.hasCipher() || anchor.drawing().hasChalk() || anchor.great().isPresent();
            case RitualSheetBlockEntity sheet -> sheet.errand().isPresent();
            case null, default -> false;
        };
    }

    private static LibraryEntry entry(ServerLevel level, BlockEntity drawing, @Nullable ServerPlayer viewer) {
        LibraryEntry entry = read(level, drawing, viewer);
        // What is hidden from this player does not say why it stands still either.
        return !(drawing instanceof RuneAnchorBlockEntity anchor) || viewer != null && anchor.hides(viewer) ? entry
                : anchor.turnedOff(level).map(ritual -> entry.stopped(ritual.line())).orElse(entry);
    }

    private static LibraryEntry read(ServerLevel level, BlockEntity drawing, @Nullable ServerPlayer viewer) {
        if (drawing instanceof RitualSheetBlockEntity sheet) {
            return errands(level, sheet.getBlockPos(), true, List.of(sheet.errand().orElseThrow()), List.of(sheet.places()));
        }
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) drawing;
        BlockPos pos = anchor.getBlockPos();
        if (viewer != null && anchor.hides(viewer)) {
            return new LibraryEntry(pos, false, symbol(Sign.GAP), Component.translatable("cipher.mathmod.title"), List.of(), Does.DRAWING, List.of(Target.NOTHING),
                    Mood.WAITS, anchor.cipherLine(viewer), List.of());
        }
        NetworkReading network = anchor.network();
        if (anchor.hasProgram()) {
            Component name = anchor.programPreset().<Component>map(preset -> Component.translatable(preset.displayNameKey()))
                    .orElse(Component.translatable("block.mathmod.rune_anchor.preset.unknown"));
            return new LibraryEntry(pos, false, symbol(Sign.SIGNAL), name, List.of(), Does.THEOREM, List.of(Target.NOTHING),
                    anchor.signalPower() > 0 ? Mood.WORKS : Mood.WAITS, state(anchor.signalPower() > 0 ? "signal" : "touch"), List.of());
        }
        if (anchor.great().isPresent()) {
            return great(level, anchor, anchor.great().get());
        }
        if (anchor.isRoll()) {
            return new LibraryEntry(pos, false, symbol(Sign.ROLL), Component.translatable(RollWords.TITLE),
                    anchor.roll().signatures().stream().<Component>map(signature -> Component.literal(signature.name())).toList(),
                    Does.ROLL, List.of(Target.PLAYERS), anchor.roll().isEmpty() ? Mood.WAITS : Mood.WORKS, RollWords.count(anchor.roll()), List.of());
        }
        if (anchor.isChamber()) {
            return new LibraryEntry(pos, false, symbol(Sign.CHAMBER), Component.translatable(ChamberWords.TITLE), anchor.chamber().describe(level, anchor),
                    Does.CHAMBER, List.of(Target.NETWORK), anchor.chamber().mood(level, anchor), anchor.chamber().line(level, anchor), List.of());
        }
        if (anchor.alloy().isPresent()) {
            return new LibraryEntry(pos, false, symbol(Sign.JOIN), Component.translatable(AlloyWords.TITLE), AlloyWords.describe(anchor.alloy().get()),
                    Does.MIX, List.of(Target.NOTHING), Mood.WAITS, state("touch"), List.of());
        }
        if (network.trouble() != null) {
            return unread(anchor, Mood.STOPPED, NetworkWords.refusal(network.trouble()));
        }
        if (NetworkCenter.says(network)) {
            Mood mood = !anchor.center().lit() ? Mood.WAITS : worst(level, anchor);
            return new LibraryEntry(pos, false, symbol(Sign.NETWORK), Component.translatable(Ritual.NETWORK.titleKey()), NetworkWords.describe(level, pos, network),
                    Does.STORE, List.of(Target.NETWORK), mood, lit(anchor.center().lit(), mood), List.of());
        }
        if (network.judgement().isPresent()) {
            return judgement(level, pos, network.judgement().get());
        }
        if (network.list().isPresent()) {
            return list(level, pos, network.list().get());
        }
        if (anchor.isGroundWork()) {
            Errand work = network.harvest().or(network::turning).orElseThrow();
            Mood mood = anchor.ground().mood();
            Mark blocks = work.harvests() ? work.what() : work.from().orElseThrow();
            return new LibraryEntry(pos, false, new Mark(Spot.CENTER, Sign.BLOCK, 0, blocks.matter()), NetworkWords.brief(work), NetworkWords.byHand(network), work.harvests() ? Does.CARRY : Does.MAKE,
                    List.of(Target.BLOCKS), mood, anchor.ground().line().orElseGet(() -> state("touch")), List.of());
        }
        if (network.found()) {
            return errands(level, pos, false, network.errands(), network.errands().stream()
                    .map(errand -> BlockPlaces.of(level, pos, errand, ItemPlace.around(pos), network.until())).toList());
        }
        return circle(level, anchor);
    }

    private static LibraryEntry great(ServerLevel level, RuneAnchorBlockEntity anchor, GreatFigure figure) {
        BlockPos pos = anchor.getBlockPos();
        GreatReading reading = GreatFigures.read(level, pos, figure);
        boolean wrong = reading.corners().stream().anyMatch(corner -> corner.question() != null && !corner.right());
        return new LibraryEntry(pos, false, symbol(Sign.PLACE), Component.translatable(GreatWords.titleKey(reading)),
                List.of(Component.translatable("great.mathmod.figure", AnchorDrawing.name(figure.shape()), ProgramMessageComponents.number(Math.round(figure.radius() * 100.0D) / 100.0D))),
                Does.GREAT, List.of(Target.NOTHING), wrong ? Mood.STOPPED : anchor.isSpread() ? Mood.WAITS : anchor.isMelter() ? anchor.melter().mood() : anchor.isDescent() ? anchor.descent().mood() : anchor.isDrill() ? anchor.drill().mood() : anchor.center().lit() ? Mood.WORKS : anchor.ward().mood(level),
                (anchor.isMelter() ? anchor.melter().line() : anchor.isDescent() ? anchor.descent().line() : anchor.drill().line()).or(() -> anchor.center().nexusLine()).or(() -> anchor.ward().line(level)).orElseGet(() -> ProgramMessageComponents.executionResult(GreatWords.touch(reading, figure, GreatWords.Upright.of(anchor)))), List.of());
    }

    // ---- about creatures

    private static LibraryEntry circle(ServerLevel level, RuneAnchorBlockEntity anchor) {
        CircleReading circle = anchor.circle();
        if (circle.trouble() != null) {
            return unread(anchor, Mood.STOPPED, ProgramMessageComponents.executionResult(AnchorCircle.refusal(circle.trouble())));
        }
        Optional<Ritual> ritual = anchor.altar(level).map(RitualAltar::ritual);
        boolean lit = anchor.getBlockState().getValue(RuneAnchorBlock.LIT) || anchor.ritual().lit();
        Mood mood = lit ? worst(level, anchor) : Mood.WAITS;
        Component state = ritual.isPresent() || lit ? lit(lit, mood) : state("touch");
        if (circle.found()) {
            List<Component> words = AnchorCircle.phrases(circle);
            Phrase first = circle.phrases().getFirst();
            List<Target> targets = circle.phrases().stream().flatMap(phrase -> Target.of(phrase).stream()).distinct().toList();
            Mark symbol = first.kind() == Phrase.Kind.KEEP && first.state() != null ? first.givenMark() : first.who() == null ? symbol(anchor) : symbol(first.who());
            return new LibraryEntry(anchor.getBlockPos(), false, symbol,
                    ritual.<Component>map(altar -> Component.translatable(altar.titleKey()))
                            .or(() -> anchor.written().flatMap(WrittenCipher::cipher).map(cipher -> Component.literal(cipher.name()))).orElse(words.getFirst()), words,
                    Does.of(first), targets.isEmpty() ? List.of(Target.NOTHING) : targets, mood, state, List.of());
        }
        if (circle.slice().isPresent() && ritual.isPresent()) {
            return new LibraryEntry(anchor.getBlockPos(), false, symbol(Sign.FULL), Component.translatable(ritual.get().titleKey()), List.of(),
                    Does.SOLID, List.of(Target.BLOCKS), mood, state, List.of());
        }
        if (anchor.hasCipher()) {
            return unread(anchor, Mood.STOPPED, anchor.missingPixel().<Component>map(pixel -> Component.translatable("cipher.mathmod.broken", AnchorFigure.place(pixel))).orElse(Component.translatable("cipher.mathmod.later")));
        }
        return unread(anchor, Mood.WAITS, AnchorDrawing.describe(anchor.said()));
    }

    /** Chalk that no ritual reads. */
    private static LibraryEntry unread(RuneAnchorBlockEntity anchor, Mood mood, Component why) {
        return new LibraryEntry(anchor.getBlockPos(), false, symbol(anchor), Component.translatable("screen.mathmod.ritual_scene.drawing"), List.of(),
                Does.DRAWING, List.of(Target.NOTHING), mood, why, List.of());
    }

    private static Mark symbol(RuneAnchorBlockEntity anchor) {
        return anchor.drawing().marks().stream().filter(mark -> mark.sign() != Sign.AMOUNT).findFirst()
                .map(mark -> new Mark(Spot.CENTER, mark.sign(), 0, mark.matter())).orElse(symbol(Sign.PLACE));
    }

    private static Mark symbol(Sign sign) {
        return new Mark(Spot.CENTER, sign, 0);
    }

    private static Mood worst(ServerLevel level, RuneAnchorBlockEntity anchor) {
        return RitualGauges.of(level, anchor, false).stream().map(Gauge::mood).max(Comparator.naturalOrder()).orElse(Mood.WORKS);
    }

    private static Component lit(boolean lit, Mood mood) {
        return state(!lit ? "unlit" : "lit_" + Gauge.id(mood));
    }

    private static Component state(String name) {
        return Component.translatable(KEY + name);
    }

    // ---- about matter

    private static LibraryEntry judgement(ServerLevel level, BlockPos pos, Judgement judgement) {
        ErrandReport report = NetworkCenters.of(level, pos).map(center -> center.report(pos, 0)).orElse(ErrandReport.of(State.ASLEEP));
        return new LibraryEntry(pos, false, symbol(Sign.NOTE), NetworkWords.briefJudgement(judgement), List.of(NetworkWords.judgement(judgement)),
                Does.JUDGE, List.of(Target.NETWORK), report.state().mood(), report.line(), List.of());
    }

    private static LibraryEntry list(ServerLevel level, BlockPos pos, Listing list) {
        ErrandReport report = NetworkCenters.of(level, pos).map(center -> center.report(pos, 0)).orElse(ErrandReport.of(State.ASLEEP));
        Target target = switch (list.source().sign()) {
            case ROLL -> Target.PLAYERS;
            case CREATURES -> Target.CREATURES;
            case FOES -> Target.FOES;
            default -> Target.NETWORK;
        };
        return new LibraryEntry(pos, false, new Mark(Spot.CENTER, list.source().sign(), 0, list.source().matter()), NetworkWords.briefList(list), List.of(NetworkWords.list(list)),
                Does.LIST, List.of(target), report.state().mood(), report.line(), List.of());
    }

    /** @param places those of each errand */
    private static LibraryEntry errands(ServerLevel level, BlockPos pos, boolean sheet, List<Errand> errands, List<List<ItemPlace>> places) {
        Component name = null;
        List<Component> words = new ArrayList<>();
        ErrandReport worst = null;
        TreeSet<Target> targets = new TreeSet<>();
        List<Block> blocks = new ArrayList<>();
        for (int i = 0; i < errands.size(); i++) {
            Errand errand = errands.get(i);
            name = name == null ? NetworkWords.brief(errand) : name.copy().append(", ").append(NetworkWords.brief(errand));
            words.add(NetworkWords.errand(errand));
            if (errand.stores()) {
                targets.add(Target.NETWORK);
                continue;
            }
            ErrandReport report = NetworkWords.report(level, pos, i, errand);
            worst = worst == null || report.state().mood().compareTo(worst.state().mood()) > 0 ? report : worst;
            // Around a drawing there is always a floor, which only counts when the errand changes or watches blocks.
            boolean any = errand.block().isPresent() || errand.writes() || errand.kind() == Errand.Kind.COUNT && errand.measure() == Sign.WORKING;
            if (errand.ofLiving() || errand.readsPlace() || errand.gathers()) {
                // It is about no block, whatever stands beside it.
                continue;
            }
            for (ItemPlace place : places.get(i)) {
                if (level.isLoaded(place.pos()) && !level.isEmptyBlock(place.pos()) && (any || place.holds(level))) {
                    targets.add(Target.of(level, place));
                    blocks.add(level.getBlockState(place.pos()).getBlock());
                }
            }
        }
        Errand first = errands.getFirst();
        return new LibraryEntry(pos, sheet, first.stores() ? symbol(Sign.NETWORK) : new Mark(Spot.CENTER, first.what().sign(), 0, first.what().matter()), name, words, Does.of(first),
                targets.isEmpty() ? List.of(Target.NOTHING) : List.copyOf(targets), worst == null ? Mood.WORKS : worst.state().mood(),
                worst == null ? state("store") : worst.line(), blocks.stream().distinct().limit(LibraryEntry.MOST_BLOCKS).toList());
    }
}
