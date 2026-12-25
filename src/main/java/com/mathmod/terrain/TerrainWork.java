package com.mathmod.terrain;

import com.mathmod.MathMod;
import com.mathmod.terrain.TerrainRefusal.Why;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * P14-A, experimental: takes away, puts and swaps blocks for a magic, all of them or none, in one tick.
 *
 * <p>{@link #plan} only looks. {@link #commit} asks the mods that protect places, looks at each block once more right before it
 * changes, and puts everything back when one of them fails. Neighbours are told only after the last block, so torches fall
 * and sand slides as if a player had done it, and only when the work is sure. Nothing here ever drops an item: {@link Harvest} gives them to a chest.
 */
public final class TerrainWork {
    /** Blocks that one work may change. */
    public static final int MOST = 128;
    /** The hardest block that any magic may take, whatever it writes. Obsidian is 50. */
    public static final double MOST_HARDNESS = 5.0D;
    /** What a magic may take when it writes nothing else. */
    public static final double STONE_HARDNESS = 1.5D;
    /** Clients see the change, and neighbours hear nothing yet. */
    private static final int SILENT = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int SHAPE_DEPTH = 512;
    private static final int DUST = 6;

    /** Writes one block. Only tests use another than {@link #WORLD}. */
    @FunctionalInterface
    interface Writer {
        boolean write(ServerLevel level, BlockPos pos, BlockState state);
    }

    static final Writer WORLD = (level, pos, state) -> level.setBlock(pos, state, SILENT);

    /** What will change, in order, or why nothing can. */
    public record Plan(List<BlockChange> changes, double hardest, Optional<TerrainRefusal> refusal) {
        public Plan {
            changes = List.copyOf(changes);
        }

        static Plan refused(TerrainRefusal refusal) {
            return new Plan(List.of(), 0.0D, Optional.of(refusal));
        }
    }

    /** What was changed. Kept only as long as somebody holds it. */
    public record Receipt(List<BlockChange> changes, Optional<TerrainRefusal> refusal) {
        public Receipt {
            changes = List.copyOf(changes);
        }

        static Receipt refused(TerrainRefusal refusal) {
            return new Receipt(List.of(), Optional.of(refusal));
        }

        public boolean done() {
            return refusal.isEmpty();
        }

        /** True when the world could not be put back as it was. What was paid is not given back then. */
        public boolean broken() {
            return refusal.filter(why -> why.why() == Why.BROKEN).isPresent();
        }
    }

    /** @param left places that somebody changed since, or where the old block cannot stand any more */
    public record Undone(int restored, int left) {
    }

    private TerrainWork() {
    }

    /**
     * A work that takes away what stands in some places. Air is passed over.
     *
     * @param hardest the hardest block that it may take
     */
    public static Plan planRemoval(ServerLevel level, ServerPlayer player, Collection<BlockPos> places, double hardest) {
        return plan(level, player, places, Blocks.AIR.defaultBlockState(), hardest);
    }

    /** @param after what stands in every place afterwards. Places where it stands already are passed over */
    public static Plan plan(ServerLevel level, ServerPlayer player, Collection<BlockPos> places, BlockState after, double hardest) {
        double limit = Math.min(MOST_HARDNESS, hardest);
        List<BlockChange> changes = new ArrayList<>();
        for (BlockPos pos : new LinkedHashSet<>(places)) {
            Optional<TerrainRefusal> outside = TerrainRules.place(level, player, pos);
            if (outside.isPresent()) {
                return Plan.refused(outside.get());
            }
            BlockState before = level.getBlockState(pos);
            if (before.equals(after) || before.isAir() && after.isAir()) {
                continue;
            }
            BlockChange change = new BlockChange(pos, before, after);
            Optional<TerrainRefusal> refusal = refusal(level, change, limit);
            if (refusal.isPresent()) {
                return Plan.refused(refusal.get());
            }
            changes.add(change);
            if (changes.size() > MOST) {
                return Plan.refused(TerrainRefusal.of(Why.TOO_MANY));
            }
        }
        return changes.isEmpty() ? Plan.refused(TerrainRefusal.of(Why.NOTHING)) : new Plan(changes, limit, Optional.empty());
    }

    private static Optional<TerrainRefusal> refusal(ServerLevel level, BlockChange change, double hardest) {
        if (change.breaks()) {
            Optional<TerrainRefusal> old = TerrainRules.block(level, change.pos(), change.before(), hardest);
            if (old.isPresent()) {
                return old;
            }
        }
        if (change.places()) {
            Optional<TerrainRefusal> fresh = TerrainRules.block(level, change.pos(), change.after(), hardest);
            if (fresh.isPresent()) {
                return fresh;
            }
            if (!level.isUnobstructed(change.after(), change.pos(), CollisionContext.empty())) {
                return Optional.of(TerrainRefusal.at(Why.NO_ROOM, change.pos()));
            }
        }
        return Optional.empty();
    }

    public static Receipt commit(ServerLevel level, ServerPlayer player, Plan plan) {
        return commit(level, player, plan, WORLD);
    }

    static Receipt commit(ServerLevel level, ServerPlayer player, Plan plan, Writer writer) {
        return commit(level, player, plan, writer, Optional::empty);
    }

    /** @param last asked when every block has changed, and before anybody is told. Its refusal puts everything back */
    static Receipt commit(ServerLevel level, ServerPlayer player, Plan plan, Writer writer, Supplier<Optional<TerrainRefusal>> last) {
        if (plan.refusal().isPresent()) {
            return Receipt.refused(plan.refusal().get());
        }
        // Everybody is asked about every block before the first one changes.
        for (BlockChange change : plan.changes()) {
            Optional<TerrainRefusal> now = still(level, player, change, plan.hardest());
            if (now.isPresent()) {
                return Receipt.refused(now.get());
            }
            if (change.breaks() && CommonHooks.fireBlockBreak(level, player.gameMode.getGameModeForPlayer(), player, change.pos(), change.before()).isCanceled()) {
                return Receipt.refused(TerrainRefusal.at(Why.PROTECTED, change.pos()));
            }
        }
        List<BlockSnapshot> snapshots = new ArrayList<>();
        List<BlockChange> done = new ArrayList<>();
        for (BlockChange change : plan.changes()) {
            // Whoever was asked may have changed something.
            Optional<TerrainRefusal> now = still(level, player, change, plan.hardest());
            if (now.isPresent()) {
                return giveUp(level, done, now.get(), writer);
            }
            if (change.places()) {
                snapshots.add(BlockSnapshot.create(level.dimension(), level, change.pos()));
            }
            // A block that fails half way is put back like the others.
            done.add(change);
            if (!written(level, change.pos(), change.after(), writer)) {
                return giveUp(level, done, TerrainRefusal.at(Why.CHANGED, change.pos()), writer);
            }
        }
        if (!snapshots.isEmpty() && EventHooks.onMultiBlockPlace(player, snapshots, Direction.UP)) {
            return giveUp(level, done, TerrainRefusal.at(Why.PROTECTED, snapshots.getFirst().getPos()), writer);
        }
        Optional<TerrainRefusal> no = last.get();
        if (no.isPresent()) {
            return giveUp(level, done, no.get(), writer);
        }
        tellNeighbours(level, player, done);
        return new Receipt(done, Optional.empty());
    }

    private static Optional<TerrainRefusal> still(ServerLevel level, ServerPlayer player, BlockChange change, double hardest) {
        Optional<TerrainRefusal> outside = TerrainRules.place(level, player, change.pos());
        if (outside.isPresent()) {
            return outside;
        }
        return level.getBlockState(change.pos()).equals(change.before()) ? refusal(level, change, hardest)
                : Optional.of(TerrainRefusal.at(Why.CHANGED, change.pos()));
    }

    /** True when the block is there afterwards. A mod that throws while its block goes must not leave half a work. */
    private static boolean written(ServerLevel level, BlockPos pos, BlockState state, Writer writer) {
        try {
            return writer.write(level, pos, state) && level.getBlockState(pos).equals(state);
        } catch (RuntimeException exception) {
            MathMod.LOGGER.warn("A block at {} failed while magic changed it", pos, exception);
            return false;
        }
    }

    /** Puts everything back, the last change first. */
    private static Receipt giveUp(ServerLevel level, List<BlockChange> done, TerrainRefusal why, Writer writer) {
        BlockPos lost = null;
        for (BlockChange change : done.reversed()) {
            if (!level.getBlockState(change.pos()).equals(change.before()) && !written(level, change.pos(), change.before(), writer)) {
                lost = change.pos();
                MathMod.LOGGER.error("Magic could not put {} back at {} in {}", change.before(), change.pos(), level.dimension().location());
            }
        }
        return Receipt.refused(lost == null ? why : TerrainRefusal.at(Why.BROKEN, lost));
    }

    private static void tellNeighbours(ServerLevel level, ServerPlayer player, List<BlockChange> done) {
        for (BlockChange change : done) {
            BlockPos pos = change.pos();
            level.gameEvent(change.places() ? GameEvent.BLOCK_PLACE : GameEvent.BLOCK_DESTROY, pos, GameEvent.Context.of(player, change.places() ? change.after() : change.before()));
            level.blockUpdated(pos, change.before().getBlock());
            change.before().updateIndirectNeighbourShapes(level, pos, Block.UPDATE_CLIENTS, SHAPE_DEPTH - 1);
            change.after().updateNeighbourShapes(level, pos, Block.UPDATE_CLIENTS, SHAPE_DEPTH - 1);
            change.after().updateIndirectNeighbourShapes(level, pos, Block.UPDATE_CLIENTS, SHAPE_DEPTH - 1);
        }
    }

    /** Dust of every block that went, and one sound for all. */
    public static void show(ServerLevel level, Receipt receipt) {
        for (BlockChange change : receipt.changes()) {
            Vec3 middle = Vec3.atCenterOf(change.pos());
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, change.breaks() ? change.before() : change.after()),
                    middle.x, middle.y, middle.z, DUST, 0.3D, 0.3D, 0.3D, 0.05D);
        }
        level.playSound(null, receipt.changes().getFirst().pos(), SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.0F, 0.6F);
    }

    /**
     * Puts back what a work changed, wherever nobody touched it since. No magic offers this to players yet. Since the work gave
     * no items, blocks that come back are no copies.
     */
    public static Undone undo(ServerLevel level, ServerPlayer player, Receipt receipt) {
        List<BlockChange> back = new ArrayList<>();
        for (BlockChange change : receipt.changes().reversed()) {
            BlockChange undoing = new BlockChange(change.pos(), change.after(), change.before());
            if (still(level, player, undoing, MOST_HARDNESS).isPresent()
                    || undoing.breaks() && CommonHooks.fireBlockBreak(level, player.gameMode.getGameModeForPlayer(), player, undoing.pos(), undoing.before()).isCanceled()
                    || !level.getBlockState(undoing.pos()).equals(undoing.before())) {
                continue;
            }
            BlockSnapshot snapshot = BlockSnapshot.create(level.dimension(), level, undoing.pos());
            if (!written(level, undoing.pos(), undoing.after(), WORLD)) {
                continue;
            }
            if (undoing.places() && EventHooks.onBlockPlace(player, snapshot, Direction.UP)) {
                written(level, undoing.pos(), undoing.before(), WORLD);
                continue;
            }
            back.add(undoing);
        }
        // A plant can stand again only once the ground under it is back.
        List<BlockChange> fallen = back.stream().filter(change -> !change.after().canSurvive(level, change.pos())).toList();
        for (BlockChange change : fallen) {
            written(level, change.pos(), change.before(), WORLD);
            back.remove(change);
        }
        tellNeighbours(level, player, back);
        return new Undone(back.size(), receipt.changes().size() - back.size());
    }
}
