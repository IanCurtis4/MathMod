package com.mathmod.tables;

import com.google.gson.JsonParser;
import com.mathmod.MathMod;
import com.mathmod.network.RitualsPayload;
import com.mathmod.network.TheoremsPayload;
import com.mathmod.program.ProgramPresets;
import com.mathmod.program.ProgramStorage;
import com.mathmod.program.TalismanPreset;
import com.mathmod.registry.ModItems;
import com.mathmod.ritual.Ritual;
import com.mathmod.screen.RuneProgrammerMenu;
import java.util.stream.Collectors;
import java.util.Arrays;
import java.nio.charset.StandardCharsets;
import java.io.ByteArrayInputStream;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.locale.Language;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Ready-made magics of a pack, from the file to the talisman. Everything happens within one tick, so no other test sees them. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TheoremGameTests {
    private static final String OFF = "{\"schema_version\": 1, \"enabled\": false}";

    private TheoremGameTests() {
    }

    private static void with(Map<String, String> files, Runnable test) {
        Map<String, TheoremTable.Read> read = new HashMap<>();
        files.forEach((id, text) -> read.put(id, new TheoremTable.Read(TheoremEdit.parse(JsonParser.parseString(text)), id, null)));
        try {
            TheoremReloadListener.publish(read);
            test.run();
        } finally {
            TheoremTable.reset();
        }
    }

    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        NetworkRegistry.configureMockConnection(player.connection.getConnection());
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PROGRAMMED_TALISMAN.get()));
        return player;
    }

    private static RuneProgrammerMenu open(ServerPlayer player) {
        RuneProgrammerMenu menu = new RuneProgrammerMenu(1, player.getInventory(), InteractionHand.MAIN_HAND);
        player.containerMenu = menu;
        return menu;
    }

    /** What the command writes is a file that gives the same magic, and the menu inscribes it. */
    @GameTest(template = "empty")
    public static void aTheoremOfAPackGoesIntoATalisman(GameTestHelper helper) throws CommandSyntaxException {
        ServerPlayer player = player(helper);
        ItemStack held = player.getMainHandItem();
        try {
            TheoremCommand.file(held);
            throw new IllegalStateException("an empty talisman has no file");
        } catch (CommandSyntaxException expected) {
            helper.assertTrue(ProgramStorage.saveValidated(held, ProgramPresets.hop()).valid(), "hop must inscribe");
        }
        String file = TheoremCommand.file(held);
        ProgramStorage.saveValidated(held, ProgramPresets.dash());
        int[] button = new int[1];
        with(Map.of("pack:up", file, "mathmod:hop", OFF), () -> {
            button[0] = ProgramPresets.presetForId("pack:up").orElseThrow().buttonId();
            RuneProgrammerMenu menu = open(player);
            helper.assertTrue(menu.clickMenuButton(player, ProgramPresets.HOP_PRESET_ID) && ProgramStorage.get(held).orElseThrow().equals(ProgramPresets.dash()), "what the server took away is not inscribed");
            menu.clickMenuButton(player, button[0]);
            helper.assertTrue(ProgramStorage.get(held).orElseThrow().equals(ProgramPresets.hop()), "that of the pack is: " + ProgramStorage.get(held));
        });
        ProgramStorage.saveValidated(held, ProgramPresets.dash());
        helper.assertTrue(open(player).clickMenuButton(player, button[0]) && ProgramStorage.get(held).orElseThrow().equals(ProgramPresets.dash()), "without the pack its button does nothing");
        helper.assertTrue(open(player).clickMenuButton(player, ProgramPresets.HOP_PRESET_ID) && ProgramStorage.get(held).orElseThrow().equals(ProgramPresets.hop()), "and that of the mod is back");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aTheoremThatNobodyCouldInscribeIsRefused(GameTestHelper helper) {
        String good = TheoremEdit.file("Um", ProgramPresets.hop()).toString();
        for (String bad : List.of(good.replace("mathmod:self_player", "mathmod:nobody"), good.replace("\"output_node\":\"push\"", "\"output_node\":\"self\""),
                good.replace("\"icon\":\"mathmod:push_self\"", "\"icon\":\"mathmod:nothing\""))) {
            helper.assertTrue(!bad.equals(good), "the file of this test changed: " + good);
            with(Map.of("pack:one", bad), () -> helper.assertTrue(ProgramPresets.presetForId("pack:one").isEmpty(), "it is left out: " + bad));
        }
        with(Map.of("pack:one", good), () -> MagicTablesGameTests.with(Map.of(), Map.of("mathmod:push_self", OFF), () ->
                with(Map.of("pack:one", good), () -> helper.assertTrue(ProgramPresets.presetForId("pack:one").isPresent(), "a rune that is only off is no mistake"))));
        helper.succeed();
    }

    /** The list reaches the player whole, and so does what is off. */
    @GameTest(template = "empty")
    public static void thePlayerGetsTheTheoremsOfTheServer(GameTestHelper helper) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        with(Map.of("pack:back", TheoremEdit.file("Volta", ProgramPresets.recoil()).toString(), "mathmod:hop", OFF, "mathmod:dash", "{\"schema_version\": 1, \"name\": \"Corrida\"}"), () -> {
            List<TalismanPreset> told = ProgramPresets.talismanPresets();
            TheoremsPayload.STREAM_CODEC.encode(buffer, TheoremsPayload.now());
            helper.assertTrue(buffer.readableBytes() < 8 * 1024, "the message is small: " + buffer.readableBytes());
            List<TalismanPreset> read = TheoremsPayload.STREAM_CODEC.decode(buffer).theorems();
            helper.assertTrue(read.size() == told.size(), "all of them: " + read.size());
            for (int i = 0; i < told.size(); i++) {
                helper.assertTrue(TheoremEdit.file(read.get(i)).equals(TheoremEdit.file(told.get(i))) && read.get(i).buttonId() == told.get(i).buttonId() && read.get(i).id().equals(told.get(i).id()), "the same: " + told.get(i).id());
            }
        });
        RitualSwitch.turnOff(List.of(RitualSwitch.DRILL, RitualSwitch.CHOIR));
        try {
            RitualsPayload.STREAM_CODEC.encode(buffer, RitualsPayload.now());
            helper.assertTrue(RitualsPayload.STREAM_CODEC.decode(buffer).off().equals(List.of(RitualSwitch.CHOIR, RitualSwitch.DRILL)), "and the rituals that are off");
        } finally {
            RitualSwitch.turnOff(List.of());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyRitualHasItsSwitch(GameTestHelper helper) {
        Map<ResourceLocation, Resource> own = helper.getLevel().getServer().getResourceManager().listResources(RitualSwitch.FOLDER, file -> file.getNamespace().equals(MathMod.MOD_ID));
        helper.assertTrue(own.size() == RitualSwitch.values().length && RitualReloadListener.read(own).equals(Arrays.stream(RitualSwitch.values()).collect(Collectors.toMap(ritual -> ritual, ritual -> true))),
                "each has its file, and is on: " + own.keySet());
        for (Ritual ritual : Ritual.values()) {
            helper.assertTrue(ritual.switched().name().equals(ritual.name()), "each small one has a switch");
        }
        for (RitualSwitch ritual : RitualSwitch.values()) {
            helper.assertTrue(Language.getInstance().has(ritual.titleKey()), "it has a name: " + ritual.titleKey());
        }
        ResourceLocation choir = MathMod.id(RitualSwitch.FOLDER + "/choir.json");
        helper.assertTrue(!RitualReloadListener.read(Map.of(choir, file(own.get(choir), OFF))).get(RitualSwitch.CHOIR), "a file turns it off");
        for (String bad : List.of("{\"enabled\": false}", "{\"schema_version\": 2}", "{\"schema_version\": 1, \"enabled\": \"no\"}", "{\"schema_version\": 1, \"enabled\": false, \"price\": 3}", "[]", "{")) {
            helper.assertTrue(RitualReloadListener.read(Map.of(choir, file(own.get(choir), bad))).get(RitualSwitch.CHOIR), "a bad file leaves it on: " + bad);
            RitualSwitch.turnOff(List.of(RitualSwitch.CHOIR));
            try {
                helper.assertTrue(!RitualReloadListener.read(Map.of(choir, file(own.get(choir), bad))).get(RitualSwitch.CHOIR), "or off: " + bad);
            } finally {
                RitualSwitch.turnOff(List.of());
            }
        }
        helper.assertTrue(RitualReloadListener.read(Map.of(MathMod.id(RitualSwitch.FOLDER + "/choirs.json"), file(own.get(choir), OFF))).isEmpty(), "a name that nothing has does nothing");
        helper.succeed();
    }

    private static Resource file(Resource own, String json) {
        return new Resource(own.source(), () -> new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)));
    }
}
