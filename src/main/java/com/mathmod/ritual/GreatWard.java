package com.mathmod.ritual;

import com.mathmod.acquisition.MathModServerConfig;
import com.mathmod.block.RemainderSettings;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Sign;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatReading;
import com.mathmod.great.GreatShell;
import com.mathmod.great.GreatWords;
import com.mathmod.great.WardView;
import com.mathmod.great.WardView.State;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.scene.Gauge;
import com.mathmod.scene.Gauge.Kind;
import com.mathmod.errand.ErrandReport.Mood;
import com.mathmod.drawing.Mark;
import com.mathmod.great.GreatProfile;
import com.mathmod.great.Outline;
import com.mathmod.knowledge.Trial;
import com.mathmod.tables.Ranges;
import com.mathmod.tables.RitualSwitch;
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
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * The Ward of a great square. Only its shell works: what touches it is pushed out, and nothing looks at what is far from it on
 * either side. Those who signed the Roll pass, and get the states inside. It never loads a chunk.
 */
public final class GreatWard {
    static final String KEY = GreatWords.KEY + "ward.";
    /** Ticks between two looks at what touches the shell. */
    public static final int PUSH_TICKS = 2;
    /** Beats between two tries to pay. */
    private static final int PAY_BEATS = 5;
    private static final int SPARK_TICKS = 10;
    private static final int MINUTE = 60 * 20;
    /** Blocks to each side of the shell where something touches it. */
    private static final double SLACK = 1.5D;
    private static final String LIT_TAG = "lit";
    private static final String FREE_TAG = "free";
    private static final String PAID_TAG = "paid";
    private static final String UNPAID_TAG = "unpaid";
    private static final String BROKEN_TAG = "broken";
    private static final String START_TAG = "start";
    private static final String AUTOMATIC_TAG = "automatic";

    private boolean lit;
    /** Lit by a player in creative mode, who never pays. */
    private boolean free;
    /** Lit without a hand, so the server says whether it may give something to people. */
    private boolean automatic;
    /** Ticks that are paid for and not used. They stay when the Ward goes out. */
    private int paid;
    /** True while it waits for a payment that nobody could make. */
    private boolean unpaid;
    /** Ticks since something of the figure is gone, or 0. */
    private int broken;
    /** When it was lit. */
    private long start;

    // Not saved, because the first beat reads the corners again.
    @Nullable
    private WardPlan plan;
    private int beats;
    /** The shell on its way to the size that the plan says. */
    @Nullable
    private GreatShell now;
    /** People of the Roll who are inside. */
    private int inside;
    private final KeptStates states = new KeptStates();

    public boolean lit() {
        return lit;
    }

    /** True while it is at work, or would be if somebody came. */
    public boolean shines() {
        return lit && !unpaid && RitualSwitch.WARD.on();
    }

    /** Ticks that are paid for and not used. */
    public int paid() {
        return paid;
    }

    /** How far it would reach and what that costs, for whoever compares. Wards of one shape are the same one in two sizes. */
    public Optional<Trial> trial(ServerLevel level, RuneAnchorBlockEntity middle) {
        WardPlan plan = lit || middle.profile().isEmpty() ? null : WardPlan.read(level, middle).plan();
        if (plan == null) {
            return Optional.empty();
        }
        GreatProfile profile = middle.profile().orElseThrow();
        String shape = profile.drawn() + (profile.round() ? "" : " " + profile.radius() + " " + profile.outline().map(Outline::toString).orElse("")) + " " + profile.motion();
        return Optional.of(new Trial("ward:" + Integer.toHexString(shape.hashCode()), Map.of("reach", ProgramMessageComponents.number(rounded(plan.whole().reach())).getString()),
                Map.of("cost", Double.toString(rounded(plan.perHour())))));
    }

    /** Lights it or puts it out. Only for somebody of the Roll, when it is a person who asks. */
    public ProgramExecutionResult touch(ServerLevel level, RuneAnchorBlockEntity middle, @Nullable ServerPlayer toucher) {
        WardPlan.Found found = WardPlan.read(level, middle);
        WardPlan now = found.plan() != null ? found.plan() : lit ? plan : null;
        boolean creative = toucher != null && toucher.getAbilities().instabuild;
        if (now == null && !lit) {
            return found.refusal();
        }
        if (toucher != null && !creative && (now == null || !now.people().has(toucher.getUUID()))) {
            return ProgramExecutionResult.failure(KEY + "only_signed");
        }
        BlockPos pos = middle.getBlockPos();
        if (lit) {
            goOut(level, pos);
            return ProgramExecutionResult.success(KEY + "put_out");
        }
        if (!creative && paid <= 0) {
            paid = now.pay(level, pos);
            if (paid <= 0) {
                return now.cistern().isPresent() ? ProgramExecutionResult.failure(KEY + "cistern_empty")
                        : ProgramExecutionResult.failure(KEY + "no_payment", RemainderSettings.current().amethystPrice());
            }
        }
        plan = now;
        lit = true;
        free = creative;
        automatic = AutomaticMagic.is(toucher);
        unpaid = false;
        broken = 0;
        beats = 0;
        start = level.getGameTime();
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 0.8F);
        return new ProgramExecutionResult(true, KEY + "lit", List.of(blocks(now.shell()), ProgramMessageComponents.number(rounded(now.perHour()))), Map.of(), Map.of());
    }

    private void goOut(ServerLevel level, BlockPos pos) {
        lit = false;
        free = false;
        automatic = false;
        unpaid = false;
        broken = 0;
        plan = null;
        now = null;
        inside = 0;
        level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.0F, 0.8F);
    }

    /** The figure is gone. */
    public void forget(ServerLevel level, BlockPos pos) {
        if (lit) {
            goOut(level, pos);
        }
        paid = 0;
    }

    // ---- what it does

    /** Reads the corners again, pays, and gives those of the Roll what is kept. @return true when something changed that has to be saved */
    public boolean beat(ServerLevel level, RuneAnchorBlockEntity middle) {
        GreatFigure figure = middle.great().orElse(null);
        if (!lit || !RitualSwitch.WARD.on() || figure == null || !WardPlan.loaded(level, middle.getBlockPos(), figure)) {
            return false;
        }
        BlockPos pos = middle.getBlockPos();
        WardPlan now = WardPlan.read(level, middle).plan();
        if (now == null) {
            if (broken == 0) {
                level.playSound(null, pos, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 1.0F, 0.5F);
            }
            broken += CorrespondenceRitual.BEAT;
            if (broken > Ranges.WARD_PATIENCE.ticks()) {
                goOut(level, pos);
                return true;
            }
        } else {
            plan = now;
            broken = 0;
        }
        if (plan == null || !formed(level)) {
            return true;
        }
        if (this.now == null) {
            grow();
        }
        List<ServerPlayer> people = level.players().stream().filter(player -> player.isAlive() && !player.isSpectator() && plan.people().has(player.getUUID())
                && holds(pos, player)).toList();
        inside = people.size();
        if (inside == 0 || !plan.acts() || !free && !pays(level, pos)) {
            return true;
        }
        // Those inside signed the Roll of the Ward.
        boolean gives = !automatic || MathModServerConfig.automaticMagicOnPeople().allows(false, true);
        for (Phrase phrase : plan.circle().phrases()) {
            if (gives && phrase.kind() == Phrase.Kind.KEEP && phrase.who() == Sign.SELF) {
                states.give(level, pos, plan.circle(), plan.atLevel(phrase), people);
            }
        }
        return true;
    }

    private boolean pays(ServerLevel level, BlockPos pos) {
        if (paid <= 0) {
            if (unpaid && beats++ % PAY_BEATS != 0) {
                return false;
            }
            paid = plan.pay(level, pos);
            if (paid <= 0) {
                if (!unpaid) {
                    level.playSound(null, pos, SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 0.7F);
                }
                unpaid = true;
                return false;
            }
            unpaid = false;
        }
        paid -= plan.used(now);
        return true;
    }

    /** Pushes what touches the shell, and gives it what is kept on others. */
    public void tick(ServerLevel level, BlockPos pos) {
        if (level.getGameTime() % PUSH_TICKS != 0L || plan == null) {
            return;
        }
        grow();
        if (!works(level)) {
            return;
        }
        boolean outsiders = MathModServerConfig.wardPushesOutsiders();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof LivingEntity creature && creature.isAlive() && touches(pos, creature)) {
                if (creature instanceof ServerPlayer player) {
                    if (outsiders && !player.isSpectator() && !player.getAbilities().instabuild && !plan.people().has(player.getUUID())) {
                        push(level, pos, player, plan.circle().phrases().stream().filter(phrase -> phrase.kind() == Phrase.Kind.PUSH).mapToDouble(plan::strength).max().orElse(0.0D));
                    }
                } else {
                    act(level, pos, creature);
                }
            }
        }
    }

    private void grow() {
        GreatShell to = plan.shell();
        if (now == null || !now.profile().equals(to.profile())) {
            now = to;
        } else if (now.reach() != to.reach()) {
            now = new GreatShell(to.profile(), GreatShell.toward(now.reach(), to.reach(), PUSH_TICKS));
        }
    }

    /** Blocks from the middle to the shell now. */
    public double reach() {
        return now == null ? 0.0D : now.reach();
    }

    private void act(ServerLevel level, BlockPos pos, LivingEntity creature) {
        double strength = 0.0D;
        for (Phrase phrase : plan.circle().phrases()) {
            if (phrase.who() == Sign.SELF || !CorrespondenceRitual.is(phrase.who(), creature)) {
                continue;
            }
            if (phrase.kind() == Phrase.Kind.PUSH) {
                strength = Math.max(strength, plan.strength(phrase));
            } else {
                states.give(level, pos, plan.circle(), plan.atLevel(phrase), List.of(creature));
            }
        }
        if (strength > 0.0D) {
            push(level, pos, creature, strength);
        }
    }

    /** What already goes out faster is left alone, so that pushes never add up. */
    private void push(ServerLevel level, BlockPos pos, LivingEntity creature, double strength) {
        Entity moved = creature.getRootVehicle();
        for (Entity rider : moved.getIndirectPassengers()) {
            // What carries somebody who passes goes with them.
            if (rider instanceof ServerPlayer player && (plan.people().has(player.getUUID()) || !MathModServerConfig.wardPushesOutsiders())) {
                return;
            }
        }
        Vec3 from = from(pos, creature);
        double[] way = now.outward(from.x, from.y, from.z);
        Vec3 out = new Vec3(way[0], way[1], way[2]);
        double lacks = strength - moved.getDeltaMovement().dot(out);
        if (lacks <= 0.0D) {
            return;
        }
        moved.setDeltaMovement(moved.getDeltaMovement().add(out.scale(lacks)));
        moved.hasImpulse = true;
        moved.hurtMarked = true;
        if (level.getGameTime() % SPARK_TICKS == 0L) {
            level.sendParticles(ParticleTypes.END_ROD, creature.getX(), creature.getY(0.5D), creature.getZ(), 4, 0.2D, 0.3D, 0.2D, 0.02D);
        }
    }

    private boolean touches(BlockPos pos, Entity entity) {
        Vec3 from = from(pos, entity);
        return now != null && now.touches(from.x, from.y, from.z, SLACK);
    }

    private boolean holds(BlockPos pos, Entity entity) {
        Vec3 from = from(pos, entity);
        return now != null && now.holds(from.x, from.y, from.z);
    }

    private static Vec3 from(BlockPos pos, Entity entity) {
        return new Vec3(entity.getX(), entity.getY(0.5D), entity.getZ()).subtract(Vec3.atCenterOf(pos));
    }

    private boolean formed(ServerLevel level) {
        return level.getGameTime() - start >= plan.shell().forming();
    }

    private boolean works(ServerLevel level) {
        State state = state(level);
        // It waits for the repair with what it knew before.
        return state == State.WORKS || state == State.BROKEN && !unpaid && inside > 0 && plan.acts();
    }

    private State state(ServerLevel level) {
        return !formed(level) ? State.FORMING : !RitualSwitch.WARD.on() ? State.RESTS : broken > 0 ? State.BROKEN : unpaid ? State.UNPAID : inside == 0 || !plan.acts() ? State.RESTS : State.WORKS;
    }

    // ---- what it shows

    /** Empty while it is not lit. After the world was loaded, only the first beat tells. */
    public Optional<WardView> view(ServerLevel level) {
        return lit && plan != null ? Optional.of(new WardView(plan.shell(), state(level), start)) : Optional.empty();
    }

    /** How it goes, for a player who inspects it. */
    public List<Component> describe(ServerLevel level, RuneAnchorBlockEntity middle) {
        WardPlan.Found found = WardPlan.read(level, middle);
        List<Component> lines = new ArrayList<>();
        if (found.refusal() != null) {
            lines.add(ProgramMessageComponents.executionResult(found.refusal()));
        }
        if (!lit) {
            if (found.plan() != null) {
                lines.add(Component.translatable(KEY + "ready", found.plan().people().signatures().size()));
                lines.add(price(level, found.plan()));
            }
            if (paid > 0) {
                lines.add(Component.translatable(KEY + "still_paid", minutes(paid)));
            }
            return lines;
        }
        if (plan == null) {
            return lines;
        }
        State state = state(level);
        if (RitualSwitch.WARD.on()) {
            lines.add(stateLine(state));
        }
        if (state == State.BROKEN) {
            lines.add(Component.translatable(KEY + "broken_left", Math.max(0, Ranges.WARD_PATIENCE.ticks() - broken) / 20));
        }
        lines.add(Component.translatable(KEY + "inside", inside, plan.people().signatures().size()));
        if (automatic && !MathModServerConfig.automaticMagicOnPeople().allows(false, true)) {
            lines.add(Component.translatable("automatic.mathmod.ward", Component.translatable(MathModServerConfig.automaticMagicOnPeople().translationKey())));
        }
        plan.level().ifPresent(dots -> lines.add(Component.translatable(KEY + "level", dots, Mark.MOST_DOTS)));
        if (plan.gain() > 1.0D) {
            lines.add(Component.translatable(KEY + "gain", ProgramMessageComponents.number(plan.gain())));
        }
        if (free) {
            lines.add(Component.translatable(KEY + "free"));
        } else {
            lines.add(price(level, plan));
            lines.add(Component.translatable(KEY + "paid", minutes(paid)));
        }
        return lines;
    }

    /** One line about how it goes, or nothing while it is not lit. */
    public Optional<Component> line(ServerLevel level) {
        return lit && plan != null ? Optional.of(stateLine(state(level))) : Optional.empty();
    }

    private static Component stateLine(State state) {
        return Component.translatable(KEY + "state." + state.name().toLowerCase(Locale.ROOT));
    }

    public Mood mood(ServerLevel level) {
        return !lit || plan == null ? Mood.WAITS : switch (state(level)) {
            case WORKS -> Mood.WORKS;
            case FORMING, RESTS -> Mood.WAITS;
            case UNPAID, BROKEN -> Mood.STOPPED;
        };
    }

    private static Component price(ServerLevel level, WardPlan plan) {
        Component price = ProgramMessageComponents.number(rounded(plan.perHour()));
        return plan.stored(level).isPresent() ? Component.translatable(KEY + "price_cistern", price, plan.stored(level).getAsInt()) : Component.translatable(KEY + "price", price);
    }

    /** How each corner goes. */
    List<Gauge> gauges(ServerLevel level, GreatFigure figure, GreatReading reading) {
        if (!lit || plan == null) {
            return List.of();
        }
        Mood mood = mood(level);
        List<Gauge> gauges = new ArrayList<>();
        for (GreatReading.Corner corner : reading.corners()) {
            if (corner.question() == null || corner.given().isEmpty()) {
                continue;
            }
            var spot = figure.corner(corner.index());
            gauges.add(switch (corner.question()) {
                case WHO -> Gauge.of(spot, mood, Kind.SERVED, inside);
                case STATE -> Gauge.state(spot, mood);
                case LEVEL -> plan.level().isPresent() ? Gauge.of(spot, mood, Kind.VALUE, plan.level().getAsInt(), Mark.MOST_DOTS, plan.level().getAsInt() + "/" + Mark.MOST_DOTS)
                        : new Gauge(spot, mood, Kind.GAIN, Gauge.WHOLE, "x" + String.format(Locale.ROOT, "%.1f", plan.gain()).replace(".0", ""));
                case HOW_LONG -> free ? Gauge.state(spot, mood)
                        : Gauge.of(spot, mood, Kind.REMAINDER, plan.stored(level).orElse(0), RemainderSettings.current().cisternCapacity(), Gauge.number(plan.stored(level).orElse(0)));
                // Other figures ask the others.
                default -> Gauge.state(spot, mood);
            });
        }
        return gauges;
    }

    private static long blocks(GreatShell shell) {
        return Math.round(shell.widest());
    }

    private static double rounded(double value) {
        return Math.round(value * 10.0D) / 10.0D;
    }

    private static long minutes(int ticks) {
        return Math.ceilDiv(Math.max(0, ticks), MINUTE);
    }

    // ---- saving

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(LIT_TAG, lit);
        tag.putBoolean(FREE_TAG, free);
        tag.putInt(PAID_TAG, paid);
        tag.putBoolean(UNPAID_TAG, unpaid);
        tag.putBoolean(AUTOMATIC_TAG, automatic);
        tag.putInt(BROKEN_TAG, broken);
        tag.putLong(START_TAG, start);
        return tag;
    }

    public void load(CompoundTag tag) {
        lit = tag.getBoolean(LIT_TAG);
        free = tag.getBoolean(FREE_TAG);
        paid = Math.max(0, tag.getInt(PAID_TAG));
        unpaid = tag.getBoolean(UNPAID_TAG);
        automatic = tag.getBoolean(AUTOMATIC_TAG);
        broken = Math.max(0, tag.getInt(BROKEN_TAG));
        start = tag.getLong(START_TAG);
    }
}
