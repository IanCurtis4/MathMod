package com.mathmod.client;

import com.mathmod.MathMod;
import com.mathmod.client.screen.GuideScreen;
import com.mathmod.client.screen.MathGuiTheme;
import com.mathmod.guide.Lesson;
import com.mathmod.guide.Lessons;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import com.mojang.blaze3d.platform.InputConstants;

import java.util.Optional;

/** The key that opens the lesson of an item under the pointer. */
@EventBusSubscriber(modid = MathMod.MOD_ID, value = Dist.CLIENT)
public final class GuideKeys {
    public static final KeyMapping OPEN = new KeyMapping("key.mathmod.guide", KeyConflictContext.GUI, InputConstants.Type.KEYSYM,
            InputConstants.KEY_W, "key.categories.mathmod");

    private GuideKeys() {
    }

    private static Optional<Lesson> lesson(ItemStack stack) {
        ResourceLocation name = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return stack.isEmpty() || !name.getNamespace().equals(MathMod.MOD_ID) ? Optional.empty() : Lessons.about(name.getPath());
    }

    /** After the screen, so that a letter that is written somewhere stays a letter. */
    @SubscribeEvent
    public static void keyPressed(ScreenEvent.KeyPressed.Post event) {
        if (event.getScreen() instanceof AbstractContainerScreen<?> screen && screen.getSlotUnderMouse() != null
                && OPEN.isActiveAndMatches(InputConstants.getKey(event.getKeyCode(), event.getScanCode()))) {
            lesson(screen.getSlotUnderMouse().getItem()).ifPresent(lesson -> {
                GuideScreen.open(lesson);
                event.setCanceled(true);
            });
        }
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        // Without a player, the game only collects words to search for.
        if (event.getEntity() != null && !OPEN.isUnbound()) {
            lesson(event.getItemStack()).ifPresent(lesson -> event.getToolTip().add(
                    MathGuiTheme.tooltipSecondary(Component.translatable("guide.mathmod.screen.item", OPEN.getTranslatedKeyMessage()))));
        }
    }
}
