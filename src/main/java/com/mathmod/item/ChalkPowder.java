package com.mathmod.item;

import com.mathmod.MathMod;
import com.mathmod.alloy.AlloyContent;
import com.mathmod.alloy.Sheet;
import com.mathmod.alloy.Sheets;
import com.mathmod.path.PathLine;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

import java.util.List;
import java.util.Optional;

/**
 * What a mineral chalk has in it. Its magic says how far it carries a force, and its strength how much line it draws. It keeps the
 * figures that it was made with, as an alloy does.
 *
 * @param item the material by its name, so that the chalk outlives its mod
 */
@EventBusSubscriber(modid = MathMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public record ChalkPowder(ResourceLocation item, double magic, double strength, int color) {
    /** The dots that a tooltip gives as an example, the most that a symbol has. */
    private static final double DOTS = 8.0D;
    private static final String STORAGE = "storage_blocks/";
    private static final List<String> MATERIALS = List.of("ingots/", "gems/");

    public static final Codec<ChalkPowder> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("item").forGetter(ChalkPowder::item),
            Codec.doubleRange(0.0D, Sheet.MOST).fieldOf("magic").forGetter(ChalkPowder::magic),
            Codec.doubleRange(0.0D, Sheet.MOST).fieldOf("strength").forGetter(ChalkPowder::strength),
            Codec.INT.fieldOf("color").forGetter(ChalkPowder::color)).apply(instance, ChalkPowder::new));

    /** Of what material a block is, where no tag of blocks says so. */
    public static final DataMapType<Item, ResourceLocation> MAP = DataMapType.builder(MathMod.id("chalk_powder"), Registries.ITEM, ResourceLocation.CODEC).synced(ResourceLocation.CODEC, true).build();

    @SubscribeEvent
    static void register(RegisterDataMapTypesEvent event) {
        event.register(MAP);
    }

    /** Blocks over which half of the force is lost. */
    public double half() {
        return Math.clamp(magic * Ranges.POWDER_HALF.now(), 1.0D, Ranges.POWDER_MOST.now());
    }

    /** Blocks that the strongest push goes. */
    public int reach() {
        return (int) Math.min(Ranges.PATH_STRETCH.count(), Math.floor(half() * Math.log(DOTS / PathLine.LEAST_DOTS) / Math.log(2.0D) + 1.0E-6D));
    }

    /** Blocks of line in a whole one. */
    public int blocks() {
        return Math.max(1, (int) Math.round(strength * Prices.POWDER_BLOCKS.now()));
    }

    public static Optional<ChalkPowder> in(ItemStack chalk) {
        return Optional.ofNullable(chalk.get(ModDataComponents.CHALK_POWDER.get()));
    }

    /** What the powder of this block would be: of an alloy, or of an ingot or gem of any mod that has a sheet. */
    public static Optional<ChalkPowder> of(ItemStack block) {
        if (block.is(ModItems.ALLOY_BLOCK.get())) {
            AlloyContent content = block.get(ModDataComponents.ALLOY.get());
            return content == null || block.has(ModDataComponents.ALLOY_WORN.get()) ? Optional.empty() : Optional.of(of(ModItems.ALLOY_INGOT.get(), content.sheet()));
        }
        return material(block).flatMap(item -> Sheets.of(item).map(sheet -> of(item, sheet)));
    }

    private static ChalkPowder of(Item item, Sheet sheet) {
        return new ChalkPowder(BuiltInRegistries.ITEM.getKey(item), sheet.magic(), sheet.strength(), sheet.color());
    }

    private static Optional<Item> material(ItemStack block) {
        ResourceLocation said = block.getItemHolder().getData(MAP);
        if (said != null) {
            return BuiltInRegistries.ITEM.getOptional(said);
        }
        return block.getTags().map(TagKey::location).filter(tag -> tag.getNamespace().equals("c") && tag.getPath().startsWith(STORAGE))
                .map(tag -> tag.getPath().substring(STORAGE.length())).sorted()
                .flatMap(name -> MATERIALS.stream().map(group -> TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", group + name))))
                .flatMap(tag -> BuiltInRegistries.ITEM.getTag(tag).stream()).flatMap(items -> items.stream().limit(1L)).map(holder -> holder.value()).findFirst();
    }
}
