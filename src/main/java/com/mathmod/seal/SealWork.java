package com.mathmod.seal;

import com.mathmod.MathMod;
import com.mathmod.registry.ModBlocks;
import com.mathmod.terrain.TerrainRefusal;
import com.mathmod.terrain.TerrainRefusal.Why;
import com.mathmod.terrain.TerrainRules;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.IntUnaryOperator;

/**
 * Seals a block with all that is in it, and opens it again. The rest of the magic on terrain refuses such blocks: this is the
 * only way to take one from its place.
 *
 * <p>The order is what keeps things from being lost or doubled. The {@link SealVault} has a copy before anything is taken away,
 * the block is empty before it goes, and the vault is on the disk before anybody else is told.
 */
public final class SealWork {
    /** Clients see the change, neighbours hear nothing yet, and nothing falls. */
    static final int SILENT = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static final int SHAPE_DEPTH = 512;
    private static final int DUST = 12;
    /** Blocks around one that is being sealed where nothing may fall out of it. */
    private static final double QUIET = 2.0D;
    private static final double MENU_REACH = 16.0D;

    /** Where something is being sealed just now. Only the thread of the server looks at it. */
    @Nullable
    private static GlobalPos quiet;

    /** @param contents what was sealed, in the order in which it was asked for. Nothing with a refusal */
    public record Result(List<SealedContent> contents, Optional<TerrainRefusal> refusal) {
        private static Result refused(TerrainRefusal refusal) {
            return new Result(List.of(), Optional.of(refusal));
        }

        /** What was sealed when only one block was asked for, or {@code null}. */
        @Nullable
        public SealedContent content() {
            return contents.isEmpty() ? null : contents.getFirst();
        }
    }

    /** One of the blocks that are sealed together, with what puts it back. */
    private record Closed(BlockPos pos, BlockState before, CompoundTag data, SealedContent content) {
    }

    private SealWork() {
    }

    // ---- sealing

    /** Why the block there cannot be sealed. Only looks. */
    public static Optional<TerrainRefusal> refusal(ServerLevel level, ServerPlayer player, BlockPos pos) {
        Optional<TerrainRefusal> outside = TerrainRules.place(level, player, pos);
        if (outside.isPresent()) {
            return outside;
        }
        BlockState state = level.getBlockState(pos);
        Optional<Why> why = SealRules.kind(level, pos, state);
        if (why.isEmpty()) {
            BlockEntity keeper = level.getBlockEntity(pos);
            why = keeper == null ? Optional.of(Why.SEAL_NOTHING) : saved(level, keeper).map(SealRules::data).orElse(Optional.of(Why.SEAL_REFUSED));
        }
        return why.map(no -> new TerrainRefusal(no, pos.immutable(), state.getBlock().getName(), true));
    }

    /** Why these cannot be sealed together: what keeps one of them keeps all. Only looks. */
    public static Optional<TerrainRefusal> refusal(ServerLevel level, ServerPlayer player, List<BlockPos> blocks) {
        for (BlockPos pos : blocks) {
            Optional<TerrainRefusal> no = refusal(level, player, pos);
            if (no.isPresent()) {
                return no;
            }
        }
        return Optional.empty();
    }

    /** Nothing when its mod cannot save it, in which case nobody could give it back either. */
    private static Optional<CompoundTag> saved(ServerLevel level, BlockEntity keeper) {
        try {
            return Optional.of(keeper.saveWithId(level.registryAccess()));
        } catch (RuntimeException exception) {
            MathMod.LOGGER.warn("{} at {} could not be saved, so it is not sealed", keeper.getBlockState(), keeper.getBlockPos(), exception);
            return Optional.empty();
        }
    }

    /** Seals the block there, or leaves everything as it was. */
    public static Result seal(ServerLevel level, ServerPlayer player, BlockPos pos) {
        return seal(level, player, List.of(pos));
    }

    /** Seals all of these blocks, or leaves everything as it was. */
    public static Result seal(ServerLevel level, ServerPlayer player, List<BlockPos> blocks) {
        Optional<TerrainRefusal> no = refusal(level, player, blocks);
        if (no.isPresent()) {
            return Result.refused(no.get());
        }
        List<BlockState> before = blocks.stream().map(level::getBlockState).toList();
        for (int i = 0; i < blocks.size(); i++) {
            if (CommonHooks.fireBlockBreak(level, player.gameMode.getGameModeForPlayer(), player, blocks.get(i), before.get(i)).isCanceled()) {
                return Result.refused(TerrainRefusal.at(Why.PROTECTED, blocks.get(i)));
            }
        }
        blocks.stream().map(level::getBlockEntity).filter(Objects::nonNull).forEach(keeper -> closeMenus(level, keeper));
        // Whoever was asked, or had one of them open, may have changed something.
        for (int i = 0; i < blocks.size(); i++) {
            if (!level.getBlockState(blocks.get(i)).equals(before.get(i))) {
                return Result.refused(TerrainRefusal.at(Why.CHANGED, blocks.get(i)));
            }
        }
        no = refusal(level, player, blocks);
        if (no.isPresent()) {
            return Result.refused(no.get());
        }
        List<Closed> closed = new ArrayList<>();
        for (int i = 0; i < blocks.size(); i++) {
            Optional<Why> why = close(level, player, blocks.get(i), before.get(i), closed);
            if (why.isPresent()) {
                return Result.refused(back(level, closed, TerrainRefusal.at(why.get(), blocks.get(i))));
            }
        }
        SealVault.flush(level.getServer());
        // Only now do the neighbours hear of it, so that the halves of a chest do not see each other go.
        closed.forEach(one -> tell(level, player, one.pos, one.before, level.getBlockState(one.pos)));
        if (before.stream().anyMatch(state -> state.is(BlockTags.GUARDED_BY_PIGLINS))) {
            PiglinAi.angerNearbyPiglins(player, false);
        }
        return new Result(closed.stream().map(Closed::content).toList(), Optional.empty());
    }

    /** Seals one of them, which nobody hears of yet. @return why not. Then it may be on the list too, and has to be put back */
    private static Optional<Why> close(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState before, List<Closed> closed) {
        BlockEntity keeper = level.getBlockEntity(pos);
        // The one before it may have been a part of the same machine, so it is saved only now.
        CompoundTag data = keeper == null || !level.getBlockState(pos).equals(before) ? null : saved(level, keeper).orElse(null);
        if (data == null) {
            return Optional.of(Why.CHANGED);
        }
        BlockSnapshot snapshot = BlockSnapshot.create(level.dimension(), level, pos);
        SealVault vault = SealVault.get(level.getServer());
        int number = vault.keep(alone(before), data, count(level, pos, before, keeper, data), SealVault.home(level, pos), now(level));
        SealedContent content = vault.find(number).orElseThrow().content(number);
        closed.add(new Closed(pos, before, data, content));
        boolean stands = quietly(level, pos, () -> {
            level.removeBlockEntity(pos);
            return stand(level, pos, content);
        });
        return !stands ? Optional.of(Why.CHANGED) : EventHooks.onBlockPlace(player, snapshot, Direction.UP) ? Optional.of(Why.PROTECTED) : Optional.empty();
    }

    /** Opens again what was sealed, the last one first. @return why nothing was sealed, or that this could not be put right */
    private static TerrainRefusal back(ServerLevel level, List<Closed> closed, TerrainRefusal why) {
        TerrainRefusal said = why;
        SealVault vault = SealVault.get(level.getServer());
        for (Closed one : closed.reversed()) {
            vault.forget(one.content.number());
            if (!quietly(level, one.pos, () -> put(level, one.pos, one.before, one.data))) {
                // Nothing is lost: the vault has it, and an operator can give it back.
                int kept = vault.keep(alone(one.before), one.data, one.content.items(), SealVault.home(level, one.pos), now(level));
                vault.release(kept);
                MathMod.LOGGER.error("Magic could not put {} back at {} in {}. It is kept under the number {}", one.before, one.pos, level.dimension().location(), kept);
                said = TerrainRefusal.at(Why.BROKEN, one.pos);
            }
        }
        return said;
    }

    /** Puts a sealed block there, without a word to its neighbours. */
    static boolean stand(ServerLevel level, BlockPos pos, SealedContent content) {
        boolean water = level.getFluidState(pos).getType() == Fluids.WATER;
        level.setBlock(pos, ModBlocks.SEALED_BLOCK.get().defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, water), SILENT);
        if (!(level.getBlockEntity(pos) instanceof SealedBlockEntity seal)) {
            return false;
        }
        seal.hold(content);
        return true;
    }

    /** Takes a sealed block away without a word to its neighbours. What is in it stays in the vault. */
    static boolean lift(ServerLevel level, BlockPos pos) {
        level.removeBlockEntity(pos);
        level.setBlock(pos, level.getFluidState(pos).createLegacyBlock(), SILENT);
        return !level.getBlockState(pos).is(ModBlocks.SEALED_BLOCK.get());
    }

    /** Half of a double chest is a chest. */
    private static BlockState alone(BlockState state) {
        return state.hasProperty(BlockStateProperties.CHEST_TYPE) ? state.setValue(BlockStateProperties.CHEST_TYPE, ChestType.SINGLE) : state;
    }

    private static int count(ServerLevel level, BlockPos pos, BlockState state, BlockEntity keeper, CompoundTag data) {
        if (data.contains("LootTable")) {
            // To look at it would roll what is in it.
            return SealedContent.UNOPENED;
        }
        if (keeper instanceof Container container) {
            return sum(container.getContainerSize(), slot -> container.getItem(slot).getCount());
        }
        IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, state, keeper, null);
        return items == null ? SealedContent.UNCOUNTED : sum(items.getSlots(), slot -> items.getStackInSlot(slot).getCount());
    }

    private static int sum(int slots, IntUnaryOperator count) {
        long all = 0L;
        for (int slot = 0; slot < slots; slot++) {
            all += count.applyAsInt(slot);
        }
        return (int) Math.min(Integer.MAX_VALUE, all);
    }

    /** Nobody keeps a window to something that is not there any more. */
    private static void closeMenus(ServerLevel level, BlockEntity keeper) {
        for (ServerPlayer player : level.players()) {
            AbstractContainerMenu menu = player.containerMenu;
            if (menu != player.inventoryMenu && player.blockPosition().closerThan(keeper.getBlockPos(), MENU_REACH) && mayShow(menu, keeper)) {
                player.closeContainer();
            }
        }
    }

    /** The game looks for itself whether its own menus are still good. Those of mods may not. */
    private static boolean mayShow(AbstractContainerMenu menu, BlockEntity keeper) {
        return !menu.getClass().getName().startsWith("net.minecraft.") || keeper instanceof Container container && menu.slots.stream()
                .anyMatch(slot -> slot.container == container || slot.container instanceof CompoundContainer both && both.contains(container));
    }

    // ---- opening

    /** Why this number cannot stand at another place. {@code here} is {@code null} for an item. */
    static Optional<Component> away(ServerLevel level, int number, @Nullable GlobalPos here) {
        SealVault vault = SealVault.get(level.getServer());
        SealVault.Sealed sealed = vault.find(number).orElse(null);
        // The world may be older than the vault after a crash. What stands where it was opened opens again.
        if (sealed == null || sealed.opened() && (here == null || !here.equals(sealed.home().orElse(null)))) {
            return Optional.of(message("empty"));
        }
        return vault.standsElsewhere(level.getServer(), number, here) ? Optional.of(message("elsewhere")) : Optional.empty();
    }

    /** Puts back the block that was sealed, with its front to the player. @return why not */
    static Optional<Component> open(ServerLevel level, ServerPlayer player, BlockPos pos, SealedBlockEntity seal) {
        Optional<TerrainRefusal> outside = TerrainRules.place(level, player, pos);
        if (outside.isPresent()) {
            return outside.map(TerrainRefusal::message);
        }
        GlobalPos here = SealVault.home(level, pos);
        SealedContent content = seal.registered(level);
        Optional<Component> away = away(level, content.number(), here);
        if (away.isPresent()) {
            return away;
        }
        SealVault vault = SealVault.get(level.getServer());
        SealVault.Sealed sealed = vault.find(content.number()).orElseThrow();
        BlockState after = SealedContent.facing(sealed.state(), player.getDirection().getOpposite());
        if (after.isAir()) {
            return Optional.of(message("missing", content.name()));
        }
        if (after.hasProperty(BlockStateProperties.WATERLOGGED)) {
            after = after.setValue(BlockStateProperties.WATERLOGGED, level.getFluidState(pos).getType() == Fluids.WATER);
        }
        if (!after.canSurvive(level, pos)) {
            return Optional.of(message("no_place", content.name()));
        }
        BlockState before = seal.getBlockState();
        BlockSnapshot snapshot = BlockSnapshot.create(level.dimension(), level, pos);
        vault.open(content.number(), here, now(level));
        BlockState opened = after;
        CompoundTag data = sealed.data();
        if (!quietly(level, pos, () -> put(level, pos, opened, data)) || EventHooks.onBlockPlace(player, snapshot, Direction.UP)) {
            vault.close(content.number());
            quietly(level, pos, () -> {
                level.removeBlockEntity(pos);
                return stand(level, pos, content);
            });
            return Optional.of(message("not_opened", content.name()));
        }
        tell(level, player, pos, before, level.getBlockState(pos));
        level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1.0F, 1.2F);
        dust(level, pos);
        return Optional.empty();
    }

    /** Puts a block and all that is in it, without a word to its neighbours. */
    private static boolean put(ServerLevel level, BlockPos pos, BlockState state, CompoundTag data) {
        level.setBlock(pos, state, SILENT);
        if (!level.getBlockState(pos).is(state.getBlock())) {
            return false;
        }
        BlockEntity keeper = level.getBlockEntity(pos);
        if (keeper == null) {
            return false;
        }
        keeper.loadWithComponents(data, level.registryAccess());
        keeper.setChanged();
        level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
        return true;
    }

    // ---- both

    static long now(ServerLevel level) {
        return level.getServer().overworld().getGameTime();
    }

    static MutableComponent message(String key, Object... arguments) {
        return Component.translatable("block.mathmod.sealed_block." + key, arguments);
    }

    /** Whatever a mod throws or lets fall while its block changes must not leave half a work, nor a second copy of what is kept. */
    static boolean quietly(ServerLevel level, BlockPos pos, BooleanSupplier change) {
        quiet = SealVault.home(level, pos);
        try {
            return change.getAsBoolean();
        } catch (RuntimeException exception) {
            MathMod.LOGGER.warn("A block at {} failed while magic changed it", pos, exception);
            return false;
        } finally {
            quiet = null;
        }
    }

    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level && quiet != null && level.getServer().isSameThread() && level.dimension() == quiet.dimension()
                && (event.getEntity() instanceof ItemEntity || event.getEntity() instanceof ExperienceOrb)
                && event.getEntity().position().closerThan(Vec3.atCenterOf(quiet.pos()), QUIET)) {
            event.setCanceled(true);
        }
    }

    static void tell(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState before, BlockState after) {
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, after));
        level.blockUpdated(pos, before.getBlock());
        level.updateNeighbourForOutputSignal(pos, before.getBlock());
        before.updateIndirectNeighbourShapes(level, pos, Block.UPDATE_CLIENTS, SHAPE_DEPTH - 1);
        after.updateNeighbourShapes(level, pos, Block.UPDATE_CLIENTS, SHAPE_DEPTH - 1);
        after.updateIndirectNeighbourShapes(level, pos, Block.UPDATE_CLIENTS, SHAPE_DEPTH - 1);
    }

    /** The chalk that closes around them. */
    public static void show(ServerLevel level, List<BlockPos> blocks) {
        blocks.forEach(pos -> dust(level, pos));
        level.playSound(null, blocks.getFirst(), SoundEvents.CALCITE_PLACE, SoundSource.BLOCKS, 1.0F, 0.8F);
    }

    private static void dust(ServerLevel level, BlockPos pos) {
        Vec3 middle = Vec3.atCenterOf(pos);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CALCITE.defaultBlockState()), middle.x, middle.y, middle.z, DUST, 0.4D, 0.4D, 0.4D, 0.02D);
    }

    /**
     * A sealed block goes from its place, so it is an item. The rule against drops does not count here, because what is in it
     * would be out of reach.
     */
    static void taken(ServerLevel level, BlockPos pos, SealedBlockEntity seal) {
        GlobalPos here = SealVault.home(level, pos);
        if (here.equals(quiet)) {
            return;
        }
        SealedContent content = seal.registered(level);
        if (away(level, content.number(), here).isPresent()) {
            return;
        }
        SealVault.get(level.getServer()).release(content.number());
        ItemStack stack = content.item();
        ItemEntity item = new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 0.25D, pos.getZ() + 0.5D, stack);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }
}
