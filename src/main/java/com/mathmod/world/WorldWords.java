package com.mathmod.world;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.solid.WorldCube;
import com.mathmod.solid.WorldFormula;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** What a cube with a world in it says about it. */
public final class WorldWords {
    private WorldWords() {
    }

    public static Component problem(WorldCube.Problem problem) {
        return Component.translatable(OwnWorlds.KEY + "problem." + problem.name().toLowerCase(Locale.ROOT));
    }

    public static Component line(WorldCube cube) {
        if (cube.rooms() != null) {
            return Component.translatable(OwnWorlds.KEY + "rooms", cube.rooms().count());
        }
        WorldFormula formula = cube.formula();
        return Component.translatable(OwnWorlds.KEY + (formula.ground() ? "ground" : "volume"), formula.waves().size());
    }

    public static List<Component> describe(ServerLevel level, RuneAnchorBlockEntity anchor) {
        WorldCube.Found found = anchor.world().orElseThrow();
        if (found.said() == null) {
            return List.of(problem(found.problem()));
        }
        WorldCube cube = found.said();
        List<Component> lines = new ArrayList<>();
        lines.add(line(cube));
        if (cube.rooms() != null) {
            int[] corners = cube.rooms().corners();
            lines.add(corners[0] == corners[1] ? Component.translatable(OwnWorlds.KEY + "corners", corners[0]) : Component.translatable(OwnWorlds.KEY + "corners_mixed", corners[0], corners[1]));
        }
        if (cube.formula().parts() > 1 && !cube.formula().waves().isEmpty()) {
            lines.add(Component.translatable(OwnWorlds.KEY + "copies", cube.formula().parts()));
        }
        Component block = cube.block().isEmpty() ? Blocks.STONE.getName() : BuiltInRegistries.BLOCK.get(ResourceLocation.parse(cube.block())).getName();
        lines.add(Component.translatable(OwnWorlds.KEY + (cube.ore() ? "made_of_ore" : "made_of"), block));
        lines.add(Component.translatable(OwnWorlds.KEY + "sky." + (cube.sky().isEmpty() ? "goes_on" : cube.sky())));
        lines.add(Component.translatable(OwnWorlds.KEY + "life." + (cube.life() == null ? "nobody" : cube.life().id())));
        if (cube.law() != WorldCube.USUAL_LAW) {
            lines.add(Component.translatable(OwnWorlds.KEY + "law", ProgramMessageComponents.number(cube.law() / (double) WorldCube.USUAL_LAW)));
        }
        if (cube.rooms() == null) {
            lines.add(Component.translatable(OwnWorlds.KEY + (cube.around() ? "around" : "wall")));
        }
        lines.add(OwnWorlds.known(level, anchor, cube) ? Component.translatable(OwnWorlds.KEY + "known") : Component.translatable(OwnWorlds.KEY + "price", OwnWorlds.price(cube)));
        return lines;
    }
}
