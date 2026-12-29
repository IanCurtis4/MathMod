package com.mathmod.scene;

import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.network.DrawSignPayload;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * The piece in the air over a drawing: what each of its nodes says, and which other drawings it reads for that.
 *
 * @param nodes those with a symbol first
 * @param lines what all of them say together, and what it makes of the circle now
 * @param acts  how far the circle under it reaches now, when the piece changes that, or 0
 */
public record Above(List<Told> nodes, List<Component> lines, double acts) {
    /** The most nodes that are told one by one. */
    public static final int MOST = 32;
    private static final int MOST_LINES = 32;

    /**
     * One node.
     *
     * @param mark  its symbol. A Cipher comes without its copy
     * @param says  what that does here
     * @param now   its value now, in a few letters that need no translation, or nothing
     * @param reads where it counts: the Anchor under it, or the node itself
     * @param reach how far around that place it counts creatures, or 0
     * @param warns what keeps it from doing what one would expect
     */
    public record Told(BlockPos at, Optional<Mark> mark, Component says, String now, Optional<BlockPos> reads, double reach, Optional<Component> warns) {
        private static final int MOST_LETTERS = 16;
        private static final StreamCodec<RegistryFriendlyByteBuf, Told> STREAM_CODEC = StreamCodec.ofMember(Told::write, Told::read);

        private void write(RegistryFriendlyByteBuf buffer) {
            buffer.writeBlockPos(at);
            buffer.writeOptional(mark, (out, symbol) -> {
                out.writeEnum(symbol.sign());
                out.writeVarInt(symbol.dots());
                out.writeUtf(symbol.sign() == Sign.CIPHER ? "" : symbol.matter(), DrawSignPayload.MAX_MATTER);
            });
            ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buffer, says);
            buffer.writeUtf(now, MOST_LETTERS);
            buffer.writeOptional(reads, (out, pos) -> out.writeBlockPos(pos));
            buffer.writeDouble(reach);
            ByteBufCodecs.optional(ComponentSerialization.TRUSTED_STREAM_CODEC).encode(buffer, warns);
        }

        private static Told read(RegistryFriendlyByteBuf buffer) {
            return new Told(buffer.readBlockPos(), buffer.readOptional(in -> new Mark(Spot.CENTER, in.readEnum(Sign.class), in.readVarInt(), in.readUtf(DrawSignPayload.MAX_MATTER))),
                    ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buffer), buffer.readUtf(MOST_LETTERS), buffer.readOptional(in -> in.readBlockPos()), buffer.readDouble(),
                    ByteBufCodecs.optional(ComponentSerialization.TRUSTED_STREAM_CODEC).decode(buffer));
        }
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, Above> STREAM_CODEC = StreamCodec.composite(
            Told.STREAM_CODEC.apply(ByteBufCodecs.list(MOST)), Above::nodes,
            ComponentSerialization.TRUSTED_STREAM_CODEC.apply(ByteBufCodecs.list(MOST_LINES)), Above::lines,
            ByteBufCodecs.DOUBLE, Above::acts, Above::new);

    public Above {
        nodes = List.copyOf(nodes.size() > MOST ? nodes.subList(0, MOST) : nodes);
        lines = List.copyOf(lines.size() > MOST_LINES ? lines.subList(0, MOST_LINES) : lines);
    }

    public Optional<Told> at(BlockPos node) {
        return nodes.stream().filter(told -> told.at().equals(node)).findFirst();
    }
}
