package com.mathmod.scene;

import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.errand.ErrandReport.Mood;
import com.mathmod.library.Gives;
import com.mathmod.network.DrawSignPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.List;
import java.util.Optional;

/**
 * Another whole drawing that this one has to do with. The screen can go into it and come back.
 *
 * @param to     its Anchor or sheet, or empty when the player cannot look at it from here
 * @param symbol what stands for it
 * @param note   where it is, or what an empty corner lacks
 * @param asks   what an empty corner takes, or {@link Gives#NOTHING}
 * @param corner the corner of this drawing that it answers, if there is one
 */
public record RitualLink(Role role, Optional<BlockPos> to, Mark symbol, Component name, Component note, Mood mood, Gives asks, Optional<Spot> corner) {
    /** The most that one drawing names. */
    public static final int MOST = 64;

    /** What the other one is to this one, in the order that the screen lists them. */
    public enum Role {
        /** A corner that no drawing answers yet. */
        EMPTY,
        /** Another corner of the same triangle. */
        CORNER,
        /** The great figure that this drawing stands on a corner of. */
        WHOLE,
        /** The Center that this drawing belongs to. */
        NETWORK,
        /** The piece over this one reads it. */
        READ,
        /** Its piece reads this one. */
        HEEDED,
        /** It gives a value to a corner of this one. */
        SOURCE,
        /** It takes a value from this one. */
        READER,
        /** A drawing in the area of this Center. */
        PHRASE,
        /** Its note makes this one act. */
        WAKER,
        /** The note of this one makes it act. */
        WAKES
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, RitualLink> STREAM_CODEC = StreamCodec.ofMember(RitualLink::write, RitualLink::read);
    public static final StreamCodec<RegistryFriendlyByteBuf, List<RitualLink>> LIST = STREAM_CODEC.apply(ByteBufCodecs.list(MOST));

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeEnum(role);
        buffer.writeOptional(to, (out, pos) -> out.writeBlockPos(pos));
        buffer.writeEnum(symbol.sign());
        buffer.writeUtf(symbol.sign() == Sign.CIPHER ? "" : symbol.matter(), DrawSignPayload.MAX_MATTER);
        ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buffer, name);
        ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buffer, note);
        buffer.writeEnum(mood);
        buffer.writeEnum(asks);
        buffer.writeOptional(corner, (out, spot) -> {
            out.writeDouble(spot.x());
            out.writeDouble(spot.z());
        });
    }

    private static RitualLink read(RegistryFriendlyByteBuf buffer) {
        return new RitualLink(buffer.readEnum(Role.class), buffer.readOptional(in -> in.readBlockPos()),
                new Mark(Spot.CENTER, buffer.readEnum(Sign.class), 0, buffer.readUtf(DrawSignPayload.MAX_MATTER)),
                ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buffer), ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buffer),
                buffer.readEnum(Mood.class), buffer.readEnum(Gives.class), buffer.readOptional(in -> new Spot(in.readDouble(), in.readDouble())));
    }
}
