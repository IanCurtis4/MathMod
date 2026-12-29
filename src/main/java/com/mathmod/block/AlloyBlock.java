package com.mathmod.block;

import com.mathmod.alloy.AlloyContent;
import com.mathmod.alloy.Sheet;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.tables.Ranges;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/** Nine ingots of an alloy. Strength is how hard it is to dig and to blow up, and an elastic one softens a fall. */
public class AlloyBlock extends BaseEntityBlock {
    public static final MapCodec<AlloyBlock> CODEC = simpleCodec(AlloyBlock::new);
    /** So many ticks of one use take a block with the hardness 1, with its right tool. */
    private static final float RIGHT_TOOL = 30.0F;
    private static final float WRONG_TOOL = 100.0F;

    public AlloyBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    private static Optional<Sheet> sheet(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof AlloyBlockEntity block ? block.content().map(AlloyContent::sheet) : Optional.empty();
    }

    private static float hardness(Sheet sheet) {
        return (float) Math.max(0.5D, sheet.strength() * Ranges.ALLOY_HARD.now());
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return sheet(level, pos).map(sheet -> player.getDigSpeed(state, pos) / hardness(sheet) / (player.hasCorrectToolForDrops(state, player.level(), pos) ? RIGHT_TOOL : WRONG_TOOL))
                .orElseGet(() -> super.getDestroyProgress(state, player, level, pos));
    }

    @Override
    public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        return sheet(level, pos).map(AlloyBlock::hardness).orElseGet(() -> super.getExplosionResistance(state, level, pos, explosion));
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float distance) {
        entity.causeFallDamage(distance, 1.0F - sheet(level, pos).map(sheet -> (float) sheet.elasticity()).orElse(0.0F), level.damageSources().fall());
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        ItemStack stack = super.getCloneItemStack(state, target, level, pos, player);
        if (level.getBlockEntity(pos) instanceof AlloyBlockEntity block) {
            block.content().ifPresent(content -> stack.set(ModDataComponents.ALLOY.get(), content));
        }
        return stack;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AlloyBlockEntity(pos, state);
    }
}
