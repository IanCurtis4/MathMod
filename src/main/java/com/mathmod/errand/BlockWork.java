package com.mathmod.errand;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.Judgement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/** What a network reads from a block, and what it changes there, as values from 0 to 8. */
public final class BlockWork {
    /** The blocks that a network may change. A pack can add others. Rune Anchors obey too, without being there. */
    public static final TagKey<Block> OBEYS = TagKey.create(Registries.BLOCK, MathMod.id("network_obeys"));
    private static final int MOST_REDSTONE = 15;
    /** Three steps of a note block for each dot reach all of its two octaves. */
    private static final int PITCHES_PER_DOT = 3;
    /** The names that say of a block that it works, in this game and in most mods. */
    private static final List<String> WORKS = List.of("lit", "crafting", "pressing", "active", "working", "running", "enabled", "triggered", "open", "powered");
    private static final List<BooleanProperty> CHANGES = List.of(BlockStateProperties.OPEN, BlockStateProperties.LIT);

    private BlockWork() {
    }

    /** 8 for a block at work, 0 for one that rests, and nothing for one that does not show it. */
    public static OptionalInt works(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        OptionalInt told = BlockProperties.read(state);
        if (told.isPresent()) {
            return told;
        }
        if (level.getBlockEntity(pos) instanceof BrewingStandBlockEntity stand) {
            CompoundTag saved = stand.saveWithoutMetadata(level.registryAccess());
            return OptionalInt.of(saved.getShort("BrewTime") > 0 ? Judgement.YES : 0);
        }
        if (state.hasProperty(BlockStateProperties.NOTE)) {
            return OptionalInt.of(state.getValue(BlockStateProperties.NOTE) / PITCHES_PER_DOT);
        }
        for (String name : WORKS) {
            Property<?> property = state.getBlock().getStateDefinition().getProperty(name);
            if (property instanceof BooleanProperty works) {
                return OptionalInt.of(state.getValue(works) ? Judgement.YES : 0);
            }
        }
        return OptionalInt.empty();
    }

    /** Whether a block is one that {@link #change} changes. */
    static boolean obeys(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof RuneAnchorBlockEntity || level.getBlockState(pos).is(OBEYS) || BlockProperties.writes(level.getBlockState(pos));
    }

    /** Opens, lights or tunes a block, or closes it and puts it out with 0. */
    static void change(ServerLevel level, BlockPos pos, int value) {
        BlockState state = level.getBlockState(pos);
        if (level.getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor) {
            anchor.work(level, value > 0);
            return;
        }
        if (state.hasProperty(BlockStateProperties.NOTE)) {
            int note = value * PITCHES_PER_DOT;
            if (state.getValue(BlockStateProperties.NOTE) != note) {
                level.setBlockAndUpdate(pos, state.setValue(BlockStateProperties.NOTE, note));
            }
            return;
        }
        if (state.getBlock() instanceof DoorBlock door) {
            if (door.isOpen(state) != value > 0) {
                door.setOpen(null, level, state, pos, value > 0);
            }
            return;
        }
        Optional<BlockState> written = BlockProperties.written(state, value);
        if (written.isPresent()) {
            if (written.get() != state) {
                level.setBlockAndUpdate(pos, written.get());
            }
            return;
        }
        Optional<BooleanProperty> changes = CHANGES.stream().filter(state::hasProperty).findFirst();
        boolean wet = state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getValue(BlockStateProperties.WATERLOGGED);
        if (changes.isEmpty() || state.getValue(changes.get()) == value > 0 || wet && value > 0 && changes.get() == BlockStateProperties.LIT) {
            return;
        }
        level.setBlockAndUpdate(pos, state.setValue(changes.get(), value > 0));
        level.playSound(null, pos, value > 0 ? SoundEvents.CHISELED_BOOKSHELF_INSERT : SoundEvents.CHISELED_BOOKSHELF_PICKUP, SoundSource.BLOCKS, 0.5F, 1.0F);
    }

    /** What a comparator would say of a block, or else the redstone that the block gives or gets. Of an Anchor it is the signal, and not the state. */
    static int redstone(Level level, ItemPlace place) {
        BlockState state = level.getBlockState(place.pos());
        int power = level instanceof ServerLevel serverLevel && level.getBlockEntity(place.pos()) instanceof RuneAnchorBlockEntity anchor ? anchor.strength(serverLevel)
                : state.hasAnalogOutputSignal() ? state.getAnalogOutputSignal(level, place.pos())
                // A block gives its signal to the neighbour on the other side of the direction that is asked for.
                : Math.max(state.getSignal(level, place.pos(), place.side().getOpposite()), level.getBestNeighborSignal(place.pos()));
        return value(power);
    }

    /** From 0 to 8, as redstone from 0 to 15. */
    public static int power(int value) {
        return Math.round(value * (float) MOST_REDSTONE / Judgement.YES);
    }

    /** The other way around. Any signal is at least 1, so it is never taken for none. */
    static int value(int power) {
        return power <= 0 ? 0 : Math.clamp(Math.round(power * (float) Judgement.YES / MOST_REDSTONE), 1, Judgement.YES);
    }
}
