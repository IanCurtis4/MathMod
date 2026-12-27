package com.mathmod.seal;

import com.mathmod.MathMod;
import com.mathmod.acquisition.MathModServerConfig;
import com.mathmod.terrain.TerrainRefusal.Why;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CollectionTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.neoforged.neoforge.common.Tags;

import java.util.List;
import java.util.Optional;

/** Which blocks can be sealed: those that keep something, in one block, and that no pack or mod refuses. */
final class SealRules {
    static final TagKey<Block> REFUSED = TagKey.create(Registries.BLOCK, MathMod.id("seal_refused"));
    /** Taken even from a mod that the server refuses. The only ones that are taken, when the server says so. */
    static final TagKey<Block> ALLOWED = TagKey.create(Registries.BLOCK, MathMod.id("seal_allowed"));
    /** Protects the file of the world, so it is not for packs to change. In bytes. */
    static final int MOST_DATA = 1 << 20;
    private static final String SEALED_ID = MathMod.id("sealed_block").toString();
    private static final String LOCK_TAG = "Lock";
    private static final List<BooleanProperty> SIDES = List.of(BlockStateProperties.NORTH, BlockStateProperties.EAST, BlockStateProperties.SOUTH,
            BlockStateProperties.WEST, BlockStateProperties.UP, BlockStateProperties.DOWN);

    private SealRules() {
    }

    /** About the kind of block only. */
    static Optional<Why> kind(ServerLevel level, BlockPos pos, BlockState state) {
        if (!state.hasBlockEntity()) {
            return Optional.of(Why.SEAL_NOTHING);
        }
        String mod = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace();
        boolean refused = state.getDestroySpeed(level, pos) < 0.0F || mod.equals(MathMod.MOD_ID) || state.is(REFUSED) || state.is(Tags.Blocks.RELOCATION_NOT_SUPPORTED)
                // One part of something bigger.
                || state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) || state.hasProperty(BlockStateProperties.BED_PART);
        if (refused) {
            return Optional.of(Why.SEAL_REFUSED);
        }
        if (state.is(ALLOWED)) {
            return Optional.empty();
        }
        // What joins with its neighbours on all sides is a pipe or a cable, and what goes through it is not in one place.
        boolean pipe = SIDES.stream().allMatch(state::hasProperty);
        return pipe || MathModServerConfig.sealAcceptsOnlyAllowed() || MathModServerConfig.sealRefusedMods().contains(mod)
                ? Optional.of(Why.SEAL_REFUSED) : Optional.empty();
    }

    /** About what it keeps. */
    static Optional<Why> data(CompoundTag data) {
        if (data.contains(LOCK_TAG)) {
            return Optional.of(Why.SEAL_LOCKED);
        }
        if (data.sizeInBytes() > MOST_DATA) {
            return Optional.of(Why.SEAL_TOO_LARGE);
        }
        return holdsSealed(data) ? Optional.of(Why.SEAL_NESTED) : Optional.empty();
    }

    /** A sealed block in a sealed block would have no end. */
    private static boolean holdsSealed(Tag tag) {
        return switch (tag) {
            case CompoundTag compound -> compound.getAllKeys().stream().anyMatch(key -> holdsSealed(compound.get(key)));
            case CollectionTag<?> list -> list.stream().anyMatch(SealRules::holdsSealed);
            default -> tag.getId() == Tag.TAG_STRING && tag.getAsString().equals(SEALED_ID);
        };
    }
}
