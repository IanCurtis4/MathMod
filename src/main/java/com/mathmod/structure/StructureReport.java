package com.mathmod.structure;

import com.mathmod.dimension.DimensionConstants;
import com.mathmod.dimension.DimensionConstantsServices;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.runes.RuneTier;
import com.mathmod.structure.StructureRule.Lack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Says what a structure still needs, and shows the cells that break its symmetry in the world. */
public final class StructureReport {
    private static final String KEY = "structure.mathmod.";
    /** Cells named in the chat. With these the longest answer still fits in its ten visible lines. */
    private static final int NAMED = 2;
    /** Cells marked in the world. */
    private static final int MARKED = 16;
    private static final DustParticleOptions IN_THE_WAY = new DustParticleOptions(DustParticleOptions.REDSTONE_PARTICLE_COLOR, 2.0F);

    private StructureReport() {
    }

    /** @param reached the tier of the core as it stands */
    public static void send(ServerPlayer player, BlockPos core, RuneTier reached, StructureScan.Reading reading) {
        lines(reached, reading, DimensionConstantsServices.forLevel(player.serverLevel())).forEach(player::sendSystemMessage);
        mark(player, core, reading.lacks());
    }

    /** Shows the player the cells that break the symmetry, in their places. */
    public static void mark(ServerPlayer player, BlockPos core, List<Lack> lacks) {
        for (Lack lack : lacks) {
            lack.cells().stream().limit(MARKED).forEach(mismatch -> mark(player, core, mismatch));
        }
    }

    /** @param here the dimension, which is named when it changes how far the altar goes */
    static List<Component> lines(RuneTier reached, StructureScan.Reading reading, DimensionConstants here) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(KEY + "reached", Component.translatable(reached.translationKey())));
        reading.next().ifPresent(rule -> {
            lines.add(here.rangeScale() == 1.0D
                    ? Component.translatable(KEY + "next", tier(rule), rule.radius())
                    : Component.translatable(KEY + "next_there", tier(rule), rule.radius(),
                            ProgramMessageComponents.dimension(here.dimensionId())));
            lines.addAll(lines(rule, reading.lacks()));
        });
        return lines;
    }

    /** One line for each thing that is missing, and the first cells that break the symmetry. */
    public static List<Component> lines(StructureRule rule, List<Lack> lacks) {
        List<Component> lines = new ArrayList<>();
        lacks.forEach(lack -> {
            lines.add(line(lack, rule));
            lack.cells().stream().limit(NAMED).forEach(mismatch -> lines.add(line(mismatch)));
        });
        return lines;
    }

    private static Component tier(StructureRule rule) {
        return Component.translatable(RuneTier.byLevel(rule.level()).translationKey());
    }

    private static Component line(Lack lack, StructureRule rule) {
        return switch (lack.kind()) {
            case SYMMETRY -> Component.translatable(KEY + "symmetry." + rule.symmetry().id(), lack.cells().size());
            // Rounded down, so that it never reads "16 of 16" while something is missing.
            case MASS -> Component.translatable(KEY + "mass", (int) Math.floor(lack.have()), (int) Math.ceil(lack.need()));
            case BLOCKS -> Component.translatable(KEY + "blocks",
                    name("block", BuiltInRegistries.BLOCK, Block::getName, lack.selector()), (int) lack.have(), (int) lack.need());
            case PEDESTALS -> Component.translatable(KEY + "pedestals",
                    name("item", BuiltInRegistries.ITEM, item -> item.getDescription(), lack.selector()),
                    (int) lack.have(), (int) lack.need());
        };
    }

    private static Component line(Built.Mismatch mismatch) {
        Component where = place(mismatch.cell());
        if (mismatch.found() == null) {
            return Component.translatable(KEY + "missing", block(mismatch.expected()), where);
        }
        return mismatch.expected() == null
                ? Component.translatable(KEY + "surplus", block(mismatch.found()), where)
                : Component.translatable(KEY + "swap", block(mismatch.found()), block(mismatch.expected()), where);
    }

    private static Component block(String id) {
        return name("block", BuiltInRegistries.BLOCK, Block::getName, id);
    }

    private static <T> Component name(String kind, Registry<T> registry, Function<T, Component> name, String selector) {
        if (selector.startsWith("#")) {
            return Component.translatableWithFallback(
                    "tag." + kind + "." + selector.substring(1).replace(':', '.').replace('/', '.'), selector);
        }
        return name.apply(registry.get(ResourceLocation.parse(selector)));
    }

    /** "2 east, 1 north, 3 up", in blocks from the core. */
    private static Component place(Cell cell) {
        MutableComponent place = Component.empty();
        step(place, cell.x() > 0 ? "east" : "west", cell.x());
        step(place, cell.z() > 0 ? "south" : "north", cell.z());
        step(place, "up", cell.y());
        return place;
    }

    private static void step(MutableComponent place, String direction, int blocks) {
        if (blocks != 0) {
            if (!place.getSiblings().isEmpty()) {
                place.append(", ");
            }
            place.append(Component.translatable(KEY + direction, Math.abs(blocks)));
        }
    }

    /** The block that is missing, drawn in its place, or red dust around the one that is in the way. */
    private static void mark(ServerPlayer player, BlockPos core, Built.Mismatch mismatch) {
        ServerLevel level = player.serverLevel();
        Vec3 middle = Vec3.atCenterOf(StructureScan.at(core, mismatch.cell()));
        if (mismatch.found() == null) {
            Block expected = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(mismatch.expected()));
            level.sendParticles(player, new BlockParticleOption(ParticleTypes.BLOCK_MARKER, expected.defaultBlockState()),
                    true, middle.x, middle.y, middle.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        } else {
            markWrong(player, middle);
        }
    }

    /** Red dust around something that has to change. */
    public static void markWrong(ServerPlayer player, Vec3 middle) {
        player.serverLevel().sendParticles(player, IN_THE_WAY, true, middle.x, middle.y, middle.z, 40, 0.4D, 0.4D, 0.4D, 0.0D);
    }
}
