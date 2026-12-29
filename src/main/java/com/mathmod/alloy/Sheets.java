package com.mathmod.alloy;

import com.mathmod.MathMod;
import com.mathmod.drawing.AlloyDisc;
import com.mathmod.drawing.Mark;
import com.mathmod.item.Matters;
import com.mathmod.runes.RuneAspect;
import com.mathmod.tables.Ranges;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Which items have a {@link Sheet}: those that a pack declares, and every ingot and gem of any mod whose block is known. The block
 * then says how hard the material is. Both sides know it, so an item can show its own.
 */
@EventBusSubscriber(modid = MathMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class Sheets {
    private static final Codec<Double> LARGE = Codec.doubleRange(0.0D, Sheet.MOST);
    private static final Codec<Double> PART = Codec.doubleRange(0.0D, 1.0D);
    static final Codec<RuneAspect> ASPECT = Codec.STRING.comapFlatMap(id -> {
        RuneAspect found = List.of(RuneAspect.values()).stream().filter(aspect -> aspect.id().equals(id)).findFirst().orElse(null);
        return found == null ? DataResult.error(() -> "Unknown aspect: " + id) : DataResult.success(found);
    }, RuneAspect::id);
    private static final Codec<Integer> COLOR = Codec.STRING.comapFlatMap(text -> text.matches("#[0-9a-fA-F]{6}") ? DataResult.success(Integer.parseInt(text.substring(1), 16))
            : DataResult.error(() -> "A color is written like #d8d8d8, not " + text), color -> String.format("#%06x", color));
    static final Codec<Sheet> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            LARGE.fieldOf("density").forGetter(Sheet::density), LARGE.fieldOf("strength").forGetter(Sheet::strength),
            PART.fieldOf("brittleness").forGetter(Sheet::brittleness), PART.fieldOf("elasticity").forGetter(Sheet::elasticity),
            LARGE.fieldOf("heat").forGetter(Sheet::heat), LARGE.fieldOf("magic").forGetter(Sheet::magic),
            ASPECT.optionalFieldOf("aspect").forGetter(Sheet::aspect), COLOR.fieldOf("color").forGetter(Sheet::color)).apply(instance, Sheet::new));
    public static final DataMapType<Item, Sheet> MAP = DataMapType.builder(MathMod.id("material_sheet"), Registries.ITEM, CODEC).synced(CODEC, true).build();
    /** What each group of materials is called, and how heavy the usual one of it is. */
    private static final List<Group> GROUPS = List.of(new Group("ingots/", 7.0D, 0.25D), new Group("gems/", 3.0D, 0.55D));
    /** Iron takes 5 to dig and has a strength of 8, and obsidian takes 50 and has 16. */
    private static final double STRENGTH = 4.2D;

    private record Group(String path, double density, double brittleness) {
    }

    private Sheets() {
    }

    @SubscribeEvent
    static void register(RegisterDataMapTypesEvent event) {
        event.register(MAP);
    }

    @SuppressWarnings("deprecation")
    public static Optional<Sheet> of(Item item) {
        Holder<Item> holder = item.builtInRegistryHolder();
        Sheet said = holder.getData(MAP);
        return said != null ? Optional.of(said) : GROUPS.stream().flatMap(group -> name(holder, group).flatMap(name -> guess(name, group)).stream()).findFirst();
    }

    /** Equal for the same material of two mods. */
    @SuppressWarnings("deprecation")
    private static String kind(Item item) {
        Holder<Item> holder = item.builtInRegistryHolder();
        return GROUPS.stream().flatMap(group -> name(holder, group).map(name -> group.path() + name).stream()).findFirst()
                .orElseGet(() -> BuiltInRegistries.ITEM.getKey(item).toString());
    }

    private static Optional<String> name(Holder<Item> item, Group group) {
        return item.tags().map(TagKey::location).filter(tag -> tag.getNamespace().equals("c") && tag.getPath().startsWith(group.path()))
                .map(tag -> tag.getPath().substring(group.path().length())).sorted().findFirst();
    }

    private static Optional<Sheet> guess(String name, Group group) {
        return BuiltInRegistries.BLOCK.getTag(TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("c", "storage_blocks/" + name)))
                .flatMap(blocks -> blocks.stream().findFirst()).map(Holder::value).map(block -> guess(block, group));
    }

    private static Sheet guess(Block block, Group group) {
        double hard = Math.max(0.0D, block.defaultBlockState().getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
        double strength = Math.min(Sheet.MOST, STRENGTH * Math.log1p(hard));
        return new Sheet(group.density(), strength, group.brittleness(), 0.05D, Math.min(Sheet.MOST, strength * 0.75D), 1.5D, Optional.empty(), block.defaultMapColor().col);
    }

    /** @param wrong the material that cannot melt, or {@code null}. Then either there is a mixture or everything is one kind */
    public record Found(Optional<Mixture> mixture, Mark wrong) {
    }

    public static Found mix(AlloyDisc disc) {
        List<Mixture.Part> parts = new ArrayList<>();
        for (AlloyDisc.Part part : disc.parts()) {
            List<Item> items = Matters.shown(part.mark());
            Sheet sheet = items.isEmpty() ? null : of(items.getFirst()).orElse(null);
            // Nobody knows beforehand what comes out of a group of different things.
            if (sheet == null || items.stream().map(Sheets::kind).distinct().count() > 1L) {
                return new Found(Optional.empty(), part.mark());
            }
            parts.add(new Mixture.Part(kind(items.getFirst()), part.eighths(), sheet));
        }
        Mixture mixture = new Mixture(parts);
        return new Found(mixture.kinds().size() < 2 ? Optional.empty() : Optional.of(mixture), null);
    }

    /** Exactly what an ingot of it will keep, so that all figures agree. */
    public static Sheet sheet(Mixture mixture) {
        return AlloyContent.rounded(mixture.sheet(Ranges.ALLOY_BOND.now(), Ranges.ALLOY_CRYSTAL.now()));
    }
}
