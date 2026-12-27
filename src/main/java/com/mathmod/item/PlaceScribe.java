package com.mathmod.item;

import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.PlaceSigilBlockEntity;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.PlaceGlyph;
import com.mathmod.great.GreatFigures;
import com.mathmod.place.PlaceValue;
import com.mathmod.place.PlaceValues;
import com.mathmod.program.ProgramExecutionPolicy;
import com.mathmod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Draws the sigils that keep a point, and rubs them out. A player only sends a name, and whether it is the block under the
 * feet or the one in view. The place is worked out here again.
 */
public final class PlaceScribe {
    /** What one sigil costs, as one symbol does. */
    public static final int CHALK = 1;
    /** How far a point can be looked at, in blocks: as far as eight dots on a gaze. */
    public static final double LOOK_REACH = ProgramExecutionPolicy.MAX_BLINK_RANGE;
    private static final String KEY = "item.mathmod.chalk.value_";

    /** What keeps a sigil from being drawn. */
    public enum Obstacle {
        NO_NAME,
        /** The place knows this name already. */
        TAKEN,
        /** It knows as many as it can. */
        FULL,
        /** Nothing is in view, or it is too far away. */
        NO_VIEW,
        /** Something stands there, or the floor is not firm, or it may not be changed. */
        NO_FLOOR,
        /** The drawing of an Anchor is there, or a side between two of them. */
        OTHERS,
        NO_CHALK;

        public String translationKey() {
            return KEY + name().toLowerCase(Locale.ROOT);
        }
    }

    private PlaceScribe() {
    }

    /** The block over the floor where the sigil would go, which is also the point that it keeps. */
    public static Optional<BlockPos> place(Player player, boolean looking) {
        if (!looking) {
            return Optional.of(player.blockPosition());
        }
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = player.level().clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(LOOK_REACH)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK ? Optional.of(hit.getBlockPos().relative(hit.getDirection())) : Optional.empty();
    }

    /** The window asks this too, for what the client knows. */
    public static Optional<Obstacle> obstacle(Player player, boolean looking, String name) {
        Level level = player.level();
        BlockPos at = place(player, looking).filter(level::isLoaded).orElse(null);
        if (at == null) {
            return Optional.of(Obstacle.NO_VIEW);
        }
        if (name.isEmpty()) {
            return Optional.of(Obstacle.NO_NAME);
        }
        if (!level.getBlockState(at).isAir() || !ModBlocks.PLACE_SIGIL.get().defaultBlockState().canSurvive(level, at)
                || level.isOutsideBuildHeight(at) || !level.getWorldBorder().isWithinBounds(at) || !level.mayInteract(player, at)) {
            return Optional.of(Obstacle.NO_FLOOR);
        }
        if (AnchorDrawing.touchesOthers(level, at, List.of(new DrawnPixels.Cell(0, 0))) || GreatFigures.chalkAt(level, at)) {
            return Optional.of(Obstacle.OTHERS);
        }
        List<PlaceValues.Known> known = PlaceValues.around(level, at);
        return known.stream().anyMatch(one -> PlaceGlyph.same(one.value().name(), name)) ? Optional.of(Obstacle.TAKEN)
                : known.size() >= PlaceValues.MOST ? Optional.of(Obstacle.FULL)
                : !player.hasInfiniteMaterials() && ChalkItem.held(player).getCount() < CHALK ? Optional.of(Obstacle.NO_CHALK) : Optional.empty();
    }

    public static void write(ServerPlayer player, boolean looking, String said) {
        if (!ChalkItem.inscribes(ChalkItem.held(player)) || !player.getAbilities().mayBuild) {
            return;
        }
        String name = PlaceGlyph.clean(said);
        Obstacle obstacle = obstacle(player, looking, name).orElse(null);
        if (obstacle != null) {
            player.displayClientMessage(Component.translatable(obstacle.translationKey(), name), true);
            return;
        }
        ServerLevel level = player.serverLevel();
        BlockPos at = place(player, looking).orElseThrow();
        BlockSnapshot before = BlockSnapshot.create(level.dimension(), level, at);
        level.setBlock(at, ModBlocks.PLACE_SIGIL.get().defaultBlockState(), Block.UPDATE_ALL);
        if (EventHooks.onBlockPlace(player, before, Direction.UP)) {
            before.restore(Block.UPDATE_ALL);
            player.displayClientMessage(Component.translatable(Obstacle.NO_FLOOR.translationKey(), name), true);
            return;
        }
        if (level.getBlockEntity(at) instanceof PlaceSigilBlockEntity sigil) {
            sigil.write(new PlaceValue(name, new PlaceValue.Point(at, level.dimension())));
            ChalkItem.held(player).consume(CHALK, player);
            player.displayClientMessage(Component.translatable(KEY + "written", name), true);
            level.playSound(null, at, SoundEvents.CALCITE_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
        }
    }

    /** True when this player could rub it out from here, as with any other chalk on the floor. */
    public static boolean mayErase(Player player, BlockPos sigil) {
        return !ChalkItem.held(player).isEmpty() && player.getAbilities().mayBuild && ChalkItem.reaches(player, sigil);
    }

    /** Broken as by hand, so that whoever guards the place is asked. */
    public static void erase(ServerPlayer player, BlockPos sigil) {
        if (mayErase(player, sigil) && player.level().isLoaded(sigil) && player.level().mayInteract(player, sigil)
                && player.level().getBlockEntity(sigil) instanceof PlaceSigilBlockEntity written) {
            Optional<PlaceValue> value = written.value();
            if (player.gameMode.destroyBlock(sigil)) {
                value.ifPresent(gone -> player.displayClientMessage(Component.translatable(KEY + "erased", gone.name()), true));
            }
        }
    }
}
