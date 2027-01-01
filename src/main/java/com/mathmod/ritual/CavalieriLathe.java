package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Slice;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.CirclePrice;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramMessageComponents;
import com.mathmod.runes.ProgramQuantities;
import com.mathmod.solid.Itself;
import com.mathmod.structure.StructureRule;
import com.mathmod.structure.StructureScan;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import com.mathmod.tables.RitualSwitch;
import com.mojang.datafixers.util.Either;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * An Anchor with a stonecutter, a chest and half of an outline in blocks. The drawing around it is one slice, and the outline
 * says how large the slice is at each height: slice by slice, the Lathe puts up the solid around itself, with blocks from the
 * chest. It only fills what is empty. Talismans that shape blocks get larger inside of it.
 */
public final class CavalieriLathe {
    /** What the blocks of the solid may lie in. */
    public static final TagKey<Block> STORES = TagKey.create(Registries.BLOCK, MathMod.id("lathe_stores"));
    private static final String KEY = Ritual.LATHE.key();
    private static final String PAID_TAG = "paid";
    private static final String MADE_TAG = "made";
    private static final String TURNER_TAG = "turner";
    private static final String ROOF_TAG = "roof";
    /** Beats between two looks at the structure and the mould, and between two tries while something is missing. */
    private static final int LOOK_BEATS = 5;
    /** Dots around one height of the outline that is shown in the air. */
    private static final int RING = 48;

    /** Blocks that are already paid for. */
    private int paid;
    /** Blocks that were put up since it was started. */
    private int made;
    /** Who started it, and whose hand puts up the blocks. {@code null} while it stands still. */
    private UUID turner;
    /** The layer where the solid covers the place of the structure, which its mould does not go beyond. 0 while it does not. */
    private int roof;

    // Not saved, because what is already built is found again.
    private int beats;
    private Work work;
    private int height;
    private Component waits;
    private boolean shines;

    /**
     * What is to be done.
     *
     * @param piece  {@code null} when there is a refusal
     * @param stores where its blocks may lie
     * @param chalk  the places on the floor that carry the drawing, which a block would cover
     * @param reach  blocks to each side of the Anchor that the structure keeps for itself
     * @param room   layers from the floor of the Anchor up that it keeps
     */
    private record Work(Mould mould, Piece piece, List<BlockPos> stores, Set<DrawnPixels.Cell> chalk, int reach, int room, ProgramExecutionResult refusal) {
        private static Work of(ServerLevel level, BlockPos anchor, Slice slice, ChalkDrawing drawing, @Nullable Itself itself, StructureRule rule) {
            Mould mould = Mould.read(level, anchor, rule.radius(), rule.height());
            ProgramExecutionResult refusal = slice.crowded() ? failure("crowded") : mould.problem() == null ? null : switch (mould.problem()) {
                case NONE -> failure("no_mould");
                case TWO_SIDES -> failure("two_moulds");
                case UNFIT -> failure("unfit", mould.unfit());
            };
            if (refusal != null) {
                return new Work(mould, null, List.of(), Set.of(), 0, 0, refusal);
            }
            Piece piece = new Piece(slice, mould.blocks().keySet(), itself);
            Set<DrawnPixels.Cell> chalk = drawing.strokes().stream().filter(stroke -> !stroke.guide())
                    .flatMap(stroke -> DrawnPixels.cells(stroke).stream()).collect(Collectors.toSet());
            return new Work(mould, piece, stores(level, anchor, rule), chalk, rule.radius(), rule.height(), piece.fits() ? null
                    : failure("too_large", Math.round(piece.radius()), piece.height(), Piece.MAX_RADIUS, Piece.MAX_HEIGHT));
        }

        private static List<BlockPos> stores(ServerLevel level, BlockPos anchor, StructureRule rule) {
            return BlockPos.betweenClosedStream(anchor.offset(-rule.radius(), 0, -rule.radius()), anchor.offset(rule.radius(), rule.height() - 1, rule.radius()))
                    .filter(pos -> level.getBlockState(pos).is(STORES)).map(BlockPos::immutable).toList();
        }

        /** The blocks of one slice that do not stand in the place of the structure, or on its drawing. */
        private List<Piece.Part> parts(int y) {
            List<Piece.Part> parts = piece.parts(y);
            return y >= room ? parts : parts.stream()
                    .filter(part -> !over(part) && (y > 0 || !chalk.contains(new DrawnPixels.Cell(part.x(), part.z())))).toList();
        }

        private boolean over(Piece.Part part) {
            return Math.max(Math.abs(part.x()), Math.abs(part.z())) <= reach;
        }

        /** Why there is no block to put up: all of them are there, or all would stand in the place of the structure. */
        private String nothing() {
            return IntStream.range(0, piece.height()).allMatch(y -> parts(y).isEmpty()) ? "inside" : "nothing";
        }
    }

    /**
     * What is still to be put up.
     *
     * @param items how many it takes of each, the one for the lowest slice first. A double slab takes two
     */
    private record Open(Map<Block, Integer> items, int blocks) {
    }

    // ---- what it does

    /** True while it was told to turn, even if it waits for something. */
    public boolean turns() {
        return turner != null;
    }

    /** How many percent of the layers stand, from the lowest one that is not whole. Empty while it stands still. */
    Optional<Integer> built() {
        return turner == null || work == null || work.piece() == null ? Optional.empty() : Optional.of(height * 100 / Math.max(1, work.piece().height()));
    }

    /** True while it puts up blocks. */
    public boolean shines() {
        return shines;
    }

    /** The layer from which on the solid stands over the structure, or 0. */
    public int roof() {
        return roof;
    }

    /** One whose solid already stands over its mould, from this layer on. */
    public static CompoundTag covered(int layer) {
        CavalieriLathe lathe = new CavalieriLathe();
        lathe.roof = layer;
        return lathe.save();
    }

    /** Starts to turn, or goes on where it was stopped. A refusal costs nothing. */
    public ProgramExecutionResult touch(ServerLevel level, BlockPos anchor, Slice slice, ChalkDrawing drawing, @Nullable Itself itself, RitualAltar altar,
                                        @Nullable ServerPlayer toucher) {
        if (!altar.complete()) {
            return failure("incomplete");
        }
        if (toucher == null) {
            return ProgramExecutionResult.failure("block.mathmod.rune_anchor.circle.needs_player");
        }
        Work next = Work.of(level, anchor, slice, drawing, itself, altar.rule());
        if (next.refusal() != null) {
            return next.refusal();
        }
        Open open = open(level, anchor, next);
        if (open.blocks() == 0) {
            if (made > 0) {
                // It is whole, and somebody else may have been the one who started it.
                RitualEpiphany.reach(toucher, anchor, Ritual.LATHE);
            }
            return failure(next.nothing());
        }
        if (!creative(toucher)) {
            Block first = open.items().keySet().iterator().next();
            if (count(level, next.stores(), first.asItem()) == 0) {
                return failure("waits_blocks", first.getName());
            }
            if (paid == 0) {
                Optional<ProgramExecutionResult> unpaid = CirclePayment.refusal(level, anchor, price(slice));
                if (unpaid.isPresent()) {
                    return unpaid.get();
                }
            }
        }
        turner = toucher.getUUID();
        made = 0;
        rest(next);
        shines = true;
        level.playSound(null, anchor, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.6F, 0.6F);
        return new ProgramExecutionResult(true, KEY + "starts", List.of(open.blocks(), next.piece().height()), Map.of(), Map.of());
    }

    /**
     * The whole solid for a sheet, or why it does not go on one. What the structure keeps for itself is a part of it, because it
     * goes up somewhere else.
     */
    public static Either<FoldedSolid, ProgramExecutionResult> fold(ServerLevel level, BlockPos anchor, Slice slice, ChalkDrawing drawing, @Nullable Itself itself, RitualAltar altar) {
        Work work = Work.of(level, anchor, slice, drawing, itself, altar.rule());
        if (work.refusal() != null) {
            return Either.right(work.refusal());
        }
        int most = Ranges.FOLDED_BLOCKS.count();
        int blocks = 0;
        for (int y = 0; y < work.piece().height() && blocks <= most; y++) {
            blocks += work.piece().parts(y).size();
        }
        return blocks > most ? Either.right(ProgramExecutionResult.failure("fold.mathmod.solid.too_large", most)) : Either.left(new FoldedSolid(drawing, work.mould().blocks(), Optional.ofNullable(itself)));
    }

    /** What as many blocks cost here. */
    public static CirclePrice price(Slice slice, int blocks) {
        return price(slice).times(Math.ceilDiv(blocks, Prices.LATHE_BLOCKS.count()));
    }

    /** What is built stays, and so does what was paid. */
    public ProgramExecutionResult stop(ServerLevel level, BlockPos anchor) {
        halt();
        level.playSound(null, anchor, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.4F, 0.4F);
        return new ProgramExecutionResult(true, KEY + "stopped", List.of(made), Map.of(), Map.of());
    }

    /** The Anchor says something else now. */
    public void forget() {
        halt();
    }

    private void halt() {
        turner = null;
        shines = false;
        rest(null);
    }

    private void rest(@Nullable Work next) {
        beats = 0;
        work = next;
        height = 0;
        waits = null;
    }

    /** @return true when there is something new to save */
    public boolean beat(ServerLevel level, BlockPos anchor, RuneAnchorBlockEntity block) {
        if (turner == null && roof == 0 || !RitualSwitch.LATHE.on() || !RitualAltar.loaded(level, anchor)) {
            shines = false;
            return false;
        }
        boolean look = beats++ % LOOK_BEATS == 0;
        if (turner == null) {
            return look && lift(level, anchor);
        }
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(turner);
        if (player == null || player.serverLevel() != level) {
            shines = false;
            return false;
        }
        if (work == null || look) {
            Optional<RitualAltar> altar = block.altar(level).filter(RitualAltar::complete);
            Work next = altar.map(standing -> Work.of(level, anchor, block.circle().slice().orElseThrow(), block.drawing(), block.itself().orElse(null), standing.rule())).orElse(null);
            if (next == null || next.refusal() != null) {
                halt();
                tell(player, ProgramMessageComponents.executionResult(next == null ? failure("fell") : next.refusal()));
                return true;
            }
            if (!next.equals(work)) {
                rest(next);
                beats = 1;
            }
        }
        if (waits != null && !look) {
            return false;
        }
        Component before = waits;
        waits = turn(level, anchor, player);
        shines = turner != null && waits == null;
        if (waits != null && !waits.equals(before)) {
            tell(player, waits);
        }
        return true;
    }

    /** Whoever takes the solid away from over the mould may build a higher mould there. */
    private boolean lift(ServerLevel level, BlockPos anchor) {
        if (StructureScan.rule(level, Ritual.LATHE.rule()).filter(rule -> Mould.stands(level, anchor, rule.radius(), roof)).isPresent()) {
            return false;
        }
        roof = 0;
        return true;
    }

    /**
     * Puts up at most as many blocks as {@link Ranges#LATHE_PACE} says, from the lowest slice that is not whole.
     *
     * @return what keeps it from going on, or {@code null}
     */
    private Component turn(ServerLevel level, BlockPos anchor, ServerPlayer player) {
        boolean free = creative(player);
        int put = 0;
        BlockPos last = null;
        Component missing = null;
        while (missing == null && height < work.piece().height()) {
            for (Piece.Part part : work.parts(height)) {
                BlockPos pos = anchor.offset(part.x(), height, part.z());
                if (!level.isLoaded(pos)) {
                    return Component.translatable(KEY + "waits_far");
                }
                if (!empty(level, pos)) {
                    continue;
                }
                if (put == Ranges.LATHE_PACE.count()) {
                    show(level, anchor, last);
                    return null;
                }
                BlockState state = work.mould().at(part);
                Item item = state.getBlock().asItem();
                if (!mayPut(level, player, pos, state)) {
                    return guarded(player);
                }
                if (!level.isUnobstructed(null, state.getCollisionShape(level, pos).move(pos.getX(), pos.getY(), pos.getZ()))) {
                    missing = Component.translatable(KEY + "waits_way");
                    continue;
                }
                if (!free && count(level, work.stores(), item) < Mould.units(state)) {
                    missing = Component.translatable(KEY + "waits_blocks", state.getBlock().getName());
                    continue;
                }
                if (!free && paid == 0) {
                    ProgramExecutionResult payment = CirclePayment.turn(level, anchor, price(work.piece().slice()));
                    if (!payment.success()) {
                        return ProgramMessageComponents.executionResult(payment);
                    }
                    paid = Prices.LATHE_BLOCKS.count();
                }
                if (!put(level, pos, state, player)) {
                    return guarded(player);
                }
                if (!free) {
                    take(level, work.stores(), item, Mould.units(state));
                    paid--;
                }
                if (height >= work.room() && work.over(part)) {
                    roof = work.room();
                }
                made++;
                put++;
                last = pos;
            }
            if (missing == null) {
                height++;
            }
        }
        if (last != null) {
            show(level, anchor, last);
        }
        if (missing == null) {
            tell(player, Component.translatable(KEY + "done", made));
            RitualEpiphany.reach(player, anchor, Ritual.LATHE);
            level.playSound(null, anchor, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.2F);
            halt();
        }
        return missing;
    }

    private Component guarded(ServerPlayer player) {
        halt();
        tell(player, Component.translatable(KEY + "guarded"));
        return null;
    }

    /** True for a place where a hand could put a block without taking anything away: no fluids and no chalk. */
    public static boolean empty(Level level, BlockPos pos) {
        if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.canBeReplaced() && state.getFluidState().isEmpty();
    }

    public static boolean mayPut(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state) {
        return level.mayInteract(player, pos) && player.mayUseItemAt(pos, Direction.UP, new ItemStack(state.getBlock().asItem()));
    }

    /** One block, as if the player had put it there. False when something else forbids it, which leaves everything as it was. */
    public static boolean put(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        BlockSnapshot before = BlockSnapshot.create(level.dimension(), level, pos);
        BlockState old = level.getBlockState(pos);
        if (!level.setBlock(pos, Block.updateFromNeighbourShapes(state, level, pos), Block.UPDATE_ALL)) {
            return false;
        }
        if (EventHooks.onBlockPlace(player, before, Direction.UP)) {
            level.setBlock(pos, old, Block.UPDATE_ALL);
            return false;
        }
        return true;
    }

    private static Open open(ServerLevel level, BlockPos anchor, Work work) {
        Map<Block, Integer> items = new LinkedHashMap<>();
        int blocks = 0;
        for (int y = 0; y < work.piece().height(); y++) {
            for (Piece.Part part : work.parts(y)) {
                BlockPos pos = anchor.offset(part.x(), y, part.z());
                if (!level.isLoaded(pos) || empty(level, pos)) {
                    BlockState state = work.mould().at(part);
                    items.merge(state.getBlock(), Mould.units(state), Integer::sum);
                    blocks++;
                }
            }
        }
        return new Open(items, blocks);
    }

    // ---- its blocks

    private static List<IItemHandler> handlers(ServerLevel level, List<BlockPos> stores) {
        List<IItemHandler> handlers = new ArrayList<>();
        for (BlockPos store : stores) {
            // One half of a large chest at a time: together, each would hold what the other does.
            IItemHandler handler = level.getBlockEntity(store) instanceof Container container ? new InvWrapper(container)
                    : level.getCapability(Capabilities.ItemHandler.BLOCK, store, null);
            if (handler != null) {
                handlers.add(handler);
            }
        }
        return handlers;
    }

    private static int count(ServerLevel level, List<BlockPos> stores, Item item) {
        int count = 0;
        for (IItemHandler handler : handlers(level, stores)) {
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                count += handler.getStackInSlot(slot).is(item) ? handler.getStackInSlot(slot).getCount() : 0;
            }
        }
        return count;
    }

    private static void take(ServerLevel level, List<BlockPos> stores, Item item, int units) {
        int left = units;
        for (IItemHandler handler : handlers(level, stores)) {
            for (int slot = 0; slot < handler.getSlots() && left > 0; slot++) {
                if (handler.getStackInSlot(slot).is(item)) {
                    left -= handler.extractItem(slot, left, false).getCount();
                }
            }
        }
    }

    // ---- talismans

    /** How many times larger a talisman shapes its blocks for a caster who stands inside a Lathe. 1 anywhere else. */
    public static double growth(ServerPlayer caster) {
        return RitualAltar.around(caster, Ritual.LATHE).stream().flatMap(ready -> ready.circle().slice().stream())
                .mapToDouble(Slice::radius).filter(times -> times > 1.0D).max().orElse(1.0D);
    }

    // ---- what it shows and says

    private static void show(ServerLevel level, BlockPos anchor, BlockPos last) {
        BlockState state = level.getBlockState(last);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), last.getX() + 0.5D, last.getY() + 0.5D, last.getZ() + 0.5D,
                12, 0.4D, 0.4D, 0.4D, 0.0D);
        level.playSound(null, last, state.getSoundType(level, last, null).getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
        level.playSound(null, anchor, SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.BLOCKS, 0.4F, 1.0F);
    }

    private static void tell(ServerPlayer player, Component message) {
        player.displayClientMessage(message, true);
    }

    /** What the Lathe would do now, for a player who inspects its Anchor, with the solid drawn in the air. */
    public List<Component> describe(ServerPlayer player, RuneAnchorBlockEntity anchor) {
        ServerLevel level = player.serverLevel();
        Optional<RitualAltar> standing = anchor.altar(level).filter(altar -> altar.ritual() == Ritual.LATHE);
        if (standing.isEmpty()) {
            return List.of();
        }
        if (!standing.get().complete()) {
            return List.of(Component.translatable(KEY + "not_ready"));
        }
        BlockPos center = anchor.getBlockPos();
        Slice slice = anchor.circle().slice().orElseThrow();
        Work next = Work.of(level, center, slice, anchor.drawing(), anchor.itself().orElse(null), standing.get().rule());
        if (next.refusal() != null) {
            return List.of(ProgramMessageComponents.executionResult(next.refusal()));
        }
        outline(player, center, next.piece());
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(KEY + "size", ProgramMessageComponents.number(rounded(slice.radius())),
                ProgramMessageComponents.number(rounded(next.piece().radius())), next.piece().height()));
        if (next.piece().itself() != null) {
            lines.add(Component.translatable(KEY + "itself", next.piece().side()));
            if (anchor.solid().stream().flatMap(form -> form.nodes().stream()).anyMatch(node -> node.y() < next.piece().height())) {
                lines.add(Component.translatable(KEY + "itself_low", next.piece().height()));
            }
        }
        Open open = open(level, center, next);
        if (open.blocks() == 0) {
            lines.add(Component.translatable(KEY + next.nothing()));
            return lines;
        }
        Map<String, Integer> blocks = new LinkedHashMap<>();
        open.items().forEach((block, count) -> blocks.put(BuiltInRegistries.ITEM.getKey(block.asItem()).toString(), count));
        lines.add(Component.translatable(KEY + "needs_blocks", ProgramMessageComponents.selectors(blocks)));
        CirclePrice price = price(slice);
        int stacks = Math.ceilDiv(Math.max(0, open.blocks() - paid), Prices.LATHE_BLOCKS.count());
        lines.add(Component.translatable(KEY + "price", CirclePayment.amethyst(price) * stacks, price.points() * stacks, Prices.LATHE_BLOCKS.count()));
        lines.add(turner == null ? Component.translatable(KEY + "ready") : waits == null ? Component.translatable(KEY + "turning") : waits);
        return lines;
    }

    /** The edge of the solid at each height where its mould changes, and its corners between them. */
    private static void outline(ServerPlayer player, BlockPos center, Piece piece) {
        for (int y = 0; y <= piece.height(); y++) {
            boolean ring = y == 0 || y == piece.height() || piece.layer(y) != piece.layer(y - 1);
            for (int dot = 0; dot < RING; dot += ring ? 1 : RING / 8) {
                double angle = Math.PI * 2.0D * dot / RING;
                double edge = Math.max(y == piece.height() ? 0.0D : piece.edge(y, angle), y == 0 ? 0.0D : piece.edge(y - 1, angle));
                if (edge > 0.0D) {
                    Vec3 at = Vec3.atBottomCenterOf(center).add(Math.sin(angle) * edge, y, -Math.cos(angle) * edge);
                    player.serverLevel().sendParticles(player, ParticleTypes.END_ROD, true, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                }
            }
        }
    }

    private static double rounded(double blocks) {
        return Math.round(blocks * 10.0D) / 10.0D;
    }

    private static ProgramExecutionResult failure(String message, Object... arguments) {
        return ProgramExecutionResult.failure(KEY + message, arguments);
    }

    // ---- numbers

    /** What one payment is, for as many blocks as {@link Prices#LATHE_BLOCKS} says. The space that the solid takes is what is paid for. */
    static CirclePrice price(Slice slice) {
        int points = Prices.LATHE_POINTS.count();
        Map<String, Integer> dyed = slice.color() == ChalkColor.WHITE ? Map.of()
                : Map.of(slice.color().id(), slice.color() == ChalkColor.SPACE ? points : 0);
        return new CirclePrice(points, Map.of(ProgramQuantities.SPACE, points), dyed, Map.of());
    }

    private static boolean creative(ServerPlayer player) {
        return player.getAbilities().instabuild;
    }

    // ---- saving

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt(PAID_TAG, paid);
        tag.putInt(MADE_TAG, made);
        tag.putInt(ROOF_TAG, roof);
        if (turner != null) {
            tag.putUUID(TURNER_TAG, turner);
        }
        return tag;
    }

    public void load(CompoundTag tag) {
        paid = Math.clamp(tag.getInt(PAID_TAG), 0, (int) Prices.LATHE_BLOCKS.most());
        made = tag.getInt(MADE_TAG);
        roof = Math.clamp(tag.getInt(ROOF_TAG), 0, StructureRule.MAX_HEIGHT);
        turner = tag.hasUUID(TURNER_TAG) ? tag.getUUID(TURNER_TAG) : null;
    }
}
