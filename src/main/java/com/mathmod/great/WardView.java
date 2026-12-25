package com.mathmod.great;

import com.mathmod.block.GreatArcs;
import net.minecraft.nbt.CompoundTag;

import java.util.Arrays;
import java.util.Optional;

/**
 * What everybody near sees of a Ward that is lit.
 *
 * @param start when it was lit, in ticks of the game, for the turn and the growth of its shell
 */
public record WardView(GreatShell shell, State state, long start) {
    private static final String REACH_TAG = "reach";
    private static final String STATE_TAG = "state";
    private static final String START_TAG = "start";

    public enum State {
        /** The arc turns, and the shell grows. */
        FORMING,
        WORKS,
        /** Nobody of the Roll is inside, or the level is 0. It does nothing and costs nothing. */
        RESTS,
        /** It waits for Remainder. */
        UNPAID,
        /** Something of the figure is gone. It goes out if nobody puts it back. */
        BROKEN
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        GreatArcs.save(shell.profile(), tag);
        tag.putDouble(REACH_TAG, shell.reach());
        tag.putString(STATE_TAG, state.name());
        tag.putLong(START_TAG, start);
        return tag;
    }

    public static Optional<WardView> load(CompoundTag tag) {
        return GreatArcs.load(tag).flatMap(profile -> Arrays.stream(State.values()).filter(state -> state.name().equals(tag.getString(STATE_TAG))).findFirst()
                .map(state -> new WardView(new GreatShell(profile, tag.getDouble(REACH_TAG)), state, tag.getLong(START_TAG))));
    }
}
