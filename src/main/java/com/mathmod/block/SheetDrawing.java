package com.mathmod.block;

import com.mathmod.drawing.Luck;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.NetworkReading;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.component.CustomData;

import java.util.Optional;

/** The copy of a drawing on a sheet. It is saved the same way as around an Anchor. */
public final class SheetDrawing {
    private static final String CHALK_TAG = "chalk";

    private SheetDrawing() {
    }

    public static CustomData save(ChalkDrawing drawing) {
        CompoundTag tag = new CompoundTag();
        tag.put(CHALK_TAG, AnchorDrawing.save(drawing));
        return CustomData.of(tag);
    }

    public static ChalkDrawing load(CustomData copy) {
        return AnchorDrawing.load(copy.copyTag().getList(CHALK_TAG, Tag.TAG_COMPOUND));
    }

    /** The radius of the circle that was copied with it, or 0. */
    static double until(CustomData copy) {
        return copy.isEmpty() ? 0.0D : NetworkReading.of(load(copy)).until();
    }

    /** How often it does that. */
    static Luck luck(CustomData copy) {
        return copy.isEmpty() ? Luck.NONE : NetworkReading.of(load(copy)).luck();
    }

    /** What the copy says. Empty for a blank sheet. */
    public static Optional<Errand> errand(CustomData copy) {
        return copy.isEmpty() ? Optional.empty()
                : NetworkReading.of(load(copy)).errands().stream().findFirst();
    }
}
