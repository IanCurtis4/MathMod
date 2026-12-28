package com.mathmod.library;

import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Sign;
import com.mathmod.errand.ItemPlace;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;

import java.util.Optional;

/** Whom or what a ritual acts on. Blocks fall in a few groups, so that one choice shows all that has to do with furnaces. */
public enum Target {
    PLAYERS, CREATURES, FOES, ORES,
    FURNACES, CHESTS, BENCHES,
    /** Any other block that holds something. */
    MACHINES,
    BLOCKS,
    NETWORK,
    NOTHING;

    static Optional<Target> of(Phrase phrase) {
        Sign who = phrase.who();
        return who == null ? Optional.empty() : switch (who) {
            case SELF -> Optional.of(PLAYERS);
            case CREATURES -> Optional.of(CREATURES);
            case FOES -> Optional.of(FOES);
            case ORE -> Optional.of(ORES);
            case BLOCK, SEALED -> Optional.of(BLOCKS);
            default -> Optional.empty();
        };
    }

    static Target of(Level level, ItemPlace place) {
        BlockState state = level.getBlockState(place.pos());
        return state.getBlock() instanceof AbstractFurnaceBlock || state.is(Tags.Blocks.PLAYER_WORKSTATIONS_FURNACES) ? FURNACES
                : state.is(Tags.Blocks.CHESTS) || state.is(Tags.Blocks.BARRELS) || state.getBlock() instanceof ShulkerBoxBlock ? CHESTS
                : state.getBlock() instanceof CraftingTableBlock || state.is(Tags.Blocks.PLAYER_WORKSTATIONS_CRAFTING_TABLES) ? BENCHES
                : place.holds(level) ? MACHINES : BLOCKS;
    }
}
