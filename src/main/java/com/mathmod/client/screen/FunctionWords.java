package com.mathmod.client.screen;

import com.mathmod.place.PlaceTypes;
import com.mathmod.cipher.Gap;
import com.mathmod.cipher.CipherText;
import com.mathmod.block.AnchorDrawing;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.Chord;
import com.mathmod.drawing.ChalkFunction.Ask;
import com.mathmod.drawing.ChalkFunction.Choice;
import com.mathmod.drawing.ChalkFunction.Slot;
import com.mathmod.drawing.CircleReading.Frame;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Phrase.Answer;
import com.mathmod.drawing.Phrase.Question;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.errand.NetworkWords;
import com.mathmod.errand.PropertyWords;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.tables.PropertyTable;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The words of the chalk window: what a slot asks, what stands in it, and the whole function as text that is only read. */
final class FunctionWords {
    static final String KEY = "screen.mathmod.chalk_function.";
    private static final String ASKS = "block.mathmod.rune_anchor.circle.asks.";

    private FunctionWords() {
    }

    static Component text(String name, Object... arguments) {
        return Component.translatable(KEY + name, arguments);
    }

    private static String id(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }

    /** "Quanto? (Número)" */
    static Component question(Slot slot) {
        if (slot.question() == null || slot.ask() != Ask.CORNER) {
            return text("ask." + id(slot.ask()));
        }
        String asks = Component.translatable(ASKS + id(slot.question())).getString();
        String asked = Character.toUpperCase(asks.charAt(0)) + asks.substring(1) + "?";
        return closed(slot.question()) ? Component.literal(asked) : text("typed", asked, type(slot.question()));
    }

    /** Corners that always need an answer are never an argument. */
    private static boolean closed(Question question) {
        return question == Question.WHO || question == Question.WHAT || question == Question.STATE || question == Question.HOW_FAR;
    }

    private static Component type(Question question) {
        return text("type." + switch (question) {
            case WHERE -> "direction";
            case MEASURE -> "measure";
            case TOGETHER -> "joining";
            default -> "number";
        });
    }

    /** "força (Número)" @param many how many of its kind come before it */
    static Component gap(Gap gap, int many) {
        return text("typed", text("gap." + id(gap.question())).getString() + (many == 0 ? "" : many + 1), Component.translatable(PlaceTypes.translationKey(gap.type())));
    }

    /** The names of all, in their order. */
    static List<Component> gaps(List<Gap> gaps) {
        List<Component> names = new ArrayList<>();
        for (int i = 0; i < gaps.size(); i++) {
            Question question = gaps.get(i).question();
            names.add(gap(gaps.get(i), (int) gaps.subList(0, i).stream().filter(before -> before.question() == question).count()));
        }
        return names;
    }

    /** What stands in a slot now. */
    static Component value(ChalkFunction function, Slot slot) {
        return switch (slot.ask()) {
            case CORNER -> answer(function, slot);
            case VERB -> text("verb." + id(function.phrase(slot).kind()));
            case UNTIL -> function.until() == 0.0D ? text("until.usual") : text("blocks", number(function.until()));
            case FROM -> function.from() == 0.0D ? text("from.anchor") : text("blocks", number(function.from()));
            case FRAME -> function.frames().isEmpty() ? text("frame.none") : Component.literal(String.join(" + ", function.frames().stream().map(FunctionWords::turn).toList()));
            case START -> Component.translatable(turned(((Answer.Gathered) function.answer(slot)).from()).translationKey());
            case END -> Component.translatable(turned(((Answer.Gathered) function.answer(slot)).to()).translationKey());
            case BECOMES -> Component.translatable(function.phrase(slot).becomes().translationKey());
            case NOTICE -> function.notice().<Component>map(notice -> notice.delay() == 0 ? text("notice.tells") : text("notice.after", notice.delay())).orElseGet(() -> text("notice.nothing"));
            case MORE -> text("more");
            case CHANCE -> function.luck().whole().map(chance -> lots(slot.ask(), chance.times(), chance.of())).orElseGet(() -> text("none.chance"));
            case CHOICE -> function.luck().between(slot.phrase() - 1, slot.phrase()).map(choice -> lots(slot.ask(), choice.weight(), choice.otherWeight())).orElseGet(() -> text("none.choice"));
            case CALL -> function.call().isEmpty() ? text("call.nothing") : Component.literal(CipherText.name(function.call()));
        };
    }

    /** "1 em 4", or "uma só, 5 para 3" */
    private static Component lots(Ask ask, int one, int other) {
        return text(id(ask) + ".of", one, other);
    }

    private static Sign turned(int eighths) {
        return Sign.values()[Sign.TURN_0.ordinal() + eighths];
    }

    private static Component answer(ChalkFunction function, Slot slot) {
        return switch (function.answer(slot)) {
            case Answer.Usual usual -> Component.literal(argument(function, slot));
            case Answer.Inner inner -> text("measured");
            case Answer.Along along -> chord(along.chord());
            case Answer.Summed summed -> text(slot.question() == Question.WHERE ? "climb" : "sum", Component.translatable(summed.read().what().translationKey()));
            case Answer.Gathered gathered -> dotted(slot.question() == Question.HOW_FAR ? text("hours") : Component.translatable(Sign.WAVE.translationKey()), gathered.dots());
            case Answer.Symbol symbol -> symbol.sign() == Sign.AMOUNT ? Component.literal(Integer.toString(symbol.dots()))
                    : symbol.sign() == Sign.TOWARD ? toward(symbol.matter()) : symbol.sign() == Sign.CIPHER ? Component.literal(CipherText.name(symbol.matter())) : symbol.sign() == Sign.PROPERTY ? PropertyWords.name(symbol.matter())
                    : symbol.sign() == Sign.BLOCK ? block(symbol.matter()) : dotted(Component.translatable(symbol.sign().translationKey()), symbol.dots());
        };
    }

    /** "Rumo a casa" */
    private static Component toward(String name) {
        return Component.translatable(Sign.TOWARD.translationKey() + ".named", name);
    }

    /** "Corda refinada, no relógio" */
    private static Component chord(Chord chord) {
        return text("chord." + (chord.refined() ? "refined" : "whole") + (chord.step() < 0.0D ? ".back" : ""));
    }

    /** A block, or a group of them. */
    private static Component block(String name) {
        return NetworkWords.matter(new Mark(Spot.CENTER, Sign.BLOCK, 0, name));
    }

    private static Component dotted(Component name, int dots) {
        return dots == 0 ? name : Component.empty().append(name).append(" " + dots);
    }

    /** The name of an open slot. The second one with the same question gets a number. */
    private static String argument(ChalkFunction function, Slot slot) {
        String name = text("gap." + id(slot.question())).getString();
        int before = (int) function.gaps().stream().takeWhile(gap -> !gap.equals(slot)).filter(gap -> gap.question() == slot.question()).count();
        return before == 0 ? name : name + (before + 1);
    }

    static Component name(Slot slot, Choice choice) {
        if (choice.kind() != null) {
            return text("does." + id(choice.kind()));
        }
        if (choice.frame() != null) {
            return text("frame.of", turn(choice.frame()));
        }
        if (choice.sign() == Sign.LUCK) {
            String[] parts = choice.matter().split("[/:]");
            return lots(slot.ask(), Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
        }
        if (choice.sign() == Sign.TOWARD) {
            return toward(choice.matter());
        }
        if (choice.sign() == Sign.CIPHER) {
            return Component.literal(CipherText.name(choice.matter()));
        }
        if (choice.sign() == Sign.PROPERTY) {
            return PropertyWords.name(choice.matter());
        }
        if (choice.sign() == Sign.BLOCK) {
            return block(choice.matter());
        }
        if (choice.sign() == Sign.CHORD || choice.sign() == Sign.SUM) {
            return answer(choice.then(), slot);
        }
        if (choice.sign() != null) {
            return slot.ask() == Ask.NOTICE ? text("notice.tells") : slot.question() == Question.HOW_FAR && choice.sign() == Sign.TIME ? text("hours")
                    : slot.question() == Question.HOW_MUCH && choice.sign() == Sign.COUNT ? text("measured") : Component.translatable(choice.sign().translationKey());
        }
        if (choice.amount() > 0) {
            return text("blocks", choice.amount());
        }
        return text("none." + id(slot.ask()));
    }

    static Component hint(Slot slot, Choice choice) {
        if (choice.kind() != null) {
            return text("does." + id(choice.kind()) + ".hint");
        }
        if (choice.frame() != null) {
            return text("frame.hint", AnchorDrawing.name(new Shape(choice.frame().corners(), choice.frame().step())));
        }
        if (choice.sign() == Sign.CIPHER) {
            return text(slot.ask() == Ask.CALL ? "call.hint" : "counted.hint");
        }
        if (choice.sign() == Sign.LUCK) {
            return text(id(slot.ask()) + ".hint");
        }
        if (choice.sign() == Sign.PROPERTY) {
            return PropertyTable.find(choice.matter()).map(PropertyWords::does).orElseGet(() -> Component.translatable("property.mathmod.gone"));
        }
        if (choice.sign() == Sign.BLOCK) {
            return text("block.hint");
        }
        if (choice.sign() != null) {
            return slot.ask() == Ask.NOTICE ? text("notice.hint") : slot.question() == Question.HOW_FAR && choice.sign() == Sign.TIME ? text("hours.hint")
                    : slot.question() == Question.HOW_MUCH && choice.sign() == Sign.COUNT ? text("measured.hint") : Component.translatable(choice.sign().hintKey());
        }
        return choice.amount() > 0 ? text(id(slot.ask()) + ".hint") : text("none." + id(slot.ask()) + ".hint");
    }

    private static String turn(Frame frame) {
        return frame.step() + "/" + frame.corners();
    }

    private static Component number(double blocks) {
        return ProgramMessageComponents.number(Math.round(blocks * 100.0D) / 100.0D);
    }

    /** One line for each step. The open slots are the arguments. */
    static List<String> code(ChalkFunction function) {
        List<String> lines = new ArrayList<>();
        StringBuilder arguments = new StringBuilder();
        function.gaps().forEach(gap -> arguments.append(" (").append(argument(function, gap)).append(" : ").append(type(gap.question()).getString()).append(")"));
        lines.add(text("code.spell").getString() + arguments + " =");
        List<Slot> slots = function.slots();
        for (int i = 0; i < function.phrases().size(); i++) {
            Phrase phrase = function.phrases().get(i);
            int second = i;
            function.luck().between(i - 1, i).ifPresent(choice -> lines.add("  " + text("code.choice", choice.weight(), choice.otherWeight()).getString()));
            Slot first = new Slot(Ask.CORNER, second, false, phrase.kind().questions().getFirst());
            lines.add("  " + low(answer(function, first)));
            // The circle goes around all of it, so each figure is within it.
            if (function.until() > 0.0D && (phrase.who() != Sign.SELF || slots.stream().noneMatch(slot -> slot.ask() == Ask.UNTIL))) {
                lines.add("  |> " + text(function.from() > 0.0D ? "code.between" : "code.within", number(function.until()), number(function.from())).getString());
            }
            lines.add("  |> " + call(function, i, phrase, false));
            if (phrase.becomes() != null) {
                lines.add("  |> " + low(Component.translatable(phrase.becomes().translationKey())));
            }
        }
        if (!function.call().isEmpty()) {
            lines.add("  |> " + low(Component.literal(CipherText.name(function.call()))));
        }
        function.luck().whole().ifPresent(chance -> lines.add("  |> " + text("code.chance", chance.times(), chance.of()).getString()));
        function.notice().ifPresent(notice -> lines.add("  |> " + text("code.notice").getString() + (notice.delay() > 0 ? " " + notice.delay() : "")));
        return lines;
    }

    private static String call(ChalkFunction function, int index, Phrase phrase, boolean inner) {
        if (phrase.sealsBlocks()) {
            return text("verb.seal").getString();
        }
        StringBuilder call = new StringBuilder(text("verb." + id(phrase.kind())).getString());
        List<Question> questions = phrase.kind().questions();
        for (Question question : inner ? questions : questions.subList(1, questions.size())) {
            Slot slot = new Slot(Ask.CORNER, index, inner, question);
            Answer answer = phrase.answer(question);
            if (answer instanceof Answer.Usual && function.slots().stream().noneMatch(slot::equals)) {
                // Nothing is asked there, as for the level of a state without one.
                continue;
            }
            call.append(' ');
            String told = answer instanceof Answer.Inner measure ? call(function, index, measure.phrase(), true) : low(answer(function, slot));
            call.append(told.contains(" ") ? "(" + told + ")" : told);
            if (question == Question.WHERE && !function.frames().isEmpty()) {
                call.append(" (").append(text("code.turn", value(function, new Slot(Ask.FRAME, index, false, null))).getString()).append(")");
            }
        }
        return call.toString();
    }

    private static String low(Component name) {
        return name.getString().toLowerCase(Locale.ROOT);
    }
}
