package com.mathmod.ruin;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mathmod.MathMod;
import com.mathmod.tables.RitualSwitch;
import com.mathmod.worldgen.SmallRuinPiece;
import com.mathmod.worldgen.SmallRuinStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The files of the small ruins as the game reads them, and a ruin of other blocks. */
@GameTestHolder(MathMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SmallRuinFileGameTests {
    private static final String TUFF = "{\"schema_version\": 1, \"blocks\": {\"bricks\": \"minecraft:tuff_bricks\", \"wall\": \"minecraft:tuff_brick_wall\", \"slab\": \"minecraft:tuff_brick_slab\"}}";
    private static final String OFF = "{\"schema_version\": 1, \"enabled\": false}";
    private static final List<String> BAD = List.of(
            "{\"schema_version\": 1, \"blocks\": {\"bricks\": \"nowhere:stone\"}}",
            "{\"schema_version\": 1, \"blocks\": {\"bricks\": \"minecraft:sand\"}}",
            "{\"schema_version\": 1, \"blocks\": {\"carved\": \"minecraft:barrel\"}}",
            "{\"schema_version\": 1, \"blocks\": {\"accent\": \"minecraft:torch\"}}",
            "{\"schema_version\": 1, \"blocks\": {\"wall\": \"minecraft:stone\"}}",
            "{\"schema_version\": 1, \"blocks\": {\"slab\": \"minecraft:stone\"}}",
            "{\"schema_version\": 1, \"blocks\": {\"sign\": \"minecraft:oak_wall_sign\"}}",
            "{\"schema_version\": 1");
    private static final List<String> STRANGE = List.of("{}", "{\"schema_version\": 1, \"radius\": 3}", "{\"schema_version\": 1, \"enabled\": 1}",
            "{\"schema_version\": 1, \"blocks\": {\"roof\": \"minecraft:stone\"}}", "{\"schema_version\": 1, \"blocks\": {\"slab\": \"minecraft:stone_slab[type=top]\"}}",
            "{\"schema_version\": 1, \"chest\": \"Not a name\"}");
    /** In the air, where no other test is. */
    private static final int HEIGHT = 200;
    private static final int SOUTH = 160 * 240;

    private SmallRuinFileGameTests() {
    }

    /** What the mod ships, with another file for one ruin. */
    private static Map<Ruin, SmallRuinRule> read(GameTestHelper helper, Ruin ruin, String json) {
        ResourceManager all = helper.getLevel().getServer().getResourceManager();
        Map<ResourceLocation, Resource> files = new HashMap<>(all.listResources("mathmod/small_ruins", file -> true));
        if (json != null) {
            files.computeIfPresent(MathMod.id("mathmod/small_ruins/" + ruin.getSerializedName() + ".json"),
                    (file, own) -> new Resource(own.source(), () -> new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8))));
        }
        return SmallRuins.read(files);
    }

    /** A file that is refused gives the same as one of the mod, so each is read by itself here. */
    @GameTest(template = "empty")
    public static void smallRuinFilesAreReadStrictly(GameTestHelper helper) throws IOException {
        ResourceManager all = helper.getLevel().getServer().getResourceManager();
        helper.assertTrue(all.listResources("mathmod/small_ruins", file -> file.getNamespace().equals(MathMod.MOD_ID)).size() == Ruin.values().length, "each ruin has its file");
        for (Ruin ruin : Ruin.values()) {
            try (Reader reader = all.openAsReader(MathMod.id("mathmod/small_ruins/" + ruin.getSerializedName() + ".json"))) {
                JsonObject shipped = JsonParser.parseReader(reader).getAsJsonObject();
                helper.assertTrue(shipped.equals(ruin.shipped().json()) && SmallRuinRule.parse(ruin, shipped).equals(ruin.shipped()), "the file is the rule of the mod: " + ruin);
            }
            helper.assertTrue(SmallRuinRule.parse(ruin, JsonParser.parseString("{\"schema_version\": 1}")).equals(ruin.shipped()), "a field left out keeps the value of the mod: " + ruin);
        }
        SmallRuinRule dirt = SmallRuinRule.parse(Ruin.CHOIR, JsonParser.parseString("{\"schema_version\": 1, \"blocks\": {\"bricks\": \"minecraft:dirt\"}, \"chest\": \"pack:chests/choir\"}"));
        helper.assertTrue(dirt.blocks().bricks().equals("minecraft:dirt") && dirt.blocks().wall().equals(Ruin.CHOIR.shipped().blocks().wall()) && dirt.chest().equals("pack:chests/choir"), "a field changes alone: " + dirt);
        for (String bad : STRANGE) {
            try {
                SmallRuinRule.parse(Ruin.LATHE, JsonParser.parseString(bad));
            } catch (IllegalArgumentException expected) {
                continue;
            }
            helper.fail("this must be refused: " + bad);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void smallRuinFilesStartAndReload(GameTestHelper helper) {
        try {
            SmallRuins.publish(read(helper, Ruin.CHOIR, null));
            for (Ruin ruin : Ruin.values()) {
                helper.assertTrue(SmallRuins.rule(ruin).equals(ruin.shipped()) && SmallRuins.generates(ruin), "what the mod ships is valid: " + ruin);
            }
            for (String bad : BAD) {
                helper.assertTrue(read(helper, Ruin.CHOIR, bad).get(Ruin.CHOIR).equals(Ruin.CHOIR.shipped()), "the mod decides: " + bad);
            }
            SmallRuins.publish(read(helper, Ruin.CHOIR, TUFF));
            helper.assertTrue(SmallRuins.rule(Ruin.CHOIR).blocks().bricks().equals("minecraft:tuff_bricks"), "a good file counts");
            for (String bad : BAD) {
                helper.assertTrue(read(helper, Ruin.CHOIR, bad).get(Ruin.CHOIR).equals(SmallRuins.rule(Ruin.CHOIR)), "the last valid one stays: " + bad);
            }
        } finally {
            SmallRuins.publish(read(helper, Ruin.CHOIR, null));
        }
        helper.succeed();
    }

    /** Neither the ruin nor a map to it, when its file or its ritual is off. */
    @GameTest(template = "empty")
    public static void aRuinTurnedOffIsNotFound(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Structure choir = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getOrThrow(net.minecraft.resources.ResourceKey.create(Registries.STRUCTURE, MathMod.id("small_ruin_choir")));
        try {
            int before = found(level, choir);
            helper.assertTrue(choir instanceof SmallRuinStructure && before > 0, "there is a place for it: " + before);
            SmallRuins.publish(read(helper, Ruin.CHOIR, OFF));
            helper.assertTrue(!SmallRuins.generates(Ruin.CHOIR) && SmallRuins.generates(Ruin.LATHE) && found(level, choir) == 0, "its file is off");
            SmallRuins.publish(read(helper, Ruin.CHOIR, null));
            RitualSwitch.turnOff(List.of(RitualSwitch.CHOIR));
            helper.assertTrue(!SmallRuins.generates(Ruin.CHOIR) && SmallRuins.generates(Ruin.LATHE) && found(level, choir) == 0, "its ritual is off");
            RitualSwitch.turnOff(List.of());
            helper.assertTrue(found(level, choir) == before, "and it is there again");
        } finally {
            RitualSwitch.turnOff(List.of());
            SmallRuins.publish(read(helper, Ruin.CHOIR, null));
        }
        helper.succeed();
    }

    /** In how many of some chunks it could stand, in any biome. */
    private static int found(ServerLevel level, Structure structure) {
        int found = 0;
        for (int x = 0; x < 8; x++) {
            var source = level.getChunkSource();
            found += structure.findValidGenerationPoint(new Structure.GenerationContext(level.registryAccess(), source.getGenerator(), source.getGenerator().getBiomeSource(),
                    source.randomState(), level.getStructureManager(), level.getSeed(), new ChunkPos(300 + 7 * x, 300), level, (Holder<net.minecraft.world.level.biome.Biome> any) -> true)).isPresent() ? 1 : 0;
        }
        return found;
    }

    /** One that is half in the world goes on with the blocks that it began with, also after the server stops. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aRuinKeepsTheBlocksItBeganWith(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos corner = helper.absolutePos(BlockPos.ZERO);
        BlockPos origin = new BlockPos((corner.getX() & ~15) + 8, HEIGHT, ((corner.getZ() + SOUTH) & ~15) + 8);
        List<ChunkPos> chunks = ChunkPos.rangeClosed(new ChunkPos(origin), 2).toList();
        chunks.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, true));
        helper.startSequence()
                .thenWaitUntil(() -> chunks.forEach(chunk -> helper.assertTrue(level.isPositionEntityTicking(chunk.getMiddleBlockPosition(HEIGHT)), "the chunks are still loading")))
                .thenExecute(() -> {
                    StructurePieceSerializationContext context = StructurePieceSerializationContext.fromLevel(level);
                    CompoundTag saved;
                    try {
                        SmallRuins.publish(read(helper, Ruin.CHOIR, TUFF));
                        saved = new SmallRuinPiece(Ruin.CHOIR, origin).createTag(context);
                    } finally {
                        SmallRuins.publish(read(helper, Ruin.CHOIR, null));
                    }
                    SmallRuinPiece piece = new SmallRuinPiece(context, saved);
                    BoundingBox box = piece.getBoundingBox();
                    piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), RandomSource.create(1L), box, new ChunkPos(origin), origin);
                    Set<Block> blocks = new HashSet<>();
                    BlockPos.betweenClosedStream(box).map(level::getBlockState).map(BlockState::getBlock).forEach(blocks::add);
                    helper.assertTrue(blocks.containsAll(Set.of(Blocks.TUFF_BRICKS, Blocks.TUFF_BRICK_WALL)), "it is made of tuff: " + blocks);
                    Block own = RuinPlan.state(Ruin.CHOIR.shipped().blocks().bricks()).getBlock();
                    helper.assertTrue(!blocks.contains(own), "and none of the usual bricks: " + own);
                    saved.remove("rule");
                    helper.assertTrue(new SmallRuinPiece(context, saved).createTag(context).getString("rule").contains(Ruin.CHOIR.shipped().blocks().bricks()), "one from before goes on as it was");
                    BlockPos.betweenClosedStream(box).forEach(pos -> {
                        net.minecraft.world.Clearable.tryClear(level.getBlockEntity(pos));
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    });
                    level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, net.minecraft.world.phys.AABB.of(box)).forEach(net.minecraft.world.entity.Entity::discard);
                    chunks.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, false));
                })
                .thenSucceed();
    }
}
