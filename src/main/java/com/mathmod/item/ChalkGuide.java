package com.mathmod.item;

import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkPlan;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/** Traces the golden guide that the screen of a ritual leaves on the floor. One use of the chalk draws the whole piece. */
final class ChalkGuide {
    private static final String KEY = "item.mathmod.chalk.";

    private ChalkGuide() {
    }

    /** True when a piece of the guide is under the pointer. A symbol goes before the circle. */
    static boolean under(RuneAnchorBlockEntity anchor, Spot pointer) {
        return anchor.plan().markAt(pointer, AnchorDrawing.SNAP).isPresent() || onCircle(anchor.plan(), pointer);
    }

    private static boolean onCircle(ChalkPlan plan, Spot pointer) {
        return plan.circle().filter(resize -> Math.abs(pointer.distanceTo(Spot.CENTER) - resize.to()) <= AnchorDrawing.TOUCH).isPresent();
    }

    /** Takes a piece of the guide off the floor. */
    static void forget(RuneAnchorBlockEntity anchor, Spot pointer) {
        ChalkPlan plan = anchor.plan();
        anchor.setPlan(plan.markAt(pointer, AnchorDrawing.SNAP).map(mark -> plan.without(mark.spot())).orElseGet(plan::withoutCircle));
        anchor.getLevel().playSound(null, anchor.getBlockPos(), SoundEvents.CALCITE_BREAK, SoundSource.BLOCKS, 0.4F, 1.6F);
    }

    static void trace(RuneAnchorBlockEntity anchor, Spot pointer, ServerPlayer player, ItemStack chalk) {
        BlockPos pos = anchor.getBlockPos();
        Mark mark = anchor.plan().markAt(pointer, AnchorDrawing.SNAP).orElse(null);
        if (!player.getAbilities().mayBuild || !player.level().mayInteract(player, pos)) {
            return;
        }
        if (mark != null) {
            ChalkDrawing.Drawn drawn = anchor.drawing().mark(mark);
            if (drawn.problem() != null || !AnchorDrawing.carries(player.level(), pos, DrawnPixels.cells(mark))) {
                tell(player, drawn.problem() == ChalkDrawing.Problem.TOO_CLOSE ? "sign_too_close" : "sign_no_floor");
                return;
            }
            chalk.consume(1, player);
            draw(anchor, drawn.drawing(), player);
            return;
        }
        ChalkPlan.Resize resize = anchor.plan().circle().orElseThrow();
        ChalkItem kind = (ChalkItem) chalk.getItem();
        Stroke circle = new Stroke.Circle(Spot.CENTER, resize.to(), false, kind.color());
        ChalkDrawing.Drawn drawn = ChalkPlan.resized(anchor.drawing(), resize, kind.color());
        int price = circle.chalk();
        if (drawn.problem() != null || !AnchorDrawing.carries(player.level(), pos, DrawnPixels.cells(circle))) {
            tell(player, "guide_no_floor");
        } else if (!player.hasInfiniteMaterials() && player.getInventory().countItem(kind) < price) {
            tell(player, "guide_no_chalk", price);
        } else {
            if (!player.hasInfiniteMaterials()) {
                player.getInventory().clearOrCountMatchingItems(item -> item.is(kind), price, player.inventoryMenu.getCraftSlots());
            }
            draw(anchor, drawn.drawing(), player);
        }
    }

    private static void draw(RuneAnchorBlockEntity anchor, ChalkDrawing next, ServerPlayer player) {
        anchor.setDrawing(next);
        tell(player, anchor.plan().isEmpty() ? "guide_done" : "guide_traced");
        player.level().playSound(null, anchor.getBlockPos(), SoundEvents.CALCITE_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
    }

    private static void tell(ServerPlayer player, String message, Object... arguments) {
        player.displayClientMessage(Component.translatable(KEY + message, arguments), true);
    }
}
