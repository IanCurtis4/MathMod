package com.mathmod.item;

import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Fall;
import com.mathmod.drawing.Sign;
import com.mathmod.errand.Falls;
import com.mathmod.figure.AnchorCircle;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.tables.Ranges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Goes from one place to another, and tells what would fall between them, as a line of chalk there would. */
public class CordItem extends LearnedItem {
    public CordItem(Properties properties) {
        super("node", properties);
    }

    public static Sign scale(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.CORD_READS_ORDER.get(), false) ? Sign.ORDER : Sign.HEAT;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() == null) {
            return InteractionResult.FAIL;
        }
        if (context.getPlayer() instanceof ServerPlayer player && !HeldButton.repeats(player) && !refuses(player)) {
            if (player.isSecondaryUseActive()) {
                turn(player, context.getItemInHand());
            } else {
                BlockPos clicked = context.getClickedPos();
                // Chalk would lie beside a block, or where something flat is.
                boolean flat = context.getLevel().getBlockState(clicked).getCollisionShape(context.getLevel(), clicked).isEmpty();
                lay(player, context.getItemInHand(), flat ? clicked : clicked.relative(context.getClickedFace()));
            }
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (!user.isSecondaryUseActive()) {
            return InteractionResultHolder.pass(stack);
        }
        if (user instanceof ServerPlayer player && !HeldButton.repeats(player) && !refuses(player)) {
            turn(player, stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private void turn(ServerPlayer player, ItemStack stack) {
        stack.set(ModDataComponents.CORD_READS_ORDER.get(), scale(stack) == Sign.HEAT);
        player.displayClientMessage(words("scale", AnchorCircle.name(scale(stack))), true);
    }

    private void lay(ServerPlayer player, ItemStack stack, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        GlobalPos first = stack.get(ModDataComponents.CORD_END.get());
        level.sendParticles(player, ParticleTypes.END_ROD, true, pos.getX() + 0.5D, pos.getY() + 0.4D, pos.getZ() + 0.5D, 12, 0.05D, 0.25D, 0.05D, 0.0D);
        level.playSound(null, pos, SoundEvents.LEASH_KNOT_PLACE, SoundSource.PLAYERS, 0.6F, first == null ? 1.0F : 1.3F);
        if (first == null || first.dimension() != level.dimension() || !level.isLoaded(first.pos())) {
            stack.set(ModDataComponents.CORD_END.get(), GlobalPos.of(level.dimension(), pos));
            Falls.End end = Falls.at(level, scale(stack), pos.getCenter());
            player.sendSystemMessage(words("first", AnchorCircle.name(scale(stack)), end.degree(), AnchorCircle.said(end)));
            return;
        }
        if (Math.sqrt(first.pos().distSqr(pos)) > Ranges.CORD.count()) {
            player.sendSystemMessage(words("too_far", Ranges.CORD.count()));
            return;
        }
        stack.remove(ModDataComponents.CORD_END.get());
        measure(level, scale(stack), first.pos(), pos).forEach(player::sendSystemMessage);
    }

    /** What the cord tells between two places. */
    public List<Component> measure(ServerLevel level, Sign scale, BlockPos one, BlockPos other) {
        Vec3 from = one.getCenter();
        Vec3 to = other.getCenter();
        Falls falls = Falls.between(level, scale, from, to);
        Fall fall = falls.fall();
        // A line lies flat, and both of its ends are in the reach of one Anchor.
        boolean fits = one.getY() == other.getY() && from.distanceTo(to) <= 2.0D * ChalkDrawing.REACH;
        return List.of(words("falls", AnchorCircle.name(scale), falls.high().degree(), AnchorCircle.said(falls.high()), falls.low().degree(), AnchorCircle.said(falls.low()), fall.percent()),
                !fits ? words("no_line") : fall.support() == 0 ? words("no_support", Ranges.FALL_ONE.count()) : words("support", fall.support()));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(ItemTooltipStyles.identity(words("scale", AnchorCircle.name(scale(stack)))));
    }
}
