package com.mathmod.ruin;

import com.mathmod.ritual.Ritual;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/** The six small ruins: a ritual that somebody of a tradition left behind, with one mistake in it. */
public enum Ruin implements StringRepresentable {
    /** Plains. One of the four witnesses is another thing than the rest. */
    CORRESPONDENCE(Ritual.CORRESPONDENCE, "stone_brick", "minecraft:stone_bricks", "minecraft:chiseled_stone_bricks", "minecraft:stripped_oak_log", "oak",
            "minecraft:mossy_stone_bricks", "minecraft:cracked_stone_bricks"),
    /** Savanna. One of the four voices is out of tune. */
    CHOIR(Ritual.CHOIR, "mud_brick", "minecraft:mud_bricks", "minecraft:packed_mud", "minecraft:stripped_acacia_log", "acacia",
            "minecraft:packed_mud", "minecraft:brown_terracotta"),
    /** Desert. A roof hides the sun from the needle. */
    GNOMON(Ritual.GNOMON, "sandstone", "minecraft:smooth_sandstone", "minecraft:chiseled_sandstone", "minecraft:orange_terracotta", "birch",
            "minecraft:cut_sandstone", "minecraft:sandstone"),
    /** Taiga. The mould has two sides that differ, and the piece stopped halfway. */
    LATHE(Ritual.LATHE, "cobblestone", "minecraft:mossy_cobblestone", "minecraft:cobblestone", "minecraft:spruce_planks", "spruce",
            "minecraft:cobblestone", "minecraft:mossy_cobblestone"),
    /** Snow. A corner fell, and the symmetry with it. */
    NETWORK(Ritual.NETWORK, "polished_blackstone_brick", "minecraft:polished_blackstone_bricks", "minecraft:chiseled_polished_blackstone", "minecraft:light_blue_terracotta", "spruce",
            "minecraft:cracked_polished_blackstone_bricks", "minecraft:polished_blackstone_bricks"),
    /** Between the villages, in all of those lands but the snow, which would cover its chalk. One of the three corners stands almost in line with the other two. */
    TRIANGULATION(Ritual.TRIANGULATION, "tuff_brick", "minecraft:tuff_bricks", "minecraft:chiseled_tuff", "minecraft:stripped_birch_log", "birch",
            "minecraft:polished_tuff", "minecraft:chiseled_tuff_bricks");

    public static final StringRepresentable.EnumCodec<Ruin> CODEC = StringRepresentable.fromEnum(Ruin::values);

    private final Ritual ritual;
    private final String family;
    final String bricks;
    final String carved;
    final String accent;
    final String wood;
    final String worn;
    final String cracked;

    /**
     * @param family how the names of its walls and slabs start
     * @param bricks what most of it is made of
     * @param carved the foot of its columns
     * @param accent what is on top of them
     * @param wood   of its signs
     * @param worn   a second block of the floor
     * @param cracked a third one
     */
    Ruin(Ritual ritual, String family, String bricks, String carved, String accent, String wood, String worn, String cracked) {
        this.ritual = ritual;
        this.family = family;
        this.bricks = bricks;
        this.carved = carved;
        this.accent = accent;
        this.wood = wood;
        this.worn = worn;
        this.cracked = cracked;
    }

    public Ritual ritual() {
        return ritual;
    }

    String wall() {
        return "minecraft:" + family + "_wall";
    }

    String slab() {
        return "minecraft:" + family + "_slab";
    }

    /** The rule of the mod itself. A village keeps these blocks, whatever a file says. */
    public SmallRuinRule shipped() {
        return new SmallRuinRule(true, new SmallRuinRule.Blocks(bricks, carved, accent, wall(), slab(), worn, cracked, "minecraft:" + wood + "_sign"),
                "mathmod:chests/small_ruin/" + getSerializedName());
    }

    /** The start of the keys of what its signs say. */
    public String key() {
        return "ruin.mathmod." + getSerializedName() + ".";
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
