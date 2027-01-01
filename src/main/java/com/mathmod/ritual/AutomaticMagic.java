package com.mathmod.ritual;

import com.mathmod.acquisition.MathModServerConfig;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.dimension.DimensionConstantsServices;
import com.mathmod.drawing.CircleReading;
import com.mathmod.figure.ChalkLine;
import com.mathmod.figure.ChalkTrigger;
import com.mathmod.great.Roll;
import com.mathmod.program.ProgramExecutionResult;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Whom magic that nobody started may act on. Redstone, a network, a creature on a trigger, and the Anchors that these wake
 * one after another are automatic. A hand and the step of a player are not, and neither is what they wake.
 */
public final class AutomaticMagic {
    private static final String KEY = "automatic.mathmod.";

    private AutomaticMagic() {
    }

    /** @param starter who touched the Anchor or stepped on its trigger, or {@code null} */
    public static boolean is(@Nullable ServerPlayer starter) {
        return starter == null || starter instanceof FakePlayer;
    }

    /** The Rolls that a chalk line joins to an Anchor. */
    public static List<Roll> rolls(ServerLevel level, BlockPos anchor) {
        return ChalkLine.beside(level, anchor).stream().flatMap(chalk -> ChalkTrigger.anchors(level, chalk).stream()).distinct()
                .map(level::getBlockEntity).filter(RuneAnchorBlockEntity.class::isInstance).map(RuneAnchorBlockEntity.class::cast)
                .map(RuneAnchorBlockEntity::roll).filter(roll -> !roll.isEmpty()).toList();
    }

    /** @param altar true for a lit altar and those in its area */
    public static boolean allows(boolean altar, List<Roll> rolls, ServerPlayer person) {
        return MathModServerConfig.automaticMagicOnPeople().allows(altar, rolls.stream().anyMatch(roll -> roll.has(person.getUUID())));
    }

    /**
     * Whom a lit altar serves far away from it, over a line of chalk. Whoever walks there cannot know that, so it needs a
     * signature wherever an altar or a signature is enough.
     */
    static boolean allowsOnPath(boolean signed) {
        PeopleRule rule = MathModServerConfig.automaticMagicOnPeople();
        return signed ? rule.allows(true, true) : rule.allows(false, false);
    }

    /** Either who stands for "I", or why nobody does. */
    public record Self(@Nullable ServerPlayer person, @Nullable ProgramExecutionResult refusal) {
        private static Self refused(String key) {
            return new Self(null, ProgramExecutionResult.failure(key));
        }
    }

    /** "I" in a circle that nobody started: the nearest of those whom the server allows, as far as the circle reaches. */
    public static Self self(ServerLevel level, BlockPos anchor, CircleReading circle) {
        PeopleRule rule = MathModServerConfig.automaticMagicOnPeople();
        if (!rule.allows(false, true)) {
            return Self.refused(KEY + "forbidden");
        }
        List<Roll> rolls = rolls(level, anchor);
        boolean anyone = rule.allows(false, false);
        if (rolls.isEmpty() && !anyone) {
            return Self.refused("block.mathmod.rune_anchor.circle.needs_player");
        }
        double until = RitualEffects.until(circle, DimensionConstantsServices.forPlace(level, Vec3.atCenterOf(anchor)));
        double from = circle.from();
        Vec3 center = Vec3.atCenterOf(anchor);
        return level.players().stream().filter(player -> player.isAlive() && !player.isSpectator() && allows(false, rolls, player))
                .filter(player -> player.distanceToSqr(center) <= until * until && player.distanceToSqr(center) >= from * from && CorrespondenceRitual.holds(circle.outline(), center, player))
                .min(Comparator.comparingDouble(player -> player.distanceToSqr(center)))
                .map(player -> new Self(player, null)).orElseGet(() -> Self.refused(KEY + (anyone ? "nobody_at_all" : "nobody_near")));
    }

    /**
     * What somebody reads on an altar that lit without a hand, when the server does not let it serve everybody in its area.
     */
    static Optional<Component> describe(ServerLevel level, BlockPos anchor, ServerPlayer reader) {
        PeopleRule rule = MathModServerConfig.automaticMagicOnPeople();
        if (rule.allows(true, false)) {
            return Optional.empty();
        }
        return Optional.of(Component.translatable(KEY + (allows(true, rolls(level, anchor), reader) ? "serves_you" : "serves_not"),
                Component.translatable(rule.translationKey())));
    }

    /** Told to the person, who did not touch anything. */
    public static void tell(ServerPlayer person) {
        person.displayClientMessage(Component.translatable(KEY + (MathModServerConfig.automaticMagicOnPeople().allows(false, false) ? "acted_freely" : "acted")), true);
    }
}
