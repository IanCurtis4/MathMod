package com.mathmod.ritual;

import com.mathmod.block.GreatArcs;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SolidPieces;
import com.mathmod.errand.Carrier;
import com.mathmod.errand.ItemPlace;
import com.mathmod.errand.ItemStore;
import com.mathmod.great.GreatProfile;
import com.mathmod.item.BlueprintGuide;
import com.mathmod.item.BlueprintSheets;
import com.mathmod.knowledge.Helpers;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.CirclePrice;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.registry.ModBlocks;
import com.mathmod.runes.ProgramQuantities;
import com.mathmod.solid.Node;
import com.mathmod.structure.AxisRows;
import com.mathmod.structure.AxisRows.Axis;
import com.mathmod.structure.AxisRows.Seen;
import com.mathmod.structure.Blueprint;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import com.mathmod.tables.RitualSwitch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * An empty Anchor with three rows of bars, which puts up the work of a plan in the room between them, as a Lathe puts up its solid:
 * from below, with blocks from a store, and only where nothing stands. It reads where a sheet shows its guide, and keeps no sheet.
 * Symbols, the plumb and the first touch of the work are left to a hand.
 */
public final class Plotter {
    public static final String KEY = "ritual.mathmod.plotter.";
    private static final String PAID_TAG = "paid";
    private static final String MADE_TAG = "made";
    private static final String RAISED_TAG = "raised";
    private static final String DRAWER_TAG = "drawer";
    private static final String FORM_TAG = "form";
    private static final String AT_TAG = "at";
    /** Beats between two tries while something is missing. */
    private static final int LOOK_BEATS = 5;
    /** Dots of a rehearsal. */
    private static final int MOST_DOTS = 256;

    private enum Part { NODE, BAR, BLOCK }

    private record Place(BlockPos pos, Part part) {
    }

    /** What stands at a place of the work. */
    private enum There { RIGHT, EMPTY, TAKEN, UNKNOWN }

    /** Blocks that are already paid for. */
    private int paid;
    /** Blocks that were put up since it was started. */
    private int made;
    /** The same since it read this work, however often it was stopped. */
    private int raised;
    /** Who started it, and whose hand puts up the blocks. {@code null} while it stands still. */
    @Nullable
    private UUID drawer;
    /** As large and as turned as the sheet showed it. */
    @Nullable
    private Blueprint form;
    /** The Anchor of the work. */
    @Nullable
    private BlockPos at;

    // Not saved, because what is already built is found again.
    private List<Place> places;
    private int beats;
    private Component waits;
    private boolean shines;

    // ---- its rows

    /** The rows that leave this place, whatever the Anchor there says. */
    public static Optional<AxisRows> rows(Level level, BlockPos anchor) {
        return AxisRows.read((x, y, z) -> {
            BlockPos pos = anchor.offset(x, y, z);
            return !level.isLoaded(pos) ? Seen.UNKNOWN : level.getBlockState(pos).is(ModBlocks.CHALK_BAR.get()) ? Seen.BAR : Seen.OTHER;
        }, Ranges.PLOTTER_REACH.count());
    }

    /** True for a bar of a Plotter, which is no part of a piece in the air. */
    public static boolean isRow(Level level, BlockPos bar) {
        for (Direction way : Direction.values()) {
            if (way == Direction.UP) {
                continue;
            }
            BlockPos.MutableBlockPos pos = bar.mutable();
            for (int i = 0; i < Ranges.PLOTTER_REACH.count() && level.isLoaded(pos) && level.getBlockState(pos).is(ModBlocks.CHALK_BAR.get()); i++) {
                pos.move(way);
            }
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof RuneAnchorBlockEntity anchor && anchor.isPlotter()) {
                BlockPos from = bar.subtract(pos);
                if (rows(level, pos).filter(rows -> rows.holds(new Node(from.getX(), from.getY(), from.getZ()))).isPresent()) {
                    return true;
                }
            }
        }
        return false;
    }

    // ---- what it does

    /** True while it was told to draw, even if it waits for something. */
    public boolean draws() {
        return drawer != null;
    }

    public boolean shines() {
        return shines;
    }

    /** A sheet that shows its work somewhere else, on this Anchor. The sheet stays in the hand. */
    public void read(ServerPlayer player, ItemStack sheet, RuneAnchorBlockEntity anchor) {
        ServerLevel level = player.serverLevel();
        if (!level.mayInteract(player, anchor.getBlockPos())) {
            return;
        }
        if (draws()) {
            tell(player, Component.translatable(KEY + "busy"));
            return;
        }
        BlueprintGuide guide = BlueprintSheets.guide(sheet);
        Blueprint shown = BlueprintSheets.shown(sheet).orElse(null);
        BlockPos there = guide.anchor().filter(pos -> pos.dimension().equals(level.dimension())).map(GlobalPos::pos).filter(pos -> !pos.equals(anchor.getBlockPos())).orElse(null);
        if (shown == null || there == null) {
            tell(player, Component.translatable(shown == null ? BlueprintSheets.KEY + "later" : KEY + "first_there"));
            return;
        }
        raised = shown.equals(form) && there.equals(at) ? raised : 0;
        form = shown;
        at = there;
        places = null;
        made = 0;
        anchor.setChanged();
        level.playSound(null, anchor.getBlockPos(), SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1.0F, 1.0F);
        if (!RitualSwitch.PLOTTER.on()) {
            player.sendSystemMessage(RitualSwitch.PLOTTER.line());
        }
        describe(player, anchor).forEach(player::sendSystemMessage);
    }

    /** Starts, or stops. What was put up stays, and so does what was paid. A refusal costs nothing. */
    public ProgramExecutionResult touch(ServerLevel level, RuneAnchorBlockEntity anchor, @Nullable ServerPlayer toucher) {
        BlockPos pos = anchor.getBlockPos();
        if (draws()) {
            halt();
            level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.4F, 0.4F);
            return new ProgramExecutionResult(true, KEY + "stopped", List.of(made), Map.of(), Map.of());
        }
        if (toucher == null) {
            return ProgramExecutionResult.failure("block.mathmod.rune_anchor.circle.needs_player");
        }
        Optional<ProgramExecutionResult> no = Helpers.refusal(toucher, Helpers.SCALE).or(() -> problem(level, pos));
        if (no.isPresent()) {
            return no.get();
        }
        List<Place> open = places().stream().filter(place -> there(level, place) != There.RIGHT).toList();
        if (open.isEmpty()) {
            return failure("nothing");
        }
        if (!creative(toucher)) {
            Place first = open.stream().filter(place -> there(level, place) == There.EMPTY).findFirst().orElse(null);
            if (first != null && material(level, first, store(level, pos)).isEmpty()) {
                return failure("waits_blocks", name(first.part()));
            }
            Optional<ProgramExecutionResult> unpaid = paid > 0 ? Optional.empty() : CirclePayment.refusal(level, pos, price());
            if (unpaid.isPresent()) {
                return unpaid.get();
            }
        }
        drawer = toucher.getUUID();
        made = 0;
        beats = 0;
        waits = null;
        shines = true;
        level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.6F, 0.6F);
        return new ProgramExecutionResult(true, KEY + "starts", List.of(open.size()), Map.of(), Map.of());
    }

    /** The Anchor says something else now. */
    public void forget() {
        halt();
    }

    private void halt() {
        drawer = null;
        shines = false;
        waits = null;
        beats = 0;
    }

    /** @return true when there is something new to save */
    public boolean beat(ServerLevel level, RuneAnchorBlockEntity anchor) {
        if (drawer == null || !RitualSwitch.PLOTTER.on()) {
            shines = false;
            return false;
        }
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(drawer);
        if (player == null || player.serverLevel() != level) {
            shines = false;
            return false;
        }
        boolean look = beats++ % LOOK_BEATS == 0;
        if (waits != null && !look) {
            return false;
        }
        BlockPos pos = anchor.getBlockPos();
        Component before = waits;
        AxisRows rows = rows(level, pos).orElse(null);
        if (rows != null && !rows.whole() || at != null && !level.isLoaded(at)) {
            waits = Component.translatable(KEY + "waits_far");
        } else {
            ProgramExecutionResult end = !anchor.isPlotter() ? failure("fell") : Helpers.refusal(player, Helpers.SCALE).or(() -> problem(level, pos)).orElse(null);
            if (end != null) {
                halt();
                player.sendSystemMessage(ProgramMessageComponents.executionResult(end));
                return true;
            }
            waits = draw(level, pos, player);
        }
        shines = drawer != null && waits == null;
        if (waits != null && !waits.equals(before)) {
            tell(player, waits);
        }
        return true;
    }

    /**
     * Puts up at most as many blocks as {@link Ranges#PLOTTER_PACE} says, from the lowest layer that is not whole.
     *
     * @return what keeps it from going on, or {@code null}
     */
    @Nullable
    private Component draw(ServerLevel level, BlockPos anchor, ServerPlayer player) {
        boolean free = creative(player);
        List<IItemHandler> store = free ? List.of() : store(level, anchor);
        Map<Part, ItemStack> found = new EnumMap<>(Part.class);
        Component missing = null;
        int layer = Integer.MIN_VALUE;
        int put = 0;
        BlockPos last = null;
        for (Place place : places()) {
            BlockPos pos = place.pos();
            if (pos.getY() != layer && missing != null) {
                break;
            }
            layer = pos.getY();
            There there = there(level, place);
            if (there == There.RIGHT) {
                continue;
            }
            if (there != There.EMPTY) {
                missing = Component.translatable(KEY + (there == There.UNKNOWN ? "waits_far" : "waits_taken"), pos.getX(), pos.getY(), pos.getZ());
                continue;
            }
            if (put == Ranges.PLOTTER_PACE.count()) {
                show(level, anchor, last);
                return null;
            }
            ItemStack kind = free ? given(place.part()) : found.computeIfAbsent(place.part(), any -> material(level, place, store));
            if (kind.isEmpty()) {
                missing = Component.translatable(KEY + "waits_blocks", name(place.part()));
                continue;
            }
            BlockState state = ((BlockItem) kind.getItem()).getBlock().defaultBlockState();
            if (!CavalieriLathe.mayPut(level, player, pos, state)) {
                return guarded(player);
            }
            if (!level.isUnobstructed(null, state.getCollisionShape(level, pos).move(pos.getX(), pos.getY(), pos.getZ()))) {
                missing = Component.translatable(KEY + "waits_way");
                continue;
            }
            if (!free && paid == 0) {
                ProgramExecutionResult payment = CirclePayment.turn(level, anchor, price());
                if (!payment.success()) {
                    if (last != null) {
                        show(level, anchor, last);
                    }
                    return ProgramMessageComponents.executionResult(payment);
                }
                paid = Prices.PLOTTER_BLOCKS.count();
            }
            ItemStack taken = free ? kind : Carrier.take(store, kind, 1);
            if (taken.isEmpty()) {
                // That was the last of its kind. Another one may serve.
                found.put(place.part(), material(level, place, store));
                taken = found.get(place.part()).isEmpty() ? ItemStack.EMPTY : Carrier.take(store, found.get(place.part()), 1);
                if (taken.isEmpty()) {
                    missing = Component.translatable(KEY + "waits_blocks", name(place.part()));
                    continue;
                }
                state = ((BlockItem) taken.getItem()).getBlock().defaultBlockState();
            }
            if (!CavalieriLathe.put(level, pos, state, player)) {
                if (!free) {
                    Block.popResource(level, anchor.above(), Carrier.put(store, taken));
                }
                return guarded(player);
            }
            if (!free) {
                paid--;
            }
            made++;
            raised++;
            put++;
            last = pos;
        }
        if (last != null) {
            show(level, anchor, last);
        }
        if (missing == null) {
            player.sendSystemMessage(Component.translatable(KEY + (form.isPiece() ? "done" : form.figure().isPresent() ? "done_figure" : "done_arc"), made));
            level.playSound(null, anchor, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.2F);
            if (raised * 2 >= places().size()) {
                // The last block of a work that hands built is no work of a Plotter.
                Helpers.finishedWork(player);
            }
            raised = 0;
            halt();
        }
        return missing;
    }

    @Nullable
    private Component guarded(ServerPlayer player) {
        halt();
        tell(player, Component.translatable(KEY + "guarded"));
        return null;
    }

    // ---- its work

    /** From the lowest one up. */
    private List<Place> places() {
        if (places == null) {
            Stream<Place> all = form.isPiece() ? Stream.concat(form.nodes().stream().map(node -> new Place(SolidPieces.place(at, node), Part.NODE)),
                    form.bars().stream().map(bar -> new Place(SolidPieces.place(at, bar), Part.BAR)))
                    : form.profile().orElseThrow().cells().stream().map(cell -> new Place(GreatArcs.place(at, form.profile().orElseThrow(), cell), Part.BLOCK));
            places = all.sorted(Comparator.comparingInt((Place place) -> place.pos().getY()).thenComparing(Place::pos)).toList();
        }
        return places;
    }

    private static There there(ServerLevel level, Place place) {
        if (!level.isLoaded(place.pos())) {
            return There.UNKNOWN;
        }
        BlockState state = level.getBlockState(place.pos());
        return switch (place.part()) {
            case NODE -> SolidPieces.isNode(state);
            case BAR -> state.is(ModBlocks.CHALK_BAR.get());
            case BLOCK -> GreatArcs.fits(level, place.pos(), state);
        } ? There.RIGHT : CavalieriLathe.empty(level, place.pos()) ? There.EMPTY : There.TAKEN;
    }

    /** Why nothing could be put up there. */
    private Optional<ProgramExecutionResult> problem(ServerLevel level, BlockPos anchor) {
        if (form == null || at == null) {
            return Optional.of(failure("no_plan"));
        }
        if (!level.isLoaded(at)) {
            return Optional.of(failure("waits_far"));
        }
        if (!(level.getBlockEntity(at) instanceof RuneAnchorBlockEntity work)) {
            return Optional.of(failure("gone"));
        }
        if (form.isPiece() ? work.solid().isPresent() : work.profile().filter(GreatProfile::stands).isPresent()) {
            return Optional.of(failure("stands"));
        }
        if (!form.isPiece() && work.profile().filter(form.profile().orElseThrow()::equals).isEmpty()) {
            return Optional.of(failure("changed"));
        }
        AxisRows rows = rows(level, anchor).filter(AxisRows::whole).orElse(null);
        return rows == null ? Optional.of(failure("waits_far")) : rows.fault(places().stream().map(place -> place.pos().subtract(anchor)).map(pos -> new Node(pos.getX(), pos.getY(), pos.getZ())).toList())
                .map(fault -> fault.needs() == 0 ? failure("near", way(rows, fault.axis()), AxisRows.APART) : failure("short", way(rows, fault.axis()), fault.has(), fault.needs()));
    }

    private static Component way(AxisRows rows, Axis axis) {
        Direction way = switch (axis) {
            case SIDE -> rows.side() > 0 ? Direction.EAST : Direction.WEST;
            case FRONT -> rows.front() > 0 ? Direction.SOUTH : Direction.NORTH;
            case UP -> Direction.UP;
        };
        return Component.translatable(KEY + "way." + way.getSerializedName());
    }

    // ---- its blocks

    /** What touches the Anchor, or without any, the store of its network. */
    private static List<IItemHandler> store(ServerLevel level, BlockPos anchor) {
        // The offerings of another Anchor are no chest.
        List<IItemHandler> beside = ItemStore.of(level, ItemPlace.around(anchor).stream().filter(place -> level.isLoaded(place.pos())
                && (!(level.getBlockEntity(place.pos()) instanceof RuneAnchorBlockEntity other) || other.isChamber())).toList()).open(level);
        return !beside.isEmpty() ? beside : NetworkCenters.of(level, anchor).filter(NetworkCenter::works).map(center -> center.store().open(level)).orElse(List.of());
    }

    private static boolean serves(ServerLevel level, Place place, ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem item)) {
            return false;
        }
        BlockState state = item.getBlock().defaultBlockState();
        boolean bar = state.is(ModBlocks.CHALK_BAR.get());
        return switch (place.part()) {
            case NODE -> SolidPieces.isNode(state);
            case BAR -> bar;
            case BLOCK -> !bar && !state.is(ModBlocks.CHALK_NODE.get()) && GreatArcs.fits(level, place.pos(), state);
        };
    }

    /** One of the first kind in the store that serves there. */
    private static ItemStack material(ServerLevel level, Place place, List<IItemHandler> store) {
        for (IItemHandler handler : store) {
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack stack = handler.getStackInSlot(slot);
                if (!stack.isEmpty() && serves(level, place, stack)) {
                    return stack.copyWithCount(1);
                }
            }
        }
        return ItemStack.EMPTY;
    }

    /** What somebody in creative mode gets without a store. */
    private static ItemStack given(Part part) {
        return new ItemStack(switch (part) {
            case NODE -> ModBlocks.CHALK_NODE.get();
            case BAR -> ModBlocks.CHALK_BAR.get();
            case BLOCK -> Blocks.STONE;
        });
    }

    private static Component name(Part part) {
        return Component.translatable(KEY + "part." + part.name().toLowerCase(Locale.ROOT));
    }

    // ---- what it shows and says

    private static void show(ServerLevel level, BlockPos anchor, BlockPos last) {
        BlockState state = level.getBlockState(last);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), last.getX() + 0.5D, last.getY() + 0.5D, last.getZ() + 0.5D, 12, 0.4D, 0.4D, 0.4D, 0.0D);
        level.playSound(null, last, state.getSoundType(level, last, null).getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
        level.playSound(null, anchor, SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.BLOCKS, 0.4F, 1.0F);
    }

    private static void tell(ServerPlayer player, Component message) {
        player.displayClientMessage(message, true);
    }

    /** The rehearsal, which costs nothing: what it would put up, what the store lacks for it and the price. Its places shine. */
    public List<Component> describe(ServerPlayer player, RuneAnchorBlockEntity anchor) {
        ServerLevel level = player.serverLevel();
        BlockPos pos = anchor.getBlockPos();
        List<Component> lines = new ArrayList<>();
        rows(level, pos).ifPresent(rows -> lines.add(Component.translatable(KEY + "rows", rows.length(Axis.SIDE), way(rows, Axis.SIDE), rows.length(Axis.FRONT), way(rows, Axis.FRONT), rows.up())));
        Optional<ProgramExecutionResult> no = problem(level, pos);
        if (no.isPresent()) {
            lines.add(ProgramMessageComponents.executionResult(no.get()));
            return lines;
        }
        List<Place> open = places().stream().filter(place -> there(level, place) != There.RIGHT).toList();
        outline(player, open);
        if (open.isEmpty()) {
            lines.add(Component.translatable(KEY + "nothing"));
            return lines;
        }
        List<IItemHandler> store = store(level, pos);
        if (store.isEmpty()) {
            lines.add(Component.translatable(KEY + "no_store"));
        }
        for (Part part : Part.values()) {
            List<Place> ofKind = open.stream().filter(place -> place.part() == part).toList();
            if (!ofKind.isEmpty()) {
                lines.add(Component.translatable(KEY + "lacks", name(part), ofKind.size(), Carrier.count(store, stack -> serves(level, ofKind.getFirst(), stack))));
            }
        }
        long taken = open.stream().filter(place -> there(level, place) == There.TAKEN).count();
        if (taken > 0) {
            lines.add(Component.translatable(KEY + "taken", taken));
        }
        if (form.figure().isPresent()) {
            lines.add(Component.translatable(KEY + "by_hand"));
        }
        CirclePrice price = price();
        int stacks = Math.ceilDiv(Math.max(0, open.size() - paid), Prices.PLOTTER_BLOCKS.count());
        lines.add(Component.translatable(KEY + "price", CirclePayment.amethyst(price) * stacks, price.points() * stacks, Prices.PLOTTER_BLOCKS.count()));
        lines.add(draws() ? waits == null ? Component.translatable(KEY + "drawing") : waits
                : Helpers.refusal(player, Helpers.SCALE).map(ProgramMessageComponents::executionResult).orElseGet(() -> Component.translatable(KEY + "ready")));
        return lines;
    }

    private static void outline(ServerPlayer player, List<Place> open) {
        int step = Math.ceilDiv(Math.max(1, open.size()), MOST_DOTS);
        for (int i = 0; i < open.size(); i++) {
            if (i % step == 0 || open.get(i).part() == Part.NODE) {
                BlockPos pos = open.get(i).pos();
                player.serverLevel().sendParticles(player, ParticleTypes.END_ROD, true, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    /** True for an answer that is too long for the line over the hotbar. */
    public static boolean shows(ProgramExecutionResult result) {
        return !result.success() && (result.messageKey().startsWith("helper.mathmod.") || result.messageKey().startsWith(KEY));
    }

    private static ProgramExecutionResult failure(String message, Object... arguments) {
        return ProgramExecutionResult.failure(KEY + message, arguments);
    }

    /** What one payment is, for as many blocks as {@link Prices#PLOTTER_BLOCKS} says. */
    private static CirclePrice price() {
        int points = Prices.PLOTTER_POINTS.count();
        return new CirclePrice(points, Map.of(ProgramQuantities.SPACE, points), Map.of(), Map.of());
    }

    private static boolean creative(ServerPlayer player) {
        return player.getAbilities().instabuild;
    }

    // ---- saving

    /** Empty when there is nothing to remember. */
    public Optional<CompoundTag> save() {
        if (form == null && paid == 0) {
            return Optional.empty();
        }
        CompoundTag tag = new CompoundTag();
        tag.putInt(PAID_TAG, paid);
        tag.putInt(MADE_TAG, made);
        tag.putInt(RAISED_TAG, raised);
        if (form != null) {
            tag.put(FORM_TAG, BlueprintSheets.save(form));
            tag.put(AT_TAG, NbtUtils.writeBlockPos(at));
        }
        if (drawer != null) {
            tag.putUUID(DRAWER_TAG, drawer);
        }
        return Optional.of(tag);
    }

    public void load(CompoundTag tag) {
        paid = Math.clamp(tag.getInt(PAID_TAG), 0, (int) Prices.PLOTTER_BLOCKS.most());
        made = tag.getInt(MADE_TAG);
        raised = tag.contains(RAISED_TAG) ? tag.getInt(RAISED_TAG) : made;
        at = NbtUtils.readBlockPos(tag, AT_TAG).orElse(null);
        form = at == null ? null : BlueprintSheets.load(tag.getCompound(FORM_TAG)).orElse(null);
        drawer = form != null && tag.hasUUID(DRAWER_TAG) ? tag.getUUID(DRAWER_TAG) : null;
        places = null;
    }
}
