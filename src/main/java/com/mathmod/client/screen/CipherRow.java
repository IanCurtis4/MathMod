package com.mathmod.client.screen;

import com.mathmod.cipher.Cipher;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/** One Cipher in a list: its symbol and its name. */
final class CipherRow extends AbstractButton {
    private final Cipher cipher;
    private final boolean chosen;
    private final Runnable press;

    CipherRow(int x, int y, int width, int height, Cipher cipher, boolean chosen, Runnable press) {
        super(x, y, width, height, Component.literal(cipher.name()));
        this.cipher = cipher;
        this.chosen = chosen;
        this.press = press;
    }

    @Override
    public void onPress() {
        press.run();
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(getX(), getY(), getX() + width, getY() + height, chosen ? MathGuiTheme.SURFACE_SELECTED : isHoveredOrFocused() ? MathGuiTheme.SURFACE_RAISED : MathGuiTheme.SURFACE);
        CipherIcons.draw(graphics, cipher, getX() + 11, getY() + height / 2, 15);
        Font font = Minecraft.getInstance().font;
        String name = cipher.name();
        int room = width - 24;
        graphics.drawString(font, font.width(name) <= room ? name : font.plainSubstrByWidth(name, room - font.width("...")) + "...", getX() + 22, getY() + 7,
                chosen ? MathGuiTheme.TEAL : MathGuiTheme.IVORY, false);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
