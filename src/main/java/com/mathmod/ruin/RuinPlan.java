package com.mathmod.ruin;

import com.google.gson.JsonParser;
import com.mathmod.MathMod;
import com.mathmod.block.AnchorDrawing;
import com.mathmod.block.RitualSheetBlock;
import com.mathmod.block.RitualSheetBlockEntity;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SheetDrawing;
import com.mathmod.block.WitnessPedestalBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.guide.Lesson;
import com.mathmod.guide.Lessons;
import com.mathmod.guide.Step;
import com.mathmod.ritual.Piece;
import com.mathmod.ritual.TriangulationCorner;
import com.mathmod.structure.Cell;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Every block of a small ruin, counted from the place of its Anchor. The ritual in it is the one that the manual shows, in the
 * blocks of its tradition, with one mistake.
 */
public final class RuinPlan {
    /** Blocks from the middle to each side. A small ruin is never wider than 17 blocks. */
    public static final int RADIUS = 8;
    /** Layers over the floor that are cleared, and that a ruin may use. */
    public static final int HEIGHT = 7;
    /** How far the floor goes down where the ground is lower, so that nothing floats. */
    private static final int FOUNDATION = 12;
    /** From the middle to the edge of a round floor, squared. */
    private static final int ROUND = 60;
    /** The south end of the floor for three corners. Its north end is as near as its signs need. */
    private static final int LONG = RADIUS + 2;
    private static final int SHORT = -4;
    /** The two sides of the net, and the corner that stands too near to the line between them. */
    static final BlockPos WEST = new BlockPos(-5, 0, 0);
    static final BlockPos EAST = new BlockPos(5, 0, 0);
    static final BlockPos THIN = new BlockPos(0, 0, 2);
    /** How far the middle corner has to go to the south, as its sign says. */
    private static final int MOVE = 4;
    /** How far an Anchor looks for its structure. */
    private static final int LOOKS = 4;
    /** From the Anchor of the Lathe to each side of its mould. */
    private static final int MOULD = 3;
    /** Blocks that the ring still misses, all of them side by side on top. The barrel has a few more. */
    private static final int UNTURNED = 10;
    private static final int LINES = 4;
    /** Nothing grows on it, and an Anchor takes it for the land. */
    private static final BlockState BARE = Blocks.TUFF.defaultBlockState();
    /** Half of a line between two symbols. */
    private static final double LINE = 2.0D;

    /**
     * One block.
     *
     * @param item    what lies on a pedestal, or nothing
     * @param drawing the old chalk around an Anchor, or {@code null}
     * @param says    the end of the key of what a sign says, or nothing
     */
    record Put(BlockState state, String item, ChalkDrawing drawing, String says) {
    }

    /** A ruin that is half in the world may still have an older rule. */
    private static final Map<Key, RuinPlan> PLANS = new HashMap<>();

    private record Key(Ruin ruin, SmallRuinRule rule) {
    }

    private final Ruin ruin;
    private final SmallRuinRule rule;
    private final SmallRuinRule.Blocks blocks;
    private final Map<BlockPos, Put> puts = new LinkedHashMap<>();
    private final Set<BlockPos> floor = new HashSet<>();
    private final Set<BlockPos> verge = new HashSet<>();

    private RuinPlan(Ruin ruin, SmallRuinRule rule) {
        this.ruin = ruin;
        this.rule = rule;
        blocks = rule.blocks();
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= LONG; z++) {
                boolean paved = switch (ruin) {
                    case TRIANGULATION -> z >= SHORT;
                    case NETWORK -> Math.max(Math.abs(x), Math.abs(z)) < RADIUS;
                    case LATHE -> z <= RADIUS && x * x + z * z <= ROUND + RADIUS;
                    default -> x * x + z * z <= ROUND;
                };
                if (paved) {
                    floor.add(new BlockPos(x, 0, z));
                }
            }
        }
        switch (ruin) {
            case CORRESPONDENCE -> {
                altar("correspondence", BlockPos.ZERO);
                put(oddWitness(), "mathmod:witness_pedestal", "minecraft:brick");
                stubs();
            }
            case CHOIR -> {
                altar("choir", BlockPos.ZERO);
                stubs();
                int[] notes = {0, 3, 5, 15};
                int[][] places = {{-4, -4}, {4, -4}, {4, 4}, {-4, 4}};
                for (int i = 0; i < notes.length; i++) {
                    put(new BlockPos(places[i][0], 2, places[i][1]), "minecraft:note_block[note=" + notes[i] + "]", "");
                }
            }
            case GNOMON -> {
                altar("gnomon", BlockPos.ZERO);
                roof();
            }
            case LATHE -> lathe();
            case NETWORK -> {
                altar("center", BlockPos.ZERO);
                fallen(blocks).keySet().forEach(puts::remove);
                hall();
            }
            case TRIANGULATION -> {
                corner(WEST);
                corner(EAST);
                corner(THIN);
            }
        }
        signs();
        List<BlockPos> anchors = ruin == Ruin.TRIANGULATION ? List.of(WEST, EAST, THIN, THIN.south(MOVE)) : List.of(BlockPos.ZERO);
        for (BlockPos anchor : anchors) {
            for (BlockPos pos : BlockPos.betweenClosed(anchor.offset(-LOOKS, 0, -LOOKS), anchor.offset(LOOKS, 0, LOOKS))) {
                if (!floor.contains(pos)) {
                    verge.add(pos.immutable());
                }
            }
        }
    }

    public static RuinPlan of(Ruin ruin) {
        return of(ruin, SmallRuins.rule(ruin));
    }

    public static synchronized RuinPlan of(Ruin ruin, SmallRuinRule rule) {
        return PLANS.computeIfAbsent(new Key(ruin, rule), key -> new RuinPlan(ruin, rule));
    }

    public String save() {
        return rule.json().toString();
    }

    /** One of a world before these files, or with a block that is gone by now, goes on as the mod ships it. */
    public static RuinPlan load(Ruin ruin, String saved) {
        if (saved.isEmpty()) {
            return of(ruin, ruin.shipped());
        }
        try {
            return of(ruin, SmallRuinRule.parse(ruin, JsonParser.parseString(saved)));
        } catch (RuntimeException exception) {
            MathMod.LOGGER.warn("A small ruin {} goes on with the rule of the mod: {}", ruin.getSerializedName(), exception.getMessage());
            return of(ruin, ruin.shipped());
        }
    }

    /** The files were read again, so most of these are not asked for any more. */
    static synchronized void forget() {
        PLANS.clear();
    }

    /** The loot of its chest: what the repair needs, what one use of the ritual costs, and a manuscript. */
    private ResourceKey<LootTable> loot() {
        return ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(rule.chest()));
    }

    /** Where the chest stands, or the barrel that the Lathe takes its blocks from. */
    public static BlockPos chest(Ruin ruin) {
        return switch (ruin) {
            case LATHE -> new BlockPos(-1, 0, 4);
            case TRIANGULATION -> new BlockPos(0, 0, SHORT + 1);
            default -> new BlockPos(0, 0, 6);
        };
    }

    // ---- the parts

    private void put(BlockPos at, String block, String item) {
        puts.put(at, new Put(state(block), item, null, ""));
    }

    static BlockState state(String block) {
        try {
            return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), block, false).blockState();
        } catch (CommandSyntaxException exception) {
            throw new IllegalStateException("a ruin has no block " + block, exception);
        }
    }

    private void anchor(BlockPos at, ChalkDrawing drawing) {
        puts.put(at, new Put(state("mathmod:rune_anchor"), "", drawing, ""));
    }

    /** The structure and the drawing of a lesson, as they are when it ends. */
    private void altar(String id, BlockPos at) {
        standing(blocks, id).forEach((cell, put) -> puts.put(at.offset(cell), put));
    }

    /** What stands around the Anchor of a lesson when it ends, and the Anchor with its drawing, in the blocks of a tradition. */
    static Map<BlockPos, Put> standing(Ruin tradition, String id) {
        return standing(tradition.shipped().blocks(), id);
    }

    private static Map<BlockPos, Put> standing(SmallRuinRule.Blocks blocks, String id) {
        Lesson lesson = Lessons.of(id);
        Map<BlockPos, Put> standing = new LinkedHashMap<>();
        for (Step step : lesson.steps()) {
            for (Step.Put put : step.puts()) {
                standing.put(new BlockPos(put.cell().x(), put.cell().y(), put.cell().z()), new Put(state(dressed(blocks, put.block())), put.item(), null, ""));
            }
        }
        standing.put(BlockPos.ZERO, new Put(state("mathmod:rune_anchor"), "", lesson.steps().getLast().after().withoutGuides(), ""));
        return standing;
    }

    /** The gate of the manual after a quarter turn, and a line that is short enough for the floor. */
    private void corner(BlockPos at) {
        for (Step step : Lessons.of("triangulation").steps()) {
            for (Step.Put put : step.puts()) {
                if (put.cell().x() != 0 || put.cell().y() != 0 || put.cell().z() != 0) {
                    put(at.offset(-put.cell().z(), put.cell().y(), put.cell().x()), dressed(blocks, put.block()), put.item());
                }
            }
        }
        anchor(at, sightLine());
    }

    /** From "I" to the gaze. All three corners have the same one. */
    public static ChalkDrawing sightLine() {
        Spot self = new Spot(-LINE, 0.0D);
        Spot gaze = new Spot(LINE, 0.0D);
        return ChalkDrawing.EMPTY.line(self, gaze, false).drawing().mark(new Mark(self, Sign.SELF, 0)).drawing().mark(new Mark(gaze, Sign.GAZE, 4)).drawing();
    }

    /** The manual shows every ritual in deepslate and amethyst. */
    private static String dressed(SmallRuinRule.Blocks blocks, String block) {
        int states = block.indexOf('[');
        String name = states < 0 ? block : block.substring(0, states);
        String state = states < 0 ? "" : block.substring(states);
        return switch (name) {
            case "minecraft:deepslate_bricks" -> blocks.bricks();
            case "minecraft:chiseled_deepslate" -> blocks.carved();
            case "minecraft:deepslate_brick_wall" -> blocks.wall() + state;
            case "minecraft:deepslate_brick_slab" -> blocks.slab() + state;
            case "minecraft:amethyst_block" -> blocks.accent();
            default -> block;
        };
    }

    private BlockPos oddWitness() {
        return puts.entrySet().stream().filter(put -> !put.getValue().item().isEmpty()).map(Map.Entry::getKey)
                .filter(pos -> pos.getX() > 0 && pos.getZ() > 0).findFirst().orElseThrow();
    }

    /** What is left of the walls around. The ritual does not look so far. */
    private void stubs() {
        int[][] places = {{-6, -4, 3}, {-7, -3, 2}, {-6, 3, 1}, {6, -4, 2}, {7, -1, 1}, {-2, -7, 2}, {-1, -7, 1}, {6, 4, 1}};
        for (int[] place : places) {
            for (int y = 0; y < place[2]; y++) {
                put(new BlockPos(place[0], y, place[1]), y == 0 ? blocks.bricks() : blocks.wall(), "");
            }
        }
    }

    /** It stands on two posts behind the Gnomon, over the needle, and too high to be a part of the structure. */
    private void roof() {
        for (int x = -2; x <= 2; x++) {
            for (int z = -6; z <= -3; z++) {
                put(new BlockPos(x, 5, z), blocks.slab(), "");
            }
            if (Math.abs(x) == 2) {
                for (int y = 0; y < 5; y++) {
                    put(new BlockPos(x, y, -6), y == 0 ? blocks.carved() : blocks.wall(), "");
                }
            }
        }
    }

    /** A roof on four posts, which keeps the snow off the chalk. */
    private void hall() {
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                boolean corner = Math.abs(x) == 6 && Math.abs(z) == 6;
                put(new BlockPos(x, 5, z), corner ? "minecraft:spruce_planks" : "minecraft:spruce_slab", "");
                for (int y = 0; corner && y < 5; y++) {
                    put(new BlockPos(x, y, z), "minecraft:stripped_spruce_log", "");
                }
                if (Math.abs(x) == 5 && Math.abs(z) == 5) {
                    put(new BlockPos(x, 4, z), "minecraft:lantern[hanging=true]", "");
                }
            }
        }
        // What fell, outside of the place that the ritual looks at.
        put(new BlockPos(6, 0, 3), blocks.bricks(), "");
        put(new BlockPos(7, 0, 4), blocks.slab(), "");
        put(new BlockPos(3, 0, 6), blocks.wall(), "");
    }

    /** The corner that fell, as it stood. Its blocks are in the chest. */
    public static Map<BlockPos, BlockState> fallen() {
        return fallen(SmallRuins.rule(Ruin.NETWORK).blocks());
    }

    private static Map<BlockPos, BlockState> fallen(SmallRuinRule.Blocks blocks) {
        Map<BlockPos, BlockState> fallen = new LinkedHashMap<>();
        fallen.put(new BlockPos(4, 1, 4), state(blocks.wall()));
        fallen.put(new BlockPos(4, 2, 4), state(blocks.wall()));
        fallen.put(new BlockPos(4, 3, 4), state(blocks.accent()));
        fallen.put(new BlockPos(4, 1, 3), state(blocks.slab()));
        fallen.put(new BlockPos(3, 1, 4), state(blocks.slab()));
        return fallen;
    }

    /** One block on each side is the whole mould. The other side has a second one on top. */
    private void lathe() {
        for (int x : new int[]{-4, 4}) {
            for (int z : new int[]{-4, 4}) {
                put(new BlockPos(x, 0, z), blocks.carved(), "");
                put(new BlockPos(x, 1, z), blocks.bricks(), "");
                put(new BlockPos(x, 2, z), blocks.wall(), "");
            }
        }
        put(new BlockPos(0, 0, 4), "minecraft:stonecutter[facing=north]", "");
        put(new BlockPos(-1, 0, 4), "minecraft:barrel[facing=up]", "");
        put(new BlockPos(1, 0, 4), "minecraft:barrel[facing=up]", "");
        for (int z : new int[]{-MOULD, MOULD}) {
            put(new BlockPos(0, 0, z), blocks.bricks(), "");
            put(new BlockPos(0, 1, z), blocks.accent(), "");
        }
        put(mistake(), blocks.accent(), "");
        ChalkDrawing drawing = Lessons.of("lathe").steps().getLast().after().withoutGuides();
        anchor(BlockPos.ZERO, drawing);
        Piece piece = new Piece(CircleReading.of(drawing).slice().orElseThrow(), Set.of(new Cell(MOULD, 0, 0)));
        List<BlockPos> ring = new ArrayList<>();
        for (int y = 0; y < piece.height(); y++) {
            for (Piece.Part part : piece.parts(y)) {
                if (Math.max(Math.abs(part.x()), Math.abs(part.z())) > 4) {
                    ring.add(new BlockPos(part.x(), y, part.z()));
                }
            }
        }
        ring.subList(0, ring.size() - UNTURNED).forEach(pos -> put(pos, blocks.accent(), ""));
    }

    /** The block of the Lathe that makes one side of its mould higher than the other. */
    public static BlockPos mistake() {
        return new BlockPos(0, 2, MOULD);
    }

    /** One sign says what this was and what is wrong, and the other one what to do. */
    private void signs() {
        BlockPos chest = chest(ruin);
        boolean lathe = ruin == Ruin.LATHE;
        boolean north = lathe || ruin == Ruin.TRIANGULATION;
        int beside = lathe ? 3 : ruin == Ruin.TRIANGULATION ? 1 : 2;
        String sign = blocks.sign() + "[rotation=" + (north ? 8 : 0) + "]";
        BlockPos middle = new BlockPos(0, 0, chest.getZ());
        // Whoever reads begins on the left.
        puts.put(middle.offset(north ? beside : -beside, 0, 0), new Put(state(sign), "", null, "was"));
        puts.put(middle.offset(north ? -beside : beside, 0, 0), new Put(state(sign), "", null, "next"));
        if (!lathe) {
            put(chest, "minecraft:chest[facing=" + (north ? "north" : "south") + "]", "");
        }
    }

    // ---- the world

    /** Blocks around the Anchor that a ruin covers, from its floor to its roof. */
    public BoundingBox box(BlockPos origin) {
        int north = floor.stream().mapToInt(BlockPos::getZ).min().orElseThrow();
        int south = floor.stream().mapToInt(BlockPos::getZ).max().orElseThrow();
        return new BoundingBox(origin.getX() - RADIUS, origin.getY(), origin.getZ() + north, origin.getX() + RADIUS, origin.getY() + HEIGHT - 1, origin.getZ() + south);
    }

    /** The same with the bare ground beside it. */
    public BoundingBox reach(BlockPos origin) {
        BoundingBox box = box(origin);
        for (BlockPos cell : verge) {
            box = BoundingBox.encapsulatingBoxes(List.of(box, new BoundingBox(origin.offset(cell)))).orElseThrow();
        }
        return box;
    }

    /**
     * Puts up the part of the ruin that is inside these bounds.
     *
     * @param origin where its Anchor stands, or the middle of its three Anchors
     */
    public void place(WorldGenLevel level, BlockPos origin, BoundingBox bounds, RandomSource random) {
        BlockState bricks = state(blocks.bricks());
        BlockState worn = state(blocks.worn());
        BlockState cracked = state(blocks.cracked());
        for (BlockPos cell : floor) {
            BlockPos ground = origin.offset(cell).below();
            if (!bounds.isInside(ground)) {
                continue;
            }
            int pick = Math.floorMod((int) (Mth.getSeed(ground) >> 8), 10);
            level.setBlock(ground, pick < 5 ? bricks : pick < 8 ? worn : cracked, Block.UPDATE_CLIENTS);
            for (int down = 1; down <= FOUNDATION && !level.getBlockState(ground.below(down)).isSolidRender(level, ground.below(down)); down++) {
                level.setBlock(ground.below(down), bricks, Block.UPDATE_CLIENTS);
            }
            for (int y = 0; y < HEIGHT; y++) {
                if (!puts.containsKey(cell.above(y)) && !level.getBlockState(ground.above(y + 1)).isAir()) {
                    level.setBlock(ground.above(y + 1), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        for (BlockPos cell : verge) {
            for (int y = -FOUNDATION; y < HEIGHT; y++) {
                BlockPos ground = origin.offset(cell).above(y);
                BlockState there = bounds.isInside(ground) ? level.getBlockState(ground) : Blocks.AIR.defaultBlockState();
                if ((there.is(BlockTags.DIRT) || there.is(BlockTags.SAND)) && !level.getBlockState(ground.above()).isSolidRender(level, ground.above())) {
                    level.setBlock(ground, BARE, Block.UPDATE_CLIENTS);
                }
            }
        }
        List<BlockPos> walls = new ArrayList<>();
        puts.forEach((cell, put) -> {
            BlockPos pos = origin.offset(cell);
            if (!bounds.isInside(pos)) {
                return;
            }
            level.setBlock(pos, put.state(), Block.UPDATE_CLIENTS);
            if (put.state().getBlock() instanceof WallBlock) {
                walls.add(pos);
            }
            BlockEntity entity = level.getBlockEntity(pos);
            CompoundTag tag = tag(put, ruin.key(), level.registryAccess());
            if (put.drawing() != null && ruin == Ruin.TRIANGULATION) {
                // Whoever drew it paid for it.
                CompoundTag corner = new CompoundTag();
                corner.putBoolean(TriangulationCorner.PAID_TAG, true);
                tag.put(RuneAnchorBlockEntity.CORNER_TAG, corner);
            }
            if (entity != null && !tag.isEmpty()) {
                entity.loadWithComponents(tag, level.registryAccess());
            }
            if (cell.equals(chest(ruin)) && entity instanceof RandomizableContainerBlockEntity container) {
                container.setLootTable(loot(), random.nextLong());
            }
        });
        join(level, walls);
    }

    /** Walls and panes reach for what stands beside them. */
    static void join(WorldGenLevel level, List<BlockPos> walls) {
        for (BlockPos wall : walls) {
            if (level instanceof ServerLevel) {
                level.setBlock(wall, Block.updateFromNeighbourShapes(level.getBlockState(wall), level, wall), Block.UPDATE_CLIENTS);
            } else {
                // The next chunk may not be there yet, so the world joins them when all of them are.
                level.getChunk(wall).markPosForPostprocessing(wall);
            }
        }
    }

    /** What a block remembers from the start. @param key the start of the keys of what its signs say */
    static CompoundTag tag(Put put, String key, HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (put.state().getBlock() instanceof RitualSheetBlock) {
            tag.put(RitualSheetBlockEntity.DRAWING_TAG, SheetDrawing.save(put.drawing()).copyTag());
        } else if (put.drawing() != null) {
            ListTag chalk = AnchorDrawing.save(put.drawing());
            tag.put(RuneAnchorBlockEntity.DRAWING_TAG, chalk);
            tag.put(RuneAnchorBlockEntity.ANCIENT_TAG, chalk.copy());
        } else if (!put.item().isEmpty()) {
            tag.put(WitnessPedestalBlockEntity.ITEM_TAG, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(put.item()))).save(registries));
        } else if (!put.says().isEmpty()) {
            SignText text = new SignText();
            for (int line = 0; line < LINES; line++) {
                text = text.setMessage(line, Component.translatable(key + put.says() + "." + (line + 1)));
            }
            tag.put("front_text", SignText.DIRECT_CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), text).getOrThrow());
            tag.put("back_text", tag.get("front_text").copy());
            tag.putBoolean("is_waxed", true);
        }
        return tag;
    }

    /** What stands at a place of the ruin, or {@code null} for nothing. */
    public BlockState at(BlockPos cell) {
        return puts.containsKey(cell) ? puts.get(cell).state() : null;
    }

    public Set<BlockPos> floor() {
        return Set.copyOf(floor);
    }

    /**
     * Places beside the floor that an Anchor still looks at. The ground there turns to bare stone, because the trunk of a tree
     * would count as a part of the structure, and nobody could mend the ruin without felling it.
     */
    public Set<BlockPos> verge() {
        return Set.copyOf(verge);
    }
}
