package com.mathmod.ritual;

import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.Listing;
import com.mathmod.drawing.Sign;
import com.mathmod.errand.ErrandPost;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatFigures;
import com.mathmod.great.GreatReading;
import com.mathmod.great.GreatShell;
import com.mathmod.great.GreatWords;
import com.mathmod.program.ProgramExecutionResult;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * What the corners of a Nexus say. It is the center of a network whose area is the shell of the arc.
 *
 * @param reach   blocks from the middle to the end of the area
 * @param chamber the Chamber on the corner that says where
 * @param goals   the drawing that says how many. Its errands go before all others
 * @param cistern pays for the network and for its Chambers. Without it, the nearest one pays
 * @param sieve   what may go into the Chambers, or everything
 */
record NexusPlan(double reach, BlockPos chamber, Optional<BlockPos> goals, Optional<BlockPos> cistern, Optional<Listing> sieve) {
    static final String KEY = GreatWords.KEY + "nexus.";

    /** Either a plan, or why there is none. */
    record Found(@Nullable NexusPlan plan, @Nullable ProgramExecutionResult refusal) {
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
        BlockPos chamber = null;
        Optional<BlockPos> goals = Optional.empty();
        Optional<BlockPos> cistern = Optional.empty();
        Optional<Listing> sieve = Optional.empty();
        for (GreatReading.Corner corner : reading.corners()) {
            BlockPos pos = GreatFigures.place(middle.getBlockPos(), figure, corner.index());
            RuneAnchorBlockEntity drawn = corner.given().isPresent() && level.getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor ? anchor : null;
            switch (corner.question()) {
                case WHERE -> {
                    if (drawn == null || !drawn.isChamber()) {
                        return Found.refused("needs_chamber");
                    }
                    chamber = pos;
                }
                case HOW_MANY -> {
                    if (drawn != null && !goals(drawn)) {
                        return Found.refused("needs_goals");
                    }
                    goals = Optional.ofNullable(drawn).map(any -> pos);
                }
                case HOW_OFTEN -> cistern = corner.given().map(any -> pos);
                case WHAT -> {
                    sieve = drawn == null ? Optional.empty() : drawn.network().list().filter(Listing::ofItems);
                    if (drawn != null && sieve.isEmpty()) {
                        return Found.refused("needs_sieve");
                    }
                }
                // Other figures ask the others.
                default -> {
                    return Found.refused("needs_chamber");
                }
            }
        }
        return new Found(new NexusPlan(GreatShell.of(middle.profile().orElseThrow(), figure).widest(), chamber, goals, cistern, sieve), null);
    }

    /** True for a drawing that makes something, or keeps so many of it somewhere. */
    private static boolean goals(RuneAnchorBlockEntity drawn) {
        return drawn.network().found() && drawn.network().errands().stream().anyMatch(errand -> errand.kind() == Errand.Kind.MAKE && !errand.turns() && !errand.burns() && !errand.condenses() || errand.kind() == Errand.Kind.STOCK && !errand.stores());
    }

    /** What is listed goes in when every sieve for items lets it through. Numbers, functions and cuts are about values, so they do not matter here. */
    boolean takes(ItemStack stack) {
        return takes(sieve, stack);
    }

    static boolean takes(Optional<Listing> sieve, ItemStack stack) {
        return sieve.isEmpty() || ErrandPost.matter(sieve.get().source()).test(stack) && sieve.get().stages().stream()
                .allMatch(stage -> !(stage instanceof Listing.Stage.Sieve only) || only.keeps().sign() == Sign.AMOUNT || ErrandPost.matter(only.keeps()).test(stack));
    }

    /** The Cistern on its corner, while there is something in it. */
    Optional<RemainderCisternBlockEntity> payer(ServerLevel level) {
        return cistern.filter(level::isLoaded).map(level::getBlockEntity).filter(RemainderCisternBlockEntity.class::isInstance)
                .map(RemainderCisternBlockEntity.class::cast).filter(store -> store.amount() > 0);
    }
}
