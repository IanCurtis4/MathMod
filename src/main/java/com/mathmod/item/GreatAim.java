package com.mathmod.item;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.great.GreatProfile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/** Finds the outline over an Anchor that a player with a compass or a ruler looks at. The game and the server ask for the same one. */
public final class GreatAim {
    /** Blocks from the eyes at which a circle can still be aimed. */
    private static final double FAR = 40.0D;

    private GreatAim() {
    }

    /** @param instrument a compass gives a circle, or the tip of a drill over a triangle, and over a Chamber a ruler gives a rectangle */
    public static Optional<GreatProfile> at(RuneAnchorBlockEntity middle, ItemStack instrument, Vec3 eyes, Vec3 look) {
        if (!(instrument.getItem() instanceof InstrumentItem item) || middle.great().isEmpty() && !middle.isChamber()) {
            return Optional.empty();
        }
        Vec3 from = eyes.subtract(middle.getBlockPos().getCenter());
        return switch (item.kind()) {
            case COMPASS -> middle.isDrill() ? GreatProfile.aimedTip(from.x, from.y, from.z, look.x, look.y, look.z, FAR) : GreatProfile.aimed(from.x, from.y, from.z, look.x, look.y, look.z, FAR);
            case RULER -> middle.isChamber() ? GreatProfile.aimedBox(from.x, from.y, from.z, look.x, look.y, look.z, FAR) : Optional.empty();
            case SET_SQUARE -> Optional.empty();
        };
    }
}
