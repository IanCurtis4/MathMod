package com.mathmod.figure;

import com.mathmod.cipher.CipherText;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.CircleReading.Trouble;
import com.mathmod.drawing.HandBonus;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Luck;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.PlaceRead;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.errand.Falls;
import com.mathmod.errand.NetworkWords;
import com.mathmod.errand.Orders;
import com.mathmod.errand.PropertyWords;
import com.mathmod.errand.Senses;
import com.mathmod.errand.Warmth;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.CirclePrice;
import com.mathmod.program.CircleProgram;
import com.mathmod.program.CipherValues;
import com.mathmod.program.ProgramExecutionPolicy;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.scene.PieceLinks;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Property;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/** Says in words what a chalk circle does and costs, or why the Anchor cannot read it. */
public final class AnchorCircle {
    private static final String KEY = "block.mathmod.rune_anchor.circle.";

    private AnchorCircle() {
    }

    /**
     * One line for how far it goes, one for each phrase, one for the price and what else can pay it. A circle that cannot be
     * read has one line.
     *
     * @param cost what it costs in this place, only asked for a circle that was {@linkplain CircleReading#found() found}
     */
    public static List<Component> describe(CircleReading circle, Supplier<CirclePrice> cost) {
        if (!circle.found()) {
            return List.of(ProgramMessageComponents.executionResult(refusal(circle.trouble())));
        }
        List<Component> lines = new ArrayList<>(told(circle));
        CirclePrice price = cost.get();
        lines.add(words("price", CirclePayment.amethyst(price), price.points()));
        if (price.dyed().isEmpty() && !price.quantities().isEmpty()) {
            lines.add(words("quantities", ProgramMessageComponents.attributes(price.quantities())));
        }
        price.dyed().forEach((quantity, points) -> {
            Component chalk = Component.translatable("item.mathmod." + quantity + "_chalk");
            lines.add(points == 0 ? words("not_asked_quantity", chalk) : words("dyed", chalk, points, worth(CirclePayment.materials(quantity))));
            if (points > 0 && quantity.equals(ChalkColor.ENERGY.id())) {
                lines.add(words("dyed_spark", Prices.SPARK_POINT.count(), points * Prices.SPARK_POINT.count()));
            }
        });
        if (!price.materials().isEmpty()) {
            lines.add(words("materials", ProgramMessageComponents.selectors(price.materials())));
        }
        return lines;
    }

    /** One line for how far it goes, one for each phrase, and one for the note. */
    public static List<Component> told(CircleReading circle) {
        List<Component> lines = new ArrayList<>();
        lines.add(circle.until() == 0.0D ? words("says") : circle.from() == 0.0D
                ? words("says_until", reach(circle.until()))
                : words("says_between", blocks(circle.from()), reach(circle.until())));
        if (!circle.outline().isEmpty()) {
            lines.add(words(circle.outline().past() > 0.0D ? "says_curve_walked" : "says_curve"));
        }
        lines.addAll(phrases(circle));
        // Once, however many figures a hand drew.
        circle.phrases().stream().filter(HandBonus::gains).findFirst().ifPresent(phrase ->
                lines.add(words(phrase.kind() == Phrase.Kind.PUSH ? "by_hand_push" : "by_hand_keep", HandBonus.current().dots())));
        circle.phrases().forEach(phrase -> phrase.kind().questions().forEach(question -> {
            if (phrase.answer(question) instanceof Answer.Symbol symbol && symbol.sign().ofShape()) {
                lines.add(words("shape." + symbol.sign().id(), symbol.dots(), Mark.MOST_DOTS));
            }
        }));
        lines.addAll(luck(circle.luck(), circle.phrases().size()));
        circle.notice().ifPresent(notice -> lines.add(notice.delay() == 0 ? words("notice") : words("notice_after", notice.delay() * ChalkWave.WAIT_TICKS / 20)));
        return lines;
    }

    /** How often each figure acts, when that is left to chance. */
    public static List<Component> luck(Luck luck, int figures) {
        List<Component> lines = new ArrayList<>();
        if (luck.sure()) {
            return lines;
        }
        luck.choices().forEach(choice -> lines.add(words("luck_choice", choice.one() + 1, choice.other() + 1, choice.weight(), choice.otherWeight())));
        if (figures == 1 || luck.choices().isEmpty() && luck.chances().stream().allMatch(chance -> chance.figures().isEmpty())) {
            Luck.Odds odds = luck.odds(0, figures);
            lines.add(words("luck_all", odds.times(), odds.of()));
        } else {
            for (int i = 0; i < figures; i++) {
                Luck.Odds odds = luck.odds(i, figures);
                lines.add(PieceLinks.figure(i, odds.times() == odds.of() ? words("luck_always", i + 1) : words("luck_figure", i + 1, odds.times(), odds.of())));
            }
        }
        return lines;
    }

    /** How often anything of a circle acts. */
    public static Component chance(CircleReading circle) {
        Luck luck = circle.luck();
        int figures = circle.phrases().size();
        if (figures == 1 || luck.choices().isEmpty() && luck.chances().stream().allMatch(chance -> chance.figures().isEmpty())) {
            Luck.Odds odds = luck.odds(0, figures);
            return words("odds", odds.times(), odds.of());
        }
        double acts = luck.outcomes(figures).stream().filter(outcome -> outcome.figures() != 0).mapToDouble(Luck.Outcome::odds).sum();
        return Component.literal(Math.round(acts * 100.0D) + "%");
    }

    /** What each figure does. */
    public static List<Component> phrases(CircleReading circle) {
        List<Component> lines = new ArrayList<>();
        for (int i = 0; i < circle.phrases().size(); i++) {
            lines.add(PieceLinks.figure(i, phrase(circle.phrases().get(i), circle.frames())));
        }
        return lines;
    }

    /** Each material with the points of one unit. */
    private static Component worth(Map<String, Integer> materials) {
        MutableComponent list = Component.empty();
        materials.forEach((selector, points) -> {
            if (!list.getSiblings().isEmpty()) {
                list.append(", ");
            }
            list.append(ProgramMessageComponents.selector(selector)).append(" (" + points + ")");
        });
        return list;
    }

    public static ProgramExecutionResult refusal(Trouble trouble) {
        Object[] arguments = switch (trouble.problem()) {
            case TOO_MANY_CIRCLES, NO_RESULT, WRONG_RESULT, ALONE, ROLL_ALONE -> new Object[0];
            case TOO_MANY_PHRASES -> new Object[]{CircleReading.MAX_PHRASES};
            case WRONG_SIGN -> new Object[]{AnchorFigure.place(trouble.spot()), words("asks." + id(trouble.question()))};
            default -> new Object[]{AnchorFigure.place(trouble.spot())};
        };
        return ProgramExecutionResult.failure(KEY + id(trouble.problem()), arguments);
    }

    /** What a circle reads from the place, now. Heat also says which block it comes from. */
    public static List<Component> readings(CircleReading circle, ServerLevel level, BlockPos anchor) {
        List<Component> lines = new ArrayList<>();
        CipherValues.places(circle, level, anchor).forEach((read, value) -> {
            Sign sign = read.what();
            if (read.sums()) {
                lines.add(Senses.sum(level, read, anchor).<Component>map(sum -> words("sums_now", name(sign), ProgramMessageComponents.number(read.length()), ProgramMessageComponents.number(Math.round(sum)), PlaceRead.DOT, value, Mark.MOST_DOTS))
                        .orElseGet(() -> words("sums_never", name(sign))));
                return;
            }
            if (sign == Sign.ORDER) {
                lines.add(words("reads_now_from", name(sign), value, Mark.MOST_DOTS, Orders.at(level, anchor).why()));
                return;
            }
            Block from = sign == Sign.HEAT ? Warmth.at(level, anchor).from() : null;
            lines.add(from == null ? words("reads_now", name(sign), value, Mark.MOST_DOTS) : words("reads_now_from", name(sign), value, Mark.MOST_DOTS, from.getName()));
        });
        CipherValues.ways(circle, level, anchor).forEach((read, way) -> lines.add(way.<Component>map(angle ->
                words("climbs_now", name(read.what()), words("wind." + Math.floorMod(Math.round(angle / (Math.PI / 4.0D)), 8L)))).orElseGet(() -> words("climbs_never", name(read.what())))));
        return lines;
    }

    /** What a line reads on both ends, and what that gives to the circle. */
    public static List<Component> fall(CircleReading circle, Falls falls) {
        List<Component> lines = new ArrayList<>(List.of(fall(falls)));
        int dots = falls.fall().support();
        Phrase helped = circle.phrases().stream().filter(phrase -> HandBonus.asked(phrase) != null).findFirst().orElse(null);
        lines.add(helped == null ? words("fall_nothing") : dots == 0 ? words("fall_little", Ranges.FALL_ONE.count())
                : words(helped.kind() == Phrase.Kind.PUSH ? "fall_push" : "fall_keep", dots));
        return lines;
    }

    /** What a line reads on both ends. */
    public static Component fall(Falls falls) {
        return words("falls_from", name(falls.sign()), falls.high().degree(), said(falls.high()), falls.low().degree(), said(falls.low()), falls.fall().percent());
    }

    /** What an end reads: a block, the air, or where its order comes from. */
    public static Component said(Falls.End end) {
        return end.from() == null ? end.order() == null ? words("falls_air") : end.order().why() : end.from().getName();
    }

    /** Why a circle does nothing where one of its readings is 0. */
    public static Optional<ProgramExecutionResult> readsNothing(CircleReading circle, ServerLevel level, BlockPos anchor) {
        return CipherValues.places(circle, level, anchor).entrySet().stream().filter(read -> read.getValue() == 0).findFirst()
                .map(read -> ProgramExecutionResult.failure(KEY + (read.getKey().sums() ? "sums_nothing" : "reads_nothing"), name(read.getKey().what())))
                .or(() -> CipherValues.ways(circle, level, anchor).entrySet().stream().filter(way -> way.getValue().isEmpty()).findFirst()
                        .map(way -> ProgramExecutionResult.failure(KEY + "climbs_nothing", name(way.getKey().what()))));
    }

    /** Shows the player the spot that keeps the circle from being read. */
    public static void pointAt(ServerPlayer player, BlockPos anchor, CircleReading circle) {
        pointAt(player, anchor, circle.trouble() == null ? null : circle.trouble().spot());
    }

    /** @param spot the place to show, or {@code null} for none */
    public static void pointAt(ServerPlayer player, BlockPos anchor, @Nullable Spot spot) {
        if (spot != null) {
            player.serverLevel().sendParticles(player, ParticleTypes.END_ROD, true,
                    anchor.getX() + spot.x() + 0.5D, anchor.getY() + (spot.same(Spot.CENTER) ? 1.4D : 0.6D), anchor.getZ() + spot.z() + 0.5D,
                    16, 0.05D, 0.3D, 0.05D, 0.0D);
        }
    }

    /** The symbols light up when the circle takes effect. */
    public static void glow(ServerLevel level, BlockPos anchor, ChalkDrawing drawing) {
        drawing.marks().forEach(mark -> glow(level, anchor, mark));
        level.playSound(null, anchor, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7F, 0.9F);
    }

    /** Lights up one symbol. */
    public static void glow(ServerLevel level, BlockPos anchor, Mark mark) {
        level.sendParticles(ParticleTypes.GLOW, anchor.getX() + mark.spot().x() + 0.5D,
                anchor.getY() + (mark.spot().same(Spot.CENTER) ? 1.2D : 0.2D), anchor.getZ() + mark.spot().z() + 0.5D, 4, 0.2D, 0.05D, 0.2D, 0.0D);
    }

    private static Component phrase(Phrase phrase, List<CircleReading.Frame> frames) {
        return switch (phrase.kind()) {
            case CARRY -> carry(phrase);
            case PUSH -> words("push", who(phrase, "who."), PieceLinks.piece(Question.WHERE, way(phrase, frames)),
                    PieceLinks.piece(Question.HOW_MUCH, strength(phrase)));
            case KEEP -> state(phrase);
            case MEASURE -> words(phrase.becomes().id(), measure(phrase));
        };
    }

    private static Component carry(Phrase phrase) {
        if (phrase.carriesSun()) {
            return words("carry_sun", PieceLinks.piece(Question.HOW_FAR, words("hour." + phrase.hour())));
        }
        Component blocks = PieceLinks.piece(Question.HOW_FAR,
                ProgramMessageComponents.number(phrase.dots(Question.HOW_FAR, CircleProgram.USUAL_DOTS) * Ranges.BLINK.now() / CircleProgram.DOTS));
        if (phrase.answer(Question.HOW_FAR) instanceof Answer.Gathered hours) {
            return words("carry_hours", blocks, words("hour." + hours.from()), words("hour." + hours.to()));
        }
        return words(phrase.carriesSealed() ? "carry_sealed" : phrase.who() == Sign.SELF ? "carry" : "point", blocks);
    }

    /** A direction, turned by the figures around it. Up is the axis of the turn, so it stays. */
    private static Component way(Phrase phrase, List<CircleReading.Frame> frames) {
        Sign where = phrase.where();
        Component way = phrase.chord().<Component>map(chord -> chord.isLine() ? words("where.chord.line") : words("where.chord" + (chord.each() ? chord.refined() ? ".path" : ".each" : chord.refined() ? ".limit" : "") + (chord.each() && chord.step() < 0.0D ? ".back" : "")))
                .orElseGet(() -> phrase.climb().map(read -> words("where.climb", name(read.what()))).orElseGet(() -> words("where." + where.id(), phrase.toward())));
        if (where == Sign.UP || frames.isEmpty()) {
            return way;
        }
        MutableComponent turns = Component.empty();
        for (CircleReading.Frame frame : frames) {
            if (!turns.getSiblings().isEmpty()) {
                turns.append(" + ");
            }
            turns.append(frame.step() + "/" + frame.corners());
        }
        return words("turned", way, turns);
    }

    private static Component strength(Phrase phrase) {
        return switch (phrase.answer(Question.HOW_MUCH)) {
            case Answer.Gathered wave -> words("wave", wave.dots() == 0 ? CircleProgram.USUAL_DOTS : wave.dots(), turn(wave.from()), turn(wave.to()));
            case Answer.Inner inner -> words("strength_of", measure(inner.phrase()));
            default -> decided(phrase, Question.HOW_MUCH) ? words("strength_cipher", called(phrase, Question.HOW_MUCH)) : words("strength", phrase.dots(Question.HOW_MUCH, CircleProgram.USUAL_DOTS));
        };
    }

    /** True for a number that is only known when the circle acts. */
    private static boolean decided(Phrase phrase, Question question) {
        return !phrase.cipher(question).isEmpty() || phrase.reading(question).isPresent();
    }

    /** The name of the Cipher that counts there, or of what is read from the place. */
    private static Component called(Phrase phrase, Question question) {
        return phrase.reading(question).<Component>map(read -> words(read.sums() ? "summing" : "reading", name(read.what()))).orElseGet(() -> words("cipher", CipherText.name(phrase.cipher(question))));
    }

    private static Component state(Phrase phrase) {
        if (phrase.sealsBlocks()) {
            return words("seal", PieceLinks.piece(Question.STATE, words("seals")), PieceLinks.piece(Question.WHO, NetworkWords.matter(phrase.whoMark())), Ranges.SEALED_AT_ONCE.count());
        }
        Sign state = phrase.state();
        Component seconds = PieceLinks.piece(Question.HOW_LONG, decided(phrase, Question.HOW_LONG) ? called(phrase, Question.HOW_LONG) : ProgramMessageComponents.number(CircleProgram.seconds(phrase)));
        Component level = decided(phrase, Question.LEVEL) ? PieceLinks.piece(Question.LEVEL, called(phrase, Question.LEVEL)) : null;
        Component name = PieceLinks.piece(Question.STATE, NetworkWords.matter(phrase.givenMark()));
        Property property = phrase.given().file().orElse(null);
        if (property != null && !property.lasts()) {
            return words("write", name, who(phrase, "to."), level != null ? level : PieceLinks.piece(Question.LEVEL, PropertyWords.amount(property, property.level(phrase.dots(Question.LEVEL, CircleProgram.USUAL_DOTS)))));
        }
        if (property != null && !property.hasLevel()) {
            return words("keep_plain", name, who(phrase, "to."), seconds);
        }
        return switch (state) {
            case HEAL -> words("heal", who(phrase, "who."), level != null ? level : number(Question.LEVEL, phrase.dots(Question.LEVEL, CircleProgram.USUAL_DOTS)));
            case CLEANSE -> words("cleanse", who(phrase, "who."));
            case SOUL_BIND -> words("keep_plain", name, who(phrase, "to."), seconds);
            default -> words("keep", name, who(phrase, "to."), level != null ? level : number(Question.LEVEL, CircleProgram.level(phrase)), seconds);
        };
    }

    private static Component measure(Phrase phrase) {
        String measure = switch (phrase.measure()) {
            case PLACE -> phrase.becomes() == Sign.SIGNAL ? "distance" : "place";
            case SPEED -> phrase.together() == Sign.JOIN ? "speeds" : "speed";
            default -> "count";
        };
        // A smaller figure is told as a whole, because its corners are not those of the outer one.
        boolean outer = phrase.becomes() != null;
        Component of = words("of." + phrase.who().id());
        Component measured = words("measure." + measure, outer ? PieceLinks.piece(Question.WHAT, of) : of);
        int many = phrase.dots(Question.HOW_MANY, 0);
        if (many > 0) {
            int most = CircleProgram.part(many, phrase.who() == Sign.ORE ? Ranges.BLOCK_LIST : Ranges.CREATURE_LIST);
            measured = words("measure.at_most", measured, outer ? number(Question.HOW_MANY, most) : most);
        }
        int times = phrase.dots(Question.TIMES, 1);
        return times == 1 ? measured : words("measure.times", measured, outer ? number(Question.TIMES, times) : times);
    }

    private static Component who(Phrase phrase, String form) {
        return PieceLinks.piece(Question.WHO, words(form + phrase.who().id()));
    }

    private static Component number(Question question, int number) {
        return PieceLinks.piece(question, Component.literal(Integer.toString(number)));
    }

    private static Component reach(double radius) {
        return PieceLinks.piece(PieceLinks.REACH, blocks(radius));
    }

    public static Component name(Sign sign) {
        return Component.translatable(sign.translationKey());
    }

    /** Eighths of a turn, as the symbols show them. */
    private static String turn(int eighths) {
        return switch (eighths) {
            case 0 -> "0";
            case 2 -> "1/4";
            case 4 -> "1/2";
            default -> eighths + "/8";
        };
    }

    private static Component blocks(double radius) {
        return ProgramMessageComponents.number(Math.round(radius * 100.0D) / 100.0D);
    }

    private static Component words(String key, Object... arguments) {
        return Component.translatable(KEY + key, arguments);
    }

    private static String id(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }
}
