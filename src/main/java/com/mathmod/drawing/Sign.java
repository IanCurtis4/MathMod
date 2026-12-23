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

    UP(Group.WHERE, "formula/icon_push", 16, 16),
    GAZE(Group.WHERE, "formula/icon_gaze", 16, 16),
    AHEAD(Group.WHERE, "runes/forward_basis_vector", 16, 16),
    STEP(Group.WHERE, "formula/step", 5, 6),

    IMPULSE(Group.HOW_MUCH, "formula/impulse", 9, 9),
    TIME(Group.HOW_MUCH, "quantities/duration", 16, 16),
    COUNT(Group.HOW_MUCH, "formula/count", 7, 8),
    WAVE(Group.HOW_MUCH, "formula/wave", 13, 11),
    /** Dots alone. */
    AMOUNT(Group.HOW_MUCH, null, 0, 0),

    TURN_0(Group.TURN, "formula/turn_0", 13, 13),
    TURN_1(Group.TURN, "formula/turn_1", 13, 13),
    TURN_2(Group.TURN, "formula/turn_2", 13, 13),
    TURN_3(Group.TURN, "formula/turn_3", 13, 13),
    TURN_4(Group.TURN, "formula/turn_4", 13, 13),

    PLACE(Group.MEASURE, "formula/place", 9, 9),
    SPEED(Group.MEASURE, "runes/entity_velocities", 16, 16),
    JOIN(Group.MEASURE, "formula/join", 9, 7),
    SPLIT(Group.MEASURE, "formula/split", 7, 7),

    FLAG(Group.BECOMES, "formula/icon_mark", 16, 16),
    SIGNAL(Group.BECOMES, "runes/emit_anchor_redstone", 16, 16),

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
    CONSERVATION(Group.STATE, "runes/conservation_plan", 16, 16);

    /** The question that a symbol answers. */
    public enum Group {
        WHO, WHERE, HOW_MUCH, TURN, MEASURE, BECOMES, STATE;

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
        return group == Group.HOW_MUCH || this == GAZE;
    }

    /** The fewest dots it can have. None means the usual amount. */
    public int fewestDots() {
        return this == AMOUNT ? 1 : 0;
    }

    /** A figure is read from the corner that says who, which has a second ring. */
    public boolean starts() {
        return group == Group.WHO;
    }

    /** States that only work on others. */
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
        return this != CLEANSE && this != SOUL_BIND;
    }

    /** False for what happens at once. */
    public boolean lasts() {
        return this != HEAL && this != CLEANSE;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String translationKey() {
        return "chalk_sign.mathmod." + id();
    }

    /** What it means. The states share one text, because their names say it. */
    public String hintKey() {
        return group == Group.STATE ? "chalk_sign.mathmod.state.hint" : translationKey() + ".hint";
    }

    public static Optional<Sign> fromId(String id) {
        return Arrays.stream(values()).filter(sign -> sign.id().equals(id)).findFirst();
    }
}
