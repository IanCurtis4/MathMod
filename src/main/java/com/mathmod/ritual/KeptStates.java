package com.mathmod.ritual;

import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Luck;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Sign;
import com.mathmod.program.CircleProgram;
import com.mathmod.program.ProgramExecutionPolicy;
import com.mathmod.program.ProgramExecutor;
import com.mathmod.registry.ModMobEffects;
import com.mathmod.program.PropertyWork;
import com.mathmod.tables.Property;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Gives creatures the states of a ritual again and again, each time just before the last one ends. */
final class KeptStates {
    /** A state is given again when this many ticks of it are left. */
    private static final int MARGIN = 2 * CorrespondenceRitual.BEAT;
    /** The screen blinks in the last ten seconds of night vision. */
    private static final int NIGHT_MARGIN = 11 * CorrespondenceRitual.BEAT;

    /** When each creature got its last absorption, which must not fill up again as soon as it is used up. */
    private final Map<UUID, Long> absorbed = new HashMap<>();

    /** What came out for each creature, and until when that counts. Once for each time that its state would last, or it would never end. */
    private final Map<UUID, Lot> lots = new HashMap<>();

    private record Lot(Luck.Outcome outcome, long until) {
    }

    /** @param phrase one of the reading, that keeps a state */
    void give(ServerLevel level, BlockPos anchor, CircleReading reading, Phrase phrase, Collection<? extends LivingEntity> creatures) {
        give(level, anchor, reading, reading.phrases().indexOf(phrase), phrase, creatures);
    }

    /** @param index the number of the figure in the reading that the phrase was before its level changed */
    void give(ServerLevel level, BlockPos anchor, CircleReading reading, int index, Phrase phrase, Collection<? extends LivingEntity> creatures) {
        if (!reading.luck().sure()) {
            lots.values().removeIf(lot -> lot.until <= level.getGameTime());
            int lasts = Math.max(CorrespondenceRitual.BEAT, reading.phrases().stream().mapToInt(KeptCircle::ticks).min().orElseThrow() - MARGIN);
            give(level, anchor, reading.with(Luck.NONE), index, phrase, creatures.stream().filter(creature -> lots.computeIfAbsent(creature.getUUID(),
                    any -> new Lot(reading.luck().drawn(reading.phrases().size(), level.random.nextDouble()), level.getGameTime() + lasts)).outcome.has(index)).toList());
            return;
        }
        long now = level.getGameTime();
        absorbed.values().removeIf(tick -> now - tick > Ranges.DEFENSIVE_SECONDS.ticks());
        creatures.stream().filter(creature -> due(creature, phrase, now)).forEach(creature -> {
            ProgramExecutor.keep(reading.only(phrase), level, anchor, creature);
            if (phrase.state() == Sign.ABSORPTION) {
                absorbed.put(creature.getUUID(), now);
            }
        });
    }

    private boolean due(LivingEntity creature, Phrase phrase, long now) {
        if (phrase.state() == Sign.ABSORPTION) {
            Long last = absorbed.get(creature.getUUID());
            return last == null || now - last >= KeptCircle.ticks(phrase) - MARGIN;
        }
        if (phrase.state() == Sign.PROPERTY) {
            Property property = phrase.given().file().orElse(null);
            Holder<MobEffect> given = property == null ? null : PropertyWork.effect(property).orElse(null);
            // Fire is no effect, and burns on by itself.
            return given != null ? due(creature.getEffect(given), MARGIN, phrase) : property != null && creature.getRemainingFireTicks() <= MARGIN;
        }
        MobEffectInstance has = creature.getEffect(effect(phrase.state()));
        int margin = phrase.state() == Sign.NIGHT_SIGHT ? NIGHT_MARGIN : MARGIN;
        return due(has, margin, phrase);
    }

    private static boolean due(@Nullable MobEffectInstance has, int margin, Phrase phrase) {
        return has == null || !has.isInfiniteDuration()
                && (has.getDuration() <= margin || phrase.given().hasLevel() && has.getAmplifier() < CircleProgram.level(phrase) - 1);
    }

    private static Holder<MobEffect> effect(Sign state) {
        return switch (state) {
            case RESISTANCE -> MobEffects.DAMAGE_RESISTANCE;
            case SWIFTNESS -> MobEffects.MOVEMENT_SPEED;
            case INVISIBILITY -> MobEffects.INVISIBILITY;
            case NIGHT_SIGHT -> MobEffects.NIGHT_VISION;
            case WITHERING -> MobEffects.WITHER;
            case SOUL_BIND -> ModMobEffects.SOUL_BOUND;
            case INFUSION -> ModMobEffects.VITAL_INFUSION;
            case PARSIMONY -> ModMobEffects.PARSIMONY;
            case CONSERVATION -> ModMobEffects.CONSERVATION;
            default -> throw new IllegalArgumentException("Not a state that a ritual gives by its time left: " + state);
        };
    }
}
