package com.mathmod.item;

import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.WeakHashMap;

/** Tells a new press of the use button from the same press going on, which the game repeats every 4 ticks. */
final class HeldButton {
    private static final int REPEAT_TICKS = 5;
    private static final Map<Player, Long> LAST_USE = new WeakHashMap<>();

    private HeldButton() {
    }

    /** Call once for each use, on the server. */
    static boolean repeats(Player player) {
        long now = player.level().getGameTime();
        Long last = LAST_USE.put(player, now);
        return last != null && now >= last && now - last <= REPEAT_TICKS;
    }
}
