package com.mathmod.scene;

import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.GreatArcs;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.ChalkPlan;
import com.mathmod.drawing.Formula;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Spot;
import com.mathmod.figure.Freehand;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatFigures;
import com.mathmod.great.GreatProfile;
import com.mathmod.great.GreatReading;
import com.mathmod.great.GreatVerb;
import com.mathmod.great.GreatWords;
import com.mathmod.library.Gives;
import io.netty.handler.codec.DecoderException;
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
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

import java.util.List;
import java.util.Optional;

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
 * @param great  what a figure between Anchors adds. The drawing is then what is in chalk of its sides
 */
public record RitualScene(BlockPos pos, boolean sheet, Component title, List<Component> words, ChalkDrawing drawing,
                          ChalkPlan plan, boolean speaks, int radius, int height, List<Gap> gaps, List<Gauge> gauges, Effect effect,
                          List<RitualLink> links, Optional<Great> great, Optional<Above> above) {
    /** The most places that are shown as missing or wrong. */
    static final int MOST_GAPS = 64;
    private static final int MOST_WORDS = 64;
    private static final int MOST_CORNERS = 16;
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

    /**
     * A figure with a whole drawing on each corner.
     *
     * @param rooms blocks around each corner that the sides leave free
     * @param given what stands on each corner gives, if anything does
     * @param profile the circle that stands over it, or its guide
     * @param cipher  true when a Cipher in the middle says what the figure does
     * @param verb    what that Cipher makes of the figure
     */
    public record Great(GreatFigure figure, List<Double> rooms, List<Optional<Gives>> given, Optional<GreatProfile> profile, boolean cipher, Optional<GreatVerb> verb) {
        private static final StreamCodec<RegistryFriendlyByteBuf, Great> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.COMPOUND_TAG.map(tag -> GreatFigures.load(tag).orElseThrow(() -> new DecoderException("no figure")), GreatFigures::save), Great::figure,
                ByteBufCodecs.DOUBLE.apply(ByteBufCodecs.list(MOST_CORNERS)), Great::rooms,
                ByteBufCodecs.optional(NeoForgeStreamCodecs.enumCodec(Gives.class)).apply(ByteBufCodecs.list(MOST_CORNERS)), Great::given,
                ByteBufCodecs.optional(ByteBufCodecs.COMPOUND_TAG.map(tag -> GreatArcs.load(tag).orElseThrow(() -> new DecoderException("no circle")), profile -> {
                    CompoundTag tag = new CompoundTag();
                    GreatArcs.save(profile, tag);
                    return tag;
                })), Great::profile, ByteBufCodecs.BOOL, Great::cipher,
                ByteBufCodecs.optional(NeoForgeStreamCodecs.enumCodec(GreatVerb.class)), Great::verb, Great::new);

        public Great {
            rooms = List.copyOf(rooms);
            given = List.copyOf(given);
            if (rooms.size() != figure.corners() || given.size() != figure.corners()) {
                throw new IllegalArgumentException("corners: " + figure.corners());
            }
        }

        /** Its corners as the pieces of a formula. Empty for a figure that means nothing yet. */
        public Formula formula(List<RitualLink> links) {
            GreatReading reading = GreatReading.of(figure, given, profile.filter(GreatProfile::dives).isPresent(), new GreatReading.Middle(cipher, verb));
            return reading.verb().map(verb -> new Formula(List.of(new Formula.Clause(GreatWords.kind(verb), reading.corners().stream().map(corner -> {
                Spot spot = figure.corner(corner.index());
                Optional<Mark> mark = corner.given().flatMap(any -> links.stream().filter(link -> link.corner().filter(spot::same).isPresent()).findFirst())
                        .map(link -> new Mark(spot, link.symbol().sign(), 0, link.symbol().matter()));
                return new Formula.Piece(GreatWords.id(corner.question()), spot, mark, Optional.empty());
            }).toList())), Optional.empty())).orElse(Formula.EMPTY);
        }
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, RitualScene> STREAM_CODEC = StreamCodec.ofMember(RitualScene::write, RitualScene::read);

    public RitualScene(BlockPos pos, boolean sheet, Component title, List<Component> words, ChalkDrawing drawing, ChalkPlan plan, boolean speaks, int radius, int height,
                       List<Gap> gaps, List<Gauge> gauges, Effect effect, List<RitualLink> links) {
        this(pos, sheet, title, words, drawing, plan, speaks, radius, height, gaps, gauges, effect, links, Optional.empty(), Optional.empty());
    }

    public RitualScene {
        words = List.copyOf(words.size() > MOST_WORDS ? words.subList(0, MOST_WORDS) : words);
        gaps = List.copyOf(gaps);
        gauges = List.copyOf(gauges);
        links = List.copyOf(links);
    }

    public RitualScene with(List<Gauge> now) {
        return new RitualScene(pos, sheet, title, words, drawing, plan, speaks, radius, height, gaps, now, effect, links, great, above);
    }

    public RitualScene with(Effect next) {
        return new RitualScene(pos, sheet, title, words, drawing, plan, speaks, radius, height, gaps, gauges, next, links, great, above);
    }

    /** The same with a piece over it, or without one. */
    public RitualScene under(Optional<Above> piece) {
        return new RitualScene(pos, sheet, title, words, drawing, plan, speaks, radius, height, gaps, gauges, effect, links, great, piece);
    }

    /** For a model of the place: the chalk and the news where they are on the floor, and no exact line over the blocks. */
    public RitualScene onFloor(Freehand hand, ChalkDrawing floor) {
        return with(floor).with(gauges.stream().map(gauge -> gauge.at(hand.real(gauge.spot()))).toList());
    }

    private RitualScene with(ChalkDrawing chalk) {
        return new RitualScene(pos, sheet, title, words, chalk, plan, speaks, radius, height, gaps, gauges, effect, links, great, above);
    }

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos);
        buffer.writeBoolean(sheet);
        ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buffer, title);
        ComponentSerialization.TRUSTED_STREAM_CODEC.apply(ByteBufCodecs.list(MOST_WORDS)).encode(buffer, words);
        DRAWING.encode(buffer, great.isPresent() ? ChalkDrawing.EMPTY : drawing);
        ByteBufCodecs.COMPOUND_TAG.encode(buffer, AnchorDrawing.save(plan));
        buffer.writeBoolean(speaks);
        buffer.writeVarInt(radius);
        buffer.writeVarInt(height);
        Gap.STREAM_CODEC.apply(ByteBufCodecs.list(MOST_GAPS)).encode(buffer, gaps);
        Gauge.LIST.encode(buffer, gauges);
        Effect.STREAM_CODEC.encode(buffer, effect);
        RitualLink.LIST.encode(buffer, links);
        ByteBufCodecs.optional(Great.STREAM_CODEC).encode(buffer, great);
        ByteBufCodecs.optional(Above.STREAM_CODEC).encode(buffer, above);
    }

    private static RitualScene read(RegistryFriendlyByteBuf buffer) {
        RitualScene told = new RitualScene(buffer.readBlockPos(), buffer.readBoolean(), ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buffer),
                ComponentSerialization.TRUSTED_STREAM_CODEC.apply(ByteBufCodecs.list(MOST_WORDS)).decode(buffer), DRAWING.decode(buffer),
                AnchorDrawing.loadPlan(ByteBufCodecs.COMPOUND_TAG.decode(buffer)), buffer.readBoolean(),
                buffer.readVarInt(), buffer.readVarInt(), Gap.STREAM_CODEC.apply(ByteBufCodecs.list(MOST_GAPS)).decode(buffer), Gauge.LIST.decode(buffer),
                Effect.STREAM_CODEC.decode(buffer), RitualLink.LIST.decode(buffer), ByteBufCodecs.optional(Great.STREAM_CODEC).decode(buffer),
                ByteBufCodecs.optional(Above.STREAM_CODEC).decode(buffer));
        // Sides that long are no strokes of a common drawing, which would leave them out.
        return told.great.map(whole -> told.with(whole.figure().sides(true, whole.rooms()))).orElse(told);
    }
}
