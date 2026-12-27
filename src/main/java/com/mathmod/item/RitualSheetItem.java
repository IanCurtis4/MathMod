package com.mathmod.item;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SheetDrawing;
import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.SheetCipher;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.NetworkReading;
import com.mathmod.errand.NetworkWords;
import com.mathmod.network.OpenSheetPayload;
import com.mathmod.registry.ModDataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Optional;

/**
 * Paper for one thing: the phrase of a network, which then sticks to any block, or a Cipher, which whoever reads it learns.
 */
public class RitualSheetItem extends BlockItem {
    public RitualSheetItem(Block block, Properties properties) {
        super(block, properties);
    }

    public static Optional<Errand> errand(ItemStack stack) {
        return SheetDrawing.errand(stack.getOrDefault(ModDataComponents.SHEET_DRAWING.get(), CustomData.EMPTY));
    }

    /** Before the block answers, because most blocks that a sheet is for open a screen. Sneaking leaves the block the use. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        if (level.getBlockEntity(context.getClickedPos()) instanceof RuneAnchorBlockEntity anchor) {
            if (player instanceof ServerPlayer reader) {
                if (CipherSheets.on(stack).isPresent()) {
                    CipherSheets.read(reader, stack);
                } else if (anchor.hasCipher()) {
                    CipherSheets.copy(reader, stack, anchor);
                } else {
                    player.displayClientMessage(copy(anchor, player, stack), true);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        return errand(stack).isPresent() ? place(new BlockPlaceContext(context)) : InteractionResult.PASS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        // Without a phrase it is used as in the air.
        return errand(context.getItemInHand()).isEmpty() ? InteractionResult.PASS : super.useOn(context);
    }

    /** A blank one asks what goes on it, and one with a Cipher is read. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean blank = CipherSheets.isBlank(stack);
        if (!blank && CipherSheets.on(stack).isEmpty()) {
            return InteractionResultHolder.pass(stack);
        }
        if (player instanceof ServerPlayer reader) {
            if (blank) {
                PacketDistributor.sendToPlayer(reader, new OpenSheetPayload(hand == InteractionHand.OFF_HAND));
            } else {
                CipherSheets.read(reader, stack);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** One with a Cipher has its name, because all sheets have the same picture. */
    @Override
    public Component getName(ItemStack stack) {
        SheetCipher sheet = CipherSheets.on(stack).orElse(null);
        return sheet == null ? super.getName(stack) : sheet.cipher().<Component>map(cipher -> Component.translatable("item.mathmod.ritual_sheet.named", CipherSheets.name(sheet, cipher)))
                .orElseGet(() -> super.getName(stack));
    }

    /** It shines, to be told from a blank one. */
    @Override
    public boolean isFoil(ItemStack stack) {
        return CipherSheets.on(stack).isPresent() || super.isFoil(stack);
    }

    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        return CipherSheets.on(stack).flatMap(SheetCipher::cipher).map(CipherPicture::new);
    }

    /** Copies onto one sheet of the stack. @return what to tell the player */
    private static Component copy(RuneAnchorBlockEntity anchor, Player player, ItemStack stack) {
        NetworkReading reading = anchor.network();
        if (reading.trouble() != null) {
            return NetworkWords.refusal(reading.trouble());
        }
        if (reading.harvest().or(reading::turning).isPresent()) {
            // Somebody has to start it, and nobody touches a sheet.
            return Component.translatable("item.mathmod.ritual_sheet." + (reading.harvest().isPresent() ? "no_haul" : "no_turn"));
        }
        if (reading.errands().size() != 1) {
            return Component.translatable("item.mathmod.ritual_sheet." + (reading.found() ? "one_only" : "nothing"));
        }
        Errand errand = reading.errands().getFirst();
        if (errand.kind() == Errand.Kind.COUNT && !(errand.result() instanceof Errand.Result.Named)) {
            // Redstone and chalk both start on the floor.
            return Component.translatable("item.mathmod.ritual_sheet.name_only");
        }
        if (errand.gathers()) {
            // Its circle is on the floor.
            return Component.translatable("item.mathmod.ritual_sheet.floor_only");
        }
        ItemStack copy = stack.copyWithCount(1);
        copy.set(ModDataComponents.SHEET_DRAWING.get(), SheetDrawing.save(anchor.said()));
        if (!ItemStack.isSameItemSameComponents(copy, stack)) {
            stack.consume(1, player);
            player.getInventory().placeItemBackInInventory(copy);
        }
        anchor.getLevel().playSound(null, anchor.getBlockPos(), SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1.0F, 1.0F);
        return Component.translatable("item.mathmod.ritual_sheet.copied", NetworkWords.errand(errand));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        SheetCipher sheet = CipherSheets.on(stack).orElse(null);
        if (sheet != null) {
            // It says whose it is and how it looks. What it does is for whoever reads it.
            Cipher cipher = sheet.cipher().orElse(null);
            if (cipher == null) {
                lines.add(ItemTooltipStyles.detail(Component.translatable("cipher.mathmod.later")));
                return;
            }
            lines.add(ItemTooltipStyles.identity(Component.translatable("item.mathmod.ritual_sheet.tooltip.cipher", CipherSheets.name(sheet, cipher))));
            if (!cipher.author().isEmpty()) {
                lines.add(ItemTooltipStyles.detail(Component.translatable("item.mathmod.ritual_sheet.tooltip.author", CipherSheets.maker(sheet, cipher))));
            }
            lines.add(ItemTooltipStyles.primaryAction(Component.translatable("item.mathmod.ritual_sheet.tooltip.read")));
            return;
        }
        Optional<Errand> errand = errand(stack);
        if (errand.isPresent()) {
            lines.add(ItemTooltipStyles.identity(NetworkWords.errand(errand.get())));
            lines.add(ItemTooltipStyles.primaryAction(Component.translatable("item.mathmod.ritual_sheet.tooltip.stick")));
        } else {
            lines.add(ItemTooltipStyles.identity(Component.translatable("item.mathmod.ritual_sheet.tooltip.blank")));
            lines.add(ItemTooltipStyles.primaryAction(Component.translatable("item.mathmod.ritual_sheet.tooltip.choose")));
        }
        lines.add(ItemTooltipStyles.primaryAction(Component.translatable("item.mathmod.ritual_sheet.tooltip.copy")));
    }
}
