package com.mathmod.seal;

import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.drawing.ChalkFunction;
import com.mathmod.drawing.Phrase;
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** The square that seals the blocks of one kind: all of them close with all that is in them, or none does and nothing is spent. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SealSquareGameTests {
    private static final String CIRCLE = "block.mathmod.rune_anchor.circle.";
    private static final String SEAL = "block.mathmod.sealed_block.";
    private static final String PROTECTED = "item.mathmod.programmed_talisman.execute_terrain_protected";

    private SealSquareGameTests() {
    }

    /** What the proposal asks of this part. */
    @GameTest(template = "empty")
    public static void sealEightBarrelsWithOneTouch(GameTestHelper helper) {
        try (Square square = new Square(helper, "minecraft:barrel")) {
            Site site = square.site;
            List<BlockPos> barrels = square.barrels();
            List<List<ItemStack>> kept = barrels.stream().map(site::all).toList();
            // One above is farther than the others, one is out of the circle, and one is something else.
            BlockPos ninth = square.center.offset(3, 2, -3);
            BlockPos away = square.center.offset(5, 0, -4);
            BlockPos chest = square.center.offset(3, 0, 0);
            site.put(ninth, Blocks.BARREL.defaultBlockState());
            site.put(away, Blocks.BARREL.defaultBlockState());
            site.put(chest, Blocks.CHEST.defaultBlockState());

            int each = Prices.SEAL_SPACE.count() + Prices.SEAL_STABILITY.count();
            helper.assertTrue(square.anchor.price(site.level).points() == 8 * each, "each block has its price: " + square.anchor.price(site.level));
            Effect seen = RitualEffects.of(site.player, square.anchor);
            helper.assertTrue(seen.act() == Effect.Act.SEAL && seen.note().isEmpty() && List.copyOf(seen.sites().stream().map(Effect.Site::pos).sorted().toList()).equals(barrels.stream().sorted().toList()), "the screen shows which: " + seen);

            square.refuses(null, CIRCLE + "seals_in_person", "redstone answers for nothing");
            square.refuses(CIRCLE + "missing_payment", "nobody paid");
            int price = CirclePayment.amethyst(square.anchor.price(site.level));
            ItemEntity shards = square.drop(Items.AMETHYST_SHARD, price - 1);
            square.refuses(CIRCLE + "missing_payment", "one shard is missing");
            helper.assertTrue(shards.getItem().getCount() == price - 1 && barrels.stream().allMatch(pos -> site.level.getBlockState(pos).is(Blocks.BARREL)), "and nothing happened");
            shards.getItem().grow(1);

            ProgramExecutionResult result = square.anchor.execute(site.level, site.player);
            helper.assertTrue(result.success() && result.messageKey().equals(CIRCLE + "sealed_amethyst") && !shards.isAlive(), "exactly its price: " + result);
            helper.assertTrue(Stream.of(ninth, away).allMatch(pos -> site.level.getBlockState(pos).is(Blocks.BARREL)) && site.level.getBlockState(chest).is(Blocks.CHEST), "no other one");
            helper.assertTrue(site.items().isEmpty(), "nothing fell out: " + site.items());
            helper.assertTrue(barrels.stream().map(pos -> site.seal(pos).content().number()).distinct().count() == 8, "each has its own number");
            for (int i = 0; i < 8; i++) {
                site.use(barrels.get(i));
                helper.assertTrue(site.level.getBlockState(barrels.get(i)).is(Blocks.BARREL) && ItemStack.listMatches(kept.get(i), site.all(barrels.get(i))), "with all that was in it: " + barrels.get(i));
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sealAllOfThemOrNone(GameTestHelper helper) {
        try (Square square = new Square(helper, "minecraft:barrel")) {
            Site site = square.site;
            ItemEntity shards = square.drop(Items.AMETHYST_SHARD, 64);
            square.refuses(CIRCLE + "nothing_to_seal", "there is none");
            List<BlockPos> barrels = square.barrels();
            List<List<ItemStack>> kept = barrels.stream().map(site::all).toList();
            BlockPos last = SealCircle.around(site.level, square.center, square.anchor.circle()).getLast();

            CompoundTag open = site.data(last);
            CompoundTag locked = open.copy();
            locked.putString("Lock", "key");
            site.level.getBlockEntity(last).loadWithComponents(locked, site.level.registryAccess());
            square.refuses(SEAL + "refused_locked", "one of them is locked");
            Effect seen = RitualEffects.of(site.player, square.anchor);
            helper.assertTrue(seen.note().isPresent(), "the screen says why too: " + seen);
            site.level.removeBlockEntity(last);
            site.put(last, Blocks.AIR.defaultBlockState());
            site.put(last, Blocks.BARREL.defaultBlockState());
            site.level.getBlockEntity(last).loadWithComponents(open, site.level.registryAccess());

            Consumer<BlockEvent.BreakEvent> noBreaking = event -> event.setCanceled(event.getPos().equals(last));
            Consumer<BlockEvent.EntityPlaceEvent> noPlacing = event -> event.setCanceled(event.getPos().equals(last));
            NeoForge.EVENT_BUS.addListener(BlockEvent.BreakEvent.class, noBreaking);
            try {
                square.refuses(PROTECTED, "one of them is somebody else's");
            } finally {
                NeoForge.EVENT_BUS.unregister(noBreaking);
            }
            NeoForge.EVENT_BUS.addListener(BlockEvent.EntityPlaceEvent.class, noPlacing);
            try {
                square.refuses(PROTECTED, "the last one may not change, so the first seven open again");
            } finally {
                NeoForge.EVENT_BUS.unregister(noPlacing);
            }
            site.player.setGameMode(GameType.ADVENTURE);
            square.refuses(PROTECTED, "who may not build may not do this");
            site.player.setGameMode(GameType.SURVIVAL);
            helper.assertTrue(shards.getItem().getCount() == 64 && site.items().size() == 1, "no refusal spends or drops anything: " + site.items());
            for (int i = 0; i < 8; i++) {
                BlockPos pos = barrels.get(i);
                helper.assertTrue(site.level.getBlockState(pos).is(Blocks.BARREL) && ItemStack.listMatches(kept.get(i), site.all(pos)), "as it was: " + pos);
            }

            BalanceGameTests.with("'chalk':{}", "'blocks':{'sealed_at_once':2}", () -> {
                helper.assertTrue(SealCircle.around(site.level, square.center, square.anchor.circle()).size() == 2, "as many as the server says");
                helper.assertTrue(square.anchor.execute(site.level, site.player).success(), "two of them");
            });
            helper.assertTrue(barrels.stream().filter(pos -> site.level.getBlockState(pos).is(ModBlocks.SEALED_BLOCK.get())).count() == 2, "and only two");
        }
        helper.succeed();
    }

    /** The two halves close at once, and neither takes what is in the other. */
    @GameTest(template = "empty")
    public static void sealBothHalvesOfAChest(GameTestHelper helper) {
        try (Square square = new Square(helper, "minecraft:chest")) {
            Site site = square.site;
            BlockPos left = square.center.offset(0, 0, 4);
            BlockPos right = left.west();
            BlockState chest = Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
            site.put(left, chest.setValue(BlockStateProperties.CHEST_TYPE, ChestType.RIGHT));
            site.put(right, chest.setValue(BlockStateProperties.CHEST_TYPE, ChestType.LEFT));
            site.fill(left, 0);
            site.fill(right, 100);
            List<List<ItemStack>> kept = Stream.of(left, right).map(site::all).toList();
            square.drop(Items.AMETHYST_SHARD, 64);
            helper.assertTrue(square.anchor.execute(site.level, site.player).success(), "both close");
            helper.assertTrue(site.seal(left).content().items() == 27 * 5 && site.seal(right).content().items() == 27 * 5, "each with its own half");
            site.use(right);
            site.use(left);
            helper.assertTrue(ItemStack.listMatches(kept.getFirst(), site.all(left)) && ItemStack.listMatches(kept.getLast(), site.all(right)), "and all of it is there");
            helper.assertTrue(site.items().size() == 1, "nothing fell but what was left of the payment: " + site.items());
        }
        helper.succeed();
    }

    /** An Anchor with the square, inside of a circle of five blocks. */
    private static final class Square implements AutoCloseable {
        private final Site site;
        private final BlockPos center;
        private final RuneAnchorBlockEntity anchor;

        private Square(GameTestHelper helper, String block) {
            site = new Site(helper);
            center = site.middle.offset(0, 0, 1);
            BlockPos.betweenClosed(center.offset(-5, -1, -4), center.offset(5, -1, 5)).forEach(pos -> site.put(pos, Blocks.STONE_BRICKS.defaultBlockState()));
            site.put(center, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            anchor = (RuneAnchorBlockEntity) site.level.getBlockEntity(center);
            Phrase seals = new Phrase(Phrase.Kind.KEEP, Spot.CENTER, List.of(new Phrase.Answer.Symbol(Sign.BLOCK, 0, block), new Phrase.Answer.Symbol(Sign.SEALED, 0),
                    new Phrase.Answer.Usual(), new Phrase.Answer.Usual()), null);
            anchor.setDrawing(new ChalkFunction(List.of(seals), List.of(), 5.0D, 0.0D, Optional.empty()).drawing());
            site.player.moveTo(center.getX() - 1.5D, center.getY(), center.getZ() - 1.5D);
        }

        /** Two in each corner, one on the other, with something else in each. */
        private List<BlockPos> barrels() {
            List<BlockPos> barrels = IntStream.range(0, 8).mapToObj(i -> center.offset(i % 2 == 0 ? 3 : -3, i / 4, i % 4 < 2 ? 3 : -3)).toList();
            for (int i = 0; i < 8; i++) {
                site.put(barrels.get(i), Blocks.BARREL.defaultBlockState());
                site.fill(barrels.get(i), 27 * i);
            }
            return barrels;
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

        @Override
        public void close() {
            site.close();
        }
    }
}
