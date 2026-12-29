package com.mathmod.screen;

import com.mathmod.block.RitualSheetBlockEntity;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.Judgement;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.errand.Carrier;
import com.mathmod.errand.ErrandPost;
import com.mathmod.errand.ErrandReport;
import com.mathmod.errand.ItemStock;
import com.mathmod.errand.LogicPost;
import com.mathmod.errand.NetworkWords;
import com.mathmod.network.NetworkBoardPayload;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModMenus;
import com.mathmod.ritual.NetworkCenter;
import com.mathmod.ritual.NetworkCenters;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * The screen of a board. The server tells what the store has and how the errands go, and does what the player asks. What a
 * player moves by hand here costs nothing, as with an open chest.
 */
public final class NetworkBoardMenu extends AbstractContainerMenu {
    /** What a player can ask for. */
    public enum Request {
        /** A stack to the cursor. */
        TAKE,
        /** Half of a stack to the cursor. */
        TAKE_HALF,
        /** A stack to the inventory of the player. */
        TAKE_AWAY,
        /** What the cursor holds, to the store. */
        PUT,
        PUT_ONE,
        /** Turns an errand on or off. */
        SWITCH,
        /** One dot more or less for its amount. */
        MORE,
        LESS,
        /** An eighth of a stack more of what an errand makes, once. */
        ORDER,
        ORDER_STACK,
        /** Forgets what was asked for. */
        CANCEL
    }

    public static final int INVENTORY_X = 70;
    public static final int INVENTORY_Y = 144;
    /** Kinds of items in one message to a client. */
    private static final int KINDS_IN_A_MESSAGE = 128;
    /** Ticks between two looks at the store. */
    private static final int LOOK_TICKS = 5;

    private final BlockPos pos;
    private final Player player;
    private final ContainerLevelAccess access;
    /** False while the screen shows something else in the place of the inventory. Only the client changes it. */
    private boolean slotsShown = true;

    // What the client knows already.
    private ItemStock told = ItemStock.empty();
    private NetworkBoardPayload.State toldState;
    private int ticks;

    public NetworkBoardMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(containerId, inventory, data.readBlockPos());
    }

    public NetworkBoardMenu(int containerId, Inventory inventory, BlockPos pos) {
        super(ModMenus.NETWORK_BOARD.get(), containerId);
        this.pos = pos;
        this.player = inventory.player;
        this.access = ContainerLevelAccess.create(inventory.player.level(), pos);
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new BoardSlot(inventory, 9 + row * 9 + column, INVENTORY_X + column * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new BoardSlot(inventory, column, INVENTORY_X + column * 18, INVENTORY_Y + 58));
        }
    }

    private final class BoardSlot extends Slot {
        private BoardSlot(Inventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean isActive() {
            return slotsShown;
        }
    }

    public void showSlots(boolean shown) {
        slotsShown = shown;
    }

    private Optional<NetworkCenter> center() {
        return player.level() instanceof ServerLevel level ? NetworkCenters.of(level, pos) : Optional.empty();
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.NETWORK_BOARD.get());
    }

    // ---- what the client sees

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (player instanceof ServerPlayer && ticks++ % LOOK_TICKS == 0) {
            tell();
        }
    }

    /** True when one of the lines that the player was last told about is written there. */
    public boolean shows(BlockPos written) {
        return toldState != null && toldState.lines().stream().anyMatch(line -> line.pos().equals(written));
    }

    /** Sends what changed since the last time. */
    private void tell() {
        ServerPlayer serverPlayer = (ServerPlayer) player;
        ServerLevel level = serverPlayer.serverLevel();
        Optional<NetworkCenter> center = center();
        ItemStock stock = center.map(lit -> ItemStock.of(lit.store().open(level))).orElseGet(ItemStock::empty);
        List<NetworkBoardPayload.Line> lines = center.map(lit -> lit.members().stream().flatMap(member -> Stream.concat(
                        member.values().posts().stream().map(post -> line(member, post)), member.posts().stream().map(post -> line(member, post))))
                .limit(NetworkBoardPayload.MOST_LINES).toList()).orElse(List.of());
        NetworkBoardPayload.State state = new NetworkBoardPayload.State(center.isPresent(),
                center.map(lit -> lit.store().places().size()).orElse(0), stock.slots(), stock.used(), lines,
                center.map(lit -> lit.store().tanked(level).stream().limit(NetworkBoardPayload.MOST_TANKED).toList()).orElse(List.of()));
        List<ItemStock.Kind> changes = stock.since(told);
        if (changes.isEmpty() && state.equals(toldState)) {
            return;
        }
        told = stock;
        toldState = state;
        int sent = 0;
        do {
            List<ItemStock.Kind> part = changes.subList(sent, Math.min(changes.size(), sent + KINDS_IN_A_MESSAGE));
            PacketDistributor.sendToPlayer(serverPlayer, new NetworkBoardPayload(containerId, state, List.copyOf(part)));
            sent += KINDS_IN_A_MESSAGE;
        } while (sent < changes.size());
    }

    private static NetworkBoardPayload.Line line(NetworkCenter center, ErrandPost post) {
        ErrandReport report = center.report(post.pos(), post.index());
        return new NetworkBoardPayload.Line(post.pos(), post.index(), post.sheet(), post.errand().what(),
                NetworkWords.brief(post.errand()), NetworkWords.errand(post.errand()), report, center.off(post.pos(), post.index()), ErrandPost.dial(post.errand()).map(ErrandPost::dots).orElse(0),
                post.errand().kind() == Errand.Kind.MAKE && !post.errand().burns() && !post.errand().condenses() ? center.ordered(post.pos(), post.index()) : NetworkBoardPayload.Line.NO_ORDERS);
    }

    /** A judgement speaks of many things, so its line has the symbol of what it becomes. */
    private static NetworkBoardPayload.Line line(NetworkCenter center, LogicPost post) {
        Judgement judgement = post.judgement();
        if (post.list() != null) {
            return new NetworkBoardPayload.Line(post.pos(), post.id().index(), post.sheet(), post.list().source(), NetworkWords.briefList(post.list()), NetworkWords.list(post.list()),
                    center.report(post.pos(), post.id().index()), center.off(post.pos(), post.id().index()), 0, NetworkBoardPayload.Line.NO_ORDERS);
        }
        return new NetworkBoardPayload.Line(post.pos(), post.id().index(), post.sheet(),
                judgement == null ? post.count().what() : new Mark(Spot.CENTER, switch (post.results().getFirst()) {
                    case Errand.Result.Signal ignored -> Sign.SIGNAL;
                    case Errand.Result.Call ignored -> Sign.CALL;
                    default -> Sign.NOTE;
                }, 0),
                judgement == null ? NetworkWords.brief(post.count()) : NetworkWords.briefJudgement(judgement),
                judgement == null ? NetworkWords.errand(post.count()) : NetworkWords.judgement(judgement),
                center.report(post.pos(), post.id().index()), center.off(post.pos(), post.id().index()), 0, NetworkBoardPayload.Line.NO_ORDERS);
    }

    // ---- what the player asks for

    /** @param kind only for what is taken from the store */
    public void ask(Request request, ItemStack kind, BlockPos of, int index) {
        ServerPlayer serverPlayer = (ServerPlayer) player;
        ServerLevel level = serverPlayer.serverLevel();
        NetworkCenter center = center().orElse(null);
        if (center == null) {
            return;
        }
        List<IItemHandler> store = center.store().open(level);
        switch (request) {
            case TAKE, TAKE_HALF -> takeToCursor(store, kind, request == Request.TAKE_HALF);
            case TAKE_AWAY -> {
                ItemStack taken = Carrier.take(store, kind, kind.getMaxStackSize());
                player.getInventory().add(taken);
                give(Carrier.put(store, taken));
            }
            case PUT, PUT_ONE -> {
                ItemStack held = getCarried();
                int count = request == Request.PUT ? held.getCount() : Math.min(1, held.getCount());
                ItemStack left = Carrier.put(store, held.copyWithCount(count));
                setCarried(held.copyWithCount(held.getCount() - count + left.getCount()));
            }
            // Those that do not have it do nothing.
            case SWITCH -> center.members().forEach(member -> member.turn(of, index));
            case ORDER, ORDER_STACK, CANCEL -> center.members().forEach(member -> member.posts().stream().filter(post -> post.pos().equals(of) && post.index() == index).findFirst()
                    .ifPresent(post -> member.order(of, index, request == Request.CANCEL ? -NetworkCenter.MOST_ORDERED
                            : ErrandPost.stack(post.errand().what()) / (request == Request.ORDER ? Mark.MOST_DOTS : 1))));
            case MORE, LESS -> center.members().stream().flatMap(member -> member.posts().stream()).filter(post -> post.pos().equals(of) && post.index() == index).findFirst()
                    .ifPresent(post -> change(level, post, request == Request.MORE ? 1 : -1));
        }
        broadcastChanges();
        tell();
    }

    /** The cursor may hold some of the same already. */
    private void takeToCursor(List<IItemHandler> store, ItemStack kind, boolean half) {
        ItemStack held = getCarried();
        if (kind.isEmpty() || !held.isEmpty() && !ItemStack.isSameItemSameComponents(held, kind)) {
            return;
        }
        int stack = kind.getMaxStackSize();
        int there = Carrier.count(store, stored -> ItemStack.isSameItemSameComponents(stored, kind));
        int wanted = half ? (Math.min(stack, there) + 1) / 2 : stack;
        ItemStack taken = Carrier.take(store, kind, Math.min(wanted, stack - held.getCount()));
        if (!taken.isEmpty()) {
            setCarried(taken.copyWithCount(held.getCount() + taken.getCount()));
        }
    }

    /** For what has no place any more. */
    private void give(ItemStack stack) {
        if (!stack.isEmpty()) {
            player.drop(stack, false);
        }
    }

    /** From the inventory of the player to the store. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (player instanceof ServerPlayer serverPlayer && slot.hasItem()) {
            center().ifPresent(center -> {
                slot.setByPlayer(Carrier.put(center.store().open(serverPlayer.serverLevel()), slot.getItem().copy()));
                tell();
            });
        }
        return ItemStack.EMPTY;
    }

    /** Draws the same symbol with other dots, where the errand is written. */
    private static void change(ServerLevel level, ErrandPost post, int by) {
        Mark mark = ErrandPost.dial(post.errand()).orElse(null);
        int dots = mark == null ? 0 : ErrandPost.dots(mark) + by;
        if (mark == null || dots < 1 || dots > Mark.MOST_DOTS) {
            return;
        }
        Mark next = new Mark(mark.spot(), mark.sign(), dots, mark.matter());
        BlockEntity entity = level.getBlockEntity(post.pos());
        if (entity instanceof RuneAnchorBlockEntity anchor) {
            ChalkDrawing.Drawn drawn = anchor.drawing().mark(anchor.hand().map(hand -> hand.real(next)).orElse(next));
            if (drawn.problem() == null) {
                anchor.setDrawing(drawn.drawing());
            }
        } else if (entity instanceof RitualSheetBlockEntity sheet) {
            ChalkDrawing.Drawn drawn = sheet.drawing().mark(next);
            if (drawn.problem() == null) {
                sheet.copy(drawn.drawing());
            }
        }
    }
}
