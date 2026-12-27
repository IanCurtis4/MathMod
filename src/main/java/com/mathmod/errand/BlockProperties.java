package com.mathmod.errand;

import com.mathmod.drawing.Judgement;
import com.mathmod.tables.Property;
import com.mathmod.tables.PropertyTable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/** What a block shows, read and written as a file of {@link Property} says. The values that it can have are spread from 0 to 8, in their order. */
final class BlockProperties {
    private BlockProperties() {
    }

    /** Nothing for a block that no file tells about. */
    static OptionalInt read(BlockState state) {
        return shown(state, false).map(shown -> OptionalInt.of(read(state, shown))).orElse(OptionalInt.empty());
    }

    static boolean writes(BlockState state) {
        return shown(state, true).isPresent();
    }

    static Optional<BlockState> written(BlockState state, int value) {
        return shown(state, true).map(shown -> written(state, shown, value));
    }

    private static <T extends Comparable<T>> int read(BlockState state, net.minecraft.world.level.block.state.properties.Property<T> shown) {
        List<T> values = values(shown);
        int at = values.indexOf(state.getValue(shown));
        // Only the first one reads as 0.
        return at == 0 ? 0 : Math.max(1, Math.round(at * (float) Judgement.YES / (values.size() - 1)));
    }

    private static <T extends Comparable<T>> BlockState written(BlockState state, net.minecraft.world.level.block.state.properties.Property<T> shown, int value) {
        List<T> values = values(shown);
        // Any value but 0 turns a switch on, as for a door.
        int at = value <= 0 ? 0 : Math.max(1, Math.round(value * (values.size() - 1) / (float) Judgement.YES));
        return state.setValue(shown, values.get(Math.min(at, values.size() - 1)));
    }

    /** From the lowest up, and from false to true. */
    private static <T extends Comparable<T>> List<T> values(net.minecraft.world.level.block.state.properties.Property<T> shown) {
        List<T> values = new ArrayList<>(shown.getPossibleValues());
        if (shown.getValueClass() == Boolean.class || Number.class.isAssignableFrom(shown.getValueClass())) {
            values.sort(Comparator.naturalOrder());
        }
        return values;
    }

    /** The first file by name wins, where two tell about the same block. */
    private static Optional<net.minecraft.world.level.block.state.properties.Property<?>> shown(BlockState state, boolean writes) {
        for (Property property : PropertyTable.all()) {
            if (property.ofBlocks() && (property.writes() || !writes) && is(state, property.of())) {
                net.minecraft.world.level.block.state.properties.Property<?> shown = state.getBlock().getStateDefinition().getProperty(property.state());
                if (shown != null && shown.getPossibleValues().size() > 1) {
                    return Optional.of(shown);
                }
            }
        }
        return Optional.empty();
    }

    private static boolean is(BlockState state, String blocks) {
        ResourceLocation id = ResourceLocation.parse(blocks.startsWith("#") ? blocks.substring(1) : blocks);
        return blocks.startsWith("#") ? state.is(TagKey.create(Registries.BLOCK, id)) : BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(id);
    }
}
