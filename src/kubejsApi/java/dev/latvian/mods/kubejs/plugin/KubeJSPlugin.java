package dev.latvian.mods.kubejs.plugin;

import dev.latvian.mods.kubejs.generator.KubeDataGenerator;
import dev.latvian.mods.kubejs.script.BindingRegistry;

// Only what MathMod calls, written by hand so that the build needs no KubeJS. It never goes into the jar: KubeJS brings the real ones.
public interface KubeJSPlugin {
    default void registerBindings(BindingRegistry bindings) {
    }

    default void generateData(KubeDataGenerator generator) {
    }
}
