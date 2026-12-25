package com.mathmod.block;

import com.mathmod.item.ProgrammedTalismanItem;
import com.mathmod.library.RitualLibrary;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import com.mathmod.runes.RuneTier;
import com.mathmod.scene.RitualScenes;
import com.mathmod.structure.StructureReport;
import com.mathmod.structure.StructureScan;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Opens the Proof Desk for a held talisman. Proofs above tier I can only be inscribed here, and those above tier II only
 * with an altar around the table. An empty hand asks what the altar still needs, and sneaking opens the library of the rituals
 * around the player.
 */
public class DemonstrationTableBlock extends Block {
    public static final MapCodec<DemonstrationTableBlock> CODEC = simpleCodec(DemonstrationTableBlock::new);
    /** The highest tier that a table inscribes with nothing around it. */
    public static final RuneTier BARE = RuneTier.REFINED;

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
            if (player.isSecondaryUseActive()) {
                if (!RitualScenes.openLibrary(serverPlayer)) {
                    player.displayClientMessage(Component.translatable("screen.mathmod.library.nothing_near", RitualLibrary.REACH), true);
                }
                return InteractionResult.CONSUME;
            }
            for (InteractionHand hand : InteractionHand.values()) {
                if (player.getItemInHand(hand).is(ModItems.PROGRAMMED_TALISMAN.get())) {
                    ProgrammedTalismanItem.openProgrammer(serverPlayer, hand, pos);
                    return InteractionResult.CONSUME;
                }
            }
            if (player.getMainHandItem().isEmpty()) {
                StructureScan.Reading reading = StructureScan.read(serverPlayer.serverLevel(), pos);
                StructureReport.send(serverPlayer, pos, tier(reading), reading);
            } else {
                player.displayClientMessage(Component.translatable("block.mathmod.demonstration_table.needs_talisman"), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** The highest tier that this table can inscribe, from the blocks around it. */
    public static RuneTier supportedTier(ServerLevel level, BlockPos pos) {
        return tier(StructureScan.read(level, pos));
    }

    private static RuneTier tier(StructureScan.Reading reading) {
        return reading.level().map(rule -> RuneTier.byLevel(Math.max(rule.level(), BARE.level()))).orElse(BARE);
    }

    /** True while the table is still there and the player can reach it. */
    public static boolean inReach(Player player, BlockPos pos) {
        return player.level().getBlockState(pos).is(ModBlocks.DEMONSTRATION_TABLE.get())
                && player.canInteractWithBlock(pos, 4.0D);
    }
}
