package dev.latvian.mods.kubejs.script;

// Only what MathMod calls, written by hand so that the build needs no KubeJS. It never goes into the jar: KubeJS brings the real ones.
public final class BindingRegistry {
    public ScriptType type() {
        throw new AssertionError();
    }

    public void add(String name, Object value) {
        throw new AssertionError();
    }
}
