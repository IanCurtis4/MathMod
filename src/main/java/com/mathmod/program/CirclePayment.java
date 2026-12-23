package com.mathmod.program;

import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RemainderSettings;
import com.mathmod.block.WitnessPedestals;
import com.mathmod.kubejs.RuneMaterialDefinition;
import com.mathmod.runes.MathModRuneBootstrap;
import com.mathmod.runes.ProgramGraph;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Pays for a chalk circle with what lies around its Anchor: amethyst on the floor, or else Remainder from a Cistern. The
 * materials of the runes lie there too. A catalyst may also stand on a Witness Pedestal, and stays.
 */
public final class CirclePayment {
    private static final String KEY = "block.mathmod.rune_anchor.circle.";

    private CirclePayment() {
    }

    public static CirclePrice price(ProgramGraph graph) {
        MathModRuneBootstrap.bootstrap();
        return CirclePrice.of(graph, MathModRuneBootstrap.registry(), RemainderSettings.current().amethystPrice());
    }

    /** The amethyst that pays it, when there is no Cistern. */
    public static int amethyst(CirclePrice price) {
        return price.amethyst(RemainderSettings.current().amethystPrice());
    }

    /** Takes all of the price, or nothing. */
    static ProgramExecutionResult take(ServerLevel level, BlockPos anchor, CirclePrice price) {
        List<ItemEntity> near = near(level, anchor);
        for (Map.Entry<String, Integer> material : price.materials().entrySet()) {
            if (count(near, material.getKey()) < material.getValue()
                    && (spent(material.getKey()) || !WitnessPedestals.hold(level, anchor, material.getKey(), material.getValue()))) {
                return ProgramExecutionResult.failure(KEY + "missing_material", ProgramMessageComponents.selectors(Map.ofEntries(material)));
            }
        }
        String offering = AnchorPresetConfig.sacrificeSelector();
        int shards = amethyst(price);
        String paid;
        if (count(near, offering) >= shards) {
            take(near, offering, shards);
            paid = "executed_amethyst";
        } else if (ItemSelectors.matches(new ItemStack(Items.AMETHYST_SHARD), offering) && RemainderCisternBlockEntity
                .nearest(level, anchor, null, cistern -> cistern.amount() >= price.points())
                .filter(cistern -> cistern.take(price.points())).isPresent()) {
            paid = "executed_remainder";
        } else {
            return ProgramExecutionResult.failure(KEY + "missing_payment", shards, price.points());
        }
        price.materials().forEach((selector, units) -> {
            if (spent(selector)) {
                take(near, selector, units);
            }
        });
        return new ProgramExecutionResult(true, KEY + paid,
                List.of(paid.equals("executed_amethyst") ? shards : price.points()), Map.of(), Map.of());
    }

    private static List<ItemEntity> near(ServerLevel level, BlockPos anchor) {
        Vec3 center = Vec3.atCenterOf(anchor);
        double size = 2.0D * AnchorPresetConfig.sacrificeRadius();
        return level.getEntitiesOfClass(ItemEntity.class, AABB.ofSize(center, size, size, size), entity -> !entity.isRemoved()).stream()
                .sorted(Comparator.comparingDouble(entity -> entity.distanceToSqr(center)))
                .toList();
    }

    private static boolean spent(String selector) {
        return ProgramResources.materialForSelector(selector).map(RuneMaterialDefinition::consumed).orElse(true);
    }

    private static int count(List<ItemEntity> near, String selector) {
        return near.stream().map(ItemEntity::getItem).filter(stack -> ItemSelectors.matches(stack, selector)).mapToInt(ItemStack::getCount).sum();
    }

    private static void take(List<ItemEntity> near, String selector, int units) {
        int left = units;
        for (ItemEntity entity : near) {
            ItemStack stack = entity.getItem();
            if (left > 0 && ItemSelectors.matches(stack, selector)) {
                int taken = Math.min(left, stack.getCount());
                left -= taken;
                // A new stack, because clients are only told about one that is another object.
                entity.setItem(stack.copyWithCount(stack.getCount() - taken));
                if (entity.getItem().isEmpty()) {
                    entity.discard();
                }
            }
        }
    }
}
