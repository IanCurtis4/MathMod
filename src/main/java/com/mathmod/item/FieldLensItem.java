package com.mathmod.item;

import com.mathmod.errand.Orders;
import com.mathmod.network.LensPayload;
import com.mathmod.tables.Ranges;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** While somebody looks through it, small arrows in the air show where order grows. Only that player sees them. */
public class FieldLensItem extends LearnedItem {
    private static final int PAUSE = 20;

    public FieldLensItem(Properties properties) {
        super("isolate", properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        if (user instanceof ServerPlayer player && !HeldButton.repeats(player) && !refuses(player)) {
            Orders here = Orders.at(player.serverLevel(), player.blockPosition());
            player.sendSystemMessage(words("here", here.degree(), here.why()));
        }
        return InteractionResultHolder.sidedSuccess(user.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        if (holder instanceof ServerPlayer player && (player.tickCount + player.getId()) % PAUSE == 0
                && (player.getMainHandItem() == stack || player.getOffhandItem() == stack) && isLearned(player)) {
            show(player);
        }
    }

    private static void show(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        PacketDistributor.sendToPlayer(player, new LensPayload(Orders.arrows(level, player.blockPosition().above(), Ranges.LENS.count(), Ranges.LENS_STEP.count()).stream()
                .filter(arrow -> !level.getBlockState(BlockPos.containing(arrow.from())).isSuffocating(level, BlockPos.containing(arrow.from()))).toList()));
    }
}
