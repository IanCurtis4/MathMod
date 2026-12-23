package com.mathmod.ritual;

import com.mathmod.block.WitnessPedestalBlockEntity;
import com.mathmod.block.WitnessPedestals;
import com.mathmod.dimension.DimensionConstants;
import com.mathmod.dimension.DimensionConstantsServices;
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
 * The Altar of Correspondence as it stands around a Rune Anchor: a structure with four equal sides, and the same catalyst
 * on four pedestals.
 *
 * @param rule what the structure asks for, in this dimension
 * @param tier the tier of the circle, which the witnesses must reach
 */
public record CorrespondenceAltar(StructureRule rule, List<Lack> lacks, Witnesses witnesses, RuneTier tier) {
    public static final String RULE = "mathmod:correspondence";
    static final String KEY = "ritual.mathmod.correspondence.";

    /** Empty without four pedestals at quarter turns, which is how an altar starts. */
    public static Optional<CorrespondenceAltar> read(ServerLevel level, BlockPos anchor, KeptCircle circle) {
        return StructureScan.rule(level, RULE).flatMap(rule -> {
            Built built = StructureScan.standing(level, anchor, rule);
            Map<Cell, Held> pedestals = new HashMap<>();
            for (Cell cell : built.parts().keySet()) {
                if (level.getBlockEntity(StructureScan.at(anchor, cell)) instanceof WitnessPedestalBlockEntity pedestal) {
                    pedestals.put(cell, WitnessPedestals.catalyst(pedestal.item())
                            .map(catalyst -> new Held(catalyst.id(), catalyst.tier())).orElse(Held.NOTHING));
                }
            }
            RuneTier tier = ProgramTiers.requiredTier(CircleProgram.of(circle.reading()));
            return Witnesses.best(pedestals, tier.level())
                    .map(witnesses -> new CorrespondenceAltar(rule, StructureScan.lacks(level, anchor, rule, built), witnesses, tier));
        });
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
                ? Component.translatable(KEY + "needs", rule.radius())
                : Component.translatable(KEY + "needs_there", rule.radius(), ProgramMessageComponents.dimension(here.dimensionId())));
        lines.addAll(StructureReport.lines(rule, lacks));
        if (!witnesses.agree()) {
            lines.add(Component.translatable(KEY + "witnesses", Component.translatable(tier.translationKey()),
                    Witnesses.COUNT - witnesses.wrong().size(), Witnesses.COUNT));
        }
        return lines;
    }
}
