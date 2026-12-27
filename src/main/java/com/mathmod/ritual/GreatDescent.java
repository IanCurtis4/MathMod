package com.mathmod.ritual;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.Spot;
import com.mathmod.errand.ErrandReport.Mood;
import com.mathmod.great.Descent;
import com.mathmod.great.Descent.Column;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatReading;
import com.mathmod.great.GreatWords;
import com.mathmod.network.DescentPayload;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.CirclePrice;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.scene.Gauge;
import com.mathmod.tables.Balance;
import com.mathmod.tables.Knob;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import com.mathmod.tables.RitualSwitch;
import com.mathmod.terrain.LongDig;
import com.mathmod.terrain.TerrainWork;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * The drill of Riemann: a great triangle with a pole over its axis. It is a bet. The drill goes down one sheet after the other and
 * only looks for ore, and each sheet costs twice as much as the one before. After each one somebody decides whether it comes back
 * or goes deeper. What it found is taken out only on its way back. When it stops before that, nothing in the world has changed, and
 * what was paid is lost.
 */
public final class GreatDescent {
    private static final String KEY = GreatWords.KEY + "descent.";
    static final String LOOK = KEY + "look";
    /** The most blocks that it can carry, since the Anchor has to remember each of them. */
    static final int MOST_FOUND = 4_096;
    private static final int BACK_SIGNAL = 15;
    /** The way back is paid already. */
    private static final CirclePrice FREE = new CirclePrice(0, Map.of(), Map.of(), Map.of());

    /**
     * What a bet costs and how long it takes. It is kept from its start to its end, so that nobody who already pays gets another
     * price after a pack changed it.
     *
     * @param points of one payment on the first sheet
     * @param every  seconds between two payments
     * @param times  how many payments of the sheet before each next one takes
     * @param turn   seconds for each sheet
     * @param grace  seconds without payment after which the bet is lost
     * @param decide seconds to decide whether it goes deeper. After them it comes back by itself
     */
    record Terms(int points, int every, int times, int turn, int grace, int decide) {
        static Terms now() {
            return new Terms(Prices.RIEMANN_POINTS.count(), Prices.RIEMANN_SECONDS.count(), Prices.RIEMANN_TIMES.count(),
                    Ranges.SHEET_SECONDS.count(), Ranges.GRACE_SECONDS.count(), Ranges.DECIDE_SECONDS.count());
        }

        /** A bet from before packs could change this has none, and began with those of the mod. */
        private static Terms load(CompoundTag tag) {
            return new Terms(number(tag, "points", Prices.RIEMANN_POINTS, Balance.own(Prices.RIEMANN_POINTS)), number(tag, "every", Prices.RIEMANN_SECONDS, Balance.own(Prices.RIEMANN_SECONDS)),
                    number(tag, "times", Prices.RIEMANN_TIMES, Balance.own(Prices.RIEMANN_TIMES)), number(tag, "turn", Ranges.SHEET_SECONDS, Balance.own(Ranges.SHEET_SECONDS)),
                    number(tag, "grace", Ranges.GRACE_SECONDS, Balance.own(Ranges.GRACE_SECONDS)), number(tag, "decide", Ranges.DECIDE_SECONDS, Balance.own(Ranges.DECIDE_SECONDS)));
        }

        private static int number(CompoundTag tag, String name, Knob knob, double own) {
            return tag.contains(name) ? (int) Math.clamp(tag.getInt(name), knob.least(), knob.most()) : (int) own;
        }

        private CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putInt("points", points);
            tag.putInt("every", every);
            tag.putInt("times", times);
            tag.putInt("turn", turn);
            tag.putInt("grace", grace);
            tag.putInt("decide", decide);
            return tag;
        }

        /** Payments at one time, on this sheet. @param sheet from 0 for the first one */
        int pieces(int sheet) {
            int pieces = 1;
            for (int i = 0; i < sheet; i++) {
                pieces *= times;
            }
            return pieces;
        }

        /** What the whole sheet costs. */
        int price(int sheet) {
            return points * pieces(sheet) * Math.ceilDiv(turn, every);
        }
    }

    enum State {
        STILL,
        /** It looks for ore, and pays. */
        SINKS,
        /** A sheet is done, and somebody has to decide. */
        WAITS,
        /** It takes out what it found. Nothing can be lost any more. */
        RISES
    }

    private State state = State.STILL;
    /** Those of the bet that runs, or {@code null} while there is none. */
    @Nullable
    private Terms terms;
    /** From 0 for the first one. */
    private int sheet;
    /** Beats of this turn that are done. */
    private int turned;
    /** Pieces of the payment that are still open. */
    private int owed;
    private int spent;
    /** Beats without payment, or beats in which somebody could decide. */
    private int waited;
    /** The next turn for which nobody has asked for a payment yet. */
    private boolean asked;
    private final List<BlockPos> found = new ArrayList<>();
    @Nullable
    private UUID bettor;
    @Nullable
    private BlockPos chest;
    private final LongDig dig = new LongDig();

    // Not saved, because it is found again.
    @Nullable
    private DrillPlan plan;
    @Nullable
    private Descent measured;
    private List<Column> columns = List.of();
    /** The way back, from the deepest one up. */
    private List<BlockPos> back = List.of();
    private boolean unloaded;
    @Nullable
    private UUID shownTo;
    @Nullable
    private DrillPlan shown;
    private long shownAt;
    private int told;

    State state() {
        return state;
    }

    int sheet() {
        return sheet;
    }

    int spent() {
        return spent;
    }

    List<BlockPos> found() {
        return found;
    }

    LongDig dig() {
        return dig;
    }

    /** True while there is a bet, or something to bring back. */
    public boolean active() {
        return state != State.STILL;
    }

    public boolean shines() {
        return RitualSwitch.DESCENT.on() && (state == State.SINKS && owed == 0 && !unloaded || state == State.WAITS || state == State.RISES && dig.digs() && dig.waits().isEmpty());
    }

    /** True when a touch would only stop it, or give the bet up. */
    public boolean ends() {
        return state == State.SINKS || state == State.RISES && dig.digs();
    }

    Terms terms() {
        return terms == null ? Terms.now() : terms;
    }

    /** @param sheet from 0 for the first one */
    int price(int sheet) {
        return terms().price(sheet);
    }

    /** Sheets that fit between the Anchor and the bottom of the world. */
    private static int fits(ServerLevel level, BlockPos pos) {
        return Math.min(Ranges.SHEETS.count(), Descent.sheets(pos.getY() - level.getMinBuildHeight()));
    }

    private static DrillPlan.Found ready(ServerLevel level, RuneAnchorBlockEntity middle) {
        DrillPlan.Found read = DrillPlan.read(level, middle);
        return read.plan() == null ? read
                : read.plan().chest() == null ? refused(DrillPlan.KEY + "needs_chest")
                : fits(level, middle.getBlockPos()) == 0 ? refused(KEY + "no_depth")
                : read.plan().level().orElse(1) == 0 ? refused(KEY + "no_sheets") : read;
    }

    private static DrillPlan.Found refused(String key) {
        return new DrillPlan.Found(null, ProgramExecutionResult.failure(key));
    }

    /** Shows the bet, starts it, goes deeper, or gives it up. Only a person does, and while it goes down only the one who bets. */
    public ProgramExecutionResult touch(ServerLevel level, RuneAnchorBlockEntity middle, @Nullable ServerPlayer toucher) {
        BlockPos pos = middle.getBlockPos();
        if (toucher == null || toucher instanceof FakePlayer) {
            return ProgramExecutionResult.failure(DrillPlan.KEY + "in_person");
        }
        if ((state == State.SINKS || state == State.WAITS) && !toucher.getUUID().equals(bettor)) {
            return ProgramExecutionResult.failure(KEY + "not_yours");
        }
        if (state == State.WAITS) {
            // Not at once, because this hand may have meant something else.
            if (waited > 1) {
                sink(level, pos, sheet + 1);
                return said("deeper", sheet + 1, price(sheet));
            }
            return said("offer_short", price(sheet + 1));
        }
        if (state == State.SINKS) {
            if (!seen(level, toucher, null)) {
                return said("give_up", spent);
            }
            lose(level, pos, Component.translatable(KEY + "lost.given_up"));
            return said("given_up");
        }
        if (state == State.RISES && dig.digs()) {
            dig.stop();
            return said("paused", dig.taken(), found.size());
        }
        if (!toucher.getAbilities().mayBuild || !level.mayInteract(toucher, pos)) {
            return ProgramExecutionResult.failure(DrillPlan.KEY + "may_not_build");
        }
        DrillPlan.Found read = ready(level, middle);
        if (read.plan() == null) {
            return read.refusal();
        }
        if (state == State.RISES) {
            dig.start(toucher);
            return said("goes_on", found.size() - dig.passed());
        }
        if (!seen(level, toucher, read.plan().still())) {
            if (shownAt == level.getGameTime()) {
                lines(level, pos, read.plan()).forEach(toucher::sendSystemMessage);
                PacketDistributor.sendToPlayer(toucher, new DescentPayload(pos, Descent.of(read.plan().gallery())));
            }
            return ProgramExecutionResult.success(LOOK);
        }
        return start(level, middle, toucher);
    }

    private static ProgramExecutionResult said(String key, Object... arguments) {
        return new ProgramExecutionResult(true, KEY + key, List.of(arguments), Map.of(), Map.of());
    }

    /** True for the second touch of the same person, who had the time to read what the first one said. */
    private boolean seen(ServerLevel level, ServerPlayer toucher, @Nullable DrillPlan what) {
        long since = level.getGameTime() - shownAt;
        if (!toucher.getUUID().equals(shownTo) || !Objects.equals(what, shown) || since > GreatDrill.ASKED || since < 0L) {
            shownTo = toucher.getUUID();
            shown = what;
            shownAt = level.getGameTime();
            return false;
        }
        return since >= GreatDrill.READ;
    }

    /** For somebody who already saw what it would do. */
    ProgramExecutionResult start(ServerLevel level, RuneAnchorBlockEntity middle, ServerPlayer toucher) {
        DrillPlan.Found read = ready(level, middle);
        if (read.plan() == null) {
            return read.refusal();
        }
        clear();
        plan = read.plan();
        chest = plan.chest();
        bettor = toucher.getUUID();
        terms = Terms.now();
        sink(level, middle.getBlockPos(), 0);
        return said("started");
    }

    private void sink(ServerLevel level, BlockPos pos, int next) {
        state = State.SINKS;
        sheet = next;
        turned = 0;
        owed = 0;
        waited = 0;
        asked = false;
        shownTo = null;
        level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.0F, 0.5F);
    }

    private void clear() {
        state = State.STILL;
        found.clear();
        back = List.of();
        dig.load(new CompoundTag());
        spent = 0;
        sheet = 0;
        turned = 0;
        owed = 0;
        waited = 0;
        bettor = null;
        terms = null;
        plan = null;
        shownTo = null;
        unloaded = false;
    }

    /** The bet is gone. Nothing was taken yet, so the world is as it was. */
    private void lose(ServerLevel level, BlockPos pos, Component why) {
        level.players().stream().filter(player -> player.getUUID().equals(bettor)).forEach(player ->
                player.displayClientMessage(Component.translatable(KEY + "lost", sheet + 1, why, spent), false));
        level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.0F, 0.6F);
        clear();
    }

    /** The figure is gone. */
    public void forget(ServerLevel level, BlockPos pos) {
        if (state == State.SINKS || state == State.WAITS) {
            lose(level, pos, Component.translatable(KEY + "lost.figure"));
        }
        clear();
    }

    /** Once a second. @return true when something changed that has to be saved */
    public boolean beat(ServerLevel level, RuneAnchorBlockEntity middle) {
        boolean save = active() && work(level, middle);
        int signal = signal();
        if (signal != told) {
            told = signal;
            level.updateNeighbourForOutputSignal(middle.getBlockPos(), middle.getBlockState().getBlock());
        }
        return save;
    }

    private boolean work(ServerLevel level, RuneAnchorBlockEntity middle) {
        BlockPos pos = middle.getBlockPos();
        GreatFigure figure = middle.great().orElse(null);
        // While the ritual is turned off the bet stands still, as when its place is not loaded.
        if (figure == null || !RitualSwitch.DESCENT.on() || !WardPlan.loaded(level, pos, figure) || state == State.RISES && !dig.digs()) {
            return false;
        }
        // Without its pole the figure asks for another drill, and that one knows nothing of this bet.
        DrillPlan.Found read = middle.isDescent() ? DrillPlan.read(level, middle) : refused(GreatWords.KEY + "trouble.no_tip");
        if (read.plan() == null) {
            Component why = ProgramMessageComponents.executionResult(read.refusal());
            if (state == State.RISES) {
                level.players().stream().filter(dig::isDigger).forEach(player -> player.displayClientMessage(Component.translatable(KEY + "broken", why), false));
                dig.stop();
            } else {
                lose(level, pos, why);
            }
            return true;
        }
        plan = read.plan();
        chest = plan.chest() != null ? plan.chest() : chest != null ? chest : plan.corner().above();
        if (state == State.RISES) {
            return rise(level, pos);
        }
        // It is a bet of somebody, so it stands still while they are away.
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(bettor);
        if (player == null || player.serverLevel() != level) {
            return false;
        }
        if (state == State.WAITS) {
            if (++waited >= terms().decide()) {
                comeBack(level, pos, player);
            }
            return true;
        }
        return look(level, pos, player);
    }

    // ---- down

    private boolean look(ServerLevel level, BlockPos pos, ServerPlayer player) {
        Descent descent = Descent.of(plan.gallery());
        if (!descent.equals(measured)) {
            measured = descent;
            columns = descent.columns();
        }
        List<Column> here = columns.stream().filter(column -> (int) (column.share() * terms().turn()) == turned).toList();
        unloaded = !here.stream().allMatch(column -> level.hasChunkAt(pos.offset(column.x(), 0, column.z())));
        if (unloaded) {
            // Nobody pays for a place that cannot be seen.
            return false;
        }
        if (turned % terms().every() == 0 && !asked) {
            owed = player.getAbilities().instabuild ? 0 : terms().pieces(sheet);
            asked = true;
        }
        while (owed > 0 && CirclePayment.dig(level, pos, new CirclePrice(terms().points(), Map.of(), Map.of(), Map.of())).success()) {
            owed--;
            spent += terms().points();
        }
        if (owed > 0) {
            if (waited == 0) {
                player.displayClientMessage(Component.translatable(KEY + "unpaid", owed * terms().points(), terms().grace()), false);
            }
            if (++waited >= terms().grace()) {
                lose(level, pos, Component.translatable(KEY + "lost.unpaid"));
            }
            return true;
        }
        waited = 0;
        asked = false;
        for (Column column : here) {
            int top = pos.getY() + column.top(sheet);
            for (int y = top; y > top - Descent.SHEET && y >= level.getMinBuildHeight() && found.size() < MOST_FOUND; y--) {
                BlockPos place = new BlockPos(pos.getX() + column.x(), y, pos.getZ() + column.z());
                BlockState block = level.getBlockState(place);
                // What is too hard to harvest is not promised either.
                if (takes(block) && block.getDestroySpeed(level, place) <= Ranges.CARVED_HARDNESS.now()) {
                    found.add(place);
                }
            }
        }
        if (++turned == terms().turn()) {
            decide(level, pos, player);
        }
        return true;
    }

    /** Only ore, so that no wall and no floor ever goes. */
    private boolean takes(BlockState block) {
        return block.is(Tags.Blocks.ORES) && plan.takes(block);
    }

    /** A sheet is done. A number on the corner answers for the player. */
    private void decide(ServerLevel level, BlockPos pos, ServerPlayer player) {
        int done = sheet + 1;
        if (done >= fits(level, pos) || found.size() >= MOST_FOUND || plan.level().isPresent() && plan.level().getAsInt() <= done) {
            comeBack(level, pos, player);
        } else if (plan.level().isPresent()) {
            sink(level, pos, done);
        } else {
            state = State.WAITS;
            waited = 0;
            shownTo = null;
            player.displayClientMessage(Component.translatable(KEY + "offer", done, found.size(), price(done), terms().decide()), false);
            level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.0F, 0.8F);
        }
    }

    // ---- back

    private void comeBack(ServerLevel level, BlockPos pos, ServerPlayer player) {
        state = State.RISES;
        waited = 0;
        dig.start(player);
        player.displayClientMessage(Component.translatable(KEY + "back", found.size()), false);
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 0.8F);
    }

    private boolean rise(ServerLevel level, BlockPos pos) {
        if (back.size() != found.size()) {
            back = List.copyOf(found.reversed());
        }
        boolean save = dig.beat(level, pos, new LongDig.Order(back, Ranges.CARVED_HARDNESS.now(), chest, FREE, this::takes, Ranges.DRILL_PACE.count(), LongDig.AROUND_ALL));
        if (dig.ended()) {
            clear();
            return true;
        }
        return save;
    }

    // ---- what it shows

    /** The number of its sheet on the way down, and 15 on the way back. */
    public int signal() {
        return state == State.STILL ? 0 : state == State.RISES ? BACK_SIGNAL : sheet + 1;
    }

    /** All that somebody has to know before the bet. */
    private List<Component> lines(ServerLevel level, BlockPos pos, DrillPlan now) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(KEY + "way", Math.round(now.gallery().start()), Math.round(now.gallery().reach()), Descent.SHEET, fits(level, pos)));
        lines.add(Component.translatable(KEY + (now.sieve().isEmpty() ? "takes" : "takes_sieve")));
        lines.add(Component.translatable(KEY + "price", price(0), price(1), price(2), terms().times()));
        lines.add(now.store());
        lines.add(Component.translatable(KEY + "risk", terms().grace()));
        lines.add(Component.translatable(KEY + "warning"));
        return lines;
    }

    /** How it goes, for a player who inspects it. */
    public List<Component> describe(ServerLevel level, RuneAnchorBlockEntity middle) {
        DrillPlan.Found read = DrillPlan.read(level, middle);
        List<Component> lines = new ArrayList<>();
        line().ifPresent(lines::add);
        if (state == State.SINKS || state == State.WAITS) {
            lines.add(Component.translatable(KEY + "progress", sheet + 1, 100 * turned / terms().turn(), found.size(), spent));
        } else if (state == State.RISES) {
            lines.add(Component.translatable(KEY + "harvest", dig.taken(), found.size(), dig.left()));
        }
        if (read.plan() == null) {
            lines.add(ProgramMessageComponents.executionResult(read.refusal()));
        } else {
            lines.addAll(lines(level, middle.getBlockPos(), read.plan()));
            lines.add(Component.translatable(KEY + "hands", terms().decide()));
        }
        return lines;
    }

    /** One line about how it goes, or nothing while it stands still. */
    public Optional<Component> line() {
        return !RitualSwitch.DESCENT.on() ? Optional.empty() : switch (state) {
            case STILL -> Optional.empty();
            case SINKS -> Optional.of(owed > 0 ? Component.translatable(KEY + "state.unpaid", owed * terms().points(), terms().grace() - waited)
                    : Component.translatable(KEY + (unloaded ? "state.unloaded" : "state.sinks"), sheet + 1));
            case WAITS -> Optional.of(Component.translatable(KEY + "state.decide", price(sheet + 1), terms().decide() - waited));
            case RISES -> Optional.of(!dig.digs() ? Component.translatable(KEY + "state.paused")
                    : dig.waits().<Component>map(why -> Component.translatable(DrillPlan.KEY + "state.waits", why)).orElseGet(() -> Component.translatable(KEY + "state.rises")));
        };
    }

    public Mood mood() {
        return switch (state) {
            case STILL, WAITS -> Mood.WAITS;
            case SINKS -> owed > 0 || unloaded ? Mood.STOPPED : Mood.WORKS;
            case RISES -> !dig.digs() ? Mood.WAITS : dig.waits().isPresent() ? Mood.STOPPED : Mood.WORKS;
        };
    }

    /** How each corner goes, and in the middle how far it is on its way. */
    List<Gauge> gauges(GreatFigure figure, GreatReading reading) {
        if (!active()) {
            return List.of();
        }
        List<Gauge> gauges = new ArrayList<>();
        int most = Math.max(sheet + 1, Ranges.SHEETS.count());
        gauges.add(state == State.RISES ? Gauge.of(Spot.CENTER, mood(), Gauge.Kind.BUILT, dig.passed(), Math.max(1, found.size()), dig.taken() + "/" + found.size())
                : Gauge.of(Spot.CENTER, mood(), Gauge.Kind.BUILT, sheet * terms().turn() + turned, most * terms().turn(), sheet + 1 + "/" + most));
        reading.corners().stream().filter(corner -> corner.question() != null && corner.given().isPresent()).forEach(corner -> gauges.add(Gauge.state(figure.corner(corner.index()), mood())));
        return gauges;
    }

    // ---- saving

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("state", state.ordinal());
        if (!active()) {
            return tag;
        }
        tag.put("terms", terms().save());
        tag.putInt("sheet", sheet);
        tag.putInt("turned", turned);
        tag.putInt("owed", owed);
        tag.putBoolean("asked", asked);
        tag.putInt("spent", spent);
        tag.putInt("waited", waited);
        tag.putLongArray("found", found.stream().mapToLong(BlockPos::asLong).toArray());
        if (bettor != null) {
            tag.putUUID("bettor", bettor);
        }
        if (chest != null) {
            tag.putLong("chest", chest.asLong());
        }
        tag.put("dig", dig.save());
        return tag;
    }

    public void load(CompoundTag tag) {
        clear();
        int kept = tag.getInt("state");
        // Without somebody who bets there is no bet.
        if (kept <= 0 || kept >= State.values().length || !tag.hasUUID("bettor")) {
            return;
        }
        state = State.values()[kept];
        terms = Terms.load(tag.getCompound("terms"));
        sheet = Math.clamp(tag.getInt("sheet"), 0, Descent.MOST_SHEETS - 1);
        turned = Math.clamp(tag.getInt("turned"), 0, state == State.SINKS ? terms().turn() - 1 : terms().turn());
        owed = Math.clamp(tag.getInt("owed"), 0, terms.pieces(sheet));
        asked = tag.getBoolean("asked");
        spent = Math.max(0, tag.getInt("spent"));
        waited = Math.max(0, tag.getInt("waited"));
        for (long place : tag.getLongArray("found")) {
            if (found.size() < MOST_FOUND) {
                found.add(BlockPos.of(place));
            }
        }
        bettor = tag.getUUID("bettor");
        chest = tag.contains("chest") ? BlockPos.of(tag.getLong("chest")) : null;
        dig.load(tag.getCompound("dig"));
    }
}
