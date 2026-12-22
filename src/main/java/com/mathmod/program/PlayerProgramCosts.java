package com.mathmod.program;

import com.mathmod.block.WitnessPedestals;
import com.mathmod.registry.ModAttachments;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.runes.ProgramQuantities;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PlayerProgramCosts {
    private PlayerProgramCosts() {
    }

    public static ProgramCostResult ensureAvailable(ServerPlayer player, ProgramGraph graph) {
        return ensureAvailable(player, graph, List.of());
    }

    public static ProgramCostResult ensureAvailable(ServerPlayer player, ProgramGraph graph, List<ResourceSelection> selections) {
        ProgramCostPlan plan = planFor(player, graph, selections);
        if (!plan.success()) {
            return ProgramCostResult.failure(plan);
        }
        return ProgramCostResult.ok();
    }

    public static ProgramCostResult consume(ServerPlayer player, ProgramGraph graph) {
        return consume(player, graph, List.of());
    }

    public static ProgramCostResult consume(ServerPlayer player, ProgramGraph graph, List<ResourceSelection> selections) {
        ProgramCostPlan plan = planFor(player, graph, selections, PlayerCastModifiers.snapshot(player));
        return consumePlanned(player, plan, player.getRandom());
    }

    public static ProgramCostResult consumePlanned(ServerPlayer player, ProgramCostPlan plan, RandomSource random) {
        if (!plan.success()) {
            return ProgramCostResult.failure(plan);
        }
        CostEscrow escrow = escrowPlanned(player, plan);
        if (escrow == null) {
            return ProgramCostResult.failure("item.mathmod.programmed_talisman.execute_missing_items");
        }
        escrow.settle(random);
        return ProgramCostResult.ok();
    }

    /**
     * Removes the maximum possible payment, including catalyst units due to wear, before an effect mutates the world. Callers must settle
     * after success or restore on failure; conservation refunds are applied only during settlement.
     */
    public static CostEscrow escrowPlanned(ServerPlayer player, ProgramCostPlan plan) {
        if (!plan.success()) {
            return null;
        }
        if (player.getAbilities().instabuild) {
            return CostEscrow.creative(player, plan);
        }

        Inventory inventory = player.getInventory();
        List<Withdrawal> withdrawals = new ArrayList<>();
        List<WitnessPedestals.Take> pedestalTakes = new ArrayList<>();
        Map<String, Integer> standing = new LinkedHashMap<>(plan.modifiers().pedestals());
        CatalystWear wear = player.getData(ModAttachments.CATALYST_WEAR);
        for (ProgramCostLine line : plan.lines()) {
            int quantity = line.quantity();
            if (!line.consumed()) {
                int served = ProgramCosts.takeStanding(standing, line);
                CatalystWear.Charge charge = wear.charge(line.id(), line.quantity() - served, served);
                wear = charge.wear();
                quantity = charge.unitsSpent();
                if (quantity > 0 && served > 0) {
                    List<WitnessPedestals.Take> worn = WitnessPedestals.take(player, line.id(), Math.min(quantity, served));
                    pedestalTakes.addAll(worn);
                    quantity -= worn.size();
                }
            }
            if (quantity == 0) {
                continue;
            }
            List<StackTake> takes = takeFrom(inventory.items, false, line.selector(), quantity);
            int removed = takes.stream().mapToInt(take -> take.stack().getCount()).sum();
            if (removed < quantity) {
                takes.addAll(takeFrom(inventory.offhand, true, line.selector(), quantity - removed));
            }
            int total = takes.stream().mapToInt(take -> take.stack().getCount()).sum();
            if (total < quantity) {
                restore(inventory, takes);
                withdrawals.forEach(withdrawal -> PlayerProgramCosts.restore(inventory, withdrawal.takes()));
                pedestalTakes.forEach(take -> take.restore(player));
                inventory.setChanged();
                player.containerMenu.broadcastChanges();
                return null;
            }
            withdrawals.add(new Withdrawal(quantity, line, List.copyOf(takes)));
        }
        inventory.setChanged();
        player.containerMenu.broadcastChanges();
        return new CostEscrow(player, plan, withdrawals, pedestalTakes, wear, false);
    }

    public static ProgramCostPlan planFor(Player player, ProgramGraph graph) {
        return planFor(player, graph, List.of());
    }

    public static ProgramCostPlan planFor(Player player, ProgramGraph graph, List<ResourceSelection> selections) {
        return planFor(player, graph, selections, PlayerCastModifiers.snapshot(player));
    }

    public static ProgramCostPlan planFor(
            Player player,
            ProgramGraph graph,
            List<ResourceSelection> selections,
            CastModifiers modifiers
    ) {
        return planFor(graph, selections, player.getInventory(), player.getAbilities().instabuild, modifiers);
    }

    public static ProgramCostPlan planFor(ProgramGraph graph, List<ResourceSelection> selections, Inventory inventory, boolean creative) {
        return planFor(graph, selections, inventory, creative, CastModifiers.none());
    }

    public static ProgramCostPlan planFor(
            ProgramGraph graph,
            List<ResourceSelection> selections,
            Inventory inventory,
            boolean creative,
            CastModifiers modifiers
    ) {
        return ProgramCosts.planForSelectorCounter(
                graph,
                selections,
                selector -> countMatching(inventory, selector),
                creative,
                modifiers
        );
    }

    /** The preparation for this player: prepared witnesses in the inventory pay first. */
    public static List<ResourceSelection> recommendedFor(Player player, ProgramGraph graph) {
        Map<String, Integer> prepared = new LinkedHashMap<>();
        for (String quantity : ProgramQuantities.canonicalIds()) {
            prepared.put(quantity, countMatching(player.getInventory(), "mathmod:" + PreparedWitnesses.id(quantity)));
        }
        return ProgramResources.recommendedFor(graph, prepared);
    }

    /**
     * Whether preparing again would help: the witnesses at hand can pay instead of the materials
     * chosen before, or the chosen ones ran out and another preparation is possible.
     */
    public static boolean canPrepareAgain(Player player, ProgramGraph graph, List<ResourceSelection> selections) {
        List<ResourceSelection> fresh = recommendedFor(player, graph);
        if (fresh.equals(selections)) {
            return false;
        }
        boolean freshPays = planFor(player, graph, fresh).success();
        return planFor(player, graph, selections).success()
                ? freshPays && usesPrepared(fresh)
                : freshPays || usesPrepared(selections);
    }

    private static boolean usesPrepared(List<ResourceSelection> selections) {
        return selections.stream()
                .flatMap(selection -> ProgramResources.material(selection.materialId()).stream())
                .anyMatch(PreparedWitnesses::isPrepared);
    }

    private static int countMatching(Inventory inventory, String selector) {
        return countMatching(inventory.items, selector) + countMatching(inventory.offhand, selector);
    }

    private static int countMatching(NonNullList<ItemStack> stacks, String selector) {
        int count = 0;
        for (ItemStack stack : stacks) {
            try {
                if (!stack.isEmpty() && ItemSelectors.matches(stack, selector)) {
                    count += stack.getCount();
                }
            } catch (IllegalArgumentException ignored) {
                return 0;
            }
        }
        return count;
    }

    private static List<StackTake> takeFrom(NonNullList<ItemStack> stacks, boolean offhand, String selector, int quantity) {
        int remaining = quantity;
        List<StackTake> takes = new ArrayList<>();
        for (int i = 0; i < stacks.size(); i++) {
            if (remaining <= 0) {
                break;
            }
            ItemStack stack = stacks.get(i);
            try {
                if (stack.isEmpty() || !ItemSelectors.matches(stack, selector)) {
                    continue;
                }
            } catch (IllegalArgumentException ignored) {
                continue;
            }

            int removed = Math.min(stack.getCount(), remaining);
            ItemStack taken = stack.copyWithCount(removed);
            stack.shrink(removed);
            if (stack.isEmpty()) {
                stacks.set(i, ItemStack.EMPTY);
            }
            takes.add(new StackTake(offhand, i, taken));
            remaining -= removed;
        }
        return takes;
    }

    private static void restore(Inventory inventory, List<StackTake> takes) {
        for (int i = takes.size() - 1; i >= 0; i--) {
            StackTake take = takes.get(i);
            NonNullList<ItemStack> stacks = take.offhand() ? inventory.offhand : inventory.items;
            ItemStack current = stacks.get(take.slot());
            if (current.isEmpty()) {
                stacks.set(take.slot(), take.stack().copy());
            } else if (ItemStack.isSameItemSameComponents(current, take.stack())) {
                current.grow(take.stack().getCount());
            } else {
                inventory.placeItemBackInInventory(take.stack().copy());
            }
        }
    }

    public static final class CostEscrow {
        private final ServerPlayer player;
        private final ProgramCostPlan plan;
        private final List<Withdrawal> withdrawals;
        private final List<WitnessPedestals.Take> pedestalTakes;
        private final CatalystWear settledWear;
        private final boolean creative;
        private boolean closed;

        private CostEscrow(
                ServerPlayer player,
                ProgramCostPlan plan,
                List<Withdrawal> withdrawals,
                List<WitnessPedestals.Take> pedestalTakes,
                CatalystWear settledWear,
                boolean creative
        ) {
            this.player = player;
            this.plan = plan;
            this.withdrawals = List.copyOf(withdrawals);
            this.pedestalTakes = List.copyOf(pedestalTakes);
            this.settledWear = settledWear;
            this.creative = creative;
        }

        private static CostEscrow creative(ServerPlayer player, ProgramCostPlan plan) {
            return new CostEscrow(player, plan, List.of(), List.of(), null, true);
        }

        /** @return the Remainder this payment leaves for a Cistern to store */
        public int settle(RandomSource random) {
            if (closed) {
                return 0;
            }
            int remainder = 0;
            if (!creative) {
                Inventory inventory = player.getInventory();
                Map<String, Integer> returned = new LinkedHashMap<>();
                for (Withdrawal withdrawal : withdrawals) {
                    if (!withdrawal.line().consumed()) {
                        continue;
                    }
                    int consumed = ConservationRolls.consumedQuantity(
                            withdrawal.quantity(),
                            plan.modifiers().conservationChance(),
                            random::nextDouble
                    );
                    int kept = withdrawal.quantity() - consumed;
                    restoreQuantity(inventory, withdrawal.takes(), kept);
                    withdrawal.line().attributes().forEach((attribute, amount) ->
                            returned.merge(attribute, amount / withdrawal.quantity() * kept, Integer::sum));
                }
                remainder = CastRemainder.units(plan, returned);
                if (!settledWear.equals(player.getData(ModAttachments.CATALYST_WEAR))) {
                    player.setData(ModAttachments.CATALYST_WEAR, settledWear);
                }
                pedestalTakes.forEach(WitnessPedestals.Take::settle);
                inventory.setChanged();
                player.containerMenu.broadcastChanges();
            }
            closed = true;
            return remainder;
        }

        public void restore() {
            if (closed) {
                return;
            }
            if (!creative) {
                Inventory inventory = player.getInventory();
                withdrawals.forEach(withdrawal -> PlayerProgramCosts.restore(inventory, withdrawal.takes()));
                pedestalTakes.forEach(take -> take.restore(player));
                inventory.setChanged();
                player.containerMenu.broadcastChanges();
            }
            closed = true;
        }

        private static void restoreQuantity(Inventory inventory, List<StackTake> takes, int quantity) {
            int remaining = quantity;
            for (StackTake take : takes) {
                if (remaining <= 0) {
                    break;
                }
                int count = Math.min(remaining, take.stack().getCount());
                PlayerProgramCosts.restore(inventory, List.of(new StackTake(take.offhand(), take.slot(), take.stack().copyWithCount(count))));
                remaining -= count;
            }
        }
    }

    /** Conservation may refund consumed witnesses, never a catalyst unit worn out by use. */
    private record Withdrawal(int quantity, ProgramCostLine line, List<StackTake> takes) {
    }

    private record StackTake(boolean offhand, int slot, ItemStack stack) {
    }
}
