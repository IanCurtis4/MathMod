package com.mathmod.terrain;

import com.mathmod.tables.Ranges;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Why nothing changes.
 *
 * @param pos   where the first problem is, or {@code null} when it is about the whole work
 * @param block the block that is in the way, or {@code null}
 * @param seen  false for a block that is closed in on every side. What is hidden in the ground is not told
 */
public record TerrainRefusal(Why why, BlockPos pos, Component block, boolean seen) {
    private static final String HIDDEN = "item.mathmod.programmed_talisman.execute_terrain_hidden";

    public enum Why {
        NOTHING("item.mathmod.programmed_talisman.execute_terrain_nothing"),
        TOO_MANY("item.mathmod.programmed_talisman.execute_terrain_too_many"),
        UNLOADED("item.mathmod.programmed_talisman.execute_terrain_unloaded"),
        OUTSIDE("item.mathmod.programmed_talisman.execute_terrain_outside"),
        PROTECTED("item.mathmod.programmed_talisman.execute_terrain_protected"),
        FLUID("item.mathmod.programmed_talisman.execute_terrain_fluid"),
        /** Chests, machines, and all that has something inside or gives a signal. */
        WORKING("item.mathmod.programmed_talisman.execute_terrain_working"),
        /** Portals, bedrock and what else nobody breaks. */
        UNBREAKABLE("item.mathmod.programmed_talisman.execute_terrain_unbreakable"),
        TOO_HARD("item.mathmod.programmed_talisman.execute_terrain_too_hard"),
        /** Doors, torches and other things that hang on a neighbour or are more than one block. */
        ATTACHED("item.mathmod.programmed_talisman.execute_terrain_attached"),
        NO_ROOM("item.mathmod.programmed_talisman.execute_terrain_no_room"),
        CHANGED("item.mathmod.programmed_talisman.execute_terrain_changed"),
        /** The chest of a harvest, whose place this names. */
        FULL("ritual.mathmod.dig.waits_full"),
        /** The same for more than one chest, or for a network. */
        ALL_FULL("ritual.mathmod.dig.waits_all_full"),
        /** Nothing is left of what was to stand there afterwards. */
        NO_FILLER("ritual.mathmod.dig.waits_filler"),
        /** The rest of them are about the Seal, which takes what every other magic refuses. */
        SEAL_NOTHING("block.mathmod.sealed_block.refused_nothing"),
        SEAL_REFUSED("block.mathmod.sealed_block.refused"),
        SEAL_LOCKED("block.mathmod.sealed_block.refused_locked"),
        SEAL_NESTED("block.mathmod.sealed_block.refused_nested"),
        SEAL_TOO_LARGE("block.mathmod.sealed_block.refused_too_large"),
        /** One that is only a copy: what it says to have is out, or somewhere else. */
        SEAL_EMPTY("block.mathmod.sealed_block.refused_empty"),
        SEAL_NO_ROOM("block.mathmod.sealed_block.refused_no_room"),
        SEAL_ON_CHALK("block.mathmod.sealed_block.refused_on_chalk"),
        /** Something could not be put back. It is the only one after which the world is not as before. */
        BROKEN("item.mathmod.programmed_talisman.execute_terrain_broken");

        private final String key;

        Why(String key) {
            this.key = key;
        }
    }

    static TerrainRefusal of(Why why) {
        return new TerrainRefusal(why, null, null, true);
    }

    public static TerrainRefusal at(Why why, BlockPos pos) {
        return new TerrainRefusal(why, pos.immutable(), null, true);
    }

    public String messageKey() {
        return block != null && !seen ? HIDDEN : why.key;
    }

    public Component message() {
        return Component.translatable(messageKey(), messageArguments());
    }

    /** The block, if one is to blame, and its place. */
    public Object[] messageArguments() {
        if (why == Why.TOO_MANY) {
            return new Object[]{Ranges.CARVED_BLOCKS.count()};
        }
        if (pos == null || block != null && !seen) {
            return new Object[0];
        }
        return (block == null ? List.<Object>of(pos.getX(), pos.getY(), pos.getZ()) : List.<Object>of(block, pos.getX(), pos.getY(), pos.getZ())).toArray();
    }
}
