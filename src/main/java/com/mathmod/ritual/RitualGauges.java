package com.mathmod.ritual;

import com.mathmod.block.RemainderSettings;
import com.mathmod.block.RitualSheetBlockEntity;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.Errand.Question;
import com.mathmod.drawing.Formula;
import com.mathmod.drawing.Judgement;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.NetworkReading;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.errand.ErrandReport;
import com.mathmod.errand.ErrandReport.Mood;
import com.mathmod.errand.ErrandReport.State;
import com.mathmod.errand.ItemStock;
import com.mathmod.errand.LogicPost;
import com.mathmod.errand.PostId;
import com.mathmod.great.GreatFigures;
import com.mathmod.great.GreatReading;
import com.mathmod.scene.Gauge;
import com.mathmod.scene.Gauge.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Says on each corner of a drawing how its ritual goes. A ritual that rests says nothing. */
public final class RitualGauges {
    private static final int TICKS = 20;
    /** Symbols about something that nobody can count. */
    private static final List<Sign> UNCOUNTED = List.of(Sign.ANYTHING, Sign.SIGNAL, Sign.WORKING, Sign.CREATURES, Sign.FOES, Sign.ROLL, Sign.LIGHT, Sign.NIGHT, Sign.RAIN, Sign.ORDER, Sign.HEAT);

    private RitualGauges() {
    }

    /**
     * What a drawing on the floor says.
     *
     * @param closely true for a player who looks at the screen. That also counts what the network has, which takes long
     */
    public static List<Gauge> of(ServerLevel level, RuneAnchorBlockEntity anchor, boolean closely) {
        List<Gauge> gauges = read(level, anchor, closely);
        return gauges.isEmpty() || anchor.turnedOff(level).isEmpty() ? gauges : gauges.stream().map(Gauge::stopped).toList();
    }

    private static List<Gauge> read(ServerLevel level, RuneAnchorBlockEntity anchor, boolean closely) {
        if (anchor.hasProgram()) {
            return List.of();
        }
        if (anchor.great().isPresent()) {
            // Its corners belong to other drawings, so nothing of it lies on the floor.
            if (!closely) {
                return List.of();
            }
            if (anchor.isSpread()) {
                // It acts at once, so nothing of it goes on.
                return List.of();
            }
            GreatReading reading = GreatFigures.read(level, anchor.getBlockPos(), anchor.great().get());
            return anchor.isMelter() ? anchor.melter().gauges(anchor.great().get(), reading) : anchor.isDescent() ? anchor.descent().gauges(anchor.great().get(), reading) : anchor.isDrill() ? anchor.drill().gauges(anchor.great().get(), reading) : anchor.isNexus(level) ? anchor.center().nexusGauges(level, anchor.great().get(), reading) : anchor.ward().gauges(level, anchor.great().get(), reading);
        }
        if (anchor.isChamber()) {
            return anchor.chamber().gauge(level, anchor, Spot.CENTER).stream().toList();
        }
        List<Gauge> gauges = new ArrayList<>();
        if (anchor.network().found()) {
            Formula formula = Formula.of(anchor.said());
            if (anchor.isGroundWork()) {
                gauges.addAll(anchor.ground().gauges(anchor));
            } else if (NetworkCenter.says(anchor.network())) {
                center(level, anchor, formula, closely, gauges);
            } else {
                network(level, anchor.getBlockPos(), anchor.network(), formula, closely, gauges);
            }
        } else if (anchor.circle().found() || anchor.circle().slice().isPresent()) {
            circle(level, anchor, gauges);
        }
        return gauges.stream().limit(Gauge.MOST).toList();
    }

    public static List<Gauge> of(ServerLevel level, RitualSheetBlockEntity sheet) {
        List<Gauge> gauges = new ArrayList<>();
        sheet.errand().filter(errand -> !errand.stores()).ifPresent(errand ->
                errand(level, sheet.getBlockPos(), 0, errand, Formula.of(sheet.drawing()), true, gauges));
        return List.copyOf(gauges);
    }

    // ---- about creatures

    private static void circle(ServerLevel level, RuneAnchorBlockEntity anchor, List<Gauge> gauges) {
        BlockPos pos = anchor.getBlockPos();
        if (anchor.circle().slice().isPresent()) {
            anchor.lathe().built().ifPresent(part -> gauges.add(Gauge.of(Spot.CENTER, anchor.lathe().shines() ? Mood.WORKS : Mood.WAITS,
                    Kind.BUILT, part, 100, part + "%")));
            return;
        }
        Formula formula = Formula.of(anchor.said());
        Optional<KeptCircle> kept = KeptCircle.of(anchor.now(level).orElse(anchor.circle()));
        if (kept.isPresent()) {
            if (anchor.ritual().lit()) {
                kept(anchor.ritual(), kept.get(), formula, gauges);
            }
            return;
        }
        if (SunLine.of(anchor.circle()).isPresent()) {
            SunLine line = SunLine.of(anchor.circle()).orElseThrow();
            if (anchor.altar(level).isPresent()) {
                long measured = anchor.gnomon().measured(line).size();
                spot(formula, 0, "how_far").ifPresent(spot -> gauges.add(Gauge.of(spot, anchor.gnomon().shines() ? Mood.WORKS : Mood.WAITS,
                        Kind.HOURS, measured, line.hours().size(), measured + "/" + line.hours().size())));
            }
        } else if (SightLine.of(anchor.circle()).isPresent()) {
            if (anchor.corner().marked(level, pos)) {
                int corners = anchor.corner().neighbors(level, pos).size();
                spot(formula, 0, "how_far").ifPresent(spot -> gauges.add(Gauge.of(spot, corners > 0 ? Mood.WORKS : Mood.WAITS, Kind.CORNERS, corners)));
            }
        } else if (anchor.choir().shines()) {
            String gain = "x" + String.format(Locale.ROOT, "%.1f", anchor.choir().gain()).replace(".0", "");
            for (int i = 0; i < formula.clauses().size(); i++) {
                spot(formula, i, "how_much").ifPresent(spot -> gauges.add(new Gauge(spot, Mood.WORKS, Kind.GAIN, Gauge.WHOLE, gain)));
            }
        }
    }

    private static void kept(CorrespondenceRitual altar, KeptCircle circle, Formula formula, List<Gauge> gauges) {
        Mood mood = altar.shines() ? Mood.WORKS : Mood.STOPPED;
        List<Phrase> phrases = circle.reading().phrases();
        for (int i = 0; i < phrases.size(); i++) {
            int served = altar.served(i);
            Mood now = mood == Mood.WORKS && served == 0 ? Mood.WAITS : mood;
            spot(formula, i, "who").ifPresent(spot -> gauges.add(Gauge.of(spot, now, Kind.SERVED, served)));
            spot(formula, i, "state").ifPresent(spot -> gauges.add(Gauge.state(spot, now)));
            // One payment is for all of the circle.
            spot(formula, i, "how_long").ifPresent(spot -> gauges.add(altar.free() ? Gauge.state(spot, now)
                    : Gauge.of(spot, now, Kind.PAID, altar.paid(), circle.period(), Gauge.time(altar.paid() / TICKS))));
        }
    }

    // ---- about matter

    private static void center(ServerLevel level, RuneAnchorBlockEntity anchor, Formula formula, boolean closely, List<Gauge> gauges) {
        NetworkCenter center = anchor.center();
        if (!center.lit()) {
            return;
        }
        List<Errand> errands = anchor.network().errands();
        for (int i = 0; i < errands.size(); i++) {
            if (!errands.get(i).stores()) {
                continue;
            }
            if (closely) {
                ItemStock stock = ItemStock.of(center.store().open(level));
                spot(formula, i, "what").ifPresent(spot -> gauges.add(Gauge.of(spot, stock.slots() == 0 ? Mood.STOPPED : stock.used() == stock.slots() ? Mood.WAITS : Mood.WORKS,
                        Kind.STORE, stock.used(), stock.slots(), stock.used() + "/" + stock.slots())));
            } else {
                spot(formula, i, "what").ifPresent(spot -> gauges.add(Gauge.state(spot, center.store().places().isEmpty() ? Mood.STOPPED : Mood.WORKS)));
            }
            Mood paid = center.free() || center.credit() > 0 ? Mood.WORKS : Mood.WAITS;
            spot(formula, i, "where").ifPresent(spot -> gauges.add(center.free() ? Gauge.state(spot, paid)
                    : Gauge.of(spot, paid, Kind.CREDIT, center.credit(), RemainderSettings.current().itemsPerUnit(), Gauge.number(center.credit()))));
        }
    }

    private static void network(ServerLevel level, BlockPos pos, NetworkReading reading, Formula formula, boolean closely, List<Gauge> gauges) {
        reading.judgement().ifPresent(judgement -> judgement(level, pos, judgement, gauges));
        reading.list().ifPresent(list -> list(level, pos, formula, gauges));
        for (int i = 0; i < reading.errands().size(); i++) {
            errand(level, pos, i, reading.errands().get(i), formula, closely, gauges);
        }
    }

    private static void judgement(ServerLevel level, BlockPos pos, Judgement judgement, List<Gauge> gauges) {
        Optional<NetworkCenter> center = NetworkCenters.of(level, pos);
        ErrandReport report = center.map(found -> found.report(pos, 0)).orElse(ErrandReport.of(State.ASLEEP));
        for (Judgement.Outcome outcome : judgement.outcomes()) {
            gauges.add(center.isPresent() && report.state().mood() == Mood.WORKS ? value(outcome.spot(), center.get().values().at(pos, outcome.result()))
                    : Gauge.state(outcome.spot(), report.state().mood()));
        }
    }

    /** On what is listed and on each stage, how many beads the line has after it. */
    private static void list(ServerLevel level, BlockPos pos, Formula formula, List<Gauge> gauges) {
        Optional<NetworkCenter> center = NetworkCenters.of(level, pos);
        ErrandReport report = center.map(found -> found.report(pos, 0)).orElse(ErrandReport.of(State.ASLEEP));
        LogicPost.Thought thought = center.map(found -> found.values().thought(new PostId(pos, 0))).orElse(null);
        Mood mood = report.state().mood();
        boolean nothing = report.state() == State.NOTHING;
        for (int i = 0; i < formula.clauses().size(); i++) {
            if (formula.clauses().get(i).pieces().isEmpty()) {
                continue;
            }
            Spot spot = formula.clauses().get(i).pieces().getFirst().spot();
            gauges.add(thought == null || mood != Mood.WORKS && !nothing || i >= thought.beads().size() ? Gauge.state(spot, mood)
                    : Gauge.of(spot, thought.beads().get(i).isEmpty() ? Mood.WAITS : mood, Kind.BEADS, thought.beads().get(i).size()));
        }
        gauges.add(mood == Mood.WORKS ? value(Spot.CENTER, report.number()) : nothing ? new Gauge(Spot.CENTER, mood, Kind.VALUE, 0, NOTHING) : Gauge.state(Spot.CENTER, mood));
    }

    /** In the place of a number. */
    private static final String NOTHING = "\u2013";

    private static Gauge value(Spot spot, int value) {
        return Gauge.of(spot, Mood.WORKS, Kind.VALUE, value, Mark.MOST_DOTS, value + "/" + Mark.MOST_DOTS);
    }

    private static void errand(ServerLevel level, BlockPos pos, int index, Errand errand, Formula formula, boolean closely, List<Gauge> gauges) {
        Optional<NetworkCenter> center = NetworkCenters.of(level, pos);
        ErrandReport report = center.map(found -> found.report(pos, index)).orElse(ErrandReport.of(State.ASLEEP));
        Mood mood = report.state().mood();
        Optional<Spot> what = corner(formula, index, errand.kind().questions().getFirst());
        // Heat is made out of the energy of the network, so that is what there is of it.
        Mark matter = errand.heats() ? new Mark(Spot.CENTER, Sign.SPARK, 0) : errand.what();
        if (closely && center.isPresent() && !UNCOUNTED.contains(matter.sign())) {
            long count = center.get().store().count(level, matter, () -> ItemStock.of(center.get().store().open(level)));
            what.ifPresent(spot -> gauges.add(Gauge.of(spot, mood, Kind.IN_NETWORK, count)));
        } else {
            what.ifPresent(spot -> gauges.add(Gauge.state(spot, mood)));
        }
        if (errand.kind() == Errand.Kind.COUNT) {
            if (report.state() == State.VALUE) {
                gauges.add(value(Spot.CENTER, report.number()));
            }
            return;
        }
        Kind kind = switch (report.state()) {
            case CARRIED, MADE, PARTED, POWERED -> Kind.MOVED;
            case ENOUGH -> Kind.THERE;
            default -> null;
        };
        // A line has no corner that says how many, so the number stands where the line goes.
        List<Question> asked = errand.kind().questions();
        Question number = asked.contains(Question.HOW_MANY) ? Question.HOW_MANY : asked.contains(Question.AT_ONCE) ? Question.AT_ONCE : Question.WHERE_TO;
        if (kind != null) {
            corner(formula, index, number).ifPresent(spot -> gauges.add(new Gauge(spot, mood, kind, Gauge.WHOLE,
                    (kind == Kind.MOVED ? "+" : "") + Gauge.number(report.number()))));
        }
        if (mood == Mood.STOPPED && report.state() != State.ASLEEP && report.state() != State.OFF && number != Question.WHERE_TO) {
            corner(formula, index, asked.contains(Question.WHERE_TO) ? Question.WHERE_TO : Question.WHERE).ifPresent(spot -> gauges.add(Gauge.state(spot, mood)));
        }
    }

    private static Optional<Spot> corner(Formula formula, int clause, Enum<?> question) {
        return spot(formula, clause, Gauge.id(question));
    }

    private static Optional<Spot> spot(Formula formula, int clause, String question) {
        return clause >= formula.clauses().size() ? Optional.empty() : formula.clauses().get(clause).pieces().stream()
                .filter(piece -> piece.question().equals(question)).map(Formula.Piece::spot).findFirst();
    }
}
