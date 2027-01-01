package com.mathmod.knowledge;

import com.mathmod.acquisition.HelperRule;
import com.mathmod.acquisition.MathModServerConfig;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.util.NamespacedId;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.util.Optional;

/** Whether the server lets somebody use what saves work. What a player has learned stays, whatever the server says. */
public final class Helpers {
    private static final String KEY = "helper.mathmod.";
    /** What a Plotter asks for: one form in two sizes. */
    public static final String SCALE = "scale";
    /** What a pocket Tracer asks for: one machine with one notch changed. */
    public static final String MOTION = "motion";

    /** What a Builder's hand asks for: a work that a Plotter put up. It is no comparison, so it is found as the epiphany of a place is. */
    public static final NamespacedId WHOLE_WORK = NamespacedId.of("mathmod", "place/plotter");
    private static final Component WHOLE_WORK_TITLE = Component.translatable("epiphany.mathmod.place.plotter.title");

    private Helpers() {
    }

    /** Why a Builder's hand does not work for somebody, or empty. */
    public static Optional<ProgramExecutionResult> handRefusal(Player player) {
        HelperRule rule = MathModServerConfig.helpersWork();
        if (rule.allows(KnowledgeService.get(player).knows(KnowledgeKind.EPIPHANY, WHOLE_WORK))) {
            return Optional.empty();
        }
        return Optional.of(rule == HelperRule.NEVER ? ProgramExecutionResult.failure(KEY + "never.hand") : ProgramExecutionResult.failure(KEY + "lacking_work", WHOLE_WORK_TITLE));
    }

    /** For whoever just put up a whole work with a Plotter. Nothing happens the second time. */
    public static void finishedWork(ServerPlayer player) {
        PlayerKnowledge known = KnowledgeService.get(player);
        if (player instanceof FakePlayer || known.knows(KnowledgeKind.EPIPHANY, WHOLE_WORK)) {
            return;
        }
        KnowledgeService.replace(player, known.grant(KnowledgeKind.EPIPHANY, WHOLE_WORK));
        player.sendSystemMessage(Component.translatable("knowledge.mathmod.epiphany.place", WHOLE_WORK_TITLE));
        player.sendSystemMessage(Component.translatable(KEY + "hand_earned"));
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.4F);
    }

    /**
     * Why not, or empty.
     *
     * @param experience what somebody has to have compared
     */
    public static Optional<ProgramExecutionResult> refusal(Player player, String experience) {
        HelperRule rule = MathModServerConfig.helpersWork();
        if (rule.allows(Experiments.has(player, experience))) {
            return Optional.empty();
        }
        return Optional.of(rule == HelperRule.NEVER ? ProgramExecutionResult.failure(KEY + "never." + experience)
                : ProgramExecutionResult.failure(KEY + "lacking", Component.translatable("epiphany.mathmod.experience." + experience + ".title"), Component.translatable("knowledge.mathmod.route.experience." + experience)));
    }
}
