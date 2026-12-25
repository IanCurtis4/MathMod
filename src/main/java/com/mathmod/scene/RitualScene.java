package com.mathmod.scene;

import com.mathmod.block.AnchorDrawing;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * All that the screen of a ritual shows. Who reads the ritual fills it in, and the screen only draws it: it knows no ritual
 * by its name, so a new one needs nothing there.
 *
 * @param pos    the Anchor, or the sheet
 * @param sheet  true for the copy on a sheet, which has no floor of its own
 * @param words  what it does, costs and lacks, one line each
 * @param plan   the golden guide on the floor
 * @param speaks false when something else than the drawing decides, as an inscribed theorem
 * @param radius how far its structure goes, or 0 without one
 * @param height the layers of the structure, from the one of the Anchor up
 * @param gauges how it goes now, corner by corner. News about it come more often than about the rest
 * @param effect what it would do now
 * @param links  the whole drawings that it has to do with
 */
public record RitualScene(BlockPos pos, boolean sheet, Component title, List<Component> words, ChalkDrawing drawing,
                          ChalkPlan plan, boolean speaks, int radius, int height, List<Gap> gaps, List<Gauge> gauges, Effect effect,
                          List<RitualLink> links) {
    /** The most places that are shown as missing or wrong. */
    static final int MOST_GAPS = 64;
    private static final int MOST_WORDS = 64;
    private static final String CHALK_TAG = "chalk";
    private static final StreamCodec<RegistryFriendlyByteBuf, ChalkDrawing> DRAWING = StreamCodec.of(
            (buffer, drawing) -> {
                CompoundTag tag = new CompoundTag();
                tag.put(CHALK_TAG, AnchorDrawing.save(drawing));
                ByteBufCodecs.COMPOUND_TAG.encode(buffer, tag);
            },
            buffer -> AnchorDrawing.load(ByteBufCodecs.COMPOUND_TAG.decode(buffer).getList(CHALK_TAG, Tag.TAG_COMPOUND)));

    /**
     * A place that has to change.
     *
     * @param expected the block that belongs there, or air when there is only something in the way
     * @param wrong    true when what is there now has to go, or to be another
     */
    public record Gap(BlockPos pos, Block expected, boolean wrong) {
        private static final StreamCodec<RegistryFriendlyByteBuf, Gap> STREAM_CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Gap::pos, ByteBufCodecs.registry(Registries.BLOCK), Gap::expected, ByteBufCodecs.BOOL, Gap::wrong, Gap::new);
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, RitualScene> STREAM_CODEC = StreamCodec.ofMember(RitualScene::write, RitualScene::read);

    public RitualScene {
        words = List.copyOf(words.size() > MOST_WORDS ? words.subList(0, MOST_WORDS) : words);
        gaps = List.copyOf(gaps);
        gauges = List.copyOf(gauges);
        links = List.copyOf(links);
    }

    public RitualScene with(List<Gauge> now) {
        return new RitualScene(pos, sheet, title, words, drawing, plan, speaks, radius, height, gaps, now, effect, links);
    }

    public RitualScene with(Effect next) {
        return new RitualScene(pos, sheet, title, words, drawing, plan, speaks, radius, height, gaps, gauges, next, links);
    }

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos);
        buffer.writeBoolean(sheet);
        ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buffer, title);
        ComponentSerialization.TRUSTED_STREAM_CODEC.apply(ByteBufCodecs.list(MOST_WORDS)).encode(buffer, words);
        DRAWING.encode(buffer, drawing);
        ByteBufCodecs.COMPOUND_TAG.encode(buffer, AnchorDrawing.save(plan));
        buffer.writeBoolean(speaks);
        buffer.writeVarInt(radius);
        buffer.writeVarInt(height);
        Gap.STREAM_CODEC.apply(ByteBufCodecs.list(MOST_GAPS)).encode(buffer, gaps);
        Gauge.LIST.encode(buffer, gauges);
        Effect.STREAM_CODEC.encode(buffer, effect);
        RitualLink.LIST.encode(buffer, links);
    }

    private static RitualScene read(RegistryFriendlyByteBuf buffer) {
        return new RitualScene(buffer.readBlockPos(), buffer.readBoolean(), ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buffer),
                ComponentSerialization.TRUSTED_STREAM_CODEC.apply(ByteBufCodecs.list(MOST_WORDS)).decode(buffer), DRAWING.decode(buffer),
                AnchorDrawing.loadPlan(ByteBufCodecs.COMPOUND_TAG.decode(buffer)), buffer.readBoolean(),
                buffer.readVarInt(), buffer.readVarInt(), Gap.STREAM_CODEC.apply(ByteBufCodecs.list(MOST_GAPS)).decode(buffer), Gauge.LIST.decode(buffer),
                Effect.STREAM_CODEC.decode(buffer), RitualLink.LIST.decode(buffer));
    }
}
