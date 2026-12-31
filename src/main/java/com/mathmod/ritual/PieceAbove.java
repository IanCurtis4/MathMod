package com.mathmod.ritual;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieceBlockEntity;
import com.mathmod.block.SolidPieces;
import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.CipherText;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Phrase;
import com.mathmod.drawing.Sign;
import com.mathmod.figure.OverheadWords;
import com.mathmod.item.CipherSheets;
import com.mathmod.scene.Above;
import com.mathmod.solid.Node;
import com.mathmod.solid.Overhead;
import com.mathmod.solid.SolidForm;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

/** Tells a piece in the air node by node, with the drawings that it reads, for whoever looks at the ritual under it. */
public final class PieceAbove {
    private static final String KEY = "above.mathmod.";
    private static final String HINT = "screen.mathmod.node_sign.";
    private static final int TICKS = 20;
    private static final int EIGHTHS = 8;

    /** Where a node counts. @param reach how far it counts creatures, or 0 when it counts something else */
    private record Count(BlockPos from, double reach) {
    }

    private PieceAbove() {
    }

    public static Optional<Above> of(ServerLevel level, RuneAnchorBlockEntity anchor) {
        SolidForm form = anchor.solid().orElse(null);
        if (form == null || anchor.hasProgram()) {
            return Optional.empty();
        }
        List<Above.Told> nodes = form.nodes().stream().filter(node -> !form.lost().contains(node))
                .sorted(Comparator.comparing(node -> !form.marks().containsKey(node))).limit(Above.MOST).map(node -> told(level, anchor, form, node)).toList();
        return Optional.of(new Above(nodes, OverheadWords.describe(level, anchor), acts(level, anchor)));
    }

    private static double acts(ServerLevel level, RuneAnchorBlockEntity anchor) {
        return anchor.great().isPresent() || anchor.overhead().filter(over -> over.part() == Sign.PART_REACH).isEmpty() ? 0.0D
                : anchor.now(level).filter(now -> now.found() && now.until() > 0.0D).map(CircleReading::until).orElse(0.0D);
    }

    private static Above.Told told(ServerLevel level, RuneAnchorBlockEntity anchor, SolidForm form, Node node) {
        BlockPos middle = anchor.getBlockPos();
        BlockPos at = SolidPieces.place(middle, node);
        Mark mark = form.marks().get(node);
        if (mark == null) {
            return new Above.Told(at, Optional.empty(), Component.translatable(KEY + "empty"), "", Optional.empty(), 0.0D, Optional.empty());
        }
        Overhead over = form.overhead().said();
        Component says = says(form, over, node, mark);
        String now = "";
        Optional<Component> warns = Optional.empty();
        Optional<Count> count = Optional.empty();
        if (Overhead.counts(mark.sign())) {
            boolean roll = mark.sign() == Sign.PLUMB && NodeSense.signed(level, middle, at).isPresent();
            count = roll ? NodeSense.signed(level, middle, at).map(drawn -> new Count(drawn.getBlockPos(), 0.0D)) : count(level, middle, at, mark);
            if (roll) {
                says = Component.translatable(KEY + "roll");
            } else if (form.singing().isEmpty()) {
                OptionalInt value = NodeSense.count(level, middle, at, mark);
                now = value.isPresent() ? Integer.toString(value.getAsInt()) : "?";
                warns = value.isPresent() ? tooFar(middle, over, count) : Optional.of(Component.translatable(KEY + "nothing", NodeSense.THREAD));
            }
        } else if (over != null && mark.sign() == over.part()) {
            now = now(level, anchor, over);
        }
        if (warns.isEmpty() && over == null && node.equals(form.overhead().where())) {
            warns = Optional.of(OverheadWords.line(form));
        }
        return new Above.Told(at, Optional.of(mark), says, now, count.map(Count::from), count.map(Count::reach).orElse(0.0D), warns);
    }

    /** What the piece makes of its part now. */
    private static String now(ServerLevel level, RuneAnchorBlockEntity anchor, Overhead over) {
        OptionalDouble heard = anchor.sense().heard(level, anchor.getBlockPos(), over);
        return heard.isEmpty() ? "" : over.part() == Sign.PART_WHO ? Integer.toString(over.few(level.getGameTime(), heard.getAsDouble()).most()) : over.part() == Sign.PART_WAY ? Math.round(360.0D * over.turn(level.getGameTime(), heard.getAsDouble())) % 360 + "\u00b0"
                : Math.round(100.0D * over.share(level.getGameTime(), heard.getAsDouble())) + "%";
    }

    private static Component says(SolidForm form, Overhead over, Node node, Mark mark) {
        Sign sign = mark.sign();
        if (sign == Sign.CIPHER) {
            Component name = CipherText.read(mark.matter()).map(CipherSheets::name).orElseGet(() -> Component.translatable(sign.translationKey()));
            return over == null ? Component.translatable(KEY + (form.singing().isPresent() ? "sings" : "cipher"), name)
                    : Component.translatable(KEY + "cipher", name).append(" ").append(Component.translatable(KEY + "count." + id(over)));
        }
        if (over == null) {
            boolean way = form.rewriting().isPresent() && (sign == Sign.UP || sign == Sign.AWAY || sign == Sign.STEP);
            return Component.translatable(sign.group() == Sign.Group.PART ? sign.hintKey() : HINT + (way ? "way." : "") + sign.id());
        }
        if (sign == Sign.PLUMB) {
            return Component.translatable(KEY + "plumb").append(" ").append(Component.translatable(KEY + "count." + id(over)));
        }
        if (sign == over.part()) {
            return Component.translatable(KEY + sign.id());
        }
        if (sign == Sign.TIME) {
            return Component.translatable(KEY + (over.role() == Overhead.Role.FOLLOWS ? "takes" : over.part() == Sign.PART_WHO ? "turn" : "round"), over.ticks() / TICKS);
        }
        if (sign == Sign.AMOUNT) {
            return over.role() == Overhead.Role.FOLLOWS ? Component.translatable(KEY + "most", over.most()) : over.part() == Sign.PART_WHO ? Component.translatable(KEY + "few", mark.dots())
                    : Component.translatable(KEY + "stays", mark.dots(), EIGHTHS);
        }
        return Component.translatable(HINT + sign.id());
    }

    private static String id(Overhead over) {
        return over.part() == Sign.PART_WHO && over.role() != Overhead.Role.TIME ? "who" : over.role().name().toLowerCase(Locale.ROOT);
    }

    private static Optional<Count> count(ServerLevel level, BlockPos middle, BlockPos node, Mark mark) {
        return mark.sign() == Sign.CIPHER ? CipherText.read(mark.matter()).filter(Cipher::counts).map(cipher -> new Count(node, reach(cipher.reading(false))))
                : NodeSense.below(level, middle, node).map(drawn -> new Count(drawn.getBlockPos(), drawn.network().found() ? 0.0D : reach(drawn.now(level).orElse(drawn.circle()))));
    }

    private static double reach(CircleReading circle) {
        Sign who = circle.found() && circle.phrases().getFirst().kind() == Phrase.Kind.MEASURE ? circle.phrases().getFirst().who() : null;
        return who == Sign.FOES || who == Sign.CREATURES ? CorrespondenceRitual.plainReach(circle.until()) : 0.0D;
    }

    /** A count that stands beside the circle does not see who comes to the circle, unless it reaches that far. */
    private static Optional<Component> tooFar(BlockPos middle, Overhead over, Optional<Count> count) {
        return over == null ? Optional.empty() : count.filter(found -> found.reach() > 0.0D && Math.sqrt(found.from().distSqr(middle)) > found.reach())
                .map(found -> Component.translatable(KEY + "too_far", number(found.reach()), number(Math.sqrt(found.from().distSqr(middle)))));
    }

    /** The same for the node that the circle listens to. */
    public static Optional<Component> tooFar(ServerLevel level, RuneAnchorBlockEntity anchor, Overhead over) {
        return over.heard() == null ? Optional.empty()
                : tooFar(anchor.getBlockPos(), over, count(level, anchor.getBlockPos(), SolidPieces.place(anchor.getBlockPos(), over.heard()), over.said()));
    }

    private static String number(double blocks) {
        return String.format(Locale.ROOT, "%.1f", blocks).replace(".0", "");
    }

    /** The Anchors whose drawings this piece reads. */
    static List<BlockPos> read(ServerLevel level, RuneAnchorBlockEntity anchor) {
        BlockPos middle = anchor.getBlockPos();
        return anchor.hasProgram() ? List.of() : anchor.solid().stream().flatMap(form -> form.marks().entrySet().stream()).filter(entry -> entry.getValue().sign() == Sign.PLUMB)
                .map(entry -> SolidPieces.place(middle, entry.getKey()))
                .flatMap(node -> NodeSense.below(level, middle, node).or(() -> NodeSense.signed(level, middle, node)).stream()).map(RuneAnchorBlockEntity::getBlockPos).distinct().toList();
    }

    /** The Anchors with a piece that hangs a plumb line over this one. */
    static List<BlockPos> readers(ServerLevel level, BlockPos pos) {
        List<BlockPos> found = new ArrayList<>();
        for (int up = 1; up <= NodeSense.THREAD; up++) {
            BlockPos node = pos.above(up);
            if (level.getBlockEntity(node) instanceof RuneAnchorBlockEntity) {
                // A line from above ends there.
                break;
            }
            if (level.getBlockEntity(node) instanceof SolidPieceBlockEntity piece && piece.piece() != null && level.isLoaded(piece.piece().middle(node))
                    && level.getBlockEntity(piece.piece().middle(node)) instanceof RuneAnchorBlockEntity other && read(level, other).contains(pos)) {
                found.add(other.getBlockPos());
            }
        }
        return found;
    }
}
