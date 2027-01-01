package com.mathmod.seal;

import com.mathmod.MathMod;
import com.mathmod.block.AnchorDrawing;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Outline;
import com.mathmod.errand.BlockPlaces;
import com.mathmod.program.CirclePrice;
import com.mathmod.registry.ModBlocks;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import com.mathmod.terrain.TerrainRefusal;
import com.mathmod.terrain.TerrainRefusal.Why;
import com.mathmod.terrain.TerrainRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Takes sealed blocks from around an Anchor to another place, still sealed. All of them go, or none does. Only their numbers
 * move: what is in them stays in the {@link SealVault}, so there is nothing to lose or to double on the way.
 */
public final class SealHaul {
    private SealHaul() {
    }

    /** True for a circle that is the line of the sealed blocks. */
    public static boolean says(CircleReading circle) {
        return circle.found() && circle.phrases().getFirst().carriesSealed();
    }

    /** What the line takes now, the nearest to the Anchor first. */
    public static List<BlockPos> around(ServerLevel level, BlockPos anchor, CircleReading circle) {
        return around(level, anchor, circle.until() > 0.0D ? circle.until() : BlockPlaces.USUAL_REACH, circle.from(), circle.outline());
    }

    public static List<BlockPos> around(ServerLevel level, BlockPos anchor, double until, double from, Outline outline) {
        return BlockPlaces.find(level, anchor, state -> state.is(ModBlocks.SEALED_BLOCK.get()), until).stream()
                .filter(pos -> pos.distSqr(anchor) >= from * from && outline.holds(pos.getX() - anchor.getX(), pos.getY() - anchor.getY(), pos.getZ() - anchor.getZ())).limit(Ranges.SEALS_CARRIED.count()).toList();
    }

    /** What it costs to take these, over the price of the line. */
    public static CirclePrice price(CirclePrice line, List<BlockPos> blocks) {
        return line.withSpace(blocks.size() * Prices.SEAL_CARRIED.count());
    }

    /** Where a block goes that somebody would put on the side that this ray hits. */
    public static BlockPos beside(ServerLevel level, BlockHitResult hit) {
        return level.getBlockState(hit.getBlockPos()).canBeReplaced() ? hit.getBlockPos() : hit.getBlockPos().relative(hit.getDirection());
    }

    /** The first one goes to this place, and the others keep theirs around it. */
    public static Map<BlockPos, BlockPos> toward(List<BlockPos> blocks, BlockPos goal) {
        return blocks.isEmpty() ? Map.of() : across(blocks, blocks.getFirst(), goal);
    }

    /** Each one is to the second place what it is to the first. */
    public static Map<BlockPos, BlockPos> across(List<BlockPos> blocks, BlockPos from, BlockPos to) {
        Map<BlockPos, BlockPos> ways = new LinkedHashMap<>();
        blocks.forEach(block -> ways.put(block, to.offset(block.subtract(from))));
        return ways;
    }

    /** Why these cannot go. Only looks. */
    public static Optional<TerrainRefusal> refusal(ServerLevel level, ServerPlayer player, Map<BlockPos, BlockPos> ways) {
        for (Map.Entry<BlockPos, BlockPos> way : ways.entrySet()) {
            BlockPos from = way.getKey();
            BlockPos to = way.getValue();
            Optional<TerrainRefusal> outside = TerrainRules.place(level, player, from).or(() -> TerrainRules.place(level, player, to));
            if (outside.isPresent()) {
                return outside;
            }
            if (!(level.getBlockEntity(from) instanceof SealedBlockEntity seal)) {
                return Optional.of(TerrainRefusal.at(Why.CHANGED, from));
            }
            if (!seal.isNew() && SealWork.away(level, seal.content().number(), SealVault.home(level, from)).isPresent()) {
                return Optional.of(TerrainRefusal.at(Why.SEAL_EMPTY, from));
            }
            if (!ways.containsKey(to) && !free(level.getBlockState(to)) || !level.isUnobstructed(null, seal.shape().move(to.getX(), to.getY(), to.getZ()))) {
                return Optional.of(TerrainRefusal.at(Why.SEAL_NO_ROOM, to));
            }
            if (AnchorDrawing.isDrawnOn(level, to)) {
                return Optional.of(TerrainRefusal.at(Why.SEAL_ON_CHALK, to));
            }
        }
        return Optional.empty();
    }

    /** Air, water and grass. Chalk gives way to a block too, but nobody would thank magic for that. */
    private static boolean free(BlockState state) {
        return state.canBeReplaced() && !state.hasBlockEntity() && !BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals(MathMod.MOD_ID);
    }

    /** One of them on its way. */
    private record Move(BlockPos from, BlockPos to, SealedContent content, BlockState before) {
    }

    /** Takes all of them, or leaves everything as it was. */
    public static Optional<TerrainRefusal> carry(ServerLevel level, ServerPlayer player, Map<BlockPos, BlockPos> ways) {
        Optional<TerrainRefusal> no = refusal(level, player, ways);
        if (no.isPresent()) {
            return no;
        }
        for (BlockPos from : ways.keySet()) {
            if (CommonHooks.fireBlockBreak(level, player.gameMode.getGameModeForPlayer(), player, from, level.getBlockState(from)).isCanceled()) {
                return Optional.of(TerrainRefusal.at(Why.PROTECTED, from));
            }
        }
        // Whoever was asked may have changed something.
        no = refusal(level, player, ways);
        if (no.isPresent()) {
            return no;
        }
        List<Move> moves = new ArrayList<>();
        ways.forEach((from, to) -> moves.add(new Move(from, to, ((SealedBlockEntity) level.getBlockEntity(from)).registered(level), level.getBlockState(from))));
        SealVault vault = SealVault.get(level.getServer());
        // One may go where another one was, so all of them leave first.
        for (Move move : moves) {
            if (!SealWork.quietly(level, move.from, () -> SealWork.lift(level, move.from))) {
                return Optional.of(back(level, moves, List.of(), TerrainRefusal.at(Why.CHANGED, move.from)));
            }
        }
        List<BlockSnapshot> replaced = new ArrayList<>();
        for (Move move : moves) {
            BlockSnapshot snapshot = BlockSnapshot.create(level.dimension(), level, move.to);
            replaced.add(snapshot);
            boolean stands = SealWork.quietly(level, move.to, () -> SealWork.stand(level, move.to, move.content));
            if (!stands || EventHooks.onBlockPlace(player, snapshot, Direction.UP)) {
                return Optional.of(back(level, moves, replaced, TerrainRefusal.at(stands ? Why.PROTECTED : Why.CHANGED, move.to)));
            }
        }
        moves.forEach(move -> vault.settle(move.content.number(), SealVault.home(level, move.to)));
        SealVault.flush(level.getServer());
        for (int i = 0; i < moves.size(); i++) {
            Move move = moves.get(i);
            if (!ways.containsValue(move.from)) {
                SealWork.tell(level, player, move.from, move.before, level.getBlockState(move.from));
            }
            SealWork.tell(level, player, move.to, replaced.get(i).getState(), level.getBlockState(move.to));
            flash(level, move.from);
            flash(level, move.to);
        }
        sound(level, moves.getFirst().from);
        sound(level, moves.getFirst().to);
        return Optional.empty();
    }

    /** Puts everything back where it was. @return why nothing went, or that this could not be put right */
    private static TerrainRefusal back(ServerLevel level, List<Move> moves, List<BlockSnapshot> replaced, TerrainRefusal why) {
        TerrainRefusal said = why;
        for (int i = replaced.size() - 1; i >= 0; i--) {
            BlockPos pos = moves.get(i).to;
            BlockState state = replaced.get(i).getState();
            SealWork.quietly(level, pos, () -> {
                level.removeBlockEntity(pos);
                return level.setBlock(pos, state, SealWork.SILENT);
            });
        }
        SealVault vault = SealVault.get(level.getServer());
        for (Move move : moves) {
            GlobalPos home = SealVault.home(level, move.from);
            if (SealVault.stands(level.getServer(), move.content.number(), home)) {
                continue;
            }
            if (!SealWork.quietly(level, move.from, () -> SealWork.stand(level, move.from, move.content))) {
                // Nothing is lost: the vault has it, and an operator can give it back.
                vault.release(move.content.number());
                MathMod.LOGGER.error("Magic could not put the sealed block {} back at {} in {}. It is kept in the vault", move.content.number(), move.from, level.dimension().location());
                said = TerrainRefusal.at(Why.BROKEN, move.from);
            }
        }
        return said;
    }

    private static void flash(ServerLevel level, BlockPos pos) {
        Vec3 middle = Vec3.atCenterOf(pos);
        level.sendParticles(ParticleTypes.PORTAL, middle.x, middle.y, middle.z, 24, 0.35D, 0.35D, 0.35D, 0.05D);
    }

    private static void sound(ServerLevel level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.BLOCKS, 0.8F, 0.8F);
    }
}
