package com.mathmod.item;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.great.GreatProfile;
import com.mathmod.great.Outline;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/** Finds the outline over an Anchor that a player with a compass or a ruler looks at. The game and the server ask for the same one. */
public final class GreatAim {
    /** Blocks from the eyes at which a circle can still be aimed. */
    private static final double FAR = 40.0D;

    private GreatAim() {
    }

    /**
     * @param instrument a compass gives a circle, or the tip of a drill over a triangle. Over a Ward or a Chamber a ruler puts the
     *                   corners of an outline, and then the compass bends its sides. Over a Ward a set square says how it moves
     * @param sneaking   to draw beside the axis, or to twist
     */
    public static Optional<GreatProfile> at(RuneAnchorBlockEntity middle, ItemStack instrument, Vec3 eyes, Vec3 look, boolean sneaking) {
        if (!(instrument.getItem() instanceof InstrumentItem item) || middle.great().isEmpty() && !middle.isChamber()) {
            return Optional.empty();
        }
        Vec3 from = eyes.subtract(middle.getBlockPos().getCenter());
        GreatProfile before = middle.profile().orElse(null);
        return switch (item.kind()) {
            case COMPASS -> middle.isDrill() ? GreatProfile.aimedTip(from.x, from.y, from.z, look.x, look.y, look.z, FAR)
                    : sneaking || before != null && before.outline().filter(Outline::waits).isPresent() ? GreatProfile.aimedRing(before, from.x, from.y, from.z, look.x, look.y, look.z, FAR)
                    : before != null && before.outline().isPresent() ? GreatProfile.aimedBend(before, from.x, from.y, from.z, look.x, look.y, look.z, FAR)
                    : GreatProfile.aimed(from.x, from.y, from.z, look.x, look.y, look.z, FAR);
            case RULER -> middle.isDrill() ? Optional.empty() : GreatProfile.aimedCorner(before, sneaking, from.x, from.y, from.z, look.x, look.y, look.z, FAR);
            case STRING, GEAR -> Optional.empty();
            case SET_SQUARE -> middle.isDrill() || middle.isChamber() || before == null ? Optional.empty() : GreatProfile.aimedMotion(before, sneaking, from.x, from.y, from.z, look.x, look.y, look.z, FAR);
        };
    }
}
