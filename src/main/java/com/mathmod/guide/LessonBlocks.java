package com.mathmod.guide;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** The blocks and the items that a lesson names. */
public final class LessonBlocks {
    private LessonBlocks() {
    }

    public static BlockState state(Step.Put put) {
        return state(put.block());
    }

    /** What is closed in a sealed block. */
    public static BlockState sealed(Step.Put put) {
        return state(put.item());
    }

    private static BlockState state(String block) {
        try {
            return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), block, false).blockState();
        } catch (CommandSyntaxException exception) {
            throw new IllegalStateException("a lesson has no block " + block, exception);
        }
    }

    /** What lies on the block, or nothing. */
    public static ItemStack item(Step.Put put) {
        return put.item().isEmpty() || put.isSealed() ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(put.item()))
                .orElseThrow(() -> new IllegalStateException("a lesson has no item " + put.item())));
    }
}
