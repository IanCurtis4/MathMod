package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.kubejs.RuneMaterialDefinition;
import com.mathmod.runes.AttributeRequirement;
import com.mathmod.runes.MaterialRequirement;
import com.mathmod.runes.RuneAspect;
import com.mathmod.runes.RuneDefinition;
import com.mathmod.runes.RuneInput;
import com.mathmod.runes.RunePurity;
import com.mathmod.runes.RuneTier;
import com.mathmod.runes.RuneType;
import com.mathmod.tables.MagicTables;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Server to client: every material and rune in force, on login and after the data is loaded again. */
public record MagicTablesPayload(MagicTables.Lists lists) implements CustomPacketPayload {
    /** Half of what the game lets one message have. */
    public static final int MOST_BYTES = 512 * 1024;
    private static final int MOST_ENTRIES = 8192;
    public static final Type<MagicTablesPayload> TYPE = new Type<>(MathMod.id("magic_tables"));
    public static final StreamCodec<ByteBuf, MagicTablesPayload> STREAM_CODEC =
            StreamCodec.of((buffer, payload) -> write(new FriendlyByteBuf(buffer), payload.lists), buffer -> new MagicTablesPayload(read(new FriendlyByteBuf(buffer))));

    /** How many bytes these lists take in the message. */
    public static int size(MagicTables.Lists lists) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            write(buffer, lists);
            return buffer.readableBytes();
        } finally {
            buffer.release();
        }
    }

    private static void write(FriendlyByteBuf buffer, MagicTables.Lists lists) {
        buffer.writeCollection(lists.materials(), (out, material) -> {
            out.writeUtf(material.id());
            out.writeUtf(material.itemOrTag());
            out.writeVarInt(material.budgetBonus());
            out.writeVarInt(material.tier());
            out.writeBoolean(material.consumed());
            amounts(out, material.declaredAttributes());
            out.writeUtf(material.displayTranslationKey() == null ? "" : material.displayTranslationKey());
        });
        buffer.writeCollection(lists.runes(), (out, rune) -> {
            out.writeUtf(rune.id());
            out.writeCollection(rune.inputs(), (one, input) -> one.writeUtf(input.name()).writeEnum(input.type()));
            out.writeEnum(rune.outputType());
            out.writeVarInt(rune.budgetCost());
            out.writeCollection(rune.materialRequirements(), (one, material) -> one.writeUtf(material.itemOrTag()).writeVarInt(material.quantity()));
            out.writeCollection(rune.attributeRequirements(), (one, quantity) -> one.writeUtf(quantity.attribute()).writeVarInt(quantity.amount()));
            out.writeEnum(rune.tier());
            out.writeEnum(rune.purity());
            out.writeUtf(rune.executorKey());
            out.writeMap(rune.params(), (one, key) -> one.writeUtf(key), (one, value) -> one.writeUtf(value));
            out.writeBoolean(rune.enabled());
            out.writeCollection(rune.aspects(), FriendlyByteBuf::writeEnum);
            out.writeCollection(rune.declaredAttributeNames(), FriendlyByteBuf::writeUtf);
        });
    }

    private static MagicTables.Lists read(FriendlyByteBuf buffer) {
        List<RuneMaterialDefinition> materials = list(buffer, in -> new RuneMaterialDefinition(in.readUtf(), in.readUtf(), in.readVarInt(), in.readVarInt(),
                in.readBoolean(), amounts(in), in.readUtf()));
        List<RuneDefinition> runes = list(buffer, in -> new RuneDefinition(in.readUtf(), list(in, one -> new RuneInput(one.readUtf(), one.readEnum(RuneType.class))),
                in.readEnum(RuneType.class), in.readVarInt(), list(in, one -> new MaterialRequirement(one.readUtf(), one.readVarInt())),
                list(in, one -> new AttributeRequirement(one.readUtf(), one.readVarInt())), in.readEnum(RuneTier.class), in.readEnum(RunePurity.class),
                in.readUtf(), in.readMap(one -> one.readUtf(), one -> one.readUtf()), in.readBoolean(),
                Set.copyOf(list(in, one -> one.readEnum(RuneAspect.class))), Set.copyOf(list(in, FriendlyByteBuf::readUtf))));
        return new MagicTables.Lists(materials, runes);
    }

    private interface Entry<T> {
        T read(FriendlyByteBuf buffer);
    }

    private static <T> List<T> list(FriendlyByteBuf buffer, Entry<T> entry) {
        int size = buffer.readVarInt();
        if (size < 0 || size > MOST_ENTRIES) {
            throw new IllegalArgumentException("Too many entries: " + size);
        }
        List<T> all = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            all.add(entry.read(buffer));
        }
        return all;
    }

    private static void amounts(FriendlyByteBuf buffer, Map<String, Integer> amounts) {
        buffer.writeMap(amounts, FriendlyByteBuf::writeUtf, FriendlyByteBuf::writeVarInt);
    }

    private static Map<String, Integer> amounts(FriendlyByteBuf buffer) {
        return new HashMap<>(buffer.readMap(FriendlyByteBuf::readUtf, FriendlyByteBuf::readVarInt));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** A world of this same game shares its lists with this side already. */
    public static void handle(MagicTablesPayload payload, IPayloadContext context) {
        if (ServerLifecycleHooks.getCurrentServer() == null) {
            MagicTables.publishOfServer(payload.lists());
        }
    }
}
