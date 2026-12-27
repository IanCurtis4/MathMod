package com.mathmod.runes;

import com.mathmod.kubejs.KubeJsCompat;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

public final class MathModRuneBootstrap {
    /** What the mod and the startup scripts say. The files of a pack go over a copy of this. */
    private static final RuneRegistry DECLARED = new RuneRegistry();
    private static final RuneRegistry REGISTRY = new RuneRegistry();
    private static boolean bootstrapped;

    private MathModRuneBootstrap() {
    }

    public static synchronized void bootstrap() {
        if (bootstrapped) {
            return;
        }
        BuiltInRunes.registerAll(DECLARED);
        KubeJsCompat.createApi(DECLARED);
        publish(DECLARED.definitions());
        bootstrapped = true;
    }

    /** The runes in force. Only {@link #publish} changes them. */
    public static RuneRegistry registry() {
        return REGISTRY;
    }

    public static RuneRegistry declared() {
        return DECLARED;
    }

    public static synchronized boolean ready() {
        return bootstrapped;
    }

    /** Puts these runes in force, all at once. */
    public static void publish(Collection<RuneDefinition> runes) {
        Map<String, RuneDefinition> all = new LinkedHashMap<>();
        runes.forEach(rune -> all.put(rune.id(), rune));
        REGISTRY.publishComplete(all);
    }
}
