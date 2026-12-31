package com.mathmod.network;

import com.mathmod.MathMod;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.Chord;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.CircleReading.Frame;
import com.mathmod.drawing.CircleReading.Notice;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.PlaceRead;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Kind;
import com.mathmod.drawing.PlaceGlyph;
import com.mathmod.drawing.Shape;
import com.mathmod.cipher.CipherText;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Luck;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.item.ChalkScribe;
import com.mathmod.tables.Property;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Client to server: the function that was built in the chalk window. It has no place of the floor in it, only answers. The
 * server works out the drawing and checks all of it.
 *
 * @param chalk true to draw it, false for only the golden guide
 */
public record WriteFunctionPayload(BlockPos anchor, ChalkFunction function, ChalkScribe.Manner manner, boolean chalk) implements CustomPacketPayload {
    public static final Type<WriteFunctionPayload> TYPE = new Type<>(MathMod.id("write_function"));
    public static final StreamCodec<FriendlyByteBuf, WriteFunctionPayload> STREAM_CODEC = StreamCodec.ofMember(WriteFunctionPayload::write, WriteFunctionPayload::read);
    /** As many figures as a drawing around an Anchor could have. */
    private static final int MOST_FRAMES = 8;

    private enum Form { USUAL, SYMBOL, INNER, GATHERED, ALONG, SUMMED }

    /** Without a line, in white. */
    public WriteFunctionPayload(BlockPos anchor, ChalkFunction function, boolean chalk) {
        this(anchor, function, new ChalkScribe.Manner(Optional.empty(), ChalkColor.WHITE), chalk);
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(anchor);
        buffer.writeCollection(function.phrases(), WriteFunctionPayload::write);
        buffer.writeCollection(function.frames(), (to, frame) -> to.writeVarInt(Shape.ALL.indexOf(new Shape(frame.corners(), frame.step()))));
        buffer.writeDouble(function.until());
        buffer.writeDouble(function.from());
        buffer.writeVarInt(function.notice().map(notice -> notice.delay() + 1).orElse(0));
        buffer.writeUtf(function.call(), CipherText.MOST_LETTERS);
        buffer.writeCollection(function.luck().chances(), (to, chance) -> {
            to.writeVarInt(chance.figures().isEmpty() ? 0 : chance.figures().getFirst() + 1);
            to.writeVarInt(chance.times());
            to.writeVarInt(chance.of());
        });
        buffer.writeCollection(function.luck().choices(), (to, choice) -> {
            to.writeVarInt(choice.one());
            to.writeVarInt(choice.weight());
            to.writeVarInt(choice.other());
            to.writeVarInt(choice.otherWeight());
        });
        buffer.writeOptional(manner.fall(), FriendlyByteBuf::writeEnum);
        buffer.writeEnum(manner.color());
        buffer.writeBoolean(chalk);
    }

    private static WriteFunctionPayload read(FriendlyByteBuf buffer) {
        BlockPos anchor = buffer.readBlockPos();
        List<Phrase> phrases = buffer.readCollection(FriendlyByteBuf.limitValue(ArrayList::new, CircleReading.MAX_PHRASES), from -> read(from, true));
        List<Frame> frames = buffer.readCollection(FriendlyByteBuf.limitValue(ArrayList::new, MOST_FRAMES), from -> {
            Shape shape = Shape.ALL.get(between(from.readVarInt(), 0, Shape.ALL.size() - 1));
            return new Frame(shape.corners(), shape.step());
        });
        double until = radius(buffer.readDouble());
        double from = radius(buffer.readDouble());
        int notice = between(buffer.readVarInt(), 0, Mark.MOST_DOTS + 1);
        Optional<Notice> told = notice == 0 ? Optional.empty() : Optional.of(new Notice(notice - 1));
        return new WriteFunctionPayload(anchor, new ChalkFunction(phrases, frames, until, from, told, buffer.readUtf(CipherText.MOST_LETTERS), luck(buffer, phrases.size())),
                new ChalkScribe.Manner(buffer.readOptional(any -> any.readEnum(Sign.class)), buffer.readEnum(ChalkColor.class)), buffer.readBoolean());
    }

    private static Luck luck(FriendlyByteBuf buffer, int figures) {
        List<Luck.Chance> chances = buffer.readCollection(FriendlyByteBuf.limitValue(ArrayList::new, Luck.MOST_LINES), from -> {
            int figure = between(from.readVarInt(), 0, figures);
            return new Luck.Chance(figure == 0 ? List.of() : List.of(figure - 1), between(from.readVarInt(), 1, Mark.MOST_DOTS), between(from.readVarInt(), 1, Mark.MOST_DOTS));
        });
        List<Luck.Choice> choices = buffer.readCollection(FriendlyByteBuf.limitValue(ArrayList::new, Luck.MOST_LINES), from ->
                new Luck.Choice(between(from.readVarInt(), 0, figures - 1), between(from.readVarInt(), 1, Mark.MOST_DOTS), between(from.readVarInt(), 0, figures - 1), between(from.readVarInt(), 1, Mark.MOST_DOTS)));
        return new Luck(chances, choices);
    }

    private static void write(FriendlyByteBuf buffer, Phrase phrase) {
        buffer.writeEnum(phrase.kind());
        for (Answer answer : phrase.answers()) {
            switch (answer) {
                case Answer.Usual usual -> buffer.writeEnum(Form.USUAL);
                case Answer.Symbol symbol -> {
                    buffer.writeEnum(Form.SYMBOL);
                    buffer.writeEnum(symbol.sign());
                    buffer.writeVarInt(symbol.dots());
                    if (symbol.sign() == Sign.TOWARD) {
                        buffer.writeUtf(symbol.matter(), PlaceGlyph.MOST_LETTERS);
                    } else if (symbol.sign() == Sign.CIPHER) {
                        buffer.writeUtf(symbol.matter(), CipherText.MOST_LETTERS);
                    } else if (symbol.sign() == Sign.PROPERTY) {
                        buffer.writeUtf(symbol.matter(), Property.LONGEST_ID);
                    } else if (symbol.sign() == Sign.BLOCK) {
                        buffer.writeUtf(symbol.matter(), DrawSignPayload.MAX_MATTER);
                    }
                }
                case Answer.Inner inner -> {
                    buffer.writeEnum(Form.INNER);
                    write(buffer, inner.phrase());
                }
                case Answer.Along along -> {
                    buffer.writeEnum(Form.ALONG);
                    Chord chord = along.chord();
                    buffer.writeVarInt(chord.corners());
                    buffer.writeDouble(chord.first());
                    buffer.writeDouble(chord.from());
                    buffer.writeDouble(chord.step());
                    buffer.writeBoolean(chord.each());
                    buffer.writeBoolean(chord.refined());
                }
                case Answer.Summed summed -> {
                    buffer.writeEnum(Form.SUMMED);
                    PlaceRead read = summed.read();
                    buffer.writeEnum(read.what());
                    buffer.writeDouble(read.from().x());
                    buffer.writeDouble(read.from().z());
                    buffer.writeDouble(read.to().x());
                    buffer.writeDouble(read.to().z());
                }
                case Answer.Gathered gathered -> {
                    buffer.writeEnum(Form.GATHERED);
                    buffer.writeVarInt(gathered.dots());
                    buffer.writeVarInt(gathered.from());
                    buffer.writeVarInt(gathered.to());
                }
            }
        }
        buffer.writeOptional(Optional.ofNullable(phrase.becomes()), FriendlyByteBuf::writeEnum);
    }

    /** @param outer false for a measure on a corner, which has no smaller one inside */
    private static Phrase read(FriendlyByteBuf buffer, boolean outer) {
        Kind kind = buffer.readEnum(Kind.class);
        List<Answer> answers = new ArrayList<>();
        for (int i = 0; i < kind.questions().size(); i++) {
            answers.add(switch (buffer.readEnum(Form.class)) {
                case USUAL -> new Answer.Usual();
                case SYMBOL -> {
                    Sign sign = buffer.readEnum(Sign.class);
                    int dots = between(buffer.readVarInt(), 0, Mark.MOST_DOTS);
                    yield new Answer.Symbol(sign, dots, sign == Sign.TOWARD ? name(buffer.readUtf(PlaceGlyph.MOST_LETTERS)) : sign == Sign.CIPHER ? buffer.readUtf(CipherText.MOST_LETTERS)
                            : sign == Sign.PROPERTY ? buffer.readUtf(Property.LONGEST_ID) : sign == Sign.BLOCK ? buffer.readUtf(DrawSignPayload.MAX_MATTER) : "");
                }
                case INNER -> {
                    if (!outer) {
                        throw new DecoderException("a measure inside of another one");
                    }
                    yield new Answer.Inner(read(buffer, false));
                }
                case ALONG -> {
                    Chord chord = new Chord(between(buffer.readVarInt(), 0, 12), buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readBoolean(), buffer.readBoolean());
                    if (!chord.valid()) {
                        throw new DecoderException("no chord of a path");
                    }
                    yield new Answer.Along(chord);
                }
                case SUMMED -> {
                    PlaceRead read = new PlaceRead(buffer.readEnum(Sign.class), new Spot(buffer.readDouble(), buffer.readDouble()), new Spot(buffer.readDouble(), buffer.readDouble()));
                    if (!read.valid()) {
                        throw new DecoderException("no line to read the place along");
                    }
                    yield new Answer.Summed(read);
                }
                case GATHERED -> new Answer.Gathered(between(buffer.readVarInt(), 0, Mark.MOST_DOTS), between(buffer.readVarInt(), 0, 4), between(buffer.readVarInt(), 0, 4));
            });
        }
        return new Phrase(kind, Spot.CENTER, answers, buffer.readOptional(from -> from.readEnum(Sign.class)).orElse(null));
    }

    private static String name(String name) {
        if (name.isEmpty() || !PlaceGlyph.clean(name).equals(name)) {
            throw new DecoderException("not a name");
        }
        return name;
    }

    private static double radius(double radius) {
        if (!(radius >= 0.0D && radius <= ChalkDrawing.REACH)) {
            throw new DecoderException("radius: " + radius);
        }
        return radius;
    }

    private static int between(int value, int least, int most) {
        if (value < least || value > most) {
            throw new DecoderException("out of range: " + value);
        }
        return value;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(WriteFunctionPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && !player.isSpectator()) {
            ChalkScribe.write(player, payload.anchor(), payload.function(), payload.manner(), payload.chalk());
        }
    }
}
