package com.mathmod.item;

import com.mathmod.block.SolidPieces;
import com.mathmod.registry.ModBlocks;
import com.mathmod.solid.Node;
import com.mathmod.structure.Blueprint;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * What the form of a piece still lacks over an Anchor. It is only looked at: nothing here puts or takes a block.
 *
 * @param nodes   the places that are free for a node
 * @param bars    the places that are free for a bar
 * @param blocked the places where something else stands, also a bar where a node goes
 */
public record BlueprintPlace(List<BlockPos> nodes, List<BlockPos> bars, List<BlockPos> blocked) {
    private static final String KEY = "item.mathmod.blueprint.place.";

    public static BlueprintPlace of(Level level, BlockPos middle, Blueprint form) {
        List<BlockPos> nodes = new ArrayList<>();
        List<BlockPos> bars = new ArrayList<>();
        List<BlockPos> blocked = new ArrayList<>();
        form.nodes().forEach(node -> look(level, SolidPieces.place(middle, node), true, nodes, blocked));
        for (Node bar : form.bars()) {
            look(level, SolidPieces.place(middle, bar), false, bars, blocked);
        }
        return new BlueprintPlace(List.copyOf(nodes), List.copyOf(bars), List.copyOf(blocked));
    }

    private static void look(Level level, BlockPos pos, boolean node, List<BlockPos> missing, List<BlockPos> blocked) {
        BlockState state = level.getBlockState(pos);
        if (!level.isLoaded(pos) || state.canBeReplaced()) {
            missing.add(pos);
        } else if (!(node ? SolidPieces.isNode(state) : state.is(ModBlocks.CHALK_BAR.get()))) {
            blocked.add(pos);
        }
    }

    public boolean whole() {
        return nodes.isEmpty() && bars.isEmpty() && blocked.isEmpty();
    }

    public Component line() {
        return whole() ? Component.translatable(KEY + "whole") : blocked.isEmpty() ? Component.translatable(KEY + "missing", nodes.size(), bars.size())
                : Component.translatable(KEY + "blocked", nodes.size(), bars.size(), blocked.size());
    }
}
