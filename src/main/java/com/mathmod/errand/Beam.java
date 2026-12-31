package com.mathmod.errand;

import com.mathmod.MathMod;
import com.mathmod.block.RitualSheetBlock;
import com.mathmod.dimension.DimensionConstantsServices;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.Spot;
import com.mathmod.errand.ErrandReport.State;
import com.mathmod.runes.RuneAspect;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Energy that goes straight ahead, along the line that says it, or out of the face of a sheet. It passes through glass, and amethyst
 * turns it to the right. It burns the first creature in its way or heats a furnace at its end, and never changes a block.
 * Players and animals that belong to somebody are not touched, and it goes on behind them.
 */
final class Beam {
    static final TagKey<Block> PASSES = TagKey.create(Registries.BLOCK, MathMod.id("beam_passes"));
    static final TagKey<Block> TURNS = TagKey.create(Registries.BLOCK, MathMod.id("beam_turns"));
    private static final DustParticleOptions LIGHT = new DustParticleOptions(new Vector3f(1.0F, 0.78F, 0.35F), 0.7F);
    private static final double PARTICLES_PER_BLOCK = 2.0D;
    private static final int HEALTH_PER_HEART = 2;

    /** @param points where it starts, each place where it turns, and where it ends */
    record Path(List<Vec3> points, LivingEntity creature, AbstractFurnaceBlockEntity furnace) {
    }

    private Beam() {
    }

    static ErrandReport run(ServerLevel level, BlockPos pos, Errand errand, boolean sheet, ItemStore store) {
        Path path = path(level, pos, errand, sheet);
        List<Vessel> batteries = store.vessels(level, Substance.SPARK);
        int has = (int) Math.min(Integer.MAX_VALUE, Pourer.count(batteries, any -> true));
        if (has <= 0) {
            return ErrandReport.of(State.NO_POWER);
        }
        show(level, path.points());
        if (path.creature() != null) {
            return burn(level, path.creature(), batteries, has);
        }
        if (path.furnace() == null) {
            return ErrandReport.of(State.NOTHING_LIT);
        }
        int needs = Math.min(has, Heater.needs(level, path.furnace()));
        if (needs > 0 && Refiner.burn(batteries, needs, true) && Refiner.burn(batteries, needs, false)) {
            Heater.give(level, path.furnace(), needs);
            return new ErrandReport(State.HEATING, 1);
        }
        return ErrandReport.of(State.NOTHING_COOKS);
    }

    private static ErrandReport burn(ServerLevel level, LivingEntity creature, List<Vessel> batteries, int has) {
        int heart = Prices.BEAM_HEART.count();
        // A place where fire is strong gets more hearts out of the same energy.
        double times = DimensionConstantsServices.forPlace(level, creature.position()).strength(Set.of(RuneAspect.IGNEOUS));
        double hearts = Math.min(Ranges.BEAM_HEARTS.count() * times, Math.min(has * times / heart, (creature.getHealth() + creature.getAbsorptionAmount()) / HEALTH_PER_HEART));
        int cost = (int) Math.ceil(hearts * heart / times);
        if (cost <= 0 || !Refiner.burn(batteries, cost, true)) {
            return ErrandReport.of(State.NO_POWER);
        }
        if (creature.hurt(source(level), (float) (hearts * HEALTH_PER_HEART))) {
            Refiner.burn(batteries, cost, false);
            level.playSound(null, creature.blockPosition(), SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.6F, 1.4F);
        }
        return ErrandReport.of(State.BURNING);
    }

    private static DamageSource source(ServerLevel level) {
        return level.damageSources().inFire();
    }

    private static boolean touches(ServerLevel level, Entity entity) {
        return entity instanceof LivingEntity living && living.isAlive() && !(entity instanceof Player) && !(entity instanceof ArmorStand)
                && !(entity instanceof OwnableEntity pet && pet.getOwnerUUID() != null) && !entity.hasCustomName()
                && !entity.isInvulnerableTo(source(level)) && !living.fireImmune();
    }

    static Path path(ServerLevel level, BlockPos pos, Errand errand, boolean sheet) {
        BlockState drawn = level.getBlockState(pos);
        Spot from = errand.what().spot();
        Spot to = errand.gaze().spot();
        Vec3 way = sheet && drawn.hasProperty(RitualSheetBlock.FACING) ? Vec3.atLowerCornerOf(drawn.getValue(RitualSheetBlock.FACING).getNormal())
                : new Vec3(to.x() - from.x(), 0.0D, to.z() - from.z()).normalize();
        double left = ErrandPost.dots(errand.gaze()) * Ranges.BEAM_BLOCKS.count();
        List<Vec3> points = new ArrayList<>();
        Vec3 at = Vec3.atCenterOf(pos);
        points.add(at);
        BlockPos skip = pos;
        for (int turn = 0; ; turn++) {
            Vec3 end = at.add(way.scale(left));
            BlockHitResult hit = stop(level, at, end, skip);
            if (hit != null) {
                end = hit.getLocation();
            }
            EntityHitResult creature = ProjectileUtil.getEntityHitResult(level, null, at, end, new AABB(at, end).inflate(1.0D), entity -> touches(level, entity), 0.2F);
            if (creature != null) {
                points.add(creature.getLocation());
                return new Path(points, (LivingEntity) creature.getEntity(), null);
            }
            if (hit == null || !level.isLoaded(hit.getBlockPos())) {
                points.add(end);
                return new Path(points, null, null);
            }
            left -= at.distanceTo(end);
            if (turn >= Ranges.BEAM_TURNS.count() || left <= 0.0D || !level.getBlockState(hit.getBlockPos()).is(TURNS)) {
                points.add(end);
                return new Path(points, null, level.getBlockEntity(hit.getBlockPos()) instanceof AbstractFurnaceBlockEntity furnace ? furnace : null);
            }
            at = Vec3.atCenterOf(hit.getBlockPos());
            points.add(at);
            skip = hit.getBlockPos();
            // Seen from above, always to the right. Straight up and down there is no right.
            way = new Vec3(-way.z, way.y, way.x);
        }
    }

    /** The first block that stops light, or the edge of what is loaded. */
    private static BlockHitResult stop(ServerLevel level, Vec3 from, Vec3 to, BlockPos skip) {
        return BlockGetter.traverseBlocks(from, to, level, (world, pos) -> {
            if (pos.equals(skip)) {
                return null;
            }
            if (!world.isLoaded(pos)) {
                return new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos.immutable(), false);
            }
            BlockState state = world.getBlockState(pos);
            return state.is(PASSES) ? null : state.getCollisionShape(world, pos).clip(from, to, pos.immutable());
        }, world -> null);
    }

    private static void show(ServerLevel level, List<Vec3> points) {
        for (int i = 1; i < points.size(); i++) {
            Vec3 from = points.get(i - 1);
            Vec3 way = points.get(i).subtract(from);
            int count = (int) Math.ceil(way.length() * PARTICLES_PER_BLOCK);
            for (int step = 0; step <= count; step++) {
                Vec3 at = from.add(way.scale((double) step / Math.max(1, count)));
                level.sendParticles(LIGHT, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
    }
}
