package com.mathmod.item;

import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.network.DrawSignPayload;
import com.mathmod.tables.Property;
import com.mathmod.tables.PropertyTable;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidUtil;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/** The items and blocks, and the groups of them, that a symbol can name. A group is a tag. Liquids are named too, one by one. */
public final class Matters {
    /** Groups offered for one item. */
    public static final int MOST_GROUPS = 4;
    /** The namespace of the groups that mods share. */
    private static final String SHARED = "c";
    /** Groups of blocks that are about a tool or a rule of the game, and not about what the block is. */
    private static final List<String> RULES = List.of("mineable", "needs_", "incorrect_for", "relocation_not_supported", "features_cannot_replace",
            "piglin", "guarded_by", "enderman", "dragon_", "wither_", "lava_pool", "geode", "sculk", "mob_", "occludes", "inside_step", "combination_step");

    private static final Comparator<ResourceLocation> WIDEST = Comparator.<ResourceLocation>comparingInt(tag -> tag.getNamespace().equals(SHARED) ? 0 : 1)
            .thenComparingInt(tag -> tag.getPath().split("/").length)
            .thenComparing(ResourceLocation::toString);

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
                .sorted(WIDEST)
                .limit(MOST_GROUPS).forEach(tag -> names.add("#" + tag));
        return names;
    }

    /** The liquid in a bucket or another container, as the symbol of liquid names it. */
    public static Optional<String> liquid(ItemStack stack) {
        return FluidUtil.getFluidContained(stack.copyWithCount(1)).filter(fluid -> !fluid.isEmpty())
                .map(fluid -> BuiltInRegistries.FLUID.getKey(fluid.getFluid()).toString());
    }

    /** The block that an item places, first, and then its groups. Empty for an item that is no block. */
    @SuppressWarnings("deprecation")
    public static List<String> blocks(ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem item)) {
            return List.of();
        }
        List<String> names = new ArrayList<>(List.of(BuiltInRegistries.BLOCK.getKey(item.getBlock()).toString()));
        item.getBlock().builtInRegistryHolder().tags().map(TagKey::location)
                .filter(tag -> RULES.stream().noneMatch(tag.getPath()::startsWith) && blocks(tag).size() > 1)
                .sorted(WIDEST).limit(MOST_GROUPS).forEach(tag -> names.add("#" + tag));
        return names;
    }

    /** The blocks that a symbol names. An id or a group that no pack knows any more matches nothing. */
    public static Predicate<BlockState> block(Mark mark) {
        ResourceLocation id = id(mark.matter());
        if (id == null) {
            return state -> false;
        }
        if (mark.group()) {
            TagKey<Block> group = TagKey.create(Registries.BLOCK, id);
            return state -> state.is(group);
        }
        return BuiltInRegistries.BLOCK.getOptional(id).<Predicate<BlockState>>map(block -> state -> state.is(block)).orElse(state -> false);
    }

    private static ResourceLocation id(String matter) {
        return ResourceLocation.tryParse(matter.startsWith("#") ? matter.substring(1) : matter);
    }

    private static List<Block> blocks(ResourceLocation tag) {
        return BuiltInRegistries.BLOCK.getTag(TagKey.create(Registries.BLOCK, tag))
                .map(HolderSet::stream).map(holders -> holders.map(Holder::value).toList()).orElse(List.of());
    }

    /** Leaves out groups that are not about what a thing is. */
    private static boolean means(ResourceLocation tag) {
        return !tag.getPath().startsWith("ore_rates") && !tag.getPath().startsWith("ores_in_ground") && !tag.getPath().startsWith("hidden")
                && members(tag).size() > 1;
    }

    /** True for what this game has, or for a symbol that names nothing. */
    public static boolean known(Sign sign, String matter) {
        if (sign == Sign.TOWARD || sign == Sign.CIPHER) {
            // Only the window writes these, because it knows what the place and the player know.
            return false;
        }
        if (sign == Sign.PROPERTY) {
            return PropertyTable.find(matter).filter(property -> !property.ofBlocks()).isPresent();
        }
        if (sign != Sign.LIQUID) {
            return !sign.names() || known(matter, sign == Sign.BLOCK);
        }
        ResourceLocation id = ResourceLocation.tryParse(matter);
        return matter.isEmpty() || matter.length() <= DrawSignPayload.MAX_MATTER && id != null && BuiltInRegistries.FLUID.containsKey(id);
    }

    private static boolean known(String matter, boolean block) {
        if (matter.length() > DrawSignPayload.MAX_MATTER) {
            return false;
        }
        ResourceLocation id = id(matter);
        return id != null && (matter.startsWith("#") ? !(block ? blocks(id) : members(id)).isEmpty()
                : block ? BuiltInRegistries.BLOCK.containsKey(id) : BuiltInRegistries.ITEM.containsKey(id));
    }

    /** The liquid that a symbol names. Empty for one that is any liquid. */
    public static Optional<Fluid> fluid(Mark mark) {
        return mark.sign() != Sign.LIQUID || mark.matter().isEmpty() ? Optional.empty()
                : Optional.ofNullable(ResourceLocation.tryParse(mark.matter())).flatMap(BuiltInRegistries.FLUID::getOptional);
    }

    /** The items that a symbol names, to show them. Empty for any other symbol. */
    public static List<Item> shown(Mark mark) {
        if (mark.sign() == Sign.PROPERTY) {
            return PropertyTable.find(mark.matter()).map(Property::icon).map(ResourceLocation::tryParse).flatMap(BuiltInRegistries.ITEM::getOptional).stream().toList();
        }
        ResourceLocation id = id(mark.matter());
        if (mark.sign() == Sign.BLOCK && id != null) {
            // Some blocks, as the wall kind of a torch, have the item of another one.
            return (mark.group() ? blocks(id).stream() : BuiltInRegistries.BLOCK.getOptional(id).stream())
                    .map(Block::asItem).filter(item -> item != Items.AIR).distinct().toList();
        }
        if (mark.sign() != Sign.MATTER) {
            return List.of();
        }
        return id == null ? List.of() : mark.group() ? members(id) : BuiltInRegistries.ITEM.getOptional(id).map(List::of).orElse(List.of());
    }

    private static List<Item> members(ResourceLocation tag) {
        return BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, tag))
                .map(HolderSet::stream).map(holders -> holders.map(Holder::value).toList()).orElse(List.of());
    }
}
