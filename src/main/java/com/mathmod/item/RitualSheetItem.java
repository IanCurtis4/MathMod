package com.mathmod.item;

import com.mathmod.block.RollerPlateBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SheetDrawing;
import com.mathmod.cipher.Cipher;
import com.mathmod.cipher.SheetCipher;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.NetworkReading;
import com.mathmod.errand.NetworkWords;
import com.mathmod.fold.FoldedMagic;
import com.mathmod.fold.FoldedWords;
import com.mathmod.fold.Folding;
import com.mathmod.network.OpenSheetPayload;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.registry.ModBlocks;
import com.mathmod.ritual.RitualAltar;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.solid.SolidForm;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Optional;

/**
 * Paper for one thing: the phrase of a network, which then sticks to any block, a Cipher, which whoever reads it learns, or a
 * folded magic, which whoever holds it casts once. It can also keep the form of a work, which whoever holds it builds by hand.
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
        BlockState clicked = level.getBlockState(context.getClickedPos());
        if (BlueprintSheets.isOn(stack) || CipherSheets.isBlank(stack) && (clicked.is(ModBlocks.SOLID_PIECE.get()) || clicked.is(ModBlocks.GREAT_ARC.get()))) {
            return form(stack, context, player);
        }
        if (clicked.is(ModBlocks.ROLLER_PLATE.get()) && CipherSheets.on(stack).isPresent() && !player.isSecondaryUseActive()) {
            if (level instanceof ServerLevel serverLevel) {
                CipherSheets.on(stack).get().cipher().ifPresent(cipher -> RollerPlateBlock.cut(serverLevel, context.getClickedPos(), player, cipher));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (clicked.is(ModBlocks.SOLID_PIECE.get())) {
            if (player instanceof ServerPlayer writer) {
                NodeScribe.sheet(writer, context.getClickedPos(), stack);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.getBlockEntity(context.getClickedPos()) instanceof RuneAnchorBlockEntity anchor) {
            if (player instanceof ServerPlayer reader) {
                if (FoldedMagic.isOn(stack)) {
                    // On an Anchor it would be spent by mistake, by whoever folds one after the other.
                    player.displayClientMessage(Component.translatable("fold.mathmod.already"), true);
                } else if (CipherSheets.on(stack).isPresent()) {
                    CipherSheets.read(reader, stack);
                } else if (anchor.hides(reader)) {
                    player.displayClientMessage(anchor.cipherLine(reader), true);
                } else if (anchor.solid().flatMap(SolidForm::rewriting).isPresent()) {
                    CipherSheets.rewrite(reader, stack, anchor);
                } else if (folds(player, anchor)) {
                    fold(reader, stack, anchor);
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

    /** A blank sheet takes the form of a work. One with a form shows it on an Anchor, and anywhere else is used as in the air. */
    private static InteractionResult form(ItemStack stack, UseOnContext context, Player player) {
        Level level = context.getLevel();
        boolean kept = BlueprintSheets.isOn(stack);
        RuneAnchorBlockEntity anchor = level.getBlockEntity(context.getClickedPos()) instanceof RuneAnchorBlockEntity any ? any : null;
        if (kept && (anchor == null || player.isSecondaryUseActive())) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer writer && !HeldButton.repeats(writer)) {
            if (kept && (anchor.isPlotter() || anchor.plotter().draws())) {
                anchor.plotter().read(writer, stack, anchor);
            } else if (kept) {
                BlueprintSheets.show(writer, stack, anchor);
            } else {
                BlueprintSheets.record(writer, stack, context.getClickedPos());
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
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
        if (FoldedMagic.isOn(stack)) {
            if (player instanceof ServerPlayer caster) {
                ProgramExecutionResult result = Folding.cast(caster, stack);
                caster.displayClientMessage(ProgramMessageComponents.executionResult(result), true);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (BlueprintSheets.isOn(stack)) {
            if (player instanceof ServerPlayer builder && !HeldButton.repeats(builder)) {
                if (player.isSecondaryUseActive()) {
                    BlueprintSheets.grow(builder, stack);
                } else {
                    BlueprintSheets.rollUp(builder, stack);
                }
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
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
        if (FoldedMagic.isOn(stack)) {
            return FoldedMagic.on(stack).map(FoldedWords::name).<Component>map(name -> Component.translatable("item.mathmod.ritual_sheet.folded", name))
                    .orElseGet(() -> Component.translatable("item.mathmod.ritual_sheet.folded_unknown"));
        }
        if (BlueprintSheets.isOn(stack)) {
            return BlueprintSheets.name(stack);
        }
        SheetCipher sheet = CipherSheets.on(stack).orElse(null);
        return sheet == null ? super.getName(stack) : sheet.cipher().<Component>map(cipher -> Component.translatable("item.mathmod.ritual_sheet.named", CipherSheets.name(sheet, cipher)))
                .orElseGet(() -> super.getName(stack));
    }

    /** It shines, to be told from a blank one. */
    @Override
    public boolean isFoil(ItemStack stack) {
        return CipherSheets.on(stack).isPresent() || FoldedMagic.isOn(stack) || BlueprintSheets.isOn(stack) || super.isFoil(stack);
    }

    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        return CipherSheets.on(stack).flatMap(SheetCipher::cipher).or(() -> FoldedMagic.on(stack).flatMap(FoldedMagic::cipher)).map(CipherPicture::new);
    }

    /** A Cipher is copied, and a phrase of a network too. Anything else is folded, and so is a Cipher for whoever sneaks. */
    private static boolean folds(Player player, RuneAnchorBlockEntity anchor) {
        return !anchor.network().speaks() && (!anchor.hasCipher() || player.isSecondaryUseActive());
    }

    private static void fold(ServerPlayer player, ItemStack stack, RuneAnchorBlockEntity anchor) {
        ProgramExecutionResult result = Folding.fold(player, stack, anchor);
        Optional<RitualAltar> incomplete = result.success() || anchor.turnedOff(player.serverLevel()).isPresent() ? Optional.empty()
                : anchor.altar(player.serverLevel()).filter(altar -> !altar.complete());
        incomplete.ifPresentOrElse(altar -> altar.report(player, anchor.getBlockPos()), () -> player.displayClientMessage(ProgramMessageComponents.executionResult(result), true));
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
        copy.set(ModDataComponents.SHEET_DRAWING.get(), SheetDrawing.save(anchor.said().unmeasured()));
        if (!ItemStack.isSameItemSameComponents(copy, stack)) {
            stack.consume(1, player);
            player.getInventory().placeItemBackInInventory(copy);
        }
        anchor.getLevel().playSound(null, anchor.getBlockPos(), SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1.0F, 1.0F);
        return Component.translatable("item.mathmod.ritual_sheet.copied", NetworkWords.errand(errand));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        if (FoldedMagic.isOn(stack)) {
            FoldedMagic.on(stack).map(FoldedWords::lines).orElseGet(() -> List.of(Component.translatable("fold.mathmod.later"))).forEach(line -> lines.add(ItemTooltipStyles.detail(line.copy())));
            if (FoldedMagic.on(stack).isPresent()) {
                lines.add(ItemTooltipStyles.primaryAction(Component.translatable("item.mathmod.ritual_sheet.tooltip.cast")));
            }
            return;
        }
        if (BlueprintSheets.isOn(stack)) {
            BlueprintSheets.materials(stack).forEach(line -> lines.add(ItemTooltipStyles.identity(line.copy())));
            lines.add(ItemTooltipStyles.detail(Component.translatable(BlueprintSheets.KEY + "tooltip.only")));
            lines.add(ItemTooltipStyles.primaryAction(Component.translatable(BlueprintSheets.KEY + "tooltip.show")));
            lines.add(ItemTooltipStyles.primaryAction(Component.translatable(BlueprintSheets.KEY + "tooltip.size")));
            return;
        }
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
            lines.add(ItemTooltipStyles.primaryAction(Component.translatable("item.mathmod.ritual_sheet.tooltip.form")));
        }
        lines.add(ItemTooltipStyles.primaryAction(Component.translatable("item.mathmod.ritual_sheet.tooltip.copy")));
        lines.add(ItemTooltipStyles.primaryAction(Component.translatable("item.mathmod.ritual_sheet.tooltip.fold")));
    }
}
