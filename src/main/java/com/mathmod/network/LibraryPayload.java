package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.client.screen.RitualSceneScreen;
import com.mathmod.library.LibraryEntry;
import com.mathmod.library.RitualLibrary;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

/**
 * Server to client: the rituals around the player.
 *
 * @param open true to turn an open screen to its library
 */
public record LibraryPayload(List<LibraryEntry> entries, boolean open) implements CustomPacketPayload {
    public static final Type<LibraryPayload> TYPE = new Type<>(MathMod.id("ritual_library"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LibraryPayload> STREAM_CODEC = StreamCodec.composite(
            LibraryEntry.STREAM_CODEC.apply(ByteBufCodecs.list(RitualLibrary.MOST)), LibraryPayload::entries, ByteBufCodecs.BOOL, LibraryPayload::open, LibraryPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Runs only on a client, the one place where the screen is loaded. */
    public static void handle(LibraryPayload payload, IPayloadContext context) {
        RitualSceneScreen.show(payload.entries(), payload.open());
    }
}
