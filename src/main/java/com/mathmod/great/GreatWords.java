package com.mathmod.great;

import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.GreatArcs;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.figure.AnchorFigure;
import com.mathmod.great.GreatReading.Corner;
import com.mathmod.great.GreatReading.Trouble;
import com.mathmod.library.Gives;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.scene.PieceLinks;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.IntStream;

/** Says in words what a great figure does, and what its corners give or lack. */
public final class GreatWords {
    public static final String KEY = "great.mathmod.";
    private static final String GIVES = "screen.mathmod.library.gives.";

    /**
     * What stands over the middle of a figure.
     *
     * @param missing blocks that the circle still needs for one of its halves
     */
    public record Upright(Optional<GreatProfile> profile, int missing) {
        public static Upright of(RuneAnchorBlockEntity anchor) {
            return new Upright(anchor.profile(), anchor.profile().filter(profile -> !profile.stands())
                    .map(profile -> profile.missing(GreatArcs.standing(anchor.getLevel(), anchor.getBlockPos(), profile)).size()).orElse(0));
        }
    }

    private GreatWords() {
    }

    public static String titleKey(GreatReading reading) {
        return KEY + reading.verb().map(verb -> id(verb)).orElse("title");
    }

    /** The name of what it does in a formula. */
    public static String kind(GreatVerb verb) {
        return "great." + id(verb);
    }

    /** One line for the figure, one for its sides, one for each corner, and one for what stands over it. How it goes comes before all of them. */
    public static List<Component> describe(GreatFigure figure, GreatReading reading, Upright upright, List<Component> now) {
        List<Component> lines = new ArrayList<>();
        lines.add(words("figure", AnchorDrawing.name(figure.shape()), ProgramMessageComponents.number(Math.round(figure.radius() * 100.0D) / 100.0D)));
        int chalk = IntStream.range(0, figure.corners()).filter(side -> !figure.traced().contains(side)).map(side -> figure.side(side).chalk()).sum();
        lines.add(figure.closed() ? words("sides_done") : words("sides", figure.traced().size(), figure.corners(), chalk));
        if (reading.verb().isPresent()) {
            reading.corners().forEach(corner -> lines.add(PieceLinks.figure(0, words("corner",
                    PieceLinks.piece(corner.question(), asks(corner)), AnchorFigure.place(figure.corner(corner.index())), answer(corner, reading.verb().filter(GreatVerb::spreads).isPresent())))));
        }
        lines.add(reading.verb().filter(GreatVerb::spreads).isPresent() ? spread(figure, upright) : is(reading, GreatVerb.DESCENT) ? pole(figure, upright) : is(reading, GreatVerb.DRILL) ? tip(figure, upright) : is(reading, GreatVerb.MELTING) ? crucible(upright) : upright.profile().map(profile -> profile.outline().isPresent() || profile.motion().moves()
                ? OutlineWords.shell(!profile.stands() ? "guide" : profile.drawn() == GreatProfile.Drawn.ALL ? "whole" : "half", profile, figure, upright.missing(), false) : profile.stands()
                ? words(profile.drawn() == GreatProfile.Drawn.ALL ? "arc.whole" : "arc.half", profile.radius(), Math.round(profile.reach(figure)))
                : words("arc.guide", profile.radius(), Math.round(profile.reach(figure)), upright.missing())).orElseGet(() -> words("arc.none")));
        upright.profile().filter(profile -> profile.motion().moves()).ifPresent(profile -> lines.add(OutlineWords.motion("motion.told", profile, figure, false)));
        // Above the corners, where nobody has to scroll for it.
        lines.addAll(0, now);
        return lines;
    }

    /** The same shell as that of a Ward, which costs nothing by itself here. */
    private static Component spread(GreatFigure figure, Upright upright) {
        return upright.profile().map(profile -> {
            long reach = Math.round(GreatShell.of(profile, figure).widest());
            return profile.stands() ? words("spread.stands", reach) : words("spread.guide", reach, upright.missing());
        }).orElseGet(() -> words("arc.none"));
    }

    private static boolean is(GreatReading reading, GreatVerb verb) {
        return reading.verb().filter(verb::equals).isPresent();
    }

    private static Component pole(GreatFigure figure, Upright upright) {
        return upright.profile().map(profile -> profile.stands() ? words("pole.stands", Math.round(profile.reach(figure)))
                : words("pole.guide", Math.round(profile.reach(figure)), upright.missing())).orElseGet(() -> words("tip.none"));
    }

    private static Component crucible(Upright upright) {
        return upright.profile().map(profile -> profile.stands() ? words("crucible.stands", Math.round(profile.volume()))
                : words("crucible.guide", Math.round(profile.volume()), upright.missing())).orElseGet(() -> words("arc.none"));
    }

    private static Component tip(GreatFigure figure, Upright upright) {
        return upright.profile().filter(GreatProfile::drills).map(profile -> profile.stands() ? words("tip.stands", profile.radius(), Math.round(profile.reach(figure)))
                : words("tip.guide", profile.radius(), Math.round(profile.reach(figure)), upright.missing())).orElseGet(() -> words("tip.none"));
    }

    /**
     * What stands on a corner, against what it asks for.
     *
     * @param cipher true when a Cipher in the middle answers for an empty one
     */
    public static Component answer(Corner corner, boolean cipher) {
        if (corner.question() == null) {
            return corner.given().map(GreatWords::gives).orElseGet(() -> words("nobody"));
        }
        Component takes = gives(corner.question().takes());
        return corner.given().isEmpty() ? words(corner.question().starts() ? "lacks" : cipher ? "usual.cipher" : "usual", takes)
                : corner.right() ? takes : words("wrong", takes, gives(corner.given().get()));
    }

    public static Component asks(Corner corner) {
        return corner.question() == null ? words("asks.nothing") : words("asks." + id(corner.question()));
    }

    /** What is still wrong with the figure, its corners or its arc. Without that, the magic itself answers. */
    public static ProgramExecutionResult touch(GreatReading reading, GreatFigure figure, Upright upright) {
        Trouble found = reading.trouble();
        if (found == null) {
            boolean dives = is(reading, GreatVerb.DESCENT);
            boolean drills = dives || is(reading, GreatVerb.DRILL);
            // Another outline may be left from the figure that was here before.
            if (upright.profile().filter(profile -> profile.dives() == dives && (profile.drills() || profile.dives()) == drills).isEmpty()) {
                return trouble(drills ? "no_tip" : "no_profile");
            }
            return upright.profile().get().stands() ? ProgramExecutionResult.success(KEY + "ready")
                    : upright.missing() > 0 ? trouble(drills ? "tip_blocks" : "no_arc", upright.missing()) : trouble(drills ? "tip_chalk" : "arc_chalk");
        }
        return trouble(id(found.problem()), switch (found.problem()) {
            case OPEN -> new Object[]{figure.corners() - figure.traced().size()};
            case NO_VERB, NO_SPREAD -> new Object[0];
            case NESTED -> new Object[]{asks(found.corner())};
            case WRONG_CORNER -> new Object[]{asks(found.corner()), gives(found.corner().question().takes()), gives(found.corner().given().orElseThrow())};
            case NO_START -> new Object[]{asks(found.corner()), gives(found.corner().question().takes())};
        });
    }

    private static ProgramExecutionResult trouble(String key, Object... arguments) {
        return ProgramExecutionResult.failure(KEY + "trouble." + key, arguments);
    }

    private static Component gives(Gives gives) {
        return Component.translatable(GIVES + id(gives));
    }

    private static Component words(String key, Object... arguments) {
        return Component.translatable(KEY + key, arguments);
    }

    public static String id(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }
}
