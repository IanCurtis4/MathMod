package com.mathmod.ritual;

import com.mathmod.block.WitnessPedestalBlockEntity;
import com.mathmod.block.WitnessPedestals;
import com.mathmod.dimension.DimensionConstants;
import com.mathmod.dimension.DimensionConstantsServices;
import com.mathmod.drawing.CircleReading;
import com.mathmod.program.CircleProgram;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.program.ProgramTiers;
import com.mathmod.ritual.Witnesses.Held;
import com.mathmod.runes.RuneTier;
import com.mathmod.structure.Built;
import com.mathmod.structure.Cell;
import com.mathmod.structure.StructureReport;
import com.mathmod.structure.StructureRule;
import com.mathmod.structure.StructureRule.Lack;
import com.mathmod.structure.StructureScan;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * What stands around a Rune Anchor for the ritual of its circle: a structure as symmetric as the figure in the circle, and
 * the same catalyst on its pedestals.
 *
 * @param rule what the structure asks for, in this dimension
 * @param tier the tier of the circle, which the witnesses must reach
 */
public record RitualAltar(Ritual ritual, StructureRule rule, List<Lack> lacks, Witnesses witnesses, RuneTier tier) {
    /** Empty for a circle without a ritual, and without its pedestals in their places, which is how an altar starts. */
    public static Optional<RitualAltar> read(ServerLevel level, BlockPos anchor, CircleReading circle) {
        return Ritual.of(circle).flatMap(ritual -> read(level, anchor, circle, ritual));
    }

    private static Optional<RitualAltar> read(ServerLevel level, BlockPos anchor, CircleReading circle, Ritual ritual) {
        return StructureScan.rule(level, ritual.rule()).flatMap(rule -> {
            Built built = StructureScan.standing(level, anchor, rule);
            Map<Cell, Held> pedestals = new HashMap<>();
            for (Cell cell : built.parts().keySet()) {
                if (level.getBlockEntity(StructureScan.at(anchor, cell)) instanceof WitnessPedestalBlockEntity pedestal) {
                    pedestals.put(cell, WitnessPedestals.catalyst(pedestal.item())
                            .map(catalyst -> new Held(catalyst.id(), catalyst.tier())).orElse(Held.NOTHING));
                }
            }
            RuneTier tier = ProgramTiers.requiredTier(CircleProgram.of(circle));
            return Witnesses.best(pedestals, tier.level(), ritual)
                    .map(witnesses -> new RitualAltar(ritual, rule, StructureScan.lacks(level, anchor, rule, built), witnesses, tier));
        });
    }

    /** False when a part of the area is not loaded, so that nothing there can be judged. */
    static boolean loaded(ServerLevel level, BlockPos anchor) {
        int reach = StructureRule.MAX_RADIUS;
        return level.hasChunksAt(anchor.offset(-reach, 0, -reach), anchor.offset(reach, 0, reach));
    }

    public boolean complete() {
        return lacks.isEmpty() && witnesses.agree();
    }

    /** Tells the player what is missing, and shows it in its place. */
    public void report(ServerPlayer player, BlockPos anchor) {
        lines(DimensionConstantsServices.forLevel(player.serverLevel())).forEach(player::sendSystemMessage);
        StructureReport.mark(player, anchor, lacks);
        witnesses.wrong().forEach(cell -> StructureReport.markWrong(player, Vec3.atCenterOf(StructureScan.at(anchor, cell).above())));
    }

    List<Component> lines(DimensionConstants here) {
        List<Component> lines = new ArrayList<>();
        lines.add(here.rangeScale() == 1.0D
                ? Component.translatable(ritual.key() + "needs", rule.radius())
                : Component.translatable(ritual.key() + "needs_there", rule.radius(), ProgramMessageComponents.dimension(here.dimensionId())));
        lines.addAll(StructureReport.lines(rule, lacks));
        if (!witnesses.agree()) {
            lines.add(Component.translatable(ritual.key() + "witnesses", Component.translatable(tier.translationKey()),
                    witnesses.cells().size() - witnesses.wrong().size(), witnesses.cells().size()));
        }
        return lines;
    }
}
