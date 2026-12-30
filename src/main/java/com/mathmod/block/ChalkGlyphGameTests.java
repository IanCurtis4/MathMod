package com.mathmod.block;

import com.mathmod.item.ChalkPurse;
import com.mathmod.MathMod;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.item.ChalkItem;
import com.mathmod.program.AnchorProgramPreset;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.item.Items;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction8;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static net.minecraft.core.Direction8.EAST;
import static net.minecraft.core.Direction8.NORTH;
import static net.minecraft.core.Direction8.NORTH_EAST;
import static net.minecraft.core.Direction8.NORTH_WEST;
import static net.minecraft.core.Direction8.SOUTH;
import static net.minecraft.core.Direction8.SOUTH_EAST;
import static net.minecraft.core.Direction8.SOUTH_WEST;
import static net.minecraft.core.Direction8.WEST;

/** Chalk lines: what drawing costs, how lines join, and what erases them. Each test uses its own height. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ChalkGlyphGameTests {
    private ChalkGlyphGameTests() {
    }

    @GameTest(template = "empty")
    public static void drawingSpendsOneBlockOfChalk(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper, 200);
        ServerPlayer player = player(helper, center);
        helper.assertTrue(use(player, center.below(), Direction.UP).consumesAction() && isLine(level, center), "the floor must take a line");
        helper.assertTrue(ChalkPurse.count(player, ModItems.CHALK.get()) == 8 * ChalkPurse.whole() - 1 && player.getMainHandItem().getCount() == 7, "a line must spend one block, from a chalk that leaves the stack");

        helper.assertTrue(use(player, center, Direction.UP) == InteractionResult.FAIL, "holding the button on a line must do nothing");
        level.setBlockAndUpdate(center.east().below(), Blocks.OAK_LEAVES.defaultBlockState());
        helper.assertTrue(use(player, center.east().below(), Direction.UP) == InteractionResult.FAIL, "leaves must not hold a line");
        level.setBlockAndUpdate(center.north(), Blocks.FIRE.defaultBlockState());
        helper.assertTrue(level.getBlockState(center).isAir(), "fire beside a line must burn it");
        helper.assertTrue(use(player, center.below(), Direction.UP) == InteractionResult.FAIL, "a line must not be drawn beside fire");
        helper.assertTrue(ChalkPurse.count(player, ModItems.CHALK.get()) == 8 * ChalkPurse.whole() - 1, "a refused line must not spend chalk");
        clear(level, center);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void linesJoinSidesFirstAndThenCorners(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper, 208);
        ServerPlayer player = player(helper, center);
        draw(player, center);
        links(helper, center);
        draw(player, center.south().east());
        links(helper, center, SOUTH_EAST);
        links(helper, center.south().east(), NORTH_WEST);

        // A line that goes around the corner takes the place of the diagonal, and gives it back when it leaves.
        draw(player, center.east());
        links(helper, center, EAST);
        links(helper, center.east(), WEST, SOUTH);
        links(helper, center.south().east(), NORTH);
        level.removeBlock(center.east(), false);
        links(helper, center, SOUTH_EAST);
        links(helper, center.south().east(), NORTH_WEST);
        level.removeBlock(center.south().east(), false);
        links(helper, center);

        for (BlockPos corner : new BlockPos[]{center.north().east(), center.north().west(), center.south().west()}) {
            draw(player, corner);
        }
        links(helper, center, NORTH_EAST, NORTH_WEST, SOUTH_WEST);
        level.removeBlock(center, false);
        links(helper, center.north().east());
        clear(level, center);

        BlockState bent = ModBlocks.CHALK_GLYPH.get().defaultBlockState()
                .setValue(ChalkGlyphBlock.LINKS.get(NORTH.ordinal()), true)
                .setValue(ChalkGlyphBlock.LINKS.get(SOUTH_EAST.ordinal()), true);
        helper.assertTrue(links(bent.rotate(Rotation.CLOCKWISE_90)).equals(Set.of(EAST, SOUTH_WEST)), "a turned structure must turn its lines");
        helper.assertTrue(links(bent.mirror(Mirror.LEFT_RIGHT)).equals(Set.of(SOUTH, NORTH_EAST)), "a mirrored structure must mirror its lines");
        helper.assertTrue(links(bent.mirror(Mirror.FRONT_BACK)).equals(Set.of(NORTH, SOUTH_WEST)), "a mirrored structure must mirror its lines");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sneakingWithChalkOnlyErases(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper, 216);
        ServerPlayer player = player(helper, center);
        draw(player, center);
        draw(player, center.east());
        player.setShiftKeyDown(true);
        helper.assertTrue(use(player, center.west().below(), Direction.UP) == InteractionResult.FAIL && !isLine(level, center.west()),
                "sneaking must not draw");
        helper.assertTrue(use(player, center.east(), Direction.UP).consumesAction() && !isLine(level, center.east()),
                "sneaking must erase the line");
        links(helper, center);

        BlockPos anchorPos = center.south();
        level.setBlockAndUpdate(anchorPos, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(anchorPos);
        player.setShiftKeyDown(false);
        ChalkItem.inscribe(player, anchorPos, AnchorProgramPreset.ANCHOR_PULSE.id());
        helper.assertTrue(anchor.hasProgram(), "chalk must still inscribe an anchor");
        player.setShiftKeyDown(true);
        use(player, anchorPos, Direction.UP);
        helper.assertTrue(!anchor.hasProgram(), "sneaking must still erase the inscription");
        helper.assertTrue(ChalkPurse.count(player, ModItems.CHALK.get()) == 8 * ChalkPurse.whole() - 2, "only the two lines must have spent chalk");

        player.setShiftKeyDown(false);
        helper.assertTrue(player.gameMode.destroyBlock(center), "a hand must break a line");
        draw(player, center);
        level.setBlockAndUpdate(center.below(), Blocks.AIR.defaultBlockState());
        helper.assertTrue(level.getBlockState(center).isAir(), "a line must not float");
        helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(center).inflate(3.0D)).isEmpty(),
                "an erased line must not give chalk back");
        clear(level, center);
        helper.succeed();
    }

    /** Far from the other tests: those that build higher in the same chunk would keep the rain off. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void rainAndWaterWashLines(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos open = middle(helper.absolutePos(BlockPos.ZERO).east(320), 224);
        BlockPos covered = open.west();
        BlockPos flooded = open.north().east();
        BlockPos source = flooded.south();
        ChunkPos chunk = new ChunkPos(open);
        level.setChunkForced(chunk.x, chunk.z, true);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(level.isPositionEntityTicking(open) && level.canSeeSky(open), "the chunk is still loading"))
                .thenExecute(() -> {
                    floor(level, open);
                    ServerPlayer player = player(helper, open);
                    draw(player, open);
                    draw(player, covered);
                    draw(player, flooded);
                    level.setBlockAndUpdate(covered.above(2), Blocks.STONE.defaultBlockState());
                    // A walled corner of two blocks: the water has nowhere else to go.
                    level.setBlockAndUpdate(source.south(), Blocks.STONE.defaultBlockState());
                    for (BlockPos wall : new BlockPos[]{source.east(), flooded.east(), flooded.north(), flooded.west()}) {
                        level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
                    }
                })
                .thenIdle(20)
                .thenExecute(() -> {
                    float rain = level.getRainLevel(1.0F);
                    level.setRainLevel(0.0F);
                    level.getBlockState(open).randomTick(level, open, level.random);
                    helper.assertTrue(isLine(level, open), "a dry day must not wash a line");
                    level.setRainLevel(1.0F);
                    level.getBlockState(open).randomTick(level, open, level.random);
                    level.getBlockState(covered).randomTick(level, covered, level.random);
                    level.setRainLevel(rain);
                    helper.assertTrue(!isLine(level, open), "rain must wash a line under the open sky");
                    helper.assertTrue(isLine(level, covered), "a roof must keep the line");
                    level.setBlockAndUpdate(open, Blocks.STONE.defaultBlockState());
                    level.setBlockAndUpdate(source, Blocks.WATER.defaultBlockState());
                })
                .thenIdle(30)
                .thenExecute(() -> {
                    helper.assertTrue(!isLine(level, flooded), "flowing water must take the line");
                    helper.assertTrue(isLine(level, covered), "water that does not reach a line must not erase it");
                    level.setBlockAndUpdate(source, Blocks.AIR.defaultBlockState());
                    clear(level, open);
                    level.setChunkForced(chunk.x, chunk.z, false);
                })
                .thenSucceed();
    }

    /** Waxed lines stand in still water, stop what runs, and only chalk takes them off. */
    @GameTest(template = "empty")
    public static void waxHoldsALineInStillWater(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = floor(helper, 232);
        ServerPlayer player = player(helper, center);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            level.setBlockAndUpdate(center.relative(side), Blocks.STONE.defaultBlockState());
        }
        level.setBlockAndUpdate(center, Blocks.WATER.defaultBlockState());
        helper.assertTrue(!use(player, center.below(), Direction.UP).consumesAction() && !isLine(level, center), "plain chalk in water");
        ItemStack waxed = new ItemStack(ModItems.WAXED_CHALK.get(ChalkColor.WHITE).get(), 8);
        player.setItemInHand(InteractionHand.MAIN_HAND, waxed);
        draw(player, center);
        BlockState wet = level.getBlockState(center);
        helper.assertTrue(isLine(level, center) && wet.getFluidState().isSource() && ChalkPurse.count(player, waxed.getItem()) == 8 * ChalkPurse.whole() - 1, "a line in water: " + wet);
        level.setBlockAndUpdate(center, Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 3));
        helper.assertTrue(!use(player, center.below(), Direction.UP).consumesAction(), "water that runs");
        level.setBlockAndUpdate(center, wet);
        ItemStack bucket = ((ChalkGlyphBlock) wet.getBlock()).pickupBlock(player, level, center, wet);
        BlockState dry = level.getBlockState(center);
        helper.assertTrue(bucket.is(Items.WATER_BUCKET) && isLine(level, center) && dry.getFluidState().isEmpty(), "a bucket takes only the water: " + dry);
        ChalkGlyphBlock line = (ChalkGlyphBlock) dry.getBlock();
        helper.assertTrue(!line.canPlaceLiquid(null, level, center, dry, Fluids.FLOWING_WATER) && line.placeLiquid(level, center, dry, Fluids.WATER.getSource(false))
                && isLine(level, center) && line.canPlaceLiquid(null, level, center, dry, Fluids.FLOWING_LAVA), "still water comes in, running water does not, and lava burns it");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertTrue(level.getBlockState(center).getDestroyProgress(player, level, center) == 0.0F, "a finger does not rub it off");
        player.setItemInHand(InteractionHand.MAIN_HAND, waxed);
        player.setShiftKeyDown(true);
        use(player, center, Direction.UP);
        helper.assertTrue(!isLine(level, center) && level.getFluidState(center).isSource(), "chalk does, and the water stays: " + level.getBlockState(center));
        clear(level, center);
        helper.succeed();
    }

    /** A 5 by 5 stone floor. Returns the free block above its center. */
    private static BlockPos floor(GameTestHelper helper, int y) {
        BlockPos center = middle(helper.absolutePos(BlockPos.ZERO), y);
        floor(helper.getLevel(), center);
        return center;
    }

    private static void floor(ServerLevel level, BlockPos center) {
        clear(level, center);
        BlockPos.betweenClosed(center.offset(-2, -1, -2), center.offset(2, -1, 2))
                .forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
    }

    /** The middle of the chunk of a place. */
    private static BlockPos middle(BlockPos place, int y) {
        return new BlockPos((place.getX() & ~15) + 8, y, (place.getZ() & ~15) + 8);
    }

    private static void clear(ServerLevel level, BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, -1, -2), center.offset(2, 2, 2))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private static ServerPlayer player(GameTestHelper helper, BlockPos near) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(near.getX() + 0.5D, near.getY() + 1.0D, near.getZ() + 0.5D);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALK.get(), 8));
        return player;
    }

    private static void draw(ServerPlayer player, BlockPos pos) {
        if (!use(player, pos.below(), Direction.UP).consumesAction()) {
            throw new IllegalStateException("No line at " + pos);
        }
        // It is paid before anybody could rub it out.
        ChalkPurse.count(player, ModItems.CHALK.get());
    }

    private static InteractionResult use(ServerPlayer player, BlockPos pos, Direction face) {
        return player.gameMode.useItemOn(player, player.serverLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).relative(face, 0.5D), face, pos, false));
    }

    private static boolean isLine(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).is(ModBlocks.CHALK_GLYPH.get());
    }

    private static void links(GameTestHelper helper, BlockPos pos, Direction8... expected) {
        Set<Direction8> links = links(helper.getLevel().getBlockState(pos));
        helper.assertTrue(links.equals(Set.of(expected)), "expected links " + Arrays.toString(expected) + ", got " + links);
    }

    private static Set<Direction8> links(BlockState state) {
        return Arrays.stream(Direction8.values()).filter(side -> ChalkGlyphBlock.linked(state, side)).collect(Collectors.toSet());
    }
}
