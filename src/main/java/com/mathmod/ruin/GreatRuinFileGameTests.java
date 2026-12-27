package com.mathmod.ruin;

import com.mathmod.MathMod;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceProvider;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** The files of the giant ruins as the game reads them, with the blocks and the names that only it knows. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GreatRuinFileGameTests {
    private static final List<String> BAD = List.of(
            "{\"schema_version\": 1, \"blocks\": {\"wall\": \"nowhere:stone\"}}",
            "{\"schema_version\": 1, \"blocks\": {\"wall\": \"minecraft:sand\"}}",
            "{\"schema_version\": 1, \"blocks\": {\"wall\": \"minecraft:chest\"}}",
            "{\"schema_version\": 1, \"blocks\": {\"accent\": \"minecraft:torch\"}}",
            "{\"schema_version\": 1, \"blocks\": {\"sign\": \"minecraft:stone\"}}",
            "{\"schema_version\": 1, \"blocks\": {\"light\": \"minecraft:stone\"}}",
            "{\"schema_version\": 1, \"teaches\": {\"grants\": [{\"kind\": \"rune\", \"id\": \"mathmod:nothing\"}]}}",
            "{\"schema_version\": 1, \"teaches\": {\"grants\": [{\"kind\": \"theorem\", \"id\": \"mathmod:nothing\"}]}}",
            "{\"schema_version\": 1");

    private GreatRuinFileGameTests() {
    }

    /** What the game has, except for one file. */
    private static ResourceProvider with(GameTestHelper helper, String json) {
        ResourceProvider all = helper.getLevel().getServer().getResourceManager();
        ResourceLocation changed = GreatRuinReloadListener.file(GreatRuin.TOWERS);
        return id -> id.equals(changed) ? Optional.of(new Resource(all.getResource(id).orElseThrow().source(), () -> new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)))) : all.getResource(id);
    }

    @GameTest(template = "empty")
    public static void greatRuinFilesStartAndReload(GameTestHelper helper) {
        List<String> said = new ArrayList<>();
        try {
            GreatRuins.publish(GreatRuinReloadListener.read(helper.getLevel().getServer().getResourceManager()), said::add);
            helper.assertTrue(said.isEmpty(), "what the mod ships is valid: " + said);
            for (String bad : BAD) {
                GreatRuins.forget();
                said.clear();
                GreatRuins.publish(GreatRuinReloadListener.read(with(helper, bad)), said::add);
                helper.assertTrue(GreatRuins.rule(GreatRuin.TOWERS).equals(GreatRuin.TOWERS.shipped()), "at the start the mod decides: " + bad);
                helper.assertTrue(said.size() == 1 && said.getFirst().contains("towers") && said.getFirst().contains("the one that the mod ships counts"), "and says so: " + said);
            }
            said.clear();
            GreatRuins.publish(GreatRuinReloadListener.read(with(helper, "{\"schema_version\": 1, \"height\": 56}")), said::add);
            helper.assertTrue(GreatRuins.rule(GreatRuin.TOWERS).height() == 56 && said.isEmpty(), "a good file counts: " + said);
            for (String bad : BAD) {
                said.clear();
                GreatRuins.publish(GreatRuinReloadListener.read(with(helper, bad)), said::add);
                helper.assertTrue(GreatRuins.rule(GreatRuin.TOWERS).height() == 56, "a bad one on a reload changes nothing: " + bad);
                helper.assertTrue(said.size() == 1 && said.getFirst().contains("last valid rule stays"), "and says so: " + said);
            }
        } finally {
            GreatRuins.publish(GreatRuinReloadListener.read(helper.getLevel().getServer().getResourceManager()), MathMod.LOGGER::error);
        }
        helper.succeed();
    }

    /** A block that went away with its mod does not take the ruin with it. */
    @GameTest(template = "empty")
    public static void greatRuinRemembersItsRule(GameTestHelper helper) {
        for (GreatRuin ruin : GreatRuin.values()) {
            GreatRuinPlan plan = new GreatRuinPlan(ruin, ruin.shipped());
            helper.assertTrue(GreatRuinPlan.load(ruin, plan.save()).rule().equals(ruin.shipped()), ruin + " is the same after it is saved");
            helper.assertTrue(GreatRuinPlan.load(ruin, plan.save().replace("\"wall\":\"minecraft:", "\"wall\":\"gone:")).rule().equals(ruin.shipped()), ruin + " goes on without a block that is gone");
            helper.assertTrue(GreatRuinPlan.load(ruin, "").rule().equals(ruin.shipped()), ruin + " goes on without its rule");
        }
        helper.succeed();
    }
}
