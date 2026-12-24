package com.mathmod.knowledge;

import com.mathmod.util.NamespacedId;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

public final class KnowledgeDiscoveryService {
    private KnowledgeDiscoveryService() {
    }

    /** Teaches what a manuscript would, to somebody who found it out without one. False when there is nothing new in it. */
    public static boolean find(ServerPlayer player, NamespacedId discovery) {
        PlayerKnowledge known = KnowledgeService.get(player);
        for (KnowledgeGrant grant : KnowledgeDefinitions.snapshot().discovery(discovery).map(DiscoveryDefinition::grants).orElse(List.of())) {
            known = known.grant(grant.kind(), grant.id());
        }
        return KnowledgeService.replace(player, known);
    }

    public static KnowledgeDiscovery.ReadResult read(
            ServerPlayer player,
            NamespacedId manuscriptId
    ) {
        PlayerKnowledge original = KnowledgeService.get(player);
        KnowledgeDiscovery.Evaluation evaluation =
                KnowledgeDiscovery.evaluate(original, manuscriptId);
        if (evaluation.result() == KnowledgeDiscovery.ReadResult.FIRST_READ) {
            KnowledgeService.replace(player, evaluation.knowledge());
        }
        return evaluation.result();
    }
}
