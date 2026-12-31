package com.mathmod.ruin;

import com.mathmod.MathMod;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RitualSheetBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.CircleReading;
import com.mathmod.drawing.Sign;
import com.mathmod.guide.Lessons;
import com.mathmod.registry.ModBlocks;
import com.mathmod.ritual.CavalieriLathe;
import com.mathmod.ritual.CorrespondenceRitual;
import com.mathmod.ritual.EratosthenesGnomon;
import com.mathmod.ritual.KeptCircle;
import com.mathmod.ritual.NetworkCenter;
import com.mathmod.ritual.Piece;
import com.mathmod.ruin.RuinPlan.Put;
import com.mathmod.seal.SealedBlockEntity;
import com.mathmod.seal.SealedContent;
import com.mathmod.structure.Cell;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The house of a Mathemagician in a village, and the sanctuary beside it: the ritual of one tradition, whole and at work. The
 * street is on the north side. The house turns with the street. The sanctuary does not, because the Gnomon follows the sun and
 * chalk is drawn on the ground of the world.
 *
 * <p>Villages leave little room behind a street: nothing deeper than 17 blocks ever fits, and few houses deeper than 10 do.
 */
public final class SanctuaryPlan {
    /** Blocks along the street, up, and away from it. */
    public static final Vec3i SIZE = new Vec3i(15, 8, 9);
    /** Where a street meets the plot: the middle of its front, at the height of the feet. With the door there, the plot seldom fits. */
    public static final BlockPos ENTRANCE = new BlockPos(7, 1, 0);
    /** Where the Anchor of the sanctuary stands. An Anchor looks 4 blocks to each side, and no part of the house is so near. */
    public static final BlockPos ANCHOR = new BlockPos(10, 1, 4);
    /** Where the Mathemagician starts. */
    public static final BlockPos RESIDENT = new BlockPos(3, 1, 4);
    public static final BlockPos TABLE = new BlockPos(4, 1, 2);
    /** Only for the center of a network, counted from the Anchor: in the floor, as far as an Anchor reaches for one. It never turns. */
    public static final BlockPos CISTERN = new BlockPos(0, -1, -4);
    /** The house beside a network has these: what the network does is in the house, where people live. */
    public static final BlockPos FURNACE = new BlockPos(3, 2, 6);
    public static final BlockPos SUPPLIES = new BlockPos(2, 1, 6);
    public static final BlockPos BOARD = new BlockPos(4, 2, 2);
    public static final BlockPos LAMP = new BlockPos(0, 2, 0);
    /** Behind the house, under the eaves: a forge with a disc of chalk, and the engine of the cold. */
    public static final BlockPos FORGE = new BlockPos(1, 1, 8);
    public static final BlockPos ENGINE = new BlockPos(4, 1, 8);
    public static final BlockPos ACCUMULATOR = new BlockPos(3, 1, 8);
    /** Between the beds: what the Mathemagician brought along and has not opened since. */
    public static final BlockPos SEALED = new BlockPos(1, 1, 4);
    private static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, MathMod.id("chests/mathemagician_house"));
    private static final ResourceKey<LootTable> ORE = ResourceKey.create(Registries.LOOT_TABLE, MathMod.id("chests/mathemagician_house_supplies"));
    private static final ResourceKey<LootTable> BROUGHT = ResourceKey.create(Registries.LOOT_TABLE, MathMod.id("chests/mathemagician_house_sealed"));
    /** Safety, not balance: how far it goes down where the ground is lower. */
    private static final int FOUNDATION = 8;
    private static final int YARD = 4;
    private static final String KEY = "sanctuary.mathmod.";
    /** Units in the Cistern of a sanctuary with a network, so that a first errand can be tried. */
    private static final int REMAINDER = 12;
    /** Blocks for the Lathe to go on with. */
    private static final int PLANKS = 64;
    /** The first layer over the mould of the Lathe. */
    private static final int OVER_MOULD = 4;

    /** What a house of each land is made of. */
    private record House(String wall, String post, String floor, String roof, String ridge, String wood, String bed, String ground, String path) {
        private static House of(Ruin tradition) {
            return switch (tradition) {
                case GNOMON -> new House("minecraft:smooth_sandstone", "minecraft:chiseled_sandstone", "minecraft:cut_sandstone", "", "minecraft:smooth_sandstone_slab", "jungle", "orange", "minecraft:sand", "minecraft:smooth_sandstone");
                case CHOIR -> new House("minecraft:acacia_planks", "minecraft:acacia_log", "minecraft:mud_bricks", "minecraft:acacia_stairs", "minecraft:acacia_slab", "acacia", "yellow", "minecraft:grass_block", "minecraft:dirt_path");
                case LATHE -> new House("minecraft:spruce_planks", "minecraft:spruce_log", "minecraft:cobblestone", "minecraft:cobblestone_stairs", "minecraft:cobblestone_slab", "spruce", "green", "minecraft:grass_block", "minecraft:dirt_path");
                case NETWORK -> new House("minecraft:spruce_planks", "minecraft:stripped_spruce_log", "minecraft:polished_diorite", "minecraft:spruce_stairs", "minecraft:spruce_slab", "spruce", "light_blue", "minecraft:grass_block", "minecraft:dirt_path");
                default -> new House("minecraft:oak_planks", "minecraft:oak_log", "minecraft:cobblestone", "minecraft:oak_stairs", "minecraft:oak_slab", "oak", "blue", "minecraft:grass_block", "minecraft:dirt_path");
            };
        }
    }

    private static final Map<Ruin, SanctuaryPlan> PLANS = new EnumMap<>(Ruin.class);

    private final Ruin tradition;
    private final House house;
    /** Turns with the street. Counted from the corner of the box. */
    private final Map<BlockPos, Put> turning = new LinkedHashMap<>();
    private final Set<BlockPos> floor = new HashSet<>();
    /** Never turns. Counted from the Anchor. */
    private final Map<BlockPos, Put> standing = new LinkedHashMap<>();

    private SanctuaryPlan(Ruin tradition) {
        this.tradition = tradition;
        house = House.of(tradition);
        house();
        yard();
        if (tradition == Ruin.NETWORK) {
            works();
        }
        standing.putAll(tradition == Ruin.LATHE ? lathe() : RuinPlan.standing(tradition, lesson(tradition)));
        if (tradition == Ruin.CORRESPONDENCE || tradition == Ruin.NETWORK) {
            shelter();
        }
        if (tradition == Ruin.NETWORK) {
            stand(CISTERN.getX(), CISTERN.getY(), CISTERN.getZ(), "mathmod:remainder_cistern[fill=1]");
        }
        if (tradition == Ruin.CHOIR) {
            standing.put(BlockPos.ZERO, new Put(RuinPlan.state("mathmod:rune_anchor"), "", Lessons.smallSong(), ""));
            int[] notes = {0, 12, 19, 24};
            int[][] places = {{-YARD, -YARD}, {YARD, -YARD}, {YARD, YARD}, {-YARD, YARD}};
            for (int i = 0; i < notes.length; i++) {
                stand(places[i][0], 2, places[i][1], "minecraft:note_block[note=" + notes[i] + "]");
            }
        }
    }

    /** @param tradition any but the one of the three corners, which is never inside of a village */
    public static synchronized SanctuaryPlan of(Ruin tradition) {
        if (tradition == Ruin.TRIANGULATION) {
            throw new IllegalArgumentException("three corners do not fit in a yard");
        }
        return PLANS.computeIfAbsent(tradition, SanctuaryPlan::new);
    }

    private static String lesson(Ruin tradition) {
        return tradition == Ruin.NETWORK ? "center" : tradition.getSerializedName();
    }

    /** The start of the keys of what the signs of a sanctuary say. */
    public static String key(Ruin tradition) {
        return KEY + tradition.getSerializedName() + ".";
    }

    // ---- the house

    private void turn(int x, int y, int z, String block) {
        turning.put(new BlockPos(x, y, z), new Put(RuinPlan.state(block), "", null, ""));
    }

    private void says(int x, int y, int z, String sign, String says) {
        turning.put(new BlockPos(x, y, z), new Put(RuinPlan.state(sign), "", null, says));
    }

    /** Six blocks along the street and seven away from it. The ridge runs along the street, and the eaves hang over both sides. */
    private void house() {
        boolean flat = house.roof().isEmpty();
        for (int x = 0; x <= 5; x++) {
            for (int z = 1; z <= 7; z++) {
                boolean side = x == 0 || x == 5;
                boolean front = z == 1 || z == 7;
                floor.add(new BlockPos(x, 0, z));
                turn(x, 0, z, house.floor());
                // Under a roof with two slopes, the walls at its ends go up as far as it does.
                int top = flat ? 4 : side ? 3 + Math.min(z - 1, 7 - z) : 3;
                for (int y = 1; y <= top; y++) {
                    if (side || front || flat && y == 4) {
                        turn(x, y, z, side && front ? house.post() : house.wall());
                    }
                }
                if (flat && (side || front)) {
                    turn(x, 5, z, house.ridge());
                }
            }
            for (int slope = 0; !flat && slope < 4; slope++) {
                turn(x, 3 + slope, slope, house.roof() + "[facing=south]");
                turn(x, 3 + slope, 8 - slope, house.roof() + "[facing=north]");
            }
            if (!flat) {
                turn(x, 7, 4, house.ridge());
                turn(x, 6, 4, house.wall());
            }
        }
        door(3, 1, "south");
        door(5, 4, "east");
        turn(0, 2, 4, "minecraft:glass_pane[north=true,south=true]");
        turn(1, 2, 1, "minecraft:glass_pane[east=true,west=true]");
        turn(3, 2, 7, "minecraft:glass_pane[east=true,west=true]");
        // Two beds: one for the Mathemagician, and one for a child of the village.
        turn(1, 1, 2, "minecraft:" + house.bed() + "_bed[facing=north,part=head]");
        turn(1, 1, 3, "minecraft:" + house.bed() + "_bed[facing=north,part=foot]");
        turn(1, 1, 6, "minecraft:" + house.bed() + "_bed[facing=south,part=head]");
        turn(1, 1, 5, "minecraft:" + house.bed() + "_bed[facing=south,part=foot]");
        turn(4, 1, 6, "minecraft:chest[facing=north]");
        turn(2, 1, 6, "minecraft:bookshelf");
        turn(2, 2, 6, "minecraft:lantern");
        turning.put(TABLE, new Put(ModBlocks.DEMONSTRATION_TABLE.get().defaultBlockState(), "", null, ""));
        turn(3, 0, 0, house.path());
        turn(0, 1, 0, "minecraft:" + house.wood() + "_fence");
        turn(0, 2, 0, "minecraft:lantern");
        // Whoever stands in the street reads from the side of the sanctuary to the door.
        String sign = "minecraft:" + house.wood() + "_wall_sign[facing=north]";
        says(2, 2, 0, sign, "door");
        says(5, 2, 0, sign, "is");
        says(4, 2, 0, sign, "use");
    }

    private void door(int x, int z, String facing) {
        turn(x, 1, z, "minecraft:" + house.wood() + "_door[half=lower,facing=" + facing + "]");
        turn(x, 2, z, "minecraft:" + house.wood() + "_door[half=upper,facing=" + facing + "]");
    }

    private void yard() {
        for (int x = ANCHOR.getX() - YARD; x < SIZE.getX(); x++) {
            for (int z = 0; z < SIZE.getZ(); z++) {
                floor.add(new BlockPos(x, 0, z));
            }
        }
    }

    /** The Center of the yard reaches into the house: a board on the wall, a furnace that feeds itself, and a lamp that knows the night. */
    private void works() {
        turn(BOARD.getX(), BOARD.getY(), BOARD.getZ(), "mathmod:network_board[facing=south]");
        turn(SUPPLIES.getX(), SUPPLIES.getY(), SUPPLIES.getZ(), "minecraft:barrel[facing=up]");
        sheet(SUPPLIES, Direction.NORTH, HouseDrawings.store());
        sheet(new BlockPos(4, 1, 6), Direction.NORTH, HouseDrawings.store());
        // The furnace stands where the window was, on nothing, because its ingots only come out below.
        turn(3, 2, 7, house.wall());
        turn(4, 2, 7, "minecraft:glass_pane[east=true,west=true]");
        turn(FURNACE.getX(), FURNACE.getY(), FURNACE.getZ(), "minecraft:furnace[facing=north]");
        sheet(FURNACE, Direction.UP, HouseDrawings.carry(HouseDrawings.matter("#c:raw_materials/iron"), Sign.HERE));
        sheet(FURNACE, Direction.NORTH, HouseDrawings.keep(HouseDrawings.matter("minecraft:coal"), 1));
        sheet(FURNACE, Direction.DOWN, HouseDrawings.carry(HouseDrawings.sign(Sign.ANYTHING), Sign.NETWORK));
        turning.put(SEALED, new Put(ModBlocks.SEALED_BLOCK.get().defaultBlockState(), "", null, ""));
        turn(LAMP.getX(), LAMP.getY(), LAMP.getZ(), "minecraft:copper_bulb");
        sheet(LAMP, Direction.EAST, HouseDrawings.lesson("night"));
        for (int x = 0; x <= 5; x++) {
            floor.add(new BlockPos(x, 0, 8));
            turn(x, 0, 8, house.floor());
        }
        turn(FORGE.getX(), FORGE.getY(), FORGE.getZ(), "minecraft:copper_block");
        sheet(FORGE, Direction.UP, HouseDrawings.purify("#c:raw_materials/copper"));
        // What the Dregs of the disc did to it.
        turn(FORGE.getX() - 1, FORGE.getY(), FORGE.getZ(), "minecraft:weathered_copper");
        turn(ACCUMULATOR.getX(), ACCUMULATOR.getY(), ACCUMULATOR.getZ(), "mathmod:accumulator");
        sheet(ACCUMULATOR, Direction.UP, HouseDrawings.store());
        for (int x = 0; x <= 1; x++) {
            turn(ENGINE.getX() + x, ENGINE.getY(), ENGINE.getZ(), "minecraft:packed_ice");
        }
        sheet(ENGINE, Direction.UP, HouseDrawings.engine("minecraft:coal", 2));
    }

    private void sheet(BlockPos carrier, Direction side, ChalkDrawing drawing) {
        turning.put(carrier.relative(side), new Put(ModBlocks.RITUAL_SHEET.get().defaultBlockState().setValue(RitualSheetBlock.FACING, side), "", drawing, ""));
    }

    // ---- the sanctuary

    private void stand(int x, int y, int z, String block) {
        standing.put(new BlockPos(x, y, z), new Put(RuinPlan.state(block), "", null, ""));
    }

    /** A roof on the four columns. It is over the layers that an altar counts, and keeps rain and snow off the chalk. */
    private void shelter() {
        for (int x = -YARD; x <= YARD; x++) {
            for (int z = -YARD; z <= YARD; z++) {
                boolean corner = Math.abs(x) == YARD && Math.abs(z) == YARD;
                stand(x, 5, z, "minecraft:" + tradition.wood + (corner ? "_planks" : "_slab"));
                if (corner) {
                    stand(x, 4, z, "minecraft:stripped_" + tradition.wood + "_log");
                }
            }
        }
    }

    /** Its mould is a small canopy. The larger one stands over it, and misses its second layer. */
    private Map<BlockPos, Put> lathe() {
        for (int x : new int[]{-YARD, YARD}) {
            for (int z : new int[]{-YARD, YARD}) {
                stand(x, 0, z, tradition.carved);
                stand(x, 1, z, tradition.bricks);
                stand(x, 2, z, tradition.wall());
            }
        }
        stand(0, 0, YARD, "minecraft:stonecutter[facing=north]");
        stand(-1, 0, YARD, "minecraft:chest[facing=north]");
        stand(1, 0, YARD, "minecraft:chest[facing=north]");
        Set<Cell> mould = new HashSet<>(Set.of(new Cell(0, 2, 0)));
        for (int y = 0; y < OVER_MOULD; y++) {
            for (int z : new int[]{-1, 1}) {
                stand(0, y, z, y == OVER_MOULD - 1 ? tradition.accent : "minecraft:stripped_spruce_log");
            }
            if (y > 0) {
                mould.add(new Cell(1, y - 1, 0));
            }
        }
        stand(0, OVER_MOULD - 1, 0, tradition.accent);
        Put anchor = RuinPlan.standing(tradition, "lathe").get(BlockPos.ZERO);
        standing.put(BlockPos.ZERO, anchor);
        Piece piece = new Piece(CircleReading.of(anchor.drawing()).slice().orElseThrow(), mould);
        piece.parts(OVER_MOULD).forEach(part -> stand(part.x(), OVER_MOULD, part.z(), tradition.accent));
        return Map.of();
    }

    /** What the Anchor remembers: the ritual is at work before anybody comes, and is an example, not a discovery. */
    private CompoundTag remembers(CompoundTag tag, CircleReading circle) {
        tag.putBoolean(RuneAnchorBlockEntity.SHOWN_TAG, true);
        switch (tradition) {
            // One payment, which lasts as long as any other.
            case CORRESPONDENCE -> tag.put(RuneAnchorBlockEntity.RITUAL_TAG, CorrespondenceRitual.burning(KeptCircle.of(circle).orElseThrow().period()));
            case GNOMON -> tag.put(RuneAnchorBlockEntity.SHADOWS_TAG, EratosthenesGnomon.alreadyMeasured(circle));
            case LATHE -> tag.put(RuneAnchorBlockEntity.LATHE_TAG, CavalieriLathe.covered(OVER_MOULD));
            case NETWORK -> tag.put(RuneAnchorBlockEntity.CENTER_TAG, NetworkCenter.burning());
            default -> {
                // The Choir listens to itself.
            }
        }
        return tag;
    }

    // ---- the world

    /** A place of the box in the world. @param origin where the corner of the box is */
    public static BlockPos at(BlockPos cell, BlockPos origin, Rotation rotation) {
        return StructureTemplate.transform(cell, Mirror.NONE, rotation, BlockPos.ZERO).offset(origin);
    }

    public static BoundingBox box(BlockPos origin, Rotation rotation) {
        return BoundingBox.fromCorners(at(BlockPos.ZERO, origin, rotation), at(new BlockPos(SIZE.getX() - 1, SIZE.getY() - 1, SIZE.getZ() - 1), origin, rotation));
    }

    /** Puts up the part that is inside these bounds. */
    public void place(WorldGenLevel level, BlockPos origin, Rotation rotation, BoundingBox bounds, RandomSource random) {
        BlockPos anchor = at(ANCHOR, origin, rotation);
        Map<BlockPos, Put> puts = new HashMap<>();
        turning.forEach((cell, put) -> puts.put(at(cell, origin, rotation), new Put(put.state().rotate(rotation), put.item(), put.drawing(), put.says())));
        standing.forEach((cell, put) -> puts.put(anchor.offset(cell), put));
        BlockState bricks = RuinPlan.state(tradition.bricks);
        BlockState worn = RuinPlan.state(tradition.worn);
        BlockState ground = RuinPlan.state(house.ground());
        for (int x = 0; x < SIZE.getX(); x++) {
            for (int z = 0; z < SIZE.getZ(); z++) {
                BlockPos cell = new BlockPos(x, 0, z);
                BlockPos pos = at(cell, origin, rotation);
                if (!bounds.isInside(pos)) {
                    continue;
                }
                boolean paved = floor.contains(cell);
                if (paved && !puts.containsKey(pos)) {
                    BlockPos away = pos.subtract(anchor);
                    boolean edge = Math.max(Math.abs(away.getX()), Math.abs(away.getZ())) >= YARD;
                    level.setBlock(pos, edge ? worn : bricks, Block.UPDATE_CLIENTS);
                } else if (!paved && !puts.containsKey(pos) && !level.getBlockState(pos).isSolidRender(level, pos)) {
                    level.setBlock(pos, ground, Block.UPDATE_CLIENTS);
                }
                for (int down = 1; down <= FOUNDATION && !level.getBlockState(pos.below(down)).isSolidRender(level, pos.below(down)); down++) {
                    level.setBlock(pos.below(down), paved ? bricks : ground.is(Blocks.SAND) ? Blocks.SANDSTONE.defaultBlockState() : Blocks.DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                for (int y = 1; y < SIZE.getY(); y++) {
                    if (!puts.containsKey(pos.above(y)) && !level.getBlockState(pos.above(y)).isAir()) {
                        level.setBlock(pos.above(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        List<BlockPos> walls = new ArrayList<>();
        puts.forEach((pos, put) -> {
            if (!bounds.isInside(pos)) {
                return;
            }
            level.setBlock(pos, put.state(), Block.UPDATE_CLIENTS);
            if (put.state().getBlock() instanceof WallBlock) {
                walls.add(pos);
            }
            BlockEntity entity = level.getBlockEntity(pos);
            CompoundTag tag = RuinPlan.tag(put, put.says().equals("door") ? KEY : key(tradition), level.registryAccess());
            if (put.drawing() != null && entity instanceof RuneAnchorBlockEntity) {
                remembers(tag, CircleReading.of(put.drawing()));
            }
            if (entity != null && !tag.isEmpty()) {
                entity.loadWithComponents(tag, level.registryAccess());
            }
            if (entity instanceof RemainderCisternBlockEntity cistern) {
                cistern.fill(REMAINDER);
            }
            if (entity instanceof SealedBlockEntity seal) {
                CompoundTag inside = new CompoundTag();
                inside.putString(RandomizableContainer.LOOT_TABLE_TAG, BROUGHT.location().toString());
                inside.putLong(RandomizableContainer.LOOT_TABLE_SEED_TAG, random.nextLong());
                seal.putAway(SealedContent.facing(Blocks.CHEST.defaultBlockState(), rotation.rotate(Direction.EAST)), inside);
            }
            if (entity instanceof RandomizableContainerBlockEntity container) {
                if (pos.equals(anchor.offset(-1, 0, YARD))) {
                    container.setItem(0, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(tradition.accent)), PLANKS));
                } else if (!pos.equals(anchor.offset(1, 0, YARD))) {
                    container.setLootTable(put.state().is(Blocks.BARREL) ? ORE : LOOT, random.nextLong());
                }
            }
        });
        RuinPlan.join(level, walls);
    }

    public Ruin tradition() {
        return tradition;
    }

    /** What belongs at a place of the sanctuary, counted from its Anchor, or {@code null} for nothing. */
    public BlockState at(BlockPos cell) {
        return standing.containsKey(cell) ? standing.get(cell).state() : null;
    }
}
