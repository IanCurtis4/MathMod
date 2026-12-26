package com.mathmod.item;

import com.mathmod.registry.ModDataComponents;
import net.minecraft.world.item.ItemStack;

/** The theorem that chalk carried in older worlds. Nothing reads it now, and it would keep that chalk from stacking with new chalk. */
final class ChalkPresetStorage {
    private ChalkPresetStorage() {
    }

    static void forget(ItemStack stack) {
        if (stack.has(ModDataComponents.CHALK_PRESET.get())) {
            stack.remove(ModDataComponents.CHALK_PRESET.get());
        }
    }
}
