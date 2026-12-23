package com.mathmod.structure;

import com.mathmod.MathMod;
import com.mathmod.block.WitnessPedestalBlockEntity;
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
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Reads the blocks around a core in the world. Nothing is kept, so there is nothing to go stale. */
public final class StructureScan {
    /** The ground, which structures do not look at. Neither do they look at anything without a body, such as a torch. */
    public static final TagKey<Block> GROUND = TagKey.create(Registries.BLOCK, MathMod.id("structure_ground"));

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
        StructureRule reached = null;
        List<StructureRule> rules = StructureRules.of(id);
        for (StructureRule rule : rules) {
            if (lacks(level, core, rule).isEmpty()) {
                reached = rule;
            }
        }
        int above = reached == null ? 0 : reached.level();
        Optional<StructureRule> next = rules.stream().filter(rule -> rule.level() > above).findFirst();
        return new Reading(Optional.ofNullable(reached), next, next.map(rule -> lacks(level, core, rule)).orElse(List.of()));
    }

    private static List<Lack> lacks(ServerLevel level, BlockPos core, StructureRule rule) {
        Built built = scan(level, core, rule.radius(), rule.height()).standing();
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
        for (BlockPos pos : BlockPos.betweenClosed(core.offset(-radius, 0, -radius), core.offset(radius, height - 1, radius))) {
            if (pos.equals(core) || !level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.is(GROUND)) {
                continue;
            }
            double mass = PhysicalProfiles.resolve(state).physicalMass();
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
