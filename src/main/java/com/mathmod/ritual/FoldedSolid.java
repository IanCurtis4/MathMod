package com.mathmod.ritual;

import com.mathmod.block.AnchorDrawing;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Slice;
import com.mathmod.structure.Cell;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.solid.Itself;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The solid of a small Lathe, on a sheet: its slice as it was drawn, and its mould. It goes up at once, with the blocks that
 * the player carries.
 *
 * @param mould  as {@link Mould} keeps it
 * @param itself which parts of it go up, when a piece in the air said so
 */
public record FoldedSolid(ChalkDrawing drawing, Map<Cell, BlockState> mould, Optional<Itself> itself) {
    private static final String KEY = "fold.mathmod.solid.";
    private static final String CHALK_TAG = "chalk";
    private static final Codec<ChalkDrawing> DRAWING = CompoundTag.CODEC.xmap(tag -> AnchorDrawing.load(tag.getList(CHALK_TAG, Tag.TAG_COMPOUND)), drawing -> {
        CompoundTag tag = new CompoundTag();
        tag.put(CHALK_TAG, AnchorDrawing.save(drawing));
        return tag;
    });

    private record Part(int away, int up, BlockState state) {
        private static final Codec<Part> CODEC = RecordCodecBuilder.create(block -> block.group(
                Codec.intRange(0, Piece.MAX_RADIUS).fieldOf("away").forGetter(Part::away),
                Codec.intRange(0, Piece.MAX_HEIGHT).fieldOf("up").forGetter(Part::up),
                BlockState.CODEC.fieldOf("block").forGetter(Part::state)).apply(block, Part::new));
    }

    private static final Codec<Map<Cell, BlockState>> MOULD = Part.CODEC.listOf(1, 1024).xmap(blocks -> {
        Map<Cell, BlockState> mould = new LinkedHashMap<>();
        blocks.forEach(block -> mould.put(new Cell(block.away(), block.up(), 0), block.state()));
        return Map.copyOf(mould);
    }, mould -> mould.entrySet().stream().map(cell -> new Part(cell.getKey().x(), cell.getKey().y(), cell.getValue()))
            .sorted(java.util.Comparator.comparingInt(Part::up).thenComparingInt(Part::away)).toList());

    private static final Codec<Itself.Part> AGAIN = RecordCodecBuilder.create(part -> part.group(
            Codec.doubleRange(0.0D, 1.0D).fieldOf("x").forGetter(Itself.Part::x),
            Codec.doubleRange(0.0D, 1.0D).fieldOf("y").forGetter(Itself.Part::y),
            Codec.doubleRange(0.0D, 1.0D).fieldOf("z").forGetter(Itself.Part::z),
            Codec.intRange(2, Mark.MOST_DOTS).fieldOf("cut").forGetter(Itself.Part::cut)).apply(part, Itself.Part::new));
    private static final Codec<Itself> ITSELF = RecordCodecBuilder.create(again -> again.group(
            AGAIN.listOf(1, 1024).fieldOf("parts").forGetter(Itself::parts),
            Codec.intRange(0, Mark.MOST_DOTS).fieldOf("most").forGetter(Itself::most),
            Codec.BOOL.listOf(3, 3).fieldOf("flat").forGetter(Itself::flat)).apply(again, Itself::new));

    public static final Codec<FoldedSolid> CODEC = RecordCodecBuilder.<FoldedSolid>create(solid -> solid.group(
            DRAWING.fieldOf("slice").forGetter(FoldedSolid::drawing),
            MOULD.fieldOf("mould").forGetter(FoldedSolid::mould),
            ITSELF.optionalFieldOf("itself").forGetter(FoldedSolid::itself)).apply(solid, FoldedSolid::new)).validate(solid -> solid.slice().isPresent()
            ? DataResult.success(solid) : DataResult.error(() -> "Not a slice"));

    public FoldedSolid {
        mould = Map.copyOf(mould);
    }

    private Optional<Slice> slice() {
        return CircleReading.of(drawing).slice();
    }

    private Mould blocks() {
        return new Mould(mould, null, null);
    }

    /** Every block of it, counted from the middle of its lowest slice. */
    private Map<BlockPos, BlockState> places() {
        Piece piece = new Piece(slice().orElseThrow(), mould.keySet(), itself.orElse(null));
        Mould blocks = blocks();
        Map<BlockPos, BlockState> places = new LinkedHashMap<>();
        for (int y = 0; y < piece.height(); y++) {
            for (Piece.Part part : piece.parts(y)) {
                places.put(new BlockPos(part.x(), y, part.z()), blocks.at(part));
            }
        }
        return places;
    }

    public int size() {
        return places().size();
    }

    /** How many of each item it takes, by id. */
    public Map<String, Integer> items() {
        Map<String, Integer> items = new LinkedHashMap<>();
        places().values().forEach(state -> items.merge(BuiltInRegistries.ITEM.getKey(state.getBlock().asItem()).toString(), Mould.units(state), Integer::sum));
        return items;
    }

    /**
     * Puts all of it up, or nothing. It only fills what is empty, as the Lathe does.
     *
     * @param base the middle of its lowest slice
     */
    public ProgramExecutionResult raise(ServerPlayer player, BlockPos base) {
        ServerLevel level = player.serverLevel();
        Map<BlockPos, BlockState> open = new LinkedHashMap<>();
        for (Map.Entry<BlockPos, BlockState> place : places().entrySet()) {
            BlockPos pos = base.offset(place.getKey());
            if (!level.isLoaded(pos)) {
                return ProgramExecutionResult.failure(KEY + "far");
            }
            if (!CavalieriLathe.empty(level, pos)) {
                continue;
            }
            BlockState state = place.getValue();
            if (!CavalieriLathe.mayPut(level, player, pos, state)) {
                return ProgramExecutionResult.failure(KEY + "guarded");
            }
            if (!level.isUnobstructed(null, state.getCollisionShape(level, pos).move(pos.getX(), pos.getY(), pos.getZ()))) {
                return ProgramExecutionResult.failure(KEY + "in_the_way");
            }
            open.put(pos, state);
        }
        if (open.isEmpty()) {
            return ProgramExecutionResult.failure(KEY + "no_room");
        }
        Map<Item, Integer> items = new LinkedHashMap<>();
        open.values().forEach(state -> items.merge(state.getBlock().asItem(), Mould.units(state), Integer::sum));
        boolean free = player.getAbilities().instabuild;
        for (Map.Entry<Item, Integer> item : items.entrySet()) {
            int missing = free ? 0 : item.getValue() - player.getInventory().countItem(item.getKey());
            if (missing > 0) {
                return ProgramExecutionResult.failure(KEY + "missing", item.getKey().getDescription(), missing);
            }
        }
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        for (Map.Entry<BlockPos, BlockState> place : open.entrySet()) {
            BlockState old = level.getBlockState(place.getKey());
            if (!CavalieriLathe.put(level, place.getKey(), place.getValue(), player)) {
                // Another mod forbids this one, so none of them stays.
                List.copyOf(before.keySet()).reversed().forEach(pos -> level.setBlock(pos, before.get(pos), Block.UPDATE_ALL));
                return ProgramExecutionResult.failure(KEY + "guarded");
            }
            before.put(place.getKey(), old);
        }
        if (!free) {
            items.forEach((item, count) -> player.getInventory().clearOrCountMatchingItems(stack -> stack.is(item), count, player.inventoryMenu.getCraftSlots()));
        }
        BlockState first = open.values().iterator().next();
        level.playSound(null, base, first.getSoundType(level, base, null).getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
        return new ProgramExecutionResult(true, KEY + "raised", List.of(open.size()), Map.of(), Map.of());
    }
}
