package com.mathmod.item;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.tables.Ranges;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Holds chalk of every color, which all drawing takes from. On an Anchor it hands out the color that could pay for more of its magic. */
public class ChalkCaseItem extends LearnedItem {
    private static final int HANDFUL = 64;

    public ChalkCaseItem(Properties properties) {
        super("exchange", properties);
    }

    public static ChalkStore store(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.CHALK_STORE.get(), ChalkStore.EMPTY);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof RuneAnchorBlockEntity anchor) || context.getPlayer() == null) {
            return InteractionResult.PASS;
        }
        if (context.getPlayer() instanceof ServerPlayer player && !HeldButton.repeats(player) && !refuses(player)) {
            choose(player, context.getItemInHand(), anchor);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (user instanceof ServerPlayer player && !HeldButton.repeats(player)) {
            if (player.isSecondaryUseActive()) {
                // Also for somebody who may not use it, or else their chalk would be lost in it.
                empty(player, stack);
            } else if (!refuses(player)) {
                fill(player, stack);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private void fill(ServerPlayer player, ItemStack box) {
        int moved = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            moved += put(box, player.getInventory().getItem(slot));
        }
        player.displayClientMessage(moved == 0 ? words("nothing_to_store") : words("stored", moved, store(box).all()), true);
        sound(player, moved > 0);
    }

    /** @return how much of it went in */
    private static int put(ItemStack box, ItemStack stack) {
        if (!(stack.getItem() instanceof ChalkItem chalk) || stack.getItem() instanceof MineralChalkItem) {
            return 0;
        }
        if (ChalkPurse.inUse(stack)) {
            ChalkStore next = store(box).poured(chalk, ChalkPurse.left(stack));
            if (next.count(chalk) > Ranges.CASE.count()) {
                return 0;
            }
            box.set(ModDataComponents.CHALK_STORE.get(), next);
            stack.setCount(0);
            return 1;
        }
        if (!stack.getComponentsPatch().isEmpty()) {
            return 0;
        }
        int fits = Math.min(stack.getCount(), Ranges.CASE.count() - store(box).count(chalk));
        if (fits <= 0) {
            return 0;
        }
        box.set(ModDataComponents.CHALK_STORE.get(), store(box).with(chalk, fits));
        stack.shrink(fits);
        return fits;
    }

    private void empty(ServerPlayer player, ItemStack box) {
        int before = store(box).all();
        for (ChalkItem chalk : kinds()) {
            while (store(box).count(chalk) > 0 && player.getInventory().getFreeSlot() >= 0) {
                give(player, box, chalk, false);
            }
        }
        int out = before - store(box).all();
        player.displayClientMessage(before == 0 ? words("is_empty") : words("emptied", out, store(box).all()), true);
        sound(player, out > 0);
    }

    private void choose(ServerPlayer player, ItemStack box, RuneAnchorBlockEntity anchor) {
        CirclePayment.Missing missing = CirclePayment.missing(player.serverLevel(), anchor).orElse(null);
        if (missing == null) {
            player.displayClientMessage(words("no_price"), true);
            return;
        }
        Component color = ModItems.chalk(missing.color(), false).getDescription();
        Component quantity = ProgramMessageComponents.attribute(missing.color().id());
        player.sendSystemMessage(missing.near() > 0 ? words("chosen", quantity, missing.asked(), missing.near(), color) : words("chosen_far", quantity, missing.asked(), color));
        boolean waxed = anchor.said().waxed();
        ChalkItem chalk = ModItems.chalk(missing.color(), (store(box).count(ModItems.chalk(missing.color(), waxed)) > 0) == waxed);
        if (store(box).count(chalk) == 0) {
            player.sendSystemMessage(words("lacks", color));
            return;
        }
        // What the other hand had goes back first: the ruler and the compass draw with the chalk of the other hand.
        put(box, player.getOffhandItem());
        give(player, box, chalk, true);
        sound(player, true);
    }

    private static void give(ServerPlayer player, ItemStack box, ChalkItem chalk, boolean hand) {
        // The one in use goes out last, and alone.
        int count = Math.min(HANDFUL, store(box).count(chalk) - (store(box).opened(chalk) ? 1 : 0));
        ItemStack out = count > 0 ? new ItemStack(chalk, count) : ChalkPurse.with(chalk, store(box).left(chalk));
        count = Math.max(1, count);
        if (hand && player.getOffhandItem().isEmpty()) {
            player.setItemInHand(InteractionHand.OFF_HAND, out.copy());
            out.setCount(0);
        } else {
            player.getInventory().add(out);
        }
        // In creative what does not fit is gone, so only what is left counts.
        if (count > out.getCount()) {
            box.set(ModDataComponents.CHALK_STORE.get(), store(box).with(chalk, out.getCount() - count));
        }
    }

    private static List<ChalkItem> kinds() {
        List<ChalkItem> kinds = new ArrayList<>();
        Arrays.stream(ChalkColor.values()).forEach(color -> kinds.add(ModItems.chalk(color, false)));
        Arrays.stream(ChalkColor.values()).forEach(color -> kinds.add(ModItems.chalk(color, true)));
        return kinds;
    }

    private static void sound(ServerPlayer player, boolean moved) {
        if (moved) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 0.8F, 1.0F);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(ItemTooltipStyles.primaryAction(words("tooltip.anchor")));
        ChalkStore store = store(stack);
        for (ChalkItem chalk : kinds()) {
            if (store.count(chalk) > 0) {
                lines.add(ItemTooltipStyles.identity(words("tooltip.holds", store.count(chalk), chalk.getDescription())));
                if (store.opened(chalk)) {
                    lines.add(ItemTooltipStyles.detail(words("tooltip.in_use", store.left(chalk), ChalkPurse.whole())));
                }
            }
        }
    }
}
