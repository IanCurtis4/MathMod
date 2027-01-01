package com.mathmod.drawing;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/** The symbols that chalk puts on a spot of a drawing. They look the same as in the formulas of the Proof Desk. */
public enum Sign {
    SELF(Group.WHO, "formula/icon_self", 16, 16),
    CREATURES(Group.WHO, "formula/icon_group", 16, 16),
    FOES(Group.WHO, "formula/icon_foes", 16, 16),
    ORE(Group.WHO, "formula/icon_ore", 16, 16),
    /** Those who signed. It stands alone in the middle of a circle, where people sign. */
    ROLL(Group.WHO, "formula/icon_roll", 16, 16),
    /** A line takes it to an hour, which is a turn on the other end. */
    SUN(Group.WHO, "formula/icon_sun", 16, 16),

    UP(Group.WHERE, "formula/icon_push", 16, 16),
    GAZE(Group.WHERE, "formula/icon_gaze", 16, 16),
    AHEAD(Group.WHERE, "runes/forward_basis_vector", 16, 16),
    STEP(Group.WHERE, "formula/step", 5, 6),
    /** Toward a point that the place knows. The {@link Mark} says its name, and only the window of the chalk writes it. */
    TOWARD(Group.WHERE, "formula/toward", 11, 11),
    /** From the Anchor to whoever gets it, and on. */
    AWAY(Group.WHERE, "formula/away", 11, 11),
    /** Along the {@link Chord} that is drawn on a circle or a figure around the Anchor. */
    CHORD(Group.WHERE, "formula/chord", 11, 11),

    IMPULSE(Group.HOW_MUCH, "formula/impulse", 9, 9),
    TIME(Group.HOW_MUCH, "quantities/duration", 16, 16),
    COUNT(Group.HOW_MUCH, "formula/count", 7, 8),
    WAVE(Group.HOW_MUCH, "formula/wave", 13, 11),
    /** Dots alone. */
    AMOUNT(Group.HOW_MUCH, null, 0, 0),
    /** A symbol of a player for a whole circle. The {@link Mark} has the copy, and only the window of the chalk writes it. */
    CIPHER(Group.HOW_MUCH, "formula/cipher", 13, 13),

    /** One item or a group of items. The {@link Mark} says which. */
    MATTER(Group.MATTER, null, 0, 0),
    ANYTHING(Group.MATTER, "formula/anything", 11, 11),
    LIQUID(Group.MATTER, "formula/liquid", 9, 11),
    SPARK(Group.MATTER, "formula/spark", 9, 11),
    /** What Spark becomes without a loss. A square keeps furnaces hot with it. Where a number is asked, it is how hot the place is. */
    HEAT(Group.MATTER, "formula/heat", 11, 11),
    REMAINDER(Group.MATTER, "formula/remainder", 11, 11),

    /** What the place is like, from 0 to 8. A count asks for these, and so does a corner of a circle that wants a number. */
    LIGHT(Group.SKY, "formula/light", 11, 11),
    NIGHT(Group.SKY, "formula/night", 11, 11),
    RAIN(Group.SKY, "formula/rain", 11, 11),
    /** How well the place keeps things in order, which is the field of resonance. */
    ORDER(Group.SKY, "formula/order", 11, 11),

    HERE(Group.SITE, "formula/here", 11, 11),
    NETWORK(Group.SITE, "formula/network", 13, 13),
    /** Every block of one kind, or of a group of kinds, inside of the circle. The {@link Mark} says which. */
    BLOCK(Group.SITE, "formula/icon_block", 16, 16),
    /** A solid that keeps items. It stands alone in the middle of a circle. */
    CHAMBER(Group.SITE, "formula/chamber", 13, 13),

    TURN_0(Group.TURN, "formula/turn_0", 13, 13),
    TURN_1(Group.TURN, "formula/turn_1", 13, 13),
    TURN_2(Group.TURN, "formula/turn_2", 13, 13),
    TURN_3(Group.TURN, "formula/turn_3", 13, 13),
    TURN_4(Group.TURN, "formula/turn_4", 13, 13),

    PLACE(Group.MEASURE, "formula/place", 9, 9),
    SPEED(Group.MEASURE, "runes/entity_velocities", 16, 16),
    JOIN(Group.MEASURE, "formula/join", 9, 7),
    SPLIT(Group.MEASURE, "formula/split", 7, 7),
    FULL(Group.MEASURE, "formula/full", 9, 11),
    WORKING(Group.MEASURE, "formula/working", 11, 11),
    /** How mixed things are, from 0 to 8. A pentagon measures it, and on a ray of a {@link Disc} it is how much of it to take away. */
    ENTROPY(Group.MEASURE, "formula/entropy", 11, 11),

    FLAG(Group.BECOMES, "formula/icon_mark", 16, 16),
    SIGNAL(Group.BECOMES, "runes/emit_anchor_redstone", 16, 16),
    /** What goes on along the chalk line: a value of a network, or the news that a circle has acted. */
    NOTE(Group.BECOMES, "formula/note", 11, 9),
    /** A bell, and words for those who signed. Only what a network says becomes this. */
    CALL(Group.BECOMES, "formula/call", 11, 11),

    /** The question of a function that nobody answered yet. */
    GAP(Group.FUNCTION, "formula/gap", 11, 11),
    /** What was rolled up so far. Its dots are where that starts. */
    COIL(Group.FUNCTION, "formula/coil", 11, 11),
    GREATEST(Group.FUNCTION, "formula/greatest", 11, 11),
    LEAST(Group.FUNCTION, "formula/least", 11, 11),
    SUM(Group.FUNCTION, "formula/sum", 11, 11),
    MISSING(Group.FUNCTION, "formula/missing", 11, 11),
    /** On the line of a list: without any bead the answer is nothing, or as many as its dots. */
    MAYBE(Group.IF_NONE, "formula/maybe", 11, 11),
    /** On the end of a line: it goes to the other end in halves, until what the line says hardly changes. */
    REFINE(Group.LIMIT, "formula/refine", 11, 11),
    /** On both ends of a line, which says how often what it touches acts. {@link Luck} reads it. */
    LUCK(Group.LIMIT, "formula/luck", 11, 11),
    /** On any stroke: what reaches it leaves at the same angle. {@link Rebound} reads it. */
    REBOUND(Group.LIMIT, "formula/rebound", 11, 11),

    HEAL(Group.STATE, "quantities/vitality", 16, 16),
    CLEANSE(Group.STATE, "runes/cleanse_entities_plan", 16, 16),
    RESISTANCE(Group.STATE, "runes/resistance_entities_plan", 16, 16),
    ABSORPTION(Group.STATE, "runes/absorption_entities_plan", 16, 16),
    SWIFTNESS(Group.STATE, "runes/speed_entities_plan", 16, 16),
    INVISIBILITY(Group.STATE, "runes/invisibility_entities_plan", 16, 16),
    NIGHT_SIGHT(Group.STATE, "runes/night_vision_entities_plan", 16, 16),
    WITHERING(Group.STATE, "runes/wither_entities_plan", 16, 16),
    SOUL_BIND(Group.STATE, "runes/soul_bind_entities_plan", 16, 16),
    INFUSION(Group.STATE, "runes/vital_infusion_plan", 16, 16),
    PARSIMONY(Group.STATE, "runes/parsimony_plan", 16, 16),
    CONSERVATION(Group.STATE, "runes/conservation_plan", 16, 16),
    /** Blocks that are closed with all that is in them. A square closes them, and a line takes them somewhere else. */
    SEALED(Group.STATE, "formula/sealed", 11, 11),
    /** One that a file describes. The {@link Mark} says which, and {@link Phrase#given} what it does. On the line of a list it is read. */
    PROPERTY(Group.STATE, "formula/property", 11, 11),
    /** The parts of a circle that a piece over it may move. Only the nodes of a piece take these. */
    PART_WAY(Group.PART, "formula/part_way", 11, 11),
    PART_REACH(Group.PART, "formula/part_reach", 11, 11),
    PART_STRENGTH(Group.PART, "formula/part_strength", 11, 11),
    /** On a node: the number that the drawing under it counts. */
    PLUMB(Group.PART, "formula/plumb", 11, 11),
    /** On a node: the magic below once more, in a part of its space. Its dots are into how many the side is cut. */
    ITSELF(Group.PART, "formula/itself", 11, 11),
    /** The fourth axis. Only a piece in the air turns something around it. */
    OUTSIDE(Group.PART, "formula/outside", 11, 11),
    /** On a node: how many of those that the circle below finds get it. */
    PART_WHO(Group.PART, "formula/part_who", 11, 11),
    /** What the drawing itself is like, from 1 to 8. {@link FigureShape} measures it, and it stands where a number is asked. */
    ANGLE(Group.SHAPE, "formula/angle", 11, 11),
    EVENNESS(Group.SHAPE, "formula/evenness", 11, 11),
    BEARING(Group.SHAPE, "formula/bearing", 11, 11),
    DISTANCE(Group.SHAPE, "formula/distance", 11, 11);

    /** The question that a symbol answers. */
    public enum Group {
        WHO, WHERE, HOW_MUCH, MATTER, SKY, SITE, TURN, MEASURE, BECOMES, FUNCTION, IF_NONE, LIMIT, STATE, PART, SHAPE;

        public String translationKey() {
            return "chalk_sign.mathmod.group." + name().toLowerCase(Locale.ROOT);
        }
    }

    private final Group group;
    private final String texture;
    private final int width;
    private final int height;

    Sign(Group group, String texture, int width, int height) {
        this.group = group;
        this.texture = texture;
        this.width = width;
        this.height = height;
    }

    public Group group() {
        return group;
    }

    /** Empty for the symbol that is only dots. */
    public Optional<String> texture() {
        return Optional.ofNullable(texture).map(path -> "textures/gui/" + path + ".png");
    }

    /** The name of the rune of the Proof Desk that it looks like, if any. */
    public Optional<String> rune() {
        return Optional.ofNullable(texture).filter(path -> path.startsWith("runes/")).map(path -> path.substring("runes/".length()));
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    /** The small ones are twice as large on the floor, unless that would cover their dots. */
    public int floorScale() {
        return width < 10 && !measured() ? 2 : 1;
    }

    /** True when dots around it say how much. */
    public boolean measured() {
        return group == Group.HOW_MUCH && this != CIPHER || group == Group.MATTER && this != HEAT || this == GAZE || this == FULL || this == COIL || this == MAYBE || this == ITSELF || this == CHAMBER || this == LUCK;
    }

    /** The fewest dots it can have. None means the usual amount. */
    public int fewestDots() {
        return this == AMOUNT || this == LUCK ? 1 : 0;
    }

    /** A figure is read from the corner that says who, or what, which has a second ring. */
    public boolean starts() {
        return group == Group.WHO || group == Group.MATTER || group == Group.SKY;
    }

    /**
     * Only the drawings of a network use these. {@link CircleReading} reads some of them: a note in the middle of a circle, a
     * block in a drawing with {@link #SEALED}, and what is {@linkplain #ofPlace() like the place} where a number is asked.
     */
    public boolean ofNetwork() {
        return group == Group.MATTER || group == Group.SKY || group == Group.SITE && this != CHAMBER || ofList() || this == FULL || this == WORKING || this == ENTROPY || this == NOTE || this == CALL;
    }

    /** What a place is like. As the number of a corner, it is read when the circle acts. */
    public boolean ofPlace() {
        return group == Group.SKY || this == HEAT;
    }

    /** What the drawing is like. Nobody chooses its dots: they are measured, and a mark on the floor has none. */
    public boolean ofShape() {
        return group == Group.SHAPE;
    }

    /** Only a list uses these. */
    public boolean ofList() {
        return group == Group.FUNCTION || group == Group.IF_NONE;
    }

    /** States that only work on others. Of {@link #PROPERTY} only {@link Phrase#given} knows this and what follows. */
    public boolean harms() {
        return this == WITHERING || this == SOUL_BIND;
    }

    /** States that change the cost of the magic of a player. */
    public boolean needsSelf() {
        return this == PARSIMONY || this == CONSERVATION;
    }

    /** Defensive alchemy, which is the only thing its proof does. */
    public boolean defends() {
        return this == CLEANSE || this == RESISTANCE || this == ABSORPTION;
    }

    /** False for a state where more dots would change nothing. */
    public boolean hasLevel() {
        return this != CLEANSE && this != SOUL_BIND && this != SEALED;
    }

    /** The symbol names something that the game has, which it shows in its own place. */
    public boolean names() {
        return this == MATTER || this == LIQUID || this == BLOCK || this == TOWARD || this == CIPHER || this == PROPERTY;
    }

    /** False for what happens at once. */
    public boolean lasts() {
        return this != HEAL && this != CLEANSE && this != SEALED;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String translationKey() {
        return "chalk_sign.mathmod." + id();
    }

    /** What it means. The states share one text, because their names say it. */
    public String hintKey() {
        return group == Group.STATE && this != PROPERTY && this != SEALED ? "chalk_sign.mathmod.state.hint" : translationKey() + ".hint";
    }

    public static Optional<Sign> fromId(String id) {
        return Arrays.stream(values()).filter(sign -> sign.id().equals(id)).findFirst();
    }
}
