package com.mathmod.world;

import com.mathmod.MathMod;
import com.mathmod.solid.WorldCube;
import com.mathmod.solid.WorldFormula;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.blending.Blender;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Ground where the formula of a {@link WorldCube} says so. Nothing in it is random but the places of ores. */
public final class FormulaGenerator extends ChunkGenerator {
    public static final MapCodec<FormulaGenerator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource),
            Codec.STRING.fieldOf("cube").forGetter(generator -> generator.cube.text()),
            Codec.INT.fieldOf("radius").forGetter(generator -> generator.radius)
    ).apply(instance, FormulaGenerator::new));
    public static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, MathMod.id("world_ores"));
    /** Ores come in lumps of two blocks to each side, and one in so many of those has some. */
    private static final int LUMP = 1;
    private static final int RARE = 48;

    private final WorldCube cube;
    private final int radius;
    private final WorldFormula.At formula;
    private final BlockState matter;

    public FormulaGenerator(BiomeSource biomes, String cube, int radius) {
        super(biomes);
        this.cube = WorldCube.parse(cube);
        this.radius = radius;
        formula = this.cube.formula().at(radius);
        ResourceLocation id = ResourceLocation.tryParse(this.cube.block());
        matter = this.cube.block().isEmpty() || id == null ? Blocks.STONE.defaultBlockState() : BuiltInRegistries.BLOCK.getOptional(id).orElse(Blocks.STONE).defaultBlockState();
    }

    public WorldFormula.At formula() {
        return formula;
    }

    BlockState matter() {
        return matter;
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        Heightmap floor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        List<Block> ores = cube.ore() ? BuiltInRegistries.BLOCK.getTag(ORES).stream().flatMap(tag -> tag.stream()).map(Holder::value).toList() : List.of();
        ChunkPos at = chunk.getPos();
        int ceiling = formula.ceiling();
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int x = at.getMinBlockX() + dx;
                int z = at.getMinBlockZ() + dz;
                if (!cube.around() && (x < -radius || x >= radius || z < -radius || z >= radius)) {
                    continue;
                }
                for (int y = 0; y <= ceiling; y++) {
                    if (formula.solid(x, y, z)) {
                        BlockState state = ore(ores, x, y, z);
                        chunk.setBlockState(pos.set(x, y, z), state, false);
                        floor.update(dx, y, dz, state);
                        surface.update(dx, y, dz, state);
                    }
                }
            }
        }
        return CompletableFuture.completedFuture(chunk);
    }

    private BlockState ore(List<Block> ores, int x, int y, int z) {
        if (ores.isEmpty()) {
            return matter;
        }
        long lump = Mth.getSeed(x >> LUMP, y >> LUMP, z >> LUMP) >>> 16;
        return lump % RARE == 0L ? ores.get((int) (lump / RARE % ores.size())).defaultBlockState() : matter;
    }

    @Override
    public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biomes, StructureManager structures, ChunkAccess chunk, GenerationStep.Carving step) {
    }

    @Override
    public void buildSurface(WorldGenRegion level, StructureManager structures, RandomState random, ChunkAccess chunk) {
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion level) {
        ChunkPos at = level.getCenter();
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(level.getSeed()));
        random.setDecorationSeed(level.getSeed(), at.getMinBlockX(), at.getMinBlockZ());
        NaturalSpawner.spawnMobsForChunkGeneration(level, level.getBiome(at.getWorldPosition().atY(level.getMaxBuildHeight() - 1)), at, random);
    }

    @Override
    public int getGenDepth() {
        return WorldFormula.HEIGHT;
    }

    @Override
    public int getSeaLevel() {
        return 0;
    }

    @Override
    public int getMinY() {
        return 0;
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        return formula.top(x, z) + 1;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        BlockState[] column = new BlockState[formula.ceiling() + 1];
        for (int y = 0; y < column.length; y++) {
            column[y] = formula.solid(x, y, z) ? matter : Blocks.AIR.defaultBlockState();
        }
        return new NoiseColumn(0, column);
    }

    @Override
    public void addDebugScreenInfo(List<String> lines, RandomState random, BlockPos pos) {
    }
}
