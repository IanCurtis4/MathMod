package com.mathmod.scene;

import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.RitualSheetBlockEntity;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkPlan;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Formula;
import com.mathmod.drawing.FormulaEdits;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Spot;
import com.mathmod.item.Matters;
import com.mathmod.item.CipherScribe;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/**
 * What a player changes in a drawing from its screen. Dots change at once and for free. Another symbol or another reach only
 * becomes a golden guide, which chalk has to trace. A sheet has no floor to guide on, so only its dots change.
 */
public final class RitualEdits {
    private static final String KEY = "screen.mathmod.ritual_scene.";

    private RitualEdits() {
    }

    /** Asks for a symbol on a corner. The one that is there already, with its dots, takes back what was planned. */
    public static void mark(ServerPlayer player, BlockPos pos, Mark wanted) {
        if (!mayChange(player, pos)) {
            return;
        }
        switch (player.serverLevel().getBlockEntity(pos)) {
            case RuneAnchorBlockEntity anchor when CipherScribe.refuses(player, anchor) -> {
                return;
            }
            case RuneAnchorBlockEntity anchor when !anchor.hasProgram() && anchor.hand().isPresent() -> byHand(player, anchor, anchor.hand().get().real(wanted));
            case RuneAnchorBlockEntity anchor when !anchor.hasProgram() -> onFloor(player, anchor, wanted);
            case RitualSheetBlockEntity sheet -> dotted(sheet.drawing(), wanted).ifPresent(sheet::copy);
            case null, default -> {
                return;
            }
        }
        RitualScenes.send(player, pos, false);
    }

    /** A guide shows where ruler and compass go, so on lines of blocks only the dots change from here. */
    private static void byHand(ServerPlayer player, RuneAnchorBlockEntity anchor, Mark wanted) {
        if (anchor.drawing().markAt(wanted.spot(), Spot.SAME).filter(mark -> alike(mark, wanted)).isPresent()) {
            dotted(anchor.drawing(), wanted).ifPresent(anchor::setDrawing);
        } else {
            player.displayClientMessage(Component.translatable(KEY + "by_hand"), true);
        }
    }

    private static void onFloor(ServerPlayer player, RuneAnchorBlockEntity anchor, Mark wanted) {
        ChalkDrawing drawing = anchor.drawing();
        Optional<Mark> there = drawing.markAt(wanted.spot(), Spot.SAME);
        if (there.filter(mark -> alike(mark, wanted)).isPresent()) {
            ChalkPlan left = anchor.plan().without(wanted.spot());
            if (!left.equals(anchor.plan())) {
                anchor.setPlan(left);
            }
            dotted(drawing, wanted).ifPresent(anchor::setDrawing);
            return;
        }
        // The exact place of the corner, not what the client says it is.
        Mark planned = Formula.of(drawing).pieces().stream().map(Formula.Piece::spot).filter(wanted.spot()::same).findFirst()
                .or(() -> there.map(Mark::spot)).map(spot -> new Mark(spot, wanted.sign(), wanted.dots(), wanted.matter())).orElse(null);
        if (planned == null || !Matters.known(planned.sign(), planned.matter())
                || !FormulaEdits.fits(anchor.plan().without(planned.spot()).marked(drawing), planned)) {
            return;
        }
        if (!AnchorDrawing.carries(player.serverLevel(), anchor.getBlockPos(), DrawnPixels.cells(planned))) {
            player.displayClientMessage(Component.translatable("item.mathmod.chalk.sign_no_floor"), true);
            return;
        }
        anchor.setPlan(anchor.plan().with(planned));
    }

    private static boolean alike(Mark one, Mark other) {
        return one.sign() == other.sign() && one.matter().equals(other.matter());
    }

    /** The drawing with other dots on a symbol that it has. Empty when that changes nothing or says nothing. */
    private static Optional<ChalkDrawing> dotted(ChalkDrawing drawing, Mark wanted) {
        return drawing.markAt(wanted.spot(), Spot.SAME)
                .filter(mark -> alike(mark, wanted) && mark.dots() != wanted.dots())
                .map(mark -> FormulaEdits.dotted(mark, wanted.dots()))
                .filter(mark -> FormulaEdits.fits(drawing, mark))
                .map(drawing::mark).filter(drawn -> drawn.problem() == null).map(ChalkDrawing.Drawn::drawing);
    }

    /** Plans another size for the outer circle. Its own size takes the plan back. */
    public static void reach(ServerPlayer player, BlockPos pos, int radius) {
        if (!mayChange(player, pos) || !(player.serverLevel().getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor) || anchor.hasProgram() || CipherScribe.refuses(player, anchor)) {
            return;
        }
        if (anchor.hand().isPresent()) {
            player.displayClientMessage(Component.translatable(KEY + "by_hand"), true);
            RitualScenes.send(player, pos, false);
            return;
        }
        ChalkDrawing drawing = anchor.drawing();
        double from = FormulaEdits.reach(drawing).orElse(0.0D);
        if (from == 0.0D || !FormulaEdits.reaches(drawing).contains(radius)) {
            return;
        }
        if (Math.abs(from - radius) < Spot.SAME) {
            anchor.setPlan(anchor.plan().withoutCircle());
        } else if (AnchorDrawing.carriesCircle(player.serverLevel(), pos, radius)) {
            anchor.setPlan(anchor.plan().with(new ChalkPlan.Resize(from, radius)));
        } else {
            player.displayClientMessage(Component.translatable(KEY + "no_floor"), true);
        }
        RitualScenes.send(player, pos, false);
    }

    /** A drawing that is only near enough for the library can be read, but not changed. */
    private static boolean mayChange(ServerPlayer player, BlockPos pos) {
        if (!RitualScenes.reaches(player, pos)) {
            player.displayClientMessage(Component.translatable(KEY + "too_far"), true);
            return false;
        }
        return player.getAbilities().mayBuild && player.serverLevel().mayInteract(player, pos);
    }
}
