package com.mathmod.seal;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.program.CirclePayment;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.registry.ModBlocks;
import com.mathmod.ritual.RitualEffects;
import com.mathmod.scene.Effect;
import com.mathmod.seal.SealGameTests.Site;
import com.mathmod.tables.BalanceGameTests;
import com.mathmod.tables.Prices;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.function.Consumer;

/** The chalk line that takes sealed blocks: all of them arrive with all that is in them, or none leaves and nothing is spent. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SealHaulGameTests {
    private static final String CIRCLE = "block.mathmod.rune_anchor.circle.";
    private static final String SEAL = "block.mathmod.sealed_block.";

    private SealHaulGameTests() {
    }

    @GameTest(template = "empty")
    public static void sealedBlocksGoWhereOneLooks(GameTestHelper helper) {
        try (Line line = new Line(helper)) {
            Site site = line.site;
            BlockPos goal = line.center.offset(3, 0, -3);
            int price = CirclePayment.amethyst(line.anchor.price(site.level));
            int alone = CirclePayment.price(line.anchor.circle()).points();
            helper.assertTrue(line.anchor.price(site.level).points() == alone + 3 * Prices.SEAL_CARRIED.count(), "each block adds to the price: " + line.anchor.price(site.level));
            Effect seen = RitualEffects.of(site.player, line.anchor);
            helper.assertTrue(seen.act() == Effect.Act.SEND && seen.note().isEmpty() && seen.sites().stream().map(Effect.Site::pos).toList().equals(line.sealed), "the screen shows which, the nearest first: " + seen);

            line.look(goal.below());
            line.refuses(null, CIRCLE + "sealed_in_person", "redstone answers for nothing");
            line.refuses(CIRCLE + "missing_material", "nobody paid");
            ItemEntity shards = line.drop(Items.AMETHYST_SHARD, price - 1);
            ItemEntity pearl = line.drop(Items.ENDER_PEARL, 1);
            line.refuses(CIRCLE + "missing_payment", "one shard is missing");
            shards.getItem().grow(1);

            site.player.moveTo(site.player.getX(), site.player.getY(), site.player.getZ(), 0.0F, -90.0F);
            line.refuses("item.mathmod.programmed_talisman.execute_miss", "the sky is no place");
            line.look(line.center.offset(0, -1, 1));
            line.refuses(SEAL + "refused_on_chalk", "a block would rub the line out");
            line.look(goal.below());
            site.put(goal.above(), Blocks.STONE.defaultBlockState());
            line.refuses(SEAL + "refused_no_room", "one place is taken, so none goes");
            site.put(goal.above(), Blocks.AIR.defaultBlockState());
            Pig pig = EntityType.PIG.create(site.level);
            pig.moveTo(Vec3.atBottomCenterOf(goal.offset(0, 0, 2)));
            site.level.addFreshEntity(pig);
            line.refuses(SEAL + "refused_no_room", "nobody is walled in");
            pig.discard();
            helper.assertTrue(shards.getItem().getCount() == price && pearl.getItem().getCount() == 1, "no refusal spends anything");

            // As with a mouse: the cross is on the Anchor, and the look goes on behind it.
            site.player.moveTo(line.center.getX() - 1.7D, line.center.getY(), line.center.getZ() + 2.7D);
            line.look(goal.below());
            helper.assertTrue(site.player.pick(5.0D, 1.0F, false) instanceof BlockHitResult hit && hit.getBlockPos().equals(line.center), "the cross must be on the Anchor");
            Vec3 before = site.player.position();
            ProgramExecutionResult result = line.anchor.execute(site.level, site.player);
            helper.assertTrue(result.success() && result.messageKey().equals(CIRCLE + "carried_amethyst") && !shards.isAlive() && !pearl.isAlive(), "exactly its price: " + result);
            helper.assertTrue(site.player.position().equals(before), "who sends them stays");
            line.holds(List.of(goal, goal.above(), goal.offset(0, 0, 2)));
            line.refuses(CIRCLE + "no_sealed", "nothing is left to take");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void whatIsForbiddenPutsSealedBlocksBack(GameTestHelper helper) {
        try (Line line = new Line(helper)) {
            Site site = line.site;
            BlockPos goal = line.center.offset(3, 0, -3);
            ItemEntity shards = line.drop(Items.AMETHYST_SHARD, 64);
            ItemEntity pearl = line.drop(Items.ENDER_PEARL, 1);
            line.look(goal.below());
            Consumer<BlockEvent.BreakEvent> noBreaking = event -> event.setCanceled(event.getPos().equals(line.sealed.get(2)));
            Consumer<BlockEvent.EntityPlaceEvent> noPlacing = event -> event.setCanceled(event.getPos().equals(goal.offset(0, 0, 2)));
            NeoForge.EVENT_BUS.addListener(BlockEvent.BreakEvent.class, noBreaking);
            try {
                line.refuses("item.mathmod.programmed_talisman.execute_terrain_protected", "somebody else's block stays, and so do the others");
            } finally {
                NeoForge.EVENT_BUS.unregister(noBreaking);
            }
            NeoForge.EVENT_BUS.addListener(BlockEvent.EntityPlaceEvent.class, noPlacing);
            try {
                line.refuses("item.mathmod.programmed_talisman.execute_terrain_protected", "the last one may not stand there, so the first two come back");
            } finally {
                NeoForge.EVENT_BUS.unregister(noPlacing);
            }
            helper.assertTrue(site.level.isEmptyBlock(goal) && site.level.isEmptyBlock(goal.above()), "and nothing is left over there");
            helper.assertTrue(shards.getItem().getCount() == 64 && pearl.getItem().getCount() == 1, "for nothing");
            line.holds(line.sealed);
        }
        helper.succeed();
    }

    /** One takes the place of another one, one goes under water, and a copy goes nowhere. */
    @GameTest(template = "empty")
    public static void sealedBlocksMayFollowEachOther(GameTestHelper helper) {
        try (Line line = new Line(helper)) {
            Site site = line.site;
            BlockPos first = line.sealed.getFirst();
            site.put(first.above(2), Blocks.WATER.defaultBlockState());
            helper.assertTrue(SealHaul.carry(site.level, site.player, SealHaul.across(line.sealed, first, first.above())).isEmpty(), "each one goes up by one");
            helper.assertTrue(site.level.isEmptyBlock(first) && site.level.getBlockState(first.above(2)).getValue(BlockStateProperties.WATERLOGGED), "the water stays around it");
            helper.assertTrue(SealHaul.carry(site.level, site.player, SealHaul.across(line.sealed.stream().map(BlockPos::above).toList(), first, first.below())).isEmpty(), "and down again");
            helper.assertTrue(site.level.getFluidState(first.above(2)).is(Fluids.WATER) && site.level.getFluidState(first.above()).isEmpty(), "without the water");
            site.put(first.above(2), Blocks.AIR.defaultBlockState());

            BlockPos copy = line.center.offset(-2, 0, 0);
            site.put(copy, ModBlocks.SEALED_BLOCK.get().defaultBlockState());
            site.level.getBlockEntity(copy).loadWithComponents(site.data(first), site.level.registryAccess());
            line.drop(Items.AMETHYST_SHARD, 64);
            line.drop(Items.ENDER_PEARL, 1);
            line.look(line.center.offset(3, -1, -3));
            line.refuses(SEAL + "refused_empty", "a copy keeps nothing");
            site.level.removeBlockEntity(copy);
            site.put(copy, Blocks.AIR.defaultBlockState());

            BalanceGameTests.with("'chalk':{}", "'blocks':{'sealed_carried_at_once':2}", () -> helper.assertTrue(SealHaul.around(site.level, line.center, line.anchor.circle()).equals(line.sealed.subList(0, 2)), "the nearest first, as many as the server says"));
            site.player.setGameMode(GameType.ADVENTURE);
            line.refuses("item.mathmod.programmed_talisman.execute_terrain_protected", "who may not build may not do this");
            site.player.setGameMode(GameType.SURVIVAL);
            line.holds(line.sealed);
        }
        helper.succeed();
    }

    /** An Anchor with the line, and three sealed blocks beside it, two of them one on the other. */
    private static final class Line implements AutoCloseable {
        private final Site site;
        private final BlockPos center;
        private final RuneAnchorBlockEntity anchor;
        /** The nearest first. */
        private final List<BlockPos> sealed;
        private final List<Block> blocks = List.of(Blocks.CHEST, Blocks.BARREL, Blocks.SHULKER_BOX);
        private final List<List<ItemStack>> kept;

        private Line(GameTestHelper helper) {
            site = new Site(helper);
            center = site.middle;
            BlockPos.betweenClosed(center.offset(-4, -1, -4), center.offset(4, -1, 4)).forEach(pos -> site.put(pos, Blocks.STONE_BRICKS.defaultBlockState()));
            site.put(center, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            anchor = (RuneAnchorBlockEntity) site.level.getBlockEntity(center);
            Spot north = new Spot(0.0D, -2.0D);
            Spot south = new Spot(0.0D, 2.0D);
            anchor.setDrawing(ChalkDrawing.EMPTY.line(north, south, false).drawing()
                    .mark(new Mark(north, Sign.SEALED, 0)).drawing().mark(new Mark(south, Sign.GAZE, 4)).drawing());
            sealed = List.of(center.offset(2, 0, 0), center.offset(2, 1, 0), center.offset(2, 0, 2));
            for (int i = 0; i < sealed.size(); i++) {
                site.put(sealed.get(i), blocks.get(i).defaultBlockState());
                site.fill(sealed.get(i), 27 * i);
            }
            kept = sealed.stream().map(site::all).toList();
            for (BlockPos pos : sealed) {
                helper.assertTrue(SealWork.seal(site.level, site.player, pos).content() != null, "it can be sealed: " + pos);
            }
            site.player.moveTo(center.getX() - 1.5D, center.getY(), center.getZ() - 2.5D);
        }

        private void look(BlockPos floor) {
            site.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(floor).add(0.0D, 0.5D, 0.0D));
        }

        private ItemEntity drop(Item item, int count) {
            ItemEntity entity = new ItemEntity(site.level, center.getX() + 0.5D, center.getY() + 1.0D, center.getZ() + 0.5D, new ItemStack(item, count), 0.0D, 0.0D, 0.0D);
            entity.setNeverPickUp();
            site.level.addFreshEntity(entity);
            return entity;
        }

        private void refuses(String key, String why) {
            refuses(site.player, key, why);
        }

        private void refuses(ServerPlayer toucher, String key, String why) {
            ProgramExecutionResult result = anchor.execute(site.level, toucher);
            site.helper.assertTrue(!result.success() && result.messageKey().equals(key), why + ": " + result);
        }

        /** Opens the three at these places, and looks into them. */
        private void holds(List<BlockPos> places) {
            for (int i = 0; i < places.size(); i++) {
                BlockPos pos = places.get(i);
                site.helper.assertTrue(pos.equals(sealed.get(i)) || site.level.isEmptyBlock(sealed.get(i)), "it is not in two places: " + sealed.get(i));
                site.seal(pos);
                site.use(pos);
                site.helper.assertTrue(site.level.getBlockState(pos).is(blocks.get(i)) && ItemStack.listMatches(kept.get(i), site.all(pos)), "with all that was in it: " + site.level.getBlockState(pos));
            }
        }

        @Override
        public void close() {
            site.close();
        }
    }
}
