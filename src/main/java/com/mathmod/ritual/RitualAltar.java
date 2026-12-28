package com.mathmod.ritual;

import com.mathmod.block.GnomonBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.WitnessPedestalBlockEntity;
import com.mathmod.block.WitnessPedestals;
import com.mathmod.dimension.DimensionConstants;
import com.mathmod.dimension.DimensionConstantsServices;
import com.mathmod.drawing.ChalkDrawing;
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
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.StonecutterBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * What stands around a Rune Anchor for the ritual of its circle: a structure as symmetric as the figure in the circle, and
 * what answers for the ritual in it: the same catalyst on its pedestals, the chord of its note blocks, the shadow of its
 * Gnomon or the blade of its stonecutter.
 *
 * @param rule what the structure asks for, in this dimension
 * @param tier the tier of the circle, which the witnesses must reach
 */
public record RitualAltar(Ritual ritual, StructureRule rule, List<Lack> lacks, Testimony testimony, RuneTier tier) {
    /**
     * Empty for a circle without a ritual, and without its pedestals, note blocks, Gnomon or stonecutter in their places, which
     * is how an altar starts.
     */
    public static Optional<RitualAltar> read(ServerLevel level, BlockPos anchor, CircleReading circle) {
        return read(level, anchor, circle, 0);
    }

    /** The altar for the center of a network. Any catalyst serves, because only the errands are paid. */
    public static Optional<RitualAltar> network(ServerLevel level, BlockPos anchor) {
        return read(level, anchor, CircleReading.of(ChalkDrawing.EMPTY), Ritual.NETWORK, 0);
    }

    /** @param roof the layer where the solid of a Lathe already covers the structure, or 0 */
    public static Optional<RitualAltar> read(ServerLevel level, BlockPos anchor, CircleReading circle, int roof) {
        return Ritual.of(circle).flatMap(ritual -> read(level, anchor, circle, ritual, roof));
    }

    private static Optional<RitualAltar> read(ServerLevel level, BlockPos anchor, CircleReading circle, Ritual ritual, int roof) {
        return StructureScan.rule(level, ritual.rule()).flatMap(whole -> {
            StructureRule rule = ritual == Ritual.LATHE ? whole.lowered(Mould.layers(level, anchor, whole, roof)) : whole;
            Built built = StructureScan.standing(level, anchor, rule);
            // Only a circle with symbols is a proof.
            RuneTier tier = circle.found() ? ProgramTiers.requiredTier(CircleProgram.of(circle)) : RuneTier.FUNDAMENTAL;
            Optional<? extends Testimony> testimony = switch (ritual) {
                case CORRESPONDENCE, NETWORK, TRIANGULATION -> Witnesses.best(pedestals(level, anchor, built), tier.level(), ritual);
                case CHOIR -> Voices.best(noteBlocks(level, anchor, built));
                case GNOMON, SUN -> Needle.best(gnomons(level, anchor, built));
                case LATHE -> Blade.best(stonecutters(level, anchor, built));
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

    private static Set<Cell> stonecutters(ServerLevel level, BlockPos anchor, Built built) {
        return built.parts().keySet().stream()
                .filter(cell -> level.getBlockState(StructureScan.at(anchor, cell)).getBlock() instanceof StonecutterBlock).collect(Collectors.toSet());
    }

    /** An altar where nothing is missing, and the Anchor in the middle of it. */
    public record Ready(BlockPos anchor, CircleReading circle, RitualAltar altar) {
    }

    /** The altars for one ritual that this caster stands in the middle of. */
    static List<Ready> around(ServerPlayer caster, Ritual ritual) {
        if (!ritual.switched().on()) {
            return List.of();
        }
        ServerLevel level = caster.serverLevel();
        BlockPos place = caster.blockPosition();
        int reach = StructureRule.MAX_RADIUS;
        List<Ready> found = new ArrayList<>();
        for (int x = SectionPos.blockToSectionCoord(place.getX() - reach); x <= SectionPos.blockToSectionCoord(place.getX() + reach); x++) {
            for (int z = SectionPos.blockToSectionCoord(place.getZ() - reach); z <= SectionPos.blockToSectionCoord(place.getZ() + reach); z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity entity : chunk.getBlockEntities().values()) {
                    if (entity instanceof RuneAnchorBlockEntity anchor && Ritual.of(anchor.circle()).filter(ritual::equals).isPresent()) {
                        BlockPos pos = anchor.getBlockPos();
                        anchor.altar(level).filter(altar -> altar.complete() && altar.holds(pos, place))
                                .ifPresent(altar -> anchor.helped(level).ifPresent(now -> found.add(new Ready(pos, now, altar))));
                    }
                }
            }
        }
        return found;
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

    /** What it asks for and does not have yet. */
    public List<Component> lines(DimensionConstants here) {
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
