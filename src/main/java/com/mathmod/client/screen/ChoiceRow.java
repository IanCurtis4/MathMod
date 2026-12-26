package com.mathmod.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;

/** One of a few things to choose from: its name, and one line that says what it does. */
final class ChoiceRow extends AbstractButton {
    static final int HEIGHT = 22;
    private final Component about;
    private final Runnable press;
    private final BooleanSupplier selected;

    ChoiceRow(int x, int y, int width, Component name, Component about, BooleanSupplier selected, Runnable press) {
        super(x, y, width, HEIGHT, name);
        this.about = about;
        this.selected = selected;
        this.press = press;
    }

    @Override
    public void onPress() {
        press.run();
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean on = selected.getAsBoolean();
        MathGuiTheme.fillChamfered(graphics, getX(), getY() + 1, width, HEIGHT - 2,
                on ? MathGuiTheme.SURFACE_SELECTED : isHoveredOrFocused() ? MathGuiTheme.SURFACE_RAISED : MathGuiTheme.SURFACE);
        if (on || isHoveredOrFocused()) {
            MathGuiTheme.outlineChamfered(graphics, getX(), getY() + 1, width, HEIGHT - 2, on ? MathGuiTheme.TEAL : MathGuiTheme.GOLD);
        }
        Font font = Minecraft.getInstance().font;
        graphics.drawString(font, getMessage(), getX() + 5, getY() + 3, on ? MathGuiTheme.TEAL : MathGuiTheme.IVORY, false);
        graphics.drawString(font, about, getX() + 5, getY() + 12, MathGuiTheme.MUTED, false);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
        output.add(NarratedElementType.HINT, about);
    }
}
