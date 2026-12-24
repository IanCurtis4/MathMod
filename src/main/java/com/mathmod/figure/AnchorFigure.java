package com.mathmod.figure;

import com.mathmod.block.ChalkGlyphBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.DrawnFigures;
import com.mathmod.drawing.Spot;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.program.ProgramStorage;
import com.mathmod.registry.ModBlocks;
import com.mathmod.runes.ProgramGraph;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Reads the chalk figure at the height of an Anchor, and says in words what it is or what it lacks. */
public final class AnchorFigure {
    /** Looks a little past the largest figure, so that a corner drawn too far is named instead of missed. */
    private static final int REACH = ChalkFigure.MAX_RADIUS + 3;
    private static final String KEY = "block.mathmod.rune_anchor.figure.";

    private AnchorFigure() {
    }

    /** A figure drawn with ruler and compass is exact, so it goes before one made of chalk blocks. The smallest one counts. */
    public static ChalkFigure.Reading read(ServerLevel level, BlockPos anchor) {
        if (level.getBlockEntity(anchor) instanceof RuneAnchorBlockEntity entity) {
            List<DrawnFigures.Figure> figures = DrawnFigures.figures(entity.drawing(), Spot.CENTER);
            if (!figures.isEmpty()) {
                DrawnFigures.Figure figure = figures.getLast();
                return new ChalkFigure.Reading(new ChalkFigure(figure.corners(), figure.step(), figure.radius()), null, null);
            }
        }
        return readBlocks(level, anchor);
    }

    private static ChalkFigure.Reading readBlocks(ServerLevel level, BlockPos anchor) {
        Set<ChalkFigure.Cell> drawn = new HashSet<>();
        Set<ChalkFigure.Cell> corners = new HashSet<>();
        for (int x = -REACH; x <= REACH; x++) {
            for (int z = -REACH; z <= REACH; z++) {
                BlockPos pos = anchor.offset(x, 0, z);
                if (!level.hasChunkAt(pos)) {
                    continue;
                }
                BlockState state = level.getBlockState(pos);
                if (state.is(ModBlocks.CHALK_GLYPH.get())) {
                    ChalkFigure.Cell cell = new ChalkFigure.Cell(x, z);
                    drawn.add(cell);
                    if (state.getValue(ChalkGlyphBlock.CORNER)) {
                        corners.add(cell);
                    }
                }
            }
        }
        return ChalkFigure.read(drawn, corners);
    }

    public static boolean usedBy(ProgramGraph graph) {
        return graph.nodes().stream().anyMatch(node -> ProgramStorage.definition(node.runeId())
                .filter(rune -> rune.executorKey().equals("figure_turn") || rune.executorKey().equals("figure_radius"))
                .isPresent());
    }

    /** The figure and what it gives the proof, or what is wrong with the drawing. */
    public static Component describe(ChalkFigure.Reading reading) {
        if (!reading.found()) {
            return Component.translatable(problemKey(reading.problem()), problemArguments(reading));
        }
        ChalkFigure figure = reading.figure();
        return Component.translatable(KEY + (figure.step() == 1 ? "polygon" : "star"), figure.corners(),
                ProgramMessageComponents.number(Math.round(figure.radius() * 10.0D) / 10.0D), figure.step(), figure.corners());
    }

    public static String problemKey(ChalkFigure.Problem problem) {
        return KEY + problem.name().toLowerCase(Locale.ROOT);
    }

    public static Object[] problemArguments(ChalkFigure.Reading reading) {
        return reading.where() == null ? new Object[0] : new Object[]{place(reading.where())};
    }

    /** Shows the player the block that spoils the drawing. */
    public static void pointAt(ServerPlayer player, BlockPos anchor, ChalkFigure.Reading reading) {
        if (reading.where() != null) {
            player.serverLevel().sendParticles(player, ParticleTypes.END_ROD, true,
                    anchor.getX() + reading.where().x() + 0.5D, anchor.getY() + 0.6D, anchor.getZ() + reading.where().z() + 0.5D,
                    16, 0.05D, 0.3D, 0.05D, 0.0D);
        }
    }

    /** A spot of a drawing, in whole blocks from the Anchor. */
    public static Component place(Spot spot) {
        return spot.same(Spot.CENTER) ? Component.translatable(KEY + "middle")
                : place(new ChalkFigure.Cell((int) Math.round(spot.x()), (int) Math.round(spot.z())));
    }

    private static Component place(ChalkFigure.Cell cell) {
        MutableComponent place = Component.empty();
        if (cell.x() != 0) {
            place.append(Component.translatable(KEY + (cell.x() > 0 ? "east" : "west"), Math.abs(cell.x())));
        }
        if (cell.x() != 0 && cell.z() != 0) {
            place.append(", ");
        }
        if (cell.z() != 0) {
            place.append(Component.translatable(KEY + (cell.z() > 0 ? "south" : "north"), Math.abs(cell.z())));
        }
        return place;
    }
}
