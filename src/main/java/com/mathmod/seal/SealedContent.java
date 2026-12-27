package com.mathmod.seal;

import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/**
 * What can be told of a sealed block without opening it. What it keeps is not here: that stays with the world, under the number.
 *
 * @param number its place in the {@link SealVault}, or 0 for one that keeps nothing
 * @param shown  the block that it was, as saved, so that a block of a mod that is not there now is not forgotten
 * @param items  how many it keeps, or {@link #UNOPENED} or {@link #UNCOUNTED}
 */
public record SealedContent(int number, CompoundTag shown, int items) {
    /** A chest of a ruin that nobody has opened yet. What it will have is not decided. */
    public static final int UNOPENED = -1;
    /** Nothing that can be counted, as in a beehive. */
    public static final int UNCOUNTED = -2;
    public static final SealedContent NOTHING = new SealedContent(0, new CompoundTag(), UNCOUNTED);

    public static final Codec<SealedContent> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("number").forGetter(SealedContent::number),
            CompoundTag.CODEC.optionalFieldOf("block", new CompoundTag()).forGetter(SealedContent::shown),
            Codec.INT.optionalFieldOf("items", UNCOUNTED).forGetter(SealedContent::items)
    ).apply(instance, SealedContent::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, SealedContent> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SealedContent::number,
            ByteBufCodecs.COMPOUND_TAG, SealedContent::shown,
            ByteBufCodecs.VAR_INT, SealedContent::items,
            SealedContent::new);

    static SealedContent of(int number, BlockState state, int items) {
        return new SealedContent(number, NbtUtils.writeBlockState(state), items);
    }

    public static SealedContent of(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.SEALED_BLOCK.get(), NOTHING);
    }

    public ItemStack item() {
        ItemStack stack = new ItemStack(ModItems.SEALED_BLOCK.get());
        stack.set(ModDataComponents.SEALED_BLOCK.get(), this);
        return stack;
    }

    /** The block that it was, or air when no mod has that block now. */
    public BlockState state() {
        return NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), shown);
    }

    public Component name() {
        BlockState state = state();
        if (!state.isAir()) {
            return state.getBlock().getName();
        }
        return shown.contains("Name") ? Component.literal(shown.getString("Name")) : Component.translatable("block.mathmod.sealed_block.nothing");
    }

    /** The same, with its front to this side. A block without a front, or with one that looks up or down, stays as it is. */
    SealedContent facing(Direction front) {
        BlockState state = state();
        BlockState turned = facing(state, front);
        return turned == state ? this : of(number, turned, items);
    }

    public static BlockState facing(BlockState state, Direction front) {
        DirectionProperty property = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? BlockStateProperties.HORIZONTAL_FACING
                : state.hasProperty(BlockStateProperties.FACING) ? BlockStateProperties.FACING : null;
        if (property == null || front.getAxis().isVertical() || state.getValue(property).getAxis().isVertical()) {
            return state;
        }
        for (Rotation turn : Rotation.values()) {
            BlockState turned = state.rotate(turn);
            if (turned.getValue(property) == front) {
                return turned;
            }
        }
        return state;
    }
}
