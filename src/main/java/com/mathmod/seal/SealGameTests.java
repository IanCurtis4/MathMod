package com.mathmod.seal;

import com.mathmod.MathMod;
import com.mathmod.item.ProgrammedTalismanItem;
import com.mathmod.program.ProgramCostLine;
import com.mathmod.program.ProgramCosts;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramPresets;
import com.mathmod.program.ProgramResources;
import com.mathmod.program.ProgramStorage;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.runes.ProgramGraph;
import com.mathmod.scene.Effect;
import com.mathmod.scene.SpellEffects;
import com.mathmod.terrain.TerrainRefusal.Why;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.IntStream;

/** The Seal in a real server world: nothing is lost, nothing is there twice, and what it refuses stays as it was. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SealGameTests {
    private static final String COOKED = "CookTime";
    private static final int HEIGHT = 220;
    /** For the one that takes long: other tests are at the first height at the same time. */
    private static final int ABOVE = 312;

    private SealGameTests() {
    }

    /** What the proposal asks of the first part. */
    @GameTest(template = "empty", timeoutTicks = 500)
    public static void sealTakesAFurnaceInTheMiddleOfItsWork(GameTestHelper helper) {
        Site site = new Site(helper, ABOVE);
        BlockPos first = site.middle.offset(0, 0, 2);
        BlockPos second = site.middle.offset(4, 0, 0);
        site.put(first, Blocks.FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        site.container(first).setItem(0, new ItemStack(Items.RAW_IRON, 3));
        site.container(first).setItem(1, new ItemStack(Items.COAL, 2));
        int[] cooked = new int[1];
        helper.startSequence().thenExecuteAfter(120, () -> {
            cooked[0] = site.data(first).getInt(COOKED);
            helper.assertTrue(cooked[0] > 60 && cooked[0] < 200, "it works on the first one: " + cooked[0]);
            ItemStack talisman = site.funded(ProgramPresets.seal());
            Effect seen = SpellEffects.of(site.player, ProgramPresets.seal());
            helper.assertTrue(seen.act() == Effect.Act.SEAL && seen.note().isEmpty() && seen.sites().equals(List.of(new Effect.Site(first, false))), "the desk shows which: " + seen);
            cooked[0] = site.data(first).getInt(COOKED);
            List<ItemStack> before = site.inventory();
            ProgramExecutionResult result = ProgrammedTalismanItem.cast(talisman, site.player);
            helper.assertTrue(result.success() && result.messageKey().equals(ProgramExecutionResult.SEALED), "it is sealed: " + result);
            helper.assertFalse(ItemStack.listMatches(before, site.inventory()), "the price was paid");
            SealedContent content = site.seal(first).content();
            helper.assertTrue(content.state().is(Blocks.FURNACE) && content.items() == 4, "it tells what it is: " + content);
            helper.assertTrue(site.items().isEmpty(), "nothing fell out: " + site.items());
        }).thenExecuteAfter(40, () -> {
            site.player.getInventory().clearContent();
            site.player.gameMode.destroyBlock(first);
            List<ItemEntity> fallen = site.items();
            helper.assertTrue(site.level.isEmptyBlock(first) && fallen.size() == 1 && fallen.getFirst().getItem().is(ModItems.SEALED_BLOCK.get()), "one item: " + fallen);
            ItemStack sealed = fallen.getFirst().getItem().copy();
            fallen.getFirst().discard();
            site.player.setYRot(90.0F);
            helper.assertTrue(site.place(sealed, second).consumesAction() && sealed.isEmpty(), "it stands again");
            helper.assertTrue(site.seal(second).content().state().getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.EAST, "with its front to who put it there");
            site.player.setYRot(180.0F);
            site.use(second);
            BlockState opened = site.level.getBlockState(second);
            helper.assertTrue(opened.is(Blocks.FURNACE) && opened.getValue(BlockStateProperties.LIT) && opened.getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.SOUTH, "it is a furnace that burns: " + opened);
            helper.assertTrue(site.data(second).getInt(COOKED) == cooked[0], "at " + cooked[0] + ", not at " + site.data(second).getInt(COOKED));
            helper.assertTrue(site.items().isEmpty(), "and nothing is there twice: " + site.items());
        }).thenExecuteAfter(200 - 60 + 5, () -> {
            helper.assertTrue(site.container(second).getItem(2).is(Items.IRON_INGOT), "it goes on where it stopped: " + site.data(second));
            site.close();
        }).thenSucceed();
    }

    @GameTest(template = "empty")
    public static void sealKeepsAFullChestAndLeavesTheOtherHalf(GameTestHelper helper) {
        try (Site site = new Site(helper)) {
            BlockPos left = site.middle.offset(0, 0, 2);
            BlockPos right = left.west();
            BlockState chest = Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
            site.put(left, chest.setValue(BlockStateProperties.CHEST_TYPE, ChestType.RIGHT));
            site.put(right, chest.setValue(BlockStateProperties.CHEST_TYPE, ChestType.LEFT));
            site.fill(left, 0);
            site.fill(right, 100);
            List<ItemStack> kept = site.all(left);
            List<ItemStack> other = site.all(right);
            site.player.openMenu((MenuProvider) site.level.getBlockEntity(left));
            helper.assertTrue(site.player.containerMenu != site.player.inventoryMenu, "somebody has it open");

            SealWork.Result result = SealWork.seal(site.level, site.player, left);
            helper.assertTrue(result.refusal().isEmpty() && result.content().items() == 27 * 5, "only its own half: " + result);
            helper.assertTrue(site.player.containerMenu == site.player.inventoryMenu, "the window is closed");
            helper.assertTrue(site.items().isEmpty(), "nothing fell out: " + site.items());
            helper.assertTrue(site.level.getBlockState(right).getValue(BlockStateProperties.CHEST_TYPE) == ChestType.SINGLE
                    && ItemStack.listMatches(other, site.all(right)), "the other half is a chest with its own things");
            helper.assertTrue(site.level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, left, null) == null, "no hopper gets in");

            ItemStack sealed = site.take(left);
            helper.assertTrue(!sealed.getItem().canFitInsideContainerItems() && sealed.getMaxStackSize() == 1, "it goes in no box");
            BlockPos far = site.middle.offset(-4, 0, 2);
            site.place(sealed, far);
            site.use(far);
            helper.assertTrue(site.level.getBlockState(far).is(Blocks.CHEST) && ItemStack.listMatches(kept, site.all(far)), "all of it is there, each in its slot");
            helper.assertTrue(site.items().isEmpty(), "and nothing twice: " + site.items());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sealDoesNotRollTheChestOfARuin(GameTestHelper helper) {
        try (Site site = new Site(helper)) {
            BlockPos pos = site.middle.offset(0, 0, 2);
            site.put(pos, Blocks.CHEST.defaultBlockState());
            ((net.minecraft.world.RandomizableContainer) site.level.getBlockEntity(pos)).setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, 42L);
            SealWork.Result result = SealWork.seal(site.level, site.player, pos);
            helper.assertTrue(result.content() != null && result.content().items() == SealedContent.UNOPENED, "nobody knows what is in it: " + result);
            ItemStack sealed = site.take(pos);
            site.place(sealed, pos);
            site.use(pos);
            CompoundTag data = site.data(pos);
            helper.assertTrue(data.getString("LootTable").equals(BuiltInLootTables.SIMPLE_DUNGEON.location().toString()) && data.getLong("LootTableSeed") == 42L, "and nobody does yet: " + data);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sealSaysWhatItRefusesAndTakesNothing(GameTestHelper helper) {
        try (Site site = new Site(helper)) {
            BlockPos pos = site.middle.offset(0, 0, 2);
            for (Map.Entry<Block, Why> one : Map.of(Blocks.STONE, Why.SEAL_NOTHING, Blocks.OAK_DOOR, Why.SEAL_NOTHING, Blocks.SPAWNER, Why.SEAL_REFUSED,
                    Blocks.ENDER_CHEST, Why.SEAL_REFUSED, Blocks.WHITE_BED, Why.SEAL_REFUSED, Blocks.OAK_SIGN, Why.SEAL_REFUSED,
                    Blocks.COMMAND_BLOCK, Why.SEAL_REFUSED, ModBlocks.RUNE_ANCHOR.get(), Why.SEAL_REFUSED, ModBlocks.SEALED_BLOCK.get(), Why.SEAL_REFUSED).entrySet()) {
                site.put(pos, one.getKey().defaultBlockState());
                Why why = SealWork.seal(site.level, site.player, pos).refusal().orElseThrow().why();
                helper.assertTrue(why == one.getValue() && site.level.getBlockState(pos).is(one.getKey()), one.getKey() + " is refused: " + why);
            }

            site.put(pos, Blocks.BARREL.defaultBlockState());
            site.fill(pos, 0);
            CompoundTag locked = site.data(pos);
            locked.putString("Lock", "key");
            site.level.getBlockEntity(pos).loadWithComponents(locked, site.level.registryAccess());
            helper.assertTrue(SealWork.refusal(site.level, site.player, pos).orElseThrow().why() == Why.SEAL_LOCKED, "a locked one");

            site.put(pos, Blocks.AIR.defaultBlockState());
            site.put(pos, Blocks.BARREL.defaultBlockState());
            ItemStack shulker = new ItemStack(Items.SHULKER_BOX);
            shulker.set(DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.fromItems(List.of(SealedContent.of(9, Blocks.CHEST.defaultBlockState(), 0).item())));
            site.container(pos).setItem(3, shulker);
            ItemStack talisman = site.funded(ProgramPresets.seal());
            List<ItemStack> before = site.inventory();
            ProgramExecutionResult result = ProgrammedTalismanItem.cast(talisman, site.player);
            helper.assertTrue(!result.success() && result.messageKey().equals("block.mathmod.sealed_block.refused_nested"), "one inside of a box inside of it: " + result);
            helper.assertTrue(ItemStack.listMatches(before, site.inventory()) && site.container(pos).getItem(3).is(Items.SHULKER_BOX), "nothing is paid and nothing moves");

            site.put(pos, Blocks.AIR.defaultBlockState());
            ProgramExecutionResult missed = ProgrammedTalismanItem.cast(talisman, site.player);
            helper.assertTrue(!missed.success() && missed.messageKey().endsWith("execute_miss") && ItemStack.listMatches(before, site.inventory()), "and the air: " + missed);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sealIsForbiddenWhereAModForbidsIt(GameTestHelper helper) {
        try (Site site = new Site(helper)) {
            BlockPos pos = site.middle.offset(0, 0, 2);
            site.put(pos, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.NORTH));
            site.fill(pos, 0);
            List<ItemStack> kept = site.all(pos);
            int waiting = SealVault.get(site.level.getServer()).waiting().size();

            Consumer<BlockEvent.BreakEvent> noBreaking = event -> event.setCanceled(event.getPlayer() == site.player);
            Consumer<BlockEvent.EntityPlaceEvent> noPlacing = event -> event.setCanceled(event.getEntity() == site.player);
            ItemStack talisman = site.funded(ProgramPresets.seal());
            List<ItemStack> before = site.inventory();
            NeoForge.EVENT_BUS.addListener(BlockEvent.BreakEvent.class, noBreaking);
            try {
                ProgramExecutionResult result = ProgrammedTalismanItem.cast(talisman, site.player);
                helper.assertTrue(result.messageKey().endsWith("execute_terrain_protected") && ItemStack.listMatches(before, site.inventory()), "the price comes back: " + result);
            } finally {
                NeoForge.EVENT_BUS.unregister(noBreaking);
            }
            NeoForge.EVENT_BUS.addListener(BlockEvent.EntityPlaceEvent.class, noPlacing);
            try {
                ProgramExecutionResult result = ProgrammedTalismanItem.cast(talisman, site.player);
                helper.assertTrue(result.messageKey().endsWith("execute_terrain_protected") && ItemStack.listMatches(before, site.inventory()), "here too: " + result);
                helper.assertTrue(site.level.getBlockState(pos).is(Blocks.BARREL) && ItemStack.listMatches(kept, site.all(pos)) && site.items().isEmpty(), "the barrel is back as it was");
                helper.assertTrue(SealVault.get(site.level.getServer()).waiting().size() == waiting, "and no copy of it is left");
            } finally {
                NeoForge.EVENT_BUS.unregister(noPlacing);
            }

            helper.assertTrue(ProgrammedTalismanItem.cast(talisman, site.player).success(), "now it may");
            NeoForge.EVENT_BUS.addListener(BlockEvent.EntityPlaceEvent.class, noPlacing);
            try {
                site.use(pos);
                helper.assertTrue(site.seal(pos).content().items() == 27 * 5 && site.items().isEmpty(), "it stays sealed where nobody may build");
            } finally {
                NeoForge.EVENT_BUS.unregister(noPlacing);
            }
            site.use(pos);
            helper.assertTrue(ItemStack.listMatches(kept, site.all(pos)) && site.items().isEmpty(), "and opens with everything afterwards");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sealOpensOnceHoweverOftenItIsCopied(GameTestHelper helper) {
        try (Site site = new Site(helper)) {
            BlockPos pos = site.middle.offset(0, 0, 2);
            BlockPos beside = pos.east(2);
            site.put(pos, Blocks.BARREL.defaultBlockState());
            site.fill(pos, 0);
            List<ItemStack> kept = site.all(pos);
            SealedContent content = SealWork.seal(site.level, site.player, pos).content();
            ItemStack copy = content.item();
            helper.assertTrue(site.place(copy, beside) == InteractionResult.FAIL && copy.getCount() == 1 && site.level.isEmptyBlock(beside), "a copy does not stand while the first one does");

            CompoundTag cloned = site.data(pos);
            site.put(beside, ModBlocks.SEALED_BLOCK.get().defaultBlockState());
            site.level.getBlockEntity(beside).loadWithComponents(cloned, site.level.registryAccess());
            site.use(beside);
            helper.assertTrue(site.seal(beside).content().equals(content), "a copy of the block does not open: " + site.level.getBlockState(beside));
            site.player.gameMode.destroyBlock(beside);
            helper.assertTrue(site.level.isEmptyBlock(beside) && site.items().isEmpty(), "and leaves nothing: " + site.items());

            site.use(pos);
            helper.assertTrue(ItemStack.listMatches(kept, site.all(pos)), "the first one opens");
            helper.assertTrue(site.place(copy, beside) == InteractionResult.FAIL && site.level.isEmptyBlock(beside), "and now the copy is empty");

            // As after a crash: the world is older than the vault, and the sealed block is there again.
            site.container(pos).clearContent();
            site.put(pos, ModBlocks.SEALED_BLOCK.get().defaultBlockState());
            site.level.getBlockEntity(pos).loadWithComponents(cloned, site.level.registryAccess());
            site.use(pos);
            helper.assertTrue(site.level.getBlockState(pos).is(Blocks.BARREL) && ItemStack.listMatches(kept, site.all(pos)), "what comes back in its place opens again");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sealOutlivesExplosionsSavesAndMissingMods(GameTestHelper helper) {
        try (Site site = new Site(helper)) {
            BlockPos pos = site.middle.offset(0, 0, 2);
            site.put(pos, Blocks.DISPENSER.defaultBlockState());
            site.container(pos).setItem(4, new ItemStack(Items.DIAMOND, 7));
            SealedContent content = SealWork.seal(site.level, site.player, pos).content();
            site.level.explode(null, pos.getX() + 1.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 4.0F, Level.ExplosionInteraction.TNT);
            helper.assertTrue(site.seal(pos).content().equals(content), "an explosion does not open it");

            SealVault vault = SealVault.get(site.level.getServer());
            CompoundTag saved = vault.save(new CompoundTag(), site.level.registryAccess());
            CompoundTag again = SealVault.load(saved, site.level.registryAccess()).save(new CompoundTag(), site.level.registryAccess());
            helper.assertTrue(saved.equals(again), "the vault is the same after it was saved");

            ItemStack sealed = site.take(pos);
            helper.assertTrue(!sealed.canBeHurtBy(site.level.damageSources().inFire()) && !sealed.canBeHurtBy(site.level.damageSources().explosion(null, null))
                    && !sealed.canBeHurtBy(site.level.damageSources().cactus()), "the item does not burn");
            var ops = net.minecraft.resources.RegistryOps.create(net.minecraft.nbt.NbtOps.INSTANCE, site.level.registryAccess());
            ItemStack loaded = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, sealed).getOrThrow()).getOrThrow();
            helper.assertTrue(ItemStack.matches(sealed, loaded), "nor changes when it is saved");

            CompoundTag gone = new CompoundTag();
            gone.putString("Name", "gone_mod:machine");
            SealedContent missing = new SealedContent(content.number(), gone, SealedContent.UNCOUNTED);
            helper.assertTrue(ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, missing.item()).getOrThrow()).getOrThrow().get(ModDataComponents.SEALED_BLOCK.get()).equals(missing),
                    "an item of a mod that is gone is still an item");
            CompoundTag record = new CompoundTag();
            record.putInt("number", 5);
            record.put("block", gone);
            CompoundTag all = new CompoundTag();
            net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
            list.add(record);
            all.put("seals", list);
            helper.assertTrue(SealVault.load(all, site.level.registryAccess()).save(new CompoundTag(), site.level.registryAccess()).getList("seals", 10).getCompound(0).getCompound("block").equals(gone),
                    "and its machine waits in the vault");

            // The item is lost in the void, and an operator gives it back.
            try {
                helper.assertTrue(SealCommand.give(site.player.createCommandSourceStack(), content.number()) == 1, "it is given");
                ItemStack given = site.player.getInventory().items.stream().filter(stack -> stack.is(ModItems.SEALED_BLOCK.get())).findFirst().orElseThrow();
                site.place(given, pos);
                site.use(pos);
                helper.assertTrue(site.container(pos).getItem(4).getCount() == 7, "with everything in it");
                SealCommand.give(site.player.createCommandSourceStack(), 1_000_000);
                helper.fail("a number that nobody has");
            } catch (CommandSyntaxException expected) {
                helper.assertTrue(expected.getMessage().contains("1000000") || expected.getRawMessage() instanceof Component, "it says so: " + expected.getMessage());
            }
        }
        helper.succeed();
    }

    /** One that comes with the land has no number until somebody touches it, however many of them there are. */
    @GameTest(template = "empty")
    public static void sealOfTheLandGetsItsNumberWhenItIsTouched(GameTestHelper helper) {
        try (Site site = new Site(helper)) {
            SealVault vault = SealVault.get(site.level.getServer());
            CompoundTag inside = new CompoundTag();
            inside.putString("LootTable", BuiltInLootTables.SIMPLE_DUNGEON.location().toString());
            BlockPos taken = site.middle.offset(0, 0, 2);
            BlockPos opened = taken.east(2);
            for (BlockPos pos : List.of(taken, opened)) {
                site.put(pos, ModBlocks.SEALED_BLOCK.get().defaultBlockState());
                site.seal(pos).putAway(Blocks.BARREL.defaultBlockState(), inside);
                CompoundTag saved = site.data(pos);
                site.level.getBlockEntity(pos).loadWithComponents(saved, site.level.registryAccess());
                helper.assertTrue(site.seal(pos).content().number() == 0 && site.data(pos).equals(saved), "it waits without a number, also when it is saved");
            }
            ItemStack sealed = site.take(taken);
            int number = sealed.get(ModDataComponents.SEALED_BLOCK.get()).number();
            helper.assertTrue(number > 0 && vault.waiting().containsKey(number), "the item has a number: " + number);
            site.place(sealed, taken);
            for (BlockPos pos : List.of(taken, opened)) {
                site.use(pos);
                helper.assertTrue(site.level.getBlockState(pos).is(Blocks.BARREL) && site.data(pos).getString("LootTable").equals(BuiltInLootTables.SIMPLE_DUNGEON.location().toString()), "it opens: " + site.data(pos));
            }
        }
        helper.succeed();
    }

    /** A free place high over the test, with a player who looks south, that is empty again at the end. */
    private static final class Site implements AutoCloseable {
        final GameTestHelper helper;
        final ServerLevel level;
        final ServerPlayer player;
        final BlockPos middle;

        Site(GameTestHelper helper) {
            this(helper, HEIGHT);
        }

        Site(GameTestHelper helper, int height) {
            this.helper = helper;
            level = helper.getLevel();
            BlockPos origin = helper.absolutePos(BlockPos.ZERO);
            middle = new BlockPos((origin.getX() & ~15) + 8, height, (origin.getZ() & ~15) + 4);
            player = helper.makeMockServerPlayerInLevel();
            NetworkRegistry.configureMockConnection(player.connection.getConnection());
            player.setGameMode(GameType.SURVIVAL);
            // The eyes are at the height of the block in front.
            player.moveTo(middle.getX() + 0.5D, middle.getY() - 1.12D, middle.getZ() - 0.5D, 0.0F, 0.0F);
            clear();
        }

        void put(BlockPos pos, BlockState state) {
            level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
        }

        Container container(BlockPos pos) {
            return (Container) level.getBlockEntity(pos);
        }

        /** 27 different stacks of five. */
        void fill(BlockPos pos, int from) {
            List<net.minecraft.world.item.Item> kinds = BuiltInRegistries.ITEM.stream().filter(item -> item.getDefaultMaxStackSize() == 64 && item != Items.AIR).skip(from).limit(27).toList();
            for (int slot = 0; slot < 27; slot++) {
                ItemStack stack = new ItemStack(kinds.get(slot), 5);
                if (slot % 3 == 0) {
                    stack.set(DataComponents.CUSTOM_NAME, Component.literal("n" + slot));
                }
                container(pos).setItem(slot, stack);
            }
        }

        List<ItemStack> all(BlockPos pos) {
            Container container = container(pos);
            return IntStream.range(0, container.getContainerSize()).mapToObj(slot -> container.getItem(slot).copy()).toList();
        }

        CompoundTag data(BlockPos pos) {
            return level.getBlockEntity(pos).saveWithId(level.registryAccess());
        }

        SealedBlockEntity seal(BlockPos pos) {
            BlockEntity there = level.getBlockEntity(pos);
            if (there instanceof SealedBlockEntity seal) {
                return seal;
            }
            helper.fail("no sealed block at " + pos + ": " + level.getBlockState(pos));
            throw new IllegalStateException();
        }

        /** Breaks a sealed block and picks it up. */
        ItemStack take(BlockPos pos) {
            player.gameMode.destroyBlock(pos);
            List<ItemEntity> fallen = items();
            helper.assertTrue(level.isEmptyBlock(pos) && fallen.size() == 1, "it leaves one item: " + fallen);
            ItemStack stack = fallen.getFirst().getItem().copy();
            fallen.getFirst().discard();
            return stack;
        }

        /** Puts it on the side of a block that is there for a moment. */
        InteractionResult place(ItemStack stack, BlockPos pos) {
            put(pos.below(), Blocks.GLASS.defaultBlockState());
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            InteractionResult result = player.gameMode.useItemOn(player, level, stack, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atBottomCenterOf(pos), Direction.UP, pos.below(), false));
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            return result;
        }

        void use(BlockPos pos) {
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        }

        List<ItemEntity> items() {
            return level.getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(12.0D));
        }

        List<ItemStack> inventory() {
            return player.getInventory().items.stream().map(ItemStack::copy).toList();
        }

        /** A talisman with the proof, and exactly its recommended price in the hands of the player. */
        ItemStack funded(ProgramGraph graph) {
            ItemStack talisman = new ItemStack(ModItems.PROGRAMMED_TALISMAN.get());
            ProgramStorage.saveValidated(talisman, graph);
            ProgramResources.set(talisman, ProgramResources.recommendedFor(graph));
            for (ProgramCostLine line : ProgramCosts.planForAvailableSelectors(graph, ProgramResources.get(talisman), Map.of(), true).lines()) {
                String id = Arrays.stream(line.selector().split(",")).map(String::trim)
                        .filter(token -> token.startsWith("minecraft:") || token.startsWith("mathmod:")).findFirst().orElseThrow();
                player.getInventory().add(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)), line.quantity()));
            }
            return talisman;
        }

        void clear() {
            BlockPos.betweenClosed(middle.offset(-6, -3, -4), middle.offset(6, 4, 8)).forEach(pos -> {
                if (!level.isEmptyBlock(pos)) {
                    level.removeBlockEntity(pos);
                    put(pos, Blocks.AIR.defaultBlockState());
                }
            });
            items().forEach(ItemEntity::discard);
        }

        @Override
        public void close() {
            clear();
            player.discard();
        }
    }
}
