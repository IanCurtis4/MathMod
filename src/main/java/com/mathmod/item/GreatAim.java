package com.mathmod.item;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.great.GreatProfile;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/** Finds the circle over a great figure that a player with a compass looks at. The game and the server ask for the same one. */
public final class GreatAim {
    /** Blocks from the eyes at which a circle can still be aimed. */
    private static final double FAR = 40.0D;

    private GreatAim() {
    }

    public static Optional<GreatProfile> at(RuneAnchorBlockEntity middle, Vec3 eyes, Vec3 look) {
        Vec3 from = eyes.subtract(middle.getBlockPos().getCenter());
        return GreatProfile.aimed(from.x, from.y, from.z, look.x, look.y, look.z, FAR);
    }
}
