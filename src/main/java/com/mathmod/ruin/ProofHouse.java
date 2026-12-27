package com.mathmod.ruin;

import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RitualSheetBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Sign;
import com.mathmod.registry.ModBlocks;
import com.mathmod.ruin.RuinPlan.Put;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A house where magic does all the work, counted from the Anchor of its network. There is no redstone, no hopper and no machine in
 * it. Its test lives in it for a day, and its pictures are taken in it. No world has one by itself.
 */
public final class ProofHouse {
    /** The Center has to stand here in its chunk, so that the Gnomon and its Cistern are in the same one. */
    public static final int IN_CHUNK = 8;
    /** The two corners of the box, with the cellar and the ground before the door. */
    public static final BlockPos LOW = new BlockPos(-15, -3, -8);
    public static final BlockPos HIGH = new BlockPos(17, 6, 15);

    public static final BlockPos CENTER = BlockPos.ZERO;
    /** In the floor. It pays for the network, and the Gnomon fills it. */
    public static final BlockPos CISTERN = new BlockPos(4, -1, 1);
    public static final BlockPos GNOMON = new BlockPos(5, 0, 1);
    public static final BlockPos CHEST = new BlockPos(5, 0, -4);
    public static final BlockPos SECOND_CHEST = new BlockPos(5, 0, 4);
    public static final BlockPos BOARD = new BlockPos(5, 1, -5);
    public static final BlockPos ALTAR = new BlockPos(10, 0, 0);
    public static final BlockPos ROLL = new BlockPos(-3, 0, 9);
    public static final BlockPos DOOR = new BlockPos(-7, 0, 9);
    public static final BlockPos GUARD = new BlockPos(-10, 0, 9);
    public static final BlockPos GATHER = new BlockPos(10, 0, 9);
    public static final double GATHERS = 3.0D;
    public static final BlockPos FURNACE = new BlockPos(2, 1, 12);
    public static final BlockPos TABLE = new BlockPos(5, 0, 12);
    public static final List<BlockPos> LAMPS = List.of(new BlockPos(-7, 3, 9), new BlockPos(5, 3, -6), new BlockPos(3, 3, 13), new BlockPos(15, 3, 3));
    /** What the network keeps in the Cisterns of the altar and of the guard, in eighths of a stack. */
    private static final int ALTAR_DOTS = 1;
    private static final int GUARD_DOTS = 3;

    /** Inside of the walls. */
    private static final int WEST = -6;
    private static final int EAST = 14;
    private static final int NORTH = -5;
    private static final int SOUTH = 12;
    private static final int CEILING = 5;

    private static ProofHouse plan;

    private final Map<BlockPos, Put> puts = new LinkedHashMap<>();
    /** What needs something else to hold it comes last. */
    private final Map<BlockPos, Put> sheets = new LinkedHashMap<>();

    private ProofHouse() {
        shell();
        RuinPlan.standing(Ruin.NETWORK, "center").forEach((cell, put) -> puts.put(CENTER.offset(cell), put));
        RuinPlan.standing(Ruin.CORRESPONDENCE, "correspondence").forEach((cell, put) -> puts.put(ALTAR.offset(cell), put));

        put(CISTERN, "mathmod:remainder_cistern");
        sheet(CISTERN, Direction.DOWN, HouseDrawings.store());
        put(GNOMON, "mathmod:gnomon");
        put(CHEST, "minecraft:chest[facing=west]");
        sheet(CHEST, Direction.SOUTH, HouseDrawings.store());
        put(SECOND_CHEST, "minecraft:chest[facing=west]");
        sheet(SECOND_CHEST, Direction.NORTH, HouseDrawings.store());
        put(BOARD, "mathmod:network_board[facing=south]");

        put(FURNACE, "minecraft:furnace[facing=north]");
        sheet(FURNACE, Direction.UP, HouseDrawings.carry(HouseDrawings.matter("#c:raw_materials"), Sign.HERE));
        sheet(FURNACE, Direction.EAST, HouseDrawings.keep(HouseDrawings.matter("minecraft:coal"), 1));
        sheet(FURNACE, Direction.DOWN, HouseDrawings.carry(HouseDrawings.sign(Sign.ANYTHING), Sign.NETWORK));

        put(TABLE, "minecraft:crafting_table");
        sheet(TABLE, Direction.UP, HouseDrawings.make("minecraft:bread", 1));
        sheet(TABLE, Direction.WEST, HouseDrawings.make("minecraft:oak_planks", 1));
        sheet(TABLE, Direction.NORTH, HouseDrawings.make("minecraft:stick", 1));
        sheet(TABLE, Direction.EAST, HouseDrawings.make("minecraft:torch", 1));

        anchor(ROLL, HouseDrawings.lesson("roll"));
        put(DOOR, "minecraft:iron_door[facing=east,half=lower]");
        put(DOOR.above(), "minecraft:iron_door[facing=east,half=upper]");
        sheet(DOOR.above(), Direction.EAST, HouseDrawings.lesson("door"));
        for (BlockPos lamp : LAMPS) {
            put(lamp, "minecraft:copper_bulb");
            sheet(lamp, lamp.getX() < WEST ? Direction.EAST : lamp.getX() > EAST ? Direction.WEST : lamp.getZ() < NORTH ? Direction.SOUTH : Direction.NORTH, HouseDrawings.lesson("night"));
        }
        anchor(GATHER, HouseDrawings.gather(GATHERS));

        anchor(GUARD, HouseDrawings.throwsFoes());
        sheet(GUARD, Direction.NORTH, HouseDrawings.alarm());
        for (BlockPos paid : List.of(ALTAR, GUARD)) {
            put(paid.below(), "mathmod:remainder_cistern");
            sheet(paid.below(), Direction.DOWN, HouseDrawings.keep(HouseDrawings.sign(Sign.REMAINDER), paid.equals(ALTAR) ? ALTAR_DOTS : GUARD_DOTS));
        }
    }

    public static synchronized ProofHouse plan() {
        if (plan == null) {
            plan = new ProofHouse();
        }
        return plan;
    }

    private void put(BlockPos at, String block) {
        puts.put(at, new Put(RuinPlan.state(block), "", null, ""));
    }

    private void anchor(BlockPos at, ChalkDrawing drawing) {
        puts.put(at, new Put(RuinPlan.state("mathmod:rune_anchor"), "", drawing, ""));
    }

    private void sheet(BlockPos carrier, Direction side, ChalkDrawing drawing) {
        sheets.put(carrier.relative(side), new Put(ModBlocks.RITUAL_SHEET.get().defaultBlockState().setValue(RitualSheetBlock.FACING, side), "", drawing, ""));
    }

    /** The ground, a cellar as high as one block, the floor over it, the walls and the roof. */
    private void shell() {
        for (int x = LOW.getX(); x <= HIGH.getX(); x++) {
            for (int z = LOW.getZ(); z <= HIGH.getZ(); z++) {
                boolean inside = x >= WEST && x <= EAST && z >= NORTH && z <= SOUTH;
                boolean covered = x >= WEST - 1 && x <= EAST + 1 && z >= NORTH - 1 && z <= SOUTH + 1;
                put(new BlockPos(x, LOW.getY(), z), "minecraft:stone_bricks");
                boolean pit = inside || Math.abs(x - GUARD.getX()) <= 1 && Math.abs(z - GUARD.getZ()) <= 1;
                if (!pit) {
                    put(new BlockPos(x, -2, z), "minecraft:stone_bricks");
                }
                put(new BlockPos(x, -1, z), inside ? "minecraft:polished_diorite" : covered || Math.abs(z - DOOR.getZ()) <= 1 && x < WEST ? "minecraft:stone_bricks" : "minecraft:grass_block");
                if (!covered) {
                    continue;
                }
                for (int y = 0; y <= CEILING && !inside; y++) {
                    boolean corner = (x < WEST || x > EAST) && (z < NORTH || z > SOUTH);
                    boolean post = corner || (z < NORTH || z > SOUTH ? Math.floorMod(x, 7) == 0 : Math.floorMod(z, 6) == 0);
                    boolean window = !post && (y == 1 || y == 2) && (z < NORTH || z > SOUTH ? Math.floorMod(x, 7) == 3 || Math.floorMod(x, 7) == 4 : Math.floorMod(z, 6) == 3 && z != DOOR.getZ());
                    put(new BlockPos(x, y, z), post ? "minecraft:stripped_spruce_log" : window ? "minecraft:glass" : "minecraft:spruce_planks");
                }
                // The sun reaches the needle of the Gnomon.
                put(new BlockPos(x, HIGH.getY(), z), Math.abs(x - GNOMON.getX()) <= 1 && Math.abs(z - GNOMON.getZ()) <= 1 ? "minecraft:glass" : "minecraft:spruce_slab");
            }
        }
        put(new BlockPos(13, 0, NORTH), "minecraft:light_blue_bed[facing=east,part=head]");
        put(new BlockPos(12, 0, NORTH), "minecraft:light_blue_bed[facing=east,part=foot]");
        for (int x = WEST; x <= -4; x++) {
            put(new BlockPos(x, 0, NORTH), "minecraft:bookshelf");
        }
    }

    /** What stands at a place, or {@code null} for nothing. */
    public BlockState at(BlockPos cell) {
        Put put = sheets.containsKey(cell) ? sheets.get(cell) : puts.get(cell);
        return put == null ? null : put.state();
    }

    /** @param center where the Center stands, at {@link #IN_CHUNK} of its chunk on both sides */
    public void build(ServerLevel level, BlockPos center) {
        if ((center.getX() & 15) != IN_CHUNK || (center.getZ() & 15) != IN_CHUNK) {
            throw new IllegalArgumentException("the Gnomon would be in another chunk than its Cistern: " + center);
        }
        List<BlockPos> walls = new ArrayList<>();
        for (Map<BlockPos, Put> part : List.of(puts, sheets)) {
            part.forEach((cell, put) -> {
                BlockPos pos = center.offset(cell);
                level.setBlock(pos, put.state(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                if (put.state().getBlock() instanceof WallBlock) {
                    walls.add(pos);
                }
                BlockEntity entity = level.getBlockEntity(pos);
                CompoundTag tag = RuinPlan.tag(put, "", level.registryAccess());
                // By hand, and not from an old time: nobody finds this house, so its chalk is new.
                tag.remove(RuneAnchorBlockEntity.ANCIENT_TAG);
                if (entity != null && !tag.isEmpty()) {
                    entity.loadWithComponents(tag, level.registryAccess());
                    entity.setChanged();
                    level.sendBlockUpdated(pos, put.state(), put.state(), Block.UPDATE_CLIENTS);
                }
            });
        }
        RuinPlan.join(level, walls);
    }

    public static RemainderCisternBlockEntity cistern(ServerLevel level, BlockPos pos) {
        return (RemainderCisternBlockEntity) level.getBlockEntity(pos);
    }

    public static RuneAnchorBlockEntity anchor(ServerLevel level, BlockPos pos) {
        return (RuneAnchorBlockEntity) level.getBlockEntity(pos);
    }
}
