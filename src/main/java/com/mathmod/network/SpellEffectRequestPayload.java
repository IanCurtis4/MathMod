package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.program.ProgramPresets;
import com.mathmod.program.ProgramStorage;
import com.mathmod.program.ProofFormula;
import com.mathmod.program.TalismanPreset;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.scene.SpellEffects;
import com.mathmod.screen.RuneProgrammerMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Optional;

/**
 * The Proof Desk asks what the spell that it shows would do now. As when it inscribes, it never sends a graph.
 *
 * @param number  comes back with the answer, so that a late one is not taken for another spell
 * @param theorem the button of a theorem, or a negative number
 * @param formula a formula. Without this and a theorem it is about what the talisman holds
 */
public record SpellEffectRequestPayload(int number, int theorem, Optional<ProofFormula> formula) implements CustomPacketPayload {
    public static final Type<SpellEffectRequestPayload> TYPE = new Type<>(MathMod.id("spell_effect_request"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SpellEffectRequestPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, SpellEffectRequestPayload::number, ByteBufCodecs.INT, SpellEffectRequestPayload::theorem,
            InscribeFormulaPayload.FORMULA.apply(ByteBufCodecs::optional), SpellEffectRequestPayload::formula, SpellEffectRequestPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SpellEffectRequestPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof RuneProgrammerMenu menu && menu.mayForesee()) {
            payload.graph(player, menu).ifPresent(graph -> context.reply(new SpellEffectPayload(payload.number, SpellEffects.of(player, graph))));
        }
    }

    private Optional<ProgramGraph> graph(ServerPlayer player, RuneProgrammerMenu menu) {
        return formula.isPresent() ? formula.filter(ProofFormula::valid).map(ProofFormula::toGraph)
                : theorem >= 0 ? ProgramPresets.presetForButton(theorem).map(TalismanPreset::graph)
                : ProgramStorage.get(player.getItemInHand(menu.hand()));
    }
}
