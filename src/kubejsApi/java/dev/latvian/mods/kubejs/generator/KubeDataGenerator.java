package dev.latvian.mods.kubejs.generator;

import com.google.gson.JsonElement;
import net.minecraft.resources.ResourceLocation;

// Only what MathMod calls, written by hand so that the build needs no KubeJS. It never goes into the jar: KubeJS brings the real ones.
public interface KubeDataGenerator {
    void json(ResourceLocation file, JsonElement json);
}
