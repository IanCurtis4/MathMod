package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.program.ProgramPresets;
import com.mathmod.program.TalismanPreset;
import com.mathmod.program.TalismanPreset.Category;
import com.mathmod.program.TalismanPreset.Provenance;
import com.mathmod.runes.ProgramEdge;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramNode;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.List;

/** Server to client: every ready-made magic that is offered here, on login and after the data is loaded again. */
public record TheoremsPayload(List<TalismanPreset> theorems) implements CustomPacketPayload {
    /** Half of what the game lets one message have. */
    public static final int MOST_BYTES = 512 * 1024;
    public static final Type<TheoremsPayload> TYPE = new Type<>(MathMod.id("theorems"));
    public static final StreamCodec<FriendlyByteBuf, TheoremsPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> buffer.writeCollection(payload.theorems, TheoremsPayload::write),
            buffer -> new TheoremsPayload(buffer.readList(TheoremsPayload::read)));

    public static TheoremsPayload now() {
        return new TheoremsPayload(ProgramPresets.talismanPresets());
    }

    /** How many bytes this one takes in the message. */
    public static int size(TalismanPreset theorem) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            write(buffer, theorem);
            return buffer.readableBytes();
        } finally {
            buffer.release();
        }
    }

    private static void write(FriendlyByteBuf buffer, TalismanPreset theorem) {
        buffer.writeUtf(theorem.id());
        boolean own = ProgramPresets.ofTheMod(theorem.id()).filter(theorem::equals).isPresent();
        buffer.writeBoolean(own);
        if (own) {
            // Both sides have it already.
            return;
        }
        buffer.writeVarInt(theorem.buttonId());
        buffer.writeEnum(theorem.category());
        buffer.writeUtf(theorem.nameKey());
        buffer.writeUtf(theorem.hintKey());
        buffer.writeUtf(theorem.formula());
        buffer.writeUtf(theorem.catalogFormula());
        buffer.writeUtf(theorem.iconRuneId());
        buffer.writeEnum(theorem.provenance());
        ProgramGraph graph = theorem.graph();
        buffer.writeCollection(graph.nodes(), (out, node) -> {
            out.writeUtf(node.id());
            out.writeUtf(node.runeId());
            out.writeMap(node.constants(), ByteBufCodecs.STRING_UTF8, ByteBufCodecs.STRING_UTF8);
        });
        buffer.writeCollection(graph.edges(), (out, edge) -> {
            out.writeUtf(edge.fromNodeId());
            out.writeUtf(edge.toNodeId());
            out.writeUtf(edge.inputName());
        });
        buffer.writeUtf(graph.outputNodeId());
        buffer.writeVarInt(graph.budgetLimit());
    }

    private static TalismanPreset read(FriendlyByteBuf buffer) {
        String id = buffer.readUtf();
        if (buffer.readBoolean()) {
            return ProgramPresets.ofTheMod(id).orElseThrow(() -> new IllegalArgumentException("This version has no theorem " + id));
        }
        int button = buffer.readVarInt();
        Category category = buffer.readEnum(Category.class);
        String name = buffer.readUtf();
        String hint = buffer.readUtf();
        String formula = buffer.readUtf();
        String brief = buffer.readUtf();
        String icon = buffer.readUtf();
        Provenance tradition = buffer.readEnum(Provenance.class);
        List<ProgramNode> nodes = buffer.readList(in -> new ProgramNode(in.readUtf(), in.readUtf(), in.readMap(ByteBufCodecs.STRING_UTF8, ByteBufCodecs.STRING_UTF8)));
        List<ProgramEdge> edges = buffer.readList(in -> new ProgramEdge(in.readUtf(), in.readUtf(), in.readUtf()));
        ProgramGraph graph = new ProgramGraph(nodes, edges, buffer.readUtf(), buffer.readVarInt());
        return new TalismanPreset(button, id, category, name, hint, formula, brief, icon, tradition, () -> graph);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** In a world of this game the server has already put them in force for both sides. */
    public static void handle(TheoremsPayload payload, IPayloadContext context) {
        if (ServerLifecycleHooks.getCurrentServer() == null && !payload.theorems.isEmpty()) {
            ProgramPresets.publish(payload.theorems());
        }
    }
}
