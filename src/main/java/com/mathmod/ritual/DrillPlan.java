package com.mathmod.ritual;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.Listing;
import com.mathmod.drawing.Mark;
import com.mathmod.errand.ItemPlace;
import com.mathmod.great.Gallery;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatFigures;
import com.mathmod.great.GreatReading;
import com.mathmod.great.GreatVerb;
import com.mathmod.great.GreatWords;
import com.mathmod.program.CirclePrice;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import com.mathmod.terrain.LongDig;
import com.mathmod.terrain.TerrainWork;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.IntStream;

/**
 * What the corners of a drill say, and the way that its tip gives it.
 *
 * @param corner the Anchor whose Chamber or chest gets the blocks
 * @param chest  the place of that store, or {@code null} while no chest touches the Anchor
 * @param level  from 0 to 8, how fast it goes, or how many sheets it goes down. Without it, as fast as it can, or as deep as somebody dares
 * @param sieve  which blocks it takes, or all
 */
record DrillPlan(Gallery gallery, BlockPos corner, @Nullable BlockPos chest, OptionalInt level, Optional<Listing> sieve) {
    static final String KEY = GreatWords.KEY + "drill.";
    /** Units of Remainder, or shards, for each payment of the drill of Archimedes. */
    static CirclePrice payment() {
        return new CirclePrice(Prices.ARCHIMEDES_POINTS.count(), Map.of(), Map.of(), Map.of());
    }

    /** Either a plan, or why there is none. */
    record Found(@Nullable DrillPlan plan, @Nullable ProgramExecutionResult refusal) {
        private static Found refused(String key) {
            return new Found(null, ProgramExecutionResult.failure(KEY + key));
        }
    }

    static Found read(ServerLevel level, RuneAnchorBlockEntity middle) {
        GreatFigure figure = middle.great().orElseThrow();
        GreatReading reading = GreatFigures.read(level, middle.getBlockPos(), figure);
        ProgramExecutionResult ready = GreatWords.touch(reading, figure, GreatWords.Upright.of(middle));
        if (!ready.success()) {
            return new Found(null, ready);
        }
        BlockPos corner = null;
        BlockPos chest = null;
        OptionalInt pace = OptionalInt.empty();
        Optional<Listing> sieve = Optional.empty();
        for (GreatReading.Corner asked : reading.corners()) {
            BlockPos pos = GreatFigures.place(middle.getBlockPos(), figure, asked.index());
            RuneAnchorBlockEntity drawn = asked.given().isPresent() && level.getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor ? anchor : null;
            switch (asked.question()) {
                case WHERE_TO -> {
                    if (drawn == null) {
                        // A sheet gives a store too, but only an Anchor stands on a corner.
                        return Found.refused("needs_store");
                    }
                    corner = pos;
                    chest = drawn.isChamber() ? pos : chest(level, pos).orElse(null);
                }
                case PACE, SHEETS -> {
                    pace = drawn == null ? OptionalInt.empty() : WardPlan.choir(level, drawn) ? null : WardPlan.dots(level, drawn);
                    if (drawn != null && (pace == null || pace.isEmpty())) {
                        return asked.question() == GreatVerb.Question.SHEETS ? new Found(null, ProgramExecutionResult.failure(GreatWords.KEY + "descent.needs_number")) : Found.refused("needs_number");
                    }
                }
                case WHAT -> {
                    sieve = drawn == null ? Optional.empty() : drawn.network().list().filter(Listing::ofItems);
                    if (drawn != null && sieve.isEmpty()) {
                        return Found.refused("needs_sieve");
                    }
                }
                // Only a square asks the others.
                default -> {
                    return Found.refused("needs_store");
                }
            }
        }
        return new Found(new DrillPlan(GreatFigures.gallery(level, middle.getBlockPos(), figure, middle.profile().orElseThrow()), corner, chest, pace, sieve), null);
    }

    /** What touches the Anchor of the corner and opens to a hopper. The first one with a free slot goes before the others. */
    private static Optional<BlockPos> chest(ServerLevel level, BlockPos corner) {
        List<ItemPlace> chests = ItemPlace.around(corner).stream().filter(place -> level.isLoaded(place.pos())
                && !(level.getBlockEntity(place.pos()) instanceof RuneAnchorBlockEntity) && !handlers(level, place).isEmpty()).toList();
        return chests.stream().filter(place -> handlers(level, place).stream().anyMatch(DrillPlan::room)).findFirst().or(() -> chests.stream().findFirst()).map(ItemPlace::pos);
    }

    /** As the dig opens it: from no side. */
    private static List<IItemHandler> handlers(ServerLevel level, ItemPlace place) {
        return new ItemPlace(place.pos(), null).open(level);
    }

    private static boolean room(IItemHandler chest) {
        return IntStream.range(0, chest.getSlots()).anyMatch(slot -> chest.getStackInSlot(slot).isEmpty());
    }

    /** Where the harvest goes, in words. */
    Component store() {
        return chest == null ? Component.translatable(KEY + "needs_chest")
                : Component.translatable(KEY + (chest.equals(corner) ? "to_chamber" : "to_chest"), chest.getX(), chest.getY(), chest.getZ());
    }

    /** Without how fast it goes, which may change at any time. */
    DrillPlan still() {
        return new DrillPlan(gallery, corner, chest, OptionalInt.empty(), sieve);
    }

    /** Blocks in one second. */
    int pace() {
        return level.isPresent() ? (level.getAsInt() * Ranges.DRILL_PACE.count() + Mark.MOST_DOTS - 1) / Mark.MOST_DOTS : Ranges.DRILL_PACE.count();
    }

    boolean takes(BlockState state) {
        return sieve.isEmpty() || state.getBlock().asItem() != Items.AIR && NexusPlan.takes(sieve, new ItemStack(state.getBlock()));
    }

    /** @param where the last chest that was there, for the time when it is gone */
    LongDig.Order order(List<BlockPos> places, BlockPos where) {
        return new LongDig.Order(places, Ranges.CARVED_HARDNESS.now(), chest == null ? where : chest, payment(), this::takes, pace(), LongDig.AROUND);
    }

    /** The most Remainder that so many blocks cost. */
    static int price(int blocks) {
        return Prices.ARCHIMEDES_POINTS.count() * Math.ceilDiv(blocks, Prices.ARCHIMEDES_BLOCKS.count());
    }
}
