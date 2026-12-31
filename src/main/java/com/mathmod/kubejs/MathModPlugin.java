package com.mathmod.kubejs;

import com.mathmod.MathMod;
import com.mathmod.program.ProgramPresets;
import com.mathmod.runes.MathModRuneBootstrap;
import com.mathmod.runes.RuneDefinition;
import dev.latvian.mods.kubejs.generator.KubeDataGenerator;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.script.BindingRegistry;
import dev.latvian.mods.kubejs.script.ScriptType;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;

import java.util.Collection;
import java.util.List;

/** What KubeJS asks of the mod, named in {@code kubejs.plugins.txt}. Without KubeJS nobody loads this class. */
public final class MathModPlugin implements KubeJSPlugin {
    @Override
    public void registerBindings(BindingRegistry bindings) {
        if (bindings.type() == ScriptType.CLIENT) {
            return;
        }
        // Before the scripts, so that a wrong rune is told at the line that names it.
        MathModRuneBootstrap.bootstrap();
        bindings.add("MathMod", MathModKubeJS.class);
        if (bindings.type() == ScriptType.SERVER) {
            MathModKubeJS.open(new PackFiles(ModList.get().getModFileById(MathMod.MOD_ID).getFile().findResource("data", "mathmod", "mathmod"),
                    MathModPlugin::named, message -> ScriptType.SERVER.console.error("MathMod: " + message)));
        }
    }

    /** After the server scripts ran, and before the game reads the files. */
    @Override
    public void generateData(KubeDataGenerator generator) {
        MathModKubeJS.close().forEach((file, json) -> generator.json(ResourceLocation.parse(file), json));
    }

    private static Collection<String> named(String folder) {
        return switch (folder) {
            case "runes" -> MathModRuneBootstrap.declared().definitions().stream().map(RuneDefinition::id).toList();
            case "theorems" -> ProgramPresets.ofTheMod().stream().map(theorem -> theorem.id()).toList();
            default -> List.of();
        };
    }
}
