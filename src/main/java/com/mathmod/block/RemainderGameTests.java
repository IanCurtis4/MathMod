package com.mathmod.block;

import com.mathmod.MathMod;
import com.mathmod.program.AnchorProgramPreset;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramExecutor;
import com.mathmod.program.ProgramPresets;
import com.mathmod.program.ProgramStorage;
import com.mathmod.registry.ModAttachments;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** Server proof of the Remainder loop: Gnomon, Cistern and Anchor. World time is simulated. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RemainderGameTests {
    private static final int HOUR = 72_000;

    private RemainderGameTests() {
    }

    @GameTest(template = "empty")
    public static void remainderIsMadeStoredAndSpentByTheAnchor(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = base(helper, 260);
        try {
            GnomonBlockEntity gnomon = gnomon(level, base);
            RemainderCisternBlockEntity cistern = cistern(level, base.east(3));
            run(level, List.of(gnomon), HOUR, 20);
            int made = cistern.amount();
            double expected = RemainderSettings.current().unitsPerHour(gnomon.lastStrength());
            helper.assertTrue(made >= (int) expected - 1 && made <= Math.ceil(expected),
                    "one hour must make " + expected + ", made " + made);
            helper.assertTrue(cistern.getBlockState().getValue(RemainderCisternBlock.FILL) == 1, "the sides must show it");

            RuneAnchorBlockEntity anchor = anchor(level, base.above(2));
            cistern.take(cistern.amount());
            helper.assertTrue(anchor.execute(level).messageKey().endsWith("missing_sacrifice"), "empty means no payment");
            cistern.add(3);
            helper.assertFalse(anchor.execute(level).success(), "3 is less than the price");
            helper.assertTrue(cistern.amount() == 3, "a refused proof must not take part of the price");
            cistern.add(3);
            ProgramExecutionResult paid = anchor.execute(level);
            helper.assertTrue(paid.success() && paid.messageKey().endsWith("executed_remainder"), "got " + paid.messageKey());
            helper.assertTrue(cistern.amount() == 2, "one amethyst is worth 4 Remainder");

            cistern.add(4);
            Vec3 above = Vec3.atCenterOf(anchor.getBlockPos().above());
            ItemEntity amethyst = new ItemEntity(level, above.x, above.y, above.z, new ItemStack(Items.AMETHYST_SHARD));
            level.addFreshEntity(amethyst);
            helper.assertTrue(anchor.execute(level).success() && !amethyst.isAlive() && cistern.amount() == 6,
                    "an offering on the ground is used first");
        } finally {
            clear(level, base);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void placedGnomonWorksByItself(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, ModBlocks.GNOMON.get());
        helper.succeedWhen(() -> helper.assertTrue(clock(helper.getLevel(), helper.absolutePos(pos)).progress() > 0,
                "the server must tick a placed Gnomon"));
    }

    @GameTest(template = "empty")
    public static void rateCannotBeForced(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = base(helper, 275);
        try {
            RemainderCisternBlockEntity cistern = cistern(level, base.east(3));
            GnomonBlockEntity first = gnomon(level, base);
            GnomonBlockEntity second = gnomon(level, base.above());
            GnomonBlockEntity third = gnomon(level, base.south());
            // Three Gnomons, each ticked 5 times as often as the world, for one hour.
            run(level, List.of(first, second, third, first, second, third), HOUR, 4);
            helper.assertTrue(cistern.amount() <= 10, "a chunk makes at most 10 an hour, made " + cistern.amount());

            GnomonClock before = clock(level, base);
            long now = before.lastTick();
            for (int i = 0; i < 1_000; i++) {
                first.work(level, now);
            }
            helper.assertTrue(clock(level, base).equals(before), "extra ticks in the same instant must do nothing");
            level.removeBlock(base, false);
            GnomonBlockEntity replaced = gnomon(level, base);
            replaced.work(level, now);
            helper.assertTrue(clock(level, base).progress() == before.progress(), "replacing must neither add nor reset");
            replaced.work(level, now + HOUR);
            helper.assertTrue(clock(level, base).progress() - before.progress() <= 20 * RemainderSettings.current().pointsPerTick(15),
                    "time without ticks, as in an unloaded chunk, must not count");
        } finally {
            clear(level, base);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void gnomonWithoutRoomBanksOneUnitAndIgnoresOtherChunks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = base(helper, 290);
        BlockPos edge = new BlockPos((base.getX() | 15), base.getY(), base.getZ());
        BlockPos acrossTheBorder = edge.east();
        try {
            GnomonBlockEntity gnomon = gnomon(level, edge);
            RemainderCisternBlockEntity other = cistern(level, acrossTheBorder);
            run(level, List.of(gnomon), 2 * HOUR, 20);
            helper.assertTrue(other.amount() == 0, "a Cistern of another chunk must not be filled");
            helper.assertTrue(clock(level, edge).percent() == 100, "one finished unit waits");
            RemainderCisternBlockEntity own = cistern(level, edge.west());
            run(level, List.of(gnomon), 200, 20);
            helper.assertTrue(own.amount() == 1, "only one unit may have been banked, got " + own.amount());
            own.add(1_000);
            helper.assertTrue(own.amount() == RemainderSettings.current().cisternCapacity() && own.signal() == 15, "capacity is fixed");
        } finally {
            level.removeBlock(acrossTheBorder, false);
            level.removeBlock(edge, false);
            level.removeBlock(edge.west(), false);
            clear(level, base);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void datapackNumbersRuleTheLoop(GameTestHelper helper) {
        var resources = helper.getLevel().getServer().getResourceManager();
        Resource shipped = resources.getResource(RemainderSettingsReloadListener.FILE).orElseThrow();
        helper.assertTrue(RemainderSettingsReloadListener.read(shipped).equals(Optional.of(RemainderSettings.current())),
                "the server must publish what the datapacks define");
        helper.assertTrue(RemainderSettings.current().equals(RemainderSettings.DEFAULT), "the shipped file holds the defaults");
        helper.assertTrue(RemainderSettingsReloadListener.read(new Resource(shipped.source(),
                        () -> new ByteArrayInputStream("{\"schema_version\":1,".getBytes(StandardCharsets.UTF_8)))).isEmpty(),
                "a broken file must be refused");

        ServerLevel level = helper.getLevel();
        BlockPos base = base(helper, 245);
        try {
            GnomonBlockEntity gnomon = gnomon(level, base);
            RemainderCisternBlockEntity cistern = cistern(level, base.east(3));
            RuneAnchorBlockEntity anchor = anchor(level, base.above(2));
            cistern.add(30);
            RemainderSettings.publish(new RemainderSettings(60.0D, 60.0D, 20, 7, 512, 25.0D, 1_728, 8, 50.0D));
            helper.assertTrue(cistern.amount() == 30 && cistern.room() == 0 && cistern.signal() == 15,
                    "a smaller capacity must close the Cistern without taking what it holds");
            var saved = cistern.saveWithoutMetadata(level.registryAccess());
            cistern.loadWithComponents(saved, level.registryAccess());
            helper.assertTrue(cistern.amount() == 30, "nor may a reload take it");
            helper.assertTrue(anchor.execute(level).success() && cistern.amount() == 23, "the Anchor must take the new price");
            cistern.take(23);
            run(level, List.of(gnomon), HOUR / 6, 20);
            helper.assertTrue(cistern.amount() >= 9 && cistern.amount() <= 10,
                    "ten minutes at 60 an hour must make 10, made " + cistern.amount());
        } finally {
            RemainderSettings.publish(RemainderSettings.DEFAULT);
            clear(level, base);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cisternSavesItsContentAndHoppersCannotTakeIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = base(helper, 300);
        try {
            RemainderCisternBlockEntity cistern = cistern(level, base);
            cistern.add(20);
            var saved = cistern.saveWithoutMetadata(level.registryAccess());
            RemainderCisternBlockEntity copy = new RemainderCisternBlockEntity(base, cistern.getBlockState());
            copy.loadWithComponents(saved, level.registryAccess());
            helper.assertTrue(copy.amount() == 20, "the content must survive a reload");
            saved.putInt("remainder_version", 2);
            saved.putString("future", "kept");
            copy.loadWithComponents(saved, level.registryAccess());
            helper.assertTrue(copy.room() == 0 && copy.saveWithoutMetadata(level.registryAccess()).equals(saved),
                    "data of a newer version must be kept untouched");
            for (Direction side : Direction.values()) {
                helper.assertTrue(level.getCapability(Capabilities.ItemHandler.BLOCK, base, side) == null,
                        "Remainder is not an item");
            }
        } finally {
            clear(level, base);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void castLeftoverGoesToTheNearestCisternWithRoom(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = base(helper, 310);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.getAbilities().instabuild = false;
        ItemStack dash = new ItemStack(ModItems.PROGRAMMED_TALISMAN.get());
        ProgramStorage.saveValidated(dash, ProgramPresets.dash());
        try {
            helper.assertTrue(castDash(helper, player, dash, base).remainderStored() == 0, "without a Cistern it is lost");
            RemainderCisternBlockEntity near = cistern(level, base.east());
            RemainderCisternBlockEntity far = cistern(level, base.east(3));
            near.add(RemainderSettings.current().cisternCapacity());
            helper.assertTrue(castDash(helper, player, dash, base).remainderStored() == 1 && far.amount() == 1,
                    "a full Cistern must be passed over");
            near.take(1);
            helper.assertTrue(RemainderCisternBlockEntity.store(level, base, 3) == 1 && far.amount() == 1,
                    "one Cistern takes what fits, and the rest is lost");

            near.take(10);
            player.getInventory().clearContent();
            player.setPos(Vec3.atBottomCenterOf(base));
            helper.assertFalse(ProgramExecutor.execute(dash, player).success(), "a cast without items must fail");
            player.getAbilities().instabuild = true;
            helper.assertTrue(ProgramExecutor.execute(dash, player).remainderStored() == 0, "creative spends nothing");
            helper.assertTrue(near.amount() == RemainderSettings.current().cisternCapacity() - 10 && far.amount() == 1,
                    "neither may fill a Cistern");
        } finally {
            clear(level, base);
        }
        helper.succeed();
    }

    private static ProgramExecutionResult castDash(GameTestHelper helper, ServerPlayer player, ItemStack dash, BlockPos from) {
        player.setPos(Vec3.atBottomCenterOf(from));
        player.getInventory().clearContent();
        player.getInventory().items.set(0, new ItemStack(Items.AMETHYST_SHARD));
        ProgramExecutionResult result = ProgramExecutor.execute(dash, player);
        helper.assertTrue(result.success() && player.getInventory().countItem(Items.AMETHYST_SHARD) == 0, "got " + result.messageKey());
        return result;
    }

    @GameTest(template = "empty")
    public static void bothBlocksAreCraftableUnlockedAndReturnedWhenBroken(GameTestHelper helper) {
        Item chalk = ModItems.CHALK.get();
        ItemStack gnomon = craft(helper, Items.AIR, Items.CLOCK, Items.AIR,
                Items.AMETHYST_SHARD, chalk, Items.AMETHYST_SHARD,
                Items.COBBLED_DEEPSLATE, Items.COBBLED_DEEPSLATE, Items.COBBLED_DEEPSLATE);
        ItemStack cistern = craft(helper, Items.COPPER_INGOT, Items.GLASS, Items.COPPER_INGOT,
                Items.GLASS, chalk, Items.GLASS,
                Items.COBBLED_DEEPSLATE, Items.COBBLED_DEEPSLATE, Items.COBBLED_DEEPSLATE);
        helper.assertTrue(gnomon.is(ModItems.GNOMON.get()) && cistern.is(ModItems.REMAINDER_CISTERN.get()), "both must be craftable");
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.setGameMode(GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        player.moveTo(pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D);
        for (Block block : List.of(ModBlocks.GNOMON.get(), ModBlocks.REMAINDER_CISTERN.get())) {
            String id = block == ModBlocks.GNOMON.get() ? "gnomon" : "remainder_cistern";
            ResourceLocation recipe = ResourceLocation.fromNamespaceAndPath(MathMod.MOD_ID, id);
            var advancement = helper.getLevel().getServer().getAdvancements().get(recipe.withPrefix("recipes/misc/"));
            helper.assertTrue(advancement != null && advancement.value().rewards().recipes().contains(recipe),
                    id + " must unlock its recipe");
            helper.getLevel().setBlockAndUpdate(pos, block.defaultBlockState());
            helper.assertTrue(player.gameMode.destroyBlock(pos), "a survival player must break " + id);
            List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1.0D));
            helper.assertTrue(drops.size() == 1 && ItemStack.matches(drops.getFirst().getItem(), new ItemStack(block)),
                    id + " must come back once and clean");
            drops.forEach(ItemEntity::discard);
        }
        helper.succeed();
    }

    /** A spot well inside its chunk and high above the other tests. */
    private static BlockPos base(GameTestHelper helper, int y) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos base = new BlockPos((origin.getX() & ~15) + 6, y, (origin.getZ() & ~15) + 6);
        helper.getLevel().getChunkAt(base).setData(ModAttachments.GNOMON_CLOCK, GnomonClock.empty());
        return base;
    }

    private static void run(ServerLevel level, List<GnomonBlockEntity> gnomons, int ticks, int step) {
        long start = Math.max(level.getGameTime(), clock(level, gnomons.getFirst().getBlockPos()).lastTick());
        for (long now = start; now <= start + ticks; now += step) {
            for (GnomonBlockEntity gnomon : gnomons) {
                gnomon.work(level, now);
            }
        }
    }

    private static GnomonClock clock(ServerLevel level, BlockPos pos) {
        return level.getChunkAt(pos).getData(ModAttachments.GNOMON_CLOCK);
    }

    private static GnomonBlockEntity gnomon(ServerLevel level, BlockPos pos) {
        level.setBlock(pos, ModBlocks.GNOMON.get().defaultBlockState(), 2);
        return (GnomonBlockEntity) level.getBlockEntity(pos);
    }

    private static RemainderCisternBlockEntity cistern(ServerLevel level, BlockPos pos) {
        level.setBlock(pos, ModBlocks.REMAINDER_CISTERN.get().defaultBlockState(), 2);
        return (RemainderCisternBlockEntity) level.getBlockEntity(pos);
    }

    private static RuneAnchorBlockEntity anchor(ServerLevel level, BlockPos pos) {
        level.setBlock(pos, ModBlocks.RUNE_ANCHOR.get().defaultBlockState(), 2);
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(pos);
        anchor.setProgram(AnchorProgramPreset.SACRIFICE_PULSE);
        return anchor;
    }

    private static void clear(ServerLevel level, BlockPos base) {
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-1, 0, -1), base.offset(4, 3, 4))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        }
        level.getChunkAt(base).setData(ModAttachments.GNOMON_CLOCK, GnomonClock.empty());
    }

    private static ItemStack craft(GameTestHelper helper, Item... grid) {
        CraftingInput input = CraftingInput.of(3, 3, Arrays.stream(grid).map(ItemStack::new).toList());
        var matches = helper.getLevel().getRecipeManager().getRecipesFor(RecipeType.CRAFTING, input, helper.getLevel());
        helper.assertTrue(matches.size() == 1, "exactly one recipe must match, found " + matches);
        return matches.getFirst().value().assemble(input, helper.getLevel().registryAccess());
    }
}
