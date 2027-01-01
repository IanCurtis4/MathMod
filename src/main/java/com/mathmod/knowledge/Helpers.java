package com.mathmod.knowledge;

import com.mathmod.acquisition.HelperRule;
import com.mathmod.acquisition.MathModServerConfig;
import com.mathmod.program.ProgramExecutionResult;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;

/** Whether the server lets somebody use what saves work. What a player has learned stays, whatever the server says. */
public final class Helpers {
    private static final String KEY = "helper.mathmod.";
    /** What a Plotter asks for: one form in two sizes. */
    public static final String SCALE = "scale";
    /** What a pocket Tracer asks for: one machine with one notch changed. */
    public static final String MOTION = "motion";

    private Helpers() {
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
