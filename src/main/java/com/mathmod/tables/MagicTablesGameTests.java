package com.mathmod.tables;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mathmod.MathMod;
import com.mathmod.block.RuneAnchorBlockEntity;
import com.mathmod.block.WitnessPressBlockEntity;
import com.mathmod.item.ProgrammedTalismanItem;
import com.mathmod.kubejs.RuneMaterialDefinition;
import com.mathmod.network.MagicTablesPayload;
import com.mathmod.network.PickMaterialPayload;
import com.mathmod.program.AnchorProgramPreset;
import com.mathmod.program.ProgramExecutionResult;
import com.mathmod.program.ProgramPresets;
import com.mathmod.program.ProgramResources;
import com.mathmod.program.ProgramStorage;
import com.mathmod.program.ResourceSelection;
import com.mathmod.registry.ModBlocks;
import com.mathmod.registry.ModItems;
import com.mathmod.screen.TalismanResourcesMenu;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.TagParser;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Materials and runes of a pack, in the magic that already exists. Everything happens within one tick, so no other test sees them. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MagicTablesGameTests {
    private static final String OFF = "{'schema_version':1,'enabled':false}";
    private static final String TURNED_OFF = "rune_table.mathmod.turned_off";

    private static final String OLD_TALISMAN = """
            {components:{"mathmod:program":{budget_limit:16,edges:[{from:"x",input:"x",to:"vector"},{from:"y",input:"y",to:"vector"},{from:"z",input:"z",to:"vector"},{from:"self",input:"player",to:"push"},{from:"vector",input:"vector",to:"push"}],
            nodes:[{id:"self",rune:"mathmod:self_player"},{constants:{value:"0"},id:"x",rune:"mathmod:constant_number"},{constants:{value:"0.35"},id:"y",rune:"mathmod:constant_number"},{constants:{value:"0"},id:"z",rune:"mathmod:constant_number"},{id:"vector",rune:"mathmod:vector_from_numbers"},{id:"push",rune:"mathmod:push_self"}],output_node:"push",version:1},
            "mathmod:program_inscription_cost":{attributes:{energy:1},version:1},
            "mathmod:program_resources":[{material:"diamond",quantity:1},{material:"feather",quantity:2}]},count:1,id:"mathmod:programmed_talisman"}""";

    private MagicTablesGameTests() {
    }

    /** Runs this while the server has these files, by the id of what they are about. */
    public static void with(Map<String, String> materials, Map<String, String> runes, Runnable test) {
        MagicTables.publish(new MagicTables.Files(read(materials, MaterialEdit::parse), read(runes, RuneEdit::parse)), MagicTablesPayload::size,
                MagicTablesPayload.MOST_BYTES, line -> {
                    throw new IllegalStateException(line);
                });
        try {
            test.run();
        } finally {
            MagicTables.reset();
        }
    }

    private static <T> Map<String, MagicTables.Read<T>> read(Map<String, String> files, Function<JsonElement, T> parse) {
        Map<String, MagicTables.Read<T>> read = new HashMap<>();
        files.forEach((id, text) -> read.put(id, new MagicTables.Read<>(parse.apply(JsonParser.parseString(text)), id, null)));
        return read;
    }

    /** The click named a place in the list before, and got copper for diamond when the server had one more material. */
    @GameTest(template = "empty")
    public static void theClickPicksWhatTheScreenShowed(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PROGRAMMED_TALISMAN.get()));
        TalismanResourcesMenu menu = new TalismanResourcesMenu(1, player.getInventory(), InteractionHand.MAIN_HAND);
        with(Map.of("a_first_one", "{'schema_version':1,'item':'minecraft:stick','budget_bonus':1}"), Map.of(), () -> {
            ByteBuf buffer = Unpooled.buffer();
            PickMaterialPayload.STREAM_CODEC.encode(buffer, new PickMaterialPayload(1, "diamond", true));
            PickMaterialPayload told = PickMaterialPayload.STREAM_CODEC.decode(buffer);
            helper.assertTrue(menu.pick(player, told.material(), told.more()) && chosen(player).equals(List.of("diamond")), "the player clicked diamond and got " + chosen(player));
            helper.assertTrue(menu.pick(player, "a_first_one", true) && chosen(player).size() == 2, "the new one exists here: " + chosen(player));
            helper.assertTrue(!menu.pick(player, "nothing_like_it", true) && chosen(player).size() == 2, "the server refuses what it does not have");
        });
        helper.assertTrue(!menu.pick(player, "a_first_one", true), "the pack is gone, and so is its material");
        helper.assertTrue(menu.pick(player, "a_first_one", false) && chosen(player).equals(List.of("diamond")), "but it can still be taken off");
        helper.succeed();
    }

    private static List<String> chosen(ServerPlayer player) {
        return ProgramResources.get(player.getMainHandItem()).stream().map(ResourceSelection::materialId).toList();
    }

    @GameTest(template = "empty")
    public static void aTalismanWithARuneTurnedOffWaits(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack talisman = new ItemStack(ModItems.PROGRAMMED_TALISMAN.get());
        helper.assertTrue(ProgramStorage.saveValidated(talisman, ProgramPresets.hop()).valid(), "hop must inscribe");
        player.setItemInHand(InteractionHand.MAIN_HAND, talisman);
        player.getInventory().add(new ItemStack(Items.FEATHER, 16));
        player.getInventory().add(new ItemStack(Items.AMETHYST_SHARD, 16));
        player.getInventory().add(new ItemStack(Items.REDSTONE, 16));
        List<ItemStack> before = player.getInventory().items.stream().map(ItemStack::copy).toList();
        String rune = "mathmod:push_self";
        with(Map.of(), Map.of(rune, OFF), () -> {
            ProgramExecutionResult off = ProgrammedTalismanItem.cast(talisman, player);
            helper.assertTrue(!off.success() && off.messageKey().equals(TURNED_OFF) && off.messageArguments().toString().contains("push_self"), "it says which rune: " + off);
            helper.assertTrue(same(before, player.getInventory().items), "nothing is taken and the talisman stays as it was");
        });
        ProgramExecutionResult on = ProgrammedTalismanItem.cast(talisman, player);
        helper.assertTrue(on.success() && !same(before, player.getInventory().items), "it works and costs again: " + on);
        helper.succeed();
    }

    /** Written by the mod from before the lists were files, and read here as a world would. */
    @GameTest(template = "empty")
    public static void aTalismanSavedBeforeStillWorks(GameTestHelper helper) throws CommandSyntaxException {
        ServerPlayer player = player(helper);
        ItemStack talisman = ItemStack.parse(helper.getLevel().registryAccess(), TagParser.parseTag(OLD_TALISMAN)).orElseThrow();
        player.setItemInHand(InteractionHand.MAIN_HAND, talisman);
        helper.assertTrue(chosen(player).equals(List.of("diamond", "feather")), "it keeps its materials: " + chosen(player));
        player.getInventory().add(new ItemStack(Items.FEATHER, 16));
        player.getInventory().add(new ItemStack(Items.DIAMOND, 16));
        ProgramExecutionResult cast = ProgrammedTalismanItem.cast(talisman, player);
        int feathers = player.getInventory().countItem(Items.FEATHER);
        int diamonds = player.getInventory().countItem(Items.DIAMOND);
        helper.assertTrue(cast.success() && feathers == 14 && diamonds == 15, "it acts and pays the same: " + cast + ", " + feathers + " and " + diamonds);
        helper.succeed();
    }

    private static boolean same(List<ItemStack> first, List<ItemStack> second) {
        for (int i = 0; i < first.size(); i++) {
            if (!ItemStack.matches(first.get(i), second.get(i))) {
                return false;
            }
        }
        return true;
    }

    /** Every rune of what an Anchor holds is asked. */
    @GameTest(template = "empty")
    public static void anAnchorWithARuneTurnedOffWaits(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        helper.getLevel().setBlockAndUpdate(pos, ModBlocks.RUNE_ANCHOR.get().defaultBlockState());
        RuneAnchorBlockEntity anchor = (RuneAnchorBlockEntity) helper.getLevel().getBlockEntity(pos);
        helper.assertTrue(anchor.setProgram(AnchorProgramPreset.SACRIFICE_PULSE), "it must inscribe");
        AnchorProgramPreset.SACRIFICE_PULSE.graph().nodes().forEach(node -> with(Map.of(), Map.of(node.runeId(), OFF), () -> {
            ProgramExecutionResult off = anchor.execute(helper.getLevel(), null);
            helper.assertTrue(!off.success() && off.messageKey().equals(TURNED_OFF), node.runeId() + ": " + off);
            helper.assertTrue(anchor.program().isPresent(), "the inscription stays");
        }));
        helper.assertTrue(!anchor.execute(helper.getLevel(), null).messageKey().equals(TURNED_OFF), "and it is asked no more");
        helper.getLevel().removeBlock(pos, false);
        helper.succeed();
    }

    /** What the server has reaches the player whole, and the player then sees that price. */
    @GameTest(template = "empty")
    public static void thePlayerGetsTheListsOfTheServer(GameTestHelper helper) {
        int before = budget();
        List<RuneMaterialDefinition> own = ProgramResources.materials();
        ByteBuf buffer = Unpooled.buffer();
        with(Map.of("diamond", OFF, "pack:clay", "{'schema_version':1,'item':'minecraft:clay_ball','quantities':{'inertia':2},'name_key':'item.minecraft.clay_ball'}"),
                Map.of("mathmod:push_self", "{'schema_version':1,'budget_cost':" + (before + 5) + ",'grade':3,'materials':[{'item':'#minecraft:logs','count':2}]}"), () -> {
                    MagicTables.Lists told = MagicTables.inForce();
                    MagicTablesPayload.STREAM_CODEC.encode(buffer, new MagicTablesPayload(told));
                    helper.assertTrue(buffer.readableBytes() == MagicTablesPayload.size(told) && buffer.readableBytes() < MagicTablesPayload.MOST_BYTES / 4,
                            "the message is small: " + buffer.readableBytes());
                    helper.assertTrue(MagicTablesPayload.STREAM_CODEC.decode(buffer.duplicate()).lists().equals(told), "and says the same after the way");
                });
        helper.assertTrue(budget() == before && ProgramResources.materials().equals(own), "without the pack everything is as before");
        // As on a client, which has no pack.
        MagicTables.publishOfServer(MagicTablesPayload.STREAM_CODEC.decode(buffer).lists());
        try {
            helper.assertTrue(budget() > before, "the player sees the price of the server: " + budget());
            helper.assertTrue(ProgramResources.material("diamond").isEmpty() && ProgramResources.material("pack:clay").isPresent(), "and its materials");
        } finally {
            MagicTables.reset();
        }
        helper.assertTrue(budget() == before && ProgramResources.materials().equals(own), "whoever leaves has the own lists again");
        helper.succeed();
    }

    private static int budget() {
        return ProgramStorage.validate(ProgramPresets.hop()).budgetUsed();
    }

    /** Lists too big for one message are refused as a whole, and what was valid stays. */
    @GameTest(template = "empty")
    public static void listsThatDoNotFitAreRefused(GameTestHelper helper) {
        List<RuneMaterialDefinition> own = ProgramResources.materials();
        List<String> trouble = new ArrayList<>();
        MagicTables.publish(new MagicTables.Files(read(Map.of("diamond", OFF), MaterialEdit::parse), Map.of()), MagicTablesPayload::size, 100, trouble::add);
        helper.assertTrue(trouble.size() == 1 && trouble.getFirst().contains("at most 100") && ProgramResources.materials().equals(own), "refused: " + trouble);
        helper.succeed();
    }

    /** The Press has no list of its own. */
    @GameTest(template = "empty")
    public static void thePressFollowsTheMaterials(GameTestHelper helper) {
        ItemStack clay = new ItemStack(Items.CLAY_BALL);
        ItemStack feather = new ItemStack(Items.FEATHER);
        helper.assertTrue(pressed(clay).isEmpty() && pressed(feather).equals(Map.of("energy", 1)), "as the mod has it");
        with(Map.of("pack:clay", "{'schema_version':1,'item':'minecraft:clay_ball','quantities':{'inertia':3}}",
                "feather", "{'schema_version':1,'quantities':{'energy':2,'space':1}}"), Map.of(), () -> {
            helper.assertTrue(pressed(clay).equals(Map.of("inertia", 3)), "a new material: " + pressed(clay));
            helper.assertTrue(pressed(feather).equals(Map.of("energy", 2, "space", 1)), "a changed one: " + pressed(feather));
        });
        with(Map.of("feather", OFF), Map.of(), () -> helper.assertTrue(pressed(feather).isEmpty(), "one that is turned off"));
        helper.succeed();
    }

    private static Map<String, Integer> pressed(ItemStack stack) {
        return WitnessPressBlockEntity.witnesses(stack);
    }

    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.getAbilities().instabuild = false;
        player.getInventory().clearContent();
        player.moveTo(helper.absolutePos(new BlockPos(1, 2, 1)).getCenter());
        return player;
    }
}
