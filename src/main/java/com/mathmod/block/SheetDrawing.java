package com.mathmod.block;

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

    static ChalkDrawing load(CustomData copy) {
        return AnchorDrawing.load(copy.copyTag().getList(CHALK_TAG, Tag.TAG_COMPOUND));
    }

    /** What the copy says. Empty for a blank sheet. */
    public static Optional<Errand> errand(CustomData copy) {
        return copy.isEmpty() ? Optional.empty()
                : NetworkReading.of(load(copy)).errands().stream().findFirst();
    }
}
