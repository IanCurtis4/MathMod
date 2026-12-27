package com.mathmod.terrain;

import com.mathmod.MathMod;
import com.mathmod.errand.Carrier;
import com.mathmod.tables.Ranges;
import com.mathmod.terrain.TerrainRefusal.Why;
import com.mathmod.terrain.TerrainWork.Plan;
import com.mathmod.terrain.TerrainWork.Receipt;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * P14-B, experimental: takes one block and puts what it gives into a store, both or neither. Nothing is ever thrown on the
 * floor. A block gives what it would give to an iron tool without enchantments, and other mods may change that as usual.
 */
public final class Harvest {
    private static final List<Item> TOOLS = List.of(Items.IRON_PICKAXE, Items.IRON_SHOVEL, Items.IRON_AXE);

    /** What the blocks gave. */
    private record Gift(List<ItemStack> items, int experience) {
    }

    private Harvest() {
    }

    /** The best iron tool for a block, or empty when iron would break it and get nothing. */
    private static Optional<ItemStack> tool(BlockState state) {
        Optional<ItemStack> right = TOOLS.stream().map(ItemStack::new).filter(tool -> tool.isCorrectToolForDrops(state)).findFirst();
        return right.isPresent() || state.requiresCorrectToolForDrops() ? right : Optional.of(new ItemStack(TOOLS.getFirst()));
    }

    /** True for a block that somebody could see from some side. */
    public static boolean shows(ServerLevel level, BlockPos pos) {
        return TerrainRules.seen(level, pos);
    }

    /** True for a block that magic may leave in a place, which is as simple as one that it may take. */
    public static boolean leaves(ServerLevel level, BlockPos pos, BlockState state) {
        return !state.isAir() && TerrainRules.block(level, pos, state, Ranges.CARVED_HARDNESS.now()).isEmpty();
    }

    /** Looks at one place. Air is {@link Why#NOTHING}. */
    static Plan plan(ServerLevel level, ServerPlayer player, BlockPos pos, double hardest) {
        return plan(level, player, pos, hardest, Blocks.AIR.defaultBlockState());
    }

    /** @param after what stands there afterwards. Where it stands already there is {@link Why#NOTHING} to do */
    static Plan plan(ServerLevel level, ServerPlayer player, BlockPos pos, double hardest, BlockState after) {
        Plan plan = TerrainWork.plan(level, player, List.of(pos), after, hardest);
        return plan.refusal().isEmpty() && tool(plan.changes().getFirst().before()).isEmpty()
                ? Plan.refused(TerrainRules.about(Why.TOO_HARD, level, pos, plan.changes().getFirst().before())) : plan;
    }

    /** @param chest the place of the store, to name it when it is full */
    static Receipt take(ServerLevel level, ServerPlayer player, Plan plan, List<IItemHandler> store, BlockPos chest) {
        return take(level, player, plan, store, TerrainRefusal.at(Why.FULL, chest), ItemStack.EMPTY, null);
    }

    /**
     * @param plan   one block, from {@link #plan}
     * @param store  where the items go
     * @param full   what to say when they do not fit
     * @param filler what the plan leaves there. One of it comes out of the store. Empty for a hole
     * @param left   {@code null} for a harvest. Otherwise the block became what the plan leaves there, and gives only this
     */
    static Receipt take(ServerLevel level, ServerPlayer player, Plan plan, List<IItemHandler> store, TerrainRefusal full, ItemStack filler,
                        @Nullable ItemStack left) {
        if (plan.refusal().isPresent()) {
            return Receipt.refused(plan.refusal().get());
        }
        BlockChange change = plan.changes().getFirst();
        ItemStack tool = tool(change.before()).orElseThrow();
        Gift[] got = new Gift[1];
        Receipt receipt = TerrainWork.commit(level, player, plan, TerrainWork.WORLD, () -> {
            got[0] = left == null ? gift(level, player, change, tool) : new Gift(left.isEmpty() ? List.of() : List.of(left.copy()), 0);
            if (got[0] == null) {
                return Optional.of(TerrainRefusal.at(Why.CHANGED, change.pos()));
            }
            // It goes out first, because it may leave the room that the harvest needs.
            ItemStack out = filler.isEmpty() ? ItemStack.EMPTY : Carrier.take(store, filler, 1);
            if (out.isEmpty() && !filler.isEmpty()) {
                return Optional.of(noFiller(filler, change.pos()));
            }
            if (stored(store, got[0].items())) {
                return Optional.empty();
            }
            Carrier.put(store, out);
            return Optional.of(full);
        });
        if (receipt.done() && left == null) {
            // Silverfish still come out of their stone. Experience has no floor to lie on, so it goes to who asked for the work.
            change.before().spawnAfterBreak(level, change.pos(), tool, false);
            if (got[0].experience() > 0) {
                player.giveExperiencePoints(got[0].experience());
            }
        }
        return receipt;
    }

    static TerrainRefusal noFiller(ItemStack filler, BlockPos pos) {
        return new TerrainRefusal(Why.NO_FILLER, pos.immutable(), filler.getHoverName(), true);
    }

    /** What the game and other mods say that the block gives, or {@code null} when one of them failed. */
    private static Gift gift(ServerLevel level, ServerPlayer player, BlockChange change, ItemStack tool) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS)) {
            return new Gift(List.of(), 0);
        }
        BlockPos pos = change.pos();
        try {
            List<ItemEntity> drops = new ArrayList<>();
            for (ItemStack stack : Block.getDrops(change.before(), level, pos, null, player, tool)) {
                if (!stack.isEmpty()) {
                    drops.add(new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, stack));
                }
            }
            BlockDropsEvent event = NeoForge.EVENT_BUS.post(new BlockDropsEvent(level, pos, change.before(), null, drops, player, tool));
            return event.isCanceled() ? new Gift(List.of(), 0)
                    : new Gift(event.getDrops().stream().map(ItemEntity::getItem).filter(stack -> !stack.isEmpty()).map(ItemStack::copy).toList(),
                    event.getDroppedExperience());
        } catch (RuntimeException exception) {
            MathMod.LOGGER.warn("What {} at {} gives could not be told", change.before(), pos, exception);
            return null;
        }
    }

    /** Puts in all of the items or none. */
    private static boolean stored(List<IItemHandler> store, List<ItemStack> items) {
        List<ItemStack> in = new ArrayList<>();
        for (ItemStack stack : items) {
            int left = Carrier.put(store, stack).getCount();
            in.add(stack.copyWithCount(stack.getCount() - left));
            if (left > 0) {
                in.stream().filter(part -> !part.isEmpty()).forEach(part -> Carrier.take(store, part, part.getCount()));
                return false;
            }
        }
        return true;
    }
}
