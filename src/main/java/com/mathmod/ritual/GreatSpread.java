package com.mathmod.ritual;

import com.mathmod.acquisition.MathModServerConfig;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.figure.AnchorFigure;
import com.mathmod.figure.AnchorCircle;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatFigures;
import com.mathmod.great.GreatReading;
import com.mathmod.great.GreatShell;
import com.mathmod.great.GreatVerb;
import com.mathmod.great.GreatWords;
import com.mathmod.great.Roll;
import com.mathmod.program.CipherValues;
import com.mathmod.program.EachCast;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.tables.Ranges;
import com.mathmod.tables.TurnedOffRunes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * A Cipher in the middle of a great figure, which acts once on everybody inside of the shell. The Cipher is the function, and
 * each corner with a drawing gives one of its arguments again. What stands over the middle says where, instead of the rings
 * of the circle.
 *
 * @param circle the Cipher with the answers of the corners, and with its values as they count now
 * @param people those that the magic is for, when a corner has a Roll
 */
public record GreatSpread(CircleReading circle, Optional<Roll> people, GreatShell shell) {
    static final String KEY = GreatWords.KEY + "spread.";

    /** Either a plan, or why there is none. */
    record Found(@Nullable GreatSpread plan, @Nullable ProgramExecutionResult refusal) {
        private static Found refused(String key, Object... arguments) {
            return new Found(null, ProgramExecutionResult.failure(KEY + key, arguments));
        }
    }

    /** What a figure around this circle asks: as many corners as the circle has questions. Empty for one that acts on no creature. */
    public static Optional<GreatVerb> verb(CircleReading circle) {
        if (!circle.found() || circle.phrases().stream().anyMatch(phrase -> phrase.sealsBlocks() || phrase.kind() != Phrase.Kind.PUSH && phrase.kind() != Phrase.Kind.KEEP)) {
            return Optional.empty();
        }
        return Optional.of(circle.phrases().getFirst().kind() == Phrase.Kind.PUSH ? GreatVerb.SPREAD_PUSH : GreatVerb.SPREAD_KEEP);
    }

    static Found read(ServerLevel level, RuneAnchorBlockEntity middle) {
        if (!middle.isCipherWhole()) {
            return new Found(null, ProgramExecutionResult.failure("cipher.mathmod.broken", AnchorFigure.place(middle.missingPixel().orElse(Spot.CENTER))));
        }
        GreatFigure figure = middle.great().orElseThrow();
        if (!WardPlan.loaded(level, middle.getBlockPos(), figure)) {
            return Found.refused("too_far");
        }
        GreatReading reading = GreatFigures.read(level, middle.getBlockPos(), figure);
        ProgramExecutionResult ready = GreatWords.touch(reading, figure, GreatWords.Upright.of(middle));
        if (!ready.success()) {
            return new Found(null, ready);
        }
        CircleReading circle = middle.circle();
        Phrase.Kind kind = circle.phrases().getFirst().kind();
        Optional<Roll> people = Optional.empty();
        for (GreatReading.Corner corner : reading.corners()) {
            if (corner.given().isEmpty() || !(level.getBlockEntity(GreatFigures.place(middle.getBlockPos(), figure, corner.index())) instanceof RuneAnchorBlockEntity drawn)) {
                continue;
            }
            if (!drawn.circle().luck().sure()) {
                return Found.refused("no_luck", GreatWords.asks(corner));
            }
            switch (corner.question()) {
                case WHOM -> {
                    if (drawn.roll().isEmpty()) {
                        return new Found(null, ProgramExecutionResult.failure(GreatWard.KEY + "nobody_signed"));
                    }
                    people = Optional.of(drawn.roll());
                    circle = answered(circle, kind, Question.WHO, new Answer.Symbol(Sign.SELF, 0));
                }
                case WAY, KEPT -> {
                    Question asked = corner.question() == GreatVerb.Question.WAY ? Question.WHERE : Question.STATE;
                    CircleReading said = drawn.circle();
                    if (!said.found() || said.phrases().size() != 1 || said.phrases().getFirst().kind() != kind || said.phrases().getFirst().sealsBlocks()) {
                        return Found.refused(asked == Question.WHERE ? "needs_push" : "needs_state");
                    }
                    circle = answered(circle, kind, asked, said.phrases().getFirst().answer(asked));
                    if (asked == Question.WHERE) {
                        // The figures around it turn the way, so they belong to the answer.
                        circle = new CircleReading(circle.phrases(), said.frames(), circle.until(), circle.from(), null).with(circle.luck()).within(circle.outline());
                    }
                }
                case HOW_MUCH, LEVEL, LASTS -> {
                    OptionalInt dots = WardPlan.choir(level, drawn) ? OptionalInt.empty() : WardPlan.dots(level, drawn);
                    if (dots.isEmpty()) {
                        return Found.refused("needs_number", GreatWords.asks(corner));
                    }
                    if (dots.getAsInt() == 0) {
                        return Found.refused("counts_nothing", GreatWords.asks(corner));
                    }
                    Question asked = switch (corner.question()) {
                        case HOW_MUCH -> Question.HOW_MUCH;
                        case LEVEL -> Question.LEVEL;
                        default -> Question.HOW_LONG;
                    };
                    circle = answered(circle, kind, asked, new Answer.Symbol(asked == Question.HOW_MUCH ? Sign.IMPULSE : asked == Question.LEVEL ? Sign.AMOUNT : Sign.TIME, dots.getAsInt()));
                }
                default -> throw new IllegalStateException("no question of a Cipher: " + corner.question());
            }
        }
        if (circle.phrases().stream().anyMatch(phrase -> phrase.kind() == Phrase.Kind.KEEP && phrase.who() == Sign.SELF && phrase.given().harms())) {
            return Found.refused("harms");
        }
        CircleReading now = CipherValues.now(circle, level, middle.getBlockPos()).orElse(null);
        if (now == null) {
            return Found.refused("cipher_counts_nothing");
        }
        Optional<ProgramExecutionResult> off = TurnedOffRunes.refusal(now);
        return off.isPresent() ? new Found(null, off.get()) : new Found(new GreatSpread(now, people, GreatShell.of(middle.profile().orElseThrow(), figure)), null);
    }

    /** The same circle with another argument, in each figure that asks for it. */
    private static CircleReading answered(CircleReading circle, Phrase.Kind kind, Question question, Answer answer) {
        List<Phrase> phrases = circle.phrases().stream().map(phrase -> {
            if (phrase.kind() != kind) {
                return phrase;
            }
            List<Answer> answers = new ArrayList<>(phrase.answers());
            answers.set(kind.questions().indexOf(question), answer);
            return new Phrase(kind, phrase.center(), answers, phrase.becomes(), phrase.color(), phrase.byHand());
        }).toList();
        return new CircleReading(phrases, circle.frames(), circle.until(), circle.from(), null).with(circle.luck()).within(circle.outline());
    }

    /** Who is inside, the nearest first. Only what is loaded counts. */
    private List<LivingEntity> inside(ServerLevel level, BlockPos pos) {
        Vec3 center = Vec3.atCenterOf(pos);
        double reach = 2.0D * Ranges.GREAT_REACH.count();
        return level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, 2.0D * reach, 2.0D * reach, 2.0D * reach), creature -> creature.isAlive() && !creature.isSpectator() && holds(center, creature)).stream()
                .sorted(Comparator.comparingDouble(creature -> creature.distanceToSqr(center))).toList();
    }

    private boolean holds(Vec3 center, LivingEntity creature) {
        return shell.holds(creature.getX() - center.x, creature.getY(0.5D) - center.y, creature.getZ() - center.z);
    }

    /** What of the circle is for this one, or {@code null}. "I" is each person inside. */
    @Nullable
    private CircleReading of(LivingEntity creature) {
        if (creature instanceof ServerPlayer person && people.isPresent() && !people.get().has(person.getUUID())) {
            return null;
        }
        return circle.keeping(phrase -> CorrespondenceRitual.is(phrase.who(), creature)).orElse(null);
    }

    private EachCast cast(ServerLevel level, BlockPos pos, @Nullable ServerPlayer toucher) {
        // Nobody asked for it when no hand did, so only the server says whether it may act on people, and on which.
        return EachCast.inside(level, pos, circle, inside(level, pos), this::of,
                person -> !AutomaticMagic.is(toucher) || MathModServerConfig.automaticMagicOnPeople().allows(false, people.filter(roll -> roll.has(person.getUUID())).isPresent()), toucher);
    }

    public static ProgramExecutionResult touch(ServerLevel level, RuneAnchorBlockEntity middle, @Nullable ServerPlayer toucher) {
        Found found = read(level, middle);
        return found.plan() == null ? found.refusal() : found.plan().cast(level, middle.getBlockPos(), toucher).act();
    }

    /** What would come of {@link #touch} now. Nothing is paid and nothing happens. */
    public static ProgramExecutionResult rehearse(ServerLevel level, RuneAnchorBlockEntity middle, @Nullable ServerPlayer toucher) {
        Found found = read(level, middle);
        return found.plan() == null ? found.refusal() : found.plan().cast(level, middle.getBlockPos(), toucher).rehearse();
    }

    /** Whom it would reach now and what that costs, for a player who inspects it. */
    public static List<Component> describe(ServerPlayer player, RuneAnchorBlockEntity middle) {
        List<Component> lines = new ArrayList<>(List.of(middle.cipherLine(player)));
        Found found = read(player.serverLevel(), middle);
        if (found.plan() == null) {
            lines.add(ProgramMessageComponents.executionResult(found.refusal()));
        } else {
            lines.addAll(AnchorCircle.phrases(found.plan().circle()));
            lines.addAll(found.plan().cast(player.serverLevel(), middle.getBlockPos(), player).describe());
        }
        return lines;
    }
}
