package com.mathmod.ritual;

import com.mathmod.block.GnomonBlock;
import com.mathmod.block.WitnessPedestalBlockEntity;
import com.mathmod.block.WitnessPedestals;
import com.mathmod.dimension.DimensionConstants;
import com.mathmod.dimension.DimensionConstantsServices;
import com.mathmod.drawing.CircleReading;
import com.mathmod.program.CircleProgram;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.program.ProgramTiers;
import com.mathmod.ritual.Voices.Sung;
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
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * What stands around a Rune Anchor for the ritual of its circle: a structure as symmetric as the figure in the circle, and
 * what answers for the ritual in it: the same catalyst on its pedestals, the chord of its note blocks or the shadow of its
 * Gnomon.
 *
 * @param rule what the structure asks for, in this dimension
 * @param tier the tier of the circle, which the witnesses must reach
 */
public record RitualAltar(Ritual ritual, StructureRule rule, List<Lack> lacks, Testimony testimony, RuneTier tier) {
    /**
     * Empty for a circle without a ritual, and without its pedestals, note blocks or Gnomon in their places, which is how an
     * altar starts.
     */
    public static Optional<RitualAltar> read(ServerLevel level, BlockPos anchor, CircleReading circle) {
        return Ritual.of(circle).flatMap(ritual -> read(level, anchor, circle, ritual));
    }

    private static Optional<RitualAltar> read(ServerLevel level, BlockPos anchor, CircleReading circle, Ritual ritual) {
        return StructureScan.rule(level, ritual.rule()).flatMap(rule -> {
            Built built = StructureScan.standing(level, anchor, rule);
            RuneTier tier = ProgramTiers.requiredTier(CircleProgram.of(circle));
            Optional<? extends Testimony> testimony = switch (ritual) {
                case CORRESPONDENCE, TRIANGULATION -> Witnesses.best(pedestals(level, anchor, built), tier.level(), ritual);
                case CHOIR -> Voices.best(noteBlocks(level, anchor, built));
                case GNOMON -> Needle.best(gnomons(level, anchor, built));
            };
            return testimony.map(found -> new RitualAltar(ritual, rule, StructureScan.lacks(level, anchor, rule, built), found, tier));
        });
    }

    private static Map<Cell, Held> pedestals(ServerLevel level, BlockPos anchor, Built built) {
        Map<Cell, Held> pedestals = new HashMap<>();
        for (Cell cell : built.parts().keySet()) {
            if (level.getBlockEntity(StructureScan.at(anchor, cell)) instanceof WitnessPedestalBlockEntity pedestal) {
                pedestals.put(cell, WitnessPedestals.catalyst(pedestal.item())
                        .map(catalyst -> new Held(catalyst.id(), catalyst.tier())).orElse(Held.NOTHING));
            }
        }
        return pedestals;
    }

    private static Map<Cell, Sung> noteBlocks(ServerLevel level, BlockPos anchor, Built built) {
        Map<Cell, Sung> noteBlocks = new HashMap<>();
        for (Cell cell : built.parts().keySet()) {
            BlockPos pos = StructureScan.at(anchor, cell);
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof NoteBlock) {
                noteBlocks.put(cell, new Sung(state.getValue(NoteBlock.NOTE), !level.getBlockState(pos.above()).isAir()));
            }
        }
        return noteBlocks;
    }

    private static Map<Cell, Boolean> gnomons(ServerLevel level, BlockPos anchor, Built built) {
        Map<Cell, Boolean> gnomons = new HashMap<>();
        for (Cell cell : built.parts().keySet()) {
            BlockPos pos = StructureScan.at(anchor, cell);
            if (level.getBlockState(pos).getBlock() instanceof GnomonBlock) {
                gnomons.put(cell, level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) > pos.getY() + 1);
            }
        }
        return gnomons;
    }

    /** False when a part of the area is not loaded, so that nothing there can be judged. */
    static boolean loaded(ServerLevel level, BlockPos anchor) {
        int reach = StructureRule.MAX_RADIUS;
        return level.hasChunksAt(anchor.offset(-reach, 0, -reach), anchor.offset(reach, 0, reach));
    }

    public boolean complete() {
        return lacks.isEmpty() && testimony.agree();
    }

    /** True for a place in the area of the structure around this Anchor. */
    boolean holds(BlockPos anchor, BlockPos place) {
        return Math.abs(place.getX() - anchor.getX()) <= rule.radius() && Math.abs(place.getZ() - anchor.getZ()) <= rule.radius()
                && place.getY() >= anchor.getY() && place.getY() < anchor.getY() + rule.height();
    }

    /** Tells the player what is missing, and shows it in its place. */
    public void report(ServerPlayer player, BlockPos anchor) {
        lines(DimensionConstantsServices.forLevel(player.serverLevel())).forEach(player::sendSystemMessage);
        StructureReport.mark(player, anchor, lacks);
        testimony.wrong().forEach(cell -> StructureReport.markWrong(player, Vec3.atCenterOf(StructureScan.at(anchor, cell).above())));
    }

    List<Component> lines(DimensionConstants here) {
        List<Component> lines = new ArrayList<>();
        lines.add(here.rangeScale() == 1.0D
                ? Component.translatable(ritual.key() + "needs", rule.radius())
                : Component.translatable(ritual.key() + "needs_there", rule.radius(), ProgramMessageComponents.dimension(here.dimensionId())));
        lines.addAll(StructureReport.lines(rule, lacks));
        if (testimony instanceof Voices voices) {
            lines.addAll(HarmonicChoir.lines(voices));
        } else if (!testimony.agree()) {
            lines.add(testimony instanceof Needle ? Component.translatable(ritual.key() + "covered")
                    : Component.translatable(ritual.key() + "witnesses", Component.translatable(tier.translationKey()),
                            testimony.cells().size() - testimony.wrong().size(), testimony.cells().size()));
        }
        return lines;
    }
}
