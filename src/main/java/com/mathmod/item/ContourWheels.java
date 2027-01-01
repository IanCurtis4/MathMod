package com.mathmod.item;

import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Curve;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.figure.ChalkFigure.Cell;
import com.mathmod.figure.Contour;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import com.mathmod.tables.RitualSwitch;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The toothed wheel on a closed line of chalk blocks. Each touch puts one more wheel on the rim of the last one, and says how far the
 * line still is from what they draw. On the Anchor they leave that as chalk.
 */
public final class ContourWheels {
    private static final String KEY = "contour_";

    private ContourWheels() {
    }

    private static Set<Cell> chalk(Level level, BlockPos anchor) {
        Set<Cell> cells = new HashSet<>();
        for (BlockPos pos : BlockPos.betweenClosed(anchor.offset(-Contour.REACH, 0, -Contour.REACH), anchor.offset(Contour.REACH, 0, Contour.REACH))) {
            if (level.isLoaded(pos) && level.getBlockState(pos).is(ModBlocks.CHALK_GLYPH.get())) {
                cells.add(new Cell(pos.getX() - anchor.getX(), pos.getZ() - anchor.getZ()));
            }
        }
        return cells;
    }

    /** The line under the wheels that lie there, or nothing when somebody broke it since. */
    public static Optional<Contour> contour(Level level, LaidInstrument laid) {
        Cell touched = new Cell((int) laid.first().x(), (int) laid.first().z());
        Set<Cell> cells = chalk(level, laid.anchor());
        return cells.contains(touched) ? Optional.ofNullable(Contour.of(cells, touched).contour()) : Optional.empty();
    }

    /** @return false when this use is about no line of chalk blocks */
    static boolean use(Level level, Player player, ItemStack stack, LaidInstrument laid, BlockPos pos) {
        boolean lies = laid != null && laid.wheels() > 0;
        boolean onLine = level.getBlockState(pos).is(ModBlocks.CHALK_GLYPH.get());
        if (!lies && (laid != null || !onLine)) {
            return false;
        }
        if (!RitualSwitch.CONTOUR.on()) {
            player.displayClientMessage(RitualSwitch.CONTOUR.line(), true);
            return true;
        }
        if (lies && pos.equals(laid.anchor())) {
            draw(level, player, stack, laid);
            return true;
        }
        if (!onLine) {
            tell(player, "on_anchor");
            return true;
        }
        RuneAnchorBlockEntity anchor = AnchorDrawing.nearest(level, pos, 2 * Contour.REACH).filter(near -> reaches(near.getBlockPos(), pos)).orElse(null);
        if (anchor == null) {
            InstrumentItem.tell(player, "no_anchor");
            return true;
        }
        if (CipherScribe.refuses(player, anchor)) {
            return true;
        }
        Cell touched = new Cell(pos.getX() - anchor.getBlockPos().getX(), pos.getZ() - anchor.getBlockPos().getZ());
        Contour.Read read = Contour.of(chalk(level, anchor.getBlockPos()), touched);
        if (read.contour() == null) {
            stack.remove(ModDataComponents.LAID_INSTRUMENT.get());
            tell(player, read.problem().name().toLowerCase(Locale.ROOT), Contour.REACH);
            return true;
        }
        Contour contour = read.contour();
        int most = Math.min(contour.most(), Ranges.CONTOUR_WHEELS.count());
        // Another line starts again with one wheel.
        boolean same = lies && laid.anchor().equals(anchor.getBlockPos()) && contour(level, laid).filter(contour::equals).isPresent();
        int wheels = same ? Math.clamp(laid.wheels() + (player.isSecondaryUseActive() ? -1 : 1), 1, most) : 1;
        stack.set(ModDataComponents.LAID_INSTRUMENT.get(), new LaidInstrument(anchor.getBlockPos(), new Spot(touched.x(), touched.z()), wheels));
        Stroke stroke = contour.stroke(wheels, false, ChalkColor.WHITE, false);
        player.displayClientMessage(Component.translatable(InstrumentItem.KEY + KEY + (same && wheels == laid.wheels() && wheels == most ? "most" : "lies"),
                wheels, blocks(contour.error(stroke)), stroke.chalk() + price(wheels)), true);
        InstrumentItem.sound(player, SoundEvents.CALCITE_HIT, 1.2F + 0.05F * wheels);
        return true;
    }

    private static boolean reaches(BlockPos anchor, BlockPos pos) {
        return Math.abs(pos.getX() - anchor.getX()) <= Contour.REACH && Math.abs(pos.getZ() - anchor.getZ()) <= Contour.REACH;
    }

    private static int price(int wheels) {
        return wheels * Prices.BLOCKS_PER_WHEEL.count();
    }

    private static void draw(Level level, Player player, ItemStack stack, LaidInstrument laid) {
        Contour contour = contour(level, laid).orElse(null);
        if (contour == null || !(level.getBlockEntity(laid.anchor()) instanceof RuneAnchorBlockEntity anchor)) {
            stack.remove(ModDataComponents.LAID_INSTRUMENT.get());
            tell(player, "broken");
            return;
        }
        if (CipherScribe.refuses(player, anchor)) {
            return;
        }
        boolean guide = player.isSecondaryUseActive();
        ChalkItem chalk = InstrumentItem.chalk(player);
        int wheels = Math.min(laid.wheels(), Ranges.CONTOUR_WHEELS.count());
        Stroke stroke = contour.stroke(wheels, guide, chalk.color(), chalk.waxed());
        ChalkDrawing.Drawn drawn = anchor.drawing().stroke(stroke);
        int price = InstrumentItem.chalk(player, anchor, drawn, guide, price(wheels)).orElse(-1);
        if (price < 0) {
            return;
        }
        if (guide) {
            // The wheels stay, because a guide is for looking and not the end.
            InstrumentItem.tell(player, "drawn_guide");
        } else {
            stack.remove(ModDataComponents.LAID_INSTRUMENT.get());
            tell(player, "drawn", wheels, blocks(contour.error(stroke)), price);
        }
        InstrumentItem.sound(player, SoundEvents.CALCITE_PLACE, guide ? 1.6F : 1.0F);
    }

    /** What an Anchor says about wheels on wheels: how large each one is, and how far the line by hand is from them while it is there. */
    public static List<Component> describe(Level level, BlockPos anchor, ChalkDrawing drawing) {
        List<Component> lines = new ArrayList<>();
        List<Stroke> strokes = drawing.strokes().stream().filter(stroke -> !stroke.guide()).toList();
        strokes.stream().filter(Stroke.Bend.class::isInstance).map(stroke -> ((Stroke.Bend) stroke).curve()).filter(Curve.Wheels.class::isInstance).map(Curve.Wheels.class::cast)
                .forEach(wheels -> lines.add(Component.translatable(InstrumentItem.KEY + KEY + "wheels", wheels.turns().size(),
                        wheels.turns().stream().map(turn -> blocks(turn.size()) + " (" + turn.speed() + ")").collect(Collectors.joining(", ")))));
        if (strokes.stream().anyMatch(stroke -> !(stroke instanceof Stroke.Line))) {
            for (Contour contour : Contour.all(chalk(level, anchor))) {
                strokes.stream().filter(stroke -> contour.wheels(stroke).isPresent()).findFirst().ifPresent(stroke -> {
                    Spot worst = contour.worst(stroke);
                    lines.add(Component.translatable(InstrumentItem.KEY + KEY + "error", contour.wheels(stroke).get(), blocks(contour.error(stroke)), com.mathmod.figure.AnchorFigure.place(worst)));
                });
            }
        }
        return lines;
    }

    private static String blocks(double blocks) {
        return String.format(Locale.ROOT, "%.1f", blocks);
    }

    private static void tell(Player player, String message, Object... arguments) {
        InstrumentItem.tell(player, KEY + message, arguments);
    }
}
