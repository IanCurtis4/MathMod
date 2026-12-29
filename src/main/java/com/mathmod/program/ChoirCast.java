package com.mathmod.program;

import com.mathmod.block.SolidPieces;
import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.CipherText;
import com.mathmod.drawing.CircleReading;
import com.mathmod.solid.Node;
import com.mathmod.solid.Overhead;
import com.mathmod.solid.Singing;
import com.mathmod.solid.Singing.Voice;
import com.mathmod.tables.Ranges;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The magics on the nodes of a piece in the air, all in one tick. Each is looked at first, and one that would do nothing stays
 * silent and pays nothing. The Anchor pays for all the others at once, for what each of them is alone. What the choir adds is free.
 */
public final class ChoirCast {
    public static final String KEY = "solid.mathmod.choir.";

    /** @param alone what it pays @param sung what it does */
    private record Part(BlockPos at, CircleReading alone, CircleReading sung) {
    }

    private final ServerLevel level;
    private final BlockPos anchor;
    private final ServerPlayer toucher;
    private final List<Part> parts = new ArrayList<>();
    private int silent;
    private ProgramExecutionResult refusal;
    private ProgramExecutionResult never;

    private ChoirCast(ServerLevel level, BlockPos anchor, @Nullable ServerPlayer toucher) {
        this.level = level;
        this.anchor = anchor;
        this.toucher = toucher;
    }

    /** Looks at every voice, and changes nothing. */
    public static ChoirCast of(ServerLevel level, BlockPos anchor, Singing singing, @Nullable ServerPlayer toucher) {
        ChoirCast cast = new ChoirCast(level, anchor, toucher);
        singing.voices().forEach(cast::look);
        return cast;
    }

    public static double gain(Voice voice) {
        return Singing.gain(voice.choir(), Ranges.SOLID_CHOIR_DOUBLED.now(), Ranges.SOLID_CHOIR_MOST.now());
    }

    /** Only a magic for others, whose strength the choir can change, and with nothing left to fill in. */
    public static boolean sings(Cipher cipher) {
        return cipher.actsOnEach() && cipher.gaps().isEmpty();
    }

    private void look(Node node, Voice voice) {
        BlockPos at = SolidPieces.place(anchor, node);
        Cipher cipher = CipherText.read(voice.said().matter()).filter(ChoirCast::sings).orElse(null);
        if (voice.mute() || cipher == null) {
            // Whoever could sing has the better reason, so this one only counts when nobody could.
            silent++;
            never = ProgramExecutionResult.failure(KEY + (voice.mute() ? "mute" : "only_counts"));
            return;
        }
        CircleReading said = CipherValues.now(cipher.reading(false), level, at).orElse(null);
        if (said == null) {
            no(ProgramExecutionResult.failure("cipher.mathmod.counts_nothing", cipher.name()));
            return;
        }
        CircleReading sung = Overhead.dotted(said, written -> voice.together(written, gain(voice)));
        Optional<ProgramExecutionResult> why = ProgramExecutor.voice(sung, level, at, toucher, false);
        if (why.isPresent()) {
            no(why.get());
        } else {
            parts.add(new Part(at, Overhead.dotted(said, voice::alone), sung));
        }
    }

    private void no(ProgramExecutionResult why) {
        silent++;
        refusal = refusal == null ? why : refusal;
    }

    private ProgramExecutionResult why() {
        return refusal == null ? never : refusal;
    }

    private CirclePrice price() {
        return CirclePayment.together(parts.stream().map(Part::alone).toList());
    }

    private boolean free() {
        return toucher != null && toucher.getAbilities().instabuild;
    }

    /** What would come of {@link #act} now. */
    public ProgramExecutionResult rehearse() {
        return parts.isEmpty() ? why() : Optional.<ProgramExecutionResult>empty().or(() -> free() ? Optional.empty() : CirclePayment.refusal(level, anchor, price()))
                .orElseGet(() -> new ProgramExecutionResult(true, KEY + "would", List.of(parts.size()), Map.of(), Map.of()));
    }

    /** Pays for all that sing and lets them, or does neither. */
    public ProgramExecutionResult act() {
        if (parts.isEmpty()) {
            return why();
        }
        ProgramExecutionResult payment = free() ? null : CirclePayment.take(level, anchor, price());
        if (payment != null && !payment.success()) {
            return payment;
        }
        int sang = 0;
        for (Part part : parts) {
            // One that was before it may have moved whoever this one saw.
            if (ProgramExecutor.voice(part.sung(), level, part.at(), toucher, true).isEmpty()) {
                sang++;
            }
            Vec3 at = part.at().getCenter();
            level.sendParticles(ParticleTypes.NOTE, at.x, at.y + 0.7D, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        level.playSound(null, anchor, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.0F);
        MutableComponent rest = Component.empty();
        if (payment != null) {
            rest.append(" ").append(ProgramMessageComponents.executionResult(payment));
        }
        if (silent > 0) {
            rest.append(" ").append(Component.translatable(KEY + "silent", silent));
        }
        return new ProgramExecutionResult(true, KEY + "done", List.of(sang, rest), Map.of(), Map.of());
    }

    /** What each kind of voice is, alone and together, and what they would cost now. */
    public static List<Component> describe(ServerLevel level, BlockPos anchor, Singing singing, ServerPlayer reader) {
        List<Component> lines = new ArrayList<>();
        Map<Voice, Integer> kinds = new LinkedHashMap<>();
        // The grid makes two alike nodes a little different, which nobody needs to read.
        singing.voices().values().forEach(voice -> kinds.merge(new Voice(voice.said(), Math.round(voice.points() * 10.0D) / 10.0D, voice.choir()), 1, Integer::sum));
        lines.add(Component.translatable(KEY + "line", singing.voices().size()));
        kinds.forEach((voice, many) -> {
            Cipher cipher = CipherText.read(voice.said().matter()).orElse(null);
            Component name = Component.literal(cipher == null ? "?" : cipher.name()).withStyle(ChatFormatting.AQUA);
            if (voice.mute() || cipher == null || !sings(cipher)) {
                Component why = Component.translatable(KEY + (voice.mute() ? "mute" : "only_counts"));
                if (!lines.contains(why)) {
                    lines.add(why);
                }
                return;
            }
            double gain = gain(voice);
            lines.add(Component.translatable(KEY + "voices", many, name, voice.choir(), ProgramMessageComponents.number(voice.points()),
                    ProgramMessageComponents.number(Math.round(gain * 100.0D) / 100.0D), voice.together(CircleProgram.DOTS, gain)));
        });
        if (kinds.size() > 1 || singing.voices().values().stream().anyMatch(voice -> voice.choir() < singing.voices().size())) {
            lines.add(Component.translatable(KEY + "split"));
        }
        ChoirCast cast = of(level, anchor, singing, reader);
        if (cast.parts.isEmpty()) {
            lines.add(ProgramMessageComponents.executionResult(cast.why()));
        } else {
            CirclePrice price = cast.price();
            lines.add(Component.translatable("errand.mathmod.act.price", CirclePayment.amethyst(price), price.points()));
        }
        return lines;
    }
}
