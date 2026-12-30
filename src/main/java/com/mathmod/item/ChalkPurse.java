package com.mathmod.item;

import com.mathmod.registry.ModDataComponents;
import com.mathmod.tables.Prices;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/**
 * All the chalk that a player carries: what lies in the inventory, and then what is in a case. It is counted in blocks of
 * line. A stack holds only whole chalk. The one in use leaves the stack, as a full bucket does, and goes before any whole one.
 */
public final class ChalkPurse {
    /** Lines that whoever guards the place may still refuse. Only the thread of the server knows them. */
    private static final List<Debt> DEBTS = new ArrayList<>();

    private record Debt(ServerPlayer player, Item kind, BooleanSupplier stands) {
    }

    private ChalkPurse() {
    }

    /** Takes one block of line for what was just drawn, once it is known to stay. The game puts the hand back when it does not. */
    static void owe(ServerPlayer player, Item kind, BooleanSupplier stands) {
        DEBTS.add(new Debt(player, kind, stands));
        player.server.tell(new TickTask(player.server.getTickCount(), () -> settle(player)));
    }

    private static void settle(Player player) {
        if (!(player instanceof ServerPlayer)) {
            return;
        }
        List<Debt> due = DEBTS.stream().filter(debt -> debt.player == player).toList();
        DEBTS.removeAll(due);
        due.stream().filter(debt -> debt.stands.getAsBoolean()).forEach(debt -> take(player, debt.kind, 1));
    }

    /** Blocks of line in a whole chalk. */
    public static int whole() {
        return Prices.BLOCKS_PER_CHALK.count();
    }

    public static boolean inUse(ItemStack chalk) {
        return chalk.has(ModDataComponents.CHALK_USED.get());
    }

    /** Blocks of line that one chalk of this stack still draws. A pack may have made chalk shorter, but what is there draws something. */
    public static int left(ItemStack chalk) {
        return Math.max(1, whole() - chalk.getOrDefault(ModDataComponents.CHALK_USED.get(), 0));
    }

    /** One chalk that still draws this much. */
    static ItemStack with(Item kind, int left) {
        ItemStack chalk = new ItemStack(kind);
        if (left < whole()) {
            wear(chalk, left);
        }
        return chalk;
    }

    private static void wear(ItemStack chalk, int left) {
        chalk.set(ModDataComponents.CHALK_USED.get(), whole() - left);
        // Two that are worn alike do not become a stack.
        chalk.set(DataComponents.MAX_STACK_SIZE, 1);
    }

    /** Blocks of line that this player can draw with a kind of chalk. */
    public static int count(Player player, Item kind) {
        settle(player);
        long blocks = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            blocks += stack.is(kind) ? (long) stack.getCount() * left(stack) : 0;
        }
        for (ItemStack box : cases(player)) {
            blocks += ChalkCaseItem.store(box).blocks(kind);
        }
        return (int) Math.min(Integer.MAX_VALUE, blocks);
    }

    /** Takes this many blocks of line, which have to be there. */
    public static void take(Player player, Item kind, int blocks) {
        settle(player);
        Inventory inventory = player.getInventory();
        int due = blocks;
        while (due > 0) {
            int slot = find(player, kind, ChalkPurse::inUse);
            ItemStack box = slot >= 0 ? null : cases(player).stream().filter(found -> ChalkCaseItem.store(found).opened(kind)).findFirst().orElse(null);
            if (box == null && slot < 0) {
                slot = find(player, kind, stack -> true);
                box = slot >= 0 ? null : cases(player).stream().filter(found -> ChalkCaseItem.store(found).count(kind) > 0).findFirst().orElse(null);
            }
            if (box != null) {
                ChalkStore store = ChalkCaseItem.store(box);
                int drawn = Math.min(due, store.left(kind));
                box.set(ModDataComponents.CHALK_STORE.get(), store.drawn((ChalkItem) kind, drawn));
                due -= drawn;
            } else if (slot >= 0) {
                due -= draw(player, slot, due);
            } else {
                return;
            }
        }
        inventory.setChanged();
    }

    /** Draws with one chalk of a slot. @return how much it drew */
    private static int draw(Player player, int slot, int due) {
        Inventory inventory = player.getInventory();
        ItemStack stack = inventory.getItem(slot);
        int left = left(stack);
        int drawn = Math.min(due, left);
        if (drawn == left) {
            Item kind = stack.getItem();
            stack.shrink(1);
            if (stack.isEmpty() && (slot == inventory.selected || slot == Inventory.SLOT_OFFHAND)) {
                // The hand goes on with the next one, so that a line does not stop.
                int next = find(player, kind, found -> true);
                if (next >= 0) {
                    inventory.setItem(slot, inventory.getItem(next).split(1));
                }
            }
        } else if (stack.getCount() == 1) {
            wear(stack, left - drawn);
        } else {
            stack.shrink(1);
            inventory.placeItemBackInInventory(with(stack.getItem(), left - drawn));
        }
        return drawn;
    }

    /** The hands go first. */
    private static int find(Player player, Item kind, Predicate<ItemStack> which) {
        Inventory inventory = player.getInventory();
        for (int slot : new int[]{inventory.selected, Inventory.SLOT_OFFHAND}) {
            if (inventory.getItem(slot).is(kind) && which.test(inventory.getItem(slot))) {
                return slot;
            }
        }
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (inventory.getItem(slot).is(kind) && which.test(inventory.getItem(slot))) {
                return slot;
            }
        }
        return -1;
    }

    /** Those that work for this player. */
    private static List<ItemStack> cases(Player player) {
        List<ItemStack> cases = new ArrayList<>();
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.getItem() instanceof ChalkCaseItem box && box.isLearned(player)) {
                cases.add(stack);
            }
        }
        return cases;
    }
}
