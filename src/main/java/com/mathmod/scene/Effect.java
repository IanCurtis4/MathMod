package com.mathmod.scene;

import com.mathmod.drawing.Curve;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Outline;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

import java.util.List;
import java.util.Optional;

/**
 * What a drawing would do now, by the same rules as when it does it. Nothing is spent and nothing changes to know this.
 *
 * @param until  how far its area reaches, or 0 without one
 * @param from   where the area starts, or 0
 * @param bodies the creatures in the area, and whether each one counts
 * @param sites  the blocks that it works with
 * @param trips  what goes from one block to another
 * @param note   why nothing would happen now
 * @param outline the curves that the area ends at, which {@code until} and {@code from} only go around
 */
public record Effect(Act act, double until, double from, List<Body> bodies, List<Site> sites, List<Trip> trips, Optional<Component> note, Outline outline) {
    /** As many as the blocks that one work may change. */
    private static final int MOST = 128;
    private static final StreamCodec<RegistryFriendlyByteBuf, Vec3> VECTOR = StreamCodec.of(
            (buffer, vector) -> buffer.writeVec3(vector), RegistryFriendlyByteBuf::readVec3);

    /** What happens, which says how the screen shows it. */
    public enum Act {
        /** Something that the screen cannot show yet. */
        NONE,
        PUSH,
        /** States that a ritual gives again before they end. */
        KEEP,
        /** States that are given once. */
        GIVE,
        CARRY,
        STOCK,
        MAKE,
        /** Blocks that become others, by the recipe of a bench. */
        TURN,
        /** The center of a network. */
        STORE,
        /** Opens, lights or tunes blocks. */
        CHANGE,
        /** The caster is gone from one place and there in another. */
        BLINK,
        /** A light at one place. Without a site only the cast tells where. */
        MARK,
        /** Something flies in a straight line. */
        THROW,
        /** Blocks that are gone afterwards. */
        UNDO,
        /** Blocks that are closed with all that is in them. */
        SEAL,
        /** Blocks that are gone from here and there in another place. Only the one who touches the Anchor says where. */
        SEND;

        /** The shares of its time at which something else starts to happen. */
        public List<Double> phases() {
            return switch (this) {
                case NONE -> List.of(0.0D);
                case PUSH -> List.of(0.0D, 0.25D, 0.8D);
                case KEEP, GIVE -> List.of(0.0D, 0.4D, 0.75D);
                case CARRY, STOCK, MAKE -> List.of(0.0D, 0.3D, 0.7D);
                case STORE, CHANGE, TURN -> List.of(0.0D, 0.5D);
                case BLINK, MARK, UNDO, SEAL, SEND -> List.of(0.0D, 0.4D);
                case THROW -> List.of(0.0D, 0.3D, 0.55D);
            };
        }

        /** The phase at a share of the time. */
        public int phase(double share) {
            int phase = 0;
            while (phase + 1 < phases().size() && phases().get(phase + 1) <= share) {
                phase++;
            }
            return phase;
        }
    }

    /** Why a creature in the area does not count. */
    public enum Why { COUNTS, ONLY_PLAYERS, NO_PLAYERS, ONLY_FOES, TOO_CLOSE, TOO_MANY, NOT_NOW }

    /**
     * @param entity its number in the game
     * @param push   how fast it would go, in blocks a tick, or zero without a push
     * @param states what it gets
     */
    public record Body(int entity, Why why, Vec3 push, List<Mark> states) {
        private static final StreamCodec<RegistryFriendlyByteBuf, Body> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Body::entity, NeoForgeStreamCodecs.enumCodec(Why.class), Body::why, VECTOR, Body::push,
                StreamCodec.<RegistryFriendlyByteBuf, Mark>of((buffer, state) -> {
                    buffer.writeEnum(state.sign());
                    buffer.writeUtf(state.matter());
                }, buffer -> new Mark(Spot.CENTER, buffer.readEnum(Sign.class), 0, buffer.readUtf())).apply(ByteBufCodecs.list(MOST)), Body::states, Body::new);

        public Body {
            states = List.copyOf(states);
        }

        public boolean counts() {
            return why == Why.COUNTS;
        }
    }

    /** @param store true for a part of the store of the network, false for what the magic is about */
    public record Site(BlockPos pos, boolean store) {
        private static final StreamCodec<RegistryFriendlyByteBuf, Site> STREAM_CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Site::pos, ByteBufCodecs.BOOL, Site::store, Site::new);
    }

    /**
     * @param what a symbol that names what goes
     * @param back true for what comes back later, once it is made
     */
    public record Trip(BlockPos from, BlockPos to, Mark what, boolean back) {
        private static final StreamCodec<RegistryFriendlyByteBuf, Trip> STREAM_CODEC = StreamCodec.of(
                (buffer, trip) -> {
                    buffer.writeBlockPos(trip.from);
                    buffer.writeBlockPos(trip.to);
                    buffer.writeEnum(trip.what.sign());
                    buffer.writeUtf(trip.what.matter());
                    buffer.writeBoolean(trip.back);
                },
                buffer -> new Trip(buffer.readBlockPos(), buffer.readBlockPos(),
                        new Mark(Spot.CENTER, buffer.readEnum(Sign.class), 0, buffer.readUtf()), buffer.readBoolean()));
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, Effect> STREAM_CODEC = StreamCodec.ofMember(Effect::write, Effect::read);
    public static final Effect NONE = new Effect(Act.NONE, 0.0D, 0.0D, List.of(), List.of(), List.of(), Optional.empty());

    /** With round edges. */
    public Effect(Act act, double until, double from, List<Body> bodies, List<Site> sites, List<Trip> trips, Optional<Component> note) {
        this(act, until, from, bodies, sites, trips, note, Outline.NONE);
    }

    public Effect {
        bodies = few(bodies);
        sites = few(sites);
        trips = few(trips);
    }

    private static <T> List<T> few(List<T> all) {
        return List.copyOf(all.size() > MOST ? all.subList(0, MOST) : all);
    }

    public boolean shows() {
        return act != Act.NONE;
    }

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeEnum(act);
        buffer.writeDouble(until);
        buffer.writeDouble(from);
        Body.STREAM_CODEC.apply(ByteBufCodecs.list(MOST)).encode(buffer, bodies);
        Site.STREAM_CODEC.apply(ByteBufCodecs.list(MOST)).encode(buffer, sites);
        Trip.STREAM_CODEC.apply(ByteBufCodecs.list(MOST)).encode(buffer, trips);
        ComponentSerialization.TRUSTED_OPTIONAL_STREAM_CODEC.encode(buffer, note);
        buffer.writeUtf(outline.outer() == null ? "" : outline.outer().text());
        buffer.writeUtf(outline.inner() == null ? "" : outline.inner().text());
        buffer.writeDouble(outline.past());
        buffer.writeDouble(outline.before());
        buffer.writeDouble(outline.scale());
    }

    private static Curve curve(RegistryFriendlyByteBuf buffer) {
        return Curve.read(buffer.readUtf()).filter(curve -> curve.trace().reaches()).orElse(null);
    }

    private static Effect read(RegistryFriendlyByteBuf buffer) {
        return new Effect(buffer.readEnum(Act.class), buffer.readDouble(), buffer.readDouble(),
                Body.STREAM_CODEC.apply(ByteBufCodecs.list(MOST)).decode(buffer), Site.STREAM_CODEC.apply(ByteBufCodecs.list(MOST)).decode(buffer),
                Trip.STREAM_CODEC.apply(ByteBufCodecs.list(MOST)).decode(buffer), ComponentSerialization.TRUSTED_OPTIONAL_STREAM_CODEC.decode(buffer),
                new Outline(curve(buffer), curve(buffer), buffer.readDouble(), buffer.readDouble(), buffer.readDouble()));
    }
}
