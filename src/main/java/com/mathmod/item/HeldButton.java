package com.mathmod.item;

import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.WeakHashMap;

/** Tells a new press of the use button from the same press going on, which the game repeats every 4 ticks. */
public final class HeldButton {
    private static final int REPEAT_TICKS = 5;
    private static final Map<Player, Long> LAST_USE = new WeakHashMap<>();

    private HeldButton() {
    }

    /** Lets go of the button, for tests that press it twice in one tick. */
    public static void release(Player player) {
        LAST_USE.remove(player);
    }

    /** Call once for each use, on the server. */
    public static boolean repeats(Player player) {
        long now = player.level().getGameTime();
        Long last = LAST_USE.put(player, now);
        return last != null && now >= last && now - last <= REPEAT_TICKS;
    }
}
