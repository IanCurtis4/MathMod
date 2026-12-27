package com.mathmod.ruin;

import com.mathmod.MathMod;
import com.mathmod.drawing.Shape;
import com.mathmod.knowledge.KnowledgeGrant;
import com.mathmod.knowledge.KnowledgeKind;
import com.mathmod.util.NamespacedId;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * The five giant ruins, one of each tradition. Magic of chalk in the middle of each one has a single mistake, and one gesture
 * of the chalk mends it.
 *
 * <p>The rule here is the one that the mod ships in {@code data/mathmod/mathmod/great_ruins}. It counts when the file of a
 * data pack is refused and there was no valid one before.
 */
public enum GreatRuin {
    /** Taiga, the Boundary Builders: a dome with a slice missing. A symbol too many is rubbed out. */
    DOME(new GreatRuinRule(28, 40, 2, 78,
            blocks("mossy_cobblestone", "cobblestone", "mossy_stone_bricks", "stripped_spruce_wood", "cobblestone", "spruce_sign"),
            chest("dome"), List.of(), List.of(new Shape(8, 1), new Shape(12, 1)))),
    /** Desert, the Horizon Measurers: arcs of a shell that turned to stone. A point has no place, and gets one. */
    MERIDIANS(new GreatRuinRule(64, 64, 3, 60,
            blocks("smooth_sandstone", "cut_sandstone", "sandstone", "orange_terracotta", "smooth_sandstone", "birch_sign"),
            chest("meridians"), List.of(rune("cyclic_element"), rune("cyclic_rotate_y"), theorem("quarter_turn")), List.of())),
    /** Savanna, the Gatherers of Means: cubes of half the side each, whose heights come near to a double. A corner is marked. */
    SUM(new GreatRuinRule(16, 63, 2, 75,
            blocks("mud_bricks", "packed_mud", "terracotta", "stripped_acacia_wood", "mud_bricks", "acacia_sign"),
            chest("sum"), List.of(rune("number_sin"), rune("number_cos"), theorem("harmonic_step")), List.of())),
    /** Plains, the Compounders of Correspondence: two towers, floor for floor, and one is broken. A function is written. */
    TOWERS(new GreatRuinRule(22, 40, 2, 50,
            blocks("stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks", "stripped_oak_wood", "stone_bricks", "oak_sign"),
            chest("towers"), List.of(rune("soul_bind_entities_plan"), theorem("soul_constraint")), List.of())),
    /** Snow, the Keepers of the Remainder: what the upper half lost lies below, to the block. A line is closed. */
    HOURGLASS(new GreatRuinRule(13, 44, 2, 78,
            blocks("polished_blackstone_bricks", "cracked_polished_blackstone_bricks", "polished_blackstone", "light_blue_terracotta", "polished_blackstone_bricks", "spruce_sign"),
            chest("hourglass"), List.of(rune("conservation_plan"), theorem("conservation_lemma")), List.of()));

    private final GreatRuinRule shipped;

    GreatRuin(GreatRuinRule shipped) {
        this.shipped = shipped;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Optional<GreatRuin> of(String id) {
        return Arrays.stream(values()).filter(ruin -> ruin.id().equals(id)).findFirst();
    }

    /** The rule of the mod itself. */
    public GreatRuinRule shipped() {
        return shipped;
    }

    /** Before what its signs say. */
    public String key() {
        return "ruin.mathmod.great." + id() + ".";
    }

    private static GreatRuinRule.Blocks blocks(String wall, String worn, String cracked, String accent, String floor, String sign) {
        return new GreatRuinRule.Blocks("minecraft:" + wall, "minecraft:" + worn, "minecraft:" + cracked, "minecraft:" + accent, "minecraft:" + floor, "minecraft:" + sign, "minecraft:lantern");
    }

    private static String chest(String id) {
        return MathMod.MOD_ID + ":chests/great_ruin/" + id;
    }

    private static KnowledgeGrant rune(String id) {
        return new KnowledgeGrant(KnowledgeKind.RUNE, NamespacedId.of(MathMod.MOD_ID, id));
    }

    private static KnowledgeGrant theorem(String id) {
        return new KnowledgeGrant(KnowledgeKind.THEOREM, NamespacedId.of(MathMod.MOD_ID, id));
    }
}
