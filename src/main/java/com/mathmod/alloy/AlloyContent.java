package com.mathmod.alloy;

import com.mathmod.drawing.AlloyDisc;
import com.mathmod.item.Matters;
import com.mathmod.tables.Ranges;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * What an alloy is made of, and what it is like. It keeps the figures that the Anchor foresaw, also when a pack changes the sheets
 * later. Two that are melted alike are equal, wherever their disc starts.
 *
 * @param shares  the largest first. Their eighths are one whole
 * @param crystal false for glass
 */
public record AlloyContent(List<Share> shares, boolean crystal, Sheet sheet) {
    private static final double STEPS = 100.0D;

    /** @param item by its name, so that an alloy outlives the mod of one of its materials */
    public record Share(ResourceLocation item, int eighths) {
        static final Codec<Share> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("item").forGetter(Share::item),
                Codec.intRange(1, Mixture.EIGHTHS).fieldOf("eighths").forGetter(Share::eighths)).apply(instance, Share::new));

        public Component name() {
            return BuiltInRegistries.ITEM.getOptional(item).map(Item::getDescription).orElseGet(() -> Component.literal(item.toString()));
        }
    }

    public static final Codec<AlloyContent> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Share.CODEC.listOf(1, Mixture.EIGHTHS).fieldOf("shares").forGetter(AlloyContent::shares),
            Codec.BOOL.fieldOf("crystal").forGetter(AlloyContent::crystal),
            Sheets.CODEC.fieldOf("sheet").forGetter(AlloyContent::sheet)).apply(instance, AlloyContent::new));

    public AlloyContent {
        shares = List.copyOf(shares);
    }

    /**
     * @param mixture what {@link Sheets#mix} found in the same disc
     * @param ordered false when nothing pays for the order of a crystal
     */
    public static AlloyContent of(AlloyDisc disc, Mixture mixture, boolean ordered) {
        Map<String, ResourceLocation> items = new LinkedHashMap<>();
        IntStream.range(0, disc.parts().size()).forEach(i -> items.putIfAbsent(mixture.parts().get(i).kind(),
                BuiltInRegistries.ITEM.getKey(Matters.shown(disc.parts().get(i).mark()).getFirst())));
        List<Share> shares = new ArrayList<>();
        mixture.kinds().forEach((kind, eighths) -> shares.add(new Share(items.get(kind), eighths)));
        shares.sort(Comparator.comparingInt(Share::eighths).reversed().thenComparing(share -> share.item().toString()));
        boolean crystal = ordered && mixture.crystal();
        return new AlloyContent(shares, crystal, rounded(mixture.sheet(Ranges.ALLOY_BOND.now(), crystal ? Ranges.ALLOY_CRYSTAL.now() : 1.0D)));
    }

    /** The order in which numbers are added up would make two equal alloys differ in their last digit. */
    private static Sheet rounded(Sheet sheet) {
        return new Sheet(round(sheet.density()), round(sheet.strength()), round(sheet.brittleness()), round(sheet.elasticity()), round(sheet.heat()), round(sheet.magic()),
                sheet.aspect(), sheet.color());
    }

    private static double round(double value) {
        return Math.round(value * STEPS) / STEPS;
    }
}
