package com.mathmod.terrain;

import com.mathmod.errand.Carrier;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.CirclePrice;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import com.mathmod.terrain.TerrainRefusal.Why;
import com.mathmod.terrain.TerrainWork.Plan;
import com.mathmod.terrain.TerrainWork.Receipt;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * P14-B, experimental: a dig that is too long for one tick. It goes from place to place in a fixed order, a few blocks in each
 * beat, and each block is whole by itself: paid, taken and in the chest. An Anchor keeps it, calls {@link #beat} once a second,
 * and saves it. The drill of Archimedes is made of it, and so is what a small
 * drawing carries to a chest, or turns into other blocks where they stand.
 *
 * <p>It remembers how many places it has passed, and never goes back to them. So what falls into the dug part, or what somebody
 * builds there, stays.
 */
public final class LongDig {
    /** The most places that one beat looks at, since most of a cave is air. */
    static final int MOST_LOOKS = 256;
    /** Beats between two tries while something is missing. */
    static final int LOOK_BEATS = 5;
    private static final int MOST_PACE = 16;
    private static final String KEY = "ritual.mathmod.dig.";
    private static final String DIGGER_TAG = "digger";
    private static final String SHAPE_TAG = "shape";
    private static final String NEXT_TAG = "next";
    private static final String TAKEN_TAG = "taken";
    private static final String LEFT_TAG = "left";
    private static final String PAID_TAG = "paid";
    /** Leaves alone what may not go: liquids, chests and the like. Only a protected place ends the dig. */
    public static final Set<Why> AROUND = Set.copyOf(EnumSet.of(Why.FLUID, Why.WORKING, Why.UNBREAKABLE, Why.TOO_HARD, Why.ATTACHED, Why.OUTSIDE));
    /** The same, and also goes around protected places. For blocks that lie far from each other. */
    public static final Set<Why> AROUND_ALL = Set.copyOf(EnumSet.of(Why.FLUID, Why.WORKING, Why.UNBREAKABLE, Why.TOO_HARD, Why.ATTACHED, Why.OUTSIDE, Why.PROTECTED));

    /** Where the harvest goes, and where comes from what stands there afterwards. */
    public interface Store {
        /** Asked for anew for each block: somebody may break a chest at any time. @return nothing while there is none */
        List<IItemHandler> open(ServerLevel level);

        /** What the dig says while nothing opens. */
        Component missing(ServerLevel level);

        /** What it says while nothing fits. */
        TerrainRefusal full();
    }

    /** One place: a chest, or a Chamber. Anything that opens to a hopper. */
    public record Chest(BlockPos pos) implements Store {
        @Override
        public List<IItemHandler> open(ServerLevel level) {
            IItemHandler chest = level.isLoaded(pos) ? level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null) : null;
            return chest == null ? List.of() : List.of(chest);
        }

        @Override
        public Component missing(ServerLevel level) {
            return at(level.isLoaded(pos) ? "waits_chest" : "waits_chest_far", pos);
        }

        @Override
        public TerrainRefusal full() {
            return TerrainRefusal.at(Why.FULL, pos);
        }
    }

    /**
     * What stands in the place of a block afterwards.
     *
     * @param item one of these comes out of the store for each
     * @param left {@code null} when the old block is harvested. Otherwise the old block itself becomes the new one, and this is all
     *             that the store gets, if anything
     */
    public record Filling(ItemStack item, BlockState state, @Nullable ItemStack left) {
        /** Another block, out of the store. */
        public Filling(ItemStack item, BlockState state) {
            this(item, state, null);
        }

        /** The same block, turned into another one. */
        public static Filling turned(BlockState state, ItemStack left) {
            return new Filling(ItemStack.EMPTY, state, left);
        }

        private boolean stores() {
            return left == null || !left.isEmpty();
        }
    }

    /** Something that each block costs beside the price of so many. */
    public interface Toll {
        Toll NONE = new Toll() {
            @Override
            public Optional<Component> lacks(ServerLevel level, BlockState block) {
                return Optional.empty();
            }

            @Override
            public void spend(BlockState block) {
            }
        };

        /** Asked before a block. @return what is missing */
        Optional<Component> lacks(ServerLevel level, BlockState block);

        /** Told after it. */
        void spend(BlockState block);
    }

    /**
     * What to dig. It has to be the same after the world is loaded again. When it is another one, the dig starts anew.
     *
     * @param places in the order in which they go
     * @param price  of so many blocks
     * @param takes  the blocks that are meant. All others are passed over
     * @param pace   blocks in one beat, up to {@link #MOST_PACE}
     * @param leaves why it leaves a block and goes on. For everything else it waits there
     * @param fills  what stands there afterwards. Nothing for a hole
     * @param again  true when somebody looks for more places after these. Then other places go on with the same count, and at
     *               their end it says nothing and is still lit
     * @param toll   nobody who builds for free is asked for it
     */
    public record Order(List<BlockPos> places, double hardest, Store store, CirclePrice price, int blocks, Predicate<BlockState> takes, int pace, Set<Why> leaves,
                        Function<BlockState, Optional<Filling>> fills, boolean again, Toll toll) {
        public Order {
            places = List.copyOf(places);
            pace = Math.clamp(pace, 0, MOST_PACE);
        }

        /** To one chest, for the price of the drill of Archimedes, and it leaves holes. */
        public Order(List<BlockPos> places, double hardest, BlockPos chest, CirclePrice price, Predicate<BlockState> takes, int pace, Set<Why> leaves) {
            this(places, hardest, new Chest(chest), price, Prices.ARCHIMEDES_BLOCKS.count(), takes, Math.min(pace, Ranges.DRILL_PACE.count()), leaves, any -> Optional.empty(), false, Toll.NONE);
        }

        /** Everything, as fast as it goes. It waits before what may not go. */
        public Order(List<BlockPos> places, double hardest, BlockPos chest, CirclePrice price) {
            this(places, hardest, chest, price, any -> true, Ranges.DRILL_PACE.count(), Set.of());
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
    /** Blocks that it was to take, and could not. */
    private int left;

    // Not saved, because it is found again.
    /** Beats until it tries again. */
    private int rest;
    private Component waits;
    private boolean ended;

    /** Starts, or goes on where it was stopped. */
    public void start(ServerPlayer player) {
        digger = player.getUUID();
        ended = false;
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

    public boolean isDigger(Player player) {
        return player.getUUID().equals(digger);
    }

    /** Whose hand digs, while they are here. Without them it stands still. */
    public Optional<ServerPlayer> hand(ServerLevel level) {
        return Optional.ofNullable(digger).map(level.getServer().getPlayerList()::getPlayer).filter(player -> player.serverLevel() == level);
    }

    /** Forgets how far it came. What is paid stays paid. */
    public void begin() {
        shape = 0;
        next = 0;
        taken = 0;
        left = 0;
    }

    /** Blocks that are paid for and not yet taken. */
    public int paid() {
        return paid;
    }

    /** True when it is somewhere on this way, and would not begin anew. */
    public boolean goesOn(List<BlockPos> places) {
        return next > 0 && shape == places.hashCode();
    }

    /** What keeps it from going on. */
    public Optional<Component> waits() {
        return Optional.ofNullable(waits);
    }

    /** True after the beat that came to the end of its places, and not when something stopped it. */
    public boolean ended() {
        return ended;
    }

    /** Blocks that it took since it began with these places. */
    public int taken() {
        return taken;
    }

    /** Blocks that it was to take, and left where they are. */
    public int left() {
        return left;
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
        ServerPlayer player = hand(level).orElse(null);
        if (player == null) {
            return false;
        }
        if (waits != null && --rest > 0) {
            return false;
        }
        CompoundTag old = save();
        if (shape != order.places().hashCode()) {
            int before = taken;
            begin();
            shape = order.places().hashCode();
            taken = order.again() ? before : 0;
        }
        ended = false;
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
        int refused = 0;
        for (int looks = 0; looks < MOST_LOOKS && gone.size() + refused < order.pace() && next < order.places().size(); looks++) {
            BlockPos pos = order.places().get(next);
            BlockState there = level.hasChunkAt(pos) ? level.getBlockState(pos) : null;
            if (there != null && !order.takes().test(there)) {
                next++;
                continue;
            }
            Filling filling = there == null ? null : order.fills().apply(there).orElse(null);
            Plan plan = Harvest.plan(level, player, pos, order.hardest(), filling == null ? Blocks.AIR.defaultBlockState() : filling.state());
            if (plan.refusal().filter(refusal -> refusal.why() == Why.NOTHING).isPresent()) {
                next++;
                continue;
            }
            if (plan.refusal().filter(refusal -> order.leaves().contains(refusal.why())).isPresent()) {
                next++;
                left++;
                continue;
            }
            if (plan.refusal().isPresent()) {
                return refused(player, plan.refusal().get());
            }
            boolean stores = filling == null || filling.stores();
            List<IItemHandler> store = stores ? order.store().open(level) : List.of();
            if (stores && store.isEmpty()) {
                return order.store().missing(level);
            }
            ItemStack filler = filling == null ? ItemStack.EMPTY : filling.item();
            if (!filler.isEmpty() && Carrier.count(store, stack -> ItemStack.isSameItemSameComponents(stack, filler)) == 0) {
                return refused(player, Harvest.noFiller(filler, pos));
            }
            Optional<Component> lacks = free ? Optional.empty() : order.toll().lacks(level, there);
            if (lacks.isPresent()) {
                return lacks.get();
            }
            if (!free && paid == 0) {
                ProgramExecutionResult payment = CirclePayment.dig(level, anchor, order.price());
                if (!payment.success()) {
                    return ProgramMessageComponents.executionResult(payment);
                }
                paid = order.blocks();
            }
            Receipt receipt = Harvest.take(level, player, plan, store, order.store().full(), filler, filling == null ? null : filling.left());
            if (!receipt.done() && receipt.refusal().filter(refusal -> refusal.why() == Why.PROTECTED && order.leaves().contains(Why.PROTECTED)).isPresent()) {
                // Other mods were asked, so this counts as one block of the beat.
                next++;
                left++;
                refused++;
                continue;
            }
            if (!receipt.done()) {
                return refused(player, receipt.refusal().orElseThrow());
            }
            gone.addAll(receipt.changes());
            next++;
            taken++;
            if (!free) {
                paid--;
                order.toll().spend(there);
            }
        }
        if (next == order.places().size() && order.again()) {
            // Another list follows, even if it is the same one.
            shape = 0;
            next = 0;
            ended = true;
        } else if (next == order.places().size()) {
            player.displayClientMessage(left == 0 ? Component.translatable(KEY + "done", taken) : Component.translatable(KEY + "done_left", taken, left), true);
            stop();
            ended = true;
            next = 0;
            taken = 0;
            left = 0;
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
        tag.putInt(LEFT_TAG, left);
        tag.putInt(PAID_TAG, paid);
        return tag;
    }

    public void load(CompoundTag tag) {
        digger = tag.hasUUID(DIGGER_TAG) ? tag.getUUID(DIGGER_TAG) : null;
        shape = tag.getInt(SHAPE_TAG);
        next = Math.max(0, tag.getInt(NEXT_TAG));
        taken = Math.max(0, tag.getInt(TAKEN_TAG));
        left = Math.max(0, tag.getInt(LEFT_TAG));
        paid = Math.clamp(tag.getInt(PAID_TAG), 0, (int) Math.max(Prices.ARCHIMEDES_BLOCKS.most(), Math.max(Prices.HAUL_BLOCKS.most(), Prices.TURN_BLOCKS.most())));
        waits = null;
    }
}
