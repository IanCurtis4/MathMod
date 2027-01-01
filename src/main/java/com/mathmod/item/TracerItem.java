package com.mathmod.item;

import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.Curve;
import com.mathmod.drawing.DrawnFigures;
import com.mathmod.drawing.Machine;
import com.mathmod.knowledge.Helpers;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.ritual.Tracer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;
import java.util.Optional;

/**
 * Keeps the pieces of a Tracer that stands somewhere, or of a curve that one drew, and draws the same around any Anchor. It saves
 * the building and never the thinking: what it keeps was put together out of blocks first, and only for whoever has learned
 * from such a machine does it work.
 */
public class TracerItem extends Item {
    private static final String KEY = "item.mathmod.pocket_tracer.";

    public TracerItem(Properties properties) {
        super(properties);
    }

    public static Optional<Machine> kept(ItemStack stack) {
        return Optional.ofNullable(stack.get(ModDataComponents.TRACER_MACHINE.get())).flatMap(Machine::read);
    }

    /** What a use there would draw around, seen from both sides. */
    public static Optional<RuneAnchorBlockEntity> aims(Level level, BlockHitResult hit) {
        return AnchorDrawing.click(level, hit, null).map(AnchorDrawing.Click::anchor);
    }

    private static void keep(ServerPlayer player, ItemStack stack, Machine machine) {
        stack.set(ModDataComponents.TRACER_MACHINE.get(), machine.text());
        tell(player, "kept");
        Tracer.words(machine).forEach(player::sendSystemMessage);
        player.level().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8F, 1.2F);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        if (player == null || !player.getAbilities().mayBuild || !level.mayInteract(player, pos)) {
            return InteractionResult.FAIL;
        }
        if (player instanceof ServerPlayer drawer && !HeldButton.repeats(player)) {
            use(drawer, context.getItemInHand(), new BlockHitResult(context.getClickLocation(), context.getClickedFace(), pos, context.isInside()));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void use(ServerPlayer player, ItemStack stack, BlockHitResult hit) {
        Level level = player.level();
        BlockPos crank = Tracer.crank(level, hit.getBlockPos()).orElse(null);
        if (crank != null) {
            Machine machine = Tracer.read(level, crank);
            if (machine.isEmpty()) {
                tell(player, "nothing_there");
            } else {
                keep(player, stack, machine);
            }
            return;
        }
        RuneAnchorBlockEntity anchor = aims(level, hit).orElse(null);
        if (anchor == null) {
            tell(player, "no_anchor");
            return;
        }
        if (CipherScribe.refuses(player, anchor)) {
            return;
        }
        if (player.isSecondaryUseActive() && anchor.getBlockPos().equals(hit.getBlockPos())) {
            List<Curve> curves = anchor.hides(player) ? List.of() : DrawnFigures.curves(anchor.said()).stream().filter(Curve.Traced.class::isInstance).toList();
            if (curves.isEmpty()) {
                tell(player, "no_curve");
            } else {
                keep(player, stack, ((Curve.Traced) curves.getLast()).machine());
            }
            return;
        }
        Machine machine = kept(stack).orElse(null);
        if (machine == null) {
            tell(player, "empty");
            return;
        }
        Optional<ProgramExecutionResult> refusal = Helpers.refusal(player, Helpers.MOTION);
        if (refusal.isPresent()) {
            player.sendSystemMessage(ProgramMessageComponents.executionResult(refusal.get()));
            return;
        }
        Tracer.trace(player, anchor, machine, player.isSecondaryUseActive());
    }

    /** In the air it turns what it keeps by a quarter, clockwise. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Machine machine = kept(stack).orElse(null);
        if (machine == null) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide && !HeldButton.repeats(player)) {
            stack.set(ModDataComponents.TRACER_MACHINE.get(), machine.turned(1).text());
            tell(player, "turned");
            level.playSound(null, player.blockPosition(), SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.PLAYERS, 0.7F, 1.2F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static void tell(Player player, String message) {
        player.displayClientMessage(Component.translatable(KEY + message), true);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean slotChanged) {
        return slotChanged || before.getItem() != after.getItem();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Machine machine = kept(stack).orElse(null);
        if (machine == null) {
            lines.add(ItemTooltipStyles.identity(Component.translatable(KEY + "tooltip")));
        } else {
            Tracer.words(machine).forEach(line -> lines.add(ItemTooltipStyles.detail(Component.empty().append(line))));
        }
        lines.add(ItemTooltipStyles.primaryAction(Component.translatable(KEY + "tooltip.keep")));
        lines.add(ItemTooltipStyles.primaryAction(Component.translatable(KEY + "tooltip.use")));
        lines.add(ItemTooltipStyles.secondaryAction(Component.translatable(KEY + "tooltip.open")));
        if (machine != null) {
            lines.add(ItemTooltipStyles.secondaryAction(Component.translatable(KEY + "tooltip.turn")));
        }
    }
}
