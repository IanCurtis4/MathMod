package com.mathmod.terrain;

import com.mathmod.MathMod;
import com.mathmod.terrain.TerrainRefusal.Why;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.common.Tags;

import java.util.Optional;

/** What magic may change in the world: a block that is loaded, allowed and simple. What nobody thought of is refused. */
public final class TerrainRules {
    /** Blocks that magic never touches, for packs to add to. */
    static final TagKey<Block> REFUSED = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(MathMod.MOD_ID, "terrain_refused"));

    private TerrainRules() {
    }

    /** About the place only. Never loads a chunk: also the neighbours have to be there, since they are told of the change. */
    public static Optional<TerrainRefusal> place(ServerLevel level, ServerPlayer player, BlockPos pos) {
        if (!level.isInWorldBounds(pos) || !level.getWorldBorder().isWithinBounds(pos)) {
            return Optional.of(TerrainRefusal.at(Why.OUTSIDE, pos));
        }
        if (!level.hasChunkAt(pos) || Direction.Plane.HORIZONTAL.stream().anyMatch(side -> !level.hasChunkAt(pos.relative(side)))) {
            return Optional.of(TerrainRefusal.at(Why.UNLOADED, pos));
        }
        if (!level.mayInteract(player, pos) || player.blockActionRestricted(level, pos, player.gameMode.getGameModeForPlayer())) {
            return Optional.of(TerrainRefusal.at(Why.PROTECTED, pos));
        }
        return Optional.empty();
    }

    /** About what stands there. */
    static Optional<TerrainRefusal> block(ServerLevel level, BlockPos pos, BlockState state, double hardest) {
        return kind(level, pos, state, hardest).map(why -> about(why, level, pos, state));
    }

    static TerrainRefusal about(Why why, ServerLevel level, BlockPos pos, BlockState state) {
        return new TerrainRefusal(why, pos.immutable(), state.getBlock().getName(), seen(level, pos));
    }

    private static Optional<Why> kind(ServerLevel level, BlockPos pos, BlockState state, double hardest) {
        if (!state.getFluidState().isEmpty()) {
            return Optional.of(Why.FLUID);
        }
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0.0F) {
            return Optional.of(Why.UNBREAKABLE);
        }
        if (state.hasBlockEntity() || state.isSignalSource() || state.hasAnalogOutputSignal() || state.is(REFUSED)
                || state.is(Tags.Blocks.RELOCATION_NOT_SUPPORTED)
                || BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals(MathMod.MOD_ID)) {
            return Optional.of(Why.WORKING);
        }
        if (hardness > hardest) {
            return Optional.of(Why.TOO_HARD);
        }
        // What a piston moves whole stands by itself. Leaves and low plants do not move, but are as simple.
        boolean simple = state.getPistonPushReaction() == PushReaction.NORMAL || state.is(BlockTags.LEAVES) || state.canBeReplaced();
        return simple && !state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) ? Optional.empty() : Optional.of(Why.ATTACHED);
    }

    static boolean seen(ServerLevel level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            BlockPos beside = pos.relative(side);
            if (!level.hasChunkAt(beside) || !level.getBlockState(beside).canOcclude()) {
                return true;
            }
        }
        return false;
    }
}
