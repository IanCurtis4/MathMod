package com.mathmod.ritual;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Spot;
import com.mathmod.great.Gallery;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatReading;
import com.mathmod.great.GreatVerb;
import com.mathmod.great.GreatWords;
import com.mathmod.errand.ErrandReport.Mood;
import com.mathmod.network.GalleryPayload;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.scene.Gauge;
import com.mathmod.tables.Prices;
import com.mathmod.tables.RitualSwitch;
import com.mathmod.terrain.LongDig;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The drill of Archimedes: a great triangle with the tip of a drill over it. It digs one long gallery in a spiral, on the floor of
 * its Anchor, and puts what it takes into the chest of a corner. The first touch only shows what it would do, and the second one
 * starts it. Everything that it takes goes through {@link LongDig}, one block after the other.
 */
public final class GreatDrill {
    private static final String KEY = DrillPlan.KEY;
    /** Ticks for the second touch. Not at once, because a button that is held down touches again and again. */
    static final int READ = 30;
    static final int ASKED = 60 * 20;
    private static final int SIGNALS = 15;
    private static final String DIG_TAG = "dig";
    private static final String CHEST_TAG = "chest";

    private final LongDig dig = new LongDig();
    /** The last chest that it had, to say where one is missing. */
    @Nullable
    private BlockPos chest;

    // Not saved, because it is found again.
    @Nullable
    private DrillPlan plan;
    @Nullable
    private Gallery measured;
    private List<BlockPos> places = List.of();
    /** Who was shown what, and when. */
    @Nullable
    private UUID asked;
    @Nullable
    private DrillPlan shown;
    private long askedAt;
    private int told;

    /** True while it digs, or waits for something. */
    public boolean digs() {
        return dig.digs();
    }

    /** What it did up to now. */
    public LongDig dig() {
        return dig;
    }

    private boolean rests() {
        return plan != null && plan.pace() == 0;
    }

    public boolean shines() {
        return RitualSwitch.DRILL.on() && digs() && plan != null && !rests() && dig.waits().isEmpty();
    }

    /** All the blocks of the way, which are only counted again for another one. */
    private List<BlockPos> places(BlockPos middle, Gallery gallery) {
        if (!gallery.equals(measured)) {
            measured = gallery;
            places = gallery.places().stream().map(place -> middle.offset(place.x(), place.y(), place.z())).toList();
        }
        return places;
    }

    /** Shows what it would do, starts it, or stops it. Anybody may stop it, but only a person starts it. */
    public ProgramExecutionResult touch(ServerLevel level, RuneAnchorBlockEntity middle, @Nullable ServerPlayer toucher) {
        BlockPos pos = middle.getBlockPos();
        if (digs()) {
            int taken = dig.taken();
            stop(level, pos);
            return new ProgramExecutionResult(true, KEY + "stopped", List.of(taken), Map.of(), Map.of());
        }
        if (toucher == null || toucher instanceof FakePlayer) {
            return ProgramExecutionResult.failure(KEY + "in_person");
        }
        if (!toucher.getAbilities().mayBuild || !level.mayInteract(toucher, pos)) {
            return ProgramExecutionResult.failure(KEY + "may_not_build");
        }
        DrillPlan.Found found = ready(level, middle);
        if (found.plan() == null) {
            return found.refusal();
        }
        DrillPlan now = found.plan();
        long since = level.getGameTime() - askedAt;
        if (!toucher.getUUID().equals(asked) || !now.still().equals(shown) || since > ASKED || since < 0L) {
            asked = toucher.getUUID();
            shown = now.still();
            askedAt = level.getGameTime();
            lines(middle, now).forEach(toucher::sendSystemMessage);
            PacketDistributor.sendToPlayer(toucher, new GalleryPayload(pos, now.gallery()));
            return ProgramExecutionResult.success(KEY + "look");
        }
        if (since < READ) {
            return ProgramExecutionResult.success(KEY + "look");
        }
        return start(level, middle, toucher);
    }

    /** True after a first touch. Its warning is in the chat, so the last line has to be there too, and not over it. */
    public static boolean shows(ProgramExecutionResult result) {
        return result.messageKey().equals(KEY + "look") || result.messageKey().equals(GreatDescent.LOOK);
    }

    private static DrillPlan.Found ready(ServerLevel level, RuneAnchorBlockEntity middle) {
        DrillPlan.Found found = DrillPlan.read(level, middle);
        return found.plan() != null && found.plan().chest() == null ? new DrillPlan.Found(null, ProgramExecutionResult.failure(KEY + "needs_chest")) : found;
    }

    /** For somebody who already saw what it would do. */
    ProgramExecutionResult start(ServerLevel level, RuneAnchorBlockEntity middle, ServerPlayer toucher) {
        DrillPlan.Found found = ready(level, middle);
        if (found.plan() == null) {
            return found.refusal();
        }
        BlockPos pos = middle.getBlockPos();
        DrillPlan now = found.plan();
        asked = null;
        plan = now;
        chest = now.chest();
        dig.start(toucher);
        level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.0F, 0.6F);
        return ProgramExecutionResult.success(KEY + "started");
    }

    /** What is dug stays so, and the next start goes on from there. */
    private void stop(ServerLevel level, BlockPos pos) {
        dig.stop();
        plan = null;
        level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.0F, 0.4F);
    }

    /** The figure is gone. */
    public void forget(ServerLevel level, BlockPos pos) {
        if (digs()) {
            stop(level, pos);
        }
    }

    /** Once a second. @return true when something changed that has to be saved */
    public boolean beat(ServerLevel level, RuneAnchorBlockEntity middle) {
        boolean save = dig(level, middle);
        int signal = signal();
        if (signal != told) {
            told = signal;
            level.updateNeighbourForOutputSignal(middle.getBlockPos(), middle.getBlockState().getBlock());
        }
        return save;
    }

    private boolean dig(ServerLevel level, RuneAnchorBlockEntity middle) {
        GreatFigure figure = middle.great().orElse(null);
        BlockPos pos = middle.getBlockPos();
        if (!digs() || !RitualSwitch.DRILL.on() || figure == null || !WardPlan.loaded(level, pos, figure)) {
            return false;
        }
        DrillPlan.Found found = DrillPlan.read(level, middle);
        if (found.plan() == null) {
            // Without the whole figure nobody knows where it goes on.
            level.players().stream().filter(dig::isDigger).forEach(player -> player.displayClientMessage(Component.translatable(KEY + "broken",
                    ProgramMessageComponents.executionResult(found.refusal())), false));
            stop(level, pos);
            return true;
        }
        plan = found.plan();
        chest = plan.chest() != null ? plan.chest() : chest != null ? chest : plan.corner().above();
        return rests() ? false : dig.beat(level, pos, plan.order(places(pos, plan.gallery()), chest));
    }

    /** From 1 to 15 on its way, for a comparator. 0 while it stands still. */
    public int signal() {
        return !digs() || places.isEmpty() ? 0 : 1 + (int) ((SIGNALS - 1L) * dig.passed() / places.size());
    }

    private int percent() {
        return places.isEmpty() ? 0 : (int) (100L * dig.passed() / places.size());
    }

    // ---- what it shows

    /** All that somebody has to know before it starts. */
    private List<Component> lines(RuneAnchorBlockEntity middle, DrillPlan now) {
        Gallery gallery = now.gallery();
        List<BlockPos> way = places(middle.getBlockPos(), gallery);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(KEY + "way", Math.round(gallery.length()), Math.round(gallery.start()), Math.round(gallery.reach()), Math.round(gallery.step())));
        lines.add(Component.translatable(KEY + (now.sieve().isEmpty() ? "blocks" : "blocks_sieve"), way.size()));
        lines.add(Component.translatable(KEY + "price", DrillPlan.price(way.size()), Prices.ARCHIMEDES_BLOCKS.count()));
        lines.add(now.store());
        lines.add(Component.translatable(KEY + (now.sieve().isEmpty() ? "warning" : "warning_sieve")));
        if (dig.goesOn(way)) {
            lines.add(Component.translatable(KEY + "goes_on", percent(), dig.taken()));
        }
        return lines;
    }

    /** How it goes, for a player who inspects it. */
    public List<Component> describe(ServerLevel level, RuneAnchorBlockEntity middle) {
        DrillPlan.Found found = DrillPlan.read(level, middle);
        List<Component> lines = new ArrayList<>();
        line().ifPresent(lines::add);
        if (digs()) {
            lines.add(Component.translatable(KEY + "progress", percent(), dig.taken(), dig.left()));
        }
        if (found.plan() == null) {
            lines.add(ProgramMessageComponents.executionResult(found.refusal()));
        } else {
            lines.addAll(lines(middle, found.plan()));
            lines.add(Component.translatable(KEY + "hands"));
        }
        return lines;
    }

    /** One line about how it goes, or nothing while it stands still. */
    public Optional<Component> line() {
        return !digs() || !RitualSwitch.DRILL.on() ? Optional.empty() : Optional.of(plan == null ? Component.translatable(KEY + "state.sleeps") : rests() ? Component.translatable(KEY + "state.rests")
                : dig.waits().<Component>map(why -> Component.translatable(KEY + "state.waits", why)).orElseGet(() -> Component.translatable(KEY + "state.digs", plan.pace())));
    }

    public Mood mood() {
        return !digs() || plan == null || rests() ? Mood.WAITS : dig.waits().isPresent() ? Mood.STOPPED : Mood.WORKS;
    }

    /** How each corner goes, and in the middle how much of the way is behind it. */
    List<Gauge> gauges(GreatFigure figure, GreatReading reading) {
        if (!digs() || plan == null) {
            return List.of();
        }
        List<Gauge> gauges = new ArrayList<>(List.of(Gauge.of(Spot.CENTER, mood(), Gauge.Kind.BUILT, dig.passed(), places.size(), percent() + "%")));
        for (GreatReading.Corner corner : reading.corners()) {
            if (corner.question() != null && corner.given().isPresent()) {
                Spot spot = figure.corner(corner.index());
                gauges.add(corner.question() == GreatVerb.Question.PACE && plan.level().isPresent()
                        ? Gauge.of(spot, mood(), Gauge.Kind.VALUE, plan.level().getAsInt(), Mark.MOST_DOTS, plan.level().getAsInt() + "/" + Mark.MOST_DOTS) : Gauge.state(spot, mood()));
            }
        }
        return gauges;
    }

    // ---- saving

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.put(DIG_TAG, dig.save());
        if (chest != null) {
            tag.putLong(CHEST_TAG, chest.asLong());
        }
        return tag;
    }

    public void load(CompoundTag tag) {
        dig.load(tag.getCompound(DIG_TAG));
        chest = tag.contains(CHEST_TAG) ? BlockPos.of(tag.getLong(CHEST_TAG)) : null;
    }
}
