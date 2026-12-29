package com.mathmod.errand;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieces;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.Mark;
import com.mathmod.errand.ErrandReport.State;
import com.mathmod.item.Matters;
import com.mathmod.physics.PhysicalProfiles;
import com.mathmod.block.RemainderSettings;
import com.mathmod.solid.Solid;
import com.mathmod.tables.Prices;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.registries.datamaps.DataMapType;

import java.util.List;

/**
 * Matter is energy, under a closed piece in the air whose nodes are all precious: a block becomes the energy that it is, and energy
 * becomes a block. The first is for nothing. The second also takes Remainder, because energy alone has no form.
 */
public final class MatterEngine {
    /** Remainder for the rarity of a block. One without an entry cannot be made. */
    public static final DataMapType<Block, Integer> ORDER = DataMapType.builder(ResourceLocation.fromNamespaceAndPath(MathMod.MOD_ID, "remake_order"), Registries.BLOCK, Codec.intRange(1, 1024)).build();

    private MatterEngine() {
    }

    /** True over an Anchor whose piece holds matter together. A symbol on one of its nodes would say something else. */
    public static boolean holds(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel server) || !(level.getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor) || anchor.solid().isEmpty()) {
            return false;
        }
        Solid solid = anchor.solid().get().reading().solid();
        return solid != null && solid.closed() && anchor.solid().get().lost().isEmpty() && anchor.solid().get().marks().isEmpty() && SolidPieces.areAllPrecious(server, anchor);
    }

    /** All the energy that a block is. */
    public static int energy(Block block) {
        return (int) Math.min(Integer.MAX_VALUE, PhysicalProfiles.resolve(block.defaultBlockState()).physicalMass() * Prices.MATTER_ENERGY.count());
    }

    /**
     * Remainder for one block, or 0 for one that cannot be made: its rarity, all the magic that it could pay for, and all the energy
     * that it could give beyond its own. So whatever somebody does with it, it never gives back what it took.
     */
    public static int order(ServerLevel level, Block block) {
        Integer rare = block.builtInRegistryHolder().getData(ORDER);
        Item item = block.asItem();
        if (rare == null || !(item instanceof BlockItem)) {
            return 0;
        }
        double more = Math.max(0.0D, Becomes.energy(level, item) - energy(block)) / Math.min(Prices.ENGINE_REMAINDER.count(), Prices.SPARK_POINT.count());
        return (int) Math.min(Integer.MAX_VALUE, rare + Math.ceil(Becomes.points(level, item) + more));
    }

    /** Turns one block into energy. @return why not, or {@code null} */
    static ErrandReport undo(Level level, ItemStore store, Mark from, int dear, Purse purse) {
        List<IItemHandler> inventories = store.open(level);
        ItemStack goes = ItemStock.of(inventories).kinds().keySet().stream().filter(kind -> kind.getComponentsPatch().isEmpty()
                && kind.getItem() instanceof BlockItem item && Matters.block(from).test(item.getBlock().defaultBlockState())).findFirst().orElse(null);
        if (goes == null) {
            return ErrandReport.missing(from.matter());
        }
        int gives = energy(((BlockItem) goes.getItem()).getBlock()) / dear;
        if (gives <= 0) {
            return ErrandReport.of(State.NO_WEIGHT);
        }
        if (Carrier.take(inventories, goes, 1).isEmpty()) {
            return ErrandReport.missing(from.matter());
        }
        purse.embers((int) Math.min(Integer.MAX_VALUE, (long) purse.embers() + gives));
        return null;
    }

    /**
     * One beat of making a block. The energy comes together over some of them, and is kept if the work stops.
     *
     * @param most how much energy at most
     * @param goal how many blocks the network should have
     * @param dear how many times the energy it takes
     */
    static ErrandReport make(ServerLevel level, BlockPos pos, ItemStore store, Item made, int most, int goal, int dear, Purse purse) {
        if (!holds(level, pos)) {
            return ErrandReport.of(State.NO_PIECE);
        }
        Block block = made instanceof BlockItem item ? item.getBlock() : null;
        int order = block == null ? 0 : order(level, block);
        if (order == 0) {
            return ErrandReport.of(State.NOT_LISTED);
        }
        if (order > RemainderSettings.current().cisternCapacity()) {
            return ErrandReport.of(State.TOO_RARE);
        }
        List<IItemHandler> inventories = store.open(level);
        int has = Carrier.count(inventories, stack -> stack.is(made));
        if (has >= goal) {
            return new ErrandReport(State.ENOUGH, has);
        }
        ItemStack one = new ItemStack(made);
        if (inventories.stream().noneMatch(inventory -> ItemHandlerHelper.insertItemStacked(inventory, one, true).isEmpty())) {
            return ErrandReport.of(State.NO_ROOM);
        }
        long takes = (long) energy(block) * dear;
        if (takes <= 0L || takes > Integer.MAX_VALUE) {
            return ErrandReport.of(State.NO_WEIGHT);
        }
        if (purse.embers() < takes) {
            List<Vessel> batteries = store.vessels(level, Substance.SPARK);
            if (batteries.isEmpty()) {
                return ErrandReport.of(State.NO_BATTERY);
            }
            int now = (int) Math.min(Math.min(most, takes - purse.embers()), Pourer.count(batteries, any -> true));
            if (now <= 0 || !Refiner.burn(batteries, now, true) || !Refiner.burn(batteries, now, false)) {
                return ErrandReport.of(State.NO_POWER);
            }
            purse.embers(purse.embers() + now);
            if (purse.embers() < takes) {
                return new ErrandReport(State.GATHERING, (int) (purse.embers() * 100L / takes));
            }
        }
        if (!purse.burn(order)) {
            return new ErrandReport(State.NO_ORDER, order);
        }
        purse.embers((int) (purse.embers() - takes));
        Carrier.put(inventories, one);
        return new ErrandReport(State.MADE, 1);
    }

    /** What one block gives or takes, for somebody who looks at the drawing. */
    public static Component describe(ServerLevel level, BlockPos pos, Errand errand) {
        String key = "errand.mathmod.matter.";
        Mark named = errand.drops() ? errand.from().orElseThrow() : errand.what();
        ResourceLocation id = named.group() ? null : ResourceLocation.tryParse(named.matter());
        Block block = id == null ? null : BuiltInRegistries.BLOCK.getOptional(id).filter(one -> one.asItem() instanceof BlockItem).orElse(null);
        if (errand.drops()) {
            return block == null ? Component.translatable(key + "undo_group") : Component.translatable(key + "undo", block.getName(), energy(block));
        }
        if (!holds(level, pos)) {
            return Component.translatable(key + "no_piece");
        }
        int order = block == null ? 0 : order(level, block);
        if (order == 0) {
            return Component.translatable(key + "not_listed");
        }
        int pays = (int) Math.ceil(Becomes.points(level, block.asItem()));
        return Component.empty().append(Component.translatable(key + "make", block.getName(), energy(block), order)).append(pays == 0 ? "" : " ")
                .append(pays == 0 ? Component.empty() : Component.translatable(key + "pays", pays));
    }
}
