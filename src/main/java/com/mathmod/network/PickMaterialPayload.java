package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.screen.TalismanResourcesMenu;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client to server: one more or one less of a material in the open Resources screen. It names the material, because a place in
 * a list means something else when the two lists differ.
 */
public record PickMaterialPayload(int menu, String material, boolean more) implements CustomPacketPayload {
    public static final Type<PickMaterialPayload> TYPE = new Type<>(MathMod.id("pick_material"));
    public static final StreamCodec<ByteBuf, PickMaterialPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PickMaterialPayload::menu, ByteBufCodecs.stringUtf8(512), PickMaterialPayload::material,
            ByteBufCodecs.BOOL, PickMaterialPayload::more, PickMaterialPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PickMaterialPayload payload, IPayloadContext context) {
        if (context.player().containerMenu instanceof TalismanResourcesMenu menu && menu.containerId == payload.menu && menu.stillValid(context.player())) {
            menu.pick(context.player(), payload.material, payload.more);
        }
    }
}
