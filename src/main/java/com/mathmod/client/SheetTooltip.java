package com.mathmod.client;

import com.mathmod.MathMod;
import com.mathmod.alloy.AlloyWords;
import com.mathmod.client.screen.MathGuiTheme;
import com.mathmod.registry.ModItems;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** With Shift, an item that can melt says what its material is like. */
@EventBusSubscriber(modid = MathMod.MOD_ID, value = Dist.CLIENT)
public final class SheetTooltip {
    private SheetTooltip() {
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        if (event.getEntity() != null && Screen.hasShiftDown()) {
            AlloyWords.sheetOf(event.getItemStack()).ifPresent(sheet -> {
                AlloyWords.sheet(sheet).forEach(line -> event.getToolTip().add(MathGuiTheme.tooltipSecondary(line.copy())));
                if (event.getItemStack().is(ModItems.ALLOY_INGOT.get())) {
                    AlloyWords.tool(sheet).forEach(line -> event.getToolTip().add(MathGuiTheme.tooltipSecondary(line.copy())));
                }
            });
        }
    }
}
