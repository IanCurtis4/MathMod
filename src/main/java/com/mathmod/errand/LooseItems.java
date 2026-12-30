package com.mathmod.errand;

import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.program.AnchorPresetConfig;
import com.mathmod.ritual.PathBook;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * What lies on the floor inside of a circle, as an inventory that only gives. An item stays on the floor until the network has
 * said that it fits, so nothing is ever on the way.
 */
public final class LooseItems implements IItemHandler {
    /** How long an item has to lie there, in ticks. Whoever dropped it by mistake has this long to pick it up. */
    public static final int REST_TICKS = 100;
    /** How high over the floor it reaches, in blocks, and how far under it, for what sank into it a little. */
    public static final double HEIGHT = 2.0D;
    private static final double DEPTH = 0.5D;
    /** The most stacks that one drawing offers on one beat. This keeps the server quick, and is no rule of the game. */
    private static final int MOST_STACKS = 64;
    /** On what fell when a player died. */
    private static final String FALLEN_TAG = "mathmod_fell_with_a_player";
    /** Other mods put it on an item that nothing may pull. */
    private static final String STAY_TAG = "PreventRemoteMovement";
    private static final String THROWER_TAG = "Thrower";

    /** @param thrower who threw it, or {@code null} for what no hand threw */
    private record Loose(ItemEntity entity, UUID thrower) {
    }

    private final List<Loose> items;
    private final boolean kept;
    /** What was taken of what each person threw. */
    private final Map<UUID, ItemStack> taken = new HashMap<>();

    private LooseItems(List<Loose> items, boolean kept) {
        this.items = items;
        this.kept = kept;
    }

    /** @param pos the Anchor in the middle of the circle */
    static LooseItems around(ServerLevel level, BlockPos pos, Predicate<ItemStack> what, Senses senses) {
        double reach = level.getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor ? anchor.network().until() : 0.0D;
        Vec3 middle = Vec3.atBottomCenterOf(pos);
        AABB box = new AABB(middle.x - reach, middle.y - DEPTH, middle.z - reach, middle.x + reach, middle.y + HEIGHT, middle.z + reach);
        Set<ItemEntity> near = new LinkedHashSet<>(level.getEntitiesOfClass(ItemEntity.class, box, entity -> entity.isAlive() && what.test(entity.getItem())
                && Math.hypot(entity.getX() - middle.x, entity.getZ() - middle.z) <= reach && rests(entity)));
        // With a line out of the circle, what lies beside that line too.
        PathBook.here(level, pos).ifPresent(line -> near.addAll(line.beside(level, ItemEntity.class, entity -> entity.isAlive() && what.test(entity.getItem()) && rests(entity))));
        Set<BlockPos> altars = altars(level, pos, near);
        List<Loose> items = new ArrayList<>();
        Map<UUID, Boolean> signed = new HashMap<>();
        boolean kept = false;
        for (ItemEntity entity : near.stream().filter(entity -> altars.stream().noneMatch(altar -> offered(entity, altar)))
                .sorted(Comparator.comparingDouble(entity -> entity.distanceToSqr(middle))).toList()) {
            if (items.size() >= MOST_STACKS) {
                break;
            }
            UUID thrower = thrower(entity);
            if (thrower == null || signed.computeIfAbsent(thrower, person -> senses.signed(level, person))) {
                items.add(new Loose(entity, thrower));
            } else {
                kept = true;
            }
        }
        return new LooseItems(items, kept);
    }

    /** False for what is fresh, for what waits for one person, and for what somebody lost by dying. */
    private static boolean rests(ItemEntity entity) {
        return entity.getAge() >= REST_TICKS && !entity.hasPickUpDelay() && entity.getTarget() == null
                && !entity.getPersistentData().getBoolean(FALLEN_TAG) && !entity.getPersistentData().getBoolean(STAY_TAG);
    }

    /** The game keeps it, but only tells who it is while they are online. */
    private static UUID thrower(ItemEntity entity) {
        CompoundTag tag = new CompoundTag();
        entity.addAdditionalSaveData(tag);
        return tag.hasUUID(THROWER_TAG) ? tag.getUUID(THROWER_TAG) : null;
    }

    /** The other Anchors that may take one of these as a payment. */
    private static Set<BlockPos> altars(ServerLevel level, BlockPos pos, Set<ItemEntity> items) {
        int blocks = Mth.ceil(AnchorPresetConfig.sacrificeRadius()) + 1;
        Set<ChunkPos> chunks = new HashSet<>();
        for (ItemEntity item : items) {
            BlockPos at = item.blockPosition();
            ChunkPos.rangeClosed(new ChunkPos(at.offset(-blocks, 0, -blocks)), new ChunkPos(at.offset(blocks, 0, blocks))).forEach(chunks::add);
        }
        Set<BlockPos> found = new HashSet<>();
        for (ChunkPos at : chunks) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(at.x, at.z);
            if (chunk != null) {
                chunk.getBlockEntities().values().stream().filter(entity -> entity instanceof RuneAnchorBlockEntity anchor && !anchor.getBlockPos().equals(pos)
                        && (anchor.hasProgram() || !anchor.network().found())).forEach(entity -> found.add(entity.getBlockPos()));
            }
        }
        return found;
    }

    private static boolean offered(ItemEntity entity, BlockPos altar) {
        double size = 2.0D * AnchorPresetConfig.sacrificeRadius();
        return AABB.ofSize(Vec3.atCenterOf(altar), size, size, size).intersects(entity.getBoundingBox());
    }

    /** What falls with a player is theirs, whoever signed what. */
    public static void onDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof Player) {
            event.getDrops().forEach(drop -> drop.getPersistentData().putBoolean(FALLEN_TAG, true));
        }
    }

    /** True when something was left there because its owner did not sign. */
    boolean kept() {
        return kept;
    }

    /** The most that its stacks could hold, for an amount in eighths of the room. */
    int room() {
        return ErrandPost.MOST_ITEMS;
    }

    /** Whoever threw something and is there reads that the network has it. */
    void tell(ServerLevel level) {
        taken.forEach((person, stack) -> {
            Player player = level.getPlayerByUUID(person);
            if (player != null) {
                player.displayClientMessage(Component.translatable("errand.mathmod.gather.taken", stack.getHoverName(), stack.getCount()), true);
            }
        });
    }

    @Override
    public int getSlots() {
        return items.size();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        ItemEntity entity = items.get(slot).entity();
        return entity.isAlive() ? entity.getItem() : ItemStack.EMPTY;
    }

    /** Takes nothing. What an inventory gives back falls on the floor again. */
    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return stack;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        ItemStack there = getStackInSlot(slot);
        int most = Math.min(amount, Math.min(there.getCount(), there.getMaxStackSize()));
        if (most <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack given = there.copyWithCount(most);
        if (!simulate) {
            Loose loose = items.get(slot);
            // A new stack, because clients are only told about one that is another object.
            loose.entity().setItem(there.copyWithCount(there.getCount() - most));
            if (loose.entity().getItem().isEmpty()) {
                loose.entity().discard();
            }
            if (loose.thrower() != null) {
                taken.merge(loose.thrower(), given.copy(), (before, more) -> ItemStack.isSameItem(before, more) ? before.copyWithCount(before.getCount() + more.getCount()) : more);
            }
        }
        return given;
    }

    @Override
    public int getSlotLimit(int slot) {
        return ErrandPost.MOST_ITEMS;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return false;
    }
}
