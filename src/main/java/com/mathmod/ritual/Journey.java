package com.mathmod.ritual;

import com.mathmod.figure.ChalkTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/** What the rituals that carry a player far away have in common. */
public final class Journey {
    private Journey() {
    }

    static void carry(ServerLevel level, ServerPlayer player, Vec3 to) {
        Vec3 from = player.position();
        flash(level, from);
        player.teleportTo(level, to.x, to.y, to.z, player.getYRot(), player.getXRot());
        player.resetFallDistance();
        // A trigger under the feet of the traveler would send them back at once.
        ChalkTrigger.arrive(level, player);
        flash(level, to);
    }

    private static void flash(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.PORTAL, at.x, at.y + 1.0D, at.z, 32, 0.25D, 0.45D, 0.25D, 0.05D);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 0.8F, 1.0F);
    }

    /** Where the player stands on this block, if nothing there does harm. */
    static Optional<Vec3> safe(ServerLevel level, ServerPlayer player, BlockPos pos) {
        return Optional.ofNullable(DismountHelper.findSafeDismountLocation(EntityType.PLAYER, level, pos, true))
                .filter(place -> fits(level, player, place));
    }

    static boolean fits(ServerLevel level, ServerPlayer player, Vec3 place) {
        AABB body = player.getDimensions(player.getPose()).makeBoundingBox(place);
        return level.noCollision(player, body)
                && BlockPos.betweenClosedStream(body.deflate(1.0E-7D)).noneMatch(pos -> level.getFluidState(pos).is(FluidTags.LAVA));
    }

    /** "96 to the northeast" */
    public static Component way(double east, double south, long distance) {
        return Component.translatable(Ritual.TRIANGULATION.key() + "way." + Winds.of(east, south), distance);
    }
}
