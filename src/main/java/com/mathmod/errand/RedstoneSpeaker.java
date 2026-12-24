package com.mathmod.errand;

import net.minecraft.server.level.ServerLevel;

/** A block entity that gives redstone for a network. */
public interface RedstoneSpeaker {
    int signalPower();

    /** Gives redstone for so long, or until it is told another power. */
    void activateSignal(ServerLevel level, int power, int ticks);

    /** The same, without a word to the neighbours when there was none and there is none. */
    default void speak(ServerLevel level, int power, int ticks) {
        if (power > 0 || signalPower() > 0) {
            activateSignal(level, power, ticks);
        }
    }
}
