package com.mathmod.scene;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Where a creature goes once it got a push, tick by tick, when it does nothing against it. The same steps as the game takes. */
public final class Flight {
    /** Five seconds. */
    private static final int MOST_TICKS = 100;
    private static final float IN_AIR = 0.91F;
    private static final double FALL = 0.98D;
    /** Slower than this, it stands still. */
    private static final double REST = 0.003D;

    private Flight() {
    }

    /**
     * @param start how fast it is right after the push, in blocks a tick
     * @return the places of its feet, from the one where it stands now to the one where it stops
     */
    public static List<Vec3> path(Level level, Entity entity, Vec3 start) {
        double gravity = entity.getGravity();
        AABB box = entity.getBoundingBox();
        Vec3 at = entity.position();
        Vec3 speed = start;
        boolean onGround = entity.onGround();
        List<Vec3> path = new ArrayList<>(List.of(at));
        for (int tick = 0; tick < MOST_TICKS && !wet(level, at); tick++) {
            BlockPos under = BlockPos.containing(at.x, at.y - 0.5D, at.z);
            float slows = onGround ? level.getBlockState(under).getFriction(level, under, entity) * IN_AIR : IN_AIR;
            Vec3 moved = Entity.collideBoundingBox(entity, speed, box, level, List.of());
            box = box.move(moved);
            at = at.add(moved);
            path.add(at);
            onGround = speed.y < 0.0D && moved.y > speed.y;
            speed = new Vec3(moved.x == speed.x ? speed.x * slows : 0.0D, ((moved.y == speed.y ? speed.y : 0.0D) - gravity) * FALL,
                    moved.z == speed.z ? speed.z * slows : 0.0D);
            if (onGround && speed.horizontalDistance() < REST) {
                break;
            }
        }
        return path;
    }

    private static boolean wet(Level level, Vec3 at) {
        return !level.getFluidState(BlockPos.containing(at)).isEmpty();
    }
}
