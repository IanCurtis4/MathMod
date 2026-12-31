package com.mathmod.program;

import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.CipherText;
import com.mathmod.acquisition.MathModServerConfig;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Listing;
import com.mathmod.drawing.Listing.Bead;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase;
import com.mathmod.errand.Beads;
import com.mathmod.program.ProgramExecutor.Foresight;
import com.mathmod.ritual.AutomaticMagic;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * A Cipher that acts on each creature of a list. Everybody is looked at first, and whoever would get nothing is left out. The
 * place then pays for all the others at once, and each of them gets its own act, in the same tick. Nothing can change in
 * between, so what is paid also happens.
 */
public final class EachCast {
    private static final String KEY = "errand.mathmod.act.";
    /** Names in one line of text. */
    private static final int MOST_NAMES = 4;

    /** Why somebody on the list gets nothing. */
    public enum Left {
        /** The value that fills the gap is 0. */
        NO_VALUE,
        /** Nothing to heal. */
        HEALTHY,
        /** The server lets no magic that nobody started act on people. */
        FORBIDDEN,
        /** Resistance and absorption only go to who starts it, unless an altar or a Ward keeps them. */
        OWN_DEFENCE,
        /** It would change nothing for another reason. */
        NOT_NOW,
        /** After as many as one magic reaches. */
        TOO_MANY
    }

    /** @param circle what it gets, with its value in the gap */
    public record Target(LivingEntity creature, CircleReading circle, Foresight seen) {
    }

    private final ServerLevel level;
    private final BlockPos anchor;
    private final ServerPlayer toucher;
    private final List<Target> targets = new ArrayList<>();
    private final Map<LivingEntity, Left> left = new LinkedHashMap<>();
    private ProgramExecutionResult refusal;
    private int changed;
    /** For everybody inside of a place, and not for a list. */
    private boolean place;

    private EachCast(ServerLevel level, BlockPos anchor, @Nullable ServerPlayer toucher) {
        this.level = level;
        this.anchor = anchor;
        this.toucher = toucher;
    }

    /**
     * Looks at everybody on the list, and changes nothing.
     *
     * @param list    one with a Cipher that {@linkplain Listing#act() acts}
     * @param toucher who started it with a hand or a step, or {@code null}
     */
    public static EachCast of(ServerLevel level, BlockPos anchor, Listing list, Beads.Area area, @Nullable ServerPlayer toucher) {
        EachCast cast = new EachCast(level, anchor, toucher);
        cast.look(CipherText.acting(list.act().orElseThrow()).orElseThrow(), Beads.arriving(level, list, anchor, area));
        return cast;
    }

    /**
     * The same for everybody inside of a great figure.
     *
     * @param said      the whole circle, with its values in their places
     * @param creatures the nearest first
     * @param part      what of the circle is for one of them, or {@code null}
     * @param may       whether it may act on this person
     */
    public static EachCast inside(ServerLevel level, BlockPos anchor, CircleReading said, List<LivingEntity> creatures, Function<LivingEntity, CircleReading> part,
                                  Predicate<ServerPlayer> may, @Nullable ServerPlayer toucher) {
        EachCast cast = new EachCast(level, anchor, toucher);
        cast.place = true;
        cast.refusal = ProgramExecutor.refusalOnEach(said, level, anchor, toucher).orElse(null);
        if (cast.refusal != null) {
            return cast;
        }
        for (LivingEntity creature : creatures) {
            CircleReading circle = part.apply(creature);
            if (circle == null) {
                continue;
            }
            if (creature instanceof ServerPlayer person && !may.test(person)) {
                cast.left.put(creature, Left.FORBIDDEN);
            } else {
                cast.look(creature, circle, Ranges.SPREAD_CREATURES.count());
            }
        }
        cast.settle();
        return cast;
    }

    private void look(Cipher cipher, List<Bead> beads) {
        refusal = ProgramExecutor.refusalOnEach(cipher.reading(false), level, anchor, toucher).orElse(null);
        if (refusal != null) {
            return;
        }
        boolean people = !AutomaticMagic.is(toucher) || MathModServerConfig.automaticMagicOnPeople().allows(false, true);
        Map<Integer, Optional<CircleReading>> circles = new HashMap<>();
        for (Bead bead : beads) {
            LivingEntity creature = (LivingEntity) bead.thing();
            if (creature instanceof ServerPlayer && !people) {
                left.put(creature, Left.FORBIDDEN);
                continue;
            }
            // Without a gap everybody gets the same, whatever they are worth.
            int value = cipher.gaps().isEmpty() ? 1 : bead.value();
            CircleReading circle = value == 0 ? null : circles.computeIfAbsent(value, dots -> CipherValues.now(cipher.with(dots).reading(false), level, anchor)).orElse(null);
            if (circle == null) {
                left.put(creature, Left.NO_VALUE);
                continue;
            }
            look(creature, circle, Ranges.CREATURE_LIST.count());
        }
        settle();
    }

    private void look(LivingEntity creature, CircleReading circle, int most) {
        Foresight seen = ProgramExecutor.foreseeOn(creature, circle, level, anchor, toucher);
        if (seen.refusal().isPresent()) {
            String why = seen.refusal().get().messageKey();
            left.put(creature, why.endsWith("execute_nobody_hurt") ? Left.HEALTHY : why.endsWith("execute_p9_bad_target") ? Left.OWN_DEFENCE : Left.NOT_NOW);
        } else if (targets.size() >= most) {
            left.put(creature, Left.TOO_MANY);
        } else {
            targets.add(new Target(creature, circle, seen));
        }
    }

    private void settle() {
        if (targets.isEmpty()) {
            refusal = left.isEmpty() ? ProgramExecutionResult.failure(KEY + (place ? "nobody_inside" : "nobody")) : ProgramExecutionResult.failure(KEY + "nobody_left", leftOut());
        }
    }

    public List<Target> targets() {
        return targets;
    }

    public Map<LivingEntity, Left> left() {
        return left;
    }

    public Optional<ProgramExecutionResult> refusal() {
        return Optional.ofNullable(refusal);
    }

    /** How many got something. 0 before {@link #act}. */
    public int changed() {
        return changed;
    }

    private CirclePrice price() {
        return CirclePayment.onEach(targets.stream().map(Target::circle).toList());
    }

    private boolean free() {
        return toucher != null && toucher.getAbilities().instabuild;
    }

    /** What would come of {@link #act} now. */
    public ProgramExecutionResult rehearse() {
        return refusal != null ? refusal : Optional.<ProgramExecutionResult>empty().or(() -> free() ? Optional.empty() : CirclePayment.refusal(level, anchor, price()))
                .orElseGet(() -> new ProgramExecutionResult(true, KEY + "would", List.of(targets.size()), Map.of(), Map.of()));
    }

    /** Pays for everybody and then acts, or does neither. */
    public ProgramExecutionResult act() {
        if (refusal != null) {
            return refusal;
        }
        ProgramExecutionResult payment = free() ? null : CirclePayment.each(level, anchor, price());
        if (payment != null && !payment.success()) {
            return payment;
        }
        for (Target target : targets) {
            // Each one has a chance of its own.
            CircleReading acts = CirclePayment.draw(level, target.circle()).orElse(null);
            if (acts != null && ProgramExecutor.enactOn(target.creature(), acts, level, anchor, toucher, place)) {
                changed++;
                if (target.creature() instanceof ServerPlayer person && AutomaticMagic.is(toucher)) {
                    AutomaticMagic.tell(person);
                }
            }
        }
        MutableComponent rest = Component.empty();
        if (payment != null) {
            rest.append(" ").append(ProgramMessageComponents.executionResult(payment));
        }
        if (!left.isEmpty()) {
            rest.append(" ").append(leftOut());
        }
        return new ProgramExecutionResult(true, KEY + "done", List.of(changed, rest), Map.of(), Map.of());
    }

    /** Who would get it now, who not and why, and the price. */
    public List<Component> describe() {
        if (refusal != null) {
            return List.of(ProgramMessageComponents.executionResult(refusal));
        }
        List<Component> lines = new ArrayList<>();
        MutableComponent names = Component.empty();
        targets.stream().limit(MOST_NAMES).forEach(target -> names.append(names.getSiblings().isEmpty() ? "" : ", ").append(target.creature().getDisplayName()));
        lines.add(Component.translatable(KEY + "now", targets.size(), names.append(targets.size() > MOST_NAMES ? ", +" + (targets.size() - MOST_NAMES) : "")));
        if (!left.isEmpty()) {
            lines.add(leftOut());
        }
        CirclePrice price = price();
        lines.add(Component.translatable(KEY + "price", CirclePayment.amethyst(price), price.points()));
        if (!price.materials().isEmpty()) {
            lines.add(Component.translatable("block.mathmod.rune_anchor.circle.materials", ProgramMessageComponents.selectors(price.materials())));
        }
        return lines;
    }

    private Component leftOut() {
        Map<Left, Integer> counts = new EnumMap<>(Left.class);
        left.values().forEach(why -> counts.merge(why, 1, Integer::sum));
        MutableComponent reasons = Component.empty();
        counts.forEach((why, many) -> reasons.append(reasons.getSiblings().isEmpty() ? "" : ", ").append(Component.translatable(KEY + "left." + why.name().toLowerCase(Locale.ROOT), many)));
        return Component.translatable(KEY + "left", reasons);
    }

    /** The states that everybody gets, for a picture of it. */
    public List<Mark> states() {
        return targets.isEmpty() ? List.of() : targets.getFirst().circle().phrases().stream().filter(phrase -> phrase.kind() == Phrase.Kind.KEEP).map(Phrase::givenMark).toList();
    }
}
