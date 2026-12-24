package com.mathmod.ritual;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.CircleReading;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramExecutor;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.ritual.Voices.Voice;
import com.mathmod.structure.Cell;
import com.mathmod.structure.StructureRule;
import com.mathmod.structure.StructureScan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * An Anchor among note blocks. A touch makes them sing, and the pushes of its circle, which waves measure, get stronger by
 * what their chord says. So do the talismans that push with a wave, when they are cast among the voices.
 */
public final class HarmonicChoir {
    private static final String KEY = Ritual.CHOIR.key();
    /** Beats between two looks at the structure and the notes. */
    private static final int LOOK_BEATS = 5;

    // Not saved, because the first beat looks at the choir again.
    private int beats;
    private boolean tuned;

    /** Note blocks in tune, in a structure where nothing is missing. */
    public record Chorus(BlockPos anchor, Voices voices) {
        private static Optional<Chorus> of(BlockPos anchor, RitualAltar altar) {
            return altar.complete() && altar.testimony() instanceof Voices voices ? Optional.of(new Chorus(anchor, voices)) : Optional.empty();
        }

        /** How many times stronger a wave is. */
        public double gain() {
            return voices.gain();
        }

        /** All voices at once, each one as if somebody had hit its note block. */
        public void sing(ServerLevel level) {
            for (Cell cell : voices.cells()) {
                BlockPos voice = StructureScan.at(anchor, cell);
                level.blockEvent(voice, Blocks.NOTE_BLOCK, 0, 0);
                level.gameEvent(null, GameEvent.NOTE_BLOCK_PLAY, voice);
            }
        }
    }

    /** True while the choir around the Anchor is ready to sing. */
    public boolean shines() {
        return tuned;
    }

    /** Enacts the circle with the strength of the choir. A refusal costs nothing. */
    public ProgramExecutionResult touch(ServerLevel level, BlockPos anchor, CircleReading circle, RitualAltar altar, @Nullable ServerPlayer toucher) {
        Optional<Chorus> chorus = Chorus.of(anchor, altar);
        tuned = chorus.isPresent();
        return tuned ? ProgramExecutor.executeCircle(circle, level, anchor, toucher, chorus.get())
                : ProgramExecutionResult.failure(KEY + "incomplete");
    }

    /** The strongest choir that this caster stands in the middle of. */
    public static Optional<Chorus> around(ServerPlayer caster) {
        ServerLevel level = caster.serverLevel();
        BlockPos place = caster.blockPosition();
        int reach = StructureRule.MAX_RADIUS;
        List<Chorus> found = new ArrayList<>();
        for (int x = SectionPos.blockToSectionCoord(place.getX() - reach); x <= SectionPos.blockToSectionCoord(place.getX() + reach); x++) {
            for (int z = SectionPos.blockToSectionCoord(place.getZ() - reach); z <= SectionPos.blockToSectionCoord(place.getZ() + reach); z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity entity : chunk.getBlockEntities().values()) {
                    if (entity instanceof RuneAnchorBlockEntity anchor && isChoir(anchor.circle())) {
                        BlockPos pos = anchor.getBlockPos();
                        anchor.altar(level).filter(altar -> altar.holds(pos, place)).flatMap(altar -> Chorus.of(pos, altar)).ifPresent(found::add);
                    }
                }
            }
        }
        return found.stream().max(Comparator.comparingDouble(Chorus::gain));
    }

    private static boolean isChoir(CircleReading circle) {
        return Ritual.of(circle).filter(ritual -> ritual == Ritual.CHOIR).isPresent();
    }

    /** The Anchor says something else now. */
    public void forget() {
        tuned = false;
        beats = 0;
    }

    public void beat(ServerLevel level, BlockPos anchor, RuneAnchorBlockEntity block) {
        if (!isChoir(block.circle()) || beats++ % LOOK_BEATS != 0 || !RitualAltar.loaded(level, anchor)) {
            return;
        }
        Optional<Chorus> chorus = block.altar(level).flatMap(altar -> Chorus.of(anchor, altar));
        tuned = chorus.isPresent();
        chorus.ifPresent(ready -> ready.voices().voices().forEach(voice -> hum(level, anchor, voice)));
    }

    /** A note in the colour of the voice rises from its block, without a sound. */
    private static void hum(ServerLevel level, BlockPos anchor, Voice voice) {
        BlockPos pos = StructureScan.at(anchor, voice.cell());
        level.sendParticles(ParticleTypes.NOTE, pos.getX() + 0.5D, pos.getY() + 1.2D, pos.getZ() + 0.5D, 0,
                voice.note() / (double) (Voices.NOTES - 1), 0.0D, 0.0D, 1.0D);
    }

    // ---- what it says

    /** What the choir around the Anchor does, for a player who inspects it. */
    public static List<Component> describe(ServerLevel level, RuneAnchorBlockEntity anchor) {
        return anchor.altar(level).filter(altar -> altar.ritual() == Ritual.CHOIR)
                .map(altar -> Chorus.of(anchor.getBlockPos(), altar).<Component>map(chorus -> Component.translatable(KEY + "ready",
                        ProgramMessageComponents.number(chorus.gain()), chord(chorus.voices()))).orElseGet(() -> Component.translatable(KEY + "not_ready")))
                .map(List::of).orElse(List.of());
    }

    /** "north 1:1, east 2:1, south 3:1, west 4:1" */
    private static Component chord(Voices voices) {
        MutableComponent chord = Component.empty();
        for (Voice voice : voices.voices()) {
            if (!chord.getSiblings().isEmpty()) {
                chord.append(", ");
            }
            chord.append(where(voice)).append(" " + voices.ratio(voice));
        }
        return chord;
    }

    /** One line for each voice that is not ready. */
    static List<Component> lines(Voices voices) {
        return voices.voices().stream().filter(voice -> !voice.ready())
                .<Component>map(voice -> voice.muffled() ? Component.translatable(KEY + "muffled", where(voice))
                        : Component.translatable(KEY + "tune", where(voice), voice.touches())).toList();
    }

    private static Component where(Voice voice) {
        return Component.translatable(KEY + "way." + Winds.of(voice.cell().x(), voice.cell().z()));
    }
}
