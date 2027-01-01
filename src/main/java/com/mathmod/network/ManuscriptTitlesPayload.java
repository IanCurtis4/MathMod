package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.manuscript.ManuscriptDefinitions;
import com.mathmod.manuscript.ManuscriptTitles;
import com.mathmod.util.NamespacedId;
import io.netty.buffer.ByteBuf;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.HashMap;
import java.util.Map;

/** Server to client: the titles of the manuscripts here, on login and after the data is loaded again. */
public record ManuscriptTitlesPayload(Map<NamespacedId, String> titles) implements CustomPacketPayload {
    public static final Type<ManuscriptTitlesPayload> TYPE = new Type<>(MathMod.id("manuscript_titles"));
    public static final StreamCodec<ByteBuf, ManuscriptTitlesPayload> STREAM_CODEC = ByteBufCodecs
            .<ByteBuf, NamespacedId, String, Map<NamespacedId, String>>map(HashMap::new, ByteBufCodecs.STRING_UTF8.map(NamespacedId::parse, NamespacedId::toString), ByteBufCodecs.STRING_UTF8)
            .map(ManuscriptTitlesPayload::new, ManuscriptTitlesPayload::titles);

    public static void onDatapackSync(OnDatapackSyncEvent event) {
        ManuscriptTitlesPayload payload = new ManuscriptTitlesPayload(ManuscriptDefinitions.snapshot().titles());
        event.getRelevantPlayers().forEach(player -> {
            if (!(player.getServer() instanceof GameTestServer)) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        });
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ManuscriptTitlesPayload payload, IPayloadContext context) {
        ManuscriptTitles.tell(payload.titles());
    }
}
