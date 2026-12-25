package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.client.screen.ProofDeskScreen;
import com.mathmod.scene.Effect;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: what the spell on the Proof Desk would do now. */
public record SpellEffectPayload(int number, Effect effect) implements CustomPacketPayload {
    public static final Type<SpellEffectPayload> TYPE = new Type<>(MathMod.id("spell_effect"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SpellEffectPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, SpellEffectPayload::number, Effect.STREAM_CODEC, SpellEffectPayload::effect, SpellEffectPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Runs only on a client, the one place where the screen is loaded. */
    public static void handle(SpellEffectPayload payload, IPayloadContext context) {
        ProofDeskScreen.show(payload.number(), payload.effect());
    }
}
