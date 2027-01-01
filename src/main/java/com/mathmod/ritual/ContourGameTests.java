package com.mathmod.ritual;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Curve;
import com.mathmod.drawing.Spot;
import com.mathmod.drawing.Stroke;
import com.mathmod.item.ChalkPurse;
import com.mathmod.item.ContourWheels;
import com.mathmod.item.HeldButton;
import com.mathmod.item.LaidInstrument;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.tables.Prices;
import com.mathmod.tables.RitualSwitch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/** The toothed wheel on a line by hand: one more wheel for each touch, how far it misses, and what the chalk leaves. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ContourGameTests {
    private static final String BATCH = "contour_";
    private static final int HEIGHT = 148;
    private static final int RADIUS = 11;

    private ContourGameTests() {
    }

    @GameTest(template = "empty", batch = BATCH + 1)
    public static void aLineByHandComesBackAsWheels(GameTestHelper helper) {
        Site site = new Site(helper);
        ServerLevel level = site.level;
        List<BlockPos> line = new ArrayList<>();
        for (int i = -5; i <= 5; i++) {
            // A box with its north side pushed in by two.
            line.addAll(List.of(site.center.offset(i, 0, 5), site.center.offset(i, 0, Math.abs(i) < 3 ? -3 : -5), site.center.offset(-5, 0, i), site.center.offset(5, 0, i)));
        }
        line.addAll(List.of(site.center.offset(-3, 0, -4), site.center.offset(3, 0, -4)));
        line.forEach(pos -> level.setBlockAndUpdate(pos, ModBlocks.CHALK_GLYPH.get().defaultBlockState()));
        BlockPos gap = site.center.offset(0, 0, 5);
        BlockPos touched = site.center.offset(5, 0, 0);
        ItemStack wheel = new ItemStack(ModItems.TOOTHED_WHEEL.get());

        level.removeBlock(gap, false);
        site.use(wheel, touched, Direction.UP, false);
        helper.assertTrue(!wheel.has(ModDataComponents.LAID_INSTRUMENT.get()), "an open line has no wheels");
        level.setBlockAndUpdate(gap, ModBlocks.CHALK_GLYPH.get().defaultBlockState());

        site.use(wheel, touched, Direction.UP, false);
        helper.assertTrue(wheels(wheel) == 1, "one wheel: " + wheels(wheel));
        for (int i = 0; i < 7; i++) {
            site.use(wheel, gap, Direction.UP, false);
        }
        helper.assertTrue(wheels(wheel) == 8, "any block of it puts one more: " + wheels(wheel));
        site.use(wheel, touched, Direction.UP, true);
        helper.assertTrue(wheels(wheel) == 7, "and sneaking takes one off: " + wheels(wheel));

        site.use(wheel, site.center, Direction.UP, true);
        helper.assertTrue(site.anchor.drawing().strokes().size() == 1 && site.anchor.drawing().strokes().getFirst().guide() && site.spent() == 0 && wheels(wheel) == 7, "a guide is free, and the wheels stay: " + site.anchor.drawing());
        site.use(wheel, site.center, Direction.UP, false);
        Stroke drawn = site.anchor.drawing().strokes().getLast();
        helper.assertTrue(drawn instanceof Stroke.Bend bend && bend.curve() instanceof Curve.Wheels curve && curve.turns().size() == 7 && !drawn.guide(), "seven wheels: " + site.anchor.drawing());
        helper.assertTrue(site.spent() == drawn.chalk() + 7 * Prices.BLOCKS_PER_WHEEL.count() && wheels(wheel) == 0, "each wheel has its price: " + site.spent());

        RuneAnchorBlockEntity loaded = new RuneAnchorBlockEntity(site.center, site.anchor.getBlockState());
        loaded.loadWithComponents(site.anchor.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
        helper.assertTrue(loaded.drawing().equals(site.anchor.drawing()), "saved with the world: " + loaded.drawing());
        List<Component> told = ContourWheels.describe(level, site.center, loaded.drawing());
        helper.assertTrue(told.size() == 2 && told.getLast().getContents() instanceof TranslatableContents words && words.getKey().endsWith("contour_error") && words.getArgs()[0].equals(7), "the Anchor says how far it is: " + told);
        helper.assertTrue(line.stream().allMatch(pos -> level.getBlockState(pos).is(ModBlocks.CHALK_GLYPH.get())), "the line by hand stays");

        // Without the line there is nothing to measure against, and the wheels are still there to read.
        site.use(wheel, touched, Direction.UP, false);
        level.removeBlock(gap, false);
        helper.assertTrue(ContourWheels.describe(level, site.center, loaded.drawing()).size() == 1, "only the wheels are told");
        int before = site.spent();
        site.use(wheel, site.center, Direction.UP, false);
        helper.assertTrue(wheels(wheel) == 0 && site.spent() == before, "wheels on a broken line fall");

        // Turned off by a file.
        level.setBlockAndUpdate(gap, ModBlocks.CHALK_GLYPH.get().defaultBlockState());
        try {
            RitualSwitch.turnOff(List.of(RitualSwitch.CONTOUR));
            site.use(wheel, touched, Direction.UP, false);
            helper.assertTrue(wheels(wheel) == 0, "nobody starts it");
        } finally {
            RitualSwitch.turnOff(List.of());
        }

        // A ring still takes a wheel as before, also beside such a line.
        site.anchor.setDrawing(ChalkDrawing.EMPTY.circle(Spot.CENTER, new Spot(5.0D, 0.0D), true).drawing());
        site.use(wheel, touched, Direction.UP, false);
        helper.assertTrue(wheel.has(ModDataComponents.LAID_INSTRUMENT.get()) && wheels(wheel) == 0, "the ring goes first");
        site.finish();
    }

    private static int wheels(ItemStack stack) {
        LaidInstrument laid = stack.get(ModDataComponents.LAID_INSTRUMENT.get());
        return laid == null ? 0 : laid.wheels();
    }

    /** A floor with an Anchor in the middle, and somebody in survival with a stack of chalk. */
    private static final class Site {
        private final GameTestHelper helper;
        private final ServerLevel level;
        private final BlockPos center;
        private final RuneAnchorBlockEntity anchor;
        private final ServerPlayer player;
        /** What it holds to draw. */
        private final ItemStack chalk = new ItemStack(ModItems.CHALK.get(), 64);
        private final int before;

        Site(GameTestHelper helper) {
            this.helper = helper;
            level = helper.getLevel();
            BlockPos origin = helper.absolutePos(BlockPos.ZERO);
            center = new BlockPos((origin.getX() & ~15) + 8, HEIGHT, (origin.getZ() & ~15) + 8);
            clear();
            BlockPos.betweenClosed(center.offset(-RADIUS, -1, -RADIUS), center.offset(RADIUS, -1, RADIUS)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
            level.setBlockAndUpdate(center, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            anchor = (RuneAnchorBlockEntity) level.getBlockEntity(center);
            player = RitualGameTests.player(helper, center);
            player.setGameMode(GameType.SURVIVAL);
            player.moveTo(center.getX() + 0.5D, center.getY(), center.getZ() + 5.5D);
            player.getInventory().clearContent();
            player.getInventory().setItem(9, new ItemStack(ModItems.CHALK.get(), 64));
            before = 2 * ChalkPurse.count(player, ModItems.CHALK.get());
        }

        /** Blocks of chalk that are gone, wherever they came from. */
        int spent() {
            ItemStack held = player.getMainHandItem();
            player.setItemInHand(InteractionHand.MAIN_HAND, chalk);
            int left = ChalkPurse.count(player, ModItems.CHALK.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, held);
            return before - left;
        }

        /** As the game does it: first the item, then the block, and then the item on the block. */
        void use(ItemStack stack, BlockPos pos, Direction side, boolean sneaks) {
            HeldButton.release(player);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            player.setShiftKeyDown(sneaks);
            BlockHitResult hit = new BlockHitResult(new Vec3(pos.getX() + 0.5D, pos.getY() + (side == Direction.UP ? 0.0D : 0.25D), pos.getZ() + 0.5D), side, pos, false);
            player.gameMode.useItemOn(player, level, stack, InteractionHand.MAIN_HAND, hit);
            player.setShiftKeyDown(false);
        }

        void hand(BlockPos pos, Direction side, boolean sneaks) {
            use(ItemStack.EMPTY, pos, side, sneaks);
        }

        int dropped(net.minecraft.world.item.Item item) {
            return level.getEntitiesOfClass(ItemEntity.class, new AABB(center).inflate(RADIUS + 2.0D)).stream().filter(entity -> entity.getItem().is(item)).mapToInt(entity -> entity.getItem().getCount()).sum();
        }

        private void clear() {
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RADIUS, -1, -RADIUS), center.offset(RADIUS, 3, RADIUS))) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }

        void finish() {
            player.discard();
            level.getServer().getPlayerList().remove(player);
            clear();
            level.getEntitiesOfClass(ItemEntity.class, new AABB(center).inflate(RADIUS + 2.0D)).forEach(ItemEntity::discard);
            helper.succeed();
        }
    }
}
