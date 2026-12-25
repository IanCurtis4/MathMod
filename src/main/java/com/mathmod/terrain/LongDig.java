package com.mathmod.terrain;

import com.mathmod.program.CirclePayment;
import com.mathmod.program.CirclePrice;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.terrain.TerrainRefusal.Why;
import com.mathmod.terrain.TerrainWork.Plan;
import com.mathmod.terrain.TerrainWork.Receipt;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * P14-B, experimental: a dig that is too long for one tick. It goes from place to place in a fixed order, a few blocks in each
 * beat, and each block is whole by itself: paid, taken and in the chest. An Anchor keeps it, calls {@link #beat} once a second,
 * and saves it. No magic uses it yet: the drill of Archimedes will.
 *
 * <p>It remembers how many places it has passed, and never goes back to them. So what falls into the dug part, or what somebody
 * builds there, stays.
 */
public final class LongDig {
    /** The most blocks that one beat takes. */
    public static final int MOST_IN_BEAT = 16;
    /** The most places that one beat looks at, since most of a cave is air. */
    static final int MOST_LOOKS = 256;
    /** Blocks that one payment takes. */
    public static final int STACK = 64;
    /** Beats between two tries while something is missing. */
    static final int LOOK_BEATS = 5;
    private static final String KEY = "ritual.mathmod.dig.";
    private static final String DIGGER_TAG = "digger";
    private static final String SHAPE_TAG = "shape";
    private static final String NEXT_TAG = "next";
    private static final String TAKEN_TAG = "taken";
    private static final String PAID_TAG = "paid";

    /**
     * What to dig. It has to be the same after the world is loaded again. When it is another one, the dig starts anew.
     *
     * @param places in the order in which they go
     * @param chest  where the items go: a chest, or a Chamber. Anything that opens to a hopper
     * @param price  of {@link #STACK} blocks
     */
    public record Order(List<BlockPos> places, double hardest, BlockPos chest, CirclePrice price) {
        public Order {
            places = List.copyOf(places);
        }
    }

    /** Who started it, and whose hand digs. {@code null} while it stands still. */
    private UUID digger;
    /** Tells one list of places from another. */
    private int shape;
    /** The first place that it has not passed. */
    private int next;
    private int taken;
    /** Blocks that are already paid for. */
    private int paid;

    // Not saved, because it is found again.
    /** Beats until it tries again. */
    private int rest;
    private Component waits;

    /** Starts, or goes on where it was stopped. */
    public void start(ServerPlayer player) {
        digger = player.getUUID();
        waits = null;
    }

    /** What is dug stays so, and what is paid stays paid. */
    public void stop() {
        digger = null;
        waits = null;
    }

    /** True while it was told to dig, even if it waits for something. */
    public boolean digs() {
        return digger != null;
    }

    /** What keeps it from going on. */
    public Optional<Component> waits() {
        return Optional.ofNullable(waits);
    }

    /** Blocks that it took since it began with these places. */
    public int taken() {
        return taken;
    }

    /** Places that it passed. */
    public int passed() {
        return next;
    }

    /**
     * Once a second.
     *
     * @param anchor what pays lies around it
     * @return true when there is something new to save
     */
    public boolean beat(ServerLevel level, BlockPos anchor, Order order) {
        ServerPlayer player = digger == null ? null : level.getServer().getPlayerList().getPlayer(digger);
        if (player == null || player.serverLevel() != level) {
            return false;
        }
        if (waits != null && --rest > 0) {
            return false;
        }
        CompoundTag old = save();
        if (shape != order.places().hashCode()) {
            shape = order.places().hashCode();
            next = 0;
            taken = 0;
        }
        List<BlockChange> gone = new ArrayList<>();
        Component before = waits;
        waits = dig(level, anchor, order, player, gone);
        if (!gone.isEmpty()) {
            TerrainWork.show(level, new Receipt(gone, Optional.empty()));
        }
        rest = LOOK_BEATS;
        if (waits != null && !waits.equals(before)) {
            player.displayClientMessage(waits, true);
        }
        return !old.equals(save());
    }

    /** @return what keeps it from going on, or {@code null} */
    @Nullable
    private Component dig(ServerLevel level, BlockPos anchor, Order order, ServerPlayer player, List<BlockChange> gone) {
        boolean free = player.getAbilities().instabuild;
        for (int looks = 0; looks < MOST_LOOKS && gone.size() < MOST_IN_BEAT && next < order.places().size(); looks++) {
            Plan plan = Harvest.plan(level, player, order.places().get(next), order.hardest());
            if (plan.refusal().filter(refusal -> refusal.why() == Why.NOTHING).isPresent()) {
                next++;
                continue;
            }
            if (plan.refusal().isPresent()) {
                return refused(player, plan.refusal().get());
            }
            if (!level.isLoaded(order.chest())) {
                return at("waits_chest_far", order.chest());
            }
            // Asked for anew for each block: somebody may break the chest at any time.
            IItemHandler store = level.getCapability(Capabilities.ItemHandler.BLOCK, order.chest(), null);
            if (store == null) {
                return at("waits_chest", order.chest());
            }
            if (!free && paid == 0) {
                ProgramExecutionResult payment = CirclePayment.dig(level, anchor, order.price());
                if (!payment.success()) {
                    return ProgramMessageComponents.executionResult(payment);
                }
                paid = STACK;
            }
            Receipt receipt = Harvest.take(level, player, plan, List.of(store), order.chest());
            if (!receipt.done()) {
                return refused(player, receipt.refusal().orElseThrow());
            }
            gone.addAll(receipt.changes());
            next++;
            taken++;
            paid -= free ? 0 : 1;
        }
        if (next == order.places().size()) {
            player.displayClientMessage(Component.translatable(KEY + "done", taken), true);
            stop();
            next = 0;
            taken = 0;
        }
        return null;
    }

    /** A forbidden place, or one that magic broke, ends the dig. Everything else can be set right, so it waits. */
    @Nullable
    private Component refused(ServerPlayer player, TerrainRefusal refusal) {
        Component why = Component.translatable(refusal.messageKey(), refusal.messageArguments());
        if (refusal.why() != Why.PROTECTED && refusal.why() != Why.BROKEN) {
            return why;
        }
        player.displayClientMessage(refusal.why() == Why.BROKEN ? why : at("guarded", refusal.pos()), true);
        stop();
        return null;
    }

    private static Component at(String message, BlockPos pos) {
        return Component.translatable(KEY + message, pos.getX(), pos.getY(), pos.getZ());
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        if (digger != null) {
            tag.putUUID(DIGGER_TAG, digger);
        }
        tag.putInt(SHAPE_TAG, shape);
        tag.putInt(NEXT_TAG, next);
        tag.putInt(TAKEN_TAG, taken);
        tag.putInt(PAID_TAG, paid);
        return tag;
    }

    public void load(CompoundTag tag) {
        digger = tag.hasUUID(DIGGER_TAG) ? tag.getUUID(DIGGER_TAG) : null;
        shape = tag.getInt(SHAPE_TAG);
        next = Math.max(0, tag.getInt(NEXT_TAG));
        taken = Math.max(0, tag.getInt(TAKEN_TAG));
        paid = Math.clamp(tag.getInt(PAID_TAG), 0, STACK);
        waits = null;
    }
}
