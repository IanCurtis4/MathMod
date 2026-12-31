package com.mathmod.item;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.WrittenCipher;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Sign;
import com.mathmod.knowledge.KnowledgePolicy;
import com.mathmod.knowledge.KnowledgeRequirement;
import com.mathmod.knowledge.KnowledgeService;
import com.mathmod.program.CipherValues;
import com.mathmod.program.CircleProgram;
import com.mathmod.program.CustomSpellWorkspace;
import com.mathmod.program.PlayerProgramCosts;
import com.mathmod.program.ProgramResources;
import com.mathmod.program.ProgramStorage;
import com.mathmod.program.ProgramTiers;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.RuneTier;
import com.mathmod.runes.ValidationResult;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;
import com.mathmod.tables.TurnedOffRunes;

/**
 * A Cipher that goes along with its owner. The talisman casts it around the caster, and keeps its own rules: the runes that the
 * player knows, the tier of the place where it is inscribed, the budget of its proofs, the rest after a cast and its materials.
 */
public final class CipherTalisman {
    private CipherTalisman() {
    }

    /** What the talisman would cast. The caster stands where the Anchor would. */
    public static ProgramGraph graph(Cipher cipher) {
        ProgramGraph circle = CircleProgram.of(cipher.reading(false));
        return new ProgramGraph(circle.nodes(), circle.edges(), circle.outputNodeId(), CustomSpellWorkspace.CUSTOM_BUDGET);
    }

    /** Why it cannot go on a talisman, wherever that is inscribed. The client asks the same, to say it before. */
    public static Optional<Component> refusal(Player player, Cipher cipher) {
        if (!cipher.reading(false).luck().sure()) {
            return Optional.of(text("luck"));
        }
        if (needsPlace(cipher.reading(false))) {
            return Optional.of(text("place"));
        }
        ProgramGraph graph = graph(cipher);
        Optional<KnowledgeRequirement> missing = graph.nodes().stream().flatMap(node -> KnowledgePolicy.requirementForRune(node.runeId()).stream())
                .filter(requirement -> !requirement.isSatisfiedBy(KnowledgeService.get(player))).findFirst();
        if (missing.isPresent()) {
            return Optional.of(Component.translatable("knowledge.mathmod.construction.locked", Component.translatable(missing.get().titleTranslationKey())));
        }
        Optional<Component> off = TurnedOffRunes.warning(graph);
        if (off.isPresent()) {
            return off;
        }
        ValidationResult result = ProgramStorage.validateExecutable(graph);
        return result.valid() ? Optional.empty() : Optional.of(text("budget", result.budgetUsed(), graph.budgetLimit()));
    }

    /** True for what an Anchor gives: a signal, a note, a count at the moment, a point that a place knows by name, a place for sealed blocks, or a Gnomon. */
    private static boolean needsPlace(CircleReading circle) {
        return !circle.found() || circle.notice().isPresent() || CipherValues.has(circle) || circle.phrases().stream().anyMatch(phrase ->
                phrase.kind() == Phrase.Kind.MEASURE || phrase.kind() == Phrase.Kind.PUSH && phrase.where() == Sign.TOWARD || phrase.carriesSealed() || phrase.sealsBlocks() || phrase.carriesSun());
    }

    /** Copies what is written on an Anchor, with what is chosen in its gaps, for whoever knows it. */
    static void copy(ServerPlayer player, ItemStack talisman, RuneAnchorBlockEntity anchor) {
        Cipher cipher = anchor.written().flatMap(WrittenCipher::cipher).orElse(null);
        if (cipher == null || anchor.hides(player)) {
            player.displayClientMessage(anchor.cipherLine(player), true);
            return;
        }
        if (anchor.missingPixel().isPresent()) {
            CipherScribe.say(player, anchor);
            return;
        }
        Component refusal = refusal(player, cipher).orElseGet(() -> {
            RuneTier required = ProgramTiers.requiredTier(graph(cipher));
            return required.level() <= ProgramTiers.IN_HAND.level() ? null
                    : Component.translatable("block.mathmod.demonstration_table.required", Component.translatable(required.translationKey()));
        });
        if (refusal != null) {
            player.displayClientMessage(refusal, true);
            return;
        }
        inscribe(player, talisman, cipher);
        player.displayClientMessage(text("copied", cipher.name()), true);
    }

    /** @return whether the talisman took it. Materials that were chosen for the same proof stay. */
    public static ValidationResult inscribe(Player player, ItemStack talisman, Cipher cipher) {
        ProgramGraph graph = graph(cipher);
        ValidationResult result = ProgramStorage.saveValidated(talisman, graph, cipher.name());
        if (result.valid() && ProgramResources.get(talisman).equals(ProgramResources.recommendedFor(graph))) {
            ProgramResources.set(talisman, PlayerProgramCosts.recommendedFor(player, graph));
        }
        return result;
    }

    private static Component text(String name, Object... arguments) {
        return Component.translatable("cipher.mathmod.talisman." + name, arguments);
    }
}
