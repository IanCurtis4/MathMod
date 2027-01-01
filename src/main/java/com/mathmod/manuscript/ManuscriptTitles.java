package com.mathmod.manuscript;

import com.mathmod.knowledge.DiscoveryDefinition;
import com.mathmod.knowledge.KnowledgeDefinitions;
import com.mathmod.util.NamespacedId;

import java.util.Map;
import java.util.Optional;

/** What a manuscript is called. Only the server reads the files of manuscripts, so a client knows the titles that the server told. */
public final class ManuscriptTitles {
    private static volatile Map<NamespacedId, String> told = Map.of();

    private ManuscriptTitles() {
    }

    /** From the server, on login and after the data is loaded again. */
    public static void tell(Map<NamespacedId, String> titles) {
        told = Map.copyOf(titles);
    }

    public static void forget() {
        told = Map.of();
    }

    /** The translation key of the title, or empty for a manuscript that nothing describes. */
    public static Optional<String> of(NamespacedId manuscript) {
        return Optional.ofNullable(told.get(manuscript))
                .or(() -> ManuscriptDefinitions.manuscript(manuscript).map(ManuscriptDefinition::titleTranslationKey))
                .or(() -> KnowledgeDefinitions.discoveryForManuscript(manuscript).map(DiscoveryDefinition::titleTranslationKey));
    }
}
