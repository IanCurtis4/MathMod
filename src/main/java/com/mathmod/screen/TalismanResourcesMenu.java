package com.mathmod.screen;

import com.mathmod.block.DemonstrationTableBlock;
import com.mathmod.item.ProgrammedTalismanItem;
import com.mathmod.program.ProgramResources;
import com.mathmod.program.ResourceSelection;
import com.mathmod.registry.ModItems;
import com.mathmod.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class TalismanResourcesMenu extends AbstractContainerMenu {
    public static final int PROGRAMMER_BUTTON = 0;
    public static final int CLEAR_RESOURCES_BUTTON = 1;

    private final InteractionHand hand;
    /** The table the Proof Desk was opened at. Known to the server only. */
    @Nullable
    private final BlockPos table;

    public TalismanResourcesMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(containerId, inventory, data.readEnum(InteractionHand.class));
    }

    public TalismanResourcesMenu(int containerId, Inventory inventory, InteractionHand hand) {
        this(containerId, inventory, hand, null);
    }

    public TalismanResourcesMenu(int containerId, Inventory inventory, InteractionHand hand, @Nullable BlockPos table) {
        super(ModMenus.TALISMAN_RESOURCES.get(), containerId);
        this.hand = hand;
        this.table = table;
    }

    public InteractionHand hand() {
        return hand;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == PROGRAMMER_BUTTON && player instanceof ServerPlayer serverPlayer) {
            ProgrammedTalismanItem.openProgrammer(serverPlayer, hand,
                    table != null && DemonstrationTableBlock.inReach(player, table) ? table : null);
            return true;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(ModItems.PROGRAMMED_TALISMAN.get())) {
            return false;
        }
        if (id == CLEAR_RESOURCES_BUTTON) {
            ProgramResources.clear(stack);
            syncHeldStack(player, stack);
            return true;
        }
        return false;
    }

    /**
     * One more or one less of a material, by its id. What the server does not have cannot be added, but it can be taken off.
     */
    public boolean pick(Player player, String material, boolean more) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(ModItems.PROGRAMMED_TALISMAN.get())) {
            return false;
        }
        if (more) {
            if (ProgramResources.material(material).isEmpty()) {
                return false;
            }
            ProgramResources.add(stack, material);
        } else {
            int index = ProgramResources.get(stack).stream().map(ResourceSelection::materialId).toList().indexOf(material);
            if (index < 0) {
                return false;
            }
            ProgramResources.removeAt(stack, index);
        }
        syncHeldStack(player, stack);
        return true;
    }

    private void syncHeldStack(Player player, ItemStack stack) {
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        if (player instanceof ServerPlayer serverPlayer) {
            int slot = hand == InteractionHand.MAIN_HAND
                    ? serverPlayer.getInventory().selected
                    : Inventory.SLOT_OFFHAND;
            serverPlayer.connection.send(new ClientboundContainerSetSlotPacket(
                    ClientboundContainerSetSlotPacket.PLAYER_INVENTORY,
                    0,
                    slot,
                    stack
            ));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.getItemInHand(hand).is(ModItems.PROGRAMMED_TALISMAN.get());
    }
}
