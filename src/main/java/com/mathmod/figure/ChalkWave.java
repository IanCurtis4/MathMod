package com.mathmod.figure;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.ritual.AutomaticMagic;
import com.mathmod.ritual.Journey;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * One start of magic, and all that it wakes. An Anchor with a note in the middle of its circle tells the Anchors at the other
 * ends of its chalk once it has acted, and these act a moment later. Each Anchor acts once in a wave, so a loop of chalk ends
 * by itself.
 *
 * <p>Waves are not saved. When the world closes, one ends where it is, and every Anchor that acted has paid for itself.
 */
public final class ChalkWave {
    // Safety, whatever magic costs: how much one start can set in motion.
    /** The Anchors of one wave, with the first one. */
    public static final int MOST_ANCHORS = ChalkTrigger.MAX_ANCHORS;
    /** How far a note goes between two Anchors, in blocks of line. */
    public static final int REACH = ChalkTrigger.REACH;

    // Balance, a first guess that stronger magic may change.
    /** From one Anchor to the next, long enough to see it go. */
    public static final int STEP_TICKS = 5;
    /** What each dot of time beside the note adds. */
    public static final int WAIT_TICKS = 20;

    private static final String KEY = "wave.mathmod.";
    /** Sparks on the chalk, so that a floor full of it does not make thousands. */
    private static final int MOST_SPARKS = 96;
    private static final ParticleOptions SPARK = new DustParticleOptions(new Vector3f(0.95F, 0.78F, 0.32F), 1.0F);
    private static final Map<ServerLevel, List<Step>> STEPS = new WeakHashMap<>();

    /** An Anchor that waits for its turn. */
    private record Step(long due, BlockPos anchor, ChalkWave wave) {
    }

    /** What became of a note. */
    private enum End {
        WARNED,
        /** No chalk touches the Anchor. */
        NO_WIRE,
        /** The chalk leads to no Anchor that could act. */
        NO_ANCHOR,
        /** Everything at the end of the chalk acted before in this wave. */
        ALL_ACTED,
        /** There are more Anchors than one wave can have. */
        FULL
    }

    /** Who started it, and stays "I" for all of it. {@code null} for redstone, a network or a creature. */
    @Nullable
    private final UUID person;
    /** Changes nothing, and only that person sees it. */
    private final boolean rehearsal;
    private final Set<BlockPos> seen = new HashSet<>();
    private int waiting;
    /** Anchors that a rehearsal came to. */
    private int told;

    private ChalkWave(@Nullable ServerPlayer person, boolean rehearsal) {
        this.person = AutomaticMagic.is(person) ? null : person.getUUID();
        this.rehearsal = rehearsal;
    }

    public ChalkWave(@Nullable ServerPlayer person) {
        this(person, false);
    }

    /** These act by the same start, so no note wakes them once more. */
    void joins(Collection<BlockPos> anchors) {
        seen.addAll(anchors);
    }

    /** The Anchors that a note from this one comes to, the nearest first. */
    public static List<BlockPos> reached(ServerLevel level, BlockPos anchor) {
        return ChalkLine.beside(level, anchor).stream().flatMap(chalk -> ChalkTrigger.anchors(level, chalk).stream()).distinct()
                .filter(other -> !other.equals(anchor) && level.getBlockEntity(other) instanceof RuneAnchorBlockEntity block && block.hears())
                .sorted(Comparator.<BlockPos>comparingDouble(anchor::distSqr).thenComparing(Comparator.naturalOrder())).toList();
    }

    /** What the chalk around an Anchor with a note lacks. */
    public static Optional<Component> lacks(ServerLevel level, BlockPos anchor) {
        return ChalkLine.beside(level, anchor).isEmpty() ? Optional.of(words(End.NO_WIRE, 0))
                : reached(level, anchor).isEmpty() ? Optional.of(words(End.NO_ANCHOR, 0)) : Optional.empty();
    }

    /** An Anchor with a note has acted. @return how many others the note is on its way to */
    public int goOn(ServerLevel level, RuneAnchorBlockEntity anchor) {
        BlockPos pos = anchor.getBlockPos();
        seen.add(pos);
        List<BlockPos> wires = ChalkLine.beside(level, pos);
        List<BlockPos> others = reached(level, pos);
        List<BlockPos> next = others.stream().filter(other -> !seen.contains(other)).toList();
        int room = Math.max(0, MOST_ANCHORS - seen.size());
        End end = wires.isEmpty() ? End.NO_WIRE : others.isEmpty() ? End.NO_ANCHOR : next.isEmpty() ? End.ALL_ACTED : next.size() > room ? End.FULL : End.WARNED;
        next = next.subList(0, Math.min(room, next.size()));
        long due = level.getGameTime() + STEP_TICKS + (long) WAIT_TICKS * anchor.circle().notice().orElseThrow().delay();
        for (BlockPos other : next) {
            seen.add(other);
            later(level, due, other);
        }
        if (!next.isEmpty()) {
            spark(level, wires);
        }
        Component words = words(end, next.size());
        if (!rehearsal) {
            anchor.told(words);
        }
        // That a wave is over is no news, but a chain that ends too early is.
        if (rehearsal ? end != End.WARNED : end != End.WARNED && end != End.ALL_ACTED) {
            person(level).ifPresent(player -> player.sendSystemMessage(words));
        }
        return next.size();
    }

    private static Component words(End end, int warned) {
        return Component.translatable(KEY + end.name().toLowerCase(Locale.ROOT), end == End.FULL ? MOST_ANCHORS : end == End.NO_ANCHOR ? REACH : warned);
    }

    private void later(ServerLevel level, long due, BlockPos anchor) {
        STEPS.computeIfAbsent(level, any -> new ArrayList<>()).add(new Step(due, anchor, this));
        waiting++;
    }

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !STEPS.containsKey(level)) {
            return;
        }
        List<Step> steps = STEPS.get(level);
        List<Step> due = steps.stream().filter(step -> step.due <= level.getGameTime()).toList();
        steps.removeAll(due);
        due.forEach(step -> step.wave.act(level, step.anchor));
    }

    private void act(ServerLevel level, BlockPos pos) {
        waiting--;
        if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor) {
            ServerPlayer player = person(level).orElse(null);
            if (rehearsal) {
                show(level, anchor, player);
            } else if (anchor.rests(level)) {
                // It has just acted for something else, and a note is not lost for that.
                later(level, level.getGameTime() + 1L, pos);
            } else if (!anchor.trigger(level, player, this) && player != null) {
                anchor.refusal().ifPresent(why -> player.sendSystemMessage(Component.translatable(KEY + "stopped", way(player, pos), ProgramMessageComponents.executionResult(why))));
            }
        }
        if (rehearsal && waiting == 0) {
            person(level).ifPresent(player -> player.sendSystemMessage(Component.translatable(KEY + "rehearsal.end", told)));
        }
    }

    /** Whoever left, died or went to another world is nobody here any more. */
    private Optional<ServerPlayer> person(ServerLevel level) {
        return person == null ? Optional.empty() : level.players().stream().filter(player -> player.getUUID().equals(person) && player.isAlive()).findFirst();
    }

    private static Component way(ServerPlayer player, BlockPos pos) {
        BlockPos feet = player.blockPosition();
        return Journey.way(pos.getX() - feet.getX(), pos.getZ() - feet.getZ(), Math.round(Math.sqrt(pos.distSqr(feet))));
    }

    // ---- the rehearsal

    /** Shows one player the whole way of a wave from this Anchor, and what would stop it now. Another one of theirs ends. */
    public static void rehearse(ServerPlayer player, RuneAnchorBlockEntity anchor) {
        ServerLevel level = player.serverLevel();
        ChalkWave wave = new ChalkWave(player, true);
        if (wave.person == null) {
            return;
        }
        STEPS.getOrDefault(level, new ArrayList<>()).removeIf(step -> step.wave.rehearsal && step.wave.person.equals(wave.person));
        wave.seen.add(anchor.getBlockPos());
        player.sendSystemMessage(Component.translatable(KEY + "rehearsal.start"));
        wave.later(level, level.getGameTime(), anchor.getBlockPos());
    }

    private void show(ServerLevel level, RuneAnchorBlockEntity anchor, @Nullable ServerPlayer player) {
        if (player == null) {
            return;
        }
        told++;
        BlockPos pos = anchor.getBlockPos();
        ProgramExecutionResult now = anchor.hides(player) ? ProgramExecutionResult.failure("cipher.mathmod.unknown") : anchor.rehearse(level, player);
        player.sendSystemMessage(Component.translatable(KEY + "rehearsal." + (now.success() ? "acts" : "stops"), told, way(player, pos),
                        now.success() && !now.messageKey().startsWith(KEY) ? Component.translatable(KEY + "rehearsal.ready") : ProgramMessageComponents.executionResult(now))
                .withStyle(now.success() ? ChatFormatting.GRAY : ChatFormatting.GOLD));
        level.sendParticles(player, now.success() ? ParticleTypes.END_ROD : ParticleTypes.SMOKE, true, pos.getX() + 0.5D, pos.getY() + 1.5D, pos.getZ() + 0.5D, 24, 0.1D, 0.6D, 0.1D, 0.0D);
        player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7F, 0.8F + 0.1F * told);
        if (anchor.notes()) {
            // The way goes on even where it would stop, or nobody could see the rest of it.
            goOn(level, anchor);
        }
    }

    private void spark(ServerLevel level, List<BlockPos> wires) {
        Set<BlockPos> chalk = new HashSet<>();
        wires.forEach(wire -> chalk.addAll(ChalkLine.of(level, wire, REACH)));
        ServerPlayer viewer = rehearsal ? person(level).orElse(null) : null;
        chalk.stream().limit(MOST_SPARKS).forEach(pos -> {
            double x = pos.getX() + 0.5D;
            double y = pos.getY() + 0.12D;
            double z = pos.getZ() + 0.5D;
            if (viewer != null) {
                level.sendParticles(viewer, SPARK, true, x, y, z, 3, 0.2D, 0.02D, 0.2D, 0.0D);
            } else if (!rehearsal) {
                level.sendParticles(SPARK, x, y, z, 3, 0.2D, 0.02D, 0.2D, 0.0D);
            }
        });
    }
}
