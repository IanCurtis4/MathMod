package com.mathmod.client.screen;

import com.mathmod.errand.ItemStock;
import com.mathmod.errand.ItemStore;
import com.mathmod.errand.NetworkWords;
import net.minecraft.world.item.ItemStack;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** What a client knows about the store of a network, in the order of the names, so that nothing moves under the mouse when numbers change. */
final class StockList {
    private final ItemStock known = ItemStock.empty();

    void apply(List<ItemStock.Kind> changes) {
        changes.forEach(change -> {
            if (change.count() == 0) {
                known.kinds().removeInt(change.item());
            } else {
                known.kinds().put(change.item(), change.count());
            }
        });
    }

    /** @param query words of the name, of the id or of the mod */
    List<ItemStock.Kind> found(String query) {
        return known.kinds().object2IntEntrySet().stream()
                .map(entry -> new ItemStock.Kind(entry.getKey(), entry.getIntValue()))
                .filter(kind -> PaletteSearch.matches(query, name(kind.item()), kind.item().getItemHolder().getRegisteredName()))
                .sorted(Comparator.comparing((ItemStock.Kind kind) -> PaletteSearch.normalize(name(kind.item())))
                        .thenComparing(kind -> kind.item().getItemHolder().getRegisteredName())
                        .thenComparing(kind -> ItemStack.hashItemAndComponents(kind.item())))
                .toList();
    }

    /** The liquids, the energy and the Remainder that the search asks for, in the order of the server. */
    static List<ItemStore.Tanked> found(List<ItemStore.Tanked> tanked, String query) {
        return tanked.stream().filter(tank -> PaletteSearch.matches(query, NetworkWords.matter(tank.what()).getString(), tank.what().matter())).toList();
    }

    private static String name(ItemStack stack) {
        return stack.getHoverName().getString();
    }

    /** At most four letters. It never says more than there is. */
    static String shortCount(long count) {
        if (count < 1_000) {
            return Long.toString(count);
        }
        long unit = count < 1_000_000 ? 1_000 : count < 1_000_000_000 ? 1_000_000 : 1_000_000_000;
        String letter = unit == 1_000 ? "k" : unit == 1_000_000 ? "M" : "G";
        long tenths = count * 10L / unit;
        return tenths < 100 && tenths % 10 != 0
                ? String.format(Locale.ROOT, "%d.%d%s", tenths / 10, tenths % 10, letter)
                : tenths / 10 + letter;
    }
}
