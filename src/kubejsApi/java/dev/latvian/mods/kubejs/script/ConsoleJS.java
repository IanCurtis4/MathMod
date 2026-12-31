package dev.latvian.mods.kubejs.script;

// Only what MathMod calls, written by hand so that the build needs no KubeJS. It never goes into the jar: KubeJS brings the real ones.
public class ConsoleJS {
    public ConsoleLine error(Object message) {
        throw new AssertionError();
    }
}
