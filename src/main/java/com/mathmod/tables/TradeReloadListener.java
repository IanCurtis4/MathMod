package com.mathmod.tables;

import com.google.gson.JsonParser;
import com.mathmod.MathMod;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.io.Reader;
import java.util.List;
import java.util.Optional;

/** Loads {@code data/mathmod/mathmod/mathemagician_trades.json}. A refused file is logged, and the last valid list stays. */
public final class TradeReloadListener extends SimplePreparableReloadListener<Optional<TradeList>> {
    private static final ResourceLocation FILE = MathMod.id("mathmod/" + TradeList.FILE + ".json");

    public static void register(AddReloadListenerEvent event) {
        event.addListener(new TradeReloadListener());
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        TradeList.reset();
    }

    @Override
    protected Optional<TradeList> prepare(ResourceManager resources, ProfilerFiller profiler) {
        Optional<Resource> top = resources.getResource(FILE);
        try (Reader reader = top.orElseThrow(() -> new IllegalArgumentException("there is no such file")).openAsReader()) {
            return Optional.of(checked(TradeList.parse(JsonParser.parseReader(reader))));
        } catch (Exception exception) {
            MathMod.LOGGER.error("Rejected {} from {}: {}. The last valid trades stay", FILE, top.map(Resource::sourcePackId).orElse("nowhere"), exception.getMessage());
            return Optional.empty();
        }
    }

    /** The game reads this list after all data is loaded, so nothing else has to be told. */
    @Override
    protected void apply(Optional<TradeList> loaded, ResourceManager resources, ProfilerFiller profiler) {
        loaded.ifPresent(TradeList::publish);
        MathMod.LOGGER.info("Common trades of the Mathemagician in force: {}", TradeList.now().exchanges().size());
    }

    static TradeList checked(TradeList trades) {
        for (int i = 0; i < trades.exchanges().size(); i++) {
            TradeList.Exchange exchange = trades.exchanges().get(i);
            checked(exchange.asks(), "trades[" + i + "].asks");
            List<TradeList.Goods> gives = exchange.gives();
            for (int j = 0; j < gives.size(); j++) {
                checked(gives.get(j), "trades[" + i + "].gives[" + j + "]");
            }
        }
        return trades;
    }

    private static void checked(TradeList.Goods goods, String at) {
        ResourceLocation id = ResourceLocation.tryParse(goods.item());
        Item item = id == null ? Items.AIR : BuiltInRegistries.ITEM.getOptional(id).orElse(Items.AIR);
        if (item == Items.AIR) {
            throw new IllegalArgumentException(at + ".item: there is no item " + goods.item());
        }
        int stack = item.components().getOrDefault(DataComponents.MAX_STACK_SIZE, 1);
        if (goods.count() > stack) {
            throw new IllegalArgumentException(at + ".count must be between 1 and " + stack + " for " + goods.item() + ", got " + goods.count());
        }
    }

    public static Item item(TradeList.Goods goods) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(goods.item()));
    }
}
