package com.mathmod.ritual;

import com.mathmod.item.ChalkPurse;
import com.mathmod.MathMod;
import com.mathmod.block.GreatArcBlockEntity;
import com.mathmod.block.GreatArcs;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.DrawnPixels;
import com.mathmod.drawing.Shape;
import com.mathmod.great.GreatFigure;
import com.mathmod.great.GreatProfile;
import com.mathmod.great.GreatProfile.Cell;
import com.mathmod.great.GreatProfile.Drawn;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import com.mathmod.scene.RitualScene;
import com.mathmod.scene.RitualScenes;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** The circle over a great figure: how it is aimed, how its blocks become one arc, and how they come back. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GreatArcGameTests {
    private static final GreatFigure FIGURE = new GreatFigure(new Shape(4, 1), new DrawnPixels.Cell(0, -20));
    private static final GreatProfile CIRCLE = new GreatProfile(true, 3);
    /** Over the common tests, and under the figures between Anchors. */
    private static final int HEIGHT = 300;
    /** Between two uses, or they are one held button. */
    private static final int PRESS_TICKS = 7;
    private static final BlockState LOG = Blocks.OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);

    private GreatArcGameTests() {
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void halfAnArcIsEnoughAndBreaksAsAWhole(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos middle = middle(helper, 0);
        RuneAnchorBlockEntity anchor = anchor(level, middle);
        ServerPlayer player = RitualGameTests.player(helper, middle);
        Item chalk = ModItems.CHALK.get();
        List<Cell> half = CIRCLE.cells(Drawn.FIRST);
        BlockPos last = place(middle, half.getLast());
        BlockPos widest = place(middle, new Cell(-3, 4));

        helper.runAfterDelay(1, () -> use(player, new ItemStack(ModItems.DRAWING_COMPASS.get()), middle));
        helper.runAfterDelay(1 + PRESS_TICKS, () -> {
            // From the south, at the highest place of a circle of three.
            Vec3 eyes = new Vec3(middle.getX() + 0.5D, middle.getY() + 1.0D, middle.getZ() + 8.5D);
            Vec3 aim = middle.getCenter().add(0.0D, 7.0D, 0.0D).subtract(eyes);
            player.moveTo(eyes.x, eyes.y - player.getEyeHeight(), eyes.z, 180.0F, (float) -Math.toDegrees(Math.atan2(aim.y, -aim.z)));
            player.gameMode.useItem(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND);
            helper.assertTrue(anchor.profile().filter(CIRCLE::equals).isPresent(), "the compass leaves the guide of a circle: " + anchor.profile());

            RitualScene scene = RitualScenes.read(player, middle).orElseThrow();
            RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
            RitualScene.STREAM_CODEC.encode(buffer, scene);
            RitualScene told = RitualScene.STREAM_CODEC.decode(buffer);
            helper.assertTrue(told.great().equals(scene.great()) && told.great().orElseThrow().profile().equals(anchor.profile()) && told.height() == 8
                    && told.gaps().stream().filter(gap -> gap.expected() == Blocks.AIR).count() == half.size(), "the screen shows it with what it lacks: " + told.great() + ", " + told.height() + ", " + told.gaps().size());

            half.forEach(cell -> put(level, place(middle, cell), Blocks.STONE.defaultBlockState()));
            put(level, widest, LOG);
            put(level, last, Blocks.BARREL.defaultBlockState());
        });
        helper.runAfterDelay(1 + 2 * PRESS_TICKS, () -> {
            use(player, new ItemStack(chalk, 8), widest);
            helper.assertTrue(!anchor.profile().orElseThrow().stands() && ChalkPurse.count(player, chalk) == 8 * ChalkPurse.whole(), "a block that keeps things is no piece of an arc");
            put(level, last, Blocks.STONE.defaultBlockState());
        });
        helper.runAfterDelay(1 + 3 * PRESS_TICKS, () -> {
            use(player, player.getMainHandItem(), widest);
            helper.assertTrue(anchor.profile().orElseThrow().drawn() == Drawn.FIRST && ChalkPurse.count(player, chalk) == 8 * ChalkPurse.whole() - CIRCLE.chalk(Drawn.FIRST),
                    "half of the circle is enough: " + anchor.profile() + ", " + ChalkPurse.count(player, chalk));
            helper.assertTrue(half.stream().allMatch(cell -> level.getBlockState(place(middle, cell)).is(ModBlocks.GREAT_ARC.get())), "every block is a piece now");
            helper.assertTrue(level.getBlockEntity(widest) instanceof GreatArcBlockEntity arc && arc.block() == LOG && arc.piece().middle(widest).equals(middle), "which knows what it was");
            helper.assertTrue(RitualGameTests.reloaded(level, anchor).profile().equals(anchor.profile()), "it is saved");
            helper.assertTrue(!level.getBlockState(widest).getCollisionShape(level, widest).isEmpty(), "it is in the way");

            level.destroyBlock(last, true);
            helper.assertTrue(level.getBlockState(widest) == LOG && half.stream().filter(cell -> level.getBlockState(place(middle, cell)).is(Blocks.STONE)).count() == half.size() - 2,
                    "without one piece the others are blocks again");
            helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(last).inflate(2.0D)).stream().anyMatch(item -> item.getItem().is(Items.COBBLESTONE)), "and that one drops as it was");
            helper.assertTrue(anchor.profile().orElseThrow().drawn() == Drawn.NOTHING, "the guide stays: " + anchor.profile());
            clear(level, middle, player);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void theAnchorTakesItsArcWithIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos middle = middle(helper, -12);
        RuneAnchorBlockEntity anchor = anchor(level, middle);
        ServerPlayer player = RitualGameTests.player(helper, middle);
        anchor.setProfile(CIRCLE);
        CIRCLE.cells().forEach(cell -> put(level, place(middle, cell), LOG));
        BlockPos lowest = place(middle, new Cell(0, 1));

        helper.runAfterDelay(1, () -> {
            use(player, new ItemStack(ModItems.CHALK.get(), 8), lowest);
            helper.assertTrue(anchor.profile().orElseThrow().drawn() == Drawn.ALL && logs(level, middle) == 0L, "with both sides, the whole circle: " + anchor.profile());
        });
        helper.runAfterDelay(1 + PRESS_TICKS, () -> {
            player.setShiftKeyDown(true);
            use(player, player.getMainHandItem(), lowest);
            player.setShiftKeyDown(false);
            helper.assertTrue(anchor.profile().orElseThrow().drawn() == Drawn.NOTHING && logs(level, middle) == CIRCLE.cells().size(), "sneaking with chalk takes it apart: " + anchor.profile());
        });
        helper.runAfterDelay(1 + 2 * PRESS_TICKS, () -> {
            use(player, player.getMainHandItem(), lowest);
            helper.assertTrue(anchor.profile().orElseThrow().stands(), "and it can be made again");
            put(level, middle, Blocks.AIR.defaultBlockState());
            helper.assertTrue(logs(level, middle) == CIRCLE.cells().size(), "without the Anchor nothing holds it: " + logs(level, middle));
            clear(level, middle, player);
            helper.succeed();
        });
    }

    // ---- helpers

    /** @param up two tests can share a chunk, so each has layers of its own */
    private static BlockPos middle(GameTestHelper helper, int up) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        return new BlockPos((origin.getX() & ~15) + 8, HEIGHT + up, (origin.getZ() & ~15) + 8);
    }

    private static RuneAnchorBlockEntity anchor(ServerLevel level, BlockPos middle) {
        put(level, middle, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(middle);
        anchor.setGreat(FIGURE);
        return anchor;
    }

    private static BlockPos place(BlockPos middle, Cell cell) {
        return GreatArcs.place(middle, CIRCLE, cell);
    }

    private static long logs(ServerLevel level, BlockPos middle) {
        return CIRCLE.cells().stream().filter(cell -> level.getBlockState(place(middle, cell)) == LOG).count();
    }

    private static void put(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private static void use(ServerPlayer player, ItemStack stack, BlockPos pos) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItemOn(player, player.serverLevel(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(pos.getCenter().add(0.0D, 0.0D, 0.5D), Direction.SOUTH, pos, false));
    }

    private static void clear(ServerLevel level, BlockPos middle, ServerPlayer player) {
        level.getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(8.0D, 12.0D, 8.0D)).forEach(ItemEntity::discard);
        BlockPos.betweenClosed(middle.offset(-4, 0, 0), middle.offset(4, 8, 0)).forEach(pos -> put(level, pos, Blocks.AIR.defaultBlockState()));
        RitualGameTests.finish(level, middle, player);
    }
}
