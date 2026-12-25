package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.program.ProofFormula;
import com.mathmod.screen.RuneProgrammerMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Asks the server to inscribe a Proof Desk formula. The server checks it and builds the graph. */
public record InscribeFormulaPayload(ProofFormula formula) implements CustomPacketPayload {
    public static final Type<InscribeFormulaPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(MathMod.MOD_ID, "inscribe_formula")
    );
    static final StreamCodec<RegistryFriendlyByteBuf, ProofFormula> FORMULA =
            StreamCodec.of(InscribeFormulaPayload::write, InscribeFormulaPayload::read);
    public static final StreamCodec<RegistryFriendlyByteBuf, InscribeFormulaPayload> STREAM_CODEC =
            FORMULA.map(InscribeFormulaPayload::new, InscribeFormulaPayload::formula);

    private static void write(RegistryFriendlyByteBuf buffer, ProofFormula formula) {
        buffer.writeEnum(formula.effect());
        buffer.writeEnum(formula.target());
        buffer.writeEnum(formula.argument());
        buffer.writeDouble(formula.amount());
        buffer.writeVarInt(formula.limit());
        buffer.writeVarInt(formula.radius());
    }

    private static ProofFormula read(RegistryFriendlyByteBuf buffer) {
        return new ProofFormula(
                buffer.readEnum(ProofFormula.Effect.class),
                buffer.readEnum(ProofFormula.Target.class),
                buffer.readEnum(ProofFormula.Argument.class),
                buffer.readDouble(),
                buffer.readVarInt(),
                buffer.readVarInt()
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(InscribeFormulaPayload payload, IPayloadContext context) {
        if (payload.formula().valid() && context.player().containerMenu instanceof RuneProgrammerMenu menu) {
            menu.inscribeFormula(context.player(), payload.formula());
        }
    }
}
