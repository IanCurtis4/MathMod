package com.mathmod.client;

import com.mathmod.item.LearnedItem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.Optional;

/** What the player of this client still has to compare before an instrument works. */
public final class LearnedWords {
    private LearnedWords() {
    }

    public static Optional<Component> lacking(LearnedItem item) {
        var player = Minecraft.getInstance().player;
        return player == null || item.isLearned(player) ? Optional.empty()
                : Optional.of(Component.translatable("item.mathmod.learned.tooltip").withStyle(ChatFormatting.GOLD));
    }
}
