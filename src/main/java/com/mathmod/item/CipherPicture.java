package com.mathmod.item;

import com.mathmod.cipher.Cipher;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

/** The symbol of the Cipher on a sheet, under its words. */
public record CipherPicture(Cipher cipher) implements TooltipComponent {
}
