package com.mathmod.ritual;

import com.google.gson.JsonObject;
import com.mathmod.MathMod;
import com.mathmod.alloy.AlloyContent;
import com.mathmod.alloy.Sheets;
import com.mathmod.block.GreatArcs;
import com.mathmod.block.RemainderCisternBlockEntity;
import com.mathmod.block.RemainderSettings;
import com.mathmod.block.RitualSheetBlock;
import com.mathmod.block.RitualSheetBlockEntity;
import com.mathmod.block.RuneAnchorBlock;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.SheetDrawing;
import com.mathmod.block.SolidPieces;
import com.mathmod.drawing.AlloyDisc;
import com.mathmod.drawing.ChalkColor;
import com.mathmod.drawing.ChalkDrawing;
import com.mathmod.drawing.Errand;
import com.mathmod.drawing.Mark;
import com.mathmod.drawing.Seal;
import com.mathmod.drawing.Shape;
import com.mathmod.drawing.Sign;
import com.mathmod.drawing.Spot;
import com.mathmod.errand.Carrier;
import com.mathmod.errand.ErrandReport;
import com.mathmod.errand.ErrandReport.Mood;
import com.mathmod.errand.ErrandReport.State;
import com.mathmod.errand.HeatEngine;
import com.mathmod.errand.HeightEngine;
import com.mathmod.errand.MatterEngine;
import com.mathmod.errand.NetworkWords;
import com.mathmod.errand.Orders;
import com.mathmod.errand.PostId;
import com.mathmod.errand.Pourer;
import com.mathmod.errand.Vessel;
import com.mathmod.great.GreatProfile;
import com.mathmod.guide.Lessons;
import com.mathmod.item.RitualSheetItem;
import com.mathmod.knowledge.Experiments;
import com.mathmod.knowledge.Trial;
import com.mathmod.library.Does;
import com.mathmod.library.Gives;
import com.mathmod.library.LibraryEntry;
import com.mathmod.library.RitualLibrary;
import com.mathmod.library.RitualTags;
import com.mathmod.library.Target;
import com.mathmod.program.AnchorProgramPreset;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramResources;
import com.mathmod.registry.ModBlocks;
import com.mathmod.scene.Effect;
import com.mathmod.registry.ModDataComponents;
import com.mathmod.registry.ModItems;
import com.mathmod.scene.Gauge;
import com.mathmod.scene.RitualEdits;
import com.mathmod.scene.RitualLink;
import com.mathmod.scene.RitualLink.Role;
import com.mathmod.scene.RitualScenes;
import com.mathmod.screen.NetworkBoardMenu;
import com.mathmod.screen.NetworkBoardMenu.Request;
import com.mathmod.solid.Node;
import com.mathmod.structure.StructureGameTests;
import com.mathmod.tables.Prices;
import com.mathmod.tables.Ranges;
import com.mathmod.tables.RitualSwitch;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.stream.Stream;
import java.util.ArrayList;
import java.util.HashMap;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.BlockItem;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Clearable;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/** Networks around a real Anchor: what lights the center, what the drawings and the sheets carry, and what it costs. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NetworkGameTests {
    private static final String KEY = Ritual.NETWORK.key();
    private static final String PAGE = "rituals/network_center";
    /** With this one, a center reaches six blocks. */
    private static final double OUTER = 1.5D;
    private static final int HEIGHT = 200;
    private static final int FAR = 160;
    /** Beats between two looks at the altar. */
    private static final int LOOK = 5;

    private NetworkGameTests() {
    }

    /** One item takes 200 ticks to smelt. Nobody touches anything after the center is lit. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void aFurnaceFeedsItself(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = place(helper, 1);
        BlockPos furnace = center.offset(5, 0, 0);
        BlockPos barrel = center.below();
        BlockPos cistern = barrel.below();
        hold(level, center, true);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(level.isPositionEntityTicking(center), "the chunk is still loading"))
                .thenExecute(() -> {
                    RuneAnchorBlockEntity anchor = network(level, center);
                    level.setBlockAndUpdate(barrel, Blocks.BARREL.defaultBlockState());
                    put(level, barrel, Items.RAW_IRON, 3);
                    put(level, barrel, Items.COAL, 16);
                    put(level, barrel, Items.SAND, 5);
                    level.setBlockAndUpdate(cistern, ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
                    ((RemainderCisternBlockEntity) level.getBlockEntity(cistern)).add(1);
                    level.setBlockAndUpdate(furnace, Blocks.FURNACE.defaultBlockState());
                    level.setBlockAndUpdate(furnace.below(), Blocks.AIR.defaultBlockState());
                    sheet(level, furnace, Direction.UP, line(matter("#c:raw_materials"), new Mark(Spot.CENTER, Sign.HERE, 0)));
                    sheet(level, furnace, Direction.EAST, figure(4, matter("minecraft:coal"), sign(Sign.HERE), new Mark(Spot.CENTER, Sign.AMOUNT, 1), null));
                    sheet(level, furnace, Direction.DOWN, line(sign(Sign.ANYTHING), sign(Sign.NETWORK)));
                    ProgramExecutionResult lit = anchor.execute(level);
                    helper.assertTrue(lit.success() && anchor.center().lit(), "the center must light: " + lit);
                })
                .thenWaitUntil(() -> helper.assertTrue(count(level, barrel, Items.IRON_INGOT) == 1, "no ingot in the store yet"))
                .thenExecute(() -> {
                    helper.assertTrue(count(level, furnace, Items.RAW_IRON) == 2 && count(level, barrel, Items.RAW_IRON) == 0, "all the ore went into the furnace");
                    helper.assertTrue(count(level, furnace, Items.COAL) == 8 && count(level, barrel, Items.COAL) == 7,
                            "eight of coal stay in it, and one burns: " + count(level, furnace, Items.COAL));
                    helper.assertTrue(count(level, furnace, Items.SAND) == 0 && count(level, barrel, Items.SAND) == 5, "nobody asked for the sand");
                    RemainderCisternBlockEntity remainder = (RemainderCisternBlockEntity) level.getBlockEntity(cistern);
                    int credit = ((RuneAnchorBlockEntity) level.getBlockEntity(center)).center().credit();
                    helper.assertTrue(remainder.amount() == 0 && credit == 512 - 2 * (3 + 9 + 1), "13 items on sheets cost 26 of 512: " + credit);
                    clean(level, center);
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theCenterNeedsItsAltar(GameTestHelper helper) {
        far(helper, 2, center -> {
            ServerLevel level = helper.getLevel();
            helper.assertTrue(manual("pt_br").equals(manual("en_us")), "the manual must show the same altar in both languages");
            RuneAnchorBlockEntity anchor = network(level, center);
            RitualGameTests.hold(level, center, Items.AIR);
            helper.assertTrue(anchor.execute(level).messageKey().equals(KEY + "incomplete") && !anchor.center().lit(), "without witnesses it stays dark");
            RitualGameTests.hold(level, center, Items.QUARTZ);
            helper.assertTrue(anchor.execute(level).messageKey().equals(KEY + "lit") && RitualGameTests.shines(level, center), "now it is lit");
            helper.assertTrue(anchor.trigger(level, null) && anchor.center().lit(), "a step on a trigger leaves it lit");
            helper.assertTrue(RitualGameTests.reloaded(level, anchor).center().lit(), "and so does loading the world again");
            helper.assertTrue(anchor.execute(level).messageKey().equals(KEY + "put_out") && !RitualGameTests.shines(level, center), "a touch puts it out");

            anchor.execute(level);
            level.setBlockAndUpdate(center.offset(4, 3, 4), Blocks.AIR.defaultBlockState());
            beats(level, anchor, LOOK);
            helper.assertTrue(!anchor.center().lit(), "a missing block puts it out");
            level.setBlockAndUpdate(center.offset(4, 3, 4), Blocks.AMETHYST_BLOCK.defaultBlockState());
            helper.assertTrue(anchor.execute(level).success(), "it lights again once it is whole");
            anchor.setProgram(AnchorProgramPreset.ANCHOR_PULSE);
            helper.assertTrue(!anchor.center().lit(), "a theorem takes the place of the drawing");
        });
    }

    /** A square keeps a place in order while a Cistern pays for each minute. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aSquareKeepsOrderForRemainder(GameTestHelper helper) {
        far(helper, 57, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = network(level, center);
            BlockPos store = center.below();
            level.setBlockAndUpdate(store, Blocks.BARREL.defaultBlockState());
            level.setBlockAndUpdate(store.below(), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            RemainderCisternBlockEntity cistern = (RemainderCisternBlockEntity) level.getBlockEntity(store.below());
            BlockPos place = center.offset(5, 0, 0);
            RuneAnchorBlockEntity floor = floor(level, place, figure(4, sign(Sign.ORDER), sign(Sign.HERE), new Mark(Spot.CENTER, Sign.AMOUNT, 2), null));
            anchor.execute(level);
            cistern.add(3);
            beats(level, anchor, 1);
            helper.assertTrue(state(floor) == State.NO_REMAINDER && cistern.amount() == 3 && Orders.at(level, place).kept() == 0, "two dots cost 4 a minute: " + state(floor));
            cistern.add(3);
            beats(level, anchor, 1);
            helper.assertTrue(state(floor) == State.ORDERED && cistern.amount() == 2 && Orders.at(level, place).kept() == 2, "a minute is paid: " + state(floor) + ", " + cistern.amount());
            beats(level, anchor, 3);
            helper.assertTrue(state(floor) == State.ORDERED && cistern.amount() == 2, "and only once: " + cistern.amount());
            helper.assertTrue(Orders.at(level, place.offset(0, 0, 12)).kept() == 0, "far away it does nothing");
        });
    }

    /** The floor costs one for each item and a sheet two. What is paid for stays. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void whatIsCarriedIsPaid(GameTestHelper helper) {
        far(helper, 3, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = network(level, center);
            BlockPos store = center.below();
            BlockPos chest = center.offset(5, 1, 0);
            level.setBlockAndUpdate(store, Blocks.BARREL.defaultBlockState());
            level.setBlockAndUpdate(store.below(), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            RemainderCisternBlockEntity cistern = (RemainderCisternBlockEntity) level.getBlockEntity(store.below());
            level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
            for (int i = 0; i < 9; i++) {
                put(level, chest, Items.COBBLESTONE, 64);
            }
            RuneAnchorBlockEntity floor = floor(level, chest.below(), figure(3, sign(Sign.ANYTHING), sign(Sign.NETWORK), new Mark(Spot.CENTER, Sign.AMOUNT, 4)));
            helper.assertTrue(state(floor) == State.ASLEEP, "no center, no work: " + state(floor));
            helper.assertTrue(RitualGauges.of(level, floor, true).stream().allMatch(gauge -> gauge.mood() == Mood.STOPPED), "and the drawing says so");
            anchor.execute(level);
            beats(level, anchor, 1);
            helper.assertTrue(state(floor) == State.UNPAID && count(level, store, Items.COBBLESTONE) == 0, "nothing moves without Remainder: " + state(floor));
            cistern.add(2);
            beats(level, anchor, 1);
            helper.assertTrue(count(level, store, Items.COBBLESTONE) == 32 && cistern.amount() == 1 && anchor.center().credit() == 480,
                    "32 a beat, one each: " + anchor.center().credit());
            List<Gauge> gauges = RitualGauges.of(level, floor, true);
            helper.assertTrue(gauges.stream().allMatch(gauge -> gauge.mood() == Mood.WORKS) && gauges.stream().anyMatch(gauge ->
                    gauge.kind() == Gauge.Kind.MOVED && gauge.value().equals("+32")), "the corner that says how many has the number: " + gauges);
            List<Gauge> middle = RitualGauges.of(level, anchor, true);
            helper.assertTrue(middle.stream().anyMatch(gauge -> gauge.kind() == Gauge.Kind.CREDIT && gauge.value().equals("480") && gauge.part() == 93)
                    && middle.stream().anyMatch(gauge -> gauge.kind() == Gauge.Kind.STORE && gauge.value().equals("1/27")), "and the center has its own: " + middle);
            anchor.execute(level);
            helper.assertTrue(state(floor) == State.ASLEEP && anchor.center().credit() == 480, "what is paid for stays when it goes out");

            level.setBlockAndUpdate(floor.getBlockPos(), Blocks.STONE.defaultBlockState());
            sheet(level, chest, Direction.UP, line(sign(Sign.ANYTHING), sign(Sign.NETWORK)));
            anchor.execute(level);
            beats(level, anchor, 1);
            helper.assertTrue(count(level, store, Items.COBBLESTONE) == 96 && anchor.center().credit() == 480 - 128, "a sheet costs two for each: " + anchor.center().credit());
            beats(level, anchor, 20);
            helper.assertTrue(count(level, store, Items.COBBLESTONE) + count(level, chest, Items.COBBLESTONE) == 576, "nothing is lost on the way");
            helper.assertTrue(count(level, store, Items.COBBLESTONE) == 32 + (480 + 512) / 2 && cistern.amount() == 0,
                    "it stops with the last Remainder: " + count(level, store, Items.COBBLESTONE));
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aNetworkTurnedOffCarriesNothing(GameTestHelper helper) {
        far(helper, 47, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = network(level, center);
            BlockPos store = center.below();
            BlockPos chest = center.offset(5, 1, 0);
            level.setBlockAndUpdate(store, Blocks.BARREL.defaultBlockState());
            level.setBlockAndUpdate(store.below(), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            RemainderCisternBlockEntity cistern = (RemainderCisternBlockEntity) level.getBlockEntity(store.below());
            cistern.add(2);
            level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
            put(level, chest, Items.COBBLESTONE, 64);
            put(level, chest, Items.COBBLESTONE, 64);
            RuneAnchorBlockEntity floor = floor(level, chest.below(), figure(3, sign(Sign.ANYTHING), sign(Sign.NETWORK), new Mark(Spot.CENTER, Sign.AMOUNT, 4)));
            ServerPlayer player = RitualGameTests.player(helper, center);
            RitualGameTests.off(RitualSwitch.NETWORK, () -> {
                RitualGameTests.refused(helper, anchor, player, RitualSwitch.NETWORK);
                helper.assertTrue(!anchor.center().lit(), "it does not light");
            });
            helper.assertTrue(anchor.execute(level, player).success(), "it lights");
            beats(level, anchor, 1);
            int carried = count(level, store, Items.COBBLESTONE);
            int credit = anchor.center().credit();
            RitualGameTests.off(RitualSwitch.NETWORK, () -> {
                beats(level, anchor, 2 * LOOK);
                helper.assertTrue(carried > 0 && count(level, store, Items.COBBLESTONE) == carried && anchor.center().credit() == credit && anchor.center().lit(), "it stays lit and carries nothing");
                helper.assertTrue(state(floor) == State.ASLEEP && RitualGauges.of(level, anchor, true).stream().allMatch(gauge -> gauge.mood() == Mood.STOPPED), "its drawings sleep: " + state(floor));
            });
            beats(level, anchor, 1);
            helper.assertTrue(count(level, store, Items.COBBLESTONE) > carried, "and goes on: " + count(level, store, Items.COBBLESTONE));
        });
    }

    /** Two lines beside one Anchor, and a third across both: iron or copper, three to five, and never both in one second. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void luckSharesTheBeatsOfANetwork(GameTestHelper helper) {
        far(helper, 61, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = network(level, center);
            BlockPos store = center.below();
            BlockPos chest = center.offset(5, 1, 0);
            level.setBlockAndUpdate(store, Blocks.BARREL.defaultBlockState());
            level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
            ChalkDrawing both = ChalkDrawing.EMPTY.line(new Spot(-3.0D, -2.0D), new Spot(3.0D, -2.0D), false).drawing().line(new Spot(-3.0D, 2.0D), new Spot(3.0D, 2.0D), false).drawing();
            both = put(put(put(put(both, new Spot(-3.0D, -2.0D), matter("minecraft:iron_ingot")), new Spot(3.0D, -2.0D), sign(Sign.HERE)), new Spot(-3.0D, 2.0D), matter("minecraft:copper_ingot")), new Spot(3.0D, 2.0D), sign(Sign.HERE));
            Spot three = new Spot(0.0D, -4.0D);
            Spot five = new Spot(0.0D, 4.0D);
            both = put(put(both.line(three, five, false).drawing(), three, new Mark(three, Sign.LUCK, 3)), five, new Mark(five, Sign.LUCK, 5));
            RuneAnchorBlockEntity floor = floor(level, chest.below(), both);
            helper.assertTrue(floor.network().found() && floor.network().errands().size() == 2, "both lines are read: " + floor.network());
            ServerPlayer player = RitualGameTests.player(helper, center);
            player.getAbilities().instabuild = true;
            helper.assertTrue(anchor.execute(level, player).success(), "it lights");
            int iron = 0;
            int copper = 0;
            for (int i = 0; i < 160; i++) {
                ((Container) level.getBlockEntity(store)).clearContent();
                ((Container) level.getBlockEntity(chest)).clearContent();
                put(level, store, Items.IRON_INGOT, 64);
                put(level, store, Items.COPPER_INGOT, 64);
                cistern(level, store.below()).add(1);
                beats(level, anchor, 1);
                boolean first = count(level, chest, Items.IRON_INGOT) > 0;
                boolean second = count(level, chest, Items.COPPER_INGOT) > 0;
                helper.assertTrue(first != second, "always one of them: " + first + ", " + second + ", " + state(floor));
                iron += first ? 1 : 0;
                copper += second ? 1 : 0;
                helper.assertTrue((state(floor) == State.NOT_NOW) == second, "the other one says why it waits: " + state(floor));
            }
            helper.assertTrue(iron > 25 && iron < 95 && copper > 65, "about three to five: " + iron + " and " + copper);
        });
    }

    private static RemainderCisternBlockEntity cistern(ServerLevel level, BlockPos pos) {
        if (!level.getBlockState(pos).is(ModBlocks.REMAINDER_CISTERN.get())) {
            level.setBlockAndUpdate(pos, ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
        }
        return (RemainderCisternBlockEntity) level.getBlockEntity(pos);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aStockIsNeverTooMuch(GameTestHelper helper) {
        far(helper, 4, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = network(level, center);
            BlockPos store = center.below();
            BlockPos chest = center.offset(5, 0, 0);
            level.setBlockAndUpdate(store, Blocks.BARREL.defaultBlockState());
            level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
            put(level, store, Items.ENDER_PEARL, 16);
            put(level, store, Items.TORCH, 64);
            RitualSheetBlockEntity torches = sheet(level, chest, Direction.UP, figure(4, matter("minecraft:torch"), sign(Sign.HERE), new Mark(Spot.CENTER, Sign.AMOUNT, 2), null));
            sheet(level, chest, Direction.SOUTH, figure(4, matter("minecraft:ender_pearl"), null, new Mark(Spot.CENTER, Sign.AMOUNT, 4), new Mark(Spot.CENTER, Sign.TIME, 3)));
            ServerPlayer player = RitualGameTests.player(helper, center);
            player.getAbilities().instabuild = true;
            anchor.execute(level, player);
            beats(level, anchor, 1);
            helper.assertTrue(count(level, chest, Items.TORCH) == 16 && report(level, torches) == State.CARRIED, "two eighths of a stack: " + count(level, chest, Items.TORCH));
            beats(level, anchor, 2);
            helper.assertTrue(count(level, chest, Items.TORCH) == 16 && report(level, torches) == State.ENOUGH, "and no more than that");
            helper.assertTrue(count(level, chest, Items.ENDER_PEARL) == 8, "half a stack of pearls is 8, by the third beat");
            put(level, chest, Items.TORCH, 40);
            beats(level, anchor, 2);
            helper.assertTrue(count(level, chest, Items.TORCH) == 56, "it never takes away what a player puts there");
            helper.assertTrue(anchor.center().credit() == 0, "in creative mode nobody pays");
        });
    }

    /** One drawing for all the furnaces in its circle. Each one gets its own eight. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aBlockWithANameIsEveryOneOfThem(GameTestHelper helper) {
        far(helper, 31, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = paid(level, center);
            BlockPos store = center.below();
            put(level, store, Items.COAL, 64);
            BlockPos at = center.offset(5, 1, 0);
            ChalkDrawing drawing = figure(4, matter("minecraft:coal"), block("minecraft:furnace"), new Mark(Spot.CENTER, Sign.AMOUNT, 1), null);
            RuneAnchorBlockEntity floor = floor(level, at, circle(drawing, Spot.CENTER, 3.0D));
            List<BlockPos> furnaces = List.of(at.offset(0, 1, 2), at.offset(0, 2, -2));
            BlockPos outside = at.offset(0, 3, 2);
            for (BlockPos furnace : furnaces) {
                level.setBlockAndUpdate(furnace, Blocks.FURNACE.defaultBlockState());
            }
            level.setBlockAndUpdate(outside, Blocks.FURNACE.defaultBlockState());
            level.setBlockAndUpdate(at.above(), Blocks.BLAST_FURNACE.defaultBlockState());
            anchor.execute(level);
            beats(level, anchor, LOOK);
            for (BlockPos furnace : furnaces) {
                helper.assertTrue(count(level, furnace, Items.COAL) == 8, "eight in each: " + count(level, furnace, Items.COAL));
            }
            helper.assertTrue(count(level, outside, Items.COAL) == 0, "the circle is where it ends");
            helper.assertTrue(count(level, at.above(), Items.COAL) == 0, "another block is not meant, even one that touches the Anchor");
            helper.assertTrue(count(level, store, Items.COAL) == 48 && state(floor) == State.ENOUGH, "and then it waits: " + state(floor));

            floor.setDrawing(circle(line(matter("minecraft:raw_iron"), block("#c:player_workstations/furnaces")), Spot.CENTER, 3.0D));
            put(level, store, Items.RAW_IRON, 1);
            beats(level, anchor, LOOK);
            helper.assertTrue(state(floor) == State.NO_ROOM && count(level, store, Items.RAW_IRON) == 1, "beside a furnace only fuel goes in: " + state(floor));
            BlockPos below = at.below(2);
            level.setBlockAndUpdate(below, Blocks.FURNACE.defaultBlockState());
            beats(level, anchor, LOOK);
            helper.assertTrue(count(level, below, Items.RAW_IRON) == 1, "a group names them too, and from above it takes ore: " + state(floor));

            RitualSheetBlockEntity sheet = sheet(level, at.west(), Direction.UP,
                    figure(4, matter("minecraft:coal"), block("minecraft:blast_furnace"), new Mark(Spot.CENTER, Sign.AMOUNT, 1), null));
            beats(level, anchor, 2 * LOOK);
            helper.assertTrue(count(level, at.above(), Items.COAL) == 8 && report(level, sheet) == State.ENOUGH, "a sheet looks around itself: " + sheet.places() + " " + report(level, sheet));
        });
    }

    /** What is around is listed with its tags. A player's own tags stay with the player, and leave with the ritual. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theLibraryListsWhatIsAround(GameTestHelper helper) {
        far(helper, 32, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = paid(level, center);
            put(level, center.below(), Items.COAL, 64);
            BlockPos furnace = center.offset(5, 2, 0);
            level.setBlockAndUpdate(furnace, Blocks.FURNACE.defaultBlockState());
            BlockPos floor = center.offset(5, 1, 2);
            floor(level, floor, figure(4, matter("minecraft:coal"), block("minecraft:furnace"), new Mark(Spot.CENTER, Sign.AMOUNT, 1), null));
            BlockPos wrong = center.offset(-5, 1, 0);
            floor(level, wrong, figure(3, sign(Sign.HERE)));
            BlockPos empty = center.offset(-5, 1, 3);
            floor(level, empty, ChalkDrawing.EMPTY);
            anchor.execute(level);
            beats(level, anchor, LOOK);

            ServerPlayer player = RitualGameTests.player(helper, center);
            List<LibraryEntry> entries = RitualLibrary.of(player);
            LibraryEntry store = entry(entries, center);
            helper.assertTrue(store.does() == Does.STORE && store.targets().equals(List.of(Target.NETWORK)) && store.mood() == Mood.WORKS, "the Center: " + store);
            LibraryEntry fed = entry(entries, floor);
            helper.assertTrue(fed.does() == Does.STOCK && fed.targets().equals(List.of(Target.FURNACES)) && fed.mood() == Mood.WORKS
                    && fed.blocks().equals(List.of(Blocks.FURNACE)), "a drawing for furnaces: " + fed);
            LibraryEntry unread = entry(entries, wrong);
            helper.assertTrue(unread.does() == Does.DRAWING && unread.mood() == Mood.STOPPED, "one that cannot be read: " + unread);
            helper.assertTrue(entries.stream().noneMatch(entry -> entry.pos().equals(empty)), "an Anchor without chalk is no ritual");
            helper.assertTrue(entries.getFirst().pos().equals(center), "the nearest is the first");

            ServerPlayer other = RitualGameTests.player(helper, center);
            RitualTags.change(player, floor, "  casa ", ChalkColor.VITALITY, true);
            RitualTags.change(player, wrong, "casa", ChalkColor.SPACE, true);
            RitualTags.change(player, empty, "nada", ChalkColor.SPACE, true);
            RitualTags tags = RitualTags.of(player);
            helper.assertTrue(tags.colors().equals(Map.of("casa", ChalkColor.SPACE)) && tags.places().size() == 2, "one tag on two rituals: " + tags);
            helper.assertTrue(RitualTags.of(other).equals(RitualTags.NONE), "nobody else has it");
            helper.assertTrue(RitualTags.CODEC.parse(NbtOps.INSTANCE, RitualTags.CODEC.encodeStart(NbtOps.INSTANCE, tags).getOrThrow()).getOrThrow().equals(tags), "it is saved");
            RitualTags.change(player, wrong, "casa", ChalkColor.WHITE, false);
            helper.assertTrue(RitualTags.of(player).places().size() == 1, "it comes off one of them");
            ((RuneAnchorBlockEntity) level.getBlockEntity(floor)).setDrawing(ChalkDrawing.EMPTY);
            RitualTags.forgetLost(player);
            helper.assertTrue(RitualTags.of(player).equals(RitualTags.NONE), "and a tag without a ritual is gone");

            helper.assertTrue(RitualScenes.openLibrary(player), "there is something to open");
            Mark two = new Mark(corner(4, 0), Sign.ANYTHING, 2);
            player.moveTo(center.getX() + 40.5D, center.getY(), center.getZ() + 0.5D);
            helper.assertTrue(RitualScenes.mayLook(player, center), "from afar it can be read");
            ChalkDrawing before = anchor.drawing();
            RitualEdits.mark(player, center, two);
            helper.assertTrue(anchor.drawing().equals(before), "but not changed");
            player.moveTo(center.getX() + 80.5D, center.getY(), center.getZ() + 0.5D);
            helper.assertTrue(!RitualScenes.mayLook(player, center), "farther away it cannot even be read");
        });
    }

    private static LibraryEntry entry(List<LibraryEntry> entries, BlockPos pos) {
        return entries.stream().filter(entry -> entry.pos().equals(pos)).findFirst().orElseThrow(() -> new GameTestAssertException("not listed: " + pos));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aSheetOfTheCenterMakesAStore(GameTestHelper helper) {
        far(helper, 5, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = network(level, center);
            ServerPlayer player = RitualGameTests.player(helper, center);
            player.getAbilities().instabuild = true;
            BlockPos left = center.offset(5, 0, 0);
            level.setBlockAndUpdate(left, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.TYPE, ChestType.LEFT));
            level.setBlockAndUpdate(left.east(), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.TYPE, ChestType.RIGHT));
            BlockPos box = center.offset(-5, 0, 0);
            level.setBlockAndUpdate(box, Blocks.BARREL.defaultBlockState());
            put(level, box, Items.DIRT, 10);
            sheet(level, left, Direction.UP, anchor.drawing());
            RitualSheetBlockEntity in = sheet(level, box, Direction.UP, line(sign(Sign.ANYTHING), sign(Sign.NETWORK)));
            RitualSheetBlockEntity same = sheet(level, left, Direction.SOUTH, line(sign(Sign.ANYTHING), sign(Sign.NETWORK)));
            // Seven blocks from the center, which is one too many.
            RitualSheetBlockEntity outside = sheet(level, center.offset(0, 0, 6), Direction.SOUTH, line(sign(Sign.ANYTHING), sign(Sign.NETWORK)));
            anchor.execute(level, player);
            beats(level, anchor, 1);
            helper.assertTrue(count(level, box, Items.DIRT) == 0 && count(level, left, Items.DIRT) + count(level, left.east(), Items.DIRT) == 10, "the large chest is the store now");
            helper.assertTrue(report(level, in) == State.CARRIED && report(level, same) == State.IN_STORE, "a store does not carry to itself: " + report(level, same));
            helper.assertTrue(report(level, outside) == State.ASLEEP, "a sheet outside does nothing: " + report(level, outside));
            beats(level, anchor, 1);
            helper.assertTrue(report(level, in) == State.NOTHING_HERE, "the barrel is empty: " + report(level, in));

            RitualSheetBlockEntity later = sheet(level, box, Direction.NORTH, line(matter("minecraft:dirt"), sign(Sign.HERE)));
            level.setBlockAndUpdate(in.getBlockPos(), Blocks.AIR.defaultBlockState());
            beats(level, anchor, 1);
            helper.assertTrue(report(level, later) == State.CARRIED && count(level, box, Items.DIRT) == 10, "a new sheet works on the next beat");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aSheetCopiesAndSticks(GameTestHelper helper) {
        far(helper, 6, center -> {
            ServerLevel level = helper.getLevel();
            ChalkDrawing ores = line(matter("minecraft:raw_iron"), sign(Sign.HERE));
            BlockPos.betweenClosed(center.offset(-5, -1, -5), center.offset(5, -1, 5)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
            floor(level, center, ores);
            BlockPos chest = center.offset(2, 0, 0);
            level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
            ServerPlayer player = RitualGameTests.player(helper, center);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RITUAL_SHEET.get(), 2));

            use(player, chest, Direction.WEST);
            helper.assertTrue(level.isEmptyBlock(chest.west()) && player.containerMenu != player.inventoryMenu, "a blank sheet leaves the chest to its use");
            player.closeContainer();
            use(player, center, Direction.UP);
            ItemStack copy = player.getInventory().items.stream().filter(stack -> RitualSheetItem.errand(stack).isPresent()).findFirst().orElse(ItemStack.EMPTY);
            helper.assertTrue(copy.getCount() == 1 && player.getMainHandItem().getCount() == 1 && RitualSheetItem.errand(player.getMainHandItem()).isEmpty(),
                    "one of the two takes the copy: " + player.getInventory().items);

            player.setItemInHand(InteractionHand.MAIN_HAND, copy.split(1));
            use(player, chest, Direction.WEST);
            BlockPos on = chest.west();
            helper.assertTrue(level.getBlockState(on).is(ModBlocks.RITUAL_SHEET.get()) && level.getBlockState(on).getValue(RitualSheetBlock.FACING) == Direction.WEST
                    && player.containerMenu instanceof InventoryMenu && player.getMainHandItem().isEmpty(), "a written sheet sticks, and the chest stays closed");
            RitualSheetBlockEntity sheet = (RitualSheetBlockEntity) level.getBlockEntity(on);
            helper.assertTrue(sheet.errand().orElseThrow().what().matter().equals("minecraft:raw_iron") && sheet.place().pos().equals(chest) && sheet.place().side() == Direction.WEST,
                    "it means the side that it is on: " + sheet.place());

            level.setBlockAndUpdate(chest, Blocks.AIR.defaultBlockState());
            List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(on).inflate(1.0D), item -> item.getItem().is(ModItems.RITUAL_SHEET.get()));
            helper.assertTrue(level.isEmptyBlock(on) && drops.size() == 1 && RitualSheetItem.errand(drops.getFirst().getItem()).isPresent(),
                    "without its block it falls, and keeps the copy: " + drops);
        });
    }

    @GameTest(template = "empty")
    public static void whatIsCarriedIsNeverLost(GameTestHelper helper) {
        ItemStackHandler from = new ItemStackHandler(3);
        from.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
        from.setStackInSlot(1, new ItemStack(Items.IRON_SWORD));
        from.setStackInSlot(2, new ItemStack(Items.COBBLESTONE, 30));
        ItemStackHandler small = new ItemStackHandler(1);
        small.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 60));
        ItemStackHandler empty = new ItemStackHandler(1);
        Carrier.Load load = carry(helper, List.of(from), List.of(empty, small), 64, 1000);
        helper.assertTrue(load.moved() == 64 && small.getStackInSlot(0).getCount() == 64 && empty.getStackInSlot(0).getCount() == 60, "first onto what is there: " + load);
        load = carry(helper, List.of(from), List.of(empty, small), 64, 3);
        helper.assertTrue(load.moved() == 3 && empty.getStackInSlot(0).getCount() == 63, "only what can be paid for: " + load);
        ItemStackHandler chest = new ItemStackHandler(9);
        ItemStackHandler parts = new ItemStackHandler(3);
        for (int slot = 0; slot < 3; slot++) {
            parts.setStackInSlot(slot, new ItemStack(Items.DIRT, 10));
        }
        load = carry(helper, List.of(parts), List.of(chest), 64, 15);
        helper.assertTrue(load.moved() == 15 && total(parts) == 15, "the money is for all the slots together: " + load);
        load = carry(helper, List.of(from), List.of(small), 64, 1000);
        helper.assertTrue(load.moved() == 0 && load.found() && !load.fits() && total(from) == 28, "a full place takes nothing: " + load);

        // An inventory that promises room and then takes only one.
        ItemStackHandler liar = new ItemStackHandler(1) {
            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return simulate ? ItemStack.EMPTY : getStackInSlot(0).isEmpty() ? rest(stack) : stack;
            }

            private ItemStack rest(ItemStack stack) {
                setStackInSlot(0, stack.copyWithCount(1));
                return stack.copyWithCount(stack.getCount() - 1);
            }
        };
        int before = total(from);
        carry(helper, List.of(from), List.of(liar), 10, 1000);
        helper.assertTrue(total(liar) >= 1 && total(from) + total(liar) == before, "the others go back to their place: " + total(from));
        helper.succeed();
    }

    /** What a player takes and puts at a board goes through the store. Nothing appears, nothing is lost. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aBoardOpensTheStore(GameTestHelper helper) {
        far(helper, 7, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = network(level, center);
            BlockPos barrel = center.below();
            level.setBlockAndUpdate(barrel, Blocks.BARREL.defaultBlockState());
            put(level, barrel, Items.COBBLESTONE, 64);
            put(level, barrel, Items.COBBLESTONE, 40);
            put(level, barrel, Items.IRON_SWORD, 1);
            BlockPos chest = center.offset(5, 0, 0);
            level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
            RitualSheetBlockEntity sheet = sheet(level, chest, Direction.UP,
                    figure(4, matter("minecraft:cobblestone"), sign(Sign.HERE), new Mark(Spot.CENTER, Sign.AMOUNT, 1), null));
            // One of each other kind, also of those that networks do not run, so that the board has to name them all.
            BlockPos others = center.offset(-5, 0, 0);
            sheet(level, others, Direction.UP, line(matter("minecraft:dirt"), sign(Sign.HERE)));
            sheet(level, others, Direction.WEST, figure(3, matter("#c:raw_materials"), sign(Sign.NETWORK), new Mark(Spot.CENTER, Sign.AMOUNT, 2)));
            sheet(level, others, Direction.NORTH, figure(6, matter("minecraft:chest")));
            // Outside the altar, which has to look the same from its four sides.
            BlockPos wall = center.offset(5, 1, 3);
            level.setBlockAndUpdate(wall, ModBlocks.NETWORK_BOARD.get().defaultBlockState());
            ServerPlayer player = RitualGameTests.player(helper, center);
            player.getInventory().clearContent();

            open(level, player, wall);
            helper.assertTrue(player.containerMenu == player.inventoryMenu, "without a lit center there is nothing to show");
            anchor.execute(level, player);
            helper.assertTrue(anchor.center().lit(), "the center must light");
            beats(level, anchor, 1);
            anchor.center().turn(sheet.getBlockPos(), 0);
            open(level, player, wall);
            helper.assertTrue(player.containerMenu instanceof NetworkBoardMenu && player.containerMenu.stillValid(player), "now the board opens");
            NetworkBoardMenu board = (NetworkBoardMenu) player.containerMenu;
            helper.assertTrue(anchor.center().posts().size() == 4, "every sheet is on the board: " + anchor.center().posts());
            helper.assertTrue(report(level, sheet) == State.OFF, "the sheet is off: " + report(level, sheet));
            level.setBlockAndUpdate(barrel.below(), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            ((RemainderCisternBlockEntity) level.getBlockEntity(barrel.below())).add(2);
            beats(level, anchor, 2);
            helper.assertTrue(count(level, chest, Items.COBBLESTONE) == 0, "and carries nothing");
            helper.assertTrue(RitualGameTests.reloaded(level, anchor).center().off(sheet.getBlockPos(), 0), "loading the world again leaves it off");

            ItemStack stone = new ItemStack(Items.COBBLESTONE);
            board.ask(Request.TAKE_HALF, stone, BlockPos.ZERO, 0);
            helper.assertTrue(board.getCarried().getCount() == 32 && count(level, barrel, Items.COBBLESTONE) == 72, "half of a stack: " + board.getCarried());
            board.ask(Request.TAKE, stone, BlockPos.ZERO, 0);
            helper.assertTrue(board.getCarried().getCount() == 64 && count(level, barrel, Items.COBBLESTONE) == 40, "the cursor never holds more than a stack: " + board.getCarried());
            board.ask(Request.TAKE, new ItemStack(Items.IRON_SWORD), BlockPos.ZERO, 0);
            helper.assertTrue(board.getCarried().is(Items.COBBLESTONE) && count(level, barrel, Items.IRON_SWORD) == 1, "something else does not replace what it holds");
            board.ask(Request.PUT_ONE, ItemStack.EMPTY, BlockPos.ZERO, 0);
            helper.assertTrue(board.getCarried().getCount() == 63 && count(level, barrel, Items.COBBLESTONE) == 41, "one goes back");
            board.ask(Request.PUT, ItemStack.EMPTY, BlockPos.ZERO, 0);
            helper.assertTrue(board.getCarried().isEmpty() && count(level, barrel, Items.COBBLESTONE) == 104, "and then the others");
            board.ask(Request.TAKE, new ItemStack(Items.DIAMOND), BlockPos.ZERO, 0);
            helper.assertTrue(board.getCarried().isEmpty(), "what the store does not have cannot be taken");
            board.ask(Request.TAKE_AWAY, stone, BlockPos.ZERO, 0);
            helper.assertTrue(player.getInventory().countItem(Items.COBBLESTONE) == 64 && count(level, barrel, Items.COBBLESTONE) == 40, "a stack to the inventory");
            Slot full = board.slots.stream().filter(slot -> slot.getItem().is(Items.COBBLESTONE)).findFirst().orElseThrow();
            board.clicked(full.index, 0, ClickType.QUICK_MOVE, player);
            helper.assertTrue(player.getInventory().countItem(Items.COBBLESTONE) == 0 && count(level, barrel, Items.COBBLESTONE) == 104, "and back with shift");

            // The barrel has no room for another kind, and only for some more of the same.
            for (int slot = 3; slot < 27; slot++) {
                put(level, barrel, Items.STICK, 64);
            }
            board.setCarried(new ItemStack(Items.COBBLESTONE, 64));
            board.ask(Request.PUT, ItemStack.EMPTY, BlockPos.ZERO, 0);
            helper.assertTrue(board.getCarried().getCount() == 40 && count(level, barrel, Items.COBBLESTONE) == 128, "what does not fit stays on the cursor: " + board.getCarried());
            board.setCarried(ItemStack.EMPTY);

            board.ask(Request.MORE, ItemStack.EMPTY, sheet.getBlockPos(), 0);
            helper.assertTrue(sheet.errand().orElseThrow().amount(Errand.Question.HOW_MANY).dots() == 2, "one more dot on the sheet");
            board.ask(Request.SWITCH, ItemStack.EMPTY, sheet.getBlockPos(), 0);
            beats(level, anchor, LOOK);
            helper.assertTrue(count(level, chest, Items.COBBLESTONE) == 16, "on again, it fills up to two eighths of a stack: " + count(level, chest, Items.COBBLESTONE));
            board.ask(Request.LESS, ItemStack.EMPTY, sheet.getBlockPos(), 0);
            board.ask(Request.LESS, ItemStack.EMPTY, sheet.getBlockPos(), 0);
            helper.assertTrue(sheet.errand().orElseThrow().amount(Errand.Question.HOW_MANY).dots() == 1, "never fewer than one dot");

            anchor.execute(level, player);
            board.ask(Request.TAKE, stone, BlockPos.ZERO, 0);
            helper.assertTrue(board.getCarried().isEmpty(), "a center that went out gives nothing");
            player.closeContainer();
        });
    }

    /** The example of the farm: redstone while something is missing, and none once the store has all of it. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aFarmStopsWhenTheStoreIsFull(GameTestHelper helper) {
        far(helper, 8, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = network(level, center);
            BlockPos barrel = center.below();
            level.setBlockAndUpdate(barrel, Blocks.BARREL.defaultBlockState());
            Spot west = new Spot(-3.0D, 0.0D);
            ChalkDrawing missing = put(put(circle(circle(ChalkDrawing.EMPTY, west, 2.0D), Spot.CENTER, 8.0D),
                    west, new Mark(west, Sign.MATTER, 1, "minecraft:wheat")), Spot.CENTER, sign(Sign.SIGNAL));
            RuneAnchorBlockEntity farm = floor(level, center.below(5), missing);
            helper.assertTrue(farm.network().judgement().isPresent(), "a judgement: " + farm.network());
            anchor.execute(level);
            int[][] expected = {{0, 15}, {32, 8}, {31, 2}, {1, 0}, {5, 0}};
            for (int[] step : expected) {
                if (step[0] > 0) {
                    put(level, barrel, Items.WHEAT, step[0]);
                }
                beats(level, anchor, 1);
                helper.assertTrue(farm.signalPower() == step[1], count(level, barrel, Items.WHEAT) + " of 64 must give " + step[1] + ", not " + farm.signalPower());
            }
            Clearable.tryClear(level.getBlockEntity(barrel));
            anchor.center().turn(farm.getBlockPos(), 0);
            beats(level, anchor, 1);
            helper.assertTrue(farm.signalPower() == 0, "turned off, it gives nothing");
            anchor.center().turn(farm.getBlockPos(), 0);
            beats(level, anchor, 1);
            helper.assertTrue(farm.signalPower() == 15 && anchor.center().credit() == 0, "on again, and to count costs nothing");
        });
    }

    /** One chalk block from the middle to the third circle brings back what the beat before said. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aWireThatComesBackRemembers(GameTestHelper helper) {
        far(helper, 9, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = network(level, center);
            BlockPos barrel = center.below();
            level.setBlockAndUpdate(barrel, Blocks.BARREL.defaultBlockState());
            Spot west = new Spot(-2.0D, 0.0D);
            Spot east = new Spot(2.0D, 0.0D);
            Spot north = new Spot(0.0D, -3.0D);
            ChalkDrawing latch = circle(circle(circle(circle(ChalkDrawing.EMPTY, west, 4.0D), east, 4.0D), north, 4.0D), Spot.CENTER, 8.0D);
            latch = put(put(latch, west, matter("minecraft:dirt")), east, matter("minecraft:sand"));
            for (Spot place : List.of(Spot.CENTER, new Spot(0.0D, 2.0D), new Spot(-2.0D, -2.0D), new Spot(-5.0D, 0.0D), new Spot(0.0D, -5.0D))) {
                latch = put(latch, place, sign(Sign.SIGNAL));
            }
            RuneAnchorBlockEntity says = floor(level, center.below(5), latch);
            helper.assertTrue(says.network().judgement().isPresent(), "a judgement: " + says.network());
            anchor.execute(level);
            put(level, barrel, Items.DIRT, 1);
            beats(level, anchor, 1);
            helper.assertTrue(says.signalPower() == 15, "dirt sets it: " + says.signalPower());
            Clearable.tryClear(level.getBlockEntity(barrel));
            beats(level, anchor, 1);
            helper.assertTrue(says.signalPower() == 0, "without a wire it forgets");

            chalk(level, says.getBlockPos().south());
            put(level, barrel, Items.DIRT, 1);
            beats(level, anchor, 1);
            Clearable.tryClear(level.getBlockEntity(barrel));
            beats(level, anchor, 3);
            helper.assertTrue(says.signalPower() == 15, "with one it remembers: " + says.signalPower());
            RuneAnchorBlockEntity again = RitualGameTests.reloaded(level, anchor);
            beats(level, again, 1);
            helper.assertTrue(says.signalPower() == 15, "also after the world is loaded again: " + says.signalPower());
            List<String> told = NetworkWords.describe(level, says.getBlockPos(), says.network()).stream().map(Component::getString).toList();
            helper.assertTrue(told.size() == 5, "what it is, three circles and one result: " + told);
            put(level, barrel, Items.SAND, 1);
            beats(level, again, 1);
            Clearable.tryClear(level.getBlockEntity(barrel));
            beats(level, again, 2);
            helper.assertTrue(says.signalPower() == 0, "sand clears it");
        });
    }

    /** A note goes from Anchor to Anchor, one beat later, and only where the line ends. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aWireBringsAValue(GameTestHelper helper) {
        far(helper, 10, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = network(level, center);
            BlockPos barrel = center.below();
            level.setBlockAndUpdate(barrel, Blocks.BARREL.defaultBlockState());
            BlockPos counts = center.offset(-3, -5, 0);
            RuneAnchorBlockEntity from = floor(level, counts,
                    put(figure(5, matter("minecraft:dirt"), null, null, new Mark(Spot.CENTER, Sign.AMOUNT, 8), null), Spot.CENTER, sign(Sign.NOTE)));
            RuneAnchorBlockEntity to = floor(level, center.offset(3, -5, 0),
                    put(circle(ChalkDrawing.EMPTY, new Spot(-1.0D, 0.0D), 2.0D), Spot.CENTER, sign(Sign.SIGNAL)));
            helper.assertTrue(from.network().found() && to.network().judgement().isPresent(), "both must read: " + from.network() + to.network());
            for (int x = 1; x <= 3; x++) {
                chalk(level, counts.east(x));
            }
            put(level, barrel, Items.DIRT, 32);
            anchor.execute(level);
            beats(level, anchor, 1);
            helper.assertTrue(state(from) == State.VALUE && to.signalPower() == 0, "the first beat only counts: " + state(from));
            beats(level, anchor, 1);
            helper.assertTrue(to.signalPower() == 8 && from.signalPower() == 0, "half of a stack is 4 of 8: " + to.signalPower());
            helper.assertTrue(anchor.center().values().wire(level, counts.east(2)).orElse(-1) == 4, "the wire tells it too");
            ServerPlayer player = RitualGameTests.player(helper, center);
            List<RitualLink> judged = RitualLinks.of(player, to);
            helper.assertTrue(leads(judged, Role.SOURCE).equals(List.of(counts)) && judged.stream().filter(link -> link.role() == Role.SOURCE)
                    .allMatch(link -> link.corner().orElseThrow().same(new Spot(-1.0D, 0.0D))), "the circle leads to the count that fills it: " + judged);
            helper.assertTrue(leads(RitualLinks.of(player, from), Role.READER).equals(List.of(to.getBlockPos())), "and the count to who reads it");
            helper.assertTrue(leads(judged, Role.NETWORK).equals(List.of(center)) && Set.copyOf(leads(RitualLinks.of(player, anchor), Role.PHRASE)).equals(Set.of(counts, to.getBlockPos())),
                    "the Center and its drawings lead to each other");
            RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
            RitualLink.LIST.encode(buffer, judged);
            List<RitualLink> told = RitualLink.LIST.decode(buffer);
            helper.assertTrue(leads(told, Role.SOURCE).equals(List.of(counts)) && told.stream().map(RitualLink::corner).toList().equals(judged.stream().map(RitualLink::corner).toList())
                    && !buffer.isReadable(), "the ways reach the client: " + told);
            player.moveTo(center.getX() + 80.5D, center.getY(), center.getZ() + 0.5D);
            helper.assertTrue(RitualLinks.of(player, to).stream().noneMatch(link -> link.to().isPresent()), "from too far away they are only named");
            chalk(level, counts.east(4));
            beats(level, anchor, 2);
            helper.assertTrue(to.signalPower() == 0, "a line that only crosses the circle brings nothing");
            level.setBlockAndUpdate(counts.east(4), Blocks.AIR.defaultBlockState());
            beats(level, anchor, 2);
            helper.assertTrue(to.signalPower() == 8, "and it does again where it ends");
            level.setBlockAndUpdate(counts.east(2), Blocks.AIR.defaultBlockState());
            beats(level, anchor, 2);
            helper.assertTrue(to.signalPower() == 0, "a cut wire brings nothing");
        });
    }

    private static List<BlockPos> leads(List<RitualLink> links, Role role) {
        return links.stream().filter(link -> link.role() == role).flatMap(link -> link.to().stream()).toList();
    }

    /** The list of the lesson: what ran out is still on it, and the greatest lack becomes redstone. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aListKnowsWhatIsMissingMost(GameTestHelper helper) {
        far(helper, 35, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = network(level, center);
            BlockPos barrel = center.below();
            level.setBlockAndUpdate(barrel, Blocks.BARREL.defaultBlockState());
            put(level, barrel, Items.RAW_IRON, 64);
            put(level, barrel, Items.RAW_COPPER, 40);
            RuneAnchorBlockEntity list = floor(level, center.offset(3, -5, 0), Lessons.of("list").steps().getLast().after());
            helper.assertTrue(list.network().list().isPresent(), "it must read: " + list.network());
            anchor.execute(level);
            beats(level, anchor, 1);
            List<List<Integer>> beads = anchor.center().values().thought(new PostId(list.getBlockPos(), 0)).beads();
            helper.assertTrue(beads.equals(List.of(List.of(8, 5, 0), List.of(0, 3, 8), List.of(8))), "iron, copper, and no gold: " + beads);
            helper.assertTrue(anchor.center().report(list.getBlockPos(), 0).state() == State.VALUE && list.signalPower() == 15, "gold is missing whole: " + list.signalPower());
            put(level, barrel, Items.RAW_GOLD, 48);
            beats(level, anchor, 1);
            helper.assertTrue(list.signalPower() == 6, "now copper is missing most, 3 of 8: " + list.signalPower());
            ServerPlayer player = RitualGameTests.player(helper, center);
            LibraryEntry entry = entry(RitualLibrary.of(player), list.getBlockPos());
            helper.assertTrue(entry.does() == Does.LIST && entry.gives() == Gives.VALUE, "the library knows it, and it fits on a corner that asks for a value: " + entry);
            helper.assertTrue(leads(RitualLinks.of(player, anchor), Role.PHRASE).contains(list.getBlockPos()), "the Center leads to it");
            helper.assertTrue(RitualLinks.of(player, list).stream().anyMatch(link -> link.role() == Role.NETWORK), "and it leads to the Center");
            helper.assertTrue(RitualGauges.of(level, list, true).size() == 4, "the list, two stages and the value: " + RitualGauges.of(level, list, true));
            anchor.center().turn(list.getBlockPos(), 0);
            beats(level, anchor, 1);
            helper.assertTrue(anchor.center().report(list.getBlockPos(), 0).state() == State.OFF && anchor.center().values().thought(new PostId(list.getBlockPos(), 0)) == null, "a board can turn it off");
        });
    }

    /** Only those who signed are on the list of a Roll, and only creatures are among the creatures. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aListKnowsWhoIsHurt(GameTestHelper helper) {
        far(helper, 36, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = network(level, center);
            RuneAnchorBlockEntity roll = floor(level, center.offset(-3, -5, 0), Lessons.of("roll").steps().getLast().after());
            RuneAnchorBlockEntity people = floor(level, center.offset(3, -5, 0), listed(Sign.ROLL));
            RuneAnchorBlockEntity creatures = floor(level, center.offset(0, -5, 3), listed(Sign.CREATURES));
            ServerPlayer signed = RitualGameTests.player(helper, center.offset(2, 0, 2));
            ServerPlayer other = RitualGameTests.player(helper, center.offset(2, 0, 3));
            Pig pig = EntityType.PIG.create(level);
            pig.setNoAi(true);
            pig.setNoGravity(true);
            pig.moveTo(center.offset(-2, 1, 2).getCenter());
            level.addFreshEntity(pig);
            try {
                other.setHealth(2.0F);
                anchor.execute(level);
                beats(level, anchor, 1);
                helper.assertTrue(people.signalPower() == 15, "nobody signed, so nobody is hurt: " + people.signalPower());
                roll.execute(level, signed);
                signed.setHealth(10.0F);
                beats(level, anchor, 1);
                helper.assertTrue(people.signalPower() == 8, "half of the health is 4 of 8, and the other one did not sign: " + people.signalPower());
                helper.assertTrue(creatures.signalPower() == 15, "the pig is well, and players are no creatures: " + creatures.signalPower());
                pig.setHealth(pig.getMaxHealth() / 4.0F);
                beats(level, anchor, 1);
                helper.assertTrue(creatures.signalPower() == 4, "a quarter is 2 of 8: " + creatures.signalPower());
                signed.moveTo(center.getX() + 90.5D, center.getY(), center.getZ() + 0.5D);
                beats(level, anchor, 1);
                helper.assertTrue(people.signalPower() == 15, "far from the network nobody counts them: " + people.signalPower());
            } finally {
                pig.discard();
                level.removePlayerImmediately(signed, Entity.RemovalReason.DISCARDED);
                level.removePlayerImmediately(other, Entity.RemovalReason.DISCARDED);
            }
        });
    }

    /** An empty list with the symbol gives no value: no signal, and an errand that asks for its name waits. With dots it gives them. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aListMayAnswerNothing(GameTestHelper helper) {
        far(helper, 38, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = network(level, center);
            level.setBlockAndUpdate(center.below(), Blocks.BARREL.defaultBlockState());
            put(level, center.below(), Items.COBBLESTONE, 64);
            BlockPos chest = center.offset(5, 0, 0);
            level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
            Spot third = corner(3, 2);
            RitualSheetBlockEntity carries = sheet(level, chest, Direction.UP, figure(3, matter("minecraft:cobblestone"), sign(Sign.HERE), sign(Sign.TIME))
                    .figure(new Shape(5, 2), third, third.at(0.5D, 0.0D), false, ChalkColor.WHITE).drawing());
            Spot on = new Spot(0.0D, -1.0D);
            RuneAnchorBlockEntity usual = floor(level, center.offset(3, -5, 0), listed(Sign.CREATURES));
            RuneAnchorBlockEntity maybe = floor(level, center.offset(-3, -5, 0), put(listed(Sign.CREATURES), on, sign(Sign.MAYBE)));
            RuneAnchorBlockEntity other = floor(level, center.offset(0, -5, 3), put(listed(Sign.CREATURES), on, new Mark(Spot.CENTER, Sign.MAYBE, 4)));
            RuneAnchorBlockEntity named = floor(level, center.offset(0, -5, -3), put(put(listed(Sign.CREATURES), on, sign(Sign.MAYBE)), Spot.CENTER, sign(Sign.TIME))
                    .figure(new Shape(5, 2), Spot.CENTER, Spot.CENTER.at(0.5D, 0.0D), false, ChalkColor.WHITE).drawing());
            helper.assertTrue(named.network().list().isPresent() && maybe.network().list().isPresent(), "they must read: " + named.network());
            ServerPlayer player = RitualGameTests.player(helper, center);
            player.getAbilities().instabuild = true;
            anchor.execute(level, player);
            beats(level, anchor, 1);
            helper.assertTrue(usual.signalPower() == 15 && maybe.signalPower() == 0 && other.signalPower() == 8, "nobody is there: " + usual.signalPower() + " " + maybe.signalPower() + " " + other.signalPower());
            helper.assertTrue(anchor.center().report(maybe.getBlockPos(), 0).state() == State.NOTHING && anchor.center().report(other.getBlockPos(), 0).state() == State.VALUE, "one says nothing");
            helper.assertTrue(anchor.center().values().greatest(maybe.getBlockPos()).isEmpty(), "which is no number");
            helper.assertTrue(report(level, carries) == State.NOTHING && count(level, chest, Items.COBBLESTONE) == 0, "so the errand waits: " + report(level, carries));
            helper.assertTrue(RitualGauges.of(level, maybe, true).stream().anyMatch(gauge -> gauge.spot().same(Spot.CENTER) && gauge.value().equals("\u2013")), "and the Anchor shows it: " + RitualGauges.of(level, maybe, true));
            anchor.center().load(anchor.center().save());
            // Until it looks around again.
            beats(level, anchor, 10);
            helper.assertTrue(anchor.center().report(maybe.getBlockPos(), 0).state() == State.NOTHING, "and so it does after a world is opened again");
            Pig pig = EntityType.PIG.create(level);
            pig.setNoAi(true);
            pig.setNoGravity(true);
            pig.moveTo(center.offset(-2, 1, 2).getCenter());
            level.addFreshEntity(pig);
            try {
                beats(level, anchor, 1);
                helper.assertTrue(usual.signalPower() == 15 && maybe.signalPower() == 15 && other.signalPower() == 15, "with a pig all three say the same: " + usual.signalPower() + " " + maybe.signalPower() + " " + other.signalPower() + " " + anchor.center().report(maybe.getBlockPos(), 0)
                        + anchor.center().values().thought(new PostId(maybe.getBlockPos(), 0)));
                helper.assertTrue(count(level, chest, Items.COBBLESTONE) == 64, "and the errand goes: " + report(level, carries));
            } finally {
                pig.discard();
            }
        });
    }

    /** It needs no Nexus. What comes in goes to it before it goes to a barrel, and more than a stack of one kind comes out again. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aChamberIsAPartOfTheStore(GameTestHelper helper) {
        far(helper, 37, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = network(level, center);
            level.setBlockAndUpdate(center.below(), Blocks.BARREL.defaultBlockState());
            ServerPlayer player = RitualGameTests.player(helper, center);
            player.getAbilities().instabuild = true;
            RuneAnchorBlockEntity chamber = floor(level, center.offset(3, -5, 0), Lessons.of("chamber").steps().getLast().after());
            GreatProfile box = GreatProfile.box(true, 2, 2);
            chamber.setProfile(box);
            box.cells(GreatProfile.Drawn.FIRST).forEach(cell -> level.setBlockAndUpdate(GreatArcs.place(chamber.getBlockPos(), box, cell), Blocks.STONE.defaultBlockState()));
            helper.assertTrue(GreatArcs.fuse(level, chamber, GreatProfile.Drawn.FIRST, player), "the arc stands");
            BlockPos chest = center.offset(5, 1, 0);
            level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
            for (int i = 0; i < 3; i++) {
                put(level, chest, Items.COAL, 64);
            }
            RitualSheetBlockEntity sheet = sheet(level, chest, Direction.UP, line(sign(Sign.ANYTHING), sign(Sign.NETWORK)));
            anchor.execute(level, player);
            ProgramExecutionResult opened = chamber.execute(level, player);
            helper.assertTrue(opened.success() && chamber.items().getSlots() == 16, "it is open: " + opened);
            beats(level, anchor, 4);
            helper.assertTrue(chamber.items().getStackInSlot(0).getCount() == 192 && count(level, center.below(), Items.COAL) == 0,
                    "all of it is in the Chamber: " + chamber.items().getStackInSlot(0) + ", " + report(level, sheet) + ", " + anchor.center().store());
            level.setBlockAndUpdate(sheet.getBlockPos(), Blocks.AIR.defaultBlockState());
            sheet(level, chest, Direction.SOUTH, figure(3, matter("minecraft:coal"), sign(Sign.HERE), new Mark(Spot.CENTER, Sign.AMOUNT, 8)));
            beats(level, anchor, 3);
            helper.assertTrue(count(level, chest, Items.COAL) == 192 && chamber.items().getStackInSlot(0).isEmpty(), "and it comes back, a stack each second: " + count(level, chest, Items.COAL));

            // One that is found later, with dots.
            level.setBlockAndUpdate(chest.relative(Direction.SOUTH), Blocks.AIR.defaultBlockState());
            RuneAnchorBlockEntity other = floor(level, center.offset(0, -5, 3), circle(ChalkDrawing.EMPTY, Spot.CENTER, 2.0D).mark(new Mark(Spot.CENTER, Sign.CHAMBER, 3)).drawing());
            other.setProfile(box);
            box.cells(GreatProfile.Drawn.FIRST).forEach(cell -> level.setBlockAndUpdate(GreatArcs.place(other.getBlockPos(), box, cell), Blocks.STONE.defaultBlockState()));
            helper.assertTrue(GreatArcs.fuse(level, other, GreatProfile.Drawn.FIRST, player) && other.execute(level, player).success(), "a second Chamber: " + other.isChamber());
            // The center looks around only now and then.
            beats(level, anchor, 5);
            sheet(level, chest, Direction.UP, line(sign(Sign.ANYTHING), sign(Sign.NETWORK)));
            beats(level, anchor, 8);
            helper.assertTrue(other.items().getStackInSlot(0).getCount() == 192 && chamber.items().getStackInSlot(0).isEmpty(), "the one with more dots goes first: " + other.items().getStackInSlot(0) + ", " + chamber.items().getStackInSlot(0));
        });
    }

    /** The least health of a list, as redstone. */
    private static ChalkDrawing listed(Sign who) {
        Spot start = new Spot(0.0D, -4.0D);
        Spot middle = new Spot(1.0D, -2.0D);
        ChalkDrawing drawing = circle(ChalkDrawing.EMPTY.line(start, Spot.CENTER, false).drawing(), middle, 1.0D);
        return put(put(put(put(put(drawing, start, sign(who)), Spot.CENTER, sign(Sign.SIGNAL)), middle, sign(Sign.LEAST)),
                new Spot(1.0D, -3.0D), sign(Sign.COIL)), new Spot(2.0D, -2.0D), sign(Sign.GAP));
    }

    /** A name needs no wire. It says how much an errand carries, and with 0 the errand waits. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aNameRulesAnErrand(GameTestHelper helper) {
        far(helper, 11, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = network(level, center);
            BlockPos barrel = center.below();
            level.setBlockAndUpdate(barrel, Blocks.BARREL.defaultBlockState());
            put(level, barrel, Items.COBBLESTONE, 64);
            BlockPos chest = center.offset(5, 0, 0);
            level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
            BlockPos furnace = center.offset(-5, 0, 0);
            level.setBlockAndUpdate(furnace, Blocks.FURNACE.defaultBlockState());
            Spot third = corner(3, 2);
            ChalkDrawing ruled = figure(3, matter("minecraft:cobblestone"), sign(Sign.HERE), sign(Sign.TIME))
                    .figure(new Shape(5, 2), third, third.at(0.5D, 0.0D), false, ChalkColor.WHITE).drawing();
            RitualSheetBlockEntity carries = sheet(level, chest, Direction.UP, ruled);
            RitualSheetBlockEntity inner = sheet(level, chest, Direction.SOUTH, inner());
            ServerPlayer player = RitualGameTests.player(helper, center);
            player.getAbilities().instabuild = true;
            helper.assertTrue(anchor.execute(level, player).success(), "the center must light");
            beats(level, anchor, 1);
            helper.assertTrue(report(level, carries) == State.NO_VALUE, "nobody says that name: " + report(level, carries));
            helper.assertTrue(report(level, inner) == State.HELD, "no torch, no cobblestone: " + report(level, inner));

            ChalkDrawing works = put(figure(5, sign(Sign.ANYTHING), sign(Sign.WORKING)), Spot.CENTER, sign(Sign.TIME))
                    .figure(new Shape(5, 2), Spot.CENTER, Spot.CENTER.at(0.5D, 0.0D), false, ChalkColor.WHITE).drawing();
            RitualSheetBlockEntity sees = sheet(level, furnace, Direction.UP, works);
            helper.assertTrue(sees.errand().isPresent(), "the count must read");
            beats(level, anchor, 1);
            helper.assertTrue(report(level, sees) == State.VALUE && report(level, carries) == State.HELD, "the furnace is cold: " + report(level, carries));
            helper.assertTrue(leads(RitualLinks.of(player, carries), Role.SOURCE).equals(List.of(sees.getBlockPos())) && RitualLinks.of(player, carries).stream()
                    .filter(link -> link.role() == Role.SOURCE).allMatch(link -> link.corner().orElseThrow().same(third)), "the corner with the name leads to who says it");
            helper.assertTrue(leads(RitualLinks.of(player, sees), Role.READER).equals(List.of(carries.getBlockPos())), "and back: " + RitualLinks.of(player, sees));
            level.setBlockAndUpdate(furnace, level.getBlockState(furnace).setValue(BlockStateProperties.LIT, true));
            beats(level, anchor, 1);
            helper.assertTrue(count(level, chest, Items.COBBLESTONE) == 64, "at 8 it carries a stack: " + count(level, chest, Items.COBBLESTONE));

            put(level, barrel, Items.COBBLESTONE, 64);
            level.setBlockAndUpdate(furnace, level.getBlockState(furnace).setValue(BlockStateProperties.LIT, false));
            put(level, chest, Items.TORCH, 16);
            beats(level, anchor, 1);
            helper.assertTrue(count(level, chest, Items.COBBLESTONE) == 64 + 32, "the figure inside says 4 of 8: " + count(level, chest, Items.COBBLESTONE));

            BlockPos wall = center.offset(5, 1, 3);
            level.setBlockAndUpdate(wall, ModBlocks.NETWORK_BOARD.get().defaultBlockState());
            open(level, player, wall);
            helper.assertTrue(player.containerMenu instanceof NetworkBoardMenu, "the board opens with counts on it");
            player.containerMenu.broadcastChanges();
            ((NetworkBoardMenu) player.containerMenu).ask(Request.SWITCH, ItemStack.EMPTY, sees.getBlockPos(), 0);
            beats(level, anchor, 1);
            helper.assertTrue(report(level, sees) == State.OFF && report(level, carries) == State.NO_VALUE, "a count that is off gives no value: " + report(level, carries));
            player.closeContainer();
        });
    }

    /** Logs become planks and planks become sticks, each only up to its goal. An order asks for more, once. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aTableMakesWhatIsMissing(GameTestHelper helper) {
        far(helper, 12, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = paid(level, center);
            BlockPos barrel = center.below();
            put(level, barrel, Items.OAK_LOG, 3);
            ItemStack named = new ItemStack(Items.IRON_INGOT);
            named.set(DataComponents.CUSTOM_NAME, Component.literal("Euclid"));
            ((Container) level.getBlockEntity(barrel)).setItem(20, named);
            BlockPos table = center.offset(5, 0, 0);
            level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
            RitualSheetBlockEntity planks = sheet(level, table, Direction.UP, makes("minecraft:oak_planks", null, 1));
            RitualSheetBlockEntity sticks = sheet(level, table, Direction.EAST, makes("minecraft:stick", null, 1));
            RitualSheetBlockEntity nuggets = sheet(level, table, Direction.SOUTH, makes("minecraft:iron_nugget", null, 1));
            RitualSheetBlockEntity bedrock = sheet(level, table, Direction.NORTH, makes("minecraft:bedrock", null, 1));
            RitualSheetBlockEntity alone = sheet(level, center.offset(-5, 0, 0), Direction.UP, makes("minecraft:oak_planks", null, 1));
            anchor.execute(level);
            beats(level, anchor, 4);
            helper.assertTrue(count(level, barrel, Items.OAK_LOG) == 0 && count(level, barrel, Items.OAK_PLANKS) == 8 && count(level, barrel, Items.STICK) == 8,
                    "eight of each: " + count(level, barrel, Items.OAK_PLANKS) + ", " + count(level, barrel, Items.STICK));
            Effect effect = RitualEffects.of(level, planks);
            helper.assertTrue(effect.act() == Effect.Act.MAKE && effect.sites().size() == 2 && effect.note().isEmpty()
                    && effect.trips().stream().anyMatch(trip -> !trip.back() && trip.from().equals(barrel) && trip.to().equals(table) && trip.what().matter().endsWith("_log"))
                    && effect.trips().stream().anyMatch(trip -> trip.back() && trip.to().equals(barrel) && trip.what().matter().equals("minecraft:oak_planks")), "logs in, planks out: " + effect);
            helper.assertTrue(RitualEffects.of(level, alone).note().isPresent() && RitualEffects.of(level, alone).sites().isEmpty(), "without a table it says why");
            helper.assertTrue(report(level, planks) == State.ENOUGH && report(level, sticks) == State.ENOUGH, "and then it stops: " + report(level, planks));
            helper.assertTrue(report(level, nuggets) == State.MISSING && count(level, barrel, Items.IRON_INGOT) == 1, "an item with a name is not used up");
            helper.assertTrue(report(level, bedrock) == State.NO_RECIPE && report(level, alone) == State.NO_BENCH, "each one says what is wrong: " + report(level, alone));
            helper.assertTrue(anchor.center().credit() == 512 - 2 * (2 + 8 + 4 + 8 + 1 + 4), "what goes in and what comes out is paid: " + anchor.center().credit());

            anchor.center().order(planks.getBlockPos(), 0, 8);
            anchor.center().order(BlockPos.ZERO, 0, 8);
            beats(level, anchor, 1);
            helper.assertTrue(report(level, planks) == State.MISSING, "there are no logs for the order: " + report(level, planks));
            helper.assertTrue(NetworkWords.report(level, planks.getBlockPos(), 0, planks.errand().orElseThrow()).matter().equals("#minecraft:oak_logs"), "and it says so");
            helper.assertTrue(RitualGameTests.reloaded(level, anchor).center().ordered(planks.getBlockPos(), 0) == 8, "loading the world again keeps the order");
            put(level, barrel, Items.OAK_LOG, 5);
            beats(level, anchor, 4);
            helper.assertTrue(count(level, barrel, Items.OAK_PLANKS) == 16 && count(level, barrel, Items.OAK_LOG) == 3 && anchor.center().ordered(planks.getBlockPos(), 0) == 0,
                    "eight more, once: " + count(level, barrel, Items.OAK_PLANKS));
        });
    }

    /** Eight ingots of an alloy are its materials again, and one part of eight is dregs. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aDiscTakesAnAlloyApart(GameTestHelper helper) {
        far(helper, 55, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = paid(level, center);
            ((RemainderCisternBlockEntity) level.getBlockEntity(center.below(2))).add(40);
            BlockPos barrel = center.below();
            RuneAnchorBlockEntity disc = floor(level, center.offset(0, 0, 6), disc(matter("mathmod:alloy_ingot"), 4));
            AlloyDisc mixed = AlloyDisc.of(Lessons.of("alloy").steps().getLast().after()).orElseThrow();
            ((Container) level.getBlockEntity(barrel)).setItem(5, GreatMelter.ingot(AlloyContent.of(mixed, Sheets.mix(mixed).mixture().orElseThrow(), true)).copyWithCount(8));
            put(level, barrel, Items.COAL, 1);
            anchor.execute(level);
            beats(level, anchor, Ranges.DISC_SECONDS.count());
            helper.assertTrue(count(level, barrel, Items.IRON_INGOT) + count(level, barrel, Items.AMETHYST_SHARD) == 7 && count(level, barrel, ModItems.DREGS.get()) == 1
                    && count(level, barrel, ModItems.ALLOY_INGOT.get()) == 0, "seven parts come back: " + count(level, barrel, Items.IRON_INGOT) + ", " + count(level, barrel, Items.AMETHYST_SHARD) + ", " + state(disc));
        });
    }

    /** Eight raw irons become 16 ingots by themselves, and what was taken away stays as dregs. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aDiscPurifiesRawMatter(GameTestHelper helper) {
        far(helper, 48, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = paid(level, center);
            RemainderCisternBlockEntity cistern = (RemainderCisternBlockEntity) level.getBlockEntity(center.below(2));
            BlockPos barrel = center.below();
            RuneAnchorBlockEntity disc = floor(level, center.offset(0, 0, 6), disc(matter("minecraft:raw_iron"), 4));
            anchor.execute(level);
            int batch = Ranges.DISC_SECONDS.count();
            beats(level, anchor, batch);
            helper.assertTrue(state(disc) == State.MISSING, "there is no iron: " + state(disc));
            put(level, barrel, Items.RAW_IRON, 7);
            beats(level, anchor, batch);
            helper.assertTrue(state(disc) == State.TOO_FEW, "7 are no batch: " + state(disc));
            put(level, barrel, Items.RAW_IRON, 9);
            beats(level, anchor, batch);
            helper.assertTrue(state(disc) == State.NO_ORDER, "it takes 16 at once: " + state(disc));
            cistern.add(20);
            int before = cistern.amount();
            beats(level, anchor, batch);
            helper.assertTrue(state(disc) == State.NO_HEAT && cistern.amount() == before && count(level, barrel, Items.RAW_IRON) == 16, "without heat nothing is spent: " + state(disc));
            put(level, barrel, Items.COAL, 1);
            beats(level, anchor, batch);
            helper.assertTrue(count(level, barrel, Items.IRON_INGOT) == 16 && count(level, barrel, Items.RAW_IRON) == 8 && count(level, barrel, Items.COAL) == 0
                    && count(level, barrel, ModItems.DREGS.get()) == 1, "8 become 16: " + count(level, barrel, Items.IRON_INGOT) + ", " + state(disc));
            helper.assertTrue(cistern.amount() == before - 16, "four eighths cost 16: " + (before - cistern.amount()));
            Effect effect = RitualEffects.of(RitualGameTests.player(helper, center), disc);
            helper.assertTrue(effect.act() == Effect.Act.MAKE && effect.trips().stream().anyMatch(trip -> trip.back() && trip.what().matter().equals("minecraft:iron_ingot")), "its screen shows it: " + effect);

            cistern.add(100);
            put(level, barrel, Items.CHARCOAL, 3);
            Container store = (Container) level.getBlockEntity(barrel);
            for (int slot = 0; slot < store.getContainerSize(); slot++) {
                if (store.getItem(slot).isEmpty()) {
                    store.setItem(slot, new ItemStack(Items.DIRT, 64));
                }
            }
            store.setItem(store.getContainerSize() - 1, new ItemStack(Items.IRON_INGOT, 64));
            for (int slot = 0; slot < store.getContainerSize(); slot++) {
                if (store.getItem(slot).is(ModItems.DREGS.get())) {
                    store.setItem(slot, new ItemStack(Items.DIRT, 64));
                }
            }
            beats(level, anchor, batch);
            helper.assertTrue(state(disc) == State.NO_ROOM && count(level, barrel, Items.RAW_IRON) == 8, "without room for the dregs it waits: " + state(disc));

            floor(level, center.offset(0, 0, 6), disc(matter("minecraft:raw_iron"), 5));
            beats(level, anchor, batch);
            helper.assertTrue(state(disc(level, center)) == State.TOO_PURE, "five eighths are too many here: " + state(disc(level, center)));
            store.clearContent();
            put(level, barrel, Items.IRON_INGOT, 16);
            put(level, barrel, Items.RAW_GOLD, 8);
            put(level, barrel, Items.RAW_COPPER, 7);
            put(level, barrel, Items.COAL, 1);
            floor(level, center.offset(0, 0, 6), disc(matter("minecraft:iron_ingot"), 1));
            beats(level, anchor, batch);
            helper.assertTrue(state(disc(level, center)) == State.NOT_RAW, "an ingot went through a furnace: " + state(disc(level, center)));
            floor(level, center.offset(0, 0, 6), disc(matter("#c:raw_materials"), 1));
            beats(level, anchor, batch);
            helper.assertTrue(count(level, barrel, Items.GOLD_INGOT) == 10 && count(level, barrel, Items.RAW_COPPER) == 7, "a group takes the kind that there is enough of: " + count(level, barrel, Items.GOLD_INGOT));
        });
    }

    /** A chest with one kind of thing is 0, and a mixture says how much of one it is. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void entropyIsMeasured(GameTestHelper helper) {
        far(helper, 49, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = paid(level, center);
            BlockPos barrel = center.below();
            RuneAnchorBlockEntity measure = floor(level, center.offset(0, 0, 6), put(figure(5, sign(Sign.ANYTHING), sign(Sign.ENTROPY), sign(Sign.NETWORK)), Spot.CENTER, sign(Sign.SIGNAL)));
            anchor.execute(level);
            Map<Item, Integer> steps = new LinkedHashMap<>();
            steps.put(Items.COBBLESTONE, 0);
            steps.put(Items.IRON_INGOT, 2);
            steps.put(Items.DIRT, 4);
            steps.put(Items.COAL, 5);
            steps.forEach((item, value) -> {
                put(level, barrel, item, 32);
                beats(level, anchor, 1);
                ErrandReport report = NetworkWords.report(level, measure.getBlockPos(), 0, measure.network().errands().getFirst());
                helper.assertTrue(report.state() == State.VALUE && report.number() == value, item + " makes it " + value + ": " + report);
            });
        });
    }

    /** Copper oxidizes, bricks crack, and beside water they grow moss. Other blocks take no dregs. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void dregsAgeWhatTheyTouch(GameTestHelper helper) {
        far(helper, 50, center -> {
            ServerLevel level = helper.getLevel();
            ServerPlayer player = RitualGameTests.player(helper, center);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DREGS.get(), 8));
            Map<Block, Block> ages = Map.of(Blocks.COPPER_BLOCK, Blocks.EXPOSED_COPPER, Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.DIAMOND_BLOCK, Blocks.DIAMOND_BLOCK, Blocks.COBBLESTONE, Blocks.COBBLESTONE);
            ages.forEach((young, old) -> {
                level.setBlockAndUpdate(center, young.defaultBlockState());
                use(player, center, Direction.UP);
                helper.assertTrue(level.getBlockState(center).is(old), young + " becomes " + level.getBlockState(center));
            });
            helper.assertTrue(player.getMainHandItem().getCount() == 6, "only what aged costs one: " + player.getMainHandItem());
            level.setBlockAndUpdate(center.east(), Blocks.WATER.defaultBlockState());
            level.setBlockAndUpdate(center, Blocks.STONE_BRICKS.defaultBlockState());
            use(player, center, Direction.UP);
            helper.assertTrue(level.getBlockState(center).is(Blocks.MOSSY_STONE_BRICKS), "wet bricks grow moss: " + level.getBlockState(center));
            level.setBlockAndUpdate(center.east(), Blocks.AIR.defaultBlockState());
        });
    }

    /** Buckets come back from a cake. Without room for what is made, nothing is taken. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void whatIsMadeIsNeverLost(GameTestHelper helper) {
        far(helper, 13, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = paid(level, center);
            BlockPos barrel = center.below();
            put(level, barrel, Items.WHEAT, 3);
            put(level, barrel, Items.SUGAR, 2);
            put(level, barrel, Items.EGG, 1);
            for (int i = 0; i < 3; i++) {
                put(level, barrel, Items.MILK_BUCKET, 1);
            }
            for (int slot = 6; slot < 27; slot++) {
                put(level, barrel, Items.DIRT, 64);
            }
            BlockPos table = center.offset(5, 0, 0);
            level.setBlockAndUpdate(table, Blocks.CRAFTING_TABLE.defaultBlockState());
            RitualSheetBlockEntity cake = sheet(level, table, Direction.UP, makes("minecraft:cake", null, 1));
            anchor.execute(level);
            beats(level, anchor, 2);
            helper.assertTrue(report(level, cake) == State.NO_ROOM && count(level, barrel, Items.WHEAT) == 3, "a full store takes no cake: " + report(level, cake));
            for (int slot = 25; slot < 27; slot++) {
                ((Container) level.getBlockEntity(barrel)).setItem(slot, ItemStack.EMPTY);
            }
            beats(level, anchor, 2);
            helper.assertTrue(count(level, barrel, Items.CAKE) == 1 && count(level, barrel, Items.BUCKET) == 3 && count(level, barrel, Items.MILK_BUCKET) == 0
                    && count(level, barrel, Items.EGG) == 0, "one cake and three buckets: " + count(level, barrel, Items.BUCKET));
        });
    }

    /** A furnace gets only what the goal still needs. Another machine works once the figure says what goes in. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aMachineGetsWhatItNeeds(GameTestHelper helper) {
        far(helper, 14, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = paid(level, center);
            BlockPos barrel = center.below();
            put(level, barrel, Items.RAW_IRON, 40);
            put(level, barrel, Items.WHEAT, 40);
            BlockPos furnace = center.offset(5, 0, 0);
            level.setBlockAndUpdate(furnace, Blocks.FURNACE.defaultBlockState());
            RitualSheetBlockEntity ingots = sheet(level, furnace, Direction.EAST, makes("minecraft:iron_ingot", null, 1));
            // A barrel stands for a machine of another mod.
            BlockPos machine = center.offset(-5, 0, 0);
            level.setBlockAndUpdate(machine, Blocks.BARREL.defaultBlockState());
            RitualSheetBlockEntity bread = sheet(level, machine, Direction.WEST, makes("minecraft:bread", "minecraft:wheat", 1));
            // On the floor, the table beside the Anchor makes it, for half of the price.
            put(level, barrel, Items.GOLD_NUGGET, 12);
            RuneAnchorBlockEntity gold = floor(level, center.offset(0, 0, 6), makes("minecraft:gold_ingot", null, 1));
            level.setBlockAndUpdate(center.offset(0, 1, 6), Blocks.CRAFTING_TABLE.defaultBlockState());
            RitualSheetBlockEntity unsaid = sheet(level, machine, Direction.UP, makes("minecraft:bread", null, 1));
            anchor.execute(level);
            beats(level, anchor, 3);
            Container inside = (Container) level.getBlockEntity(furnace);
            helper.assertTrue(inside.getItem(0).is(Items.RAW_IRON) && inside.getItem(0).getCount() == 8, "ore for eight ingots, and no more: " + inside.getItem(0));
            helper.assertTrue(report(level, ingots) == State.NO_FUEL, "it does not burn: " + report(level, ingots));
            helper.assertTrue(count(level, machine, Items.WHEAT) == 32 && report(level, bread) == State.MAKING, "half of a stack to work with: " + count(level, machine, Items.WHEAT));
            helper.assertTrue(count(level, barrel, Items.GOLD_INGOT) == 1 && count(level, barrel, Items.GOLD_NUGGET) == 3 && state(gold) == State.MISSING,
                    "one ingot out of twelve nuggets: " + state(gold));
            helper.assertTrue(report(level, unsaid) == State.NO_SOURCE, "nobody said what goes in: " + report(level, unsaid));

            inside.setItem(1, new ItemStack(Items.COAL, 4));
            inside.setItem(0, new ItemStack(Items.RAW_IRON, 5));
            inside.setItem(2, new ItemStack(Items.IRON_INGOT, 3));
            put(level, machine, Items.BREAD, 9);
            beats(level, anchor, 1);
            helper.assertTrue(report(level, ingots) == State.MADE && count(level, barrel, Items.IRON_INGOT) == 3, "what is ready comes out: " + report(level, ingots));
            helper.assertTrue(count(level, barrel, Items.BREAD) == 9 && count(level, machine, Items.BREAD) == 0, "also out of the other machine");
            beats(level, anchor, 1);
            helper.assertTrue(report(level, ingots) == State.MAKING && inside.getItem(0).getCount() == 5, "five more are on their way: " + inside.getItem(0));
            inside.setItem(0, ItemStack.EMPTY);
            ((Container) level.getBlockEntity(machine)).clearContent();
            ((Container) level.getBlockEntity(barrel)).clearContent();
            beats(level, anchor, 2);
            helper.assertTrue(report(level, ingots) == State.NO_INPUT, "no ore of any kind: " + report(level, ingots));
            put(level, barrel, Items.IRON_INGOT, 8);
            put(level, barrel, Items.BREAD, 8);
            put(level, barrel, Items.WHEAT, 8);
            beats(level, anchor, 2);
            helper.assertTrue(report(level, ingots) == State.ENOUGH && inside.getItem(0).isEmpty() && count(level, machine, Items.WHEAT) == 0, "with enough, nothing goes in");
            inside.setItem(0, new ItemStack(Items.SAND, 2));
            beats(level, anchor, 1);
            helper.assertTrue(report(level, ingots) == State.BUSY && inside.getItem(0).is(Items.SAND), "the sand of someone else stays: " + report(level, ingots));
        });
    }

    /** Liquids and Remainder go from vessel to vessel, and are paid by what they weigh. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void whatHasNoPiecesIsCarried(GameTestHelper helper) {
        far(helper, 15, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = paid(level, center);
            BlockPos lava = center.offset(-5, 0, 0);
            level.setBlockAndUpdate(lava, Blocks.LAVA_CAULDRON.defaultBlockState());
            BlockPos tank = center.offset(5, 0, 0);
            level.setBlockAndUpdate(tank, Blocks.CAULDRON.defaultBlockState());
            sheet(level, tank, Direction.UP, figure(4, sign(Sign.ANYTHING), sign(Sign.NETWORK)));
            RitualSheetBlockEntity water = sheet(level, lava, Direction.UP, line(liquid("minecraft:water"), sign(Sign.NETWORK)));
            RitualSheetBlockEntity any = sheet(level, lava, Direction.WEST, line(sign(Sign.LIQUID), sign(Sign.NETWORK)));
            BlockPos cistern = center.offset(0, 0, 5);
            level.setBlockAndUpdate(cistern, ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            ((RemainderCisternBlockEntity) level.getBlockEntity(cistern)).add(20);
            BlockPos kept = center.offset(0, 0, -5);
            level.setBlockAndUpdate(kept, ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
            sheet(level, kept, Direction.UP, figure(4, sign(Sign.ANYTHING), sign(Sign.NETWORK)));
            RitualSheetBlockEntity remainder = sheet(level, cistern, Direction.UP,
                    figure(3, sign(Sign.REMAINDER), sign(Sign.NETWORK), new Mark(Spot.CENTER, Sign.AMOUNT, 1)));
            RitualSheetBlockEntity spark = sheet(level, cistern, Direction.EAST, line(sign(Sign.SPARK), sign(Sign.NETWORK)));
            anchor.execute(level);
            beats(level, anchor, 1);
            helper.assertTrue(level.getBlockState(lava).is(Blocks.CAULDRON) && level.getBlockState(tank).is(Blocks.LAVA_CAULDRON), "the lava must change its cauldron");
            helper.assertTrue(report(level, water) == State.NOTHING_HERE && report(level, any) == State.CARRIED, "only what is named: " + report(level, water));
            helper.assertTrue(((RemainderCisternBlockEntity) level.getBlockEntity(cistern)).amount() == 12
                    && ((RemainderCisternBlockEntity) level.getBlockEntity(kept)).amount() == 8, "an eighth of a stack of Remainder: " + report(level, remainder));
            helper.assertTrue(report(level, spark) == State.NO_INVENTORY, "a Cistern holds no energy: " + report(level, spark));
            helper.assertTrue(anchor.center().credit() == 512 - 2 * (8 + 8), "a bucket costs as much as 8 items: " + anchor.center().credit());
            level.setBlockAndUpdate(lava, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
            beats(level, anchor, 1);
            helper.assertTrue(report(level, water) == State.NO_ROOM && level.getBlockState(lava).is(Blocks.WATER_CAULDRON), "water does not go onto lava: " + report(level, water));
        });
    }

    /** No block of the game holds energy, so two batteries stand for those of other mods. */
    @GameTest(template = "empty")
    public static void energyGoesAsFarAsItIsPaid(GameTestHelper helper) {
        EnergyStorage from = new EnergyStorage(100_000, 100_000, 100_000, 90_000);
        EnergyStorage to = new EnergyStorage(50_000);
        List<Vessel> source = List.of(new Vessel.Battery(from));
        List<Vessel> target = List.of(new Vessel.Battery(to));
        helper.assertTrue(Pourer.carry(source, target, kind -> true, 64_000, amount -> Math.min(amount, 8_000)).moved() == 8_000, "no more than was paid");
        helper.assertTrue(Pourer.carry(source, target, kind -> true, 64_000, amount -> amount).moved() == 42_000, "no more than fits");
        helper.assertTrue(from.getEnergyStored() == 40_000 && to.getEnergyStored() == 50_000, "and nothing is lost: " + from.getEnergyStored());
        Carrier.Load full = Pourer.carry(source, target, kind -> true, 64_000, amount -> amount);
        helper.assertTrue(full.moved() == 0 && full.found() && !full.fits(), "a full battery waits");
        helper.succeed();
    }

    /** The symbol in the middle makes an errand slower or faster, and haste costs twice as much. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theMiddleRulesTheFlow(GameTestHelper helper) {
        far(helper, 16, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = paid(level, center);
            BlockPos barrel = center.below();
            for (int i = 0; i < 12; i++) {
                put(level, barrel, Items.COBBLESTONE, 64);
            }
            BlockPos fast = center.offset(5, 0, 0);
            BlockPos slow = center.offset(-5, 0, 0);
            BlockPos ruled = center.offset(0, 0, 5);
            for (BlockPos pos : List.of(fast, slow, ruled)) {
                level.setBlockAndUpdate(pos, Blocks.BARREL.defaultBlockState());
            }
            ChalkDrawing carries = line(matter("minecraft:cobblestone"), sign(Sign.HERE));
            sheet(level, slow, Direction.UP, put(carries, Spot.CENTER, new Mark(Spot.CENTER, Sign.TIME, 2)));
            RitualSheetBlockEntity named = sheet(level, ruled, Direction.UP, put(carries, Spot.CENTER, sign(Sign.TIME))
                    .figure(new Shape(5, 2), Spot.CENTER, Spot.CENTER.at(0.5D, 0.0D), false, ChalkColor.WHITE).drawing());
            anchor.execute(level);
            beats(level, anchor, 4);
            helper.assertTrue(count(level, slow, Items.COBBLESTONE) == 128, "every second beat: " + count(level, slow, Items.COBBLESTONE));
            helper.assertTrue(report(level, named) == State.NO_VALUE && count(level, ruled, Items.COBBLESTONE) == 0, "nobody says that name");
            int credit = anchor.center().credit();
            level.setBlockAndUpdate(slow.above(), Blocks.AIR.defaultBlockState());
            ((RemainderCisternBlockEntity) level.getBlockEntity(center.below(2))).add(4);
            sheet(level, fast, Direction.UP, put(carries, Spot.CENTER, new Mark(Spot.CENTER, Sign.IMPULSE, 3)));
            beats(level, anchor, 1);
            helper.assertTrue(count(level, fast, Items.COBBLESTONE) == 192, "three times in one beat: " + count(level, fast, Items.COBBLESTONE));
            int paid = credit - anchor.center().credit();
            helper.assertTrue(Math.floorMod(paid, 512) == 192 * 4 % 512, "at twice the price of a sheet: " + paid);
        });
    }

    /** The network gives redstone, opens and tunes blocks, reads them, and writes on signs. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void blocksAreReadAndChanged(GameTestHelper helper) {
        far(helper, 17, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = paid(level, center);
            put(level, center.below(), Items.WHEAT, 64);
            BlockPos stone = center.offset(5, 0, 0);
            Mark half = new Mark(Spot.CENTER, Sign.AMOUNT, 4);
            RitualSheetBlockEntity signal = sheet(level, stone, Direction.UP, figure(3, sign(Sign.SIGNAL), sign(Sign.HERE), half));
            BlockPos lamp = stone.north();
            level.setBlockAndUpdate(lamp, Blocks.REDSTONE_LAMP.defaultBlockState());
            BlockPos note = center.offset(-5, 0, 0);
            level.setBlockAndUpdate(note, Blocks.NOTE_BLOCK.defaultBlockState());
            RitualSheetBlockEntity tunes = sheet(level, note, Direction.UP, figure(3, sign(Sign.WORKING), sign(Sign.HERE), half));
            BlockPos trapdoor = center.offset(1, 0, 6);
            level.setBlockAndUpdate(trapdoor, Blocks.IRON_TRAPDOOR.defaultBlockState());
            RuneAnchorBlockEntity opens = floor(level, center.offset(0, 0, 6), line(sign(Sign.WORKING), sign(Sign.HERE)));
            RitualSheetBlockEntity stubborn = sheet(level, stone, Direction.SOUTH, line(sign(Sign.WORKING), sign(Sign.HERE)));
            BlockPos sign = center.offset(0, 0, -5);
            level.setBlockAndUpdate(sign.below(), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(sign, Blocks.OAK_SIGN.defaultBlockState());
            sheet(level, sign, Direction.UP, put(figure(5, matter("minecraft:wheat"), null, null, new Mark(Spot.CENTER, Sign.COUNT, 2)), Spot.CENTER, sign(Sign.NOTE)));
            anchor.execute(level);
            beats(level, anchor, 1);
            helper.assertTrue(signal.signalPower() == 8 && report(level, signal) == State.VALUE, "4 of 8 is 8 of 15: " + signal.signalPower());
            for (Errand errand : List.of(signal.errand().orElseThrow(), tunes.errand().orElseThrow(), stubborn.errand().orElseThrow())) {
                helper.assertTrue(!NetworkWords.errand(errand).getString().isEmpty() && !NetworkWords.brief(errand).getString().isEmpty(), "it can be read");
            }
            helper.assertTrue(level.getBlockState(lamp).getValue(BlockStateProperties.LIT), "the block under the sheet passes it on, as with a button");
            helper.assertTrue(level.getBlockState(note).getValue(BlockStateProperties.NOTE) == 12 && report(level, tunes) == State.VALUE, "4 of 8 is an octave");
            helper.assertTrue(level.getBlockState(trapdoor).getValue(BlockStateProperties.OPEN) && state(opens) == State.VALUE, "the iron trapdoor opens: " + state(opens));
            helper.assertTrue(report(level, stubborn) == State.NO_STATE, "stone does nothing: " + report(level, stubborn));
            SignText text = ((SignBlockEntity) level.getBlockEntity(sign)).getText(true);
            helper.assertTrue(text.getMessage(0, false).getString().equals(Items.WHEAT.getDescription().getString()) && text.getMessage(1, false).getString().contains("64"),
                    "the sign says what and how many: " + text.getMessage(0, false).getString() + ", " + text.getMessage(1, false).getString());
            helper.assertTrue(anchor.center().credit() == 0 && ((RemainderCisternBlockEntity) level.getBlockEntity(center.below(2))).amount() == 1, "words are free");
        });
    }

    /** Coal becomes energy beside ice, a line takes it to a machine, and without the ice the same coal gives less. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void anEngineLivesOnTheCold(GameTestHelper helper) {
        far(helper, 51, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = paid(level, center);
            ((RemainderCisternBlockEntity) level.getBlockEntity(center.below(2))).add(40);
            put(level, center.below(), Items.COAL, 10);
            BlockPos floor = center.offset(0, 0, 6);
            level.setBlockAndUpdate(floor.east(), Blocks.BLUE_ICE.defaultBlockState());
            RuneAnchorBlockEntity engine = floor(level, floor, engine(matter("minecraft:coal")));
            anchor.execute(level);
            beats(level, anchor, 1);
            helper.assertTrue(state(engine) == State.NO_BATTERY && count(level, center.below(), Items.COAL) == 10, "nothing burns without a place for it: " + state(engine));

            IEnergyStorage battery = battery(level, center.offset(-5, 0, 0));
            sheet(level, center.offset(-5, 0, 0), Direction.UP, figure(4, sign(Sign.ANYTHING), sign(Sign.NETWORK)));
            beats(level, anchor, 1);
            helper.assertTrue(state(engine) == State.POWERED && battery.getEnergyStored() == 64_000 && count(level, center.below(), Items.COAL) == 8,
                    "a stack a second, for two coals: " + state(engine) + ", " + battery.getEnergyStored() + ", " + count(level, center.below(), Items.COAL));
            beats(level, anchor, 1);
            helper.assertTrue(battery.getEnergyStored() == 128_000 && count(level, center.below(), Items.COAL) == 7, "what the second coal had left is not lost: " + count(level, center.below(), Items.COAL));

            BlockPos machine = center.offset(5, 0, 0);
            IEnergyStorage fed = battery(level, machine);
            sheet(level, machine, Direction.UP, line(sign(Sign.SPARK), sign(Sign.HERE)));
            beats(level, anchor, 1);
            helper.assertTrue(fed.getEnergyStored() > 0, "a machine outside of the store is fed: " + fed.getEnergyStored());
            helper.assertTrue(!NetworkWords.errand(engine.network().errands().getFirst()).getString().contains("errand.mathmod"), "it can be read");
            Trial cold = Experiments.of(level, engine).orElseThrow();

            level.setBlockAndUpdate(floor.east(), Blocks.AIR.defaultBlockState());
            helper.assertTrue(HeatEngine.cold(level, floor) == 4, "the ice melted, and only the air is left");
            Trial warm = Experiments.of(level, engine).orElseThrow();
            helper.assertTrue(warm.changed(cold).filter("fall_heat"::equals).isPresent() && !warm.seen().get("free").equals(cold.seen().get("free")), "the ice is all that changed: " + cold + ", " + warm);
            put(level, center.below(), Items.DIRT, 5);
            engine.setDrawing(engine(matter("minecraft:dirt")));
            beats(level, anchor, 2);
            helper.assertTrue(state(engine) == State.NOT_FUEL && count(level, center.below(), Items.DIRT) == 5, "dirt does not burn: " + state(engine));

            battery.extractEnergy(1_000_000, false);
            RemainderCisternBlockEntity cistern = (RemainderCisternBlockEntity) level.getBlockEntity(center.below(2));
            int remainder = cistern.amount();
            engine.setDrawing(engine(sign(Sign.REMAINDER)));
            beats(level, anchor, 1);
            helper.assertTrue(state(engine) == State.POWERED && cistern.amount() < remainder, "Remainder burns too: " + state(engine));
        });
    }

    /** Blocks fall down a shaft to the next Anchor, and come back worn. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void anEngineLivesOnHeight(GameTestHelper helper) {
        far(helper, 58, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = paid(level, center);
            ((RemainderCisternBlockEntity) level.getBlockEntity(center.below(2))).add(40);
            put(level, center.below(), Items.STONE, 10);
            BlockPos floor = center.offset(0, 0, 6);
            RuneAnchorBlockEntity engine = floor(level, floor, engine(block("minecraft:stone")));
            helper.assertTrue(engine.network().found() && engine.network().errands().getFirst().drops() && !engine.network().errands().getFirst().turns(), "it reads: " + engine.network());
            IEnergyStorage battery = battery(level, center.offset(-5, 0, 0));
            sheet(level, center.offset(-5, 0, 0), Direction.UP, figure(4, sign(Sign.ANYTHING), sign(Sign.NETWORK)));
            BlockPos lands = floor.below(5);
            BlockPos.betweenClosed(lands, floor.below()).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
            anchor.execute(level);
            level.setBlockAndUpdate(lands.above(2), Blocks.DIRT.defaultBlockState());
            beats(level, anchor, 1);
            helper.assertTrue(state(engine) == State.IN_THE_WAY, "a full shaft: " + state(engine));
            level.setBlockAndUpdate(lands.above(2), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(lands, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            beats(level, anchor, 1);
            int each = HeightEngine.energy(Blocks.STONE, 5);
            helper.assertTrue(state(engine) == State.POWERED && battery.getEnergyStored() == 10 * each && each > 0, "each stone gives its weight times 5: " + state(engine) + ", " + battery.getEnergyStored() + ", " + each);
            helper.assertTrue(count(level, center.below(), Items.STONE) == 0 && count(level, center.below(), Items.COBBLESTONE) == 10, "and comes back as cobblestone");
            beats(level, anchor, 1);
            helper.assertTrue(state(engine) == State.MISSING && battery.getEnergyStored() == 10 * each, "cobblestone was not named: " + state(engine));
            String told = String.join(" ", RuneAnchorBlock.describe(FakePlayerFactory.getMinecraft(level), engine).stream().map(Component::toString).toList());
            helper.assertTrue(told.contains("errand.mathmod.shaft'") && told.contains("errand.mathmod.height"), "the Anchor tells the count: " + told);
            level.setBlockAndUpdate(lands, Blocks.AIR.defaultBlockState());
            engine.setDrawing(engine(block("minecraft:sand")));
            put(level, center.below(), Items.SAND, 1);
            level.setBlockAndUpdate(lands, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
            beats(level, anchor, 1);
            helper.assertTrue(state(engine) == State.POWERED && count(level, center.below(), Items.SAND) == 0, "nothing is left of sand");
        });
    }

    /** Two nodes over an Anchor and four around it. */
    private static Runnable eightFaces(ServerLevel level, RuneAnchorBlockEntity anchor, Block block) {
        BlockPos pos = anchor.getBlockPos();
        List<Node> around = List.of(new Node(0, 6, -5), new Node(5, 6, 0), new Node(0, 6, 5), new Node(-5, 6, 0));
        List<Node> nodes = new ArrayList<>(around);
        nodes.addAll(List.of(new Node(0, 1, 0), new Node(0, 11, 0)));
        List<Node> bars = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            for (Node end : List.of(nodes.get(4), nodes.get(5), around.get((i + 1) % 4))) {
                bars.addAll(Node.between(around.get(i), end));
            }
        }
        nodes.forEach(node -> level.setBlockAndUpdate(SolidPieces.place(pos, node), block.defaultBlockState()));
        bars.forEach(node -> level.setBlockAndUpdate(SolidPieces.place(pos, node), ModBlocks.CHALK_BAR.get().defaultBlockState()));
        SolidPieces.fuse(level, anchor, SolidPieces.find(level, pos).form(), FakePlayerFactory.getMinecraft(level));
        return () -> {
            anchor.undoSolid();
            Stream.concat(nodes.stream(), bars.stream()).forEach(node -> level.setBlockAndUpdate(SolidPieces.place(pos, node), Blocks.AIR.defaultBlockState()));
        };
    }

    /** Under a solid of gems a block is undone into all of its energy, and the same energy with Remainder is that block again. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void matterIsEnergy(GameTestHelper helper) {
        far(helper, 60, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = paid(level, center);
            RemainderCisternBlockEntity cistern = (RemainderCisternBlockEntity) level.getBlockEntity(center.below(2));
            int form = MatterEngine.order(level, Blocks.STONE);
            int whole = MatterEngine.energy(Blocks.STONE);
            cistern.add(8);
            put(level, center.below(), Items.STONE, 1);
            RuneAnchorBlockEntity engine = floor(level, center.offset(0, 0, 6), engine(block("minecraft:stone")));
            IEnergyStorage battery = battery(level, center.offset(-5, 0, 0));
            sheet(level, center.offset(-5, 0, 0), Direction.UP, figure(4, sign(Sign.ANYTHING), sign(Sign.NETWORK)));
            Runnable gone = eightFaces(level, engine, Blocks.DIAMOND_BLOCK);
            helper.assertTrue(MatterEngine.holds(level, engine.getBlockPos()), "a closed solid of gems");
            anchor.execute(level);
            beats(level, anchor, 12);
            helper.assertTrue(battery.getEnergyStored() == whole && count(level, center.below(), Items.STONE) == 0 && count(level, center.below(), Items.COBBLESTONE) == 0,
                    "one stone is all of its energy: " + state(engine) + ", " + battery.getEnergyStored() + " of " + whole);

            engine.setDrawing(figure(6, matter("minecraft:stone"), null, sign(Sign.HERE), sign(Sign.SPARK), null, null));
            helper.assertTrue(engine.network().found() && engine.network().errands().getFirst().condenses(), "it reads: " + engine.network());
            cistern.take(cistern.amount());
            beats(level, anchor, 1);
            helper.assertTrue(state(engine) == State.GATHERING && count(level, center.below(), Items.STONE) == 0, "it takes some beats: " + state(engine));
            beats(level, anchor, 8);
            helper.assertTrue(state(engine) == State.NO_ORDER && battery.getEnergyStored() == 0, "energy has no form: " + state(engine) + ", " + battery.getEnergyStored());
            cistern.add(form + 1);
            beats(level, anchor, 1);
            helper.assertTrue(count(level, center.below(), Items.STONE) == 1 && cistern.amount() <= 1, "and then it is a stone: " + state(engine) + ", " + cistern.amount());
            beats(level, anchor, 2);
            helper.assertTrue(count(level, center.below(), Items.STONE) == 1 && battery.getEnergyStored() == 0, "nothing is left over: " + state(engine));
            String told = String.join(" ", RuneAnchorBlock.describe(FakePlayerFactory.getMinecraft(level), engine).stream().map(Component::toString).toList());
            helper.assertTrue(told.contains("errand.mathmod.matter.make"), "the Anchor tells the count: " + told);

            engine.setDrawing(figure(6, matter("minecraft:diamond_block"), null, sign(Sign.HERE), sign(Sign.SPARK), null, null));
            beats(level, anchor, 1);
            helper.assertTrue(state(engine) == State.NOT_LISTED, "nobody knows the order of this: " + state(engine));
            gone.run();
            beats(level, anchor, 1);
            helper.assertTrue(state(engine) == State.NO_PIECE, "and nothing holds it together now: " + state(engine));
        });
    }

    /** Whatever somebody makes of a block out of energy, it pays for less magic and gives no more energy than it took. */
    @GameTest(template = "empty")
    public static void noBlockGivesBackWhatItTook(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        StringBuilder all = new StringBuilder();
        int listed = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            int order = MatterEngine.order(level, block);
            if (order == 0) {
                continue;
            }
            listed++;
            Inventory held = new Inventory(level, block.asItem());
            all.append(BuiltInRegistries.BLOCK.getKey(block).getPath()).append(' ').append(order).append('/').append(held.points).append(' ');
            helper.assertTrue(order > held.points, block + " takes " + order + " and pays " + held.points);
            helper.assertTrue(held.energy <= MatterEngine.energy(block) + (double) order * Prices.ENGINE_REMAINDER.count(), block + " gives " + held.energy);
        }
        MathMod.LOGGER.info("Order of blocks out of energy: {}", all);
        helper.assertTrue(listed >= 10, "the list has blocks: " + listed);
        helper.succeed();
    }

    /** What one of a block becomes in the hands of somebody who tries each recipe of one item, again and again. */
    private static final class Inventory {
        private double points;
        private double energy;

        private Inventory(ServerLevel level, Item start) {
            Map<Item, Double> has = new HashMap<>(Map.of(start, 1.0D));
            for (int round = 0; round < 5; round++) {
                for (RecipeHolder<?> holder : level.getRecipeManager().getRecipes()) {
                    List<net.minecraft.world.item.crafting.Ingredient> takes = holder.value().isSpecial() ? List.of() : holder.value().getIngredients().stream().filter(one -> !one.isEmpty()).toList();
                    if (takes.isEmpty() || !List.of(RecipeType.CRAFTING, RecipeType.STONECUTTING, RecipeType.SMELTING, RecipeType.BLASTING).contains(holder.value().getType())) {
                        continue;
                    }
                    ItemStack made = holder.value().getResultItem(level.registryAccess());
                    for (Map.Entry<Item, Double> one : List.copyOf(has.entrySet())) {
                        if (takes.stream().allMatch(take -> take.test(new ItemStack(one.getKey())))) {
                            has.merge(made.getItem(), one.getValue() * made.getCount() / takes.size(), Math::max);
                        }
                    }
                }
            }
            has.forEach((item, many) -> {
                int worth = ProgramResources.materialsMatching(new ItemStack(item)).stream().mapToInt(material -> material.attributes().values().stream().mapToInt(Integer::intValue).sum()).max().orElse(0);
                points = Math.max(points, many * Math.max(worth, item == Items.AMETHYST_SHARD ? RemainderSettings.current().amethystPrice() : 0));
                energy = Math.max(energy, many * Math.max(new ItemStack(item).getBurnTime(RecipeType.SMELTING) * (double) Prices.ENGINE_PER_TICK.count(), item instanceof BlockItem block ? MatterEngine.energy(block.getBlock()) : 0));
            });
        }
    }

    /** With a line of heat an oven pays for the way up from the place to the fire, and never less than a quarter. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void anOvenTakesTheHeatOfThePlace(GameTestHelper helper) {
        far(helper, 59, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = paid(level, center);
            BlockPos floor = center.offset(0, 0, 6);
            ChalkDrawing plain = figure(4, sign(Sign.HEAT), sign(Sign.HERE)).circle(Spot.CENTER, new Spot(0.0D, -4.0D), false).drawing();
            Spot from = new Spot(4.0D, -4.0D);
            Spot to = new Spot(4.0D, 4.0D);
            ChalkDrawing lined = plain.line(from, to, false).drawing().mark(new Mark(from, Sign.HEAT, 0)).drawing().mark(new Mark(to, Sign.HEAT, 0)).drawing();
            RuneAnchorBlockEntity oven = floor(level, floor, lined);
            helper.assertTrue(oven.network().found() && oven.fallLine().isPresent(), "a line beside an oven: " + oven.network());
            anchor.execute(level);
            IEnergyStorage battery = battery(level, center.offset(-5, 0, 0));
            sheet(level, center.offset(-5, 0, 0), Direction.UP, figure(4, sign(Sign.ANYTHING), sign(Sign.NETWORK)));
            battery.receiveEnergy(512_000, false);
            BlockPos furnace = floor.east();
            BlockPos hot = floor.offset(4, 0, 5);
            // Common air has half of the heat, magma three quarters, and lava counts for no more.
            for (Map.Entry<Block, Integer> place : List.of(Map.entry(Blocks.AIR, 800), Map.entry(Blocks.MAGMA_BLOCK, 400), Map.entry(Blocks.LAVA, 400), Map.entry(Blocks.BLUE_ICE, 800))) {
                level.setBlockAndUpdate(hot, place.getKey().defaultBlockState());
                level.setBlockAndUpdate(furnace, Blocks.AIR.defaultBlockState());
                level.setBlockAndUpdate(furnace, Blocks.FURNACE.defaultBlockState());
                ((Container) level.getBlockEntity(furnace)).setItem(0, new ItemStack(Items.RAW_IRON, 8));
                int before = battery.getEnergyStored();
                beats(level, anchor, 1);
                helper.assertTrue(state(oven) == State.HEATING && before - battery.getEnergyStored() == place.getValue(), "40 ticks beside " + place.getKey() + ": " + state(oven) + ", " + (before - battery.getEnergyStored()));
                level.setBlockAndUpdate(hot, Blocks.AIR.defaultBlockState());
            }
            String told = String.join(" ", RuneAnchorBlock.describe(FakePlayerFactory.getMinecraft(level), oven).stream().map(Component::toString).toList());
            helper.assertTrue(told.contains("fall_oven"), "the Anchor tells it: " + told);
            Clearable.tryClear(level.getBlockEntity(furnace));
        });
    }

    /** What is cooked again after it fell never gives more energy than the cheapest oven takes for it. */
    @GameTest(template = "empty")
    public static void noRingGivesMoreThanItTakes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        double least = (Mark.MOST_DOTS - Ranges.HEAT_WARMEST.count()) / (double) Mark.MOST_DOTS;
        int rings = 0;
        for (RecipeHolder<SmeltingRecipe> recipe : level.getRecipeManager().getAllRecipesFor(RecipeType.SMELTING)) {
            if (!(recipe.value().getResultItem(level.registryAccess()).getItem() instanceof BlockItem made)) {
                continue;
            }
            double takes = recipe.value().getCookingTime() * Prices.HEAT_PER_TICK.count() * least;
            int gives = 0;
            for (Block block = made.getBlock(); block != null; block = HeightEngine.worn(block).orElse(null)) {
                if (recipe.value().getIngredients().getFirst().test(new ItemStack(block))) {
                    rings++;
                    helper.assertTrue(gives < takes, recipe.id() + " gives " + gives + " and takes " + takes);
                    break;
                }
                gives += HeightEngine.energy(block, Ranges.ENGINE_FALL.count());
            }
        }
        helper.assertTrue(rings >= 2, "stone and deepslate go round: " + rings);
        helper.succeed();
    }

    /** Furnaces cook without fuel, near and inside of a circle, and what is far away costs more or gets nothing. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void anOvenCooksWithEnergy(GameTestHelper helper) {
        far(helper, 52, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = paid(level, center);
            BlockPos floor = center.offset(0, 0, 6);
            RuneAnchorBlockEntity oven = floor(level, floor, figure(4, sign(Sign.HEAT), sign(Sign.HERE)));
            anchor.execute(level);
            beats(level, anchor, 1);
            helper.assertTrue(state(oven) == State.NO_FURNACE, "no furnace: " + state(oven));
            BlockPos near = floor.east();
            BlockPos away = floor.offset(-3, 0, 0);
            for (BlockPos pos : List.of(near, away)) {
                level.setBlockAndUpdate(pos, Blocks.FURNACE.defaultBlockState());
            }
            beats(level, anchor, 1);
            helper.assertTrue(state(oven) == State.NOTHING_COOKS, "an empty furnace gets nothing: " + state(oven));
            for (BlockPos pos : List.of(near, away)) {
                ((Container) level.getBlockEntity(pos)).setItem(0, new ItemStack(Items.RAW_IRON, 8));
            }
            beats(level, anchor, 1);
            helper.assertTrue(state(oven) == State.NO_POWER, "no energy: " + state(oven));
            IEnergyStorage battery = battery(level, center.offset(-5, 0, 0));
            sheet(level, center.offset(-5, 0, 0), Direction.UP, figure(4, sign(Sign.ANYTHING), sign(Sign.NETWORK)));
            battery.receiveEnergy(512_000, false);
            beats(level, anchor, 1);
            helper.assertTrue(state(oven) == State.HEATING && battery.getEnergyStored() == 512_000 - 1_600, "40 ticks, each for 40: " + state(oven) + ", " + battery.getEnergyStored());
            helper.assertTrue(level.getBlockState(near).getValue(BlockStateProperties.LIT) && !level.getBlockState(away).getValue(BlockStateProperties.LIT), "only what touches it burns");
            beats(level, anchor, 1);
            helper.assertTrue(battery.getEnergyStored() == 512_000 - 1_600, "one that is hot enough gets no more");

            oven.setDrawing(figure(4, sign(Sign.HEAT), sign(Sign.HERE)).circle(Spot.CENTER, new Spot(0.0D, -4.0D), false).drawing());
            beats(level, anchor, 1);
            helper.assertTrue(battery.getEnergyStored() == 512_000 - 1_600 - 14_400, "three blocks away it takes nine times as much: " + battery.getEnergyStored());
            AbstractFurnaceBlockEntity furnace = (AbstractFurnaceBlockEntity) level.getBlockEntity(away);
            helper.assertTrue(level.getBlockState(away).getValue(BlockStateProperties.LIT), "and burns");
            for (int i = 0; i < 230; i++) {
                if (i % 20 == 0) {
                    beats(level, anchor, 1);
                }
                AbstractFurnaceBlockEntity.serverTick(level, away, level.getBlockState(away), furnace);
            }
            helper.assertTrue(furnace.getItem(2).is(Items.IRON_INGOT), "an ingot without any fuel: " + furnace.getItem(2));
            battery.extractEnergy(1_000_000, false);
            for (int i = 0; i < 60; i++) {
                AbstractFurnaceBlockEntity.serverTick(level, away, level.getBlockState(away), furnace);
            }
            helper.assertTrue(!level.getBlockState(away).getValue(BlockStateProperties.LIT), "without energy it goes out by itself");
        });
    }

    /** A beam turns at amethyst, passes glass, heats a furnace, burns a husk, and leaves a creature with a name alone. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aBeamGoesWhereItPoints(GameTestHelper helper) {
        far(helper, 53, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = paid(level, center);
            BlockPos floor = center.offset(0, 0, 6);
            RuneAnchorBlockEntity beam = floor(level, floor, put(put(ChalkDrawing.EMPTY.line(Spot.CENTER.at(1.0D, Math.PI * 1.5D), Spot.CENTER.at(1.0D, Math.PI * 0.5D), false).drawing(),
                    Spot.CENTER.at(1.0D, Math.PI * 1.5D), sign(Sign.SPARK)), Spot.CENTER.at(1.0D, Math.PI * 0.5D), sign(Sign.GAZE)));
            helper.assertTrue(beam.network().found() && beam.network().errands().getFirst().shines(), "it reads: " + beam.network().trouble());
            IEnergyStorage battery = battery(level, center.offset(-5, 0, 0));
            sheet(level, center.offset(-5, 0, 0), Direction.UP, figure(4, sign(Sign.ANYTHING), sign(Sign.NETWORK)));
            battery.receiveEnergy(512_000, false);
            anchor.execute(level);
            beats(level, anchor, 1);
            helper.assertTrue(state(beam) == State.NOTHING_LIT && battery.getEnergyStored() == 512_000, "nothing in its way, nothing spent: " + state(beam));

            // To the east, through glass, then to the south at the amethyst.
            level.setBlockAndUpdate(floor.east(2), Blocks.GLASS.defaultBlockState());
            BlockPos mirror = floor.east(7);
            level.setBlockAndUpdate(mirror, Blocks.AMETHYST_BLOCK.defaultBlockState());
            BlockPos end = mirror.south();
            level.setBlockAndUpdate(end, Blocks.FURNACE.defaultBlockState());
            ((Container) level.getBlockEntity(end)).setItem(0, new ItemStack(Items.RAW_IRON, 1));
            beats(level, anchor, 1);
            helper.assertTrue(state(beam) == State.HEATING && level.getBlockState(end).getValue(BlockStateProperties.LIT) && battery.getEnergyStored() == 512_000 - 1_600,
                    "it heats what is around the corner, and distance costs nothing: " + state(beam) + ", " + battery.getEnergyStored());

            Husk named = creature(level, floor.east(3));
            named.setCustomName(Component.literal("Hipátia"));
            Husk husk = creature(level, floor.east(5));
            int before = battery.getEnergyStored();
            beats(level, anchor, 1);
            helper.assertTrue(state(beam) == State.BURNING && husk.getHealth() < husk.getMaxHealth() && named.getHealth() == named.getMaxHealth(),
                    "it goes on behind one with a name: " + state(beam) + ", " + husk.getHealth() + ", " + named.getHealth());
            helper.assertTrue(before - battery.getEnergyStored() == 32_000, "four hearts: " + (before - battery.getEnergyStored()));
            named.discard();
            husk.discard();

            // With a signal in the middle it waits for a trigger, and shines once for each call.
            beam.setDrawing(put(beam.drawing(), Spot.CENTER, sign(Sign.SIGNAL)));
            level.setBlockAndUpdate(mirror, Blocks.AIR.defaultBlockState());
            Husk prey = creature(level, floor.east(5));
            helper.assertTrue(beam.network().found() && beam.hears(), "a signal may stand in its middle: " + beam.network().trouble());
            beats(level, anchor, LOOK + 1);
            helper.assertTrue(state(beam) == State.UNCALLED && prey.getHealth() == prey.getMaxHealth(), "nobody called it: " + state(beam));
            before = battery.getEnergyStored();
            helper.assertTrue(beam.trigger(level, null), "a trigger calls it");
            beats(level, anchor, 1);
            helper.assertTrue(state(beam) == State.BURNING, "it shines: " + state(beam));
            beats(level, anchor, 1);
            helper.assertTrue(state(beam) == State.UNCALLED && before - battery.getEnergyStored() == 32_000, "and not longer: " + state(beam));
            prey.discard();
            level.setBlockAndUpdate(end, Blocks.AIR.defaultBlockState());
        });
    }

    private static Husk creature(ServerLevel level, BlockPos pos) {
        Husk husk = EntityType.HUSK.create(level);
        husk.setNoAi(true);
        husk.setNoGravity(true);
        husk.moveTo(pos.getX() + 0.5D, pos.getY() - 0.5D, pos.getZ() + 0.5D);
        level.addFreshEntity(husk);
        return husk;
    }

    private static ChalkDrawing engine(Mark fuel) {
        return figure(6, sign(Sign.SPARK), null, null, fuel, null, null);
    }

    private static IEnergyStorage battery(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, ModBlocks.ACCUMULATOR.get().defaultBlockState());
        return level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, Direction.UP);
    }

    /** The offerings of an Anchor come in through any inventory, and pay for its circle. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void anAnchorIsFedByTheNetwork(GameTestHelper helper) {
        far(helper, 18, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = paid(level, center);
            BlockPos barrel = center.below();
            put(level, barrel, Items.DIRT, 5);
            put(level, barrel, Items.AMETHYST_SHARD, 64);
            BlockPos circle = center.offset(5, 0, 0);
            level.setBlockAndUpdate(circle.west().below(), Blocks.STONE.defaultBlockState());
            RuneAnchorBlockEntity fed = floor(level, circle, figure(3, sign(Sign.SELF), sign(Sign.UP), new Mark(Spot.CENTER, Sign.IMPULSE, 4)));
            sheet(level, circle, Direction.UP, line(sign(Sign.ANYTHING), sign(Sign.HERE)));
            anchor.execute(level);
            beats(level, anchor, 2);
            helper.assertTrue(count(level, barrel, Items.DIRT) == 5 && fed.offerings().getStackInSlot(0).getCount() == 64, "it only takes what pays: " + fed.offerings().getStackInSlot(0));
            ServerPlayer player = RitualGameTests.player(helper, circle);
            ProgramExecutionResult done = fed.execute(level, player);
            helper.assertTrue(done.success() && fed.offerings().getStackInSlot(0).getCount() < 64, "and pays with it: " + done);
        });
    }

    /** An Accumulator of the network is too far to be beside this Anchor, and pays for its yellow figure all the same. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theNetworkPaysAYellowFigure(GameTestHelper helper) {
        far(helper, 54, center -> {
            ServerLevel level = helper.getLevel();
            RuneAnchorBlockEntity anchor = paid(level, center);
            IEnergyStorage battery = battery(level, center.offset(-5, 0, 0));
            battery.receiveEnergy(100_000, false);
            BlockPos circle = center.offset(5, 0, 0);
            level.setBlockAndUpdate(circle.west().below(), Blocks.STONE.defaultBlockState());
            RuneAnchorBlockEntity jump = floor(level, circle, figure(3, sign(Sign.SELF), sign(Sign.UP), new Mark(Spot.CENTER, Sign.IMPULSE, 2))
                    .figure(new Shape(3, 1), Spot.CENTER, new Spot(0.0D, -1.0D), false, ChalkColor.ENERGY).drawing());
            ServerPlayer player = RitualGameTests.player(helper, circle);
            anchor.execute(level);
            beats(level, anchor, 2);
            ProgramExecutionResult alone = jump.execute(level, player);
            helper.assertTrue(!alone.success() && battery.getEnergyStored() == 100_000, "it is no part of the store yet: " + alone);
            sheet(level, center.offset(-5, 0, 0), Direction.UP, figure(4, sign(Sign.ANYTHING), sign(Sign.NETWORK)));
            beats(level, anchor, 2);
            ProgramExecutionResult done = jump.execute(level, player);
            helper.assertTrue(done.success() && battery.getEnergyStored() == 36_000, "one point is 64,000: " + done + ", left " + battery.getEnergyStored());
        });
    }

    /** Three centers in a triangle: one store, one set of names, one list of phrases, and any Cistern pays. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void aTriangleOfCentersIsOneNetwork(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos first = place(helper, 19);
        List<BlockPos> centers = List.of(first, first.offset(32, 0, 0), first.offset(16, 0, 32));
        centers.forEach(center -> hold(level, center, true));
        helper.startSequence()
                .thenWaitUntil(() -> centers.forEach(center -> helper.assertTrue(level.isPositionEntityTicking(center), "the chunks are still loading")))
                .thenExecute(() -> {
                    try {
                        triangle(helper, level, centers);
                    } finally {
                        centers.forEach(center -> clean(level, center));
                    }
                })
                .thenSucceed();
    }

    private static void triangle(GameTestHelper helper, ServerLevel level, List<BlockPos> centers) {
        List<RuneAnchorBlockEntity> anchors = centers.stream().map(center -> network(level, center)).toList();
        ChalkDrawing plain = anchors.getFirst().drawing();
        anchors.forEach(anchor -> anchor.setDrawing(joining(anchor.drawing(), 0)));
        RuneAnchorBlockEntity one = anchors.get(0);
        RuneAnchorBlockEntity two = anchors.get(1);
        RuneAnchorBlockEntity three = anchors.get(2);
        BlockPos barrel = centers.get(0).below();
        level.setBlockAndUpdate(barrel, Blocks.BARREL.defaultBlockState());
        put(level, barrel, Items.COBBLESTONE, 64);
        level.setBlockAndUpdate(barrel.below(), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
        RemainderCisternBlockEntity cistern = (RemainderCisternBlockEntity) level.getBlockEntity(barrel.below());
        cistern.add(2);
        BlockPos chest = centers.get(2).offset(5, 0, 0);
        level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
        RitualSheetBlockEntity wants = sheet(level, chest, Direction.UP, figure(4, matter("minecraft:cobblestone"), sign(Sign.HERE), new Mark(Spot.CENTER, Sign.AMOUNT, 2), null));
        // A name that the first center gives, for a phrase of the third.
        Seal seal = new Seal(new Shape(5, 2), Sign.TIME, "");
        sheet(level, centers.get(0).offset(5, 0, 0), Direction.UP, put(figure(5, matter("minecraft:cobblestone")), Spot.CENTER, sign(Sign.TIME))
                .figure(new Shape(5, 2), Spot.CENTER, Spot.CENTER.at(0.5D, 0.0D), false, ChalkColor.WHITE).drawing());

        one.execute(level);
        three.execute(level);
        round(level, anchors, 2);
        helper.assertTrue(one.center().members().size() == 1 && report(level, wants) == State.NOTHING_THERE, "two are no triangle: " + report(level, wants));
        helper.assertTrue(three.center().values().named(seal).isEmpty(), "and share no name");
        ServerPlayer player = RitualGameTests.player(helper, centers.get(0));
        helper.assertTrue(RitualLinks.of(player, one).stream().anyMatch(link -> link.role() == Role.EMPTY && link.asks() == Gives.STORE && link.to().isEmpty()),
                "an open triangle has an empty corner for a store: " + RitualLinks.of(player, one));
        two.execute(level);
        round(level, anchors, 2);
        helper.assertTrue(anchors.stream().allMatch(anchor -> anchor.center().members().size() == 3), "three are one network: " + one.center().members().size());
        helper.assertTrue(Set.copyOf(leads(RitualLinks.of(player, one), Role.CORNER)).equals(Set.of(centers.get(1), centers.get(2)))
                && RitualLinks.of(player, one).stream().noneMatch(link -> link.role() == Role.EMPTY), "a closed one leads to the other two: " + RitualLinks.of(player, one));
        helper.assertTrue(count(level, chest, Items.COBBLESTONE) == 16 && count(level, barrel, Items.COBBLESTONE) == 48,
                "the store of the first serves the third: " + count(level, chest, Items.COBBLESTONE) + ", " + report(level, wants));
        helper.assertTrue(cistern.amount() == 1 && three.center().credit() == 512 - 32 && one.center().credit() == 0,
                "the third pays from the only Cistern: " + three.center().credit());
        helper.assertTrue(three.center().values().named(seal).orElse(0) > 0, "a name is the same in all of them");
        helper.assertTrue(two.center().members().stream().flatMap(member -> member.posts().stream()).anyMatch(post -> post.pos().equals(wants.getBlockPos())),
                "a board at any of them lists all phrases");
        helper.assertTrue(two.center().store().places().size() == 1, "one inventory, counted once: " + two.center().store().places());

        RitualGameTests.hold(level, centers.get(1), Items.LAPIS_LAZULI);
        round(level, anchors, 2 * LOOK);
        helper.assertTrue(two.center().lit() && one.center().members().size() == 1 && three.center().store().places().isEmpty(), "another catalyst is another network");
        RitualGameTests.hold(level, centers.get(1), Items.QUARTZ);
        round(level, anchors, 2 * LOOK);
        helper.assertTrue(three.center().members().size() == 3, "the same one joins them again");
        two.setDrawing(plain);
        two.execute(level);
        round(level, anchors, 2);
        helper.assertTrue(two.center().lit() && three.center().members().size() == 1, "without its line a center stands alone");
        two.setDrawing(joining(plain, 1));
        two.execute(level);
        round(level, anchors, 2);
        helper.assertTrue(two.center().lit() && three.center().members().size() == 1, "one dot is 16 blocks, and this side has 32");
    }

    /** All of them beat in turn, as they do in the world. */
    private static void round(ServerLevel level, List<RuneAnchorBlockEntity> anchors, int count) {
        for (int i = 0; i < count; i++) {
            anchors.forEach(anchor -> beats(level, anchor, 1));
        }
    }

    /** The drawing of a center with the line that looks for others. */
    private static ChalkDrawing joining(ChalkDrawing center, int dots) {
        Spot from = new Spot(3.0D, -2.0D);
        Spot to = new Spot(3.0D, 2.0D);
        return put(put(center.line(from, to, false).drawing(), from, sign(Sign.ANYTHING)), to, new Mark(Spot.CENTER, Sign.GAZE, dots));
    }

    /** A hexagon at a block: what to make, maybe from what, and how many eighths of a stack to have. */
    private static ChalkDrawing makes(String made, String from, int goal) {
        return figure(6, matter(made), null, sign(Sign.HERE), from == null ? null : matter(from), null, new Mark(Spot.CENTER, Sign.AMOUNT, goal));
    }

    /** Raw matter, and so many eighths of entropy to take away. */
    private static ChalkDrawing disc(Mark raw, int eighths) {
        Spot first = Spot.CENTER.at(2.0D, 0.0D);
        Spot second = Spot.CENTER.at(2.0D, Math.PI * 2.0D * (8 - eighths) / 8.0D);
        ChalkDrawing rays = circle(ChalkDrawing.EMPTY, Spot.CENTER, 2.0D).line(Spot.CENTER, first, false).drawing().line(Spot.CENTER, second, false).drawing();
        return put(put(put(rays, Spot.CENTER, sign(Sign.SPLIT)), first, raw), second, sign(Sign.ENTROPY));
    }

    private static RuneAnchorBlockEntity disc(ServerLevel level, BlockPos center) {
        return (RuneAnchorBlockEntity) level.getBlockEntity(center.offset(0, 0, 6));
    }

    /** A center with a barrel below it, and Remainder to work with. */
    private static RuneAnchorBlockEntity paid(ServerLevel level, BlockPos center) {
        RuneAnchorBlockEntity anchor = network(level, center);
        level.setBlockAndUpdate(center.below(), Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(center.below(2), ModBlocks.REMAINDER_CISTERN.get().defaultBlockState());
        ((RemainderCisternBlockEntity) level.getBlockEntity(center.below(2))).add(1);
        return anchor;
    }

    /** As much cobblestone as there are torches here. Half of a stack of them is all. */
    private static ChalkDrawing inner() {
        Spot third = corner(3, 2);
        ChalkDrawing drawing = figure(3, matter("minecraft:cobblestone"), sign(Sign.HERE));
        for (int i = 0; i < 5; i++) {
            drawing = drawing.line(third.at(0.6D, Math.PI * 2.0D * i / 5), third.at(0.6D, Math.PI * 2.0D * (i + 1) / 5), false).drawing();
        }
        return put(put(drawing, third.at(0.6D, 0.0D), matter("minecraft:torch")), third.at(0.6D, Math.PI * 4.0D / 5), sign(Sign.HERE));
    }

    private static ChalkDrawing circle(ChalkDrawing drawing, Spot middle, double radius) {
        return drawing.circle(middle, middle.at(radius, 0.0D), false).drawing();
    }

    /** One block of a chalk line, on stone. */
    private static void chalk(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos, Block.updateFromNeighbourShapes(ModBlocks.CHALK_GLYPH.get().defaultBlockState(), level, pos));
    }

    private static void open(ServerLevel level, ServerPlayer player, BlockPos board) {
        level.getBlockState(board).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(board), Direction.NORTH, board, false));
    }

    private static Carrier.Load carry(GameTestHelper helper, List<IItemHandler> from, List<IItemHandler> to, int most, int money) {
        return Carrier.carry(from, to, stack -> true, most, items -> Math.min(items, money), lost -> helper.fail("lost " + lost));
    }

    private static int total(IItemHandler place) {
        return Carrier.count(List.of(place), stack -> true);
    }

    // ---- drawings

    private static Mark sign(Sign sign) {
        return new Mark(Spot.CENTER, sign, 0);
    }

    private static Mark matter(String matter) {
        return new Mark(Spot.CENTER, Sign.MATTER, 0, matter);
    }

    private static Mark block(String block) {
        return new Mark(Spot.CENTER, Sign.BLOCK, 0, block);
    }

    private static Mark liquid(String fluid) {
        return new Mark(Spot.CENTER, Sign.LIQUID, 0, fluid);
    }

    private static ChalkDrawing line(Mark what, Mark where) {
        return put(put(ChalkDrawing.EMPTY.line(new Spot(-2.0D, 0.0D), new Spot(2.0D, 0.0D), false).drawing(), new Spot(-2.0D, 0.0D), what), new Spot(2.0D, 0.0D), where);
    }

    /** A regular figure with these symbols on its corners. */
    private static ChalkDrawing figure(int corners, Mark... marks) {
        ChalkDrawing drawing = ChalkDrawing.EMPTY;
        for (int i = 0; i < corners; i++) {
            drawing = drawing.line(corner(corners, i), corner(corners, i + 1), false).drawing();
        }
        for (int i = 0; i < marks.length; i++) {
            if (marks[i] != null) {
                drawing = put(drawing, corner(corners, i), marks[i]);
            }
        }
        return drawing;
    }

    private static Spot corner(int corners, int corner) {
        return Spot.CENTER.at(1.0D, Math.PI * 2.0D * corner / corners);
    }

    private static ChalkDrawing put(ChalkDrawing drawing, Spot spot, Mark mark) {
        ChalkDrawing.Drawn drawn = drawing.mark(new Mark(spot, mark.sign(), mark.dots(), mark.matter()));
        if (drawn.problem() != null) {
            throw new IllegalStateException(mark + " at " + spot + ": " + drawn.problem());
        }
        return drawn.drawing();
    }

    // ---- world

    private static JsonObject manual(String locale) {
        return StructureGameTests.sample(PAGE, locale, 0);
    }

    /** The altar of the manual with its witnesses, around an Anchor that says "anything, network". It is not lit. */
    private static RuneAnchorBlockEntity network(ServerLevel level, BlockPos center) {
        ChalkDrawing drawing = figure(4, sign(Sign.ANYTHING), sign(Sign.NETWORK)).circle(Spot.CENTER, new Spot(0.0D, -OUTER), false).drawing();
        RuneAnchorBlockEntity anchor = RitualGameTests.built(level, center, manual("en_us"), drawing);
        RitualGameTests.hold(level, center, Items.QUARTZ);
        return anchor;
    }

    /** Another Anchor with a drawing about matter. */
    private static RuneAnchorBlockEntity floor(ServerLevel level, BlockPos pos, ChalkDrawing drawing) {
        level.setBlockAndUpdate(pos, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) level.getBlockEntity(pos);
        anchor.setDrawing(drawing);
        return anchor;
    }

    private static RitualSheetBlockEntity sheet(ServerLevel level, BlockPos carrier, Direction side, ChalkDrawing drawing) {
        if (level.isEmptyBlock(carrier)) {
            level.setBlockAndUpdate(carrier, Blocks.STONE.defaultBlockState());
        }
        BlockPos pos = carrier.relative(side);
        level.setBlockAndUpdate(pos, ModBlocks.RITUAL_SHEET.get().defaultBlockState().setValue(RitualSheetBlock.FACING, side));
        RitualSheetBlockEntity sheet = (RitualSheetBlockEntity) level.getBlockEntity(pos);
        ItemStack copy = new ItemStack(ModItems.RITUAL_SHEET.get());
        copy.set(ModDataComponents.SHEET_DRAWING.get(), SheetDrawing.save(drawing));
        sheet.applyComponentsFromItemStack(copy);
        NetworkCenters.changed(level, pos);
        return sheet;
    }

    private static void use(ServerPlayer player, BlockPos pos, Direction side) {
        player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).relative(side, 0.5D), side, pos, false));
    }

    private static State state(RuneAnchorBlockEntity floor) {
        return NetworkWords.report((ServerLevel) floor.getLevel(), floor.getBlockPos(), 0, floor.network().errands().getFirst()).state();
    }

    private static State report(ServerLevel level, RitualSheetBlockEntity sheet) {
        return NetworkWords.report(level, sheet.getBlockPos(), 0, sheet.errand().orElseThrow()).state();
    }

    private static void beats(ServerLevel level, RuneAnchorBlockEntity anchor, int count) {
        for (int i = 0; i < count; i++) {
            anchor.center().beat(level, anchor.getBlockPos(), anchor.network());
        }
    }

    private static void put(ServerLevel level, BlockPos pos, Item item, int count) {
        Container container = (Container) level.getBlockEntity(pos);
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            if (container.getItem(slot).isEmpty()) {
                container.setItem(slot, new ItemStack(item, count));
                return;
            }
        }
        throw new IllegalStateException("no empty slot at " + pos);
    }

    private static int count(ServerLevel level, BlockPos pos, Item item) {
        return ((Container) level.getBlockEntity(pos)).countItem(item);
    }

    /** The middle of a chunk that no other test comes close to. */
    private static BlockPos place(GameTestHelper helper, int number) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO).south(FAR * number);
        return new BlockPos((origin.getX() & ~15) + 8, HEIGHT, (origin.getZ() & ~15) + 8);
    }

    private static void hold(ServerLevel level, BlockPos center, boolean loaded) {
        ChunkPos chunk = new ChunkPos(center);
        level.setChunkForced(chunk.x, chunk.z, loaded);
    }

    /** Runs far from everything else, as soon as the place is there. */
    private static void far(GameTestHelper helper, int number, Consumer<BlockPos> test) {
        ServerLevel level = helper.getLevel();
        BlockPos center = place(helper, number);
        hold(level, center, true);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(level.isPositionEntityTicking(center), "the chunk is still loading"))
                .thenExecute(() -> {
                    try {
                        test.accept(center);
                    } finally {
                        clean(level, center);
                    }
                })
                .thenSucceed();
    }

    /** Takes everything away, and nothing falls out. */
    private static void clean(ServerLevel level, BlockPos center) {
        BlockPos.betweenClosed(center.offset(-7, -6, -7), center.offset(7, 5, 7)).forEach(pos -> {
            Clearable.tryClear(level.getBlockEntity(pos));
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        });
        RitualGameTests.finish(level, center, level.players().stream().filter(player -> player.blockPosition().closerThan(center, 32.0D)).toArray(ServerPlayer[]::new));
        level.getEntitiesOfClass(ItemEntity.class, new AABB(center).inflate(16.0D)).forEach(ItemEntity::discard);
        hold(level, center, false);
    }
}
