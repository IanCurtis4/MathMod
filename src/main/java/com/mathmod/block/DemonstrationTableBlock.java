package com.mathmod.block;

import com.mathmod.item.ProgrammedTalismanItem;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import com.mathmod.runes.RuneTier;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Opens the Proof Desk for a held talisman. Proofs above tier I can only be inscribed here. */
public class DemonstrationTableBlock extends Block {
    public static final MapCodec<DemonstrationTableBlock> CODEC = simpleCodec(DemonstrationTableBlock::new);

    public DemonstrationTableBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<DemonstrationTableBlock> codec() {
        return CODEC;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            for (InteractionHand hand : InteractionHand.values()) {
                if (player.getItemInHand(hand).is(ModItems.PROGRAMMED_TALISMAN.get())) {
                    ProgrammedTalismanItem.openProgrammer(serverPlayer, hand, pos);
                    return InteractionResult.CONSUME;
                }
            }
            player.displayClientMessage(Component.translatable("block.mathmod.demonstration_table.needs_talisman"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * The highest tier this table can inscribe. Every table reaches tier IV until structures (plan step E6)
     * decide the level from the blocks around it.
     */
    public static RuneTier supportedTier(Level level, BlockPos pos) {
        return RuneTier.METAMAGICAL;
    }

    /** True while the table is still there and the player can reach it. */
    public static boolean inReach(Player player, BlockPos pos) {
        return player.level().getBlockState(pos).is(ModBlocks.DEMONSTRATION_TABLE.get())
                && player.canInteractWithBlock(pos, 4.0D);
    }
}
