package com.mathmod.ritual;

import com.mathmod.drawing.Luck;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.dimension.DimensionConstantsServices;
import com.mathmod.drawing.Chord;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.drawing.Sign;
import com.mathmod.place.PlaceValues;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.CircleProgram;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramExecutor;
import com.mathmod.solid.Overhead;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A circle of pushes under a piece that moves it. It goes on until somebody puts it out, and pays for each second in which it
 * finds somebody as much as the circle asks for at that moment.
 */
public final class MovedPush {
    /** Ticks between two looks at who is there. */
    private static final int EVERY = 5;
    private static final int SECOND = 20;
    /** Seconds between two tries to pay. */
    private static final int PAY_SECONDS = 5;
    private static final int SPARKS = 7;
    private static final String KEY = "solid.mathmod.push.";
    private static final String LIT_TAG = "lit";
    private static final String FREE_TAG = "free";
    private static final String PAID_TAG = "paid";

    private boolean lit;
    /** Lit by a player in creative mode, who never pays. */
    private boolean free;
    /** Seconds of the whole circle that are paid for and not used. */
    private double paid;

    // Not saved.
    private boolean unpaid;
    private double share = 1.0D;
    /** What pushes in this second, when the circle leaves that to chance. */
    private Luck.Outcome lots;

    public boolean lit() {
        return lit;
    }

    public boolean shines() {
        return lit && !unpaid;
    }

    public double paid() {
        return paid;
    }

    /**
     * True for a circle that can go on by itself. A push of whoever touches it, or along their gaze, needs them, and a count has
     * its own moment.
     */
    public static boolean goesOn(CircleReading circle) {
        return circle.found() && circle.notice().isEmpty() && circle.phrases().stream().allMatch(phrase -> phrase.kind() == Phrase.Kind.PUSH && phrase.who() != Sign.SELF
                && switch (phrase.where()) {
                    case UP, STEP, TOWARD, AWAY, CHORD -> true;
                    default -> false;
                } && (phrase.answer(Question.HOW_MUCH) instanceof Answer.Usual || phrase.answer(Question.HOW_MUCH) instanceof Answer.Symbol));
    }

    /** Starts it, or says why not. A refusal costs nothing. */
    public ProgramExecutionResult light(ServerLevel level, RuneAnchorBlockEntity anchor, @Nullable ServerPlayer lighter) {
        BlockPos pos = anchor.getBlockPos();
        Optional<ProgramExecutionResult> refusal = ProgramExecutor.refusal(anchor.now(level).orElseThrow(), level);
        if (refusal.isPresent()) {
            return refusal.get();
        }
        boolean creative = lighter != null && lighter.getAbilities().instabuild;
        if (!creative && paid <= 0.0D) {
            ProgramExecutionResult payment = CirclePayment.light(level, pos, CirclePayment.price(anchor.written(level).orElseThrow()));
            if (!payment.success()) {
                return payment;
            }
            paid += Prices.MOVED_SECONDS.count();
        }
        lit = true;
        free = creative;
        unpaid = false;
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.7F, 1.4F);
        return new ProgramExecutionResult(true, KEY + "lit", List.of(Prices.MOVED_SECONDS.count()), Map.of(), Map.of());
    }

    /** What is paid stays. */
    public ProgramExecutionResult putOut(ServerLevel level, BlockPos pos) {
        lit = false;
        free = false;
        unpaid = false;
        level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.7F, 1.4F);
        return ProgramExecutionResult.success(KEY + "put_out");
    }

    /** The Anchor says something else now. */
    public void forget(ServerLevel level, BlockPos pos) {
        if (lit) {
            putOut(level, pos);
        }
        paid = 0.0D;
    }

    /** @return true when something changed that has to be saved */
    public boolean tick(ServerLevel level, RuneAnchorBlockEntity anchor) {
        long time = level.getGameTime();
        if (!lit || time % EVERY != 0L) {
            return false;
        }
        BlockPos pos = anchor.getBlockPos();
        if (!anchor.isMovedPush(level)) {
            putOut(level, pos);
            return true;
        }
        CircleReading now = anchor.helped(level).orElse(null);
        if (now == null) {
            return false;
        }
        boolean second = time % SECOND == 0L;
        if (second) {
            share = share(anchor.written(level).orElse(now), now);
        }
        double scale = DimensionConstantsServices.forPlace(level, Vec3.atCenterOf(pos)).rangeScale();
        double until = CorrespondenceRitual.plainReach(now.until()) * scale;
        List<List<LivingEntity>> all = now.phrases().stream().map(phrase -> CorrespondenceRitual.served(level, Vec3.atCenterOf(pos), now.from() * scale, until, now.outline().scaled(scale), phrase)).toList();
        if (all.stream().allMatch(List::isEmpty)) {
            show(level, pos, now, until);
            return false;
        }
        List<List<LivingEntity>> found = all.stream().map(creatures -> CorrespondenceRitual.few(now, creatures)).toList();
        double part = found.stream().mapToInt(List::size).sum() / (double) all.stream().mapToInt(List::size).sum();
        if (!free && !pays(level, anchor, part, second && time / SECOND % PAY_SECONDS == 0L)) {
            return false;
        }
        if (second || lots == null) {
            lots = now.luck().drawn(now.phrases().size(), level.random.nextDouble());
        }
        for (int i = 0; i < found.size(); i++) {
            if (!lots.has(i)) {
                continue;
            }
            Phrase phrase = now.phrases().get(i);
            double strength = phrase.dots(Question.HOW_MUCH, CircleProgram.USUAL_DOTS) * Ranges.PUSH_CREATURES.now() / CircleProgram.DOTS;
            for (LivingEntity creature : found.get(i)) {
                way(level, pos, Vec3.atCenterOf(pos), Vec3.ZERO, now, phrase, creature.position(), step(creature, now)).ifPresent(way -> push(creature, way, strength));
            }
        }
        show(level, pos, now, until);
        return true;
    }

    /** How much of the price of the whole circle this moment of it costs, for all that it finds. */
    private static double share(CircleReading written, CircleReading now) {
        int whole = CirclePayment.price(written).points();
        return whole == 0 ? 1.0D : Math.min(1.0D, CirclePayment.price(now.forAll()).points() / (double) whole);
    }

    /** The mean of a whole round, in hundredths. */
    public static int mean(CircleReading written, Overhead over) {
        int beats = Math.max(1, over.ticks() / SECOND);
        double sum = 0.0D;
        for (int i = 0; i < beats; i++) {
            sum += share(written, over.at(written, (long) i * SECOND));
        }
        return (int) Math.round(100.0D * sum / beats);
    }

    static double shareNow(CircleReading written, CircleReading now) {
        return share(written, now);
    }

    /** @param part of those that it finds get it */
    private boolean pays(ServerLevel level, RuneAnchorBlockEntity anchor, double part, boolean tries) {
        if (paid <= 0.0D) {
            if (unpaid && !tries) {
                return false;
            }
            if (!CirclePayment.renew(level, anchor.getBlockPos(), CirclePayment.price(anchor.written(level).orElseThrow())).success()) {
                if (!unpaid) {
                    level.playSound(null, anchor.getBlockPos(), SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 0.7F);
                }
                unpaid = true;
                return false;
            }
            unpaid = false;
            paid += Prices.MOVED_SECONDS.count();
        }
        paid -= share * part * EVERY / SECOND;
        return true;
    }

    /** Where a phrase pushes to from there, one block long. Clockwise from above is a turn to the right. */
    static Optional<Vec3> way(ServerLevel level, BlockPos anchor, CircleReading circle, Phrase phrase, Vec3 from) {
        return way(level, anchor, Vec3.atCenterOf(anchor), Vec3.ZERO, circle, phrase, from);
    }

    /** Where somebody goes now, as it was before the turns of the frames. */
    private static Spot step(LivingEntity creature, CircleReading circle) {
        Vec3 going = creature.getRootVehicle().getDeltaMovement();
        double turn = turn(circle);
        return new Spot(going.x * Math.cos(turn) + going.z * Math.sin(turn), going.z * Math.cos(turn) - going.x * Math.sin(turn));
    }

    private static double turn(CircleReading circle) {
        return circle.frames().stream().mapToDouble(frame -> 2.0D * Math.PI * frame.step() / frame.corners()).sum();
    }

    /**
     * @param middle what somebody is pushed away from
     * @param side   where to, for somebody who stands on that very point, and for a chord on a line of blocks
     */
    static Optional<Vec3> way(ServerLevel level, BlockPos anchor, Vec3 middle, Vec3 side, CircleReading circle, Phrase phrase, Vec3 from) {
        return way(level, anchor, middle, side, circle, phrase, from, Spot.CENTER);
    }

    private static Optional<Vec3> way(ServerLevel level, BlockPos anchor, Vec3 middle, Vec3 side, CircleReading circle, Phrase phrase, Vec3 from, Spot going) {
        if (phrase.where() == Sign.UP) {
            return Optional.of(new Vec3(0.0D, 1.0D, 0.0D));
        }
        Vec3 way = switch (phrase.where()) {
            case STEP -> new Vec3(0.0D, 0.0D, -1.0D);
            case CHORD -> {
                if (phrase.chord().filter(Chord::isLine).isPresent()) {
                    yield side;
                }
                Chord bent = phrase.chord().filter(chord -> chord.each() && chord.curve() != null).orElse(null);
                Optional<Double> own = bent == null ? phrase.chord().flatMap(Chord::direction) : bent.direction(new Spot(from.x - middle.x, from.z - middle.z), going);
                if (bent != null && own.isEmpty()) {
                    yield Vec3.ZERO;
                }
                double angle = own.orElse(0.0D);
                yield new Vec3(Math.sin(angle), 0.0D, -Math.cos(angle));
            }
            case TOWARD -> PlaceValues.way(level, anchor, phrase.toward()).orElse(Vec3.ZERO);
            default -> {
                Vec3 away = from.subtract(middle).multiply(1.0D, 0.0D, 1.0D).normalize();
                yield away.equals(Vec3.ZERO) ? side : away;
            }
        };
        double turn = turn(circle);
        Vec3 turned = new Vec3(way.x * Math.cos(turn) - way.z * Math.sin(turn), way.y, way.x * Math.sin(turn) + way.z * Math.cos(turn));
        return turned.lengthSqr() < 1.0E-6D ? Optional.empty() : Optional.of(turned);
    }

    /** What already goes out faster is left alone, so that pushes never add up. */
    static void push(LivingEntity creature, Vec3 way, double strength) {
        Entity moved = creature.getRootVehicle();
        if (moved instanceof ServerPlayer || moved.hasPassenger(rider -> rider instanceof ServerPlayer)) {
            return;
        }
        double lacks = strength - moved.getDeltaMovement().dot(way);
        if (lacks > 0.0D) {
            moved.setDeltaMovement(moved.getDeltaMovement().add(way.scale(lacks)));
            moved.hasImpulse = true;
            moved.hurtMarked = true;
        }
    }

    /** A ray that goes where the first push goes, which is what turns. */
    private static void show(ServerLevel level, BlockPos pos, CircleReading now, double until) {
        Vec3 heart = Vec3.atCenterOf(pos).add(0.0D, 1.0D, 0.0D);
        Phrase first = now.phrases().getFirst();
        if (first.where() == Sign.AWAY) {
            level.sendParticles(ParticleTypes.END_ROD, heart.x, heart.y, heart.z, 2, until / 3.0D, 0.1D, until / 3.0D, 0.0D);
            return;
        }
        way(level, pos, now, first, heart).ifPresent(way -> {
            for (int i = 1; i <= SPARKS; i++) {
                Vec3 at = heart.add(way.scale(until * i / SPARKS));
                level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        });
    }

    public List<Component> describe() {
        List<Component> lines = new ArrayList<>();
        if (lit) {
            lines.add(free ? Component.translatable(KEY + "runs_free") : unpaid ? Component.translatable(KEY + "unpaid") : Component.translatable(KEY + "runs", (int) Math.ceil(Math.max(0.0D, paid))));
        } else {
            lines.add(Component.translatable(KEY + "ready", Prices.MOVED_SECONDS.count()));
        }
        return lines;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(LIT_TAG, lit);
        tag.putBoolean(FREE_TAG, free);
        tag.putDouble(PAID_TAG, paid);
        return tag;
    }

    public void load(CompoundTag tag) {
        lit = tag.getBoolean(LIT_TAG);
        free = tag.getBoolean(FREE_TAG);
        paid = Math.clamp(tag.getDouble(PAID_TAG), -1.0D, Prices.MOVED_SECONDS.count());
    }
}
