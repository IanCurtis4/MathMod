package com.mathmod.item;

import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.network.DrawSignPayload;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** The items, and the groups of items, that the symbol of matter can name. A group is a tag. */
public final class Matters {
    /** Groups offered for one item. */
    public static final int MOST_GROUPS = 4;
    /** The namespace of the groups that mods share. */
    private static final String SHARED = "c";

    private Matters() {
    }

    /** The item itself first, and then its groups, the widest shared ones first. */
    public static List<String> of(ItemStack stack) {
        if (stack.isEmpty()) {
            return List.of();
        }
        List<String> names = new ArrayList<>();
        names.add(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        stack.getTags().map(TagKey::location)
                .filter(Matters::means)
                .sorted(Comparator.<ResourceLocation>comparingInt(tag -> tag.getNamespace().equals(SHARED) ? 0 : 1)
                        .thenComparingInt(tag -> tag.getPath().split("/").length)
                        .thenComparing(ResourceLocation::toString))
                .limit(MOST_GROUPS).forEach(tag -> names.add("#" + tag));
        return names;
    }

    /** Leaves out groups that are not about what a thing is. */
    private static boolean means(ResourceLocation tag) {
        return !tag.getPath().startsWith("ore_rates") && !tag.getPath().startsWith("ores_in_ground") && !tag.getPath().startsWith("hidden")
                && members(tag).size() > 1;
    }

    /** True for an item or a group that this game has. */
    public static boolean known(String matter) {
        if (matter.length() > DrawSignPayload.MAX_MATTER) {
            return false;
        }
        ResourceLocation id = ResourceLocation.tryParse(matter.startsWith("#") ? matter.substring(1) : matter);
        return id != null && (matter.startsWith("#") ? !members(id).isEmpty() : BuiltInRegistries.ITEM.containsKey(id));
    }

    /** The items that a symbol names, to show them. Empty for any other symbol. */
    public static List<Item> shown(Mark mark) {
        if (mark.sign() != Sign.MATTER) {
            return List.of();
        }
        ResourceLocation id = ResourceLocation.tryParse(mark.group() ? mark.matter().substring(1) : mark.matter());
        return id == null ? List.of() : mark.group() ? members(id) : BuiltInRegistries.ITEM.getOptional(id).map(List::of).orElse(List.of());
    }

    private static List<Item> members(ResourceLocation tag) {
        return BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, tag))
                .map(HolderSet::stream).map(holders -> holders.map(Holder::value).toList()).orElse(List.of());
    }
}
