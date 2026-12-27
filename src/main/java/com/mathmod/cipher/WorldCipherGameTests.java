package com.mathmod.cipher;

import com.mathmod.MathMod;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

/** The Ciphers of the world when the file of a pack is wrong. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WorldCipherGameTests {
    private WorldCipherGameTests() {
    }

    /** With no last valid one, as when a server starts, the ruin used to teach nothing. */
    @GameTest(template = "empty")
    public static void aWrongFileFallsBackToTheCipherOfTheMod(GameTestHelper helper) {
        PackResources pack = helper.getLevel().getServer().getResourceManager().listPacks().findFirst().orElseThrow();
        Resource wrong = new Resource(pack, () -> new ByteArrayInputStream("{\"schema_version\": 9}".getBytes(StandardCharsets.UTF_8)));
        WorldCiphers.Read read = WorldCipherReloadListener.read("mathmod:tide", file("mathmod", "tide"), wrong);
        helper.assertTrue(read.cipher() == null && read.refused().contains("schema_version") && read.refused().contains(pack.packId()), "it says what is wrong and in which pack: " + read.refused());
        helper.assertTrue(read.shipped() != null && read.shipped().equals(WorldCiphers.byId("mathmod:tide").orElseThrow()), "and has that of the mod at hand");
        helper.assertTrue(WorldCipherReloadListener.read("pack:tide", file("pack", "tide"), wrong).shipped() == null, "another mod or pack has none in this jar");
        helper.succeed();
    }

    private static ResourceLocation file(String namespace, String name) {
        return ResourceLocation.fromNamespaceAndPath(namespace, WorldCipherReloadListener.FOLDER + "/" + name + ".json");
    }
}
