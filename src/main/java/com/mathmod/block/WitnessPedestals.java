package com.mathmod.block;

import com.mathmod.alloy.Alloys;
import com.mathmod.dimension.DimensionConstantsServices;
import com.mathmod.dimension.RangeEnvelope;
import com.mathmod.kubejs.RuneMaterialDefinition;
import com.mathmod.program.ItemSelectors;
import com.mathmod.program.ProgramResources;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Finds the Witness Pedestals that serve a caster (E4.2). A pedestal serves whoever stands within
 * reach of it while a Demonstration Table or a Rune Anchor is within reach of the pedestal. Works on
 * both sides, never loads a chunk, and looks only at the block entities of the chunks around.
 */
public final class WitnessPedestals {
    private WitnessPedestals() {
    }

    /** Blocks on each axis, the same distance as between an Anchor and its Cistern. */
    public static int reach(Level level) {
        return (int) DimensionConstantsServices.forLevel(level).limit(RangeEnvelope.CISTERN);
    }

    /** The catalyst this item is, if a proof keeps it instead of spending it. */
    public static Optional<RuneMaterialDefinition> catalyst(ItemStack stack) {
        // An ingot that has enough of a catalyst in it is one, for as long as its strength lets it.
        List<Item> within = stack.is(ModItems.ALLOY_INGOT.get()) ? Alloys.main(stack) : List.of();
        return within.isEmpty() ? plain(stack) : within.stream().flatMap(item -> plain(new ItemStack(item)).stream()).findFirst();
    }

    private static Optional<RuneMaterialDefinition> plain(ItemStack stack) {
        return ProgramResources.materialsMatching(stack).stream().filter(material -> !material.consumed()).findFirst();
    }

    /** Units on the pedestals that serve this caster, by material id. */
    public static Map<String, Integer> catalysts(Entity caster) {
        Map<String, Integer> units = new LinkedHashMap<>();
        for (WitnessPedestalBlockEntity pedestal : serving(caster)) {
            catalyst(pedestal.item()).ifPresent(material -> units.merge(material.id(), pedestal.item().getCount(), Integer::sum));
        }
        return units;
    }

    /** Takes worn out units off the pedestals. May return fewer than asked. */
    public static List<Take> take(Entity caster, String materialId, int units) {
        List<Take> takes = new ArrayList<>();
        for (WitnessPedestalBlockEntity pedestal : serving(caster)) {
            if (takes.size() == units) {
                break;
            }
            if (catalyst(pedestal.item()).filter(material -> material.id().equals(materialId)).isPresent()) {
                ItemStack left = Alloys.worn(pedestal.item());
                takes.add(new Take(pedestal, pedestal.item(), left));
                pedestal.setItem(left);
            }
        }
        return takes;
    }

    /** True when the pedestals within reach of an Anchor hold that much of an item. It stays there. */
    public static boolean hold(Level level, BlockPos anchor, String selector, int units) {
        return serving(level, anchor).stream()
                .map(WitnessPedestalBlockEntity::item)
                .filter(stack -> ItemSelectors.matches(stack, selector))
                .mapToInt(ItemStack::getCount).sum() >= units;
    }

    public static boolean hasPlace(Level level, BlockPos pedestal) {
        int reach = reach(level);
        for (BlockPos pos : BlockPos.betweenClosed(pedestal.offset(-reach, -reach, -reach), pedestal.offset(reach, reach, reach))) {
            if (level.isLoaded(pos)) {
                BlockState state = level.getBlockState(pos);
                if (state.is(ModBlocks.DEMONSTRATION_TABLE.get()) || state.is(ModBlocks.RUNE_ANCHOR.get())) {
                    return true;
                }
            }
        }
        return false;
    }

    private static List<WitnessPedestalBlockEntity> serving(Entity caster) {
        return serving(caster.level(), caster.blockPosition());
    }

    private static List<WitnessPedestalBlockEntity> serving(Level level, BlockPos center) {
        int reach = reach(level);
        List<WitnessPedestalBlockEntity> serving = new ArrayList<>();
        for (int x = SectionPos.blockToSectionCoord(center.getX() - reach); x <= SectionPos.blockToSectionCoord(center.getX() + reach); x++) {
            for (int z = SectionPos.blockToSectionCoord(center.getZ() - reach); z <= SectionPos.blockToSectionCoord(center.getZ() + reach); z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity entity : chunk.getBlockEntities().values()) {
                    if (entity instanceof WitnessPedestalBlockEntity pedestal && !pedestal.item().isEmpty()
                            && within(center, pedestal.getBlockPos(), reach) && hasPlace(level, pedestal.getBlockPos())) {
                        serving.add(pedestal);
                    }
                }
            }
        }
        serving.sort(java.util.Comparator.comparingDouble(pedestal -> pedestal.getBlockPos().distSqr(center)));
        return serving;
    }

    private static boolean within(BlockPos center, BlockPos pos, int reach) {
        return Math.abs(pos.getX() - center.getX()) <= reach
                && Math.abs(pos.getY() - center.getY()) <= reach
                && Math.abs(pos.getZ() - center.getZ()) <= reach;
    }

    /**
     * A worn out unit held back until the cast ends.
     *
     * @param left what stands there meanwhile, for one that outlives this
     */
    public record Take(WitnessPedestalBlockEntity pedestal, ItemStack item, ItemStack left) {
        public void settle() {
            Level level = pedestal.getLevel();
            if (level != null) {
                level.playSound(null, pedestal.getBlockPos(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.BLOCKS, 1.0F, 0.8F);
            }
        }

        public void restore(Player player) {
            if (!pedestal.isRemoved() && ItemStack.matches(pedestal.item(), left)) {
                pedestal.setItem(item);
            } else if (left.isEmpty()) {
                player.getInventory().placeItemBackInInventory(item);
            }
        }
    }
}
