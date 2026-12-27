package com.mathmod.library;

import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.errand.ErrandReport.Mood;
import com.mathmod.network.DrawSignPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

import java.util.List;

/**
 * One ritual in the library.
 *
 * @param symbol what stands for it
 * @param name   its title, or what it does in a few words
 * @param words  all that it says, one line for each figure
 * @param state  why it goes as it goes
 * @param blocks the kinds of block that it touches or names
 */
public record LibraryEntry(BlockPos pos, boolean sheet, Mark symbol, Component name, List<Component> words, Does does, List<Target> targets,
                           Mood mood, Component state, List<Block> blocks) {
    /** The kinds of block that one entry names. */
    static final int MOST_BLOCKS = 4;
    private static final int MOST_WORDS = 8;
    private static final StreamCodec<RegistryFriendlyByteBuf, List<Component>> WORDS = ComponentSerialization.TRUSTED_STREAM_CODEC.apply(ByteBufCodecs.list(MOST_WORDS));
    private static final StreamCodec<RegistryFriendlyByteBuf, List<Target>> TARGETS = NeoForgeStreamCodecs.<RegistryFriendlyByteBuf, Target>enumCodec(Target.class)
            .apply(ByteBufCodecs.list(Target.values().length));
    private static final StreamCodec<RegistryFriendlyByteBuf, List<Block>> BLOCKS = ByteBufCodecs.registry(Registries.BLOCK).apply(ByteBufCodecs.list(MOST_BLOCKS));

    public static final StreamCodec<RegistryFriendlyByteBuf, LibraryEntry> STREAM_CODEC = StreamCodec.ofMember(LibraryEntry::write, LibraryEntry::read);

    public LibraryEntry {
        words = List.copyOf(words.size() > MOST_WORDS ? words.subList(0, MOST_WORDS) : words);
        targets = List.copyOf(targets);
        blocks = List.copyOf(blocks);
    }

    /** The same one while it does nothing, and why. */
    LibraryEntry stopped(Component why) {
        return new LibraryEntry(pos, sheet, symbol, name, words, does, targets, Mood.STOPPED, why, blocks);
    }

    /** What it is as the corner of a larger drawing. */
    public Gives gives() {
        return Gives.of(does, sheet);
    }

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos);
        buffer.writeBoolean(sheet);
        buffer.writeEnum(symbol.sign());
        buffer.writeUtf(symbol.sign() == Sign.CIPHER ? "" : symbol.matter(), DrawSignPayload.MAX_MATTER);
        ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buffer, name);
        WORDS.encode(buffer, words);
        buffer.writeEnum(does);
        TARGETS.encode(buffer, targets);
        buffer.writeEnum(mood);
        ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buffer, state);
        BLOCKS.encode(buffer, blocks);
    }

    private static LibraryEntry read(RegistryFriendlyByteBuf buffer) {
        return new LibraryEntry(buffer.readBlockPos(), buffer.readBoolean(), new Mark(Spot.CENTER, buffer.readEnum(Sign.class), 0, buffer.readUtf(DrawSignPayload.MAX_MATTER)),
                ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buffer), WORDS.decode(buffer), buffer.readEnum(Does.class), TARGETS.decode(buffer),
                buffer.readEnum(Mood.class), ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buffer), BLOCKS.decode(buffer));
    }
}
