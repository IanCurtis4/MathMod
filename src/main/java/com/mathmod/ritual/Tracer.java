package com.mathmod.ritual;

import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.TracerCrankBlock;
import com.mathmod.block.TracerPieceBlock;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Curve;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Machine;
import com.mathmod.drawing.Machine.Row;
import com.mathmod.drawing.Stroke;
import com.mathmod.item.ChalkItem;
import com.mathmod.item.InstrumentItem;
import com.mathmod.knowledge.Experiments;
import com.mathmod.registry.ModBlocks;
import com.mathmod.tables.Ranges;
import com.mathmod.tables.RitualSwitch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * A machine beside a drawing. One crank turns all its rows, and together they carry the chalk. No curve is chosen here: what comes
 * out is only what the pieces do. {@link Machine} does the counting, and here it is read out of blocks and put into words.
 */
public final class Tracer {
    public static final String KEY = "ritual.mathmod.tracer.";
    private static final Map<Row, Direction> WAYS = Map.of(Row.NORTH, Direction.NORTH, Row.EAST, Direction.EAST, Row.SOUTH, Direction.SOUTH, Row.WEST, Direction.WEST, Row.UP, Direction.UP);

    private Tracer() {
    }

    // ---- out of blocks

    public static Machine read(Level level, BlockPos crank) {
        Map<Row, List<Machine.Piece>> rows = new EnumMap<>(Row.class);
        WAYS.forEach((row, way) -> {
            List<Machine.Piece> pieces = new ArrayList<>();
            BlockPos.MutableBlockPos pos = crank.mutable().move(way);
            while (pieces.size() < Ranges.TRACER_ROW.count() && level.isLoaded(pos)) {
                BlockState state = level.getBlockState(pos);
                Machine.Piece piece = state.getBlock() instanceof TracerPieceBlock block ? block.piece(level, pos, state).orElse(null) : null;
                if (piece == null) {
                    break;
                }
                pieces.add(piece);
                pos.move(way);
            }
            rows.put(row, pieces);
        });
        return new Machine(level.getBlockState(crank).getValue(TracerCrankBlock.BOTH), rows);
    }

    /** The crank that turns a piece, or the crank itself. */
    public static Optional<BlockPos> crank(Level level, BlockPos piece) {
        if (level.getBlockState(piece).is(ModBlocks.TRACER_CRANK.get())) {
            return Optional.of(piece.immutable());
        }
        if (level.getBlockState(piece).getBlock() instanceof TracerPieceBlock) {
            for (Direction way : WAYS.values()) {
                BlockPos.MutableBlockPos pos = piece.mutable();
                for (int i = 0; i < Ranges.TRACER_ROW.count(); i++) {
                    BlockState state = level.getBlockState(pos.move(way.getOpposite()));
                    if (state.is(ModBlocks.TRACER_CRANK.get())) {
                        return Optional.of(pos.immutable());
                    }
                    if (!(state.getBlock() instanceof TracerPieceBlock)) {
                        break;
                    }
                }
            }
        }
        return Optional.empty();
    }

    /** The Anchor that it draws around: the nearest one on its floor. */
    public static Optional<RuneAnchorBlockEntity> anchor(Level level, BlockPos crank) {
        return AnchorDrawing.nearest(level, crank, Ranges.TRACER_REACH.count());
    }

    // ---- drawing

    /** With the chalk in the hand, on its crank. */
    public static void turn(ServerPlayer player, BlockPos crank, boolean guide) {
        if (!player.getAbilities().mayBuild || !player.level().mayInteract(player, crank)) {
            return;
        }
        RuneAnchorBlockEntity anchor = anchor(player.level(), crank).orElse(null);
        if (anchor == null) {
            tell(player, "no_anchor", Ranges.TRACER_REACH.count());
            return;
        }
        Machine machine = read(player.level(), crank);
        if (trace(player, anchor, machine, guide) && !guide) {
            Experiments.note(player, machine);
        }
    }

    /** @return true when it drew something */
    public static boolean trace(ServerPlayer player, RuneAnchorBlockEntity anchor, Machine machine, boolean guide) {
        if (!RitualSwitch.TRACER.on()) {
            player.displayClientMessage(RitualSwitch.TRACER.line(), true);
            return false;
        }
        ChalkItem chalk = InstrumentItem.chalk(player);
        Stroke stroke = machine.stroke(guide, chalk.color(), chalk.waxed()).orElse(null);
        if (stroke == null) {
            tell(player, trouble(machine), ChalkDrawing.UNITS);
            return false;
        }
        if (DrawnPixels.cells(stroke).stream().map(cell -> anchor.getBlockPos().offset(cell.x(), 0, cell.z())).anyMatch(pos -> crank(player.level(), pos).isPresent())) {
            tell(player, "in_the_way");
            return false;
        }
        int price = InstrumentItem.chalk(player, anchor, anchor.drawing().stroke(stroke), guide).orElse(-1);
        if (price < 0) {
            return false;
        }
        if (guide) {
            player.displayClientMessage(Component.translatable("item.mathmod.instrument.drawn_guide"), true);
        } else {
            tell(player, stroke instanceof Stroke.Line ? "drew_line" : stroke instanceof Stroke.Circle ? "drew_circle" : stroke instanceof Stroke.Bend bend && bend.curve().trace().reaches() ? "drew_reach" : "drew_path", price);
        }
        player.level().playSound(null, anchor.getBlockPos(), SoundEvents.CALCITE_PLACE, SoundSource.PLAYERS, 0.8F, guide ? 1.6F : 0.8F);
        return true;
    }

    private static String trouble(Machine machine) {
        return machine.isEmpty() ? "empty" : !machine.way().starts() ? "outside" : machine.way().turns() > Curve.Traced.MOST_TURNS ? "bends" : "stands";
    }

    // ---- in words

    /** What each row does, and what would come of it. */
    public static List<Component> describe(ServerPlayer player, BlockPos crank) {
        Machine machine = read(player.level(), crank);
        List<Component> lines = new ArrayList<>(words(machine));
        if (!RitualSwitch.TRACER.on()) {
            lines.addFirst(RitualSwitch.TRACER.line());
        }
        Stroke stroke = machine.stroke(false, ChalkColor.WHITE, false).orElse(null);
        lines.add(stroke == null ? Component.translatable(KEY + trouble(machine), ChalkDrawing.UNITS) : Component.translatable(KEY + "would", stroke.chalk()));
        if (anchor(player.level(), crank).isEmpty()) {
            lines.add(Component.translatable(KEY + "no_anchor", Ranges.TRACER_REACH.count()));
        }
        return lines;
    }

    /** One line for the crank, and one for each row. Nobody writes these: they are only there to be read. */
    public static List<Component> words(Machine machine) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(KEY + (machine.both() ? "both" : "ahead")));
        machine.rows().forEach((row, pieces) -> {
            MutableComponent said = Component.empty();
            for (Machine.Piece piece : pieces) {
                said = said.getSiblings().isEmpty() ? said.append(words(piece)) : said.append(Component.translatable(KEY + "pushed_by", words(piece)));
            }
            lines.add(Component.translatable(KEY + "row", Component.translatable(KEY + "row." + row.name().toLowerCase(Locale.ROOT)), said));
        });
        return lines;
    }

    public static Component words(Machine.Piece piece) {
        return switch (piece) {
            case Machine.Wheel wheel -> Component.translatable(KEY + "wheel", wheel.hole(), Component.translatable(KEY + "side." + Row.values()[wheel.side()].name().toLowerCase(Locale.ROOT)));
            case Machine.Plate plate -> Component.translatable(KEY + (plate.tied() ? "plate_tied" : "plate"), plate.notch());
            case Machine.Cam cam -> Component.translatable(KEY + "cam", heights(cam.heights()));
        };
    }

    public static String heights(List<Integer> heights) {
        return heights.stream().map(String::valueOf).collect(Collectors.joining(" "));
    }

    private static void tell(Player player, String message, Object... arguments) {
        player.displayClientMessage(Component.translatable(KEY + message, arguments), true);
    }
}
