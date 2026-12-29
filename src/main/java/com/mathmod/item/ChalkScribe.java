package com.mathmod.item;

import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.ChalkPlan;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.place.PlaceValues;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Writes a function of the chalk window around an Anchor: as a golden guide, or in chalk, at the price that the tools ask.
 * A player only sends the function. What goes on the floor is worked out here again, and nothing that is there is rubbed out.
 */
public final class ChalkScribe {
    private static final String KEY = "item.mathmod.chalk.";

    /** What keeps a function from being drawn in chalk. */
    public enum Obstacle {
        /** All of it is there. */
        ALREADY,
        /** Chalk that has no place in the function. */
        LEFTOVER,
        /** The old chalk of a ruin would change. */
        ANCIENT,
        NO_FLOOR,
        /** Water would take plain chalk away. */
        WET,
        /** It goes to a point that the place does not know. */
        FORGOTTEN,
        /** The drawing of another Anchor is in the way. */
        OTHERS,
        /** The sigil of a value is in the way. */
        ON_VALUE,
        NO_CHALK,
        /** Blocks say it already, and better. */
        BY_HAND;

        public String translationKey() {
            return KEY + "write_" + name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * What it would take to draw a function on the floor around an Anchor.
     *
     * @param plan     what is missing
     * @param leftover the chalk that has to go first
     * @param forgotten the first point that the place does not know, or nothing
     */
    public record Work(ChalkDrawing target, ChalkPlan plan, ChalkDrawing leftover, Optional<Obstacle> obstacle, String forgotten) {
        /** What the words about the obstacle or the price name. */
        public Object about() {
            return obstacle.filter(Obstacle.FORGOTTEN::equals).isPresent() ? forgotten : count();
        }

        /** The number that belongs to the words about the obstacle, or else the price. */
        public int count() {
            return obstacle.filter(Obstacle.LEFTOVER::equals).isPresent() ? leftover.strokes().size() + leftover.marks().size() : plan.chalk();
        }
    }

    private ChalkScribe() {
    }

    /** The window asks this too, for what the client knows of the floor. */
    public static Work work(Player player, RuneAnchorBlockEntity anchor, ChalkFunction function) {
        if (anchor.hand().isPresent() && ChalkFunction.of(anchor.said()).filter(function::equals).isPresent()) {
            return new Work(anchor.said(), ChalkPlan.NONE, ChalkDrawing.EMPTY, Optional.of(Obstacle.BY_HAND), "");
        }
        ChalkDrawing floor = anchor.drawing();
        ChalkDrawing target = function.over(floor);
        ChalkPlan plan = ChalkPlan.toward(floor, target);
        ChalkDrawing leftover = ChalkPlan.leftover(floor, target);
        String forgotten = PlaceValues.missing(function.phrases(), player.level(), anchor.getBlockPos()).orElse("");
        Obstacle obstacle = !leftover.isEmpty() ? Obstacle.LEFTOVER
                : !forgotten.isEmpty() ? Obstacle.FORGOTTEN
                : plan.isEmpty() ? Obstacle.ALREADY
                : changesAncient(anchor, plan) ? Obstacle.ANCIENT
                : floorProblem(player, anchor, plan).orElse(null);
        if (obstacle == null && !player.hasInfiniteMaterials() && player.getInventory().countItem(ChalkItem.held(player).getItem()) < plan.chalk()) {
            obstacle = Obstacle.NO_CHALK;
        }
        return new Work(target, plan, leftover, Optional.ofNullable(obstacle), forgotten);
    }

    private static boolean changesAncient(RuneAnchorBlockEntity anchor, ChalkPlan plan) {
        return plan.marks().stream().anyMatch(mark -> anchor.drawing().markAt(mark.spot(), Spot.SAME).filter(anchor::isAncient).isPresent())
                || plan.circle().isPresent() && anchor.isAncient();
    }

    private static Optional<Obstacle> floorProblem(Player player, RuneAnchorBlockEntity anchor, ChalkPlan plan) {
        Level level = player.level();
        BlockPos pos = anchor.getBlockPos();
        Set<DrawnPixels.Cell> cells = new LinkedHashSet<>();
        plan.strokes().forEach(stroke -> cells.addAll(DrawnPixels.cells(stroke)));
        plan.circle().ifPresent(resize -> cells.addAll(DrawnPixels.cells(new Stroke.Circle(Spot.CENTER, resize.to(), false))));
        for (Mark mark : plan.marks()) {
            cells.addAll(DrawnPixels.cells(mark));
        }
        return !AnchorDrawing.carries(level, pos, cells) || cells.stream().anyMatch(cell -> !level.mayInteract(player, pos.offset(cell.x(), 0, cell.z()))) ? Optional.of(Obstacle.NO_FLOOR)
                : !ChalkItem.isWaxed(ChalkItem.held(player)) && AnchorDrawing.wet(level, pos, cells) ? Optional.of(Obstacle.WET)
                : AnchorDrawing.touchesOthers(level, pos, cells) ? Optional.of(Obstacle.OTHERS)
                : AnchorDrawing.valueUnder(level, pos, cells).isPresent() ? Optional.of(Obstacle.ON_VALUE) : Optional.empty();
    }

    /** @param chalk true to draw it, false for only the golden guide, which is free */
    public static void write(ServerPlayer player, BlockPos pos, ChalkFunction function, boolean chalk) {
        RuneAnchorBlockEntity anchor = ChalkItem.reached(player, pos, Spot.CENTER);
        if (anchor == null) {
            return;
        }
        if (!ChalkItem.inscribes(ChalkItem.held(player))) {
            ChalkItem.tell(player, "only_white");
            return;
        }
        if (anchor.great().isPresent()) {
            ChalkItem.tell(player, "great_middle");
            return;
        }
        if (CipherScribe.refuses(player, anchor)) {
            return;
        }
        if (!function.isSaidBy(function.over(anchor.drawing()))) {
            // No choice of the window leads here.
            return;
        }
        if (function.phrases().stream().flatMap(phrase -> phrase.answers().stream())
                .anyMatch(answer -> answer instanceof Phrase.Answer.Symbol symbol && symbol.sign() == Sign.BLOCK && !Matters.known(symbol.sign(), symbol.matter()))) {
            return;
        }
        if (!CipherScribe.knowsInside(player, anchor, function)) {
            ChalkItem.tell(player, "write_unknown_cipher");
            return;
        }
        if (!ChalkPieces.knowsAll(player)) {
            List<String> missing = ChalkPieces.missing(function, ChalkPieces.usable(player, anchor));
            if (!ChalkPieces.opens(player) || !missing.isEmpty()) {
                player.displayClientMessage(Component.translatable(KEY + "write_unlearned", ChalkPieces.names(missing)), true);
                return;
            }
        }
        Work work = work(player, anchor, function);
        if (!chalk) {
            anchor.setPlan(work.plan());
            boolean waits = work.obstacle().filter(Obstacle.LEFTOVER::equals).isPresent();
            player.displayClientMessage(Component.translatable(KEY + (waits ? "guide_waits" : work.obstacle().filter(Obstacle.BY_HAND::equals).isPresent() ? "write_by_hand" : work.plan().isEmpty() ? "write_already" : "guide_drawn"), work.count()), true);
            return;
        }
        if (work.obstacle().isPresent()) {
            player.displayClientMessage(Component.translatable(work.obstacle().get().translationKey(), work.about()), true);
            return;
        }
        int price = work.plan().chalk();
        if (!player.hasInfiniteMaterials()) {
            var kind = ChalkItem.held(player).getItem();
            player.getInventory().clearOrCountMatchingItems(item -> item.is(kind), price, player.inventoryMenu.getCraftSlots());
        }
        anchor.setDrawing(work.plan().traced(anchor.drawing(), ChalkItem.isWaxed(ChalkItem.held(player))));
        player.displayClientMessage(Component.translatable(KEY + (anchor.hasProgram() ? "written_silent" : "written"), price), true);
        player.level().playSound(null, pos, SoundEvents.CALCITE_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
    }
}
