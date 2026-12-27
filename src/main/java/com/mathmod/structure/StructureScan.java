package com.mathmod.structure;

import com.mathmod.MathMod;
import com.mathmod.block.WitnessPedestalBlockEntity;
import com.mathmod.dimension.DimensionConstantsServices;
import com.mathmod.physics.PhysicalProfiles;
import com.mathmod.program.BlockSelectors;
import com.mathmod.program.ItemSelectors;
import com.mathmod.structure.StructureRule.Lack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Reads the blocks around a core in the world. Nothing is kept, so there is nothing to go stale. */
public final class StructureScan {
    /** The ground, which structures do not look at. Neither do they look at anything without a body, such as a torch. */
    public static final TagKey<Block> GROUND = TagKey.create(Registries.BLOCK, MathMod.id("structure_ground"));
    /** What reads a structure or wires it. A comparator beside an Anchor cannot stand on all four sides. Sealed blocks are only on their way. */
    public static final TagKey<Block> WIRING = TagKey.create(Registries.BLOCK, MathMod.id("structure_wiring"));

    /**
     * How far the structure around a core gets.
     *
     * @param level the highest level that it reaches, or empty
     * @param next  the lowest level above that one, or empty
     * @param lacks what that next level still asks for
     */
    public record Reading(Optional<StructureRule> level, Optional<StructureRule> next, List<Lack> lacks) {
    }

    private StructureScan() {
    }

    public static Reading read(ServerLevel level, BlockPos core) {
        String id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(core).getBlock()).toString();
        double rangeScale = DimensionConstantsServices.forLevel(level).rangeScale();
        Map<StructureRule, List<Lack>> lacks = new LinkedHashMap<>();
        StructureRule reached = null;
        for (StructureRule written : StructureRules.of(id)) {
            StructureRule rule = written.scaled(rangeScale);
            lacks.put(rule, lacks(level, core, rule, standing(level, core, rule)));
            if (lacks.get(rule).isEmpty()) {
                reached = rule;
            }
        }
        int above = reached == null ? 0 : reached.level();
        Optional<StructureRule> next = lacks.keySet().stream().filter(rule -> rule.level() > above).findFirst();
        return new Reading(Optional.ofNullable(reached), next, next.map(lacks::get).orElse(List.of()));
    }

    /** One rule as it is in this dimension, for a core that does more than reach a level. */
    public static Optional<StructureRule> rule(ServerLevel level, String id) {
        return StructureRules.byId(id).map(rule -> rule.scaled(DimensionConstantsServices.forLevel(level).rangeScale()));
    }

    /** What stands in the area of a rule. */
    public static Built standing(ServerLevel level, BlockPos core, StructureRule rule) {
        return scan(level, core, rule.radius(), rule.height()).standing();
    }

    public static List<Lack> lacks(ServerLevel level, BlockPos core, StructureRule rule, Built built) {
        return rule.lacks(built,
                selector -> (int) built.parts().keySet().stream()
                        .filter(cell -> BlockSelectors.matches(level.getBlockState(at(core, cell)), selector)).count(),
                selector -> built.parts().keySet().stream()
                        .map(cell -> level.getBlockEntity(at(core, cell)) instanceof WitnessPedestalBlockEntity pedestal
                                ? pedestal.item() : ItemStack.EMPTY)
                        .filter(stack -> !stack.isEmpty() && ItemSelectors.matches(stack, selector))
                        .mapToInt(ItemStack::getCount).sum());
    }

    private static Built scan(ServerLevel level, BlockPos core, int radius, int height) {
        Map<Cell, Built.Part> parts = new HashMap<>();
        Map<Block, Double> masses = new HashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(core.offset(-radius, 0, -radius), core.offset(radius, height - 1, radius))) {
            if (pos.equals(core) || !level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.is(GROUND) || state.is(WIRING)) {
                continue;
            }
            double mass = masses.computeIfAbsent(state.getBlock(), block -> PhysicalProfiles.resolve(state).physicalMass());
            if (mass > 0.0D) {
                parts.put(new Cell(pos.getX() - core.getX(), pos.getY() - core.getY(), pos.getZ() - core.getZ()),
                        new Built.Part(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString(), mass));
            }
        }
        return new Built(parts);
    }

    public static BlockPos at(BlockPos core, Cell cell) {
        return core.offset(cell.x(), cell.y(), cell.z());
    }
}
