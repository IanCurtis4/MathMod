package com.mathmod.errand;

import com.mathmod.cipher.CipherText;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.Errand.Answer;
import com.mathmod.drawing.Errand.Kind;
import com.mathmod.drawing.Errand.Question;
import com.mathmod.drawing.Errand.Result;
import com.mathmod.drawing.Errand.Unit;
import com.mathmod.drawing.Judgement;
import com.mathmod.drawing.Judgement.Source;
import com.mathmod.drawing.Listing;
import com.mathmod.drawing.Listing.Function;
import com.mathmod.drawing.Listing.Stage;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.NetworkReading;
import com.mathmod.drawing.NetworkReading.Trouble;
import com.mathmod.drawing.Seal;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.figure.AnchorCircle;
import com.mathmod.figure.AnchorFigure;
import com.mathmod.errand.ErrandReport.State;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.ritual.NetworkCenters;
import com.mathmod.scene.PieceLinks;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.neoforged.neoforge.common.Tags;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** Says in words what a drawing about matter does, or why it cannot be read. */
public final class NetworkWords {
    private static final String KEY = "errand.mathmod.";

    /** Values of beads in one line of words. */
    private static final int MOST_SHOWN = 8;

    private NetworkWords() {
    }

    /** Each errand and how it goes, or the reason why the drawing says nothing. */
    public static List<Component> describe(ServerLevel level, BlockPos anchor, NetworkReading reading) {
        if (reading.trouble() != null) {
            return List.of(refusal(reading.trouble()));
        }
        if (reading.harvest().or(reading::turning).isPresent()) {
            // How it goes only its Anchor knows.
            return byHand(reading);
        }
        List<Component> lines = new ArrayList<>();
        for (int i = 0; i < reading.errands().size(); i++) {
            Errand errand = reading.errands().get(i);
            lines.add(PieceLinks.figure(i, errand(errand)));
            if (!errand.stores()) {
                lines.add(report(level, anchor, i, errand).line());
            }
        }
        if (!reading.luck().sure()) {
            lines.addAll(AnchorCircle.luck(reading.luck(), reading.errands().size()));
            lines.add(words("luck_beat"));
        }
        if (reading.sight() > 0) {
            lines.add(words("sight"));
        }
        reading.judgement().ifPresent(judgement -> {
            lines.add(PieceLinks.figure(0, judgement(judgement)));
            LogicPost.Thought thought = NetworkCenters.of(level, anchor).map(center -> center.values().thought(new PostId(anchor, 0))).orElse(null);
            ErrandReport report = NetworkCenters.of(level, anchor).map(center -> center.report(anchor, 0)).orElse(ErrandReport.of(State.ASLEEP));
            if (thought == null || report.state() != State.VALUE) {
                lines.add(report.line());
                return;
            }
            for (int i = 0; i < thought.conditions().size(); i++) {
                lines.add(condition(level, anchor, judgement.conditions().get(i), i, thought.conditions().get(i)));
            }
            thought.results().forEach((result, value) -> lines.add(words("worth", becomes(result), value)));
        });
        reading.list().ifPresent(list -> {
            LogicPost.Thought thought = NetworkCenters.of(level, anchor).map(center -> center.values().thought(new PostId(anchor, 0))).orElse(null);
            ErrandReport report = NetworkCenters.of(level, anchor).map(center -> center.report(anchor, 0)).orElse(ErrandReport.of(State.ASLEEP));
            boolean known = thought != null && (report.state() == State.VALUE || report.state() == State.NOTHING) && thought.beads().size() == list.stages().size() + 1;
            lines.add(PieceLinks.figure(0, words("list.of." + (list.ofItems() ? "items" : "living"), PieceLinks.piece("list_of", listed(list)))));
            if (known) {
                boolean nobody = list.source().sign() == Sign.ROLL && thought.beads().getFirst().isEmpty();
                lines.add(nobody ? words("list.nobody") : beads(thought.beads().getFirst()));
            }
            for (int i = 0; i < list.stages().size(); i++) {
                lines.add(PieceLinks.figure(i + 1, stage(list.stages().get(i))));
                if (known && !(list.stages().get(i) instanceof Stage.RollUp) && !(list.stages().get(i) instanceof Stage.Act)) {
                    lines.add(beads(thought.beads().get(i + 1)));
                }
            }
            if (list.otherwise().isPresent()) {
                lines.add(PieceLinks.figure(list.stages().size() + 1, otherwise(list.otherwise().getAsInt())));
            }
            lines.add(PieceLinks.figure(0, words(list.act().isPresent() ? "list.act.becomes" : "count.becomes", PieceLinks.piece(PieceLinks.MIDDLE, becomes(list.result())))));
            lines.add(report.line());
        });
        return lines;
    }

    /** What a drawing takes out of the ground, and what it leaves there. Or which blocks it turns into which. */
    public static List<Component> byHand(NetworkReading reading) {
        List<Component> lines = new ArrayList<>();
        for (int i = 0; i < reading.errands().size(); i++) {
            Errand errand = reading.errands().get(i);
            lines.add(PieceLinks.figure(i, errand.byHand() ? errand(errand)
                    : words("take.filling", tied(errand, Question.WHAT, matter(errand.what())), tied(errand, Question.WHERE_TO, matter(errand.block().orElseThrow())))));
        }
        return lines;
    }

    /** How many blocks in one second. */
    public static int pace(Errand byHand) {
        int most = (byHand.turns() ? Ranges.TURN_PACE : Ranges.HAUL_PACE).count();
        Question question = byHand.turns() ? Question.AT_ONCE : Question.HOW_MANY;
        return byHand.kind() == Kind.CARRY || byHand.turns() && byHand.answer(question) instanceof Answer.Usual ? most
                : Math.ceilDiv(byHand.amount(question).dots() * most, Mark.MOST_DOTS);
    }

    /** The values on the line now, the first ones of a long list. */
    private static Component beads(List<Integer> beads) {
        if (beads.isEmpty()) {
            return words("list.empty");
        }
        String shown = beads.stream().limit(MOST_SHOWN).map(String::valueOf).collect(Collectors.joining(" ")) + (beads.size() > MOST_SHOWN ? " ..." : "");
        return beads.size() >= Listing.MOST_BEADS ? words("list.full", Listing.MOST_BEADS, shown) : words("list.beads", beads.size(), shown);
    }

    private static Component listed(Listing list) {
        return list.source().dots() == 0 ? matter(list.source()) : words("list.stacks", matter(list.source()), list.source().dots());
    }

    /** What happens to the beads on one place of the line. */
    private static MutableComponent stage(Stage stage) {
        return switch (stage) {
            case Stage.Sieve sieve -> sieve.keeps().sign() == Sign.AMOUNT ? words("list.sieve.least", PieceLinks.piece("keeps", number(sieve.keeps().dots())))
                    : words("list.sieve", PieceLinks.piece("keeps", matter(sieve.keeps())));
            case Stage.Each each -> words("list.each." + id(each.function()) + (each.function() == Function.MISSING && each.gapFirst() ? "_from" : ""),
                    PieceLinks.piece("held", number(each.held())));
            case Stage.Through through -> words("list.through", PieceLinks.piece("function", Component.literal(CipherText.name(through.copy()))));
            case Stage.Reads reads -> words("list.reads", PieceLinks.piece("property", PropertyWords.name(reads.property())));
            case Stage.Act act -> words("list.act", PieceLinks.piece("function", Component.literal(CipherText.name(act.copy()))));
            case Stage.RollUp up -> words("list.roll_up." + id(up.function()) + (up.function() == Function.MISSING && up.gapFirst() ? "_from" : ""),
                    PieceLinks.piece("start", number(up.start())));
            case Stage.First ignored -> words("list.first");
            case Stage.Rest ignored -> words("list.rest");
        };
    }

    /** What a list without beads says. */
    private static MutableComponent otherwise(int number) {
        return number == 0 ? words("list.maybe") : words("list.otherwise", PieceLinks.piece("otherwise", number(number)));
    }

    private static Component number(int number) {
        return Component.literal(Integer.toString(number));
    }

    /** All of a list in one sentence. */
    public static MutableComponent list(Listing list) {
        MutableComponent all = words("list.of." + (list.ofItems() ? "items" : "living"), listed(list));
        list.stages().forEach(stage -> all.append(" ").append(stage(stage)));
        list.otherwise().ifPresent(number -> all.append(" ").append(otherwise(number)));
        return all.append(" ").append(words(list.act().isPresent() ? "list.act.becomes" : "count.becomes", becomes(list.result())));
    }

    public static MutableComponent briefList(Listing list) {
        Component group = groupName(list.source());
        return words("brief.list", group == null ? matter(list.source()) : words("brief.group", group), becomes(list.result()));
    }

    /** What one circle of a judgement asks, and its value. */
    private static Component condition(ServerLevel level, BlockPos anchor, Judgement.Condition condition, int number, int value) {
        Component where = AnchorFigure.place(condition.circle().center());
        return switch (condition.source()) {
            case Source.Wire ignored -> NetworkCenters.of(level, anchor).filter(center -> center.values().wired(new PostId(anchor, 0), number)).isPresent()
                    ? words("circle.wire", where, value) : words("circle.loose", where);
            case Source.Named named -> words("circle.named", where, seal(named.seal()), value);
            case Source.Stored stored -> words("circle.stored", where, matter(stored.what()), quantity(stored.what(), LogicPost.goal(stored)), value);
        };
    }

    public static MutableComponent judgement(Judgement judgement) {
        return words("judgement", judgement.conditions().size(), becomes(judgement.outcomes().stream().map(Judgement.Outcome::result).distinct().toList()));
    }

    /** The same in a few words, for a list. */
    public static MutableComponent briefJudgement(Judgement judgement) {
        return words("brief.judgement", becomes(judgement.outcomes().stream().map(Judgement.Outcome::result).distinct().toList()));
    }

    private static Component becomes(List<Result> results) {
        MutableComponent all = Component.empty();
        for (int i = 0; i < results.size(); i++) {
            all.append(i == 0 ? "" : ", ").append(becomes(results.get(i)));
        }
        return all;
    }

    private static Component becomes(Result result) {
        return switch (result) {
            case Result.Signal ignored -> words("becomes.signal");
            case Result.Note ignored -> words("becomes.note");
            case Result.Call ignored -> words("becomes.call");
            case Result.Named named -> seal(named.seal());
        };
    }

    /** What a drawing with a call tells those who signed. Never who it is, and never how many. */
    public static Component called(LogicPost post) {
        if (post.list() != null) {
            return words("called.list");
        }
        if (post.judgement() != null) {
            return words("called.judgement");
        }
        Errand count = post.count();
        return count.ofLiving() || count.readsPlace() ? words("called." + count.what().sign().id()) : words("called.count", brief(count));
    }

    /** A name is told by its symbol and its star. */
    private static Component seal(Seal seal) {
        return words("seal", matter(new Mark(Spot.CENTER, seal.sign(), 0, seal.matter())), seal.star().corners());
    }

    public static ErrandReport report(ServerLevel level, BlockPos pos, int index, Errand errand) {
        return NetworkCenters.of(level, pos).map(center -> center.report(pos, index)).orElse(ErrandReport.of(State.ASLEEP));
    }

    public static MutableComponent errand(Errand errand) {
        MutableComponent all = said(errand);
        return errand.waits() ? all.append(" ").append(words("pace.called", middle(Ranges.CALL_TIMES.count()))) : all;
    }

    private static MutableComponent said(Errand errand) {
        if (errand.stores()) {
            return words("store");
        }
        Component what = tied(errand, errand.kind().questions().getFirst(), matter(errand.what()));
        String way = errand.place() == Sign.HERE ? "_here" : "_there";
        if (errand.harvests()) {
            Component pace = Component.literal(Integer.toString(pace(errand)));
            return words("take" + way, what, errand.kind() == Kind.MOVE ? tied(errand, Question.HOW_MANY, pace) : pace);
        }
        if (errand.turns()) {
            MutableComponent all = words("turn", tied(errand, Question.FROM, matter(errand.from().orElseThrow())), what,
                    tied(errand, Question.AT_ONCE, Component.literal(Integer.toString(pace(errand)))));
            errand.block().ifPresent(bench -> all.append(" ").append(words("turn.bench", tied(errand, Question.WHERE, matter(bench)))));
            return all;
        }
        if (errand.shines()) {
            return words("beam", tied(errand, Question.WHERE_TO, Component.literal(Integer.toString(ErrandPost.dots(errand.gaze()) * Ranges.BEAM_BLOCKS.count()))));
        }
        if (errand.heats()) {
            Component where = tied(errand, Question.WHERE, errand.block().map(NetworkWords::matter).orElse(words("heat.furnaces")));
            return ruled(errand, Question.HOW_MANY, errand.answer(Question.HOW_MANY) instanceof Answer.Usual ? words("heat", where)
                    : words("heat.reserve", where, ErrandPost.ruled(errand, Question.HOW_MANY) ? untiedAmount(errand, Question.HOW_MANY) : tied(errand, Question.HOW_MANY, Component.literal(Integer.toString(errand.amount(Question.HOW_MANY).dots())))));
        }
        if (errand.keepsOrder()) {
            boolean ruled = ErrandPost.ruled(errand, Question.HOW_MANY);
            Component dots = ruled ? untiedAmount(errand, Question.HOW_MANY) : tied(errand, Question.HOW_MANY, Component.literal(Integer.toString(ErrandPost.orderKept(errand, 0))));
            return ruled(errand, Question.HOW_MANY, ruled ? words("order.ruled", dots, Prices.ORDER_KEPT.count()) : words("order", dots, ErrandPost.orderPrice(ErrandPost.orderKept(errand, 0))));
        }
        MutableComponent all = errand.writes() ? written(errand) : switch (errand.kind()) {
            case CARRY -> words("carry" + way, what);
            case MOVE -> ruled(errand, Question.HOW_MANY, words(errand.gathers() ? "gather" : "move" + way, what, amount(errand, Question.HOW_MANY)));
            case STOCK -> ruled(errand, Question.HOW_MANY, words("stock", what, amount(errand, Question.HOW_MANY),
                    tied(errand, Question.HOW_OFTEN, Component.literal(Integer.toString(errand.period())))));
            case COUNT -> count(errand, what, way);
            case MAKE -> errand.burns() ? engine(errand, what) : make(errand, what);
            case PART -> words("part", what, tied(errand, Question.ORDER, Component.literal(Integer.toString(errand.order()))), Refiner.BATCH,
                    Refiner.BATCH + errand.order() * Ranges.DISC_MORE.count(), Prices.DISC_REMAINDER.count() * errand.order() * errand.order());
        };
        errand.block().ifPresent(block -> all.append(" ").append(words("at_blocks", tied(errand, errand.where(), matter(block)))));
        return switch (errand.pace()) {
            case Answer.Named named -> all.append(" ").append(words("pace.named", PieceLinks.piece(PieceLinks.MIDDLE, seal(named.seal()))));
            case Answer.Symbol ignored when errand.times() > 1 -> all.append(" ").append(words("pace.times", middle(errand.times()), Prices.HASTE_TIMES.count()));
            // A square already says how often it looks.
            case Answer.Symbol ignored when errand.kind() != Kind.STOCK && errand.period() > 1 -> all.append(" ").append(words("pace.period", middle(errand.period())));
            default -> all;
        };
    }

    /** What a figure about redstone or about the work of a block does. */
    private static MutableComponent written(Errand errand) {
        String key = errand.what().sign() == Sign.SIGNAL ? "signal" : "block";
        MutableComponent all = words(key, value(errand));
        return errand.kind() == Kind.MOVE ? ruled(errand, Question.HOW_MANY, all) : all;
    }

    private static Component middle(int number) {
        return PieceLinks.piece(PieceLinks.MIDDLE, Component.literal(Integer.toString(number)));
    }

    /** A smaller figure is told as a whole, because its corners are not those of the outer one. Only an outer count becomes something. */
    private static Component tied(Errand errand, Question question, Component part) {
        return errand.kind() == Kind.COUNT && errand.result() == null ? part : PieceLinks.piece(question, part);
    }

    private static Component value(Errand errand) {
        Component value = errand.kind() == Kind.MOVE && ErrandPost.ruled(errand, Question.HOW_MANY) ? words("amount.ruled", Judgement.YES)
                : Component.literal(Integer.toString(errand.kind() == Kind.CARRY ? Judgement.YES : errand.amount(Question.HOW_MANY).dots()));
        return errand.kind() == Kind.MOVE ? tied(errand, Question.HOW_MANY, value) : value;
    }

    private static MutableComponent engine(Errand errand, Component what) {
        Component most = errand.answer(Question.AT_ONCE) instanceof Answer.Usual ? quantity(errand.what(), Ranges.ENGINE_PACE.count()) : untiedAmount(errand, Question.AT_ONCE);
        MutableComponent all = words(errand.drops() ? "height" : "engine", what, tied(errand, Question.FROM, matter(errand.from().orElseThrow())), tied(errand, Question.AT_ONCE, most));
        if (!(errand.answer(Question.UNTIL) instanceof Answer.Usual)) {
            all.append(" ").append(words("engine.until", amount(errand, Question.UNTIL)));
        }
        return ruled(errand, Question.UNTIL, ruled(errand, Question.AT_ONCE, all));
    }

    private static MutableComponent make(Errand errand, Component what) {
        if (errand.condenses()) {
            return ruled(errand, Question.UNTIL, words("condense", what, amount(errand, Question.UNTIL)));
        }
        MutableComponent all = words("make", what, amount(errand, Question.AT_ONCE), amount(errand, Question.UNTIL));
        if (errand.answer(Question.FROM) instanceof Answer.Symbol symbol) {
            all.append(" ").append(words("make.from", tied(errand, Question.FROM, matter(symbol.mark()))));
        }
        return ruled(errand, Question.UNTIL, ruled(errand, Question.AT_ONCE, all));
    }

    private static MutableComponent count(Errand count, Component what, String way) {
        MutableComponent all = count.what().sign() == Sign.SIGNAL ? words("count.signal") : count.readsPlace() ? words("count." + count.what().sign().id(), what)
                : count.ofLiving() ? living(count, what, way) : switch (count.measure()) {
            case WORKING -> words("count.working");
            case FULL -> words("count.full" + way, what);
            case ENTROPY -> words("count.entropy" + way, what);
            default -> words("count.count" + way, what, tied(count, Question.UNTIL, count.amount(Question.UNTIL).unit() == Unit.EIGHTHS_OF_THE_ROOM
                    ? words("amount.room", count.amount(Question.UNTIL).dots()) : quantity(count.what(), ErrandPost.amount(count, Question.UNTIL, () -> 0))));
        };
        if (LogicPost.times(count) > 1) {
            all.append(" ").append(words("count.times", tied(count, Question.TIMES, Component.literal(Integer.toString(LogicPost.times(count))))));
        }
        return count.result() == null ? all : all.append(" ").append(words("count.becomes", PieceLinks.piece(PieceLinks.MIDDLE, becomes(count.result()))));
    }

    /** Who is there. It says how many at most, because without dots one is enough. */
    private static MutableComponent living(Errand count, Component what, String way) {
        MutableComponent all = words("count.living" + way, what, tied(count, Question.UNTIL, number(Senses.goal(count))), Math.round(Senses.NEAR));
        return count.what().sign() == Sign.ROLL ? all.append(" ").append(words("count.living.signed")) : all;
    }

    /** Says what decides, when it is a value from elsewhere. */
    private static MutableComponent ruled(Errand errand, Question question, MutableComponent words) {
        return switch (errand.answer(question)) {
            case Answer.Named named -> words.append(" ").append(words("ruled.named", tied(errand, question, seal(named.seal()))));
            case Answer.Inner inner -> words.append(" ").append(words("ruled.inner", tied(errand, question, errand(inner.count()))));
            default -> words;
        };
    }

    /** The same in a few words, with the item first, for a list. */
    public static MutableComponent brief(Errand errand) {
        if (errand.stores()) {
            return errand(errand);
        }
        Component group = groupName(errand.what());
        Component what = group == null ? matter(errand.what()) : words("brief.group", group);
        String way = errand.place() == Sign.HERE ? "_here" : "_there";
        if (errand.harvests()) {
            return words("brief.take" + way, what);
        }
        if (errand.turns()) {
            return words("brief.turn", matter(errand.from().orElseThrow()), what);
        }
        if (errand.shines() || errand.heats()) {
            return words(errand.heats() ? "brief.heat" : "brief.beam");
        }
        if (errand.keepsOrder()) {
            return words("brief.order");
        }
        if (errand.writes()) {
            return words(errand.what().sign() == Sign.SIGNAL ? "brief.signal" : "brief.block", value(errand));
        }
        return switch (errand.kind()) {
            case CARRY -> words("brief.carry" + way, what);
            case MOVE -> words(errand.gathers() ? "brief.gather" : "brief.move" + way, what, amount(errand, Question.HOW_MANY));
            case STOCK -> words("brief.stock", what, amount(errand, Question.HOW_MANY));
            case COUNT -> errand.what().sign() == Sign.SIGNAL ? words("brief.count_signal") : errand.ofLiving() ? words("brief.living" + way, what) : errand.readsPlace() ? words("brief.sky", what) : errand.measure() == Sign.WORKING ? words("brief.working")
                    : words("brief." + (errand.measure() == Sign.FULL ? "full" : errand.measure() == Sign.ENTROPY ? "entropy" : "count") + way, what);
            case MAKE -> errand.condenses() ? words("brief.condense", what) : errand.burns() ? words(errand.drops() ? "brief.height" : "brief.engine", matter(errand.from().orElseThrow())) : words("brief.make", what, amount(errand, Question.UNTIL));
            case PART -> words("brief.part", what, Refiner.BATCH, Refiner.BATCH + errand.order() * Ranges.DISC_MORE.count());
        };
    }

    /** How many, or from none to how many when a value decides. */
    private static Component amount(Errand errand, Question question) {
        return tied(errand, question, untiedAmount(errand, question));
    }

    private static Component untiedAmount(Errand errand, Question question) {
        if (ErrandPost.ruled(errand, question)) {
            return words("amount.ruled", quantity(errand.what(), ErrandPost.stack(errand.what())));
        }
        if ((errand.kind() == Kind.STOCK || errand.burns()) && errand.amount(question).unit() == Unit.EIGHTHS_OF_THE_ROOM) {
            return words("amount.room", errand.amount(question).dots());
        }
        int most = ErrandPost.most(errand.what());
        int amount = ErrandPost.amount(errand, question, () -> most);
        return quantity(errand.what(), errand.kind() == Kind.MOVE || question == Question.AT_ONCE ? Math.min(most, amount) : amount);
    }

    /** A number of items, or an amount with its unit. */
    public static Component quantity(Mark what, long amount) {
        return switch (what.sign()) {
            case LIQUID -> words("amount.liquid", amount);
            case SPARK -> words("amount.energy", amount);
            default -> Component.literal(Long.toString(amount));
        };
    }

    /** Writes on the sign that a sheet is stuck on: what is counted, how much there is, and the value. */
    public static void write(ServerLevel level, LogicPost post, ItemStore store, int value) {
        BlockPos pos = post.places().getFirst().pos();
        if (!level.isLoaded(pos) || !(level.getBlockEntity(pos) instanceof SignBlockEntity sign) || sign.isWaxed()) {
            return;
        }
        Errand count = post.count();
        boolean whole = count.what().sign().group() == Sign.Group.MATTER && count.measure() != Sign.WORKING;
        Sign named = count.what().sign() == Sign.SIGNAL || count.ofLiving() || count.readsPlace() ? count.what().sign() : Sign.WORKING;
        List<Component> lines = List.of(whole ? matter(count.what()) : Component.translatable(named.translationKey()),
                whole ? quantity(count.what(), LogicPost.number(level, count, post.places(), store, () -> ItemStock.of(store.open(level)))) : Component.empty(),
                words("of_eight", value));
        for (boolean front : new boolean[]{true, false}) {
            SignText before = sign.getText(front);
            SignText next = before;
            for (int line = 0; line < lines.size(); line++) {
                next = next.setMessage(line, lines.get(line));
            }
            if (!Arrays.equals(before.getMessages(false), next.getMessages(false))) {
                sign.setText(next, front);
            }
        }
    }

    /** The item or the group that a symbol names, or the symbol itself. */
    public static Component matter(Mark mark) {
        if (mark.sign() == Sign.TOWARD && !mark.matter().isEmpty()) {
            return Component.translatable(mark.sign().translationKey() + ".named", mark.matter());
        }
        if (mark.sign() == Sign.PROPERTY) {
            return PropertyWords.name(mark.matter());
        }
        if (mark.sign() == Sign.CIPHER && !mark.matter().isEmpty()) {
            return Component.translatable("cipher.mathmod.named", CipherText.name(mark.matter()));
        }
        Component group = groupName(mark);
        if (group != null) {
            return words("group", group);
        }
        ResourceLocation liquid = mark.sign() == Sign.LIQUID && !mark.matter().isEmpty() ? ResourceLocation.tryParse(mark.matter()) : null;
        if (liquid != null) {
            return BuiltInRegistries.FLUID.getOptional(liquid).map(fluid -> fluid.getFluidType().getDescription()).orElseGet(() -> Component.literal(mark.matter()));
        }
        ResourceLocation block = mark.sign() == Sign.BLOCK && !mark.matter().isEmpty() ? ResourceLocation.tryParse(mark.matter()) : null;
        if (block != null) {
            return BuiltInRegistries.BLOCK.getOptional(block).<Component>map(Block::getName).orElseGet(() -> Component.literal(mark.matter()));
        }
        return mark.sign() == Sign.MATTER && !mark.matter().isBlank() ? ProgramMessageComponents.selector(mark.matter())
                : Component.translatable(mark.sign().translationKey());
    }

    /** Null for what is no group. */
    private static Component groupName(Mark mark) {
        ResourceLocation group = mark.group() ? ResourceLocation.tryParse(mark.matter().substring(1)) : null;
        if (group == null) {
            return null;
        }
        // Groups that no mod gives a name to still have their path, which is in English.
        String path = group.getPath().substring(group.getPath().lastIndexOf('/') + 1).replace('_', ' ');
        return Component.translatableWithFallback(Tags.getTagTranslationKey(mark.sign() == Sign.BLOCK ? TagKey.create(Registries.BLOCK, group) : TagKey.create(Registries.ITEM, group)), path);
    }

    public static Component refusal(Trouble trouble) {
        return ProgramMessageComponents.executionResult(failure(trouble));
    }

    public static ProgramExecutionResult failure(Trouble trouble) {
        Object[] arguments = switch (trouble.problem()) {
            case NO_RESULT, NO_LIST_RESULT, NO_RIM, ALONE, TOO_MANY_CIRCLES, NO_OUTSIDE, NOT_ROLLED, NO_RING -> new Object[0];
            case TOO_MANY_STAGES -> new Object[]{Listing.MOST_STAGES};
            case TOO_MANY_ERRANDS -> new Object[]{NetworkReading.MAX_ERRANDS};
            case WRONG_SIGN -> trouble.question() == null ? new Object[]{AnchorFigure.place(trouble.spot()), words("asks.other")}
                    : new Object[]{AnchorFigure.place(trouble.spot()), words("asks." + id(trouble.question()))};
            default -> new Object[]{AnchorFigure.place(trouble.spot())};
        };
        return ProgramExecutionResult.failure(KEY + "trouble." + id(trouble.problem()), arguments);
    }

    /** The spot that keeps the drawing from being read, or {@code null}. */
    public static Spot trouble(NetworkReading reading) {
        return reading.trouble() == null ? null : reading.trouble().spot();
    }

    private static MutableComponent words(String key, Object... arguments) {
        return Component.translatable(KEY + key, arguments);
    }

    private static String id(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }
}
