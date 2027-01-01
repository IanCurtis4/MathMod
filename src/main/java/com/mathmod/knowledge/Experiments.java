package com.mathmod.knowledge;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.WrittenCipher;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.Fall;
import com.mathmod.drawing.FallLine;
import com.mathmod.drawing.Machine;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Stroke;
import com.mathmod.errand.Falls;
import com.mathmod.errand.HeatEngine;
import com.mathmod.errand.Senses;
import com.mathmod.item.ChalkPieces;
import com.mathmod.knowledge.Experience.Note;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.registry.ModAttachments;
import com.mathmod.structure.Likeness;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Writes down what a player tries with an Anchor, and finds what two trials show together. */
public final class Experiments {
    private static final String KEY = "experience.mathmod.";
    private static final int USUAL_DOTS = 4;

    private Experiments() {
    }

    public static boolean has(net.minecraft.world.entity.player.Player player, String experience) {
        return KnowledgeService.get(player).knows(KnowledgeKind.EPIPHANY, com.mathmod.util.NamespacedId.of("mathmod", "experience/" + experience));
    }

    /** What acts now has to be read before it acts, because it may change the place. */
    public static Optional<Trial> of(ServerLevel level, RuneAnchorBlockEntity anchor) {
        if (anchor.hasProgram()) {
            return Optional.empty();
        }
        if (anchor.great().isPresent()) {
            return anchor.ward().trial(level, anchor);
        }
        ChalkDrawing said = anchor.said();
        // The same Cipher, however it is turned and whatever fills it.
        ChalkDrawing rule = said;
        Map<String, String> place = new TreeMap<>();
        WrittenCipher written = anchor.written().orElse(null);
        Cipher cipher = written == null ? null : written.cipher().orElse(null);
        if (cipher != null && !said.isEmpty()) {
            rule = written.kept().cipher().orElseThrow().circle();
            place.put("turn", Integer.toString(written.turn()));
            // Nothing asks about the hand, but it counts too, so it may not change unseen.
            place.put("hand", Boolean.toString(written.byHand()));
            List<Phrase.Answer.Symbol> fills = cipher.fills();
            for (int i = 0; i < fills.size(); i++) {
                Phrase.Answer.Symbol fill = fills.get(i);
                place.put(i == 0 ? "gap" : "gap#" + (i + 1), fill.dots() > 0 ? Integer.toString(fill.dots()) : fill.matter().isEmpty() ? fill.sign().id() : fill.matter());
            }
        }
        Map<String, String> seen = new TreeMap<>();
        FallLine line = FallLine.in(said).line().orElse(null);
        if (line != null) {
            Fall fall = Falls.of(level, anchor.getBlockPos(), line).fall();
            place.put("fall_" + line.sign().id(), fall.high() + "/" + fall.low());
        }
        place.put("wax", Boolean.toString(said.waxed()));
        place.put("color", said.strokes().stream().filter(stroke -> !stroke.guide()).map(Stroke::color).filter(color -> color != ChalkColor.WHITE).map(ChalkColor::id).distinct().sorted().collect(Collectors.joining(",")));
        // A network may have only lists.
        Errand engine = anchor.network().found() ? anchor.network().errands().stream().findFirst().filter(errand -> errand.burns() && !errand.drops()).orElse(null) : null;
        if (engine != null) {
            int hot = HeatEngine.heat(engine);
            int cold = HeatEngine.cold(level, anchor.getBlockPos());
            place.put("fall_heat", hot + "/" + cold);
            seen.put("free", Integer.toString(hot <= cold ? 0 : new Fall(hot, cold).percent()));
            return Optional.of(new Trial(print(rule), place, seen));
        }
        CircleReading now = anchor.helped(level).filter(CircleReading::found).orElse(null);
        if (now == null || now.phrases().stream().anyMatch(phrase -> phrase.kind() != Phrase.Kind.PUSH && phrase.kind() != Phrase.Kind.KEEP)) {
            return Optional.empty();
        }
        said.marks().stream().map(Mark::sign).filter(Sign::ofPlace).distinct().filter(sign -> line == null || line.sign() != sign)
                .forEach(sign -> place.put(sign.id(), Integer.toString(Senses.read(level, sign, anchor.getBlockPos()))));
        place.put("refined", Boolean.toString(said.marks().stream().anyMatch(mark -> mark.sign() == Sign.REFINE)));
        seen.put("strength", Integer.toString(now.phrases().stream().mapToInt(phrase -> phrase.dots(phrase.kind() == Phrase.Kind.PUSH ? Question.HOW_MUCH : Question.HOW_LONG, USUAL_DOTS)).sum()));
        now.phrases().stream().flatMap(phrase -> phrase.chord().stream()).findFirst().flatMap(chord -> chord.direction(chord.each() ? 0.0D : chord.from()))
                .ifPresent(way -> seen.put("way", Long.toString(Math.floorMod(Math.round(Math.toDegrees(way)), 360L))));
        return Optional.of(new Trial(print(rule), place, seen));
    }

    /** The same for the same strokes and symbols, whatever chalk they are in and however often one of them is refined. */
    private static String print(ChalkDrawing said) {
        String all = Stream.concat(said.strokes().stream().filter(stroke -> !stroke.guide()).map(stroke -> stroke instanceof Stroke.Line line ? line.from() + " " + line.to() : stroke instanceof Stroke.Circle circle ? circle.center() + " " + circle.radius() : ((Stroke.Bend) stroke).curve().text()),
                said.marks().stream().filter(mark -> mark.sign() != Sign.REFINE).map(Mark::toString)).sorted().collect(Collectors.joining(";"));
        return UUID.nameUUIDFromBytes(all.getBytes(StandardCharsets.UTF_8)).toString();
    }

    /** Remembers a trial that worked, and teaches what it shows beside the last one with the same drawing. */
    public static void note(ServerPlayer player, Trial tried, ProgramExecutionResult result) {
        if (player instanceof FakePlayer || !result.success() || result.missed() || result.messageKey().equals("errand.mathmod.state.asleep")) {
            return;
        }
        Map<String, String> seen = new TreeMap<>(tried.seen());
        int paid = result.messageKey().indexOf(".executed_");
        if (paid >= 0) {
            seen.put("paid", result.messageKey().substring(paid + ".executed_".length()));
        }
        remember(player, new Trial(tried.what(), tried.place(), seen));
    }

    /** The form of a work that somebody made work. Which magic it is does not count, and neither does what it is made of. */
    public static void note(ServerPlayer player, Likeness work) {
        if (!(player instanceof FakePlayer)) {
            remember(player, new Trial(work.form(), Map.of("size", Integer.toString(work.size())), Map.of("blocks", Integer.toString(work.blocks()))));
        }
    }

    /** A machine that drew. The same pieces in the same rows are the same machine, and only how they are set may change. */
    public static void note(ServerPlayer player, Machine machine) {
        Stroke stroke = machine.stroke(false, ChalkColor.WHITE, false).orElse(null);
        if (player instanceof FakePlayer || stroke == null) {
            return;
        }
        Map<String, String> place = new TreeMap<>();
        place.put("crank", Boolean.toString(machine.both()));
        StringBuilder pieces = new StringBuilder();
        int number = 0;
        for (Map.Entry<Machine.Row, List<Machine.Piece>> row : machine.rows().entrySet()) {
            pieces.append(row.getKey());
            for (Machine.Piece piece : row.getValue()) {
                String nth = ++number == 1 ? "" : "#" + number;
                switch (piece) {
                    case Machine.Wheel wheel -> {
                        pieces.append(" wheel");
                        place.put("notch" + nth, Integer.toString(wheel.hole()));
                        place.put("side" + nth, Integer.toString(wheel.side()));
                    }
                    case Machine.Plate plate -> {
                        pieces.append(plate.tied() ? " tied" : " plate");
                        place.put("notch" + nth, Integer.toString(plate.notch()));
                    }
                    case Machine.Cam cam -> {
                        pieces.append(" cam");
                        place.put("edge" + nth, cam.heights().toString());
                    }
                }
            }
        }
        remember(player, new Trial("machine " + UUID.nameUUIDFromBytes(pieces.toString().getBytes(StandardCharsets.UTF_8)), place, Map.of("length", Integer.toString((int) Math.round(stroke.length())))));
    }

    private static void remember(ServerPlayer player, Trial now) {
        Notebook book = player.getData(ModAttachments.NOTEBOOK);
        Trial before = book.trials().stream().filter(old -> old.what().equals(now.what())).findFirst().orElse(null);
        if (now.equals(before)) {
            return;
        }
        player.setData(ModAttachments.NOTEBOOK, book.with(now));
        if (before != null) {
            ExperienceReloadListener.all().forEach(experience -> experience.shown(before, now).ifPresent(note -> learn(player, experience, note)));
        }
    }

    private static void learn(ServerPlayer player, Experience experience, Note note) {
        PlayerKnowledge known = KnowledgeService.get(player);
        if (known.knows(KnowledgeKind.EPIPHANY, experience.epiphany())) {
            return;
        }
        player.setData(ModAttachments.NOTEBOOK, player.getData(ModAttachments.NOTEBOOK).with(experience, note));
        KnowledgeService.replace(player, known.grant(KnowledgeKind.EPIPHANY, experience.epiphany()));
        player.sendSystemMessage(words(note));
        player.sendSystemMessage(Component.translatable("knowledge.mathmod.epiphany.place", Component.translatable(experience.title())));
        player.sendSystemMessage(Component.translatable(law(experience.epiphany().namespace(), experience.epiphany().path())));
        ChalkPieces.learn(player, experience.teaches());
        // The manual opens the page about its law with this.
        AdvancementHolder page = player.server.getAdvancements().get(ResourceLocation.fromNamespaceAndPath(experience.epiphany().namespace(), experience.epiphany().path()));
        if (page != null) {
            page.value().criteria().keySet().forEach(criterion -> player.getAdvancements().award(page, criterion));
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.4F);
    }

    /** The key of what an experience says once it is known. */
    public static String law(String namespace, String path) {
        return "knowledge." + namespace + ".law." + path.replace('/', '.');
    }

    /** "Only the fall of heat changed, from 7/4 to 7/1. The strength went from 4 to 6." */
    public static Component words(Note note) {
        return Component.translatable(KEY + "note", Component.translatable(KEY + "place." + note.changed()), value(note.changed(), note.from()), value(note.changed(), note.to()),
                Component.translatable(KEY + "seen." + note.seen()), value(note.seen(), note.before()), value(note.seen(), note.after()));
    }

    private static MutableComponent value(String name, String value) {
        return switch (name) {
            case "wax", "refined", "paid" -> Component.translatable(KEY + "value." + name + "." + value);
            case "color" -> value.isEmpty() ? Component.translatable(KEY + "value.color.white")
                    : Component.translatable("attribute.mathmod." + value.split(",")[0]);
            case "turn" -> Component.translatable("block.mathmod.rune_anchor.circle.wind." + 2 * Integer.parseInt(value));
            case "gap" -> Sign.fromId(value).map(sign -> Component.translatable(sign.translationKey())).orElseGet(() -> Component.literal(value));
            case "way" -> Component.literal(value + "\u00b0");
            case "free" -> Component.literal(value + "%");
            default -> Component.literal(value);
        };
    }
}
