package com.mathmod.ruin;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mathmod.tables.Fields;
import com.mathmod.util.NamespacedId;

import java.util.List;
import java.util.Set;

/**
 * What {@code data/mathmod/mathmod/small_ruins/<ruin>.json} says about one small ruin. Its form is not here, because that is the
 * form of its ritual.
 *
 * @param enabled false for one that is not to be found in new land
 * @param chest   the loot of its chest, or of the barrel that the Lathe takes its blocks from
 */
public record SmallRuinRule(boolean enabled, Blocks blocks, String chest) {
    private static final Set<String> FIELDS = Set.of("schema_version", "enabled", "blocks", "chest");
    private static final Set<String> BLOCKS = Set.of("bricks", "carved", "accent", "wall", "slab", "worn", "cracked", "sign");

    /**
     * @param bricks  most of it, and the ground under it
     * @param carved  the foot of its columns
     * @param accent  what is on top of them, and what the Lathe turns
     * @param wall    a wall that joins its neighbors
     * @param slab    a slab
     * @param worn    a second block of the floor
     * @param cracked a third one
     * @param sign    a sign that stands on the floor
     */
    public record Blocks(String bricks, String carved, String accent, String wall, String slab, String worn, String cracked, String sign) {
        /** Those that have to be whole and firm. */
        List<String> built() {
            return List.of(bricks, carved, accent, worn, cracked);
        }
    }

    /** Strict reader: an unknown field or a bad value refuses the file. A field left out keeps what the mod ships. */
    public static SmallRuinRule parse(Ruin ruin, JsonElement element) {
        Fields file = Fields.file(element, FIELDS);
        SmallRuinRule shipped = ruin.shipped();
        Blocks blocks = shipped.blocks;
        if (file.has("blocks")) {
            Fields named = Fields.of(file.json().get("blocks"), "blocks.", "blocks", BLOCKS);
            blocks = new Blocks(block(named, "bricks", blocks.bricks), block(named, "carved", blocks.carved), block(named, "accent", blocks.accent), block(named, "wall", blocks.wall),
                    block(named, "slab", blocks.slab), block(named, "worn", blocks.worn), block(named, "cracked", blocks.cracked), block(named, "sign", blocks.sign));
        }
        Boolean enabled = file.yesOrNo("enabled");
        String chest = file.text("chest");
        return new SmallRuinRule(enabled == null || enabled, blocks, chest == null ? shipped.chest : NamespacedId.parse(chest).toString());
    }

    private static String block(Fields named, String field, String shipped) {
        String block = named.text(field);
        if (block != null && block.indexOf('[') >= 0) {
            throw new IllegalArgumentException("blocks." + field + " must be the name of a block without its states, got " + block);
        }
        return block == null ? shipped : block;
    }

    /** The same as a file, so that a ruin that is half in the world keeps the rule that it began with. */
    JsonObject json() {
        JsonObject named = new JsonObject();
        named.addProperty("bricks", blocks.bricks);
        named.addProperty("carved", blocks.carved);
        named.addProperty("accent", blocks.accent);
        named.addProperty("wall", blocks.wall);
        named.addProperty("slab", blocks.slab);
        named.addProperty("worn", blocks.worn);
        named.addProperty("cracked", blocks.cracked);
        named.addProperty("sign", blocks.sign);
        JsonObject json = new JsonObject();
        json.addProperty("schema_version", 1);
        json.addProperty("enabled", enabled);
        json.add("blocks", named);
        json.addProperty("chest", chest);
        return json;
    }
}
