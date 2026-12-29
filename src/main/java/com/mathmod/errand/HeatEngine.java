package com.mathmod.errand;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.Fall;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.errand.ErrandReport.State;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Makes energy out of the difference between something hot and something cold, as much of it as Carnot allows: 1 - cold / hot.
 * The hot side is the fuel, and the cold side is the coldest block that touches the drawing. What burns at once and does not fit
 * in one second is kept as embers, so that a large fuel is not lost.
 */
@EventBusSubscriber(modid = MathMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class HeatEngine {
    /** How hot an item burns. */
    public static final DataMapType<Item, Integer> HEAT = degrees("fuel_heat", Registries.ITEM);
    /** How cold a block is, liquids too. */
    public static final DataMapType<Block, Integer> COLD = degrees("engine_cold", Registries.BLOCK);
    /** How hot a block is, on the same scale. */
    public static final DataMapType<Block, Integer> WARM = degrees("block_heat", Registries.BLOCK);

    private HeatEngine() {
    }

    static <T> DataMapType<T, Integer> degrees(String id, ResourceKey<Registry<T>> registry) {
        Codec<Integer> codec = Codec.intRange(0, 64);
        return DataMapType.builder(ResourceLocation.fromNamespaceAndPath(MathMod.MOD_ID, id), registry, codec).synced(codec, false).build();
    }

    @SubscribeEvent
    static void register(RegisterDataMapTypesEvent event) {
        event.register(HEAT);
        event.register(COLD);
        event.register(WARM);
        event.register(Orders.BLOCKS);
        event.register(HeightEngine.WEAR);
        event.register(MatterEngine.ORDER);
    }

    /** The coldest of what touches this place, of the air, and of the lower end of the line of heat on this drawing. */
    public static int cold(Level level, BlockPos pos) {
        int cold = Warmth.air(level, pos);
        for (Direction side : Direction.values()) {
            BlockPos beside = pos.relative(side);
            Integer said = level.isLoaded(beside) ? level.getBlockState(beside).getBlockHolder().getData(COLD) : null;
            cold = said == null ? cold : Math.min(cold, said);
        }
        // A line brings the cold from somewhere else.
        return level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor
                ? Math.min(cold, anchor.fallLine().filter(line -> line.sign() == Sign.HEAT).map(line -> Falls.of(server, pos, line).low().degree()).orElse(cold)) : cold;
    }

    /** How hot the fuel of a drawing burns, as far as it names one. */
    public static int heat(Errand errand) {
        Item named = errand.from().map(from -> ResourceLocation.tryParse(from.matter())).flatMap(net.minecraft.core.registries.BuiltInRegistries.ITEM::getOptional).orElse(null);
        return named == null ? Ranges.ENGINE_HEAT.count() : heat(new ItemStack(named));
    }

    static int heat(ItemStack fuel) {
        Integer said = fuel.getItemHolder().getData(HEAT);
        return said == null ? Ranges.ENGINE_HEAT.count() : said;
    }

    /** The part of the heat that becomes energy. The rest is entropy, and warms the cold side. */
    static int given(long energy, int hot, int cold) {
        return hot <= cold ? 0 : (int) Math.min(Integer.MAX_VALUE, new Fall(hot, cold).share(energy));
    }

    /**
     * One beat.
     *
     * @param most how much energy at most
     * @param goal how much the batteries of the network should have
     * @param dear how many times the fuel it takes
     */
    static ErrandReport run(Level level, BlockPos pos, ItemStore store, Errand errand, int most, long goal, int dear, Purse purse, Consumer<ItemStack> lost) {
        List<Vessel> batteries = store.vessels(level, Substance.SPARK);
        if (batteries.isEmpty()) {
            return ErrandReport.of(State.NO_BATTERY);
        }
        long has = Pourer.count(batteries, any -> true);
        if (has >= goal) {
            return new ErrandReport(State.ENOUGH, (int) Math.min(Integer.MAX_VALUE, has));
        }
        int wanted = (int) Math.min(most, goal - has);
        int room = pour(batteries, wanted, true);
        if (room <= 0) {
            return ErrandReport.of(State.NO_ROOM);
        }
        ErrandReport trouble = null;
        boolean undone = errand.drops() && MatterEngine.holds(level, pos);
        while (purse.embers() < room && trouble == null) {
            int before = purse.embers();
            trouble = undone ? MatterEngine.undo(level, store, errand.from().orElseThrow(), dear, purse) : errand.drops() ? HeightEngine.drop(level, pos, store, errand.from().orElseThrow(), dear, purse, lost)
                    : errand.from().orElseThrow().sign() == Sign.REMAINDER ? spend(purse, dear) : burn(level, pos, store, errand.from().orElseThrow(), dear, purse, lost);
            if (trouble == null && purse.embers() <= before) {
                break;
            }
        }
        int given = pour(batteries, Math.min(room, purse.embers()), false);
        purse.embers(purse.embers() - given);
        return given > 0 ? new ErrandReport(State.POWERED, given) : trouble == null ? ErrandReport.of(State.NO_ROOM) : trouble;
    }

    private static ErrandReport spend(Purse purse, int dear) {
        if (!purse.burn(1)) {
            return ErrandReport.of(State.UNPAID);
        }
        purse.embers(purse.embers() + Prices.ENGINE_REMAINDER.count() / dear);
        return null;
    }

    /** Burns one item. @return why not, or {@code null} */
    private static ErrandReport burn(Level level, BlockPos pos, ItemStore store, Mark from, int dear, Purse purse, Consumer<ItemStack> lost) {
        List<IItemHandler> inventories = store.open(level);
        ItemStock stock = ItemStock.of(inventories);
        Predicate<ItemStack> what = ErrandPost.matter(from);
        // What has a name or a use left is not fuel, as in a recipe.
        List<ItemStack> named = stock.kinds().keySet().stream().filter(what).filter(kind -> kind.getComponentsPatch().isEmpty()).toList();
        if (named.isEmpty()) {
            return ErrandReport.missing(from.matter());
        }
        ItemStack fuel = named.stream().filter(kind -> kind.getBurnTime(RecipeType.SMELTING) > 0).max(Comparator.comparingInt(stock.kinds()::getInt)).orElse(null);
        if (fuel == null) {
            return ErrandReport.of(State.NOT_FUEL);
        }
        int gives = given((long) fuel.getBurnTime(RecipeType.SMELTING) * Prices.ENGINE_PER_TICK.count() / dear, heat(fuel), cold(level, pos));
        if (gives <= 0) {
            return ErrandReport.of(State.NO_COLD);
        }
        if (Carrier.take(inventories, fuel, 1).isEmpty()) {
            return ErrandReport.missing(from.matter());
        }
        ItemStack left = Carrier.put(inventories, fuel.getCraftingRemainingItem());
        if (!left.isEmpty()) {
            lost.accept(left);
        }
        purse.embers((int) Math.min(Integer.MAX_VALUE, (long) purse.embers() + gives));
        return null;
    }

    private static int pour(List<Vessel> batteries, int amount, boolean simulate) {
        int left = amount;
        for (Vessel battery : batteries) {
            left -= left > 0 ? battery.pour(FluidStack.EMPTY, left, simulate) : 0;
        }
        return amount - left;
    }
}
