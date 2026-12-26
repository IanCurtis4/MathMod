package com.mathmod.place;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** A value in words. */
public final class PlaceWords {
    private static final String KEY = "place_value.mathmod.";

    private PlaceWords() {
    }

    /** "casa : Ponto (124, 71, -38)" */
    public static Component told(PlaceValue value) {
        return Component.translatable(KEY + "told", value.name(), Component.translatable(PlaceTypes.translationKey(value.type())), held(value));
    }

    public static Component held(PlaceValue value) {
        return switch (value.held()) {
            case PlaceValue.Point point -> numbers(point.at());
        };
    }

    public static Component numbers(BlockPos at) {
        return Component.translatable(KEY + "numbers", at.getX(), at.getY(), at.getZ());
    }
}
