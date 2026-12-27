package com.mathmod.scene;

import com.mathmod.drawing.Spot;
import com.mathmod.errand.ErrandReport.Mood;
import com.mathmod.item.LaidInstrument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * How a ritual goes, on one corner of its drawing.
 *
 * @param kind  what the value is about
 * @param part  how much of the whole there is, in percent, or {@link #WHOLE} when there is nothing to fill
 * @param value a few letters that need no translation, or nothing
 */
public record Gauge(Spot spot, Mood mood, Kind kind, int part, String value) {
    /** The same news about another place. */
    public Gauge at(Spot place) {
        return new Gauge(place, mood, kind, part, value);
    }

    /** The same thing while nothing happens there. */
    public Gauge stopped() {
        return new Gauge(spot, Mood.STOPPED, kind, part, value);
    }

    public static final int WHOLE = -1;
    /** The most that one drawing can have. */
    public static final int MOST = 32;
    private static final int FULL = 100;
    /** Steps of a ring on the floor, so that players far away are not told about every little change. */
    private static final int STEPS = 16;
    private static final int MINUTE = 60;
    private static final int THOUSAND = 1_000;
    private static final int MOST_LETTERS = 16;
    private static final String X_TAG = "x";
    private static final String Z_TAG = "z";
    private static final String MOOD_TAG = "mood";
    private static final String KIND_TAG = "kind";
    private static final String PART_TAG = "part";
    private static final String VALUE_TAG = "value";

    /** What a value says. */
    public enum Kind {
        /** Only whether it goes well. */
        STATE,
        /** Time that is paid for. */
        PAID,
        /** Items that are paid for. */
        CREDIT,
        /** Units in the Cistern that pays. */
        REMAINDER,
        /** Creatures that it serves now. */
        SERVED,
        /** How many of it the network has. */
        IN_NETWORK,
        /** How much of the store is taken. */
        STORE,
        /** Items that a Chamber keeps. */
        KEPT,
        /** How many went in or out on the last beat. */
        MOVED,
        /** How many are there already. */
        THERE,
        /** From 0 to 8. */
        VALUE,
        /** Beads on the line of a list. */
        BEADS,
        /** Hours of the sun that were measured. */
        HOURS,
        /** Other corners that it reaches. */
        CORNERS,
        /** How many times stronger. */
        GAIN,
        /** How much of a solid stands. */
        BUILT,
        /** Blocks that went to a chest since it began. */
        TAKEN,
        /** Blocks that became others since it began. */
        TURNED
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, Gauge> STREAM_CODEC = StreamCodec.composite(
            LaidInstrument.SPOT, Gauge::spot,
            NeoForgeStreamCodecs.enumCodec(Mood.class), Gauge::mood,
            NeoForgeStreamCodecs.enumCodec(Kind.class), Gauge::kind,
            ByteBufCodecs.VAR_INT, Gauge::part,
            ByteBufCodecs.stringUtf8(MOST_LETTERS), Gauge::value,
            Gauge::new);
    public static final StreamCodec<RegistryFriendlyByteBuf, List<Gauge>> LIST = STREAM_CODEC.apply(ByteBufCodecs.list(MOST));

    public static Gauge state(Spot spot, Mood mood) {
        return new Gauge(spot, mood, Kind.STATE, WHOLE, "");
    }

    /** So many of a number that has no end. */
    public static Gauge of(Spot spot, Mood mood, Kind kind, long number) {
        return new Gauge(spot, mood, kind, WHOLE, number(number));
    }

    /** So many of so many. */
    public static Gauge of(Spot spot, Mood mood, Kind kind, long number, long all, String value) {
        return new Gauge(spot, mood, kind, all <= 0 ? 0 : (int) Math.clamp(number * FULL / all, 0, FULL), value);
    }

    /** The same with a ring that moves in larger steps. */
    public Gauge coarse() {
        return part == WHOLE ? this : new Gauge(spot, mood, kind, Math.ceilDiv(part * STEPS, FULL) * FULL / STEPS, value);
    }

    /** Short enough to lie on the floor under a symbol. */
    public static String number(long number) {
        return number < 10L * THOUSAND ? Long.toString(number)
                : number < (long) THOUSAND * THOUSAND ? number / THOUSAND + "k" : number / (THOUSAND * THOUSAND) + "M";
    }

    public static String time(int seconds) {
        return seconds >= MINUTE ? Math.ceilDiv(seconds, MINUTE) + " min" : seconds + " s";
    }

    public static Optional<Gauge> at(List<Gauge> gauges, Spot spot) {
        return gauges.stream().filter(gauge -> gauge.spot.same(spot)).findFirst();
    }

    public static ListTag save(List<Gauge> gauges) {
        ListTag list = new ListTag();
        for (Gauge gauge : gauges) {
            CompoundTag tag = new CompoundTag();
            tag.putDouble(X_TAG, gauge.spot.x());
            tag.putDouble(Z_TAG, gauge.spot.z());
            tag.putString(MOOD_TAG, gauge.mood.name());
            tag.putString(KIND_TAG, gauge.kind.name());
            tag.putInt(PART_TAG, gauge.part);
            tag.putString(VALUE_TAG, gauge.value);
            list.add(tag);
        }
        return list;
    }

    public static List<Gauge> load(ListTag list) {
        return list.stream().map(CompoundTag.class::cast).flatMap(tag -> named(Mood.values(), tag.getString(MOOD_TAG))
                .flatMap(mood -> named(Kind.values(), tag.getString(KIND_TAG)).map(kind -> new Gauge(
                        new Spot(tag.getDouble(X_TAG), tag.getDouble(Z_TAG)), mood, kind, tag.getInt(PART_TAG), tag.getString(VALUE_TAG)))).stream()).toList();
    }

    private static <T extends Enum<T>> Optional<T> named(T[] values, String name) {
        return Arrays.stream(values).filter(value -> value.name().equals(name)).findFirst();
    }

    /** The last part of a translation key. */
    public static String id(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }
}
