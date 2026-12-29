package com.mathmod.item;

import com.mathmod.block.GreatArcs;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.client.ShellRehearsal;
import com.mathmod.great.GreatProfile;
import com.mathmod.great.GreatShell;
import com.mathmod.great.GreatVerb;
import com.mathmod.registry.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

import java.util.List;
import java.util.Optional;

/** Takes the upright drawing of an Anchor along, and shows what it closes in another place, as large as it would be. */
public class PocketMouldItem extends LearnedItem {
    private static final String REACH_TAG = "reach";

    public PocketMouldItem(Properties properties) {
        super("limit", properties);
    }

    public static Optional<GreatShell> shell(ItemStack stack) {
        CompoundTag kept = stack.get(ModDataComponents.POCKET_PROFILE.get());
        return kept == null ? Optional.empty() : GreatArcs.load(kept).filter(PocketMouldItem::holds).map(profile -> new GreatShell(profile, kept.getDouble(REACH_TAG)));
    }

    /** A drill digs along its drawing, and closes nothing. */
    private static boolean holds(GreatProfile profile) {
        return profile.closes() && !profile.drills() && !profile.dives();
    }

    /** What an Anchor would close: its circle carried along its figure, or by itself for a Chamber and a crucible. */
    private static Optional<GreatShell> shell(RuneAnchorBlockEntity anchor) {
        return anchor.profile().filter(PocketMouldItem::holds).map(profile -> anchor.great()
                .filter(figure -> anchor.hasCipher() || !figure.shape().equals(GreatVerb.MELTING.shape()))
                .map(figure -> GreatShell.of(profile, figure)).orElseGet(() -> GreatShell.solid(profile)));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockPos pos = context.getClickedPos();
        ItemStack stack = context.getItemInHand();
        if (context.getPlayer() == null) {
            return InteractionResult.FAIL;
        }
        boolean copies = context.getLevel().getBlockEntity(pos) instanceof RuneAnchorBlockEntity;
        if (context.getPlayer() instanceof ServerPlayer player && !HeldButton.repeats(player) && !refuses(player)) {
            if (copies) {
                copy(player, stack, (RuneAnchorBlockEntity) context.getLevel().getBlockEntity(pos));
            } else if (shell(stack).isEmpty()) {
                player.displayClientMessage(words("is_empty"), true);
            }
        } else if (context.getLevel().isClientSide && !copies && isLearned(context.getPlayer())) {
            // An Anchor would stand on this block.
            shell(stack).ifPresent(shell -> ShellRehearsal.start(pos.relative(context.getClickedFace()), shell));
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    private void copy(ServerPlayer player, ItemStack stack, RuneAnchorBlockEntity anchor) {
        GreatShell shell = shell(anchor).orElse(null);
        if (shell == null) {
            player.displayClientMessage(words(anchor.profile().isPresent() ? "drills" : "no_profile"), true);
            return;
        }
        CompoundTag kept = new CompoundTag();
        GreatArcs.save(shell.profile(), kept);
        kept.putDouble(REACH_TAG, shell.reach());
        stack.set(ModDataComponents.POCKET_PROFILE.get(), kept);
        player.displayClientMessage(words("copied", Math.round(shell.widest())), true);
        player.level().playSound(null, anchor.getBlockPos(), SoundEvents.CALCITE_PLACE, SoundSource.PLAYERS, 0.8F, 1.3F);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(ItemTooltipStyles.identity(shell(stack).map(shell -> words("tooltip.holds", Math.round(shell.widest()))).orElseGet(() -> words("is_empty"))));
    }
}
